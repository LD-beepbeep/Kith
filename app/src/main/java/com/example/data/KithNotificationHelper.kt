package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.CircleSpaceData

enum class NotificationCategory(val label: String, val channelId: String) {
    MESSAGES("Messages & replies", "kith_messages"),
    MOMENTS("New moments", "kith_moments"),
    POLLS("Group polls & results", "kith_polls"),
    EVENTS_COUNTDOWNS("Plans & countdowns", "kith_events"),
    BUCKET_LIST("Bucket list updates", "kith_bucket")
}

data class ActivityNotification(
    val id: String,
    val category: NotificationCategory,
    val title: String,
    val subtitle: String,
    val timestampMs: Long
)

class KithNotificationHelper(private val context: Context) {

    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        NotificationCategory.entries.forEach { category ->
            val channel = NotificationChannel(
                category.channelId,
                category.label,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications for ${category.label.lowercase()} in your Kith circles"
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
        body: String
    ) {
        val enabled = when (category) {
            NotificationCategory.MESSAGES -> settings.notifyMessages
            NotificationCategory.MOMENTS -> settings.notifyMoments
            NotificationCategory.POLLS -> settings.notifyPolls
            NotificationCategory.EVENTS_COUNTDOWNS -> settings.notifyEventsCountdowns
            NotificationCategory.BUCKET_LIST -> settings.notifyBucketList
        }
        if (!enabled || !canPostNotifications()) return

        val builder = NotificationCompat.Builder(context, category.channelId)
            .setSmallIcon(R.drawable.ic_kith_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        }
    }

    fun buildActivityFeed(space: CircleSpaceData, currentUid: String): List<ActivityNotification> {
        val items = mutableListOf<ActivityNotification>()
        val now = System.currentTimeMillis()

        space.moments
            .filter { it.isActive(now) && it.authorId != currentUid }
            .take(5)
            .forEach { m ->
                items += ActivityNotification(
                    id = "moment_${m.id}",
                    category = NotificationCategory.MOMENTS,
                    title = "${m.authorName} shared a Moment",
                    subtitle = m.caption.ifBlank { m.trackTitle ?: m.mediaTypeEnum().label },
                    timestampMs = m.createdAt?.toDate()?.time ?: now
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
                    timestampMs = (t.lastMessageAt ?: t.updatedAt ?: t.createdAt)?.toDate()?.time ?: now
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
                timestampMs = (poll.updatedAt ?: poll.createdAt)?.toDate()?.time ?: now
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
                    subtitle = if (days == 0L) "Today!" else "$days days left",
                    timestampMs = cd.createdAt?.toDate()?.time ?: now
                )
            }

        space.events.take(4).forEach { ev ->
            items += ActivityNotification(
                id = "event_${ev.id}",
                category = NotificationCategory.EVENTS_COUNTDOWNS,
                title = ev.title,
                subtitle = "${ev.statusEnum().label} at ${ev.locationName}",
                timestampMs = (ev.updatedAt ?: ev.createdAt)?.toDate()?.time ?: now
            )
        }

        space.bucketList.take(4).forEach { b ->
            items += ActivityNotification(
                id = "bucket_${b.id}",
                category = NotificationCategory.BUCKET_LIST,
                title = if (b.completed) "Completed: ${b.title}" else "Bucket list: ${b.title}",
                subtitle = if (b.completed) (b.completionNote ?: "Marked completed") else "${b.voteUids.size} votes",
                timestampMs = (b.updatedAt ?: b.createdAt)?.toDate()?.time ?: now
            )
        }

        return items.sortedByDescending { it.timestampMs }
    }
}
