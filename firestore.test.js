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

test("Posts, comments, threads, messages, moments, polls, places, bucketList, and countdowns enforce membership and schema", async () => {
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

  // FeedPost with reactions and voice comment
  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("post_1").set({
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      mediaType: "PHOTO",
      caption: "Golden hour spinning records",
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
      checklistItems: [],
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

test("Moments with poll and star rating stickers create, vote, rate, save to highlights, and enforce bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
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

  // NOTE story containing ONLY a poll sticker (matches KithRepository.createMoment payload)
  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("moments").doc("m_poll_only").set({
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      mediaType: "NOTE",
      caption: "",
      overlayX: 0.5,
      overlayY: 0.45,
      overlayScale: 1.0,
      musicX: 0.5,
      musicY: 0.84,
      musicScale: 1.0,
      locationX: 0.5,
      locationY: 0.22,
      locationScale: 1.0,
      mediaZoom: 1.0,
      mediaPanX: 0.0,
      mediaPanY: 0.0,
      pollQuestion: "Coffee or matcha?",
      pollOptions: ["Coffee", "Matcha"],
      pollVoteEntries: [],
      pollX: 0.5,
      pollY: 0.54,
      pollScale: 0.9,
      viewedByUids: [ALICE_UID],
      reactionEntries: [],
      expiresAtEpochMs: Date.now() + 86400000,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // PHOTO story with BOTH poll and star rating stickers
  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("moments").doc("m_poll_rating").set({
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      mediaType: "PHOTO",
      caption: "Weekend check-in",
      overlayX: 0.5,
      overlayY: 0.45,
      overlayScale: 1.0,
      musicX: 0.5,
      musicY: 0.84,
      musicScale: 1.0,
      locationX: 0.5,
      locationY: 0.22,
      locationScale: 1.0,
      mediaZoom: 1.0,
      mediaPanX: 0.0,
      mediaPanY: 0.0,
      pollQuestion: "Next trip?",
      pollOptions: ["Lisbon", "Antwerp", "Ghent"],
      pollVoteEntries: [],
      pollX: 0.5,
      pollY: 0.54,
      pollScale: 0.9,
      ratingPrompt: "Rate this sunset",
      ratingEntries: [],
      ratingX: 0.5,
      ratingY: 0.68,
      ratingScale: 0.9,
      viewedByUids: [ALICE_UID],
      reactionEntries: [],
      expiresAtEpochMs: Date.now() + 86400000,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Kitchen-sink PHOTO story with ALL overlays & stickers populated at once
  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("moments").doc("m_kitchen_sink").set({
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      mediaType: "PHOTO",
      caption: "Full story test",
      mediaPreviewB64: "dGVzdF9pbWFnZQ==",
      trackTitle: "Self Control",
      trackArtist: "Frank Ocean",
      spotifyUrl: "https://open.spotify.com/track/1",
      trackArtUrl: "https://example.com/art.jpg",
      overlayText: "Golden hour",
      overlayX: 0.5,
      overlayY: 0.35,
      overlayScale: 1.1,
      musicX: 0.5,
      musicY: 0.84,
      musicScale: 1.0,
      locationLabel: "Antwerp",
      locationX: 0.5,
      locationY: 0.22,
      locationScale: 1.0,
      mediaZoom: 1.2,
      mediaPanX: 0.05,
      mediaPanY: -0.05,
      pollQuestion: "Coffee or matcha?",
      pollOptions: ["Coffee", "Matcha", "Tea"],
      pollVoteEntries: [],
      pollX: 0.5,
      pollY: 0.54,
      pollScale: 0.9,
      ratingPrompt: "Rate the vibe",
      ratingEntries: [],
      ratingX: 0.5,
      ratingY: 0.68,
      ratingScale: 0.95,
      viewedByUids: [ALICE_UID],
      reactionEntries: [],
      expiresAtEpochMs: Date.now() + 86400000,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Non-poster can vote on poll and rate with stars
  await assertSucceeds(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("moments").doc("m_poll_rating").update({
      pollVoteEntries: [`1|${BOB_UID}`],
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("moments").doc("m_poll_rating").update({
      ratingEntries: [`${BOB_UID}|5`],
      updatedAt: nowPast(),
    })
  );

  // Poster can snapshot poll + rating story into a highlight item
  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("highlights").doc("h_1").collection("items").doc("m_poll_rating").set({
      highlightId: "h_1",
      circleId: CIRCLE_ID,
      ownerId: ALICE_UID,
      mediaType: "PHOTO",
      caption: "Weekend check-in",
      overlayX: 0.5,
      overlayY: 0.45,
      overlayScale: 1.0,
      musicX: 0.5,
      musicY: 0.84,
      musicScale: 1.0,
      locationX: 0.5,
      locationY: 0.22,
      locationScale: 1.0,
      mediaZoom: 1.0,
      mediaPanX: 0.0,
      mediaPanY: 0.0,
      pollQuestion: "Next trip?",
      pollOptions: ["Lisbon", "Antwerp", "Ghent"],
      pollVoteEntries: [`1|${BOB_UID}`],
      pollX: 0.5,
      pollY: 0.54,
      pollScale: 0.9,
      ratingPrompt: "Rate this sunset",
      ratingEntries: [`${BOB_UID}|5`],
      ratingX: 0.5,
      ratingY: 0.68,
      ratingScale: 0.9,
      savedAtEpochMs: Date.now(),
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Invalid poll options (>4) and out-of-bounds scale are rejected
  await assertFails(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("moments").doc("m_bad_poll").set({
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      mediaType: "NOTE",
      caption: "",
      pollQuestion: "Too many",
      pollOptions: ["1", "2", "3", "4", "5"],
      pollVoteEntries: [],
      pollX: 0.5,
      pollY: 0.5,
      pollScale: 1.0,
      viewedByUids: [ALICE_UID],
      reactionEntries: [],
      expiresAtEpochMs: Date.now() + 86400000,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("moments").doc("m_bad_scale").set({
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      mediaType: "NOTE",
      caption: "",
      ratingPrompt: "Rate",
      ratingEntries: [],
      ratingX: 0.5,
      ratingY: 0.5,
      ratingScale: 3.5,
      viewedByUids: [ALICE_UID],
      reactionEntries: [],
      expiresAtEpochMs: Date.now() + 86400000,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Circle owner/admin CANNOT edit or delete another member's posts, stories, comments, messages, highlights, photos, or plans", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore(); // circle owner + admin
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore(); // regular member & author
  const ts = nowPast();
  const circleRef = aliceDb.collection("circles").doc(CIRCLE_ID);
  const bobCircleRef = bobDb.collection("circles").doc(CIRCLE_ID);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("circles").doc(CIRCLE_ID).set({
      name: "Sunday Porch",
      description: "Close friends",
      ownerId: ALICE_UID,
      adminUids: [ALICE_UID],
      memberUids: [ALICE_UID, BOB_UID],
      inviteCode: INVITE_CODE,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Bob creates one of every user-authored entity
  await assertSucceeds(bobCircleRef.collection("posts").doc("bob_post").set({
    circleId: CIRCLE_ID,
    authorId: BOB_UID,
    authorName: "Bob",
    authorEmoji: "headphones",
    mediaType: "NOTE",
    caption: "Bob's original caption",
    locationLabel: "Ghent",
    likedByUids: [],
    reactionEntries: [],
    commentCount: 0,
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bobCircleRef.collection("posts").doc("bob_post").collection("comments").doc("bob_comment").set({
    postId: "bob_post",
    circleId: CIRCLE_ID,
    authorId: BOB_UID,
    authorName: "Bob",
    authorEmoji: "headphones",
    text: "Bob's original reply",
    commentType: "TEXT",
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bobCircleRef.collection("moments").doc("bob_moment").set({
    circleId: CIRCLE_ID,
    authorId: BOB_UID,
    authorName: "Bob",
    authorEmoji: "headphones",
    mediaType: "PHOTO",
    caption: "Bob's story",
    viewedByUids: [BOB_UID],
    reactionEntries: [],
    expiresAtEpochMs: Date.now() + 86400000,
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bobCircleRef.collection("collectionPhotos").doc("bob_photo").set({
    circleId: CIRCLE_ID,
    ownerId: BOB_UID,
    albumTitle: "Bob Album",
    caption: "Bob's photo",
    photoB64: "BASE64_SAMPLE_PHOTO",
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bobCircleRef.collection("threads").doc("t_1").set({
    circleId: CIRCLE_ID,
    threadType: "GROUP",
    creatorId: BOB_UID,
    title: "Weekend",
    emoji: "chat",
    memberUids: [ALICE_UID, BOB_UID],
    lastMessageText: "Hi",
    lastSenderName: "Bob",
    lastMessageAt: ts,
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bobCircleRef.collection("threads").doc("t_1").collection("messages").doc("bob_msg").set({
    threadId: "t_1",
    circleId: CIRCLE_ID,
    senderId: BOB_UID,
    senderName: "Bob",
    senderEmoji: "headphones",
    text: "Bob's message",
    messageType: "TEXT",
    reactionEntries: [],
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bobCircleRef.collection("highlights").doc("bob_hl").set({
    circleId: CIRCLE_ID,
    ownerId: BOB_UID,
    name: "Summer",
    itemCount: 1,
    momentIds: ["bob_moment"],
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bobCircleRef.collection("highlights").doc("bob_hl").collection("items").doc("bob_hl_item").set({
    highlightId: "bob_hl",
    circleId: CIRCLE_ID,
    ownerId: BOB_UID,
    mediaType: "PHOTO",
    caption: "Saved snap",
    savedAtEpochMs: Date.now(),
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bobCircleRef.collection("events").doc("bob_ev").set({
    circleId: CIRCLE_ID,
    creatorId: BOB_UID,
    creatorName: "Bob",
    title: "Bob Dinner",
    description: "Italian night",
    category: "DINNER",
    eventDateEpochMs: Date.now() + 86400000 * 5,
    locationName: "Luigi's",
    goingUids: [BOB_UID],
    maybeUids: [],
    declinedUids: [],
    checklistItems: [],
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bobCircleRef.collection("polls").doc("bob_poll").set({
    circleId: CIRCLE_ID,
    creatorId: BOB_UID,
    creatorName: "Bob",
    question: "Best snack?",
    category: "Food",
    options: ["Chips", "Popcorn"],
    allowMultiple: false,
    deadlineEpochMs: Date.now() + 86400000,
    voteEntries: [],
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bobCircleRef.collection("places").doc("bob_place").set({
    circleId: CIRCLE_ID,
    creatorId: BOB_UID,
    creatorName: "Bob",
    title: "Cafe Bob",
    note: "Great coffee",
    category: "FAVORITE",
    addressLabel: "Main St",
    latitude: 51.05,
    longitude: 3.72,
    upvotedByUids: [BOB_UID],
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bobCircleRef.collection("bucketList").doc("bob_bucket").set({
    circleId: CIRCLE_ID,
    creatorId: BOB_UID,
    creatorName: "Bob",
    title: "Learn pottery",
    description: "Take a weekend class",
    categoryKey: "hobby",
    voteUids: [BOB_UID],
    completed: false,
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bobCircleRef.collection("bucketList").doc("bob_bucket").collection("photos").doc("bob_bp").set({
    itemId: "bob_bucket",
    circleId: CIRCLE_ID,
    authorId: BOB_UID,
    authorName: "Bob",
    caption: "First bowl",
    photoB64: "BASE64_BUCKET_PHOTO",
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: ts,
    updatedAt: ts,
  }));
  await assertSucceeds(bobCircleRef.collection("countdowns").doc("bob_cd").set({
    circleId: CIRCLE_ID,
    creatorId: BOB_UID,
    creatorName: "Bob",
    title: "Trip to Tokyo",
    category: "TRIP",
    targetDateEpochMs: Date.now() + 86400000 * 60,
    note: "Flights booked",
    memberUids: [ALICE_UID, BOB_UID],
    createdAt: ts,
    updatedAt: ts,
  }));

  // --- Admin Alice MUST be denied editing or deleting ANY of Bob's items ---
  // Post
  await assertFails(circleRef.collection("posts").doc("bob_post").update({ caption: "Tampered", updatedAt: nowPast() }));
  await assertFails(circleRef.collection("posts").doc("bob_post").update({ locationLabel: "Tampered", updatedAt: nowPast() }));
  await assertFails(circleRef.collection("posts").doc("bob_post").delete());
  // Comment
  await assertFails(circleRef.collection("posts").doc("bob_post").collection("comments").doc("bob_comment").update({ text: "Tampered", edited: true, updatedAt: nowPast() }));
  await assertFails(circleRef.collection("posts").doc("bob_post").collection("comments").doc("bob_comment").delete());
  // Moment (active)
  await assertFails(circleRef.collection("moments").doc("bob_moment").update({ caption: "Tampered", updatedAt: nowPast() }));
  await assertFails(circleRef.collection("moments").doc("bob_moment").delete());
  // Collection photo
  await assertFails(circleRef.collection("collectionPhotos").doc("bob_photo").update({ caption: "Tampered", updatedAt: nowPast() }));
  await assertFails(circleRef.collection("collectionPhotos").doc("bob_photo").delete());
  // Message
  await assertFails(circleRef.collection("threads").doc("t_1").collection("messages").doc("bob_msg").update({ text: "Tampered", edited: true, updatedAt: nowPast() }));
  await assertFails(circleRef.collection("threads").doc("t_1").collection("messages").doc("bob_msg").delete());
  // Highlight + item
  await assertFails(circleRef.collection("highlights").doc("bob_hl").update({ name: "Tampered", updatedAt: nowPast() }));
  await assertFails(circleRef.collection("highlights").doc("bob_hl").delete());
  await assertFails(circleRef.collection("highlights").doc("bob_hl").collection("items").doc("bob_hl_item").update({ caption: "Tampered", updatedAt: nowPast() }));
  await assertFails(circleRef.collection("highlights").doc("bob_hl").collection("items").doc("bob_hl_item").delete());
  // Event
  await assertFails(circleRef.collection("events").doc("bob_ev").update({ title: "Tampered", updatedAt: nowPast() }));
  await assertFails(circleRef.collection("events").doc("bob_ev").update({ locationName: "Tampered", updatedAt: nowPast() }));
  await assertFails(circleRef.collection("events").doc("bob_ev").delete());
  // Poll
  await assertFails(circleRef.collection("polls").doc("bob_poll").update({ question: "Tampered", updatedAt: nowPast() }));
  await assertFails(circleRef.collection("polls").doc("bob_poll").delete());
  // Place
  await assertFails(circleRef.collection("places").doc("bob_place").update({ title: "Tampered", updatedAt: nowPast() }));
  await assertFails(circleRef.collection("places").doc("bob_place").delete());
  // Bucket list + photo
  await assertFails(circleRef.collection("bucketList").doc("bob_bucket").update({ title: "Tampered", updatedAt: nowPast() }));
  await assertFails(circleRef.collection("bucketList").doc("bob_bucket").delete());
  await assertFails(circleRef.collection("bucketList").doc("bob_bucket").collection("photos").doc("bob_bp").delete());
  // Countdown
  await assertFails(circleRef.collection("countdowns").doc("bob_cd").update({ title: "Tampered", updatedAt: nowPast() }));
  await assertFails(circleRef.collection("countdowns").doc("bob_cd").delete());

  // --- Immutable field tampering by author is also denied ---
  await assertFails(bobCircleRef.collection("posts").doc("bob_post").update({ authorId: ALICE_UID, updatedAt: nowPast() }));
  await assertFails(bobCircleRef.collection("posts").doc("bob_post").collection("comments").doc("bob_comment").update({ authorId: ALICE_UID, text: "Sneaky", updatedAt: nowPast() }));
  await assertFails(bobCircleRef.collection("highlights").doc("bob_hl").collection("items").doc("bob_hl_item").update({ circleId: "other_circle", caption: "Sneaky", updatedAt: nowPast() }));

  // --- Collaborative actions by Alice STILL succeed ---
  await assertSucceeds(circleRef.collection("posts").doc("bob_post").update({ likedByUids: [ALICE_UID], reactionEntries: [`heart|${ALICE_UID}`], updatedAt: nowPast() }));
  await assertSucceeds(circleRef.collection("posts").doc("bob_post").collection("comments").doc("bob_comment").update({ likedByUids: [ALICE_UID], updatedAt: nowPast() }));
  await assertSucceeds(circleRef.collection("moments").doc("bob_moment").update({ viewedByUids: [BOB_UID, ALICE_UID], reactionEntries: [`fire|${ALICE_UID}`], updatedAt: nowPast() }));
  await assertSucceeds(circleRef.collection("events").doc("bob_ev").update({ goingUids: [BOB_UID, ALICE_UID], updatedAt: nowPast() }));
  await assertSucceeds(circleRef.collection("polls").doc("bob_poll").update({ voteEntries: [`0|${ALICE_UID}`], updatedAt: nowPast() }));
  await assertSucceeds(circleRef.collection("places").doc("bob_place").update({ upvotedByUids: [BOB_UID, ALICE_UID], updatedAt: nowPast() }));
  await assertSucceeds(circleRef.collection("bucketList").doc("bob_bucket").update({ voteUids: [BOB_UID, ALICE_UID], updatedAt: nowPast() }));

  // --- Author Bob CAN edit and delete his own post ---
  await assertSucceeds(bobCircleRef.collection("posts").doc("bob_post").update({ caption: "Bob updated", updatedAt: nowPast() }));
  await assertSucceeds(bobCircleRef.collection("posts").doc("bob_post").delete());
});

test("Voice posts support creation, playback fields, reactions, author-only delete, and payload bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("circles").doc(CIRCLE_ID).set({
      name: "Sunday Porch",
      description: "Close friends",
      ownerId: ALICE_UID,
      adminUids: [ALICE_UID],
      memberUids: [ALICE_UID, BOB_UID],
      inviteCode: INVITE_CODE,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Valid VOICE post by Bob
  await assertSucceeds(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("voice_1").set({
      circleId: CIRCLE_ID,
      authorId: BOB_UID,
      authorName: "Bob",
      authorEmoji: "headphones",
      mediaType: "VOICE",
      caption: "Quick voice update",
      audioB64: "AAAA_VALID_VOICE_BYTES",
      audioDurationMs: 4200,
      uploadStatus: "READY",
      likedByUids: [],
      viewedByUids: [BOB_UID],
      reactionEntries: [],
      commentCount: 0,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Negative audioDurationMs rejected
  await assertFails(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("voice_neg").set({
      circleId: CIRCLE_ID,
      authorId: BOB_UID,
      authorName: "Bob",
      authorEmoji: "headphones",
      mediaType: "VOICE",
      caption: "Bad duration",
      audioB64: "AAAA",
      audioDurationMs: -1,
      likedByUids: [],
      reactionEntries: [],
      commentCount: 0,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Oversized audioB64 rejected
  await assertFails(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("voice_big").set({
      circleId: CIRCLE_ID,
      authorId: BOB_UID,
      authorName: "Bob",
      authorEmoji: "headphones",
      mediaType: "VOICE",
      caption: "Too large",
      audioB64: "A".repeat(180001),
      audioDurationMs: 5000,
      likedByUids: [],
      reactionEntries: [],
      commentCount: 0,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin Alice can read and react, cannot edit caption or delete Bob's voice post
  await assertSucceeds(aliceDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("voice_1").get());
  await assertSucceeds(aliceDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("voice_1").update({ reactionEntries: [`spark|${ALICE_UID}`], updatedAt: nowPast() }));
  await assertFails(aliceDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("voice_1").update({ caption: "Nope", updatedAt: nowPast() }));
  await assertFails(aliceDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("voice_1").delete());

  // Bob can delete his own voice post
  await assertSucceeds(bobDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("voice_1").delete());
});

test("Story star rating supports changing rating by non-poster without touching caption", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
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

  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("moments").doc("m_rate").set({
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      mediaType: "PHOTO",
      caption: "Rate dinner",
      ratingPrompt: "How did it look?",
      ratingEntries: [],
      ratingX: 0.5,
      ratingY: 0.73,
      ratingScale: 0.9,
      viewedByUids: [ALICE_UID],
      reactionEntries: [],
      expiresAtEpochMs: Date.now() + 86400000,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("moments").doc("m_rate").update({
      ratingEntries: [`${BOB_UID}|3`],
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("moments").doc("m_rate").update({
      ratingEntries: [`${BOB_UID}|5`],
      updatedAt: nowPast(),
    })
  );
  await assertFails(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("moments").doc("m_rate").update({
      ratingEntries: [`${BOB_UID}|4`],
      caption: "Hacked",
      updatedAt: nowPast(),
    })
  );
});

test("Hardened memberUids sync, thread immutability, and author-only edited flag prevent cross-user tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore(); // owner/admin
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore(); // regular member
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore(); // regular member
  const EVE_UID = "eve_outsider_99";
  const ts = nowPast();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("circles").doc(CIRCLE_ID).set({
      name: "Sunday Porch",
      description: "Close friends",
      ownerId: ALICE_UID,
      adminUids: [ALICE_UID],
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      inviteCode: INVITE_CODE,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("circles").doc(CIRCLE_ID).collection("posts").doc("p_alice").set({
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      mediaType: "NOTE",
      caption: "Original",
      likedByUids: [],
      reactionEntries: [],
      commentCount: 0,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("circles").doc(CIRCLE_ID).collection("events").doc("ev_alice").set({
      circleId: CIRCLE_ID,
      creatorId: ALICE_UID,
      creatorName: "Alice",
      title: "Brunch",
      description: "Sunday brunch",
      category: "DINNER",
      eventDateEpochMs: Date.now() + 86400000 * 3,
      locationName: "Cafe",
      goingUids: [ALICE_UID],
      maybeUids: [],
      declinedUids: [],
      checklistItems: [],
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("circles").doc(CIRCLE_ID).collection("polls").doc("poll_alice").set({
      circleId: CIRCLE_ID,
      creatorId: ALICE_UID,
      creatorName: "Alice",
      question: "Movie?",
      category: "Fun",
      options: ["A", "B"],
      allowMultiple: false,
      deadlineEpochMs: Date.now() + 86400000,
      voteEntries: [],
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("circles").doc(CIRCLE_ID).collection("threads").doc("grp_1").set({
      circleId: CIRCLE_ID,
      threadType: "GROUP",
      creatorId: ALICE_UID,
      title: "Trip",
      emoji: "chat",
      memberUids: [ALICE_UID, BOB_UID],
      lastMessageText: "Hey",
      lastSenderName: "Alice",
      lastMessageAt: ts,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Non-author Bob CANNOT strip Carol or Alice from memberUids on events, polls, or posts
  await assertFails(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("events").doc("ev_alice").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: nowPast(),
    })
  );
  await assertFails(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("events").doc("ev_alice").update({
      memberUids: [BOB_UID],
      updatedAt: nowPast(),
    })
  );
  await assertFails(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("polls").doc("poll_alice").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: nowPast(),
    })
  );

  // Non-author Bob CANNOT inject outsider Eve into memberUids
  await assertFails(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("p_alice").update({
      memberUids: [ALICE_UID, BOB_UID, EVE_UID],
      updatedAt: nowPast(),
    })
  );

  // Additive backfill of actual circle member Carol DOES succeed
  await assertSucceeds(
    carolDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("p_alice").update({
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      updatedAt: nowPast(),
    })
  );

  // Non-author Bob CANNOT flip edited flag on Alice's post; author Alice CAN
  await assertFails(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("p_alice").update({
      edited: true,
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("p_alice").update({
      caption: "Updated by Alice",
      edited: true,
      updatedAt: nowPast(),
    })
  );

  // Voluntary self-removal from memberUids works for Bob while preserving Alice & Carol
  await assertSucceeds(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("events").doc("ev_alice").update({
      memberUids: [ALICE_UID, CAROL_UID],
      updatedAt: nowPast(),
    })
  );

  // Thread member Bob CANNOT change threadType or hijack creatorId
  await assertFails(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("threads").doc("grp_1").update({
      threadType: "DM",
      updatedAt: nowPast(),
    })
  );
  await assertFails(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("threads").doc("grp_1").update({
      creatorId: BOB_UID,
      updatedAt: nowPast(),
    })
  );
  // Non-creator Bob CANNOT delete Alice's group thread
  await assertFails(
    bobDb.collection("circles").doc(CIRCLE_ID).collection("threads").doc("grp_1").delete()
  );
});

test("Member dailySongHistory allows 0-3 bounded entries, blocks oversize/4th entries, and isolates edits to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();
  const d0 = "2026-12-29|Track 0|Artist 0|https://www.deezer.com/track/1||Great vibe";
  const d1 = "2026-12-28|Track 1|Artist 1|||";
  const d2 = "2026-12-27|Track 2|Artist 2|||";
  const d3 = "2026-12-26|Track 3|Artist 3|||";

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("circles").doc(CIRCLE_ID).set({
      name: "Sunday Porch",
      description: "Close friends",
      ownerId: ALICE_UID,
      adminUids: [ALICE_UID],
      memberUids: [ALICE_UID, BOB_UID],
      inviteCode: INVITE_CODE,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("circles").doc(CIRCLE_ID).collection("members").doc(ALICE_UID).set({
      userId: ALICE_UID,
      circleId: CIRCLE_ID,
      memberUids: [ALICE_UID, BOB_UID],
      displayName: "Alice",
      handle: "@alice",
      avatarEmoji: "leaf",
      accentHex: "#2E5C49",
      musicGenres: ["Indie"],
      topArtists: ["Lorde"],
      locationSharing: false,
      dailySongEntry: d0,
      dailySongHistory: [d0],
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceMember = aliceDb.collection("circles").doc(CIRCLE_ID).collection("members").doc(ALICE_UID);
  const bobToAlice = bobDb.collection("circles").doc(CIRCLE_ID).collection("members").doc(ALICE_UID);

  await assertSucceeds(aliceMember.update({ dailySongHistory: [], updatedAt: nowPast() }));
  await assertSucceeds(aliceMember.update({ dailySongHistory: [d0], updatedAt: nowPast() }));
  await assertSucceeds(aliceMember.update({ dailySongEntry: d0, dailySongHistory: [d0, d1, d2], updatedAt: nowPast() }));
  await assertFails(aliceMember.update({ dailySongHistory: [d0, d1, d2, d3], updatedAt: nowPast() }));
  await assertFails(aliceMember.update({ dailySongHistory: ["X".repeat(701)], updatedAt: nowPast() }));
  await assertFails(bobToAlice.update({ dailySongHistory: [d1], updatedAt: nowPast() }));
});

test("shareExistingInfoWithNewMembers defaults true, shares existing GROUP chats/messages/comments/photos/items safely, keeps DMs private, and lets only admins toggle it", async () => {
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
      adminUids: [ALICE_UID],
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      inviteCode: INVITE_CODE,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("circles").doc(CIRCLE_ID).collection("threads").doc("grp_legacy").set({
      circleId: CIRCLE_ID,
      threadType: "GROUP",
      creatorId: ALICE_UID,
      title: "Legacy Hangout",
      emoji: "hangout",
      includeAllMembers: false,
      memberUids: [ALICE_UID, BOB_UID],
      lastMessageText: "Hey",
      lastSenderName: "Alice",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("circles").doc(CIRCLE_ID).collection("threads").doc("grp_legacy").collection("messages").doc("msg_1").set({
      threadId: "grp_legacy",
      circleId: CIRCLE_ID,
      senderId: ALICE_UID,
      senderName: "Alice",
      senderEmoji: "leaf",
      text: "Welcome earlier message!",
      messageType: "TEXT",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("circles").doc(CIRCLE_ID).collection("threads").doc("dm_alice_bob").set({
      circleId: CIRCLE_ID,
      threadType: "DM",
      creatorId: ALICE_UID,
      title: "Alice & Bob",
      emoji: "chat",
      memberUids: [ALICE_UID, BOB_UID],
      lastMessageText: "Secret DM",
      lastSenderName: "Alice",
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("circles").doc(CIRCLE_ID).collection("posts").doc("post_1").set({
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      mediaType: "NOTE",
      caption: "Old post",
      likedByUids: [],
      commentCount: 1,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("circles").doc(CIRCLE_ID).collection("posts").doc("post_1").collection("comments").doc("c_1").set({
      postId: "post_1",
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      authorEmoji: "leaf",
      text: "Old comment",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("circles").doc(CIRCLE_ID).collection("bucketList").doc("b_1").set({
      circleId: CIRCLE_ID,
      creatorId: ALICE_UID,
      creatorName: "Alice",
      title: "Road trip",
      description: "Coastline",
      categoryKey: "trip",
      voteUids: [],
      completed: false,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("circles").doc(CIRCLE_ID).collection("bucketList").doc("b_1").collection("photos").doc("bp_1").set({
      itemId: "b_1",
      circleId: CIRCLE_ID,
      authorId: ALICE_UID,
      authorName: "Alice",
      caption: "Coast",
      photoB64: "data:image/jpeg;base64,AAAAAAAAAAAA",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("circles").doc(CIRCLE_ID).collection("highlights").doc("hl_1").set({
      circleId: CIRCLE_ID,
      ownerId: ALICE_UID,
      name: "Summer",
      itemCount: 1,
      momentIds: ["m_1"],
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("circles").doc(CIRCLE_ID).collection("highlights").doc("hl_1").collection("items").doc("hli_1").set({
      highlightId: "hl_1",
      circleId: CIRCLE_ID,
      ownerId: ALICE_UID,
      mediaType: "NOTE",
      caption: "Warm evening",
      savedAtEpochMs: Date.now() - 5000,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // 1. Default ON: Carol can list & join legacy GROUP chat (never DM!)
  await assertSucceeds(
    carolDb.collection("circles").doc(CIRCLE_ID).collection("threads")
      .where("threadType", "==", "GROUP").get()
  );
  await assertFails(
    carolDb.collection("circles").doc(CIRCLE_ID).collection("threads").doc("dm_alice_bob").get()
  );
  await assertFails(
    carolDb.collection("circles").doc(CIRCLE_ID).collection("threads").doc("dm_alice_bob").update({
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    carolDb.collection("circles").doc(CIRCLE_ID).collection("threads").doc("grp_legacy").update({
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      updatedAt: nowPast(),
    })
  );

  // 2. Now that Carol joined grp_legacy, she can read & backfill its historical messages
  await assertSucceeds(
    carolDb.collection("circles").doc(CIRCLE_ID).collection("threads").doc("grp_legacy").collection("messages").get()
  );
  await assertSucceeds(
    carolDb.collection("circles").doc(CIRCLE_ID).collection("threads").doc("grp_legacy").collection("messages").doc("msg_1").update({
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      updatedAt: nowPast(),
    })
  );

  // 3. Carol can backfill memberUids on post comments, bucket photos, and highlight items
  await assertSucceeds(
    carolDb.collection("circles").doc(CIRCLE_ID).collection("posts").doc("post_1").collection("comments").doc("c_1").update({
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    carolDb.collection("circles").doc(CIRCLE_ID).collection("bucketList").doc("b_1").collection("photos").doc("bp_1").update({
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    carolDb.collection("circles").doc(CIRCLE_ID).collection("highlights").doc("hl_1").collection("items").doc("hli_1").update({
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      updatedAt: nowPast(),
    })
  );

  // 4. Non-admin Bob CANNOT flip shareExistingInfoWithNewMembers; admin Alice CAN
  await assertFails(
    bobDb.collection("circles").doc(CIRCLE_ID).update({
      shareExistingInfoWithNewMembers: false,
      updatedAt: nowPast(),
    })
  );
  await assertSucceeds(
    aliceDb.collection("circles").doc(CIRCLE_ID).update({
      shareExistingInfoWithNewMembers: false,
      updatedAt: nowPast(),
    })
  );

  // 5. With sharing OFF, Carol cannot list/join a separate non-includeAllMembers GROUP chat
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("circles").doc(CIRCLE_ID).collection("threads").doc("grp_private").set({
      circleId: CIRCLE_ID,
      threadType: "GROUP",
      creatorId: ALICE_UID,
      title: "Private Subgroup",
      emoji: "hangout",
      includeAllMembers: false,
      memberUids: [ALICE_UID, BOB_UID],
      lastMessageText: "Shh",
      lastSenderName: "Alice",
      createdAt: ts,
      updatedAt: ts,
    });
  });
  await assertFails(
    carolDb.collection("circles").doc(CIRCLE_ID).collection("threads")
      .where("threadType", "==", "GROUP").get()
  );
  await assertFails(
    carolDb.collection("circles").doc(CIRCLE_ID).collection("threads").doc("grp_private").update({
      memberUids: [ALICE_UID, BOB_UID, CAROL_UID],
      updatedAt: nowPast(),
    })
  );
});




