package com.example.data

import com.example.data.model.CircleEvent
import com.example.data.model.EventStatus
import com.example.data.model.FeedPost
import com.example.data.model.PostMediaType
import com.example.ui.CircleSpaceData
import java.util.Calendar
import java.util.Locale

data class RecapTrackRank(
    val title: String,
    val artist: String,
    val shareCount: Int
)

data class AnnualRecapStats(
    val year: Int,
    val circleName: String,
    val memberCount: Int,
    val activitiesCount: Int,
    val wrappedMemoriesCount: Int,
    val photoCount: Int,
    val topPhotos: List<FeedPost>,
    val placesVisited: List<String>,
    val topMusic: List<RecapTrackRank>,
    val biggestEvents: List<CircleEvent>,
    val funniestMoments: List<FeedPost>,
    val totalReactions: Int,
    val completedListItems: Int
)

object AnnualRecapHelper {

    /**
     * Automatically surfaces the recap as a normal chronological post in the Feed
     * during the end-of-December window.
     */
    fun shouldShowDecemberBanner(nowMs: Long = System.currentTimeMillis()): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return cal.get(Calendar.MONTH) == Calendar.DECEMBER && cal.get(Calendar.DAY_OF_MONTH) >= 20
    }

    /**
     * Anchor timestamp (Dec 20, 09:00 local time) so the annual recap sits in chronological
     * order underneath newer posts rather than staying pinned above everything.
     */
    fun decemberRecapReleaseEpochMs(year: Int = currentYear()): Long =
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 20)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    fun currentYear(nowMs: Long = System.currentTimeMillis()): Int =
        Calendar.getInstance().apply { timeInMillis = nowMs }.get(Calendar.YEAR)

    private fun yearOf(epochMs: Long): Int =
        Calendar.getInstance().apply { timeInMillis = epochMs }.get(Calendar.YEAR)

    fun computeAnnualRecap(
        space: CircleSpaceData,
        year: Int = currentYear()
    ): AnnualRecapStats {
        val yearEvents = space.events.filter { ev ->
            val ts = if (ev.eventDateEpochMs > 0L) ev.eventDateEpochMs
            else ev.createdAt?.toDate()?.time ?: 0L
            ts == 0L || yearOf(ts) == year
        }
        val activeEvents = if (yearEvents.isNotEmpty()) yearEvents else space.events

        val yearPosts = space.posts.filter { p ->
            val ts = p.createdAt?.toDate()?.time ?: 0L
            ts == 0L || yearOf(ts) == year
        }
        val activePosts = if (yearPosts.isNotEmpty()) yearPosts else space.posts

        val confirmedOrWrapped = activeEvents.filter {
            it.wrappedUp || it.statusEnum() == EventStatus.CONFIRMED
        }

        val photoPosts = activePosts.filter {
            it.mediaTypeEnum() == PostMediaType.PHOTO && !it.mediaPreviewB64.isNullOrBlank()
        }
        val topPhotos = photoPosts
            .sortedByDescending { it.likedByUids.size * 2 + it.reactionEntries.size + it.commentCount.toInt() }
            .take(6)

        val places = buildSet {
            activeEvents.mapNotNull { it.locationName.trim().takeIf(String::isNotBlank) }.forEach(::add)
            space.places.mapNotNull { it.title.trim().takeIf(String::isNotBlank) }.forEach(::add)
            activePosts.mapNotNull { it.locationLabel?.trim()?.takeIf(String::isNotBlank) }.forEach(::add)
        }.toList().take(12)

        val trackCounts = mutableMapOf<String, RecapTrackRank>()
        activePosts.forEach { p ->
            val t = p.trackTitle?.trim().orEmpty()
            if (t.isNotBlank()) {
                val a = p.trackArtist?.trim().orEmpty()
                val key = "${t.lowercase(Locale.US)}|${a.lowercase(Locale.US)}"
                val prev = trackCounts[key]
                trackCounts[key] = if (prev == null) RecapTrackRank(t, a, 1)
                else prev.copy(shareCount = prev.shareCount + 1)
            }
        }
        val topMusic = trackCounts.values
            .sortedByDescending { it.shareCount }
            .take(5)

        val biggestEvents = activeEvents
            .filter { it.goingUids.isNotEmpty() || it.wrappedUp }
            .sortedWith(
                compareByDescending<CircleEvent> { it.goingUids.size }
                    .thenByDescending { it.eventDateEpochMs }
            )
            .take(4)

        val funniestMoments = activePosts
            .filter { it.caption.isNotBlank() }
            .sortedByDescending { post ->
                val laughCount = post.reactionEntries.count { entry ->
                    entry.startsWith("laugh|", ignoreCase = true) ||
                        entry.startsWith("spark|", ignoreCase = true)
                }
                laughCount * 4 + post.likedByUids.size * 2 + post.reactionEntries.size
            }
            .take(4)

        val totalReactions = activePosts.sumOf { it.likedByUids.size + it.reactionEntries.size }
        val completedList = space.bucketList.count { it.completed }

        return AnnualRecapStats(
            year = year,
            circleName = space.circle.name,
            memberCount = space.members.size,
            activitiesCount = confirmedOrWrapped.size,
            wrappedMemoriesCount = activeEvents.count { it.wrappedUp },
            photoCount = photoPosts.size,
            topPhotos = topPhotos,
            placesVisited = places,
            topMusic = topMusic,
            biggestEvents = biggestEvents,
            funniestMoments = funniestMoments,
            totalReactions = totalReactions,
            completedListItems = completedList
        )
    }

    fun formatShareText(stats: AnnualRecapStats): String = buildString {
        appendLine("${stats.circleName} — ${stats.year} in Kith")
        appendLine("• ${stats.activitiesCount} plans & activities")
        appendLine("• ${stats.photoCount} shared photographs")
        appendLine("• ${stats.placesVisited.size} places visited")
        if (stats.completedListItems > 0) {
            appendLine("• ${stats.completedListItems} shared list goals completed")
        }
        stats.topMusic.firstOrNull()?.let { track ->
            appendLine("• Top track: ${track.title}${if (track.artist.isNotBlank()) " — ${track.artist}" else ""}")
        }
        stats.biggestEvents.firstOrNull()?.let { ev ->
            appendLine("• Biggest hangout: ${ev.title} (${ev.goingUids.size} going)")
        }
    }.trim()
}
