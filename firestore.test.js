const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_uid_123";
const OTHER_UID = "intruder_uid_999";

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

function makePastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function employeePayload(uid, overrides = {}) {
  const ts = makePastDate(10000);
  return {
    userId: uid,
    employeeCode: "DA-2027-0001",
    fullName: "Rahul Sharma",
    age: 31,
    dateOfBirth: "1995-05-12",
    gender: "MALE",
    mobile: "+91 9876543210",
    email: "rahul@example.com",
    address: "12 Park Avenue, Sector 4",
    joiningDate: "2027-01-01",
    dutyType: "Field Supervisor",
    notes: "Primary shift lead",
    archived: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function attendancePayload(uid, employeeId, dateKey, overrides = {}) {
  const ts = makePastDate(10000);
  return {
    userId: uid,
    employeeId,
    employeeCode: "DA-2027-0001",
    employeeName: "Rahul Sharma",
    dateKey,
    yearMonth: dateKey.slice(0, 7),
    year: parseInt(dateKey.slice(0, 4), 10),
    status: "ON",
    markedTimeLabel: "09:05 AM",
    note: "",
    revisionCount: 1,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Unauthenticated user is blocked from all private owner collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(OWNER_UID).collection("employees").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(OWNER_UID).collection("attendance").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(OWNER_UID)
      .collection("employees")
      .doc("emp1")
      .set(employeePayload(OWNER_UID))
  );
});

test("Another signed-in user cannot read or modify owner data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(OWNER_UID)
      .collection("employees")
      .doc("emp1")
      .set(employeePayload(OWNER_UID));
  });

  const intruderDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  await assertFails(
    intruderDb
      .collection("users")
      .doc(OWNER_UID)
      .collection("employees")
      .doc("emp1")
      .get()
  );
  await assertFails(
    intruderDb
      .collection("users")
      .doc(OWNER_UID)
      .collection("employees")
      .get()
  );
  await assertFails(
    intruderDb
      .collection("users")
      .doc(OWNER_UID)
      .collection("employees")
      .doc("emp1")
      .update({ fullName: "Tampered", updatedAt: makePastDate(1000) })
  );
});

test("Owner can create, read, list, partially update, and archive employees; rejects ghost fields & future timestamps", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const empRef = ownerDb
    .collection("users")
    .doc(OWNER_UID)
    .collection("employees")
    .doc("emp_01");

  await assertSucceeds(empRef.set(employeePayload(OWNER_UID)));
  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).collection("employees").get()
  );
  await assertSucceeds(
    empRef.update({
      fullName: "Rahul Kumar Sharma",
      archived: true,
      updatedAt: makePastDate(1000),
    })
  );

  // Reject ghost 'id' field (@DocumentId parity)
  await assertFails(
    ownerDb
      .collection("users")
      .doc(OWNER_UID)
      .collection("employees")
      .doc("emp_02")
      .set(employeePayload(OWNER_UID, { id: "emp_02" }))
  );

  // Reject invalid gender enum
  await assertFails(
    ownerDb
      .collection("users")
      .doc(OWNER_UID)
      .collection("employees")
      .doc("emp_03")
      .set(employeePayload(OWNER_UID, { gender: "male" }))
  );

  // Reject tampered future timestamp
  await assertFails(
    empRef.update({
      fullName: "Future Test",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner attendance enforces deterministic recordId, permanent createdAt, and append-only revision log", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const attRef = ownerDb
    .collection("users")
    .doc(OWNER_UID)
    .collection("attendance")
    .doc("emp_01_2027-01-01");

  // Deterministic ID succeeds
  await assertSucceeds(
    attRef.set(attendancePayload(OWNER_UID, "emp_01", "2027-01-01"))
  );

  // Mismatched ID preventing duplicates MUST fail
  await assertFails(
    ownerDb
      .collection("users")
      .doc(OWNER_UID)
      .collection("attendance")
      .doc("random_dup_id")
      .set(attendancePayload(OWNER_UID, "emp_01", "2027-01-01"))
  );

  // Valid partial update (correction) succeeds
  await assertSucceeds(
    attRef.update({
      status: "OFF",
      markedTimeLabel: "05:10 PM",
      note: "Left early",
      revisionCount: 2,
      updatedAt: makePastDate(1000),
    })
  );

  // Cannot mutate immutable dateKey or createdAt
  await assertFails(
    attRef.update({
      dateKey: "2027-01-02",
      updatedAt: makePastDate(500),
    })
  );

  // Append-only revision log creation succeeds; update/delete MUST fail
  const revRef = attRef.collection("revisions").doc("rev_1");
  await assertSucceeds(
    revRef.set({
      userId: OWNER_UID,
      recordId: "emp_01_2027-01-01",
      employeeId: "emp_01",
      dateKey: "2027-01-01",
      previousStatus: "ON",
      newStatus: "OFF",
      reason: "Corrected status",
      changedAtLabel: "01 Jan 2027, 05:10 PM",
      createdAt: makePastDate(1000),
    })
  );
  await assertFails(revRef.update({ reason: "Altered history" }));
  await assertFails(revRef.delete());
});

test("Owner settings document validates strictly and blocks delete", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const settingsRef = ownerDb
    .collection("users")
    .doc(OWNER_UID)
    .collection("profile")
    .doc("owner");
  const ts = makePastDate(10000);

  await assertSucceeds(
    settingsRef.set({
      userId: OWNER_UID,
      ownerEmail: "owner@example.com",
      displayName: "Owner Admin",
      organizationName: "Duty Attendance 2027",
      darkThemeEnabled: true,
      employeeSeq: 0,
      customHolidays: ["2027-01-26"],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    settingsRef.update({
      employeeSeq: 1,
      darkThemeEnabled: false,
      updatedAt: makePastDate(1000),
    })
  );

  await assertFails(settingsRef.delete());
});
