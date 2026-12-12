const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1001";
const BOB_UID = "bob_uid_2002";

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

test("Unauthenticated users cannot read or write birthdays or backup_meta", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("birthdays").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("birthdays")
      .doc("bday_1")
      .set({
        userId: ALICE_UID,
        name: "سارة",
        birthDay: 14,
        birthMonth: 5,
        birthYear: 1998,
        relationship: "FAMILY",
        colorHex: "#4CC9F0",
        notes: "تحب القهوة المختصة",
        reminderDaysBefore: 3,
        createdAt: now,
        updatedAt: now,
      })
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("backup_meta")
      .doc("summary")
      .get()
  );
});

test("Owner can create, list, partially update, and delete birthday records matching Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Full create with optional fields present
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("birthdays")
      .doc("bday_1")
      .set({
        userId: ALICE_UID,
        name: "سارة أحمد",
        birthDay: 14,
        birthMonth: 5,
        birthYear: 1998,
        relationship: "FAMILY",
        colorHex: "#4CC9F0",
        notes: "هدية كتاب أو عطر",
        reminderDaysBefore: 3,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Create with optional fields omitted (mirrors Kotlin filterValues { it != null })
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("birthdays")
      .doc("bday_2")
      .set({
        userId: ALICE_UID,
        name: "خالد",
        birthDay: 22,
        birthMonth: 11,
        relationship: "FRIEND",
        colorHex: "#F72585",
        reminderDaysBefore: 1,
        createdAt: created,
        updatedAt: created,
      })
  );

  // List subcollection (mirrors Kotlin repository.restoreFromCloud / backup query)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("birthdays").get()
  );

  // Partial update preserves immutable createdAt & userId
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("birthdays")
      .doc("bday_1")
      .update({
        name: "سارة العلي",
        reminderDaysBefore: 7,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Delete owned birthday
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("birthdays")
      .doc("bday_2")
      .delete()
  );
});

test("Rejects ghost fields, @DocumentId 'id', immutable field mutations, and invalid bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Seed valid document
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("birthdays")
      .doc("bday_valid")
      .set({
        userId: ALICE_UID,
        name: "نورة",
        birthDay: 9,
        birthMonth: 3,
        relationship: "FRIEND",
        colorHex: "#7209B7",
        reminderDaysBefore: 1,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Ghost field / @DocumentId 'id' rejected on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("birthdays")
      .doc("bday_ghost")
      .set({
        id: "bday_ghost",
        userId: ALICE_UID,
        name: "نورة",
        birthDay: 9,
        birthMonth: 3,
        relationship: "FRIEND",
        colorHex: "#7209B7",
        reminderDaysBefore: 1,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("birthdays")
      .doc("bday_valid")
      .update({
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Invalid day/month or future timestamp rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("birthdays")
      .doc("bday_bad_date")
      .set({
        userId: ALICE_UID,
        name: "خطأ",
        birthDay: 35,
        birthMonth: 13,
        relationship: "FRIEND",
        colorHex: "#4CC9F0",
        reminderDaysBefore: 1,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("birthdays")
      .doc("bday_future_ts")
      .set({
        userId: ALICE_UID,
        name: "مستقبل",
        birthDay: 10,
        birthMonth: 10,
        relationship: "OTHER",
        colorHex: "#4CC9F0",
        reminderDaysBefore: 1,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );
});

test("Cross-user isolation blocks Bob from reading or writing Alice's birthdays or backup summary", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("birthdays")
      .doc("alice_bday")
      .set({
        userId: ALICE_UID,
        name: "محمد",
        birthDay: 1,
        birthMonth: 1,
        relationship: "FAMILY",
        colorHex: "#4CC9F0",
        reminderDaysBefore: 3,
        createdAt: created,
        updatedAt: created,
      });
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("backup_meta")
      .doc("summary")
      .set({
        userId: ALICE_UID,
        birthdayCount: 1,
        deviceName: "Pixel 9",
        createdAt: created,
        lastBackupAt: created,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("birthdays")
      .doc("alice_bday")
      .get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("birthdays").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("birthdays")
      .doc("alice_bday")
      .update({ name: "اختراق", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("backup_meta")
      .doc("summary")
      .get()
  );
});

test("Owner can create and update backup_meta/summary and cannot write other metaIds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("backup_meta")
      .doc("summary")
      .set({
        userId: ALICE_UID,
        birthdayCount: 4,
        deviceName: "Android Device",
        createdAt: created,
        lastBackupAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("backup_meta")
      .doc("summary")
      .update({
        birthdayCount: 5,
        deviceName: "Pixel 9 Pro",
        lastBackupAt: new Date(Date.now() - 1000),
      })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("backup_meta")
      .doc("other_doc")
      .set({
        userId: ALICE_UID,
        birthdayCount: 1,
        deviceName: "Pixel",
        createdAt: created,
        lastBackupAt: created,
      })
  );
});
