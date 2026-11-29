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
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "uniqueprince0002@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("publicProfiles").where("searchable", "==", true).get());
  await assertFails(unauthDb.collection("topicRooms").where("active", "==", true).get());
  await assertFails(unauthDb.collection("privateGroups").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("appConfig").doc("festivalTheme").get());
});

test("User private profile & public profile: owner CRUD works, cross-user PII & shadow fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      anonymousId: "alice_99",
      displayName: "Alice",
      bio: "Hello",
      ageGroup: "18-24",
      gender: "Female",
      avatarColorHex: "#7768EE",
      showLastSeen: true,
      searchable: true,
      notificationsEnabled: true,
      soundEffectsEnabled: false,
      reducedMotion: false,
      tourCompleted: false,
      blockedUserIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user private profile read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: pastDate(1000) })
  );

  // Shadow field injection denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({ isAdmin: true, updatedAt: pastDate(1000) })
  );

  // Public profile creation + searchable list query
  await assertSucceeds(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      anonymousId: "alice_99",
      displayName: "Alice",
      bio: "Hello",
      ageGroup: "18-24",
      gender: "Female",
      avatarColorHex: "#7768EE",
      online: true,
      searchable: true,
      showLastSeen: true,
      friendCount: 0,
      lastSeenAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("publicProfiles").where("searchable", "==", true).get());
  // Unfiltered publicProfiles list denied
  await assertFails(bobDb.collection("publicProfiles").get());
  // Cross-user publicProfile update denied
  await assertFails(
    bobDb.collection("publicProfiles").doc(ALICE_UID).update({ friendCount: 50, updatedAt: pastDate(1000) })
  );
});

test("Username reservation enforces uniqueness and valid ID regex", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(4000);

  await assertSucceeds(
    aliceDb.collection("usernames").doc("alice_99").set({
      userId: ALICE_UID,
      anonymousId: "Alice_99",
      createdAt: now,
    })
  );

  // Duplicate username by Bob fails
  await assertFails(
    bobDb.collection("usernames").doc("alice_99").set({
      userId: BOB_UID,
      anonymousId: "Alice_99",
      createdAt: now,
    })
  );

  // Spaces or special chars fail
  await assertFails(
    bobDb.collection("usernames").doc("bad name!").set({
      userId: BOB_UID,
      anonymousId: "bad name!",
      createdAt: now,
    })
  );

  // Listing usernames denied
  await assertFails(bobDb.collection("usernames").get());
});

test("Friend request accept batch creates both friend records and direct chat securely", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const reqId = `${ALICE_UID}_${BOB_UID}`;
  const chatId = `${ALICE_UID}_${BOB_UID}`;
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("friendRequests").doc(reqId).set({
      fromUserId: ALICE_UID,
      toUserId: BOB_UID,
      fromAnonymousId: "alice_99",
      fromDisplayName: "Alice",
      toAnonymousId: "bob_88",
      toDisplayName: "Bob",
      participantUids: [ALICE_UID, BOB_UID],
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered participantUids list succeeds; unfiltered fails
  await assertSucceeds(
    bobDb.collection("friendRequests").where("participantUids", "array-contains", BOB_UID).get()
  );
  await assertFails(bobDb.collection("friendRequests").get());
  await assertFails(charlieDb.collection("friendRequests").doc(reqId).get());

  // Bob accepts in atomic batch
  const batch = bobDb.batch();
  const updTime = pastDate(1000);
  batch.update(bobDb.collection("friendRequests").doc(reqId), {
    status: "accepted",
    updatedAt: updTime,
  });
  batch.set(bobDb.collection("users").doc(BOB_UID).collection("friends").doc(ALICE_UID), {
    friendUserId: ALICE_UID,
    friendAnonymousId: "alice_99",
    friendDisplayName: "Alice",
    nickname: "",
    tag: "",
    avatarColorHex: "#7768EE",
    unreadCount: 0,
    lastMessagePreview: "",
    chatId,
    createdAt: updTime,
    updatedAt: updTime,
  });
  batch.set(bobDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID), {
    friendUserId: BOB_UID,
    friendAnonymousId: "bob_88",
    friendDisplayName: "Bob",
    nickname: "",
    tag: "",
    avatarColorHex: "#9F85FF",
    unreadCount: 0,
    lastMessagePreview: "",
    chatId,
    createdAt: updTime,
    updatedAt: updTime,
  });
  batch.set(bobDb.collection("directChats").doc(chatId), {
    participantUids: [ALICE_UID, BOB_UID],
    lastMessage: "",
    lastSenderId: "",
    callStatus: "idle",
    callType: "none",
    callInitiatorId: "",
    createdAt: updTime,
    updatedAt: updTime,
  });
  await assertSucceeds(batch.commit());

  // Direct chat messaging works for Alice, denied for Charlie
  await assertSucceeds(
    aliceDb.collection("directChats").doc(chatId).collection("messages").doc("msg_1").set({
      senderId: ALICE_UID,
      senderName: "Alice",
      participantUids: [ALICE_UID, BOB_UID],
      text: "Hey Bob!",
      messageType: "text",
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    charlieDb.collection("directChats").doc(chatId).collection("messages").doc("msg_2").set({
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      participantUids: [ALICE_UID, BOB_UID],
      text: "Intruder",
      messageType: "text",
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

test("Topic rooms & Private groups enforce membership, maker restrictions, and invites", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(5000);

  // Topic room create + query + message
  await assertSucceeds(
    aliceDb.collection("topicRooms").doc("room_tech").set({
      title: "Tech & Builders",
      description: "Talk apps and design",
      category: "Tech",
      memberCount: 1,
      createdBy: ALICE_UID,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("topicRooms").where("active", "==", true).get());
  await assertSucceeds(
    bobDb.collection("topicRooms").doc("room_tech").collection("messages").doc("tmsg_1").set({
      roomId: "room_tech",
      senderId: BOB_UID,
      senderAlias: "bob_88",
      text: "Hello room",
      messageType: "text",
      expiresAt: new Date(Date.now() + 7 * 86400 * 1000),
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Private group creation batch
  const groupId = "grp_1";
  const grpBatch = aliceDb.batch();
  grpBatch.set(aliceDb.collection("privateGroups").doc(groupId), {
    name: "Weekend Crew",
    description: "Private hangout",
    makerId: ALICE_UID,
    adminUids: [ALICE_UID],
    memberUids: [ALICE_UID],
    inviteCode: "WKND26",
    adminsOnlyMessaging: false,
    disappearingHours: 0,
    mutedByUids: [],
    lastMessage: "",
    createdAt: now,
    updatedAt: now,
  });
  grpBatch.set(aliceDb.collection("privateGroups").doc(groupId).collection("members").doc(ALICE_UID), {
    groupId,
    userId: ALICE_UID,
    anonymousId: "alice_99",
    displayName: "Alice",
    role: "maker",
    memberUids: [ALICE_UID],
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(grpBatch.commit());

  // Charlie cannot read or post in private group
  await assertFails(charlieDb.collection("privateGroups").doc(groupId).get());
  await assertFails(
    charlieDb.collection("privateGroups").doc(groupId).collection("messages").doc("gmsg_x").set({
      groupId,
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      memberUids: [ALICE_UID, CHARLIE_UID],
      text: "Spoofed!",
      messageType: "text",
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Alice invites Bob
  const inviteId = `${groupId}_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("groupInvites").doc(inviteId).set({
      groupId,
      groupName: "Weekend Crew",
      groupDescription: "Private hangout",
      fromUserId: ALICE_UID,
      fromAnonymousId: "alice_99",
      toUserId: BOB_UID,
      toAnonymousId: "bob_88",
      participantUids: [ALICE_UID, BOB_UID],
      status: "pending",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Bob accepts invite in batch
  const acceptTime = pastDate(500);
  const acceptBatch = bobDb.batch();
  acceptBatch.update(bobDb.collection("groupInvites").doc(inviteId), {
    status: "accepted",
    updatedAt: acceptTime,
  });
  acceptBatch.update(bobDb.collection("privateGroups").doc(groupId), {
    memberUids: [ALICE_UID, BOB_UID],
    updatedAt: acceptTime,
  });
  acceptBatch.set(bobDb.collection("privateGroups").doc(groupId).collection("members").doc(BOB_UID), {
    groupId,
    userId: BOB_UID,
    anonymousId: "bob_88",
    displayName: "Bob",
    role: "member",
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: acceptTime,
    updatedAt: acceptTime,
  });
  await assertSucceeds(acceptBatch.commit());

  // Bob can now send group message
  await assertSucceeds(
    bobDb.collection("privateGroups").doc(groupId).collection("messages").doc("gmsg_1").set({
      groupId,
      senderId: BOB_UID,
      senderName: "bob_88",
      memberUids: [ALICE_UID, BOB_UID],
      text: "Glad to be here!",
      messageType: "text",
      createdAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );
});

test("Festival Theme Engine & Moderation Reports enforce strict admin-only authorization (spoofed email rejected)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const realAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = pastDate(3000);

  // Regular user & unverified spoofed email cannot write festival theme
  await assertFails(
    aliceDb.collection("appConfig").doc("festivalTheme").set({
      enabled: true,
      mode: "manual",
      selectedFestivalId: "diwali",
      timezone: "Asia/Kolkata",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    spoofedAdminDb.collection("appConfig").doc("festivalTheme").set({
      enabled: true,
      mode: "manual",
      selectedFestivalId: "diwali",
      timezone: "Asia/Kolkata",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Verified admin succeeds
  await assertSucceeds(
    realAdminDb.collection("appConfig").doc("festivalTheme").set({
      enabled: true,
      mode: "manual",
      selectedFestivalId: "diwali",
      scheduleStartIso: "2026-10-20",
      scheduleEndIso: "2026-11-05",
      timezone: "Asia/Kolkata",
      animationIntensity: "medium",
      decorationDensity: "balanced",
      soundEnabled: false,
      soundVolume: 0.4,
      prideEnabled: false,
      updatedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular user can read festival theme config
  await assertSucceeds(aliceDb.collection("appConfig").doc("festivalTheme").get());

  // User creates report; only admin can resolve it
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      targetUserId: BOB_UID,
      targetLabel: "bob_88",
      contextType: "random_chat",
      contextId: "rc_1",
      reason: "Spam links",
      status: "open",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("reports").doc("rep_1").update({ status: "resolved", updatedAt: pastDate(500) })
  );
  await assertSucceeds(
    realAdminDb.collection("reports").doc("rep_1").update({
      status: "resolved",
      resolutionNote: "Warned user",
      updatedAt: pastDate(500),
    })
  );
});

test("RandomQueue, RandomChats, and AdminAuditLogs enforce matching & audit integrity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const realAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = pastDate(3000);

  await assertSucceeds(
    aliceDb.collection("randomQueue").doc(ALICE_UID).set({
      userId: ALICE_UID,
      alias: "Stranger_Alice",
      gender: "Female",
      preferredGender: "Any",
      topicFilter: "General",
      status: "waiting",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("randomQueue").where("status", "==", "waiting").get());
  await assertFails(bobDb.collection("randomQueue").get());

  const rChatId = `rc_${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    bobDb.collection("randomChats").doc(rChatId).set({
      participantUids: [ALICE_UID, BOB_UID],
      topicFilter: "General",
      status: "active",
      expiresAt: new Date(Date.now() + 24 * 3600 * 1000),
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("randomQueue").doc(ALICE_UID).update({
      status: "matched",
      matchedChatId: rChatId,
      matchedPartnerId: BOB_UID,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(charlieDb.collection("randomChats").doc(rChatId).get());

  await assertFails(
    aliceDb.collection("adminAuditLogs").doc("log_1").set({
      adminUid: ALICE_UID,
      action: "spoof",
      summary: "Should fail",
      createdAt: now,
    })
  );
  await assertSucceeds(
    realAdminDb.collection("adminAuditLogs").doc("log_1").set({
      adminUid: ADMIN_UID,
      adminEmail: ADMIN_EMAIL,
      action: "update_festival_theme",
      summary: "Enabled Diwali theme",
      createdAt: now,
    })
  );
});
