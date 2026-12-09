const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function validThreatPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    sector: "cyber",
    title: "Orchidland AI-AUT-AG WhatsApp Bridge",
    summary: "Cross-platform grooming funnel from Puna Facebook groups into WhatsApp.",
    severity: "CRITICAL",
    agentArchetype: "AI-AUT-AG",
    snaSignature: "LOW_DEGREE_HIGH_BETWEENNESS",
    indicators: ["96749-proxy-subnet", "whatsapp-api-webhook-01"],
    mitigationStatus: "OPEN",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validCasePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    caseNumber: "INTL-2026-101",
    title: "Orchidland 38th Ave Relay Parcel",
    sector: "telecom",
    status: "OPEN",
    latitude: 19.5614,
    longitude: -155.0131,
    notes: "915 MHz LoRa burst correlation with residential proxy egress.",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write threats or cases", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/threats`).get());
  await assertFails(
    unauthDb
      .collection(`users/${ALICE_UID}/threats`)
      .doc("t_1")
      .set(validThreatPayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/cases`).get());
});

test("Empty subcollection list succeeds for owner and fails for cross-user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/threats`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/cases`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/threats`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/cases`).get());
});

test("Owner can create, partially update, and delete Kotlin-aligned threats; terminal state locks updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection(`users/${ALICE_UID}/threats`).doc("threat_01");

  await assertSucceeds(ref.set(validThreatPayload(ALICE_UID)));

  // Reject ghost field / @DocumentId 'id' leakage
  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/threats`)
      .doc("threat_ghost")
      .set(validThreatPayload(ALICE_UID, { id: "threat_ghost" }))
  );

  // Partial update to CONTAINED succeeds
  await assertSucceeds(
    ref.update({
      mitigationStatus: "CONTAINED",
      indicators: ["96749-proxy-subnet", "meta-offboarded"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Transition to terminal MITIGATED succeeds, subsequent updates fail
  await assertSucceeds(
    ref.update({
      mitigationStatus: "MITIGATED",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    ref.update({
      title: "Re-open attempt",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  await assertSucceeds(ref.delete());
});

test("Rejects invalid threat sector, oversized indicators, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/threats`)
      .doc("bad_sector")
      .set(validThreatPayload(ALICE_UID, { sector: "unknown_sector" }))
  );

  const tooManyIndicators = Array.from({ length: 26 }, (_, i) => `ioc_${i}`);
  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/threats`)
      .doc("bad_ioc")
      .set(validThreatPayload(ALICE_UID, { indicators: tooManyIndicators }))
  );

  await assertFails(
    aliceDb
      .collection(`users/${ALICE_UID}/threats`)
      .doc("future_ts")
      .set(validThreatPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );
});

test("Owner can create, update, and archive case dossiers; Bob is isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const caseRef = aliceDb.collection(`users/${ALICE_UID}/cases`).doc("case_01");

  await assertSucceeds(caseRef.set(validCasePayload(ALICE_UID)));
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/cases`).doc("case_01").get()
  );

  await assertSucceeds(
    caseRef.update({
      status: "CORROBORATED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    caseRef.update({
      status: "ARCHIVED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertFails(
    caseRef.update({
      notes: "Post-archive edit",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
