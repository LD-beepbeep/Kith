package com.example.data

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Lightweight hourly background check (~every 60 min, batched politely by Android Doze)
 * that scans all joined circles for unread messages, active moments, polls, and "Free now" pings
 * so users still receive alerts even when Kith isn't open and FCM isn't triggered.
 */
class KithBackgroundCheckService : JobService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters?): Boolean {
        val appCtx = applicationContext
        serviceScope.launch {
            try {
                runCheck(appCtx)
            } catch (e: Exception) {
                KithDiagnostics.recordError("BgCheck", "Hourly notification check failed", e)
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        serviceScope.cancel()
        return true
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private suspend fun runCheck(context: Context) {
        val uid = Firebase.auth.currentUser?.uid ?: return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val nowMs = System.currentTimeMillis()
        val lastCheckMs = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
        if (lastCheckMs == 0L) {
            // First run sets the baseline so we don't spam old history
            prefs.edit().putLong(KEY_LAST_CHECK_MS, nowMs).apply()
            return
        }

        val notifHelper = KithNotificationHelper(context)
        if (!notifHelper.canPostNotifications()) return

        val settings = runCatching {
            SettingsPreferences(context).settingsFlow.firstOrNull()
        }.getOrNull() ?: KithUserSettings()

        val dbId = context.getString(com.example.R.string.firestore_database_id)
        val db = if (dbId.isNotBlank()) FirebaseFirestore.getInstance(dbId) else FirebaseFirestore.getInstance()
        val userDoc = db.collection("users").document(uid).get().await()
        val circleIds = buildSet {
            (userDoc.get("circleIds") as? List<*>)?.filterIsInstance<String>()?.forEach { if (it.isNotBlank()) add(it) }
            userDoc.getString("circleId")?.takeIf { it.isNotBlank() }?.let { add(it) }
        }
        if (circleIds.isEmpty()) {
            prefs.edit().putLong(KEY_LAST_CHECK_MS, nowMs).apply()
            return
        }

        for (cid in circleIds.take(10)) {
            val circleDoc = runCatching { db.collection("circles").document(cid).get().await() }.getOrNull()
            val circleName = circleDoc?.getString("name").orEmpty().ifBlank { "Kith" }

            // 1. New messages across threads the user belongs to
            if (settings.notifyMessages) {
                val threadsSnap = runCatching {
                    db.collection("circles").document(cid).collection("threads")
                        .whereArrayContains("memberUids", uid)
                        .limit(12)
                        .get()
                        .await()
                }.getOrNull()
                threadsSnap?.documents?.forEach { doc ->
                    val ts = (doc.getTimestamp("lastMessageAt") ?: doc.getTimestamp("updatedAt"))?.toDate()?.time ?: 0L
                    val lastText = doc.getString("lastMessageText").orEmpty()
                    val lastSender = doc.getString("lastSenderName").orEmpty()
                    val title = doc.getString("title").orEmpty().ifBlank { circleName }
                    val myName = userDoc.getString("displayName").orEmpty()
                    if (ts > lastCheckMs && lastText.isNotBlank() && !lastSender.equals(myName, ignoreCase = true)) {
                        notifHelper.maybeNotify(
                            settings = settings,
                            category = NotificationCategory.MESSAGES,
                            notifId = ("bg_msg_${doc.id}").hashCode(),
                            title = "$title ($circleName)",
                            body = if (lastSender.isNotBlank()) "$lastSender: $lastText" else lastText,
                            openTab = "chats",
                            openThreadId = doc.id,
                            openCircleId = cid
                        )
                    }
                }
            }

            // 2. Active new moments posted since last check
            if (settings.notifyMoments) {
                val momentsSnap = runCatching {
                    db.collection("circles").document(cid).collection("moments")
                        .whereArrayContains("memberUids", uid)
                        .limit(8)
                        .get()
                        .await()
                }.getOrNull()
                momentsSnap?.documents?.forEach { doc ->
                    val authorId = doc.getString("authorId").orEmpty()
                    val authorName = doc.getString("authorName").orEmpty().ifBlank { "A friend" }
                    val expiresAt = doc.getLong("expiresAtEpochMs") ?: 0L
                    val ts = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                    if (authorId != uid && ts > lastCheckMs && (expiresAt == 0L || expiresAt > nowMs)) {
                        val caption = doc.getString("caption").orEmpty().ifBlank { "Shared a new Moment" }
                        notifHelper.maybeNotify(
                            settings = settings,
                            category = NotificationCategory.MOMENTS,
                            notifId = ("bg_mom_${doc.id}").hashCode(),
                            title = "$authorName ($circleName)",
                            body = caption,
                            openTab = "feed",
                            openCircleId = cid
                        )
                    }
                }
            }

            // 3. Open "Free now" pings
            if (settings.notifyFreePings) {
                val membersSnap = runCatching {
                    db.collection("circles").document(cid).collection("members")
                        .whereArrayContains("memberUids", uid)
                        .limit(20)
                        .get()
                        .await()
                }.getOrNull()
                membersSnap?.documents?.forEach { doc ->
                    val memberUid = doc.getString("userId") ?: doc.id
                    val freeUntil = doc.getLong("freeUntilEpochMs") ?: 0L
                    val updatedAt = doc.getTimestamp("updatedAt")?.toDate()?.time ?: 0L
                    if (memberUid != uid && freeUntil > nowMs && updatedAt > lastCheckMs) {
                        val name = doc.getString("displayName").orEmpty().ifBlank { "A friend" }
                        val note = doc.getString("freeStatusNote").orEmpty().ifBlank { "Free to hang out" }
                        notifHelper.maybeNotify(
                            settings = settings,
                            category = NotificationCategory.FREE_PINGS,
                            notifId = ("bg_free_${cid}_$memberUid").hashCode(),
                            title = "$name is free ($circleName)",
                            body = note,
                            openTab = "chats",
                            openDmUid = memberUid,
                            openCircleId = cid
                        )
                    }
                }
            }
        }

        prefs.edit().putLong(KEY_LAST_CHECK_MS, nowMs).apply()
    }

    companion object {
        private const val JOB_ID = 4109
        private const val PREFS_NAME = "kith_bg_notif_prefs"
        private const val KEY_LAST_CHECK_MS = "last_check_ms"
        private const val INTERVAL_MS = 60L * 60_000L // ~1 hour

        fun schedule(context: Context) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            val existing = scheduler.getPendingJob(JOB_ID)
            if (existing != null) return
            val component = ComponentName(context, KithBackgroundCheckService::class.java)
            val info = JobInfo.Builder(JOB_ID, component)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPeriodic(INTERVAL_MS, 15L * 60_000L)
                .setPersisted(false)
                .build()
            runCatching { scheduler.schedule(info) }
        }

        fun markCheckedNow(context: Context) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis())
                .apply()
        }
    }
}
