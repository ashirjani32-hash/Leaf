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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 5000);
  await assertFails(unauth.collection("profiles").where("discoverable", "==", true).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("chats").doc("chat_1").set({
      chatType: "DIRECT",
      title: "Secret",
      memberUids: [ALICE_UID],
      adminUids: [ALICE_UID],
      createdBy: ALICE_UID,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("User account PII is strictly owner-only and rejects unexpected fields", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      username: "alice",
      about: "Hello!",
      photoUrl: "preset:leaf",
      termsAccepted: true,
      onboardingComplete: true,
      chatLockEnabled: false,
      biometricEnabled: true,
      hideLockedNotifications: true,
      lockTimeoutSeconds: 30,
      themeMode: "SYSTEM",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Cross-user read & write denied
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: past })
  );
  // Shadow field rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({ isAdmin: true, updatedAt: past })
  );
});

test("Profiles are discoverable only with explicit query and owner-only writable", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      username: "alice",
      about: "Using LeafChat",
      photoUrl: "",
      onlineStatus: "ONLINE",
      discoverable: true,
      lastSeenAt: past,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Aligned query succeeds, unfiltered fails
  await assertSucceeds(bob.collection("profiles").where("discoverable", "==", true).get());
  await assertFails(bob.collection("profiles").get());
  await assertFails(
    bob.collection("profiles").doc(ALICE_UID).update({ displayName: "Spoof", updatedAt: past })
  );
});

test("Chats and messages enforce memberUids isolation and partial updates", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const past = new Date(Date.now() - 10000);
  const nowish = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("chats").doc("chat_ab").set({
      chatType: "DIRECT",
      title: "Alice & Bob",
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID, BOB_UID],
      createdBy: ALICE_UID,
      lastMessageText: "",
      lastMessageSenderId: ALICE_UID,
      lastMessageType: "TEXT",
      lastMessageAt: past,
      typingUids: [],
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    bob.collection("chats").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(
    charlie.collection("chats").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(charlie.collection("chats").doc("chat_ab").get());

  // Send message with denormalized memberUids (no @DocumentId `id` key)
  await assertSucceeds(
    alice.collection("chats").doc("chat_ab").collection("messages").doc("msg_1").set({
      chatId: "chat_ab",
      senderId: ALICE_UID,
      senderName: "Alice",
      memberUids: [ALICE_UID, BOB_UID],
      messageType: "TEXT",
      body: "Hey Bob!",
      forwarded: false,
      edited: false,
      deleted: false,
      pinned: false,
      reactions: {},
      readByUids: [ALICE_UID],
      deliveredToUids: [ALICE_UID],
      starredByUids: [],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Member Bob can query messages and react / mark read
  await assertSucceeds(
    bob
      .collection("chats")
      .doc("chat_ab")
      .collection("messages")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );
  await assertSucceeds(
    bob
      .collection("chats")
      .doc("chat_ab")
      .collection("messages")
      .doc("msg_1")
      .update({
        reactions: { [BOB_UID]: "👍" },
        readByUids: [ALICE_UID, BOB_UID],
        updatedAt: nowish,
      })
  );
  // Non-sender Bob cannot edit Alice's body
  await assertFails(
    bob
      .collection("chats")
      .doc("chat_ab")
      .collection("messages")
      .doc("msg_1")
      .update({ body: "Tampered", edited: true, updatedAt: nowish })
  );
  // Outsider Charlie cannot read or write
  await assertFails(
    charlie.collection("chats").doc("chat_ab").collection("messages").doc("msg_1").get()
  );
  // Future timestamp rejected
  await assertFails(
    alice
      .collection("chats")
      .doc("chat_ab")
      .collection("messages")
      .doc("msg_2")
      .set({
        chatId: "chat_ab",
        senderId: ALICE_UID,
        senderName: "Alice",
        memberUids: [ALICE_UID, BOB_UID],
        messageType: "TEXT",
        body: "Future",
        createdAt: new Date(Date.now() + 120000),
        updatedAt: new Date(Date.now() + 120000),
      })
  );
});

test("User chatPrefs and call logs are strictly owner-only", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("chatPrefs").doc("chat_ab").set({
      archived: false,
      muted: false,
      locked: true,
      pinned: true,
      unreadCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("chatPrefs").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("chatPrefs").get());

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("calls").doc("call_1").set({
      peerId: BOB_UID,
      peerName: "Bob",
      callType: "VIDEO",
      direction: "OUTGOING",
      durationSec: 120,
      createdAt: past,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("calls").get());
});

test("Status updates and communities align with public query predicates", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("updates").doc("upd_1").set({
      ownerId: ALICE_UID,
      ownerName: "Alice",
      updateType: "TEXT",
      caption: "Hello from LeafChat!",
      backgroundColorHex: "#008069",
      viewerUids: [],
      publicStatus: true,
      createdAt: past,
    })
  );
  await assertSucceeds(bob.collection("updates").where("publicStatus", "==", true).get());
  await assertFails(bob.collection("updates").get());
  await assertFails(bob.collection("updates").doc("upd_1").update({ caption: "Hijack" }));

  await assertSucceeds(
    alice.collection("communities").doc("comm_1").set({
      name: "LeafChat Builders",
      description: "Design and ship together",
      iconEmoji: "🌿",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      channelCount: 3,
      publicCommunity: true,
      latestAnnouncement: "Welcome!",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(bob.collection("communities").where("publicCommunity", "==", true).get());
  await assertSucceeds(
    bob.collection("communities").doc("comm_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Admin rules enforce verified email, protect admin_config, and block spoofing", async () => {
  const adminEmail = "ashiralijani32@gmail.com";
  const adminCtx = testEnv.authenticatedContext("admin_uid", {
    email: adminEmail,
    email_verified: true,
  }).firestore();
  const spoofCtx = testEnv.authenticatedContext("spoof_uid", {
    email: adminEmail,
    email_verified: false,
  }).firestore();
  const regularCtx = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const past = new Date(Date.now() - 5000);

  // Regular user and unverified email spoof cannot read users list or admin_config
  await assertFails(regularCtx.collection("users").get());
  await assertFails(spoofCtx.collection("users").get());
  await assertFails(regularCtx.collection("admin_config").doc("security").get());
  await assertFails(spoofCtx.collection("admin_config").doc("security").get());

  // Verified admin can manage admin_config hash and read users list
  await assertSucceeds(
    adminCtx.collection("admin_config").doc("security").set({
      passcodeHash: "a".repeat(64),
      passcodeSalt: "b".repeat(32),
      updatedBy: "admin_uid",
      updatedAt: past,
    })
  );
  await assertSucceeds(adminCtx.collection("users").get());

  // Owner can save phoneNumber and opt-in location, cannot self-modify suspended
  await assertSucceeds(
    regularCtx.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      phoneNumber: "+923001234567",
      displayName: "Bob",
      username: "bob",
      termsAccepted: true,
      onboardingComplete: true,
      locationSharingEnabled: true,
      latitude: 24.8607,
      longitude: 67.0011,
      locationLabel: "Karachi, Pakistan",
      locationUpdatedAt: past,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    regularCtx.collection("users").doc(BOB_UID).update({ suspended: true, updatedAt: past })
  );
  await assertSucceeds(
    adminCtx.collection("users").doc(BOB_UID).update({
      suspended: true,
      adminNote: "Reviewed by admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
