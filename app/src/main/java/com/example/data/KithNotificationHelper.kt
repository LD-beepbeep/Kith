package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.ui.CircleSpaceData

enum class NotificationCategory(val label: String, val channelId: String) {
    MESSAGES("Messages & replies", "kith_messages"),
    FREE_PINGS("I'm free pings", "kith_free_pings"),
    MOMENTS("New moments", "kith_moments"),
    POLLS("Group polls & results", "kith_polls"),
    EVENTS_COUNTDOWNS("Plans & countdowns", "kith_events"),
    BUCKET_LIST("Shared list updates", "kith_bucket")
}

data class ActivityNotification(
    val id: String,
    val category: NotificationCategory,
    val title: String,
    val subtitle: String,
    val timestampMs: Long,
    val deepLinkTab: String? = null,
    val deepLinkDmUid: String? = null,
    val deepLinkThreadId: String? = null
)

class KithNotificationHelper(private val context: Context) {

    companion object {
        const val EXTRA_OPEN_TAB = "kith_open_tab"
        const val EXTRA_OPEN_DM_UID = "kith_open_dm_uid"
        const val EXTRA_OPEN_THREAD_ID = "kith_open_thread_id"
        const val EXTRA_OPEN_PLANS_SECTION = "kith_open_plans_section"
        const val EXTRA_OPEN_CIRCLE_ID = "kith_open_circle_id"
    }

    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        NotificationCategory.entries.forEach { category ->
            val importance = if (category == NotificationCategory.FREE_PINGS || category == NotificationCategory.MESSAGES) {
                NotificationManager.IMPORTANCE_HIGH
            } else {
                NotificationManager.IMPORTANCE_DEFAULT
            }
            val channel = NotificationChannel(
                category.channelId,
                category.label,
                importance
            ).apply {
                description = "Alerts for ${category.label.lowercase()} in your Kith circles"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun canPostNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun maybeNotify(
        settings: KithUserSettings,
        category: NotificationCategory,
        notifId: Int,
        title: String,
        body: String,
        openTab: String? = null,
        openDmUid: String? = null,
        openThreadId: String? = null,
        openPlansSection: String? = null,
        openCircleId: String? = null
    ) {
        val enabled = when (category) {
            NotificationCategory.MESSAGES -> settings.notifyMessages
            NotificationCategory.FREE_PINGS -> settings.notifyFreePings
            NotificationCategory.MOMENTS -> settings.notifyMoments
            NotificationCategory.POLLS -> settings.notifyPolls
            NotificationCategory.EVENTS_COUNTDOWNS -> settings.notifyEventsCountdowns
            NotificationCategory.BUCKET_LIST -> settings.notifyBucketList
        }
        if (!enabled || !canPostNotifications()) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = "com.aistudio.kith.OPEN_NOTIF_$notifId"
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (openTab != null) putExtra(EXTRA_OPEN_TAB, openTab)
            if (openDmUid != null) putExtra(EXTRA_OPEN_DM_UID, openDmUid)
            if (openThreadId != null) putExtra(EXTRA_OPEN_THREAD_ID, openThreadId)
            if (openPlansSection != null) putExtra(EXTRA_OPEN_PLANS_SECTION, openPlansSection)
            if (openCircleId != null) putExtra(EXTRA_OPEN_CIRCLE_ID, openCircleId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val priority = if (category == NotificationCategory.FREE_PINGS || category == NotificationCategory.MESSAGES) {
            NotificationCompat.PRIORITY_HIGH
        } else {
            NotificationCompat.PRIORITY_DEFAULT
        }

        val builder = NotificationCompat.Builder(context, category.channelId)
            .setSmallIcon(R.drawable.ic_kith_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(priority)

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        }
    }

    fun buildActivityFeed(space: CircleSpaceData, currentUid: String): List<ActivityNotification> {
        val items = mutableListOf<ActivityNotification>()
        val now = System.currentTimeMillis()

        space.members
            .filter { it.userId != currentUid && it.isFreeNow(now) }
            .forEach { m ->
                items += ActivityNotification(
                    id = "free_${m.userId}_${m.freeUntilEpochMs}",
                    category = NotificationCategory.FREE_PINGS,
                    title = "${m.displayName} is free right now",
                    subtitle = m.freeStatusNote.orEmpty().ifBlank { "Tap to send a quick message" },
                    timestampMs = ((m.freeUntilEpochMs ?: 0L) - 2 * 3_600_000L).coerceAtMost(now),
                    deepLinkTab = "chats",
                    deepLinkDmUid = m.userId
                )
            }

        space.moments
            .filter { it.isActive(now) && it.authorId != currentUid }
            .take(5)
            .forEach { m ->
                items += ActivityNotification(
                    id = "moment_${m.id}",
                    category = NotificationCategory.MOMENTS,
                    title = "${m.authorName} shared a Moment",
                    subtitle = m.caption.ifBlank { m.trackTitle ?: m.mediaTypeEnum().label },
                    timestampMs = m.createdAt?.toDate()?.time ?: now,
                    deepLinkTab = "feed"
                )
            }

        space.threads
            .filter { it.lastSenderName.isNotBlank() && it.lastMessageText.isNotBlank() }
            .take(5)
            .forEach { t ->
                items += ActivityNotification(
                    id = "thread_${t.id}",
                    category = NotificationCategory.MESSAGES,
                    title = t.title,
                    subtitle = "${t.lastSenderName}: ${t.lastMessageText}",
                    timestampMs = (t.lastMessageAt ?: t.updatedAt ?: t.createdAt)?.toDate()?.time ?: now,
                    deepLinkTab = "chats",
                    deepLinkThreadId = t.id
                )
            }

        space.polls.take(5).forEach { poll ->
            val closed = poll.isClosed(now)
            val winnerText = if (closed) {
                val winIndices = poll.winningOptionIndices()
                if (winIndices.isEmpty()) "Closed with no votes"
                else "Result: ${winIndices.joinToString(", ") { poll.options.getOrElse(it) { "" } }}"
            } else {
                "${poll.totalUniqueVoters()} voted so far"
            }
            items += ActivityNotification(
                id = "poll_${poll.id}",
                category = NotificationCategory.POLLS,
                title = if (closed) "Poll closed: ${poll.question}" else "Vote open: ${poll.question}",
                subtitle = winnerText,
                timestampMs = (poll.updatedAt ?: poll.createdAt)?.toDate()?.time ?: now,
                deepLinkTab = "plans"
            )
        }

        space.countdowns
            .filter { it.daysRemaining(now) <= 7L }
            .take(4)
            .forEach { cd ->
                val days = cd.daysRemaining(now)
                items += ActivityNotification(
                    id = "countdown_${cd.id}",
                    category = NotificationCategory.EVENTS_COUNTDOWNS,
                    title = cd.title,
                    subtitle = if (days == 0L) "Today" else "$days days left",
                    timestampMs = cd.createdAt?.toDate()?.time ?: now,
                    deepLinkTab = "plans"
                )
            }

        space.events.take(4).forEach { ev ->
            items += ActivityNotification(
                id = "event_${ev.id}",
                category = NotificationCategory.EVENTS_COUNTDOWNS,
                title = ev.title,
                subtitle = "${ev.statusEnum().label} at ${ev.locationName}",
                timestampMs = (ev.updatedAt ?: ev.createdAt)?.toDate()?.time ?: now,
                deepLinkTab = "plans"
            )
        }

        space.bucketList.take(4).forEach { b ->
            items += ActivityNotification(
                id = "bucket_${b.id}",
                category = NotificationCategory.BUCKET_LIST,
                title = if (b.completed) "Completed: ${b.title}" else "List: ${b.title}",
                subtitle = if (b.completed) (b.completionNote ?: "Marked completed") else "${b.voteUids.size} votes",
                timestampMs = (b.updatedAt ?: b.createdAt)?.toDate()?.time ?: now,
                deepLinkTab = "plans"
            )
        }

        return items.sortedByDescending { it.timestampMs }
    }
}
