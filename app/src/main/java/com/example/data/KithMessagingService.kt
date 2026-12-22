package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

/**
 * Handles Firebase Cloud Messaging token registration and incoming background push payloads.
 * Push delivery is powered by Firebase Cloud Functions v2 (see /functions/index.js).
 */
class KithMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val appCtx = applicationContext
        serviceScope.launch {
            val prefs = runCatching { SettingsPreferences(appCtx).settingsFlow.first() }
                .getOrDefault(KithUserSettings())
            saveTokenToFirestore(appCtx, token, prefs)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val title = message.notification?.title ?: data["title"].orEmpty().ifBlank { "Kith" }
        val body = message.notification?.body ?: data["body"].orEmpty()
        if (body.isBlank() && title.isBlank()) return

        val category = when (data["category"]?.lowercase()) {
            "free", "free_pings" -> NotificationCategory.FREE_PINGS
            "moments" -> NotificationCategory.MOMENTS
            "polls" -> NotificationCategory.POLLS
            "events", "countdowns" -> NotificationCategory.EVENTS_COUNTDOWNS
            "bucket", "list" -> NotificationCategory.BUCKET_LIST
            else -> NotificationCategory.MESSAGES
        }

        val tab = data["tab"]
        val dmUid = data["dmUid"]
        val threadId = data["threadId"]
        val circleId = data["circleId"]
        val plansSection = when (data["category"]?.lowercase()) {
            "polls" -> "polls"
            "bucket", "list" -> "bucket"
            "events", "countdowns" -> "calendar"
            else -> data["plansSection"]
        }
        val notifId = (data["eventId"] ?: "$title|$body").hashCode()

        serviceScope.launch {
            val appCtx = applicationContext
            val prefs = runCatching { SettingsPreferences(appCtx).settingsFlow.first() }
                .getOrDefault(KithUserSettings())
            KithNotificationHelper(appCtx).maybeNotify(
                settings = prefs,
                category = category,
                notifId = notifId,
                title = title,
                body = body,
                openTab = tab,
                openDmUid = dmUid,
                openThreadId = threadId,
                openPlansSection = plansSection,
                openCircleId = circleId
            )
        }
    }

    companion object {
        private const val TAG = "KithMessagingService"

        suspend fun syncCurrentToken(context: Context, settings: KithUserSettings) {
            if (Firebase.auth.currentUser == null) return
            val token = runCatching { FirebaseMessaging.getInstance().token.await() }
                .onFailure { Log.w(TAG, "Unable to fetch FCM token", it) }
                .getOrNull() ?: return
            saveTokenToFirestore(context.applicationContext, token, settings)
        }

        suspend fun saveTokenToFirestore(
            context: Context,
            token: String,
            settings: KithUserSettings
        ) {
            val uid = Firebase.auth.currentUser?.uid ?: return
            if (token.length < 10) return
            val deviceId = hashTokenId(token)
            val databaseId = runCatching { context.getString(R.string.firestore_database_id) }
                .getOrNull()
                ?.takeIf { it.isNotBlank() } ?: return
            val db = FirebaseFirestore.getInstance(databaseId)
            val payload = hashMapOf(
                "token" to token,
                "platform" to "android",
                "notifyMessages" to settings.notifyMessages,
                "notifyFreePings" to settings.notifyFreePings,
                "notifyMoments" to settings.notifyMoments,
                "notifyPolls" to settings.notifyPolls,
                "notifyEventsCountdowns" to settings.notifyEventsCountdowns,
                "notifyBucketList" to settings.notifyBucketList,
                "groupBurstAlerts" to settings.groupBurstAlerts,
                "onlyMentionsInGroups" to settings.onlyMentionsInGroups,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            runCatching {
                db.collection("users").document(uid)
                    .collection("devices").document(deviceId)
                    .set(payload, SetOptions.merge())
                    .await()
            }.onFailure {
                KithDiagnostics.recordError(TAG, "FCM token sync failed", it)
                Log.w(TAG, "Could not sync FCM token", it)
            }
        }

        private fun hashTokenId(token: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.UTF_8))
            return "and_" + bytes.take(12).joinToString("") { "%02x".format(it) }
        }
    }
}
