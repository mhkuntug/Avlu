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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

async function seedChat(
  db,
  chatId = "chat_1",
  memberUids = [ALICE_UID, BOB_UID],
  createdBy = ALICE_UID,
  extra = {}
) {
  const now = new Date(Date.now() - 5000);
  await db
    .collection("chats")
    .doc(chatId)
    .set({
      memberUids,
      title: "Ayşe & Mert",
      kind: memberUids.length > 2 ? "group" : "direct",
      createdBy,
      themeId: "sage",
      bubbleStyle: "soft",
      pattern: "arches",
      cornerRadius: 20,
      gardenSparkles: 25,
      gardenMood: "day",
      createdAt: now,
      updatedAt: now,
      ...extra,
    });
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

test("Unauthenticated users cannot read or write chats or profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("chats").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("phoneIndex").doc("a".repeat(64)).get()
  );
});

test("PII Isolation: private info readable only by owner", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("private")
      .doc("info")
      .set({
        userId: ALICE_UID,
        email: "alice@example.com",
        phoneNumber: "+905551112233",
        phoneHash: "a".repeat(64),
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("private")
      .doc("info")
      .get()
  );

  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("private")
      .doc("info")
      .get()
  );
});

test("PhoneIndex enforces SHA-256 hex IDs, allows exact get lookup, and blocks scraping", async () => {
  const now = new Date(Date.now() - 2000);
  const hash = "b".repeat(64);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Reject non-SHA-256 IDs
  await assertFails(
    aliceDb.collection("phoneIndex").doc("not_a_sha256_hash").set({
      userId: ALICE_UID,
      displayName: "Ayşe",
      avatarColorHex: "#4F6D5A",
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("phoneIndex").doc("12345").get());

  await assertSucceeds(
    aliceDb.collection("phoneIndex").doc(hash).set({
      userId: ALICE_UID,
      displayName: "Ayşe",
      avatarColorHex: "#4F6D5A",
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("phoneIndex").doc(hash).get());
  await assertFails(bobDb.collection("phoneIndex").get());
  await assertFails(
    bobDb.collection("phoneIndex").doc(hash).update({
      displayName: "Hijacked",
      updatedAt: now,
    })
  );
});

test("Shared chat theme syncs across both members and blocks outsiders", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await seedChat(aliceDb, "chat_1", [ALICE_UID, BOB_UID], ALICE_UID);

  // Bob (member) updates shared theme -> succeeds!
  await assertSucceeds(
    bobDb.collection("chats").doc("chat_1").update({
      themeId: "warm_earth",
      bubbleStyle: "pill",
      pattern: "leaves",
      cornerRadius: 24,
      themeUpdatedBy: "Mert",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Charlie (non-member) cannot read or update
  await assertFails(charlieDb.collection("chats").doc("chat_1").get());
  await assertFails(
    charlieDb.collection("chats").doc("chat_1").update({
      themeId: "night_ink",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Filtered ordered query matches Kotlin repository
  await assertSucceeds(
    bobDb
      .collection("chats")
      .where("memberUids", "array-contains", BOB_UID)
      .orderBy("updatedAt", "desc")
      .limit(50)
      .get()
  );
  // Unfiltered query denied
  await assertFails(bobDb.collection("chats").get());
});

test("Member list hardening: only creator manages members; non-creator can only leave", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 4000);

  await seedChat(aliceDb, "chat_members", [ALICE_UID, BOB_UID], ALICE_UID);
  await assertSucceeds(
    bobDb
      .collection("chats")
      .doc("chat_members")
      .collection("messages")
      .doc("m_bob")
      .set({
        memberUids: [ALICE_UID, BOB_UID],
        senderId: BOB_UID,
        senderName: "Mert",
        type: "text",
        ciphertext: "aGVsbG8=",
        iv: "MTIzNDU2Nzg5MDEy",
        createdAt: now,
      })
  );

  // Non-creator Bob cannot add Charlie
  await assertFails(
    bobDb.collection("chats").doc("chat_members").update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  // Non-creator Bob cannot remove creator Alice
  await assertFails(
    bobDb.collection("chats").doc("chat_members").update({
      memberUids: [BOB_UID],
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  // Creator Alice cannot remove herself
  await assertFails(
    aliceDb.collection("chats").doc("chat_members").update({
      memberUids: [BOB_UID],
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  // Creator Alice CAN add Charlie
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_members").update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      updatedAt: new Date(Date.now() - 1500),
    })
  );
  // Non-creator Bob CAN leave chat (removing only self)
  await assertSucceeds(
    bobDb.collection("chats").doc("chat_members").update({
      memberUids: [ALICE_UID, CHARLIE_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // After leaving, Bob immediately loses get/list access to chat and messages
  await assertFails(bobDb.collection("chats").doc("chat_members").get());
  await assertFails(
    bobDb
      .collection("chats")
      .doc("chat_members")
      .collection("messages")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );
});

test("Starter courtyard chat creates atomically in a single WriteBatch and blocks others", async () => {
  const longUid = "yqfZqMg1srXZIcQL0t1RyAJqvf02";
  const starterId = "avlu_home_" + longUid.slice(0, 24);
  const ownerDb = testEnv.authenticatedContext(longUid).firestore();
  const otherDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Owner can check existence before doc exists
  await assertSucceeds(ownerDb.collection("chats").doc(starterId).get());
  // Other user cannot probe owner's starter chat
  await assertFails(otherDb.collection("chats").doc(starterId).get());

  // Atomic batch matching AvluRepository.ensureStarterCourtyardChat
  const chatRef = ownerDb.collection("chats").doc(starterId);
  const batch = ownerDb.batch();
  batch.set(chatRef, {
    memberUids: [longUid],
    title: "Ortak Avlu",
    kind: "group",
    createdBy: longUid,
    lastMessagePreview: "İlk tohumunu ek",
    lastMessageSenderId: longUid,
    lastMessageType: "system",
    themeId: "sage",
    bubbleStyle: "soft",
    pattern: "arches",
    cornerRadius: 20,
    themeUpdatedBy: "Test",
    avatarColorHex: "#4F6D5A",
    encryptionKeyHint: "abc123def456",
    gardenSparkles: 60,
    gardenMood: "auto",
    gardenLastAction: "Test bahçeyi açtı",
    createdAt: now,
    updatedAt: now,
  });
  batch.set(chatRef.collection("messages").doc("welcome_1"), {
    memberUids: [longUid],
    senderId: longUid,
    senderName: "Avlu",
    type: "text",
    ciphertext: "d2VsY29tZQ==",
    iv: "MTIzNDU2Nzg5MDEy",
    createdAt: now,
  });
  batch.set(chatRef.collection("gardenPlots").doc("plot_7"), {
    memberUids: [longUid],
    slotIndex: 7,
    soilState: "fertile",
    species: "lavender",
    stage: 2,
    hydration: 80,
    waterCount: 3,
    plantedBy: "Test",
    lastWateredBy: "Test",
    lastWateredAt: now,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(chatRef.collection("gardenPlots").doc("plot_8"), {
    memberUids: [longUid],
    slotIndex: 8,
    soilState: "tilled",
    species: "daisy",
    stage: 3,
    hydration: 86,
    waterCount: 5,
    plantedBy: "Test",
    lastWateredBy: "Test",
    lastWateredAt: now,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(chatRef.collection("gardenDecor").doc("decor_starter_1"), {
    memberUids: [longUid],
    accessoryId: "lantern",
    posX: 0.34,
    posY: 0.31,
    placedBy: "Test",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Owner can read; other user still denied
  await assertSucceeds(ownerDb.collection("chats").doc(starterId).get());
  await assertFails(otherDb.collection("chats").doc(starterId).get());
  await assertFails(
    otherDb.collection("chats").doc(starterId).collection("gardenPlots").doc("plot_99").get()
  );
});

test("Encrypted messages & garden plots honor parent chat membership and support ordered queries", async () => {
  const now = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await seedChat(aliceDb, "chat_1", [ALICE_UID, BOB_UID], ALICE_UID);

  // Outsider Charlie cannot inject docs claiming his own memberUids under Alice & Bob's chat
  await assertFails(
    charlieDb
      .collection("chats")
      .doc("chat_1")
      .collection("messages")
      .doc("spoof_msg")
      .set({
        memberUids: [CHARLIE_UID],
        senderId: CHARLIE_UID,
        senderName: "Charlie",
        type: "text",
        ciphertext: "c3Bvb2Y=",
        iv: "MTIzNDU2Nzg5MDEy",
        createdAt: now,
      })
  );
  await assertFails(
    charlieDb
      .collection("chats")
      .doc("chat_1")
      .collection("gardenPlots")
      .doc("plot_99")
      .get()
  );
  await assertFails(
    charlieDb
      .collection("chats")
      .doc("chat_1")
      .collection("gardenPets")
      .doc("pet_missing")
      .get()
  );

  // Order-insensitive memberUids match on create
  await assertSucceeds(
    aliceDb
      .collection("chats")
      .doc("chat_1")
      .collection("messages")
      .doc("msg_1")
      .set({
        memberUids: [BOB_UID, ALICE_UID],
        senderId: ALICE_UID,
        senderName: "Ayşe",
        type: "text",
        ciphertext: "dGVzdC1jaXBoZXI=",
        iv: "MTIzNDU2Nzg5MDEy",
        createdAt: now,
      })
  );

  await assertSucceeds(
    bobDb
      .collection("chats")
      .doc("chat_1")
      .collection("messages")
      .where("memberUids", "array-contains", BOB_UID)
      .orderBy("createdAt", "desc")
      .limit(50)
      .get()
  );
  await assertFails(
    charlieDb
      .collection("chats")
      .doc("chat_1")
      .collection("messages")
      .where("memberUids", "array-contains", CHARLIE_UID)
      .get()
  );

  // Shared garden plot: Alice plants, Bob waters
  await assertSucceeds(
    aliceDb
      .collection("chats")
      .doc("chat_1")
      .collection("gardenPlots")
      .doc("plot_0")
      .set({
        memberUids: [ALICE_UID, BOB_UID],
        slotIndex: 0,
        species: "lavender",
        stage: 0,
        hydration: 60,
        waterCount: 1,
        plantedBy: "Ayşe",
        lastWateredBy: "Ayşe",
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    bobDb
      .collection("chats")
      .doc("chat_1")
      .collection("gardenPlots")
      .where("memberUids", "array-contains", BOB_UID)
      .orderBy("slotIndex", "asc")
      .limit(256)
      .get()
  );

  await assertSucceeds(
    bobDb
      .collection("chats")
      .doc("chat_1")
      .collection("gardenPlots")
      .doc("plot_0")
      .update({
        hydration: 100,
        waterCount: 2,
        stage: 1,
        lastWateredBy: "Mert",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("chats")
      .doc("chat_1")
      .collection("gardenPlots")
      .doc("plot_1")
      .set({
        memberUids: [ALICE_UID, BOB_UID],
        slotIndex: 1,
        species: "daisy",
        stage: 0,
        hydration: 50,
        waterCount: 0,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );
});

test("Message reactions isolate per user key and any chat member can delete messages", async () => {
  const now = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await seedChat(aliceDb, "chat_react", [ALICE_UID, BOB_UID], ALICE_UID);
  const aliceMsgRef = aliceDb
    .collection("chats")
    .doc("chat_react")
    .collection("messages")
    .doc("msg_r1");
  const bobMsgRef = bobDb
    .collection("chats")
    .doc("chat_react")
    .collection("messages")
    .doc("msg_r1");
  const charlieMsgRef = charlieDb
    .collection("chats")
    .doc("chat_react")
    .collection("messages")
    .doc("msg_r1");

  await assertSucceeds(
    aliceMsgRef.set({
      memberUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      senderName: "Ayşe",
      type: "text",
      ciphertext: "dGVzdA==",
      iv: "MTIzNDU2Nzg5MDEy",
      createdAt: now,
    })
  );

  // Alice adds her own reaction
  await assertSucceeds(
    aliceMsgRef.update({ [`reactions.${ALICE_UID}`]: "❤️" })
  );
  // Bob adds his own reaction without touching Alice's
  await assertSucceeds(
    bobMsgRef.update({ [`reactions.${BOB_UID}`]: "🔥" })
  );
  // Bob CANNOT overwrite Alice's reaction
  await assertFails(
    bobMsgRef.update({ [`reactions.${ALICE_UID}`]: "👎" })
  );
  // Charlie (outsider) CANNOT react or delete
  await assertFails(
    charlieMsgRef.update({ [`reactions.${CHARLIE_UID}`]: "😂" })
  );
  await assertFails(charlieMsgRef.delete());

  // Bob (chat member) CAN delete Alice's message for everyone
  await assertSucceeds(bobMsgRef.delete());
});

test("Calls enforce participant access, parent chat membership, pagination, and terminal locking", async () => {
  const now = new Date(Date.now() - 3000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await seedChat(aliceDb, "chat_1", [ALICE_UID, BOB_UID], ALICE_UID);

  // Outsider Charlie cannot create a call targeting Alice & Bob's chat
  await assertFails(
    charlieDb.collection("calls").doc("call_spoof").set({
      chatId: "chat_1",
      chatTitle: "Spoof",
      memberUids: [CHARLIE_UID],
      callerId: CHARLIE_UID,
      callerName: "Charlie",
      callType: "voice",
      quality: "hd",
      status: "ringing",
      durationSec: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("calls").doc("call_1").set({
      chatId: "chat_1",
      chatTitle: "Ayşe & Mert",
      memberUids: [ALICE_UID, BOB_UID],
      callerId: ALICE_UID,
      callerName: "Ayşe",
      callType: "video",
      quality: "hd",
      status: "ringing",
      durationSec: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Paginated call history & targeted chatId query
  await assertSucceeds(
    bobDb
      .collection("calls")
      .where("memberUids", "array-contains", BOB_UID)
      .orderBy("createdAt", "desc")
      .limit(50)
      .get()
  );
  await assertSucceeds(
    bobDb
      .collection("calls")
      .where("memberUids", "array-contains", BOB_UID)
      .where("chatId", "==", "chat_1")
      .limit(400)
      .get()
  );

  await assertSucceeds(
    bobDb.collection("calls").doc("call_1").update({
      status: "ended",
      durationSec: 45,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot mutate terminal ended call
  await assertFails(
    aliceDb.collection("calls").doc("call_1").update({
      status: "active",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("6x6 garden plots support tilled/fertile empty soil and gardenAvatars enforce owner writes", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await seedChat(aliceDb, "chat_1", [ALICE_UID, BOB_UID], ALICE_UID);

  // Tilling empty tile #35 (bottom-right corner of 6x6)
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_1").collection("gardenPlots").doc("plot_35").set({
      memberUids: [ALICE_UID, BOB_UID],
      slotIndex: 35,
      soilState: "tilled",
      species: "",
      stage: 0,
      hydration: 0,
      waterCount: 0,
      plantedBy: "Ayşe",
      lastWateredBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice writes her own avatar
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_1").collection("gardenAvatars").doc(ALICE_UID).set({
      memberUids: [ALICE_UID, BOB_UID],
      userId: ALICE_UID,
      displayName: "Ayşe",
      avatarId: "farm_girl",
      offlineRoutine: "study",
      posX: 0.45,
      posY: 0.55,
      facingLeft: false,
      activeAction: "water",
      lastActiveAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob (member) can read Alice's avatar, cannot hijack it
  await assertSucceeds(
    bobDb
      .collection("chats")
      .doc("chat_1")
      .collection("gardenAvatars")
      .where("memberUids", "array-contains", BOB_UID)
      .limit(50)
      .get()
  );
  await assertFails(
    bobDb.collection("chats").doc("chat_1").collection("gardenAvatars").doc(ALICE_UID).update({
      avatarId: "cow_boy",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Charlie (non-member) cannot read or create avatar inside Alice & Bob's chat
  await assertFails(
    charlieDb.collection("chats").doc("chat_1").collection("gardenAvatars").doc(ALICE_UID).get()
  );
  await assertFails(
    charlieDb.collection("chats").doc("chat_1").collection("gardenAvatars").doc(CHARLIE_UID).set({
      memberUids: [CHARLIE_UID],
      userId: CHARLIE_UID,
      displayName: "Charlie",
      avatarId: "farm_boy",
      offlineRoutine: "wander",
      posX: 0.5,
      posY: 0.5,
      facingLeft: false,
      activeAction: "idle",
      lastActiveAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("waterTroughLevel, new avatar actions, and gardenPets routine/mess fields are validated", async () => {
  const now = new Date(Date.now() - 4000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await seedChat(aliceDb, "chat_1", [ALICE_UID, BOB_UID], ALICE_UID, {
    waterTroughLevel: 0.65,
  });

  // Member can refill water trough; out-of-range fails
  await assertSucceeds(
    bobDb.collection("chats").doc("chat_1").update({
      waterTroughLevel: 1.0,
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertFails(
    bobDb.collection("chats").doc("chat_1").update({
      waterTroughLevel: 1.5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // New avatar actions (clean_mess, sit_gazebo, sit_patio) succeed
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_1").collection("gardenAvatars").doc(ALICE_UID).set({
      memberUids: [ALICE_UID, BOB_UID],
      userId: ALICE_UID,
      displayName: "Ayşe",
      avatarId: "cow_girl",
      offlineRoutine: "wander",
      posX: 0.5,
      posY: 0.5,
      facingLeft: false,
      activeAction: "sit_gazebo",
      lastActiveAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_1").collection("gardenAvatars").doc(ALICE_UID).update({
      activeAction: "clean_mess",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Garden pet creation & shared care/routine updates
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_1").collection("gardenPets").doc("pet_1").set({
      memberUids: [ALICE_UID, BOB_UID],
      ownerUid: ALICE_UID,
      species: "dog",
      colorVariant: "honey",
      name: "Pati",
      zone: "garden",
      posX: 0.62,
      posY: 0.58,
      facingLeft: false,
      mood: "happy",
      level: 1,
      energy: 85,
      thirst: 40,
      hygiene: 65,
      routineState: "potty",
      needsClean: true,
      messPosX: 0.72,
      messPosY: 0.63,
      lastPettedAt: now,
      lastCaredAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Member Bob can clean mess & hydrate pet; invalid routineState/range denied
  await assertSucceeds(
    bobDb.collection("chats").doc("chat_1").collection("gardenPets").doc("pet_1").update({
      needsClean: false,
      hygiene: 100,
      routineState: "wander",
      lastCaredAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("chats").doc("chat_1").collection("gardenPets").doc("pet_1").update({
      energy: 150,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    charlieDb.collection("chats").doc("chat_1").collection("gardenPets").doc("pet_1").get()
  );
});

test("Expanded plot slots (<=255), barrels, building offsets, roofs, and bucket actions pass validation", async () => {
  const now = new Date(Date.now() - 4000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await seedChat(aliceDb, "chat_2", [ALICE_UID, BOB_UID], ALICE_UID, {
    title: "Ortak Avlu",
    kind: "group",
    kitchenBarrelWater: 6,
    gardenBarrelWater: 10,
    houseOffsetX: 1.5,
    houseOffsetZ: -0.5,
    barnOffsetX: -1.0,
    barnOffsetZ: 1.0,
    houseRoofsData: ["rf_1|-4.0|0.0|-4.0|0.0|gable_x|brick"],
  });

  // High plot index (e.g. slot 188 in 15x14 grid) succeeds
  await assertSucceeds(
    bobDb.collection("chats").doc("chat_2").collection("gardenPlots").doc("plot_188").set({
      memberUids: [ALICE_UID, BOB_UID],
      slotIndex: 188,
      soilState: "tilled",
      species: "",
      stage: 0,
      hydration: 0,
      waterCount: 0,
      plantedBy: "Mert",
      lastWateredBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Avatar with waterBucketCharges & sip_eat_combo succeeds
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_2").collection("gardenAvatars").doc(ALICE_UID).set({
      memberUids: [ALICE_UID, BOB_UID],
      userId: ALICE_UID,
      displayName: "Ayşe",
      avatarId: "farm_girl",
      offlineRoutine: "sleep",
      posX: 0.45,
      posY: 0.5,
      facingLeft: false,
      activeAction: "sip_eat_combo",
      waterBucketCharges: 5,
      lastActiveAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("openWindowKeys supports 256+ entries up to 300 and rejects > 300", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const keys300 = Array.from({ length: 300 }, (_, i) => `wid:w${i}`);
  const keys280 = keys300.slice(0, 280);
  const keys301 = [...keys300, "wid:w300"];

  await seedChat(aliceDb, "chat_win_cap", [ALICE_UID, BOB_UID], ALICE_UID, {
    title: "Ortak Avlu",
    kind: "group",
    openWindowKeys: keys300,
  });

  // Atomic combined update of houseWallsData + openWindowKeys (280 items)
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_win_cap").update({
      houseWallsData: ["cw_1|0.0|0.0|4.0|0.0|window|cream|1|0.50"],
      openWindowKeys: keys280,
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  await assertFails(
    aliceDb.collection("chats").doc("chat_win_cap").update({
      openWindowKeys: keys301,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
