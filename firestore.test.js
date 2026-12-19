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

test("Unauthenticated users cannot read or write weeks, entries, or schedule", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).collection("entries").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("weeks").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("schedule").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("entries").doc("2026-12-14_0_1").set({
      userId: ALICE_UID,
      weekId: "2026-12-14",
      dayIndex: 0,
      slot: 1,
      subject: "Math",
      time: "08:30",
      homework: "Page 12",
      completed: false,
      grade: "A",
      teacherSigned: false,
      teacherInitials: "",
      createdAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 2000),
    })
  );
});

test("Owner can create, update, query, and delete diary entries matching Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const entryRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("entries")
    .doc("2026-12-14_0_1");

  await assertSucceeds(
    entryRef.set({
      userId: ALICE_UID,
      weekId: "2026-12-14",
      dayIndex: 0,
      slot: 1,
      subject: "Math",
      time: "08:30",
      homework: "Exercises 1-5",
      completed: false,
      grade: "A",
      gradeNumeric: 95,
      teacherSigned: true,
      teacherInitials: "M.K.",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update mirroring Kotlin toggleEntryCompleted
  await assertSucceeds(
    entryRef.update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Exact repository queries
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .where("weekId", "==", "2026-12-14")
      .get()
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("entries").get());

  // Reject immutable field mutation
  await assertFails(
    entryRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject extra ghost field / @DocumentId id key
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("2026-12-14_0_2")
      .set({
        id: "2026-12-14_0_2",
        userId: ALICE_UID,
        weekId: "2026-12-14",
        dayIndex: 0,
        slot: 2,
        subject: "History",
        time: "09:25",
        homework: "Read ch. 3",
        completed: false,
        grade: "",
        teacherSigned: false,
        teacherInitials: "",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("2026-12-14_0_3")
      .set({
        userId: ALICE_UID,
        weekId: "2026-12-14",
        dayIndex: 0,
        slot: 3,
        subject: "Physics",
        time: "",
        homework: "",
        completed: false,
        grade: "",
        teacherSigned: false,
        teacherInitials: "",
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  await assertSucceeds(entryRef.delete());
});

test("Cross-user access to another student's diary is denied", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("weeks")
      .doc("2026-12-14")
      .set({
        userId: BOB_UID,
        monthLabel: "DECEMBER",
        yearLabel: "2026",
        notes: "Bob's private notes",
        homeroomSignature: "",
        homeroomSignedAt: "",
        homeroomInk: "",
        parentSignature: "",
        parentSignedAt: "",
        parentInk: "",
        createdAt: created,
        updatedAt: created,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("weeks").doc("2026-12-14").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("weeks").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("weeks")
      .doc("2026-12-14")
      .update({ notes: "Hijacked", updatedAt: new Date(Date.now() - 1000) })
  );
});

test("Owner can manage weekly notes/signatures and schedule slots", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const weekRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("weeks")
    .doc("2026-12-14");
  await assertSucceeds(
    weekRef.set({
      userId: ALICE_UID,
      monthLabel: "DECEMBER",
      yearLabel: "2026",
      notes: "Bring lab coat on Wednesday",
      homeroomSignature: "",
      homeroomSignedAt: "",
      homeroomInk: "",
      parentSignature: "",
      parentSignedAt: "",
      parentInk: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    weekRef.update({
      parentSignature: "A. Smith",
      parentSignedAt: "Dec 19, 2026",
      parentInk: "0.100,0.500 0.250,0.400 0.400,0.550",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const slotRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("schedule")
    .doc("0_1");
  await assertSucceeds(
    slotRef.set({
      userId: ALICE_UID,
      dayIndex: 0,
      slot: 1,
      subject: "English",
      time: "08:30",
      room: "102",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("schedule").doc("0_9").set({
      userId: ALICE_UID,
      dayIndex: 0,
      slot: 9,
      subject: "Invalid Slot",
      time: "",
      room: "",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Owner can manage My School profile; cross-user and unauthenticated denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = new Date(Date.now() - 10000);

  const profileRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("profile")
    .doc("info");

  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      fullName: "Sample Student",
      schoolNumber: "42",
      classroom: "5A",
      schoolPhone: "+1 555 0100",
      schoolAddress: "123 Main St",
      district: "Central",
      clinic: "City Clinic #1",
      bloodType: "O+",
      homeAddress: "456 Oak Ave",
      homePhone: "+1 555 0199",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    profileRef.update({
      classroom: "5B",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Unauthenticated and cross-user denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("profile").doc("info").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("profile").doc("info").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("profile").doc("info").update({
      fullName: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt change
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
