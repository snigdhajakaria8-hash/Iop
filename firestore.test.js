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

test("Unauthenticated users cannot read or write devices or calculations", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("devices").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("devices")
      .doc("samsung_sm_s928b")
      .set({
        userId: ALICE_UID,
        company: "Samsung",
        deviceName: "Samsung SM-S928B",
        modelNumber: "SM-S928B",
        codeName: "e3q",
        androidVersion: "Android 15 (API 35)",
        sessionCount: 1,
        createdAt: ts,
        updatedAt: ts,
      })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("calculations").get()
  );
});

test("Owner can register, update, list, and unregister devices; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const deviceRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("devices")
    .doc("samsung_sm-s928b");

  await assertSucceeds(
    deviceRef.set({
      userId: ALICE_UID,
      company: "Samsung",
      deviceName: "Samsung SM-S928B",
      modelNumber: "SM-S928B",
      codeName: "e3q",
      androidVersion: "Android 15 (API 35)",
      sessionCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List succeeds for owner (including empty/filtered subcollection)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").get()
  );

  // Partial update succeeds when createdAt and userId stay immutable
  await assertSucceeds(
    deviceRef.update({
      sessionCount: 2,
      updatedAt: updated,
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    deviceRef.update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Shadow extra field / @DocumentId 'id' fails
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("devices")
      .doc("google_pixel_8")
      .set({
        id: "google_pixel_8",
        userId: ALICE_UID,
        company: "Google",
        deviceName: "Pixel 8",
        modelNumber: "Pixel 8",
        codeName: "shiba",
        androidVersion: "Android 15 (API 35)",
        sessionCount: 1,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Future timestamp rejected
  await assertFails(
    deviceRef.update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read/write/delete denied
  const bobDeviceRef = bobDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("devices")
    .doc("samsung_sm-s928b");
  await assertFails(bobDeviceRef.get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("devices").get()
  );
  await assertFails(bobDeviceRef.update({ sessionCount: 99, updatedAt: updated }));
  await assertFails(bobDeviceRef.delete());

  // Owner unregister delete succeeds
  await assertSucceeds(deviceRef.delete());
});

test("Owner can sync, list, and delete calculations; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const calcRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("calculations")
    .doc("calc_1");

  await assertSucceeds(
    calcRef.set({
      userId: ALICE_UID,
      expression: "12 × 8",
      result: "96",
      scientificMode: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("calculations")
      .orderBy("createdAt", "desc")
      .get()
  );

  // Cross-user blocked
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("calculations")
      .doc("calc_1")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("calculations")
      .doc("calc_1")
      .delete()
  );

  // Reject ghost field & oversized expression
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("calculations")
      .doc("calc_bad")
      .set({
        userId: ALICE_UID,
        expression: "x".repeat(501),
        result: "0",
        scientificMode: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(calcRef.delete());
});
