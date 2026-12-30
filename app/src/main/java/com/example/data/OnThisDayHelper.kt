package com.example.data

import com.example.data.model.BucketListItem
import com.example.data.model.CircleEvent
import com.example.data.model.FeedPost
import com.example.ui.CircleSpaceData
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class OnThisDayKind(val label: String) {
    POST("Post"),
    PLAN("Plan"),
    BUCKET("Bucket list")
}

data class OnThisDayItem(
    val id: String,
    val kind: OnThisDayKind,
    val title: String,
    val subtitle: String,
    val yearsAgo: Int,
    val photoB64: String? = null
)

data class OnThisDaySummary(
    val dateLabel: String,
    val headline: String,
    val items: List<OnThisDayItem>
)

object OnThisDayHelper {

    fun compute(space: CircleSpaceData, nowMs: Long = System.currentTimeMillis()): OnThisDaySummary? =
        compute(
            posts = space.posts,
            events = space.events,
            bucketItems = space.bucketList,
            nowMs = nowMs
        )

    fun compute(
        posts: List<FeedPost>,
        events: List<CircleEvent>,
        bucketItems: List<BucketListItem>,
        nowMs: Long = System.currentTimeMillis()
    ): OnThisDaySummary? {
        val todayCal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val todayYear = todayCal.get(Calendar.YEAR)
        val todayMonth = todayCal.get(Calendar.MONTH)
        val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)
        val dateLabel = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(nowMs))

        val matches = mutableListOf<OnThisDayItem>()

        fun yearsAgoIfMatches(epochMs: Long): Int? {
            if (epochMs <= 0L) return null
            val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
            val year = cal.get(Calendar.YEAR)
            if (year >= todayYear) return null
            if (cal.get(Calendar.MONTH) != todayMonth || cal.get(Calendar.DAY_OF_MONTH) != todayDay) return null
            return (todayYear - year).coerceAtLeast(1)
        }

        posts.forEach { post ->
            val ts = post.createdAt?.toDate()?.time ?: return@forEach
            val yrs = yearsAgoIfMatches(ts) ?: return@forEach
            matches.add(
                OnThisDayItem(
                    id = "post_${post.id}",
                    kind = OnThisDayKind.POST,
                    title = post.caption.ifBlank { "${post.authorName} shared a memory" },
                    subtitle = "${post.authorName} · ${yrs}y ago",
                    yearsAgo = yrs,
                    photoB64 = post.mediaPreviewB64
                )
            )
        }

        events.forEach { ev ->
            val yrs = yearsAgoIfMatches(ev.eventDateEpochMs) ?: return@forEach
            matches.add(
                OnThisDayItem(
                    id = "event_${ev.id}",
                    kind = OnThisDayKind.PLAN,
                    title = ev.title,
                    subtitle = "${ev.locationName} · ${yrs}y ago",
                    yearsAgo = yrs,
                    photoB64 = ev.memoryPhotoB64
                )
            )
        }

        bucketItems.filter { it.completed }.forEach { item ->
            val ts = item.completedAtEpochMs ?: return@forEach
            val yrs = yearsAgoIfMatches(ts) ?: return@forEach
            matches.add(
                OnThisDayItem(
                    id = "bucket_${item.id}",
                    kind = OnThisDayKind.BUCKET,
                    title = item.title,
                    subtitle = "Completed ${yrs}y ago",
                    yearsAgo = yrs,
                    photoB64 = item.completionPhotoB64
                )
            )
        }

        if (matches.isEmpty()) return null
        val sorted = matches.sortedBy { it.yearsAgo }
        val minYrs = sorted.first().yearsAgo
        val headline = if (minYrs == 1) "1 year ago today" else "$minYrs years ago today"
        return OnThisDaySummary(
            dateLabel = dateLabel,
            headline = headline,
            items = sorted
        )
    }
}
