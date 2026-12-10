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

const pastDate = (offsetMs = 5000) => new Date(Date.now() - offsetMs);
const futureDate = () => new Date(Date.now() + 120000);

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("public_profiles").where("discoverable", "==", true).get());
  await assertFails(
    unauthDb.collection("posts").doc("p1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      content: "Hack",
      mediaType: "NONE",
      visibility: "PUBLIC",
      reactionsCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Private users PII isolation and Public profiles discovery parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  // Private user doc: owner succeeds (including phoneNumber + profile setup), cross-user fails
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      uid: ALICE_UID,
      phoneNumber: "+8801712345678",
      email: "alice@example.com",
      name: "",
      nameLowercase: "",
      username: "",
      bio: "",
      darkTheme: false,
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      name: "Alice Rivera",
      nameLowercase: "alice rivera",
      username: "alice.rivera",
      bio: "Building communities on UFERA",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      uid: BOB_UID,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ darkTheme: true, updatedAt: pastDate(1000) })
  );

  // Public profile: owner create succeeds, discoverable query succeeds, unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Rivera",
      username: "alice.rivera",
      bio: "Building communities",
      discoverable: true,
      friendsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      username: "alice.r",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      username: "a".repeat(41),
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(bobDb.collection("public_profiles").where("discoverable", "==", true).get());
  await assertFails(bobDb.collection("public_profiles").get());
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: pastDate(1000),
    })
  );
});

test("Posts, Reactions, and Comments parity + shadow/ghost field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  // Reject @DocumentId 'id' or future timestamp or ghost field
  await assertFails(
    aliceDb.collection("posts").doc("bad_post").set({
      id: "bad_post",
      authorId: ALICE_UID,
      authorName: "Alice",
      content: "Hello",
      mediaType: "NONE",
      visibility: "PUBLIC",
      reactionsCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("posts").doc("future_post").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      content: "Future",
      mediaType: "NONE",
      visibility: "PUBLIC",
      reactionsCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      createdAt: futureDate(),
      updatedAt: futureDate(),
    })
  );

  // Valid create
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice Rivera",
      content: "Morning coffee in the sunshine!",
      mediaType: "PHOTO",
      mediaRef: "drawable:img_feed_showcase",
      visibility: "PUBLIC",
      reactionsCount: 0,
      commentsCount: 0,
      sharesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered queries match allow list
  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertSucceeds(aliceDb.collection("posts").where("authorId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("posts").get());

  // Bob cannot edit Alice's content or delete Alice's post
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      content: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("posts").doc("post_1").delete());

  // Bob can react & increment reactionsCount
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("reactions").doc(BOB_UID).set({
      postId: "post_1",
      userId: BOB_UID,
      userName: "Bob",
      reactionType: "LOVE",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      reactionsCount: 1,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("reactions").where("postId", "==", "post_1").get()
  );

  // Bob can comment & increment commentsCount
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c1").set({
      postId: "post_1",
      authorId: BOB_UID,
      authorName: "Bob",
      text: "Looks amazing!",
      likesCount: 0,
      createdAt: pastDate(1500),
      updatedAt: pastDate(1500),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").where("postId", "==", "post_1").get()
  );
});

test("Stories and Friendships workflow + recipient-only acceptance", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("stories").doc("s1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      caption: "Weekend trail!",
      bgColorKey: "ocean",
      visibility: "PUBLIC",
      viewsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("stories").where("visibility", "==", "PUBLIC").get());

  const fId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("friendships").doc(fId).set({
      requesterId: ALICE_UID,
      requesterName: "Alice",
      recipientId: BOB_UID,
      recipientName: "Bob",
      participants: [ALICE_UID, BOB_UID],
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Requester cannot self-accept; Charlie cannot read or accept
  await assertFails(
    aliceDb.collection("friendships").doc(fId).update({ status: "ACCEPTED", updatedAt: pastDate(1000) })
  );
  await assertFails(charlieDb.collection("friendships").doc(fId).get());

  // Recipient Bob accepts
  await assertSucceeds(
    bobDb.collection("friendships").doc(fId).update({ status: "ACCEPTED", updatedAt: pastDate(1000) })
  );
  await assertSucceeds(
    aliceDb.collection("friendships").where("participants", "array-contains", ALICE_UID).get()
  );
});

test("Groups RBAC escalation prevention and Marketplace terminal SOLD lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_1").set({
      ownerId: ALICE_UID,
      ownerName: "Alice",
      name: "Photography Club",
      description: "Share cameras and shots",
      category: "Photography",
      visibility: "PUBLIC",
      membersCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot join as ADMIN; must join as MEMBER
  await assertFails(
    bobDb.collection("groups").doc("grp_1").collection("members").doc(BOB_UID).set({
      groupId: "grp_1",
      userId: BOB_UID,
      userName: "Bob",
      role: "ADMIN",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("groups").doc("grp_1").collection("members").doc(BOB_UID).set({
      groupId: "grp_1",
      userId: BOB_UID,
      userName: "Bob",
      role: "MEMBER",
      createdAt: ts,
    })
  );

  // Marketplace create -> SOLD terminal state lock
  await assertSucceeds(
    aliceDb.collection("marketplace_listings").doc("item_1").set({
      sellerId: ALICE_UID,
      sellerName: "Alice",
      title: "Commuter Bike",
      description: "Mint condition",
      priceUsd: 280,
      category: "Vehicles",
      condition: "Like New",
      location: "Seattle, WA",
      status: "AVAILABLE",
      visibility: "PUBLIC",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("marketplace_listings").doc("item_1").update({
      status: "SOLD",
      updatedAt: pastDate(1000),
    })
  );
  // Terminal state: cannot edit after SOLD
  await assertFails(
    aliceDb.collection("marketplace_listings").doc("item_1").update({
      priceUsd: 200,
      updatedAt: pastDate(500),
    })
  );
});

test("Conversations, Messages, Notifications, and Saved Posts isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate();
  const convoId = `${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("conversations").doc(convoId).set({
      participantIds: [ALICE_UID, BOB_UID],
      userAId: ALICE_UID,
      userAName: "Alice",
      userBId: BOB_UID,
      userBName: "Bob",
      lastMessageText: "Hey Bob!",
      lastMessageType: "TEXT",
      lastSenderId: ALICE_UID,
      unreadCountA: 0,
      unreadCountB: 1,
      typingUserIds: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc(convoId).collection("messages").doc("m1").set({
      conversationId: convoId,
      senderId: ALICE_UID,
      senderName: "Alice",
      text: "Hey Bob!",
      messageType: "TEXT",
      status: "SENT",
      participantIds: [ALICE_UID, BOB_UID],
      createdAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc(convoId).collection("messages").doc("m1").update({
      status: "READ",
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc(convoId).update({
      unreadCountB: 0,
      typingUserIds: [BOB_UID],
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("conversations").doc(convoId).collection("messages").doc("m1").update({
      text: "Tampered text",
      status: "READ",
    })
  );
  await assertFails(charlieDb.collection("conversations").doc(convoId).get());
  await assertSucceeds(
    bobDb.collection("conversations").doc(convoId).collection("messages")
      .where("participantIds", "array-contains", BOB_UID).get()
  );

  // Notifications: Alice notifies Bob; Charlie cannot read Bob's notifications
  await assertSucceeds(
    aliceDb.collection("users").doc(BOB_UID).collection("notifications").doc("n1").set({
      recipientId: BOB_UID,
      actorId: ALICE_UID,
      actorName: "Alice",
      type: "MESSAGE",
      title: "Alice sent you a message",
      targetId: convoId,
      seen: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(charlieDb.collection("users").doc(BOB_UID).collection("notifications").get());
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("notifications").get());

  // Saved posts: owner-only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_posts").doc("post_1").set({
      userId: ALICE_UID,
      postId: "post_1",
      authorName: "Alice",
      contentPreview: "Morning coffee",
      createdAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_posts").get());
});
