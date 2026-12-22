const { onDocumentCreated, onDocumentUpdated } = require("firebase-functions/v2/firestore");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

initializeApp();

const DATABASE_ID = "ai-studio-android-kith-51dc40b0-e1b5-4f08-a04c-cc2337d7a092";
const db = getFirestore(DATABASE_ID);

const PREF_KEY_BY_CATEGORY = {
  messages: "notifyMessages",
  free: "notifyFreePings",
  moments: "notifyMoments",
  polls: "notifyPolls",
  events: "notifyEventsCountdowns",
  bucket: "notifyBucketList",
};

const CHANNEL_BY_CATEGORY = {
  messages: "kith_messages",
  free: "kith_free_pings",
  moments: "kith_moments",
  polls: "kith_polls",
  events: "kith_events",
  bucket: "kith_bucket",
};

/**
 * Sends FCM multicast pushes to all opted-in devices of targetUids (excluding actorUid).
 * Automatically prunes invalid/unregistered device tokens.
 */
async function sendCirclePush({
  targetUids,
  actorUid,
  category,
  title,
  body,
  data = {},
  isGroupMessage = false,
  messageText = "",
  replyToSenderName = "",
}) {
  const recipients = [...new Set((targetUids || []).filter((uid) => uid && uid !== actorUid))];
  if (!recipients.length) return;

  const prefKey = PREF_KEY_BY_CATEGORY[category];
  const channelId = CHANNEL_BY_CATEGORY[category] || "kith_messages";
  const lowerText = String(messageText || body || "").toLowerCase();
  const hasBroadcastMention = lowerText.includes("@all") || lowerText.includes("@everyone") || lowerText.includes("@here");
  const lowerReplyName = String(replyToSenderName || "").trim().toLowerCase();
  const burstRefs = [];
  const immediateRefs = [];

  await Promise.all(
    recipients.map(async (uid) => {
      const [devicesSnap, userDoc] = await Promise.all([
        db.collection("users").doc(uid).collection("devices").get(),
        isGroupMessage ? db.collection("users").doc(uid).get().catch(() => null) : Promise.resolve(null),
      ]);
      const userData = userDoc && userDoc.exists ? userDoc.data() : null;
      const firstName = String(userData?.displayName || "").trim().split(/\s+/)[0]?.toLowerCase() || "";
      const handle = String(userData?.handle || "").replace(/^@/, "").trim().toLowerCase();
      const isMentionedOrReplied =
        hasBroadcastMention ||
        (firstName.length >= 2 && lowerText.includes(`@${firstName}`)) ||
        (handle.length >= 2 && lowerText.includes(`@${handle}`)) ||
        (lowerReplyName && firstName.length >= 2 && lowerReplyName.startsWith(firstName));

      devicesSnap.forEach((doc) => {
        const d = doc.data();
        if (!d || typeof d.token !== "string" || d.token.length < 10) return;
        if (prefKey && d[prefKey] === false) return;
        // Respect "Only @mentions in groups" — DMs, replies, @mentions, and free pings always come through
        if (isGroupMessage && d.onlyMentionsInGroups === true && !isMentionedOrReplied) return;

        if (isGroupMessage && d.groupBurstAlerts !== false && !isMentionedOrReplied) {
          burstRefs.push({ ref: doc.ref, token: d.token });
        } else {
          immediateRefs.push({ ref: doc.ref, token: d.token });
        }
      });
    })
  );

  const payloadData = Object.fromEntries(
    Object.entries({ category, title, body, ...data })
      .filter(([, v]) => v !== undefined && v !== null)
      .map(([k, v]) => [k, String(v)])
  );

  const sendBatch = async (refs, collapseGroup) => {
    if (!refs.length) return;
    const isHigh = !collapseGroup && (category === "messages" || category === "free");
    const response = await getMessaging().sendEachForMulticast({
      tokens: refs.map((entry) => entry.token),
      notification: { title, body },
      data: payloadData,
      android: {
        priority: isHigh ? "high" : "normal",
        collapseKey: collapseGroup ? (payloadData.threadId || category) : undefined,
        ttl: 3600 * 1000 * 24,
        notification: {
          channelId,
          icon: "ic_kith_notif",
          sound: "default",
          tag: payloadData.threadId || payloadData.eventId || category,
          clickAction: "OPEN_KITH_ACTIVITY",
        },
      },
    });

    const staleDeletes = [];
    response.responses.forEach((res, idx) => {
      if (!res.success && res.error) {
        const code = res.error.code;
        if (
          code === "messaging/registration-token-not-registered" ||
          code === "messaging/invalid-registration-token"
        ) {
          staleDeletes.push(refs[idx].ref.delete().catch(() => {}));
        }
      }
    });
    await Promise.all(staleDeletes);
  };

  await Promise.all([
    sendBatch(immediateRefs, false),
    sendBatch(burstRefs, true),
  ]);
}


exports.onMessageCreated = onDocumentCreated(
  { document: "circles/{circleId}/threads/{threadId}/messages/{messageId}", database: DATABASE_ID },
  async (event) => {
    const msg = event.data?.data();
    if (!msg) return;
    const body =
      msg.messageType === "PHOTO" ? "Sent a photo" :
      msg.messageType === "VOICE" ? "Sent a voice note" :
      msg.messageType === "MUSIC" ? `Shared a song: ${msg.attachmentTitle || msg.text || ""}` :
      msg.messageType === "FILE" ? `Sent a file: ${msg.attachmentTitle || "Attachment"}` :
      msg.text || "New message";
    const isGroupMessage = Array.isArray(msg.memberUids) && msg.memberUids.length > 2;
    await sendCirclePush({
      targetUids: msg.memberUids,
      actorUid: msg.senderId,
      category: "messages",
      title: msg.senderName || "New message",
      body,
      isGroupMessage,
      messageText: msg.text || "",
      replyToSenderName: msg.replyToSenderName || "",
      data: {
        tab: "chats",
        circleId: event.params.circleId,
        threadId: event.params.threadId,
        eventId: event.params.messageId,
      },
    });
  }
);

exports.onMomentCreated = onDocumentCreated(
  { document: "circles/{circleId}/moments/{momentId}", database: DATABASE_ID },
  async (event) => {
    const m = event.data?.data();
    if (!m) return;
    await sendCirclePush({
      targetUids: m.memberUids,
      actorUid: m.authorId,
      category: "moments",
      title: `${m.authorName || "A friend"} shared a Moment`,
      body: m.caption || m.trackTitle || "Tap to view in your circle",
      data: { tab: "feed", eventId: event.params.momentId },
    });
  }
);

exports.onPostCreated = onDocumentCreated(
  { document: "circles/{circleId}/posts/{postId}", database: DATABASE_ID },
  async (event) => {
    const p = event.data?.data();
    if (!p) return;
    await sendCirclePush({
      targetUids: p.memberUids,
      actorUid: p.authorId,
      category: "moments",
      title: `${p.authorName || "A friend"} posted in Kith`,
      body: p.caption || p.trackTitle || "New post in your circle",
      data: { tab: "feed", eventId: event.params.postId },
    });
  }
);

exports.onPollCreated = onDocumentCreated(
  { document: "circles/{circleId}/polls/{pollId}", database: DATABASE_ID },
  async (event) => {
    const poll = event.data?.data();
    if (!poll) return;
    await sendCirclePush({
      targetUids: poll.memberUids,
      actorUid: poll.creatorId,
      category: "polls",
      title: `${poll.creatorName || "A friend"} started a poll`,
      body: poll.question || "Tap to vote",
      data: { tab: "plans", eventId: event.params.pollId },
    });
  }
);

exports.onEventCreated = onDocumentCreated(
  { document: "circles/{circleId}/events/{eventId}", database: DATABASE_ID },
  async (event) => {
    const ev = event.data?.data();
    if (!ev) return;
    await sendCirclePush({
      targetUids: ev.memberUids,
      actorUid: ev.creatorId,
      category: "events",
      title: `New plan: ${ev.title || "Hangout"}`,
      body: ev.locationName ? `At ${ev.locationName}` : "Tap to vote on a date",
      data: { tab: "plans", eventId: event.params.eventId },
    });
  }
);

exports.onBucketItemCreated = onDocumentCreated(
  { document: "circles/{circleId}/bucketList/{itemId}", database: DATABASE_ID },
  async (event) => {
    const item = event.data?.data();
    if (!item) return;
    await sendCirclePush({
      targetUids: item.memberUids,
      actorUid: item.creatorId,
      category: "bucket",
      title: "New shared list idea",
      body: item.title || "Check out what was added",
      data: { tab: "plans", eventId: event.params.itemId },
    });
  }
);

exports.onMemberFreePing = onDocumentUpdated(
  { document: "circles/{circleId}/members/{memberUid}", database: DATABASE_ID },
  async (event) => {
    const before = event.data?.before?.data();
    const after = event.data?.after?.data();
    if (!before || !after) return;

    const prevUntil = Number(before.freeUntilEpochMs || 0);
    const currUntil = Number(after.freeUntilEpochMs || 0);
    if (currUntil <= prevUntil || currUntil <= Date.now()) return;

    await sendCirclePush({
      targetUids: after.memberUids,
      actorUid: event.params.memberUid,
      category: "free",
      title: `${after.displayName || "A friend"} is free right now`,
      body: after.freeStatusNote || "Tap to message them directly",
      data: {
        tab: "chats",
        dmUid: event.params.memberUid,
        eventId: `free_${event.params.memberUid}_${currUntil}`,
      },
    });
  }
);

exports.onDebtReminderCreated = onDocumentCreated(
  { document: "circles/{circleId}/debtReminders/{reminderId}", database: DATABASE_ID },
  async (event) => {
    const r = event.data?.data();
    if (!r || !r.recipientId) return;
    const euros = (Number(r.amountCents || 0) / 100).toFixed(2);
    await sendCirclePush({
      targetUids: [r.recipientId],
      actorUid: r.senderId,
      category: "events",
      title: `Friendly nudge from ${r.senderName || "a friend"}`,
      body: r.message || `Quick reminder about €${euros} — no rush!`,
      data: {
        tab: "plans",
        circleId: event.params.circleId,
        eventId: r.eventId || event.params.reminderId,
      },
    });
  }
);

