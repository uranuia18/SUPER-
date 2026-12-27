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
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function sampleQuestions() {
  return [
    { prompt: "table", germanWord: "Tisch", options: ["der", "die", "das"], correctIndex: 0, explanation: "der Tisch" },
    { prompt: "lamp", germanWord: "Lampe", options: ["der", "die", "das"], correctIndex: 1, explanation: "die Lampe" },
    { prompt: "book", germanWord: "Buch", options: ["der", "die", "das"], correctIndex: 2, explanation: "das Buch" },
  ];
}

function makeRoom(hostUid, hostName, created) {
  return {
    hostUid,
    hostName,
    title: "Berlin Speed Match",
    mode: "ARTICLE_RUSH",
    level: "A1",
    languageCode: "en",
    status: "WAITING",
    questionCount: 3,
    questions: sampleQuestions(),
    playerUids: [hostUid],
    playerStates: {
      [hostUid]: {
        uid: hostUid,
        displayName: hostName,
        score: 0,
        correctCount: 0,
        answeredCount: 0,
        streak: 0,
        bestStreak: 0,
        completed: false,
      },
    },
    createdAt: created,
    updatedAt: created,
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

test("Unauthenticated users cannot read or write profiles or challenge rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("challenge_rooms").doc("BERL1N").get());
  await assertFails(unauthDb.collection("challenge_rooms").doc("BERL1N").set(makeRoom(ALICE_UID, "Alice", now)));
  await assertFails(unauthDb.collection("challenge_rooms").get());
});

test("User profile enforces owner-only access and forbids list scraping", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      wins: 0,
      matchesPlayed: 0,
      totalPoints: 0,
      bestStreak: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      wins: 5, // cannot exceed matchesPlayed (0)
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000), // immutable
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Challenge room create, join, progress, tamper rejection, and terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const later = new Date(Date.now() - 1000);

  // Invalid room code rejected
  await assertFails(aliceDb.collection("challenge_rooms").doc("bad").set(makeRoom(ALICE_UID, "Alice", created)));

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("challenge_rooms").doc("FUTUR1").set(makeRoom(ALICE_UID, "Alice", new Date(Date.now() + 60000)))
  );

  // Valid create
  await assertSucceeds(aliceDb.collection("challenge_rooms").doc("BERL1N").set(makeRoom(ALICE_UID, "Alice", created)));

  // Extra @DocumentId 'id' field rejected on create
  const withId = { ...makeRoom(ALICE_UID, "Alice", created), id: "EXTRA1" };
  await assertFails(aliceDb.collection("challenge_rooms").doc("EXTRA1").set(withId));

  // Bob joins with valid initial zero state
  await assertSucceeds(
    bobDb.collection("challenge_rooms").doc("BERL1N").update({
      playerUids: [ALICE_UID, BOB_UID],
      [`playerStates.${BOB_UID}`]: {
        uid: BOB_UID,
        displayName: "Bob",
        score: 0,
        correctCount: 0,
        answeredCount: 0,
        streak: 0,
        bestStreak: 0,
        completed: false,
      },
      status: "ACTIVE",
      updatedAt: later,
    })
  );

  // Filtered list succeeds for member Alice, fails unfiltered
  await assertSucceeds(aliceDb.collection("challenge_rooms").where("playerUids", "array-contains", ALICE_UID).get());
  await assertFails(aliceDb.collection("challenge_rooms").get());

  // Bob updates ONLY his own score
  await assertSucceeds(
    bobDb.collection("challenge_rooms").doc("BERL1N").update({
      [`playerStates.${BOB_UID}`]: {
        uid: BOB_UID,
        displayName: "Bob",
        score: 140,
        correctCount: 1,
        answeredCount: 1,
        streak: 1,
        bestStreak: 1,
        completed: false,
      },
      updatedAt: later,
    })
  );

  // Bob cannot tamper with Alice's score
  await assertFails(
    bobDb.collection("challenge_rooms").doc("BERL1N").update({
      [`playerStates.${ALICE_UID}`]: {
        uid: ALICE_UID,
        displayName: "Alice",
        score: 999,
        correctCount: 1,
        answeredCount: 1,
        streak: 1,
        bestStreak: 1,
        completed: false,
      },
      updatedAt: later,
    })
  );

  // Bob cannot close room (host only)
  await assertFails(
    bobDb.collection("challenge_rooms").doc("BERL1N").update({
      status: "CLOSED",
      updatedAt: later,
    })
  );

  // Alice closes room
  await assertSucceeds(
    aliceDb.collection("challenge_rooms").doc("BERL1N").update({
      status: "CLOSED",
      updatedAt: later,
    })
  );

  // Terminal state lock prevents Charlie from joining closed room
  await assertFails(
    charlieDb.collection("challenge_rooms").doc("BERL1N").update({
      playerUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      [`playerStates.${CHARLIE_UID}`]: {
        uid: CHARLIE_UID,
        displayName: "Charlie",
        score: 0,
        correctCount: 0,
        answeredCount: 0,
        streak: 0,
        bestStreak: 0,
        completed: false,
      },
      status: "ACTIVE",
      updatedAt: later,
    })
  );
});
