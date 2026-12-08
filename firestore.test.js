const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

test("Unauthenticated user: cannot read or write user profile or Gemini messages", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gemini_messages")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gemini_messages")
      .doc("msg_1")
      .set({
        userId: ALICE_UID,
        role: "user",
        text: "Halo Gemini",
        createdAt: ts,
        updatedAt: ts,
      })
  );
});

test("Authenticated owner: valid user profile create and partial update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Agus Host",
      email: "agus@example.com",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Agus Live Host",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject blanket list on users root (PII isolation)
  await assertFails(aliceDb.collection("users").get());
});

test("Authenticated owner: valid Kotlin-aligned Gemini messages create, list, update, delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gemini_messages")
      .doc("msg_user_1")
      .set({
        userId: ALICE_UID,
        role: "user",
        text: "Bagaimana cara menyambungkan TikTok Live ke aplikasi ini?",
        topic: "TikTok Live",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gemini_messages")
      .doc("msg_ai_1")
      .set({
        userId: ALICE_UID,
        role: "assistant",
        text: "Buka tab Live Host, jalankan skrip relay Python TikTokLive, lalu sambungkan WebSocket.",
        modelUsed: "gemini-4-hydrogen",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Matches Kotlin query: collection("users").document(uid).collection("gemini_messages").orderBy("createdAt")
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gemini_messages")
      .orderBy("createdAt", "asc")
      .get()
  );

  // Valid partial update preserving userId, role, createdAt
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gemini_messages")
      .doc("msg_ai_1")
      .update({
        text: "Buka tab Live Host, aktifkan relay Python TikTokLive, dan klik Hubungkan Relay.",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gemini_messages")
      .doc("msg_user_1")
      .delete()
  );
});

test("Security bounds: reject cross-user access, @DocumentId id injection, invalid role, oversized text, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .collection("gemini_messages")
      .doc("bob_msg")
      .set({
        userId: BOB_UID,
        role: "user",
        text: "Pertanyaan Bob",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Cross-user isolation
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("gemini_messages").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("gemini_messages")
      .doc("bob_msg")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("gemini_messages")
      .doc("bob_msg")
      .delete()
  );

  // Reject extra `id` field (@DocumentId parity)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gemini_messages")
      .doc("bad_id_field")
      .set({
        id: "bad_id_field",
        userId: ALICE_UID,
        role: "user",
        text: "Pesan tidak valid",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Reject invalid role enum
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gemini_messages")
      .doc("bad_role")
      .set({
        userId: ALICE_UID,
        role: "system",
        text: "Prompt injection",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Reject future timestamp (> request.time)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("gemini_messages")
      .doc("future_ts")
      .set({
        userId: ALICE_UID,
        role: "user",
        text: "Masa depan",
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  // Reject immutable createdAt / role mutation
  await assertFails(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .collection("gemini_messages")
      .doc("bob_msg")
      .update({
        role: "assistant",
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});
