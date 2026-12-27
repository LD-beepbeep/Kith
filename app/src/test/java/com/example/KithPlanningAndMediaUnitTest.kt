package com.example

import com.example.data.CompressionPreset
import com.example.data.MediaCompressor
import com.example.data.model.CircleCountdown
import com.example.data.model.CircleEvent
import com.example.data.model.EventStatus
import com.example.data.model.FeedPost
import com.example.data.model.GroupPoll
import com.example.ui.theme.KithIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KithPlanningAndMediaUnitTest {

    @Test
    fun computeTargetVideoDimensions_downscalesAndAlignsTo16Px() {
        val (w, h) = MediaCompressor.computeTargetVideoDimensions(
            srcWidth = 1920,
            srcHeight = 1080,
            rotationDegrees = 0,
            maxDimension = CompressionPreset.BALANCED.maxVideoDimension
        )
        assertEquals(720, w)
        assertEquals(0, w % 16)
        assertEquals(0, h % 16)
        assertTrue(h in 400..416)
    }

    @Test
    fun computeTargetVideoDimensions_handlesPortraitRotationAndCompactPreset() {
        val (w, h) = MediaCompressor.computeTargetVideoDimensions(
            srcWidth = 1920,
            srcHeight = 1080,
            rotationDegrees = 90,
            maxDimension = CompressionPreset.COMPACT.maxVideoDimension
        )
        assertEquals(480, h)
        assertTrue(w < h)
        assertEquals(0, w % 16)
        assertEquals(0, h % 16)
    }

    @Test
    fun computeSavingsPercent_andFormattingWorkAccurately() {
        assertEquals(75, MediaCompressor.computeSavingsPercent(4_000_000L, 1_000_000L))
        assertEquals(0, MediaCompressor.computeSavingsPercent(100_000L, 150_000L))
        assertEquals(0, MediaCompressor.computeSavingsPercent(0L, 100L))
        assertEquals("2.0 MB", MediaCompressor.formatByteSize(2L * 1024L * 1024L))
        assertEquals("180 KB", MediaCompressor.formatByteSize(180L * 1024L))
    }

    @Test
    fun circleEvent_dateVotingComputesVotesAndLeadingOption() {
        val d1 = 1_800_000_000_000L
        val d2 = 1_800_086_400_000L
        val event = CircleEvent(
            id = "ev_1",
            status = EventStatus.PROPOSED.name,
            eventDateEpochMs = d1,
            proposedDateEpochs = listOf(d1, d2),
            dateVoteEntries = listOf(
                "$d1|alice",
                "$d2|alice",
                "$d2|bob",
                "$d2|maya"
            )
        )

        assertTrue(event.isDateVotingActive())
        assertEquals(listOf("alice"), event.votesForDate(d1))
        assertEquals(listOf("alice", "bob", "maya"), event.votesForDate(d2))
        assertTrue(event.hasVotedForDate(d2, "bob"))
        assertFalse(event.hasVotedForDate(d1, "bob"))
        assertEquals(d2, event.leadingProposedDateEpochMs())
    }

    @Test
    fun groupPoll_tracksDeadlinesVotesAndWinners() {
        val now = 1_800_000_000_000L
        val openPoll = GroupPoll(
            id = "p_1",
            question = "Dinner spot?",
            options = listOf("Ramen", "Tacos", "Pizza"),
            deadlineEpochMs = now + 3_600_000L,
            voteEntries = listOf("0|u1", "1|u2", "1|u3", "2|u1")
        )
        assertFalse(openPoll.isClosed(now))
        assertTrue(openPoll.isClosed(now + 3_600_000L))
        assertEquals(3, openPoll.totalUniqueVoters())
        assertEquals(listOf(1), openPoll.winningOptionIndices())

        val tiedPoll = openPoll.copy(voteEntries = listOf("0|u1", "1|u2"))
        assertEquals(listOf(0, 1), tiedPoll.winningOptionIndices())
    }

    @Test
    fun circleCountdown_computesRemainingDays() {
        val now = 1_800_000_000_000L
        val cd = CircleCountdown(targetDateEpochMs = now + 3L * 86_400_000L + 1_000L)
        assertEquals(4L, cd.daysRemaining(now))
        val past = CircleCountdown(targetDateEpochMs = now - 1_000L)
        assertEquals(0L, past.daysRemaining(now))
    }

    @Test
    fun feedPost_andIconsNormalizeCleanly() {
        val post = FeedPost(reactionEntries = listOf("heart|u1", "fire|u1", "fire|u2", "fire|u2"))
        val map = post.reactionsByKey()
        assertEquals(listOf("u1"), map["heart"])
        assertEquals(listOf("u1", "u2"), map["fire"])
        assertEquals("vinyl", KithIcons.normalizeKey("vinyl"))
        assertEquals("supper", KithIcons.normalizeKey("Supper Club"))
        assertEquals("leaf", KithIcons.normalizeKey("unknown_key"))
    }

    @Test
    fun cloudinaryAssetParser_extractsPublicIdAndType() {
        val video = com.example.data.CloudinaryUploader.parseCloudinaryAsset(
            "https://res.cloudinary.com/demo/video/upload/v1700000000/kith/clip_123.mp4"
        )
        assertEquals("demo", video?.cloudName)
        assertEquals("video", video?.resourceType)
        assertEquals("kith/clip_123", video?.publicId)

        val img = com.example.data.CloudinaryUploader.parseCloudinaryAsset(
            "https://res.cloudinary.com/demo/image/upload/c_fill,w_480/v42/folder/photo.jpg"
        )
        assertEquals("demo", img?.cloudName)
        assertEquals("image", img?.resourceType)
        assertEquals("folder/photo", img?.publicId)
    }

    @Test
    fun feedPost_allPhotoPayloadsCombinesMainAndExtras() {
        val post = FeedPost(
            mediaPreviewB64 = "https://example.com/1.jpg",
            extraPhotoPayloads = listOf("https://example.com/2.jpg", "https://example.com/3.jpg", " ")
        )
        assertEquals(
            listOf("https://example.com/1.jpg", "https://example.com/2.jpg", "https://example.com/3.jpg"),
            post.allPhotoPayloads()
        )
    }
}

