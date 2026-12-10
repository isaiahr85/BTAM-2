"""
AlohaIsaiah (AI) GroundOps — 12V Local Edge-Server Sync Service (Raspberry Pi 5 / Mini-PC).

Runs strictly on local solar/LiFePO4 LAN without internet dependencies:
  uvicorn server:app --host 0.0.0.0 --port 8080 --no-access-log

Security & Privacy Invariants:
  - Always launch with `--no-access-log` so anonymous bystander source IPs are never written to disk.
  - SQLite WAL mode with `synchronous=FULL` for power-loss durability on 12V battery gear.
  - Commutative element-wise MAX merge for PN-Counter hub resource inventories.
  - Deterministic Last-Write-Wins (LWW) merge with actorId lexicographical tie-breaker.
  - Server-side re-enforcement of anonymous bystander zero-PII scrubbing (1 km grid snap, 5-min bucket, null callsign).
"""

import csv
import io
import sqlite3
from contextlib import contextmanager
from typing import List, Optional

from fastapi import FastAPI
from fastapi.responses import JSONResponse, StreamingResponse
from pydantic import BaseModel, Field

DB_PATH = "puna_groundops_edge.db"
app = FastAPI(title="AlohaIsaiah GroundOps 12V Edge Hub Sync", version="1.0.0")


def init_db() -> None:
    with sqlite3.connect(DB_PATH) as conn:
        conn.execute("PRAGMA journal_mode=WAL;")
        conn.execute("PRAGMA synchronous=FULL;")
        conn.execute(
            """
            CREATE TABLE IF NOT EXISTS hub_resource_counters (
                hub_site TEXT NOT NULL,
                resource_key TEXT NOT NULL,
                actor_id TEXT NOT NULL,
                positive_total INTEGER NOT NULL DEFAULT 0,
                negative_total INTEGER NOT NULL DEFAULT 0,
                updated_epoch_ms INTEGER NOT NULL,
                PRIMARY KEY (hub_site, resource_key, actor_id)
            );
            """
        )
        conn.execute(
            """
            CREATE TABLE IF NOT EXISTS hub_status_registers (
                hub_site TEXT NOT NULL,
                status_key TEXT NOT NULL,
                value TEXT NOT NULL,
                updated_epoch_ms INTEGER NOT NULL,
                actor_id TEXT NOT NULL,
                PRIMARY KEY (hub_site, status_key)
            );
            """
        )
        conn.execute(
            """
            CREATE TABLE IF NOT EXISTS hazard_reports (
                packet_uuid TEXT PRIMARY KEY,
                created_epoch_sec INTEGER NOT NULL,
                role_mode TEXT NOT NULL,
                hazard_type TEXT NOT NULL,
                lat_e5 INTEGER NOT NULL,
                lon_e5 INTEGER NOT NULL,
                severity INTEGER NOT NULL,
                rssi_dbm INTEGER NOT NULL,
                short_note TEXT NOT NULL,
                sender_callsign TEXT
            );
            """
        )
        conn.commit()


@contextmanager
def get_conn():
    conn = sqlite3.connect(DB_PATH)
    conn.row_factory = sqlite3.Row
    try:
        yield conn
        conn.commit()
    finally:
        conn.close()


init_db()


class CounterDto(BaseModel):
    hubSite: str
    resourceKey: str
    actorId: str
    positiveTotal: int = Field(ge=0)
    negativeTotal: int = Field(ge=0)
    updatedEpochMs: int


class RegisterDto(BaseModel):
    hubSite: str
    statusKey: str
    value: str
    updatedEpochMs: int
    actorId: str


class HazardDto(BaseModel):
    packetUuid: str
    createdEpochSec: int
    roleMode: str
    hazardType: str
    latE5: int
    lonE5: int
    severity: int = Field(ge=1, le=5)
    rssiDbm: int = 0
    shortNote: str = ""
    senderCallsign: Optional[str] = None


class SyncBatchRequest(BaseModel):
    sinceEpochMs: int = 0
    counters: List[CounterDto] = Field(default_factory=list)
    registers: List[RegisterDto] = Field(default_factory=list)
    hazards: List[HazardDto] = Field(default_factory=list)


@app.get("/health")
def health():
    return {"status": "ok", "mode": "wal_12v_edge_hub"}


@app.post("/api/v1/sync")
def sync_crdt_and_hazards(batch: SyncBatchRequest):
    merged_counters = 0
    merged_registers = 0
    merged_hazards = 0

    with get_conn() as conn:
        # 1. Merge PN-Counters (commutative element-wise MAX)
        for c in batch.counters:
            row = conn.execute(
                """
                SELECT positive_total, negative_total, updated_epoch_ms
                FROM hub_resource_counters
                WHERE hub_site = ? AND resource_key = ? AND actor_id = ?
                """,
                (c.hubSite, c.resourceKey, c.actorId),
            ).fetchone()
            if row is None:
                conn.execute(
                    """
                    INSERT INTO hub_resource_counters
                    (hub_site, resource_key, actor_id, positive_total, negative_total, updated_epoch_ms)
                    VALUES (?, ?, ?, ?, ?, ?)
                    """,
                    (c.hubSite, c.resourceKey, c.actorId, c.positiveTotal, c.negativeTotal, c.updatedEpochMs),
                )
            else:
                conn.execute(
                    """
                    UPDATE hub_resource_counters
                    SET positive_total = ?, negative_total = ?, updated_epoch_ms = ?
                    WHERE hub_site = ? AND resource_key = ? AND actor_id = ?
                    """,
                    (
                        max(row["positive_total"], c.positiveTotal),
                        max(row["negative_total"], c.negativeTotal),
                        max(row["updated_epoch_ms"], c.updatedEpochMs),
                        c.hubSite,
                        c.resourceKey,
                        c.actorId,
                    ),
                )
            merged_counters += 1

        # 2. Merge LWW-Registers (timestamp wins, lexicographical actor_id tie-breaker)
        for r in batch.registers:
            row = conn.execute(
                """
                SELECT updated_epoch_ms, actor_id
                FROM hub_status_registers
                WHERE hub_site = ? AND status_key = ?
                """,
                (r.hubSite, r.statusKey),
            ).fetchone()
            if row is None or (
                r.updatedEpochMs > row["updated_epoch_ms"]
                or (r.updatedEpochMs == row["updated_epoch_ms"] and r.actorId > row["actor_id"])
            ):
                conn.execute(
                    """
                    INSERT OR REPLACE INTO hub_status_registers
                    (hub_site, status_key, value, updated_epoch_ms, actor_id)
                    VALUES (?, ?, ?, ?, ?)
                    """,
                    (r.hubSite, r.statusKey, r.value, r.updatedEpochMs, r.actorId),
                )
                merged_registers += 1

        # 3. Merge Hazard Reports with server-side bystander anonymity enforcement
        for h in batch.hazards:
            is_bystander = h.roleMode == "ROLE_ANONYMOUS_BYSTANDER"
            safe_callsign = None if is_bystander else h.senderCallsign
            safe_epoch = (h.createdEpochSec // 300) * 300 if is_bystander else h.createdEpochSec
            safe_lat_e5 = int(round((h.latE5 / 100_000.0) * 100.0) * 1000) if is_bystander else h.latE5
            safe_lon_e5 = int(round((h.lonE5 / 100_000.0) * 100.0) * 1000) if is_bystander else h.lonE5

            cur = conn.execute(
                """
                INSERT OR IGNORE INTO hazard_reports
                (packet_uuid, created_epoch_sec, role_mode, hazard_type, lat_e5, lon_e5,
                 severity, rssi_dbm, short_note, sender_callsign)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    h.packetUuid,
                    safe_epoch,
                    h.roleMode,
                    h.hazardType,
                    safe_lat_e5,
                    safe_lon_e5,
                    h.severity,
                    h.rssiDbm,
                    h.shortNote[:64],
                    safe_callsign,
                ),
            )
            if cur.rowcount > 0:
                merged_hazards += 1

        # 4. Return peer deltas updated after sinceEpochMs
        peer_counters = [
            {
                "hubSite": r["hub_site"],
                "resourceKey": r["resource_key"],
                "actorId": r["actor_id"],
                "positiveTotal": r["positive_total"],
                "negativeTotal": r["negative_total"],
                "updatedEpochMs": r["updated_epoch_ms"],
            }
            for r in conn.execute(
                "SELECT * FROM hub_resource_counters WHERE updated_epoch_ms > ?",
                (batch.sinceEpochMs,),
            ).fetchall()
        ]
        peer_registers = [
            {
                "hubSite": r["hub_site"],
                "statusKey": r["status_key"],
                "value": r["value"],
                "updatedEpochMs": r["updated_epoch_ms"],
                "actorId": r["actor_id"],
            }
            for r in conn.execute(
                "SELECT * FROM hub_status_registers WHERE updated_epoch_ms > ?",
                (batch.sinceEpochMs,),
            ).fetchall()
        ]

    return {
        "mergedCounters": merged_counters,
        "mergedRegisters": merged_registers,
        "mergedHazards": merged_hazards,
        "peerCounters": peer_counters,
        "peerRegisters": peer_registers,
    }


@app.get("/api/v1/export/geojson")
def export_hazards_geojson():
    with get_conn() as conn:
        rows = conn.execute("SELECT * FROM hazard_reports ORDER BY created_epoch_sec DESC").fetchall()
    features = []
    for r in rows:
        is_bystander = r["role_mode"] == "ROLE_ANONYMOUS_BYSTANDER"
        features.append(
            {
                "type": "Feature",
                "geometry": {
                    "type": "Point",
                    "coordinates": [r["lon_e5"] / 100_000.0, r["lat_e5"] / 100_000.0],
                },
                "properties": {
                    "packet_uuid": r["packet_uuid"],
                    "created_epoch_sec": r["created_epoch_sec"],
                    "role_mode": r["role_mode"],
                    "hazard_type": r["hazard_type"],
                    "severity": r["severity"],
                    "rssi_dbm": r["rssi_dbm"],
                    "short_note": r["short_note"],
                    "sender_callsign": None if is_bystander else r["sender_callsign"],
                },
            }
        )
    return JSONResponse(content={"type": "FeatureCollection", "features": features})


@app.get("/api/v1/export/csv/inventories")
def export_inventories_csv():
    with get_conn() as conn:
        rows = conn.execute(
            """
            SELECT hub_site, resource_key,
                   SUM(positive_total) - SUM(negative_total) AS net_quantity,
                   MAX(updated_epoch_ms) AS last_updated_ms
            FROM hub_resource_counters
            GROUP BY hub_site, resource_key
            ORDER BY hub_site, resource_key
            """
        ).fetchall()

    buf = io.StringIO()
    writer = csv.writer(buf)
    writer.writerow(["hub_site", "resource_key", "net_quantity", "last_updated_ms"])
    for r in rows:
        writer.writerow([r["hub_site"], r["resource_key"], r["net_quantity"], r["last_updated_ms"]])
    buf.seek(0)
    return StreamingResponse(
        iter([buf.getvalue()]),
        media_type="text/csv",
        headers={"Content-Disposition": "attachment; filename=puna_hub_inventories.csv"},
    )
