const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_1";
const BOB = "bob_uid_2";
const EVE = "eve_uid_3";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function validProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Aarav",
    playerName: "Aarav Striker",
    careerRuns: 120,
    careerWickets: 4,
    matchesPlayed: 3,
    playerLevel: 2,
    xp: 260,
    preferredTeam: "IND",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRoom(code, hostUid, ts) {
  return {
    roomCode: code,
    hostUid,
    hostName: "Alice",
    guestUid: "",
    guestName: "",
    participantUids: [hostUid],
    status: "WAITING",
    format: "T20",
    overs: 2,
    turnUid: hostUid,
    hostScore: 0,
    hostWickets: 0,
    guestScore: 0,
    guestWickets: 0,
    ballsPlayed: 0,
    lastBallSummary: "Waiting...",
    winnerUid: "",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users are denied everywhere", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("users").doc(ALICE).get());
  await assertFails(unauth.collection("users").doc(ALICE).set(validProfile(ALICE, ts)));
  await assertFails(unauth.collection("matches").doc("ABC234").set(validRoom("ABC234", ALICE, ts)));
  await assertFails(unauth.collection("leaderboard").where("rating", ">=", 0).get());
});

test("User profile enforces ownership, immutable createdAt, and blocks ghost fields", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(alice.collection("users").doc(ALICE).set(validProfile(ALICE, created)));
  await assertSucceeds(alice.collection("users").doc(ALICE).update({
    careerRuns: 150,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Cross-user denied
  await assertFails(bob.collection("users").doc(ALICE).get());
  await assertFails(bob.collection("users").doc(ALICE).update({ careerRuns: 999 }));

  // Future timestamp denied
  await assertFails(alice.collection("users").doc(ALICE).update({
    updatedAt: new Date(Date.now() + 60000),
  }));

  // Immutable createdAt mutation denied
  await assertFails(alice.collection("users").doc(ALICE).update({
    createdAt: new Date(Date.now() - 500),
    updatedAt: new Date(Date.now() - 500),
  }));

  // Ghost field denied
  await assertFails(bob.collection("users").doc(BOB).set({
    ...validProfile(BOB, created),
    isAdmin: true,
  }));
});

test("OnlineRoom create, guest join, play ball, terminal lock, and filtered list query", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const eve = testEnv.authenticatedContext(EVE).firestore();
  const created = new Date(Date.now() - 5000);

  // Alice creates WAITING room
  await assertSucceeds(alice.collection("matches").doc("CRK123").set(validRoom("CRK123", ALICE, created)));

  // Filtered list query matches Kotlin repository
  await assertSucceeds(alice.collection("matches").where("participantUids", "array-contains", ALICE).get());
  // Unfiltered list query fails
  await assertFails(alice.collection("matches").get());

  // Bob joins room
  await assertSucceeds(bob.collection("matches").doc("CRK123").update({
    guestUid: BOB,
    guestName: "Bob",
    participantUids: [ALICE, BOB],
    status: "ACTIVE",
    lastBallSummary: "Bob joined!",
    updatedAt: new Date(Date.now() - 2000),
  }));

  // Eve (non-participant) cannot read or update active room
  await assertFails(eve.collection("matches").doc("CRK123").get());
  await assertFails(eve.collection("matches").doc("CRK123").update({
    ballsPlayed: 1,
    hostScore: 6,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Alice plays a ball and finishes match
  await assertSucceeds(alice.collection("matches").doc("CRK123").update({
    hostScore: 6,
    hostWickets: 0,
    guestScore: 0,
    guestWickets: 0,
    ballsPlayed: 1,
    turnUid: BOB,
    status: "FINISHED",
    winnerUid: ALICE,
    lastBallSummary: "SIX!",
    updatedAt: new Date(Date.now() - 500),
  }));

  // Terminal state lock blocks updates after FINISHED
  await assertFails(bob.collection("matches").doc("CRK123").update({
    guestScore: 6,
    ballsPlayed: 2,
    updatedAt: new Date(Date.now() - 100),
  }));
});

test("Leaderboard enforces owner writes and authenticated reads", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const ts = new Date(Date.now() - 1000);

  await assertSucceeds(alice.collection("leaderboard").doc(ALICE).set({
    userId: ALICE,
    displayName: "Alice",
    rating: 1200,
    runs: 120,
    wickets: 4,
    level: 2,
    updatedAt: ts,
  }));

  await assertSucceeds(bob.collection("leaderboard").where("rating", ">=", 0).get());
  await assertFails(bob.collection("leaderboard").doc(ALICE).update({ rating: 9999 }));
});
