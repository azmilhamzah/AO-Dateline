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

test("Unauthenticated user cannot read or write tasks or settings", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      title: "Skrip Finas",
      priority: "A",
      deadlineEpochMillis: 1798156800000,
      deadlineLabel: "25 Dec",
      notes: "",
      completed: false,
      sortOrder: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("meta").doc("settings").get()
  );
});

test("Owner can list empty tasks, create task, update priority/deadline/completion, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const tasksRef = aliceDb.collection("users").doc(ALICE_UID).collection("tasks");

  await assertSucceeds(tasksRef.get());

  const created = new Date(Date.now() - 10000);
  await assertSucceeds(
    tasksRef.doc("task_finas").set({
      userId: ALICE_UID,
      title: "Skrip Finas",
      priority: "A",
      deadlineEpochMillis: 1798156800000,
      deadlineLabel: "25 Dec",
      notes: "Semakan akhir",
      completed: false,
      sortOrder: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Manual priority button update
  await assertSucceeds(
    tasksRef.doc("task_finas").update({
      priority: "B",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Deadline change with crossed-out previous label
  await assertSucceeds(
    tasksRef.doc("task_finas").update({
      deadlineEpochMillis: 1798502400000,
      deadlineLabel: "29 Dec",
      previousDeadlineLabel: "25 Dec",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Complete toggle
  await assertSucceeds(
    tasksRef.doc("task_finas").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(tasksRef.doc("task_finas").delete());
});

test("Rejects invalid priority, @DocumentId 'id' leak, shadow field, future timestamp, and immutable createdAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const tasksRef = aliceDb.collection("users").doc(ALICE_UID).collection("tasks");
  const past = new Date(Date.now() - 5000);

  await assertFails(
    tasksRef.doc("bad_prio").set({
      userId: ALICE_UID,
      title: "DOSM",
      priority: "Z",
      deadlineEpochMillis: 1798502400000,
      notes: "",
      completed: false,
      sortOrder: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    tasksRef.doc("bad_id_field").set({
      id: "bad_id_field",
      userId: ALICE_UID,
      title: "DOSM",
      priority: "C",
      deadlineEpochMillis: 1798502400000,
      notes: "",
      completed: false,
      sortOrder: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    tasksRef.doc("shadow_field").set({
      userId: ALICE_UID,
      title: "DOSM",
      priority: "C",
      deadlineEpochMillis: 1798502400000,
      notes: "",
      completed: false,
      sortOrder: 0,
      isAdmin: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    tasksRef.doc("future_ts").set({
      userId: ALICE_UID,
      title: "DOSM",
      priority: "C",
      deadlineEpochMillis: 1798502400000,
      notes: "",
      completed: false,
      sortOrder: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: past,
    })
  );

  await assertSucceeds(
    tasksRef.doc("valid_doc").set({
      userId: ALICE_UID,
      title: "Angkasa",
      priority: "D",
      deadlineEpochMillis: 1799971200000,
      notes: "",
      completed: false,
      sortOrder: 3,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    tasksRef.doc("valid_doc").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation: Alice cannot read or modify Bob's tasks or meta", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).collection("tasks").doc("bob_task").set({
      userId: BOB_UID,
      title: "Doku Qurban",
      priority: "B",
      deadlineEpochMillis: 1798675200000,
      notes: "",
      completed: false,
      sortOrder: 1,
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("tasks").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("tasks").doc("bob_task").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("tasks").doc("bob_task").update({
      priority: "A",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("meta").doc("settings").set({
      userId: BOB_UID,
      seeded: true,
      sfxEnabled: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and update meta/settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const settingsRef = aliceDb.collection("users").doc(ALICE_UID).collection("meta").doc("settings");
  const past = new Date(Date.now() - 3000);

  await assertSucceeds(
    settingsRef.set({
      userId: ALICE_UID,
      seeded: true,
      sfxEnabled: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    settingsRef.update({
      sfxEnabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("meta").doc("other").set({
      userId: ALICE_UID,
      seeded: true,
      sfxEnabled: true,
      createdAt: past,
      updatedAt: past,
    })
  );
});
