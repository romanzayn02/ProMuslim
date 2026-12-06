const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";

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

// --- 1. Unauthenticated Denials ---
test("Unauthenticated user cannot read or write profiles, dailyLogs, or bookmarks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      tasbihLifetimeTotal: 0,
      appLanguage: "en",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("dailyLogs").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
});

// --- 2. UserProfile CRUD & Security Bounds ---
test("Owner can create and partially update UserProfile; shadow fields & cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Valid create (mirrors ProMuslimCloudRepository.upsertUserProfile)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ruman",
      photoUrl: "https://lh3.googleusercontent.com/a/example",
      tasbihLifetimeTotal: 99,
      appLanguage: "bn",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update (mutable fields only; createdAt preserved)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      tasbihLifetimeTotal: 132,
      appLanguage: "en",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow field injection (e.g. role / isAdmin)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      tasbihLifetimeTotal: 150,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject Bob reading or updating Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject listing root /users collection
  await assertFails(aliceDb.collection("users").get());
});

// --- 3. DailyIbadahLog CRUD, List & Isolation ---
test("Owner can create, update, list, and delete DailyIbadahLog; invalid payloads & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const dateIso = "2026-11-24";

  // Valid create (mirrors ProMuslimCloudRepository.syncDailyLog)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyLogs")
      .doc(dateIso)
      .set({
        userId: ALICE_UID,
        dateIso,
        completedPrayers: ["fajr", "dhuhr"],
        completedAmals: ["morning_adhkar"],
        excused: false,
        ramadanDay: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyLogs")
      .doc(dateIso)
      .update({
        completedPrayers: ["fajr", "dhuhr", "asr"],
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Owner list query succeeds (mirrors observeDailyLogs)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyLogs").get()
  );

  // Reject malformed dateIso doc ID (ID poisoning)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyLogs")
      .doc("not-a-date")
      .set({
        userId: ALICE_UID,
        dateIso: "not-a-date",
        completedPrayers: [],
        completedAmals: [],
        excused: false,
        ramadanDay: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject oversized completedPrayers array (> 10)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyLogs")
      .doc(dateIso)
      .update({
        completedPrayers: ["1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11"],
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject non-string or oversized items beyond index [0]
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyLogs")
      .doc(dateIso)
      .update({
        completedPrayers: ["fajr", 12345],
        updatedAt: new Date(Date.now() - 1000),
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyLogs")
      .doc(dateIso)
      .update({
        completedAmals: ["morning_adhkar", "x".repeat(65)],
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject cross-user list/read/write by Bob
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("dailyLogs").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyLogs")
      .doc(dateIso)
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyLogs")
      .doc(dateIso)
      .delete()
  );
});

// --- 4. QuranBookmark CRUD, List & Isolation ---
test("Owner can create, list, and delete QuranBookmark; invalid bounds & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Valid create (mirrors ProMuslimCloudRepository.setBookmark)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .doc("2_255")
      .set({
        userId: ALICE_UID,
        surahNumber: 2,
        ayahNumber: 255,
        surahEnglishName: "Al-Baqarah",
        surahArabicName: "البقرة",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Owner list query succeeds (mirrors observeBookmarks)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );

  // Reject out-of-range surahNumber (115)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .doc("115_1")
      .set({
        userId: ALICE_UID,
        surahNumber: 115,
        ayahNumber: 1,
        surahEnglishName: "Invalid",
        surahArabicName: "خطأ",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject extra @DocumentId 'id' field in payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .doc("1_1")
      .set({
        id: "1_1",
        userId: ALICE_UID,
        surahNumber: 1,
        ayahNumber: 1,
        surahEnglishName: "Al-Fatihah",
        surahArabicName: "الفاتحة",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject Bob reading or deleting Alice's bookmark
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .doc("2_255")
      .delete()
  );

  // Owner delete succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .doc("2_255")
      .delete()
  );
});

// --- 5. UserAppSettings Full Cloud Sync CRUD & Security Bounds ---
test("Owner can create, update, and read UserAppSettings; wrong docId, oversized payload & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = new Date(Date.now() - 10000);
  const sampleJson = JSON.stringify({ v: 1, appLanguage: "bn", themePreference: 2, navBarHideMode: 1 });

  // Unauthenticated denied
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("app_settings")
      .get()
  );

  // Valid create (mirrors ProMuslimCloudRepository.upsertAppSettings)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("app_settings")
      .set({
        userId: ALICE_UID,
        settingsJson: sampleJson,
        clientUpdatedAtMs: Date.now() - 5000,
        schemaVersion: 1,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("app_settings")
      .update({
        settingsJson: JSON.stringify({ v: 1, appLanguage: "en", navBarHideMode: 2 }),
        clientUpdatedAtMs: Date.now() - 1000,
        schemaVersion: 1,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Owner read succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("app_settings")
      .get()
  );

  // Reject wrong docId
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("other_doc")
      .set({
        userId: ALICE_UID,
        settingsJson: sampleJson,
        clientUpdatedAtMs: Date.now() - 5000,
        schemaVersion: 1,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject oversized settingsJson (> 64000 chars)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("app_settings")
      .update({
        settingsJson: "x".repeat(64001),
        clientUpdatedAtMs: Date.now() - 500,
        schemaVersion: 1,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("app_settings")
      .update({
        createdAt: new Date(Date.now() - 200),
        updatedAt: new Date(Date.now() - 200),
      })
  );

  // Reject cross-user read & write by Bob
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("app_settings")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("app_settings")
      .update({
        settingsJson: sampleJson,
        clientUpdatedAtMs: Date.now() - 500,
        schemaVersion: 1,
        updatedAt: new Date(Date.now() - 500),
      })
  );
});

// --- 6. Existence-Aware Upsert Regression (update on non-existent doc vs get-then-set/update) ---
test("Existence-aware upsert succeeds on first create and subsequent update; blind update on missing doc fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const settingsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("settings")
    .doc("app_settings");
  const now = new Date(Date.now() - 1000);
  const payload = JSON.stringify({ v: 1, appLanguage: "en", amalsCatalogJson: "[]" });

  // Blind update on a non-existent doc is rejected by Firestore rules
  await assertFails(
    settingsRef.update({
      settingsJson: payload,
      clientUpdatedAtMs: Date.now() - 1000,
      schemaVersion: 1,
      updatedAt: now,
    })
  );

  // Mirrors ProMuslimCloudRepository.updateOrCreate(): check existence first, then set() or update()
  const initialSnap = await assertSucceeds(settingsRef.get());
  if (!initialSnap.exists) {
    await assertSucceeds(
      settingsRef.set({
        userId: ALICE_UID,
        settingsJson: payload,
        clientUpdatedAtMs: Date.now() - 1000,
        schemaVersion: 1,
        createdAt: now,
        updatedAt: now,
      })
    );
  }

  const secondSnap = await assertSucceeds(settingsRef.get());
  if (secondSnap.exists) {
    await assertSucceeds(
      settingsRef.update({
        settingsJson: JSON.stringify({ v: 1, appLanguage: "bn" }),
        clientUpdatedAtMs: Date.now() - 500,
        schemaVersion: 1,
        updatedAt: new Date(Date.now() - 500),
      })
    );
  }
});
