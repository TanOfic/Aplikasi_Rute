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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validTripPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Perjalanan Kantor Pagi",
    originName: "Stasiun Gambir, Jakarta",
    originLat: -6.176655,
    originLng: 106.830583,
    destinationName: "SCBD Sudirman, Jakarta",
    destinationLat: -6.224912,
    destinationLng: 106.809123,
    departureTimeMillis: Date.now() + 3600000,
    reminderMinutesBefore: 30,
    distanceMeters: 7400,
    durationSeconds: 1200,
    completed: false,
    calendarSynced: true,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write trips", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/trips`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/trips`).doc("trip-1").set(validTripPayload(ALICE_UID))
  );
});

test("Authenticated owner can create, list, update, and delete own trip", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const tripRef = aliceDb.collection(`users/${ALICE_UID}/trips`).doc("trip-uuid-1");

  await assertSucceeds(
    tripRef.set(validTripPayload(ALICE_UID, { notes: "Bawa dokumen penting" }))
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/trips`).get());

  await assertSucceeds(
    tripRef.update({
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(tripRef.delete());
});

test("Rejects unexpected ghost fields, @DocumentId id field, and immutable createdAt changes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/trips`).doc("trip-ghost").set(
      validTripPayload(ALICE_UID, { id: "trip-ghost", isAdmin: true })
    )
  );

  const tripRef = aliceDb.collection(`users/${ALICE_UID}/trips`).doc("trip-valid-2");
  await assertSucceeds(tripRef.set(validTripPayload(ALICE_UID)));

  await assertFails(
    tripRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice trips", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection(`users/${ALICE_UID}/trips`).doc("alice-trip-1").set(
      validTripPayload(ALICE_UID)
    );
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/trips`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/trips`).doc("alice-trip-1").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/trips`).doc("alice-trip-1").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/trips`).doc("alice-trip-1").delete());
});
