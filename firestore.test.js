const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_klip_123";
const BOB_UID = "bob_klip_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProjectPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Hook Podcast Viral",
    sourceUrl: "https://example.com/sample.mp4",
    durationMs: 60000,
    width: 1080,
    height: 1920,
    trimStartMs: 0,
    trimEndMs: 30000,
    speed: 1.0,
    volume: 1.0,
    muted: false,
    fadeIn: false,
    fadeOut: true,
    aspectRatio: "PORTRAIT_9_16",
    filterPreset: "CYBER_NEON",
    filterIntensity: 0.85,
    captionStyle: "HORMOZI",
    captionsJson: "[]",
    watermarkText: "@klipai",
    showSafeZone: false,
    viralScore: 91,
    aiNotes: "Cut cepat 3 detik awal",
    status: "READY",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write profiles or projects", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .set(validProjectPayload(ALICE_UID))
  );
});

test("Owner can create, read, list, update, and delete own clip projects", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects")
    .doc("proj_1");

  await assertSucceeds(ref.set(validProjectPayload(ALICE_UID)));
  await assertSucceeds(ref.get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );

  // Partial update keeping createdAt immutable
  await assertSucceeds(
    ref.update({
      title: "Hook Podcast Revisi",
      viralScore: 95,
      status: "EXPORTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(ref.delete());
});

test("Cross-user isolation blocks Bob from reading or modifying Alice projects", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("alice_proj")
      .set(validProjectPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ref = bobDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects")
    .doc("alice_proj");

  await assertFails(ref.get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    ref.update({ title: "Hijacked", updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(ref.delete());
});

test("Shadow fields, @DocumentId 'id', invalid enums, and future timestamps are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("projects");

  // Extra ghost field
  await assertFails(
    col.doc("p_ghost").set(validProjectPayload(ALICE_UID, { isAdmin: true }))
  );
  // Forbidden @DocumentId id key in payload
  await assertFails(
    col.doc("p_id").set(validProjectPayload(ALICE_UID, { id: "p_id" }))
  );
  // Invalid status enum
  await assertFails(
    col.doc("p_enum").set(validProjectPayload(ALICE_UID, { status: "deleted" }))
  );
  // Tampered future timestamp
  await assertFails(
    col
      .doc("p_future")
      .set(
        validProjectPayload(ALICE_UID, {
          updatedAt: new Date(Date.now() + 60000),
        })
      )
  );
  // Viral score out of bounds
  await assertFails(
    col.doc("p_score").set(validProjectPayload(ALICE_UID, { viralScore: 150 }))
  );
});

test("Immutable createdAt and userId cannot be mutated on update", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects")
    .doc("proj_imm");

  await assertSucceeds(ref.set(validProjectPayload(ALICE_UID)));

  await assertFails(
    ref.update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Owner profile CRUD enforces bounds and blocks cross-user reads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Creator",
      defaultAspectRatio: "PORTRAIT_9_16",
      defaultCaptionStyle: "HORMOZI",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
});
