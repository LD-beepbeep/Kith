package com.example

import com.example.data.LocalOnlyVideoProvider
import com.example.data.MusicSearchClient
import com.example.data.TodayBriefHelper
import com.example.data.model.CircleCountdown
import com.example.data.model.CircleEvent
import com.example.data.model.CountdownCategory
import com.example.data.model.EventStatus
import com.example.data.model.FeedPost
import com.example.data.model.GroupPoll
import com.example.data.model.MomentItem
import com.example.data.model.PostMediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Calendar
import java.util.concurrent.TimeUnit

class KithUpgradeUnitTest {

    @Test
    fun `TodayBriefHelper builds populated snapshot with all six signals`() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            // Pin to Wednesday so upcoming Saturday/Sunday is unambiguously later this week
            set(Calendar.DAY_OF_WEEK, Calendar.WEDNESDAY)
        }
        val nowMs = cal.timeInMillis
        val tonightMs = nowMs + TimeUnit.HOURS.toMillis(8)
        val saturdayMs = nowMs + TimeUnit.DAYS.toMillis(3)

        val events = listOf(
            CircleEvent(
                id = "ev_today",
                title = "Coffee walk",
                status = EventStatus.CONFIRMED.name,
                eventDateEpochMs = tonightMs
            ),
            CircleEvent(
                id = "ev_prop",
                title = "Rooftop Concert",
                status = EventStatus.PROPOSED.name,
                proposedDateEpochs = listOf(saturdayMs)
            ),
            CircleEvent(
                id = "ev_wknd",
                title = "Brunch Club",
                status = EventStatus.CONFIRMED.name,
                eventDateEpochMs = saturdayMs
            )
        )
        val polls = listOf(
            GroupPoll(
                id = "poll_1",
                question = "Saturday dinner?",
                options = listOf("Ramen", "Pizza"),
                voteEntries = listOf("0|u2")
            )
        )
        val posts = listOf(
            FeedPost(
                id = "p_1",
                authorId = "u2",
                authorName = "Maya",
                mediaType = PostMediaType.NOTE.name,
                caption = "Just landed!"
            )
        )
        val moments = listOf(
            MomentItem(
                id = "m_1",
                authorId = "u3",
                authorName = "Sam",
                expiresAtEpochMs = nowMs + TimeUnit.HOURS.toMillis(12)
            )
        )
        val countdowns = listOf(
            CircleCountdown(
                id = "cd_bday",
                title = "Maya's Birthday",
                category = CountdownCategory.BIRTHDAY.name,
                targetDateEpochMs = nowMs + TimeUnit.DAYS.toMillis(5)
            )
        )

        val snap = TodayBriefHelper.build(
            events = events,
            polls = polls,
            posts = posts,
            moments = moments,
            countdowns = countdowns,
            currentUserId = "u1",
            lastSeenFeedEpochMs = nowMs - TimeUnit.HOURS.toMillis(2),
            nowMs = nowMs
        )

        assertFalse(snap.isQuietDay)
        assertEquals(1, snap.happeningToday.size)
        assertEquals(1, snap.unansweredPolls.size)
        assertEquals(1, snap.activeProposals.size)
        assertTrue(snap.upcomingWeekend.any { it.id == "ev_wknd" })
        assertEquals(1, snap.upcomingBirthdays.size)
    }

    @Test
    fun `TodayBriefHelper reports quiet day when nothing needs attention`() {
        val snap = TodayBriefHelper.build(
            events = emptyList(),
            polls = listOf(
                GroupPoll(
                    id = "poll_done",
                    question = "Already voted",
                    options = listOf("A", "B"),
                    voteEntries = listOf("0|u1")
                )
            ),
            posts = emptyList(),
            moments = emptyList(),
            countdowns = emptyList(),
            currentUserId = "u1",
            lastSeenFeedEpochMs = System.currentTimeMillis()
        )
        assertTrue(snap.isQuietDay)
        assertEquals(0, snap.itemCount)
    }

    @Test
    fun `CircleEvent isAudienceRestricted respects threadId and invitedUids`() {
        val circleWide = CircleEvent(id = "e1", title = "All hands")
        val groupScoped = CircleEvent(id = "e2", title = "Vinyl night", threadId = "grp_1")
        val friendScoped = CircleEvent(id = "e3", title = "Secret dinner", invitedUids = listOf("u2"))

        assertFalse(circleWide.isAudienceRestricted())
        assertTrue(groupScoped.isAudienceRestricted())
        assertTrue(friendScoped.isAudienceRestricted())
    }

    @Test
    fun `MusicSearchClient extractDeezerTrackId parses track links safely`() {
        assertEquals("3135556", MusicSearchClient.extractDeezerTrackId("https://www.deezer.com/track/3135556"))
        assertEquals("987654321", MusicSearchClient.extractDeezerTrackId("https://www.deezer.com/en/track/987654321?utm_source=kith"))
        assertNull(MusicSearchClient.extractDeezerTrackId("https://open.spotify.com/track/abc123"))
        assertNull(MusicSearchClient.extractDeezerTrackId(null))
        assertNull(MusicSearchClient.extractDeezerTrackId(""))
    }

    @Test
    fun `LocalOnlyVideoProvider stays honestly unconfigured on Spark free tier`() {
        assertFalse(LocalOnlyVideoProvider.isConfigured())
        assertEquals("On-device", LocalOnlyVideoProvider.providerName)
    }

    @Test
    fun `LocalOnlyVideoProvider returns failure without fake URL`() = kotlinx.coroutines.test.runTest {
        val result = LocalOnlyVideoProvider.uploadCompressedVideo(File("nonexistent.mp4"))
        assertTrue(result.isFailure)
    }

    @Test
    fun `video duration cap is 1 minute and post expiry options match specification`() {
        assertEquals(60_000L, com.example.data.MediaCompressor.MAX_VIDEO_DURATION_MS)
        assertEquals(listOf(2, 4, 6, 8, 10, 20, 30, 40, 50), FeedPost.EXPIRY_DAY_OPTIONS)

        val now = 1_700_000_000_000L
        val permanent = FeedPost(expiresAtEpochMs = 0L)
        val active = FeedPost(expiresAtEpochMs = now + 86_400_000L)
        val expired = FeedPost(expiresAtEpochMs = now - 1_000L)

        assertFalse(permanent.isExpired(now))
        assertTrue(permanent.isVisible(now))
        assertFalse(active.isExpired(now))
        assertTrue(active.isVisible(now))
        assertTrue(expired.isExpired(now))
        assertFalse(expired.isVisible(now))
    }
}
