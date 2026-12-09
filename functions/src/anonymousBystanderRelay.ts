import { onRequest } from "firebase-functions/v2/https";
import { initializeApp } from "firebase-admin/app";
import { getFirestore } from "firebase-admin/firestore";
import type { Request, Response } from "express";

initializeApp();
const db = process.env.FIRESTORE_DATABASE_ID
  ? getFirestore(process.env.FIRESTORE_DATABASE_ID)
  : getFirestore();

const COLLECTION_REPORTS = "anonymous_bystander_reports";
const SUBCOLLECTION_MESSAGES = "messages";
const SHA256_HEX_REGEX = /^[a-f0-9]{64}$/;
const MAX_BODY_BYTES = 5 * 1024 * 1024; // 5 MB cap (covers text + stripped JPEG attachments)
const MAX_ATTACHMENTS = 3;
const COARSE_BUCKET_MS = 60 * 60 * 1000; // 60-minute server-side timestamp bucket

const ALLOWED_CATEGORIES = new Set([
  "BEHAVIOR_CHANGE",
  "FIXATION_OR_GRIEVANCE",
  "HARASSMENT_OR_STALKING",
  "THREATENING_COMMUNICATION",
  "WEAPON_OR_VIOLENCE_CONCERN",
  "SELF_HARM_OR_CRISIS",
]);

const ALLOWED_SUBMIT_KEYS = new Set([
  "receiptHashSha256",
  "coarseSubmittedEpochMs",
  "concernCategory",
  "isEmergencyImminent",
  "incidentDescription",
  "voluntarilyMentionedLocation",
  "sanitizedAttachmentsBase64",
  "policyAttestationVersion",
]);

function setNoStoreHeaders(res: Response): void {
  res.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, private");
  res.setHeader("Pragma", "no-cache");
  res.setHeader("X-Content-Type-Options", "nosniff");
  res.setHeader("Referrer-Policy", "no-referrer");
}

/**
 * Strips all proxy/client identifying headers in memory immediately upon ingress
 * so no downstream handler or error serializer can accidentally read or log them.
 */
function scrubIngressHeaders(req: Request): void {
  const sensitiveHeaders = [
    "authorization",
    "cookie",
    "x-forwarded-for",
    "x-real-ip",
    "forwarded",
    "fastly-client-ip",
    "cf-connecting-ip",
    "x-appengine-user-ip",
    "x-client-data",
    "x-firebase-appcheck",
    "x-android-package",
    "x-android-cert",
    "user-agent",
  ];
  for (const h of sensitiveHeaders) {
    delete req.headers[h];
  }
}

function quantizeServerEpochMs(nowMs: number = Date.now()): number {
  return Math.floor(nowMs / COARSE_BUCKET_MS) * COARSE_BUCKET_MS;
}

function assertValidPostJson(req: Request, res: Response): Record<string, unknown> | null {
  if (req.method !== "POST") {
    res.status(405).json({ error: "Method not allowed" });
    return null;
  }
  const contentLength = Number(req.headers["content-length"] ?? 0);
  if (contentLength > MAX_BODY_BYTES) {
    res.status(413).json({ error: "Payload too large" });
    return null;
  }
  if (!req.body || typeof req.body !== "object" || Array.isArray(req.body)) {
    res.status(400).json({ error: "Invalid JSON body" });
    return null;
  }
  return req.body as Record<string, unknown>;
}

/**
 * Validates JPEG base64 attachments server-side as a second defense layer,
 * rejecting any buffer that still carries EXIF/APP1-APP15 or COM markers.
 */
function hasNoJpegMetadataSegments(base64: string): boolean {
  const buf = Buffer.from(base64, "base64");
  if (buf.length < 4 || buf[0] !== 0xff || buf[1] !== 0xd8) return false;
  let pos = 2;
  while (pos + 1 < buf.length) {
    if (buf[pos] !== 0xff) return false;
    while (pos < buf.length && buf[pos] === 0xff) pos++;
    if (pos >= buf.length) break;
    const marker = buf[pos++];
    if (marker === 0xda || marker === 0xd9) return true; // Reached image scan cleanly
    if ((marker >= 0xd0 && marker <= 0xd7) || marker === 0x01) continue;
    if (pos + 1 >= buf.length) return false;
    if ((marker >= 0xe1 && marker <= 0xef) || marker === 0xfe) return false; // Disallowed metadata
    const segLen = (buf[pos] << 8) | buf[pos + 1];
    if (segLen < 2 || pos + segLen > buf.length) return false;
    pos += segLen;
  }
  return false;
}

// ============================================================================
// 1. POST /bystanderSubmitReport — Zero-Collection Intake
// ============================================================================
export const bystanderSubmitReport = onRequest(
  { region: "us-west1", invoker: "public", maxInstances: 20, memory: "256MiB" },
  async (req, res) => {
    scrubIngressHeaders(req);
    setNoStoreHeaders(res);

    const body = assertValidPostJson(req, res);
    if (!body) return;

    // Strict allowlist: reject any extra or identity-bearing field (uid, email, ip, deviceId, etc.)
    const unknownKeys = Object.keys(body).filter((k) => !ALLOWED_SUBMIT_KEYS.has(k));
    if (unknownKeys.length > 0) {
      res.status(400).json({ error: "Disallowed fields rejected by zero-collection policy." });
      return;
    }

    const receiptHash = typeof body.receiptHashSha256 === "string" ? body.receiptHashSha256 : "";
    const category = typeof body.concernCategory === "string" ? body.concernCategory : "";
    const isEmergency = typeof body.isEmergencyImminent === "boolean" ? body.isEmergencyImminent : false;
    const description = typeof body.incidentDescription === "string" ? body.incidentDescription.trim() : "";
    const voluntaryLocation =
      typeof body.voluntarilyMentionedLocation === "string"
        ? body.voluntarilyMentionedLocation.trim().slice(0, 200)
        : null;
    const attachments = Array.isArray(body.sanitizedAttachmentsBase64)
      ? body.sanitizedAttachmentsBase64.filter((x): x is string => typeof x === "string")
      : [];

    if (!SHA256_HEX_REGEX.test(receiptHash) || !ALLOWED_CATEGORIES.has(category)) {
      res.status(400).json({ error: "Invalid receipt hash or concern category." });
      return;
    }
    if (description.length < 10 || description.length > 5000) {
      res.status(400).json({ error: "Description length out of bounds." });
      return;
    }
    if (attachments.length > MAX_ATTACHMENTS || !attachments.every(hasNoJpegMetadataSegments)) {
      res.status(400).json({ error: "Attachments must be metadata-stripped JPEGs (max 3)." });
      return;
    }

    const docRef = db.collection(COLLECTION_REPORTS).doc(receiptHash);
    const coarseServerTime = quantizeServerEpochMs();

    // Write strictly sanitized document — zero IP, zero UID, zero user-agent
    await docRef.create({
      receiptHashSha256: receiptHash,
      coarseSubmittedEpochMs: coarseServerTime,
      concernCategory: category,
      isEmergencyImminent: isEmergency,
      incidentDescription: description,
      voluntarilyMentionedLocation: voluntaryLocation,
      sanitizedAttachmentsBase64: attachments,
      policyAttestationVersion: "VERISCOPE-ZERO-COLLECT-1.0",
      triageStatus: isEmergency ? "IMMINENT_EMERGENCY_FLAGGED" : "PENDING_BTAM_TRIAGE",
    });

    res.status(201).json({ status: "accepted", coarseSubmittedEpochMs: coarseServerTime });
  }
);

// ============================================================================
// 2. POST /bystanderFetchReplies — Anonymous Two-Way Lookup (Hash in POST Body)
// ============================================================================
export const bystanderFetchReplies = onRequest(
  { region: "us-west1", invoker: "public", maxInstances: 20, memory: "256MiB" },
  async (req, res) => {
    scrubIngressHeaders(req);
    setNoStoreHeaders(res);

    const body = assertValidPostJson(req, res);
    if (!body) return;

    const receiptHash = typeof body.receiptHashSha256 === "string" ? body.receiptHashSha256 : "";
    if (!SHA256_HEX_REGEX.test(receiptHash)) {
      res.status(200).json([]); // Generic empty response avoids receipt enumeration
      return;
    }

    const snap = await db
      .collection(COLLECTION_REPORTS)
      .doc(receiptHash)
      .collection(SUBCOLLECTION_MESSAGES)
      .orderBy("coarseTimestampEpochMs", "asc")
      .limit(50)
      .get();

    const messages = snap.docs.map((d) => {
      const data = d.data();
      return {
        messageId: d.id,
        fromBtamTeam: Boolean(data.fromBtamTeam),
        body: String(data.body ?? ""),
        coarseTimestampEpochMs: Number(data.coarseTimestampEpochMs ?? 0),
      };
    });

    res.status(200).json(messages);
  }
);

// ============================================================================
// 3. POST /bystanderPostReply — Anonymous Two-Way Bystander Reply
// ============================================================================
export const bystanderPostReply = onRequest(
  { region: "us-west1", invoker: "public", maxInstances: 20, memory: "256MiB" },
  async (req, res) => {
    scrubIngressHeaders(req);
    setNoStoreHeaders(res);

    const body = assertValidPostJson(req, res);
    if (!body) return;

    const receiptHash = typeof body.receiptHashSha256 === "string" ? body.receiptHashSha256 : "";
    const message = typeof body.sanitizedMessage === "string" ? body.sanitizedMessage.trim() : "";

    if (!SHA256_HEX_REGEX.test(receiptHash) || message.length < 2 || message.length > 2500) {
      res.status(400).json({ error: "Invalid follow-up payload." });
      return;
    }

    const reportRef = db.collection(COLLECTION_REPORTS).doc(receiptHash);
    const exists = (await reportRef.get()).exists;
    if (!exists) {
      res.status(404).json({ error: "Unable to deliver reply." });
      return;
    }

    await reportRef.collection(SUBCOLLECTION_MESSAGES).add({
      fromBtamTeam: false,
      body: message,
      coarseTimestampEpochMs: quantizeServerEpochMs(),
    });

    res.status(201).json({ status: "sent" });
  }
);
