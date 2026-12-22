const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const CAROL_UID = "carol_uid_3";
const CIRCLE_ID = "circle_sunday_1";
const INVITE_CODE = "KITH-7F3A";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function nowPast() {
  return new Date(Date.now() - 1000);
}

test("Unauthenticated requests are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("circles").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("invites").doc(INVITE_CODE).get());
  await assertFails(unauthDb.collection("circles").doc(CIRCLE_ID).collection("posts").get());
  await assertFails(unauthDb.collection("circles").doc(CIRCLE_ID).collection("moments").get());
  await assertFails(unauthDb.collection("circles").doc(CIRCLE_ID).collection("polls").get());
  await assertFails(unauthDb.collection("circles").doc(CIRCLE_ID).collection("places").get());
  await assertFails(unauthDb.collection("circles").doc(CIRCLE_ID).collection("bucketList").get());
  await assertFails(unauthDb.collection("circles").doc(CIRCLE_ID).collection("countdowns").get());
});

test("User account documents are strictly owner-isolated and support multi-circle fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "@alice",
      avatarEmoji: "leaf",
      accentHex: "#2E5C49",
      circleId: CIRCLE_ID,
      circleIds: [CIRCLE_ID],
      interests: ["Film photography", "Matcha"],
      pinnedPostIds: ["post_1"],
      musicGenres: ["Indie Folk"],
      topArtists: ["Bon Iver"],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: nowPast() }));
});

test("Atomic circle + invite + member creation and invite-only redemption", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = nowPast();

  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("circles").doc(CIRCLE_ID), {
    name: "Sunday Porch",
    description: "Just the six of us",
    ownerId: ALICE_UID,
    memberUids: [ALICE_UID],
    inviteCode: INVITE_CODE,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(aliceDb.collection("invites").doc(INVITE_CODE), {
    circleId: CIRCLE_ID,
    circleName: "Sunday Porch",
    createdByUid: ALICE_UID,
    createdByName: "Alice",
    active: true,
    usesCount: 0,
    maxUses: 12,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(aliceDb.collection("circles").doc(CIRCLE_ID).collection("members").doc(ALICE_UID), {
    userId: ALICE_UID,
    circleId: CIRCLE_ID,
    memberUids: [ALICE_UID],
    displayName: "Alice",
    handle: "@alice",
    avatarEmoji: "leaf",
    accentHex: "#2E5C49",
    musicGenres: ["Jazz"],
    topArtists: ["Khruangbin"],
    locationSharing: false,
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());

  await assertFails(bobDb.collection("invites").get());
  await assertFails(bobDb.collection("circles").get());
  await assertFails(bobDb.collection("circles").doc(CIRCLE_ID).get());

  await assertSucceeds(bobDb.collection("invites").doc(INVITE_CODE).get());
  const joinBatch = bobDb.batch();
  joinBatch.update(bobDb.collection("circles").doc(CIRCLE_ID), {
    memberUids: [ALICE_UID, BOB_UID],
    updatedAt: nowPast(),
  });
  joinBatch.update(bobDb.collection("invites").doc(INVITE_CODE), {
    usesCount: 1,
    updatedAt: nowPast(),
  });
  joinBatch.set(bobDb.collection("circles").doc(CIRCLE_ID).collection("members").doc(BOB_UID), {
    userId: BOB_UID,
    circleId: CIRCLE_ID,
    memberUids: [ALICE_UID, BOB_UID],
    displayName: "Bob",
    handle: "@bob",
    avatarEmoji: "headphones",
    accentHex: "#3F6B56",
    musicGenres: ["House"],
    topArtists: ["Fred again.."],
    locationSharing: true,
    locationLabel: "Mission District",
    latitude: 37.7599,
    longitude: -122.4148,
    locationUpdatedAt: nowPast(),
    createdAt: nowPast(),
    updatedAt: nowPast(),
  });
  await assertSucceeds(joinBatch.commit());

  await assertSucceeds(bobDb.collection("circles").where("memberUids", "array-contains", BOB_UID).get());
  await assertFails(carolDb.collection("circles").get());
  await assertFails(carolDb.collection("circles").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(carolDb.collection("circles").doc(CIRCLE_ID).get());
});

test("Clubs, posts, comments, threads, messages, moments, polls, places, bucketList, and countdowns enforce membership and schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = nowPast();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("circles").doc(CIRCLE_ID).set({
      name: "Sunday Porch",
      description: "Close friends",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      inviteCode: INVITE_CODE,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Club
  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("clubs").doc("club_vinyl").set({
      circleId: CIRCLE_ID,
      creatorId: ALICE_UID,
      name: "Sunday Vinyl",
      description: "Album listening nights",
      emoji: "vinyl",
      coverKey: "vinyl",
      accentHex: "#B87D28",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Moment
  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("moments").doc("m_1").set({
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      mediaType: "NOTE",
      caption: "Coffee at the park",
      viewedByUids: [ALICE_UID],
      reactionEntries: [],
      expiresAtEpochMs: Date.now() + 86400000,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("moments").doc("m_1").update({
      viewedByUids: [ALICE_UID, BOB_UID],
      reactionEntries: [`spark|${BOB_UID}`],
      updatedAt: nowPast(),
    })
  );
  await assertFails(carolDb.collection("circles").doc(CIRCLE_ID).collection("moments").where("memberUids", "array-contains", ALICE_UID).get());

  // FeedPost with sticker, inside joke, reactions, and voice/sticker comment
  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("post_1").set({
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      clubId: "club_vinyl",
      clubName: "Sunday Vinyl",
      mediaType: "PHOTO",
      caption: "Golden hour spinning records",
      insideJokeTag: "The 3-hour detour",
      stickerKey: "golden_hour",
      likedByUids: [],
      reactionEntries: [],
      commentCount: 0,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("post_1").update({
      reactionEntries: [`fire|${BOB_UID}`],
      updatedAt: nowPast(),
    })
  );
  await assertFails(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("post_1").update({
      caption: "Edited by Bob",
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("post_1").collection("comments").doc("c_1").set({
      postId: "post_1",
      circleId: CIRCLE_ID,
      authorId: BOB_UID,
      authorName: "Bob",
      authorEmoji: "headphones",
      text: "Voice reaction",
      commentType: "VOICE",
      audioB64: "AAAA",
      audioDurationMs: 2400,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: nowPast(),
      updatedAt: nowPast(),
    })
  );

  // Collection Photo
  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("collectionPhotos").doc("cp_1").set({
      circleId: CIRCLE_ID,
      ownerId: ALICE_UID,
      albumTitle: "Summer Film",
      caption: "By the pier",
      photoB64: "BASE64_SAMPLE_PHOTO_BYTES",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Chat thread + message + reaction update
  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("threads").doc("dm_alice_bob").set({
      circleId: CIRCLE_ID,
      threadType: "DM",
      title: "Alice & Bob",
      emoji: "chat",
      memberUids: [ALICE_UID, BOB_UID],
      lastMessageText: "Hey!",
      lastSenderName: "Alice",
      lastMessageAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("threads").doc("dm_alice_bob").collection("messages").doc("m_1").set({
      threadId: "dm_alice_bob",
      circleId: CIRCLE_ID,
      senderId: BOB_UID,
      senderName: "Bob",
      senderEmoji: "headphones",
      text: "Bringing pasta tonight!",
      messageType: "TEXT",
      replyToMessageId: "m_0",
      replyToSenderName: "Alice",
      replyToSnippet: "What are we making?",
      reactionEntries: [],
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: nowPast(),
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("threads").doc("dm_alice_bob").collection("messages").doc("m_1").update({
      reactionEntries: [`heart|${ALICE_UID}`],
      updatedAt: nowPast(),
    })
  );

  // Poll + vote
  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("polls").doc("poll_1").set({
      circleId: CIRCLE_ID,
      creatorId: ALICE_UID,
      creatorName: "Alice",
      question: "Friday dinner spot?",
      category: "Food",
      options: ["Ramen", "Tacos", "Pasta"],
      allowMultiple: false,
      deadlineEpochMs: Date.now() + 86400000,
      voteEntries: [`0|${ALICE_UID}`],
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("polls").doc("poll_1").update({
      voteEntries: [`0|${ALICE_UID}`, `1|${BOB_UID}`],
      updatedAt: nowPast(),
    })
  );

  // Place + upvote
  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("places").doc("place_1").set({
      circleId: CIRCLE_ID,
      creatorId: ALICE_UID,
      creatorName: "Alice",
      title: "Nopa",
      note: "Best late night roast chicken",
      category: "RESTAURANT",
      addressLabel: "Divisadero St",
      latitude: 37.7749,
      longitude: -122.4375,
      upvotedByUids: [ALICE_UID],
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("places").doc("place_1").update({
      upvotedByUids: [ALICE_UID, BOB_UID],
      updatedAt: nowPast(),
    })
  );

  // Bucket List item + completion + after photo
  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("bucketList").doc("b_1").set({
      circleId: CIRCLE_ID,
      creatorId: ALICE_UID,
      creatorName: "Alice",
      title: "Drive down Highway 1",
      description: "Stop at Big Sur before sunset",
      categoryKey: "trip",
      voteUids: [ALICE_UID],
      completed: false,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("bucketList").doc("b_1").update({
      voteUids: [ALICE_UID, BOB_UID],
      completed: true,
      completedAtEpochMs: Date.now(),
      completionNote: "Made it just in time!",
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("bucketList").doc("b_1").collection("photos").doc("bp_1").set({
      itemId: "b_1",
      circleId: CIRCLE_ID,
      authorId: BOB_UID,
      authorName: "Bob",
      caption: "Sunset overlook",
      photoB64: "BASE64_SAMPLE_MEMORY",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: nowPast(),
      updatedAt: nowPast(),
    })
  );

  // Countdown
  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("countdowns").doc("cd_1").set({
      circleId: CIRCLE_ID,
      creatorId: ALICE_UID,
      creatorName: "Alice",
      title: "Portola Music Festival",
      category: "FESTIVAL",
      targetDateEpochMs: Date.now() + 86400000 * 30,
      note: "Meet at Pier 80 gate",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    carolDb.collection("circles").doc(CIRCLE_ID).collection("countdowns").where("memberUids", "array-contains", ALICE_UID).get()
  );
});

test("New circle members see full circle history, invitedUids events stay private, and expired moments can be deleted", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const ts = nowPast();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("circles").doc(CIRCLE_ID).set({
      name: "Sunday Porch",
      description: "Close friends",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      inviteCode: INVITE_CODE,
      createdAt: ts,
      updatedAt: ts,
    });
    // Historical post created before Carol joined (memberUids lacks Carol)
    await db.collection("circles").doc(CIRCLE_ID).collection("posts").doc("old_post").set({
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      mediaType: "NOTE",
      caption: "From last summer",
      likedByUids: [],
      reactionEntries: [],
      commentCount: 0,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    // Expired moment (created 25h ago)
    await db.collection("circles").doc(CIRCLE_ID).collection("moments").doc("expired_m").set({
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      mediaType: "NOTE",
      caption: "Old moment",
      viewedByUids: [ALICE_UID],
      reactionEntries: [],
      expiresAtEpochMs: Date.now() - 3600000,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    // Active moment (expires in 24h)
    await db.collection("circles").doc(CIRCLE_ID).collection("moments").doc("active_m").set({
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      mediaType: "NOTE",
      caption: "Still live",
      viewedByUids: [ALICE_UID],
      reactionEntries: [],
      expiresAtEpochMs: Date.now() + 86400000,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    // Friend-targeted event strictly for Alice + Bob
    await db.collection("circles").doc(CIRCLE_ID).collection("events").doc("ev_private").set({
      circleId: CIRCLE_ID,
      creatorId: ALICE_UID,
      creatorName: "Alice",
      title: "Surprise gift planning",
      description: "Don't tell Carol",
      category: "DINNER",
      status: "CONFIRMED",
      eventDateEpochMs: Date.now() + 86400000 * 3,
      proposedDateEpochs: [],
      dateVoteEntries: [],
      locationName: "Corner Cafe",
      goingUids: [ALICE_UID],
      maybeUids: [],
      declinedUids: [],
      checklistEntries: [],
      invitedUids: [BOB_UID],
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Carol sees historical circle-wide post without waiting for backfill
  await assertSucceeds(carolDb.collection("circles").doc(CIRCLE_ID).collection("posts").get());
  await assertSucceeds(carolDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("old_post").get());

  // Carol sees circle-wide moments, cannot delete active moment owned by Alice, CAN delete expired moment
  await assertSucceeds(carolDb.collection("circles").doc(CIRCLE_ID).collection("moments").get());
  await assertFails(carolDb.collection("circles").doc(CIRCLE_ID).collection("moments").doc("active_m").delete());
  await assertSucceeds(carolDb.collection("circles").doc(CIRCLE_ID).collection("moments").doc("expired_m").delete());

  // Friend-scoped event stays strictly private to Alice and Bob
  await assertSucceeds(aliceDb.collection("circles").doc(CIRCLE_ID).collection("events").doc("ev_private").get());
  await assertSucceeds(bobDb.collection("circles").doc(CIRCLE_ID).collection("events").doc("ev_private").get());
  await assertFails(carolDb.collection("circles").doc(CIRCLE_ID).collection("events").doc("ev_private").get());
});

test("Posts enforce expiresAtEpochMs validation and allow circle members to delete expired posts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("circles").doc(CIRCLE_ID).set({
      name: "Sunday Porch",
      description: "Close friends",
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      inviteCode: INVITE_CODE,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("circles").doc(CIRCLE_ID).collection("posts").doc("expired_post").set({
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      mediaType: "PHOTO",
      caption: "Old photo",
      likedByUids: [],
      reactionEntries: [],
      commentCount: 0,
      expiresAtEpochMs: Date.now() - 60000,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("circles").doc(CIRCLE_ID).collection("posts").doc("live_post").set({
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      mediaType: "PHOTO",
      caption: "Still live",
      likedByUids: [],
      reactionEntries: [],
      commentCount: 0,
      expiresAtEpochMs: Date.now() + 86400000 * 2,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Valid expiresAtEpochMs allowed
  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("valid_exp_post").set({
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      mediaType: "PHOTO",
      caption: "Expires in 2 days",
      likedByUids: [],
      reactionEntries: [],
      commentCount: 0,
      expiresAtEpochMs: Date.now() + 86400000 * 2,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Negative expiresAtEpochMs rejected
  await assertFails(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("bad_exp_post").set({
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      mediaType: "PHOTO",
      caption: "Bad expiry",
      likedByUids: [],
      reactionEntries: [],
      commentCount: 0,
      expiresAtEpochMs: -10,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Non-author cannot delete unexpired post, CAN delete expired post
  await assertFails(bobDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("live_post").delete());
  await assertSucceeds(bobDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("expired_post").delete());
});


