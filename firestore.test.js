const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_rd_01";
const BOB_UID = "bob_rd_02";
const CAROL_UID = "carol_rd_03";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserProfile(uid, now) {
  return {
    userId: uid,
    displayName: "El Tigre RD",
    country: "RD",
    skillLevel: "Colmadero",
    coins: 250,
    wins: 5,
    losses: 2,
    capicuas: 1,
    zapateras: 0,
    eloRating: 1120,
    streakDays: 2,
    lastClaimEpochDay: 20400,
    storyStageUnlocked: 2,
    textScaleKey: "normal",
    numberScaleKey: "large",
    tileStyleKey: "ivory",
    tableThemeKey: "colmadon_green",
    musicEnabled: true,
    sfxEnabled: true,
    musicVolume: 0.6,
    capicuaRule: true,
    zapateraRule: true,
    mesaGrandeRule: true,
    targetScore: 200,
    createdAt: now,
    updatedAt: now,
  };
}

function validRoom(hostUid, now) {
  return {
    roomCode: "RD6601",
    hostId: hostUid,
    hostName: "El Tigre RD",
    status: "waiting",
    maxPlayers: 4,
    memberUids: [hostUid],
    memberNames: ["El Tigre RD"],
    capicuaEnabled: true,
    zapateraEnabled: true,
    mesaGrandeEnabled: true,
    targetScore: 200,
    boardTiles: [],
    leftEnd: -1,
    rightEnd: -1,
    currentTurnIndex: 0,
    hands: { "0": ["6-6", "6-5"] },
    teamAScore: 0,
    teamBScore: 0,
    roundNumber: 1,
    passStreak: 0,
    lastAction: "Sala creada",
    winnerTeam: "",
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated requests are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, past)));
  await assertFails(unauth.collection("leaderboard").where("eloRating", ">=", 0).get());
  await assertFails(unauth.collection("rooms").where("status", "==", "waiting").get());
  await assertFails(unauth.collection("colmadon_chat").where("channel", "==", "colmadon").get());
});

test("User profile & match history enforce owner isolation and schema validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, created))
  );

  // Partial update preserving createdAt succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      wins: 6,
      coins: 300,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field or future timestamp fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user access fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ coins: 9999 }));

  // Match subcollection create & list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m1").set({
      userId: ALICE_UID,
      mode: "bots",
      nosotrosScore: 205,
      ellosScore: 90,
      won: true,
      capicuaCount: 1,
      zapatera: false,
      summary: "Victoria con Capicúa",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("matches").get()
  );
});

test("Leaderboard & Tournament queries align 1:1 with security rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "El Tigre RD",
      country: "RD",
      skillLevel: "Colmadero",
      eloRating: 1120,
      wins: 5,
      capicuas: 1,
      zapateras: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob cannot overwrite Alice's leaderboard entry
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({ eloRating: 9999 })
  );

  // Filtered query succeeds, unfiltered query fails
  await assertSucceeds(
    bobDb.collection("leaderboard").where("eloRating", ">=", 0).get()
  );
  await assertFails(bobDb.collection("leaderboard").get());

  // Weekly tournament entry
  await assertSucceeds(
    aliceDb.collection("tournament_entries").doc("2026-W49_" + ALICE_UID).set({
      userId: ALICE_UID,
      weekId: "2026-W49",
      displayName: "El Tigre RD",
      country: "RD",
      points: 180,
      matchesPlayed: 3,
      capicuaBonusCount: 1,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    bobDb.collection("tournament_entries").where("weekId", "==", "2026-W49").get()
  );
  await assertFails(bobDb.collection("tournament_entries").get());
});

test("Multiplayer rooms, joining, terminal locking, room chat, and Colmadon chat", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const past = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").set(validRoom(ALICE_UID, past))
  );

  // Waiting rooms query succeeds, unfiltered rooms query fails
  await assertSucceeds(
    bobDb.collection("rooms").where("status", "==", "waiting").get()
  );
  await assertFails(bobDb.collection("rooms").get());

  // Bob joins waiting room
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: ["El Tigre RD", "La Dama PR"],
      status: "playing",
      lastAction: "La Dama PR entró a la mesa",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Carol (non-member) cannot read or modify playing room
  await assertFails(carolDb.collection("rooms").doc("room_1").get());
  await assertFails(
    carolDb.collection("rooms").doc("room_1").update({
      lastAction: "Hack",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Room chat by member succeeds, non-member fails
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").collection("messages").doc("msg1").set({
      roomId: "room_1",
      authorId: BOB_UID,
      authorName: "La Dama PR",
      text: "¡Salida por la doble seis!",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: new Date(Date.now() - 1500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").collection("messages")
      .where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    carolDb.collection("rooms").doc("room_1").collection("messages").doc("msg1").get()
  );
  await assertFails(
    carolDb.collection("rooms").doc("room_1").collection("messages").get()
  );
  await assertFails(
    carolDb.collection("rooms").doc("room_1").collection("messages")
      .where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Terminal state lock: finished room cannot be updated
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").update({
      status: "finished",
      winnerTeam: "A",
      teamAScore: 200,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("rooms").doc("room_1").update({
      teamAScore: 250,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Global Colmadón chat
  await assertSucceeds(
    aliceDb.collection("colmadon_chat").doc("c1").set({
      authorId: ALICE_UID,
      authorName: "El Tigre RD",
      country: "RD",
      text: "¿Quién se apunta para un dominó callejero?",
      channel: "colmadon",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("colmadon_chat").where("channel", "==", "colmadon").get()
  );
});
