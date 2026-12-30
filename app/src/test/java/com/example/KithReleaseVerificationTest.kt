package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import com.example.data.CompressedMediaResult
import com.example.data.DeviceContextHelper
import com.example.data.KithDiagnostics
import com.example.data.KithUserSettings
import com.example.data.LocationHelper
import com.example.data.model.CheckInHistoryEntry
import com.example.data.model.Circle
import com.example.data.model.CircleMember
import com.example.data.model.CollectionPhoto
import com.example.data.model.FeedPost
import com.example.data.model.MomentItem
import com.example.data.model.SpinningTrackItem
import com.example.data.model.StoryHighlight
import com.example.data.model.UserAccount
import com.example.ui.CircleSpaceData
import com.example.ui.components.ProfileHighlightsRow
import com.example.ui.components.QuickAddToHighlightDialog
import com.example.ui.screens.CreateMomentSheet
import com.example.ui.screens.FriendProfileSheet
import com.example.ui.screens.MomentViewerDialog
import com.example.ui.screens.ProfileSheet
import com.example.ui.screens.StoryInsightsSheet
import com.example.ui.screens.StoryPollStickerCard
import com.example.ui.screens.StoryRatingStickerCard
import com.example.ui.theme.KithTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KithReleaseVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    // --- LocationHelper verification ---

    @Test
    fun `isValidCoordinate rejects invalid and null-island values`() {
        assertTrue(LocationHelper.isValidCoordinate(50.8700, 3.8100))
        assertTrue(LocationHelper.isValidCoordinate(-33.8688, 151.2093))
        assertTrue(LocationHelper.isValidCoordinate(90.0, 180.0))
        assertFalse(LocationHelper.isValidCoordinate(0.0, 0.0))
        assertFalse(LocationHelper.isValidCoordinate(91.0, 3.0))
        assertFalse(LocationHelper.isValidCoordinate(50.0, -181.0))
        assertFalse(LocationHelper.isValidCoordinate(Double.NaN, 3.0))
        assertFalse(LocationHelper.isValidCoordinate(50.0, Double.POSITIVE_INFINITY))
    }

    @Test
    fun `pickBestLocationSample prefers freshest valid fix and breaks ties by accuracy`() {
        val now = 1_000_000_000L
        val samples = listOf(
            LocationHelper.LocationSample(0.0, 0.0, now, 1f), // invalid null island
            LocationHelper.LocationSample(50.87, 3.81, now - 10_000L, 40f), // fresher, worse acc
            LocationHelper.LocationSample(50.88, 3.82, now - 10_000L, 12f), // fresher, better acc
            LocationHelper.LocationSample(50.89, 3.83, now - 20_000_000L, 5f) // stale
        )
        val best = LocationHelper.pickBestLocationSample(samples, nowMs = now)
        assertNotNull(best)
        assertEquals(50.88, best!!.latitude, 0.0001)
        assertEquals(12f, best.accuracyMeters, 0.01f)
    }

    @Test
    fun `pickBestLocationSample falls back to stale valid sample when no fresh exists`() {
        val now = 1_000_000_000L
        val samples = listOf(
            LocationHelper.LocationSample(51.05, 3.72, now - 24L * 60 * 60_000L, 25f)
        )
        val best = LocationHelper.pickBestLocationSample(samples, nowMs = now)
        assertNotNull(best)
        assertEquals(51.05, best!!.latitude, 0.0001)
    }

    @Test
    fun `pickBestLocationSample returns null when all samples invalid`() {
        val best = LocationHelper.pickBestLocationSample(
            listOf(
                LocationHelper.LocationSample(0.0, 0.0, 100L, 5f),
                LocationHelper.LocationSample(Double.NaN, 1.0, 200L, 5f)
            )
        )
        assertNull(best)
    }

    // --- Battery & Diagnostics verification ---

    @Test
    fun `formatBatteryFreshness formats ranges accurately`() {
        val now = 1_700_000_000_000L
        assertNull(DeviceContextHelper.formatBatteryFreshness(null, now))
        assertNull(DeviceContextHelper.formatBatteryFreshness(150, now))
        assertEquals("74%", DeviceContextHelper.formatBatteryFreshness(74, 0L, now))
        assertEquals("74% · just now", DeviceContextHelper.formatBatteryFreshness(74, now - 20_000L, now))
        assertEquals("74% · 12m ago", DeviceContextHelper.formatBatteryFreshness(74, now - 12 * 60_000L, now))
        assertEquals("74% · 3h ago", DeviceContextHelper.formatBatteryFreshness(74, now - 3 * 3_600_000L, now))
        assertEquals("74% · 2d ago", DeviceContextHelper.formatBatteryFreshness(74, now - 2 * 86_400_000L, now))
    }

    @Test
    fun `diagnostics sanitizes emails and caps entries`() {
        KithDiagnostics.clear()
        KithDiagnostics.recordError("LocationSync", "Failed for user@example.com", IllegalStateException("timeout"))
        val snap = KithDiagnostics.snapshot()
        assertEquals(1, snap.size)
        assertFalse(snap.first().message.contains("user@example.com"))
        assertTrue(snap.first().message.contains("[redacted-email]"))
        assertTrue(snap.first().message.contains("timeout"))
        KithDiagnostics.clear()
    }

    // --- Model invariants for R8/Firestore safety ---

    @Test
    fun `circle member spinning tracks and free status parse correctly`() {
        val encoded = SpinningTrackItem("Nights", "Frank Ocean", "https://open.spotify.com/track/1", "").encode()
        val member = CircleMember(
            userId = "u1",
            circleId = "c1",
            displayName = "Alex",
            spinningTracks = listOf(encoded),
            freeUntilEpochMs = 5_000_000L
        )
        assertTrue(member.isFreeNow(4_000_000L))
        assertFalse(member.isFreeNow(6_000_000L))
        assertEquals(1, member.parsedSpinningTracks().size)
        assertEquals("Nights", member.parsedSpinningTracks().first().title)
    }

    @Test
    fun `check in history entry roundtrips cleanly`() {
        val entry = CheckInHistoryEntry(
            label = "Zottegem Center",
            latitude = 50.87,
            longitude = 3.81,
            epochMs = 1_700_000_000L,
            note = "Coffee run"
        )
        val decoded = CheckInHistoryEntry.decode(entry.encode())
        assertNotNull(decoded)
        assertEquals(entry.label, decoded!!.label)
        assertEquals(entry.note, decoded.note)
        assertEquals(entry.latitude, decoded.latitude, 0.0001)
    }

    @Test
    fun `user settings defaults preserve opt-in privacy`() {
        val settings = KithUserSettings()
        assertFalse(settings.autoUpdateLocationOnOpen)
        assertFalse(settings.shareBattery)
        assertTrue(settings.hapticsEnabled)
        assertTrue(settings.onboardingCompleted.not())
    }

    // --- Compose UI verification for separate profile windows ---

    private fun sampleSpace(): CircleSpaceData {
        val circle = Circle(id = "c1", name = "The Boys", ownerId = "me", memberUids = listOf("me", "friend1"))
        val me = CircleMember(
            userId = "me",
            circleId = "c1",
            memberUids = listOf("me", "friend1"),
            displayName = "Lars",
            handle = "@lars",
            bio = "Weekend trips and vinyl.",
            interests = listOf("Hiking", "Coffee"),
            musicGenres = listOf("Indie Folk", "Jazz"),
            topArtists = listOf("Phoebe Bridgers", "Tame Impala"),
            pinnedPostIds = listOf("p1"),
            locationSharing = true,
            locationLabel = "Zottegem",
            batteryPercent = 82,
            shareBattery = true
        )
        val friend = CircleMember(
            userId = "friend1",
            circleId = "c1",
            memberUids = listOf("me", "friend1"),
            displayName = "Sam",
            handle = "@sam",
            interests = listOf("Cinema"),
            musicGenres = listOf("House"),
            topArtists = listOf("Fred again.."),
            pinnedPostIds = listOf("p1")
        )
        val account = UserAccount(
            userId = "me",
            displayName = "Lars",
            handle = "@lars",
            circleId = "c1",
            circleIds = listOf("c1")
        )
        val post = FeedPost(
            id = "p1",
            circleId = "c1",
            authorId = "me",
            authorName = "Lars",
            mediaType = "NOTE",
            caption = "Best night of the year"
        )
        val photo = CollectionPhoto(
            id = "ph1",
            circleId = "c1",
            ownerId = "friend1",
            albumTitle = "Summer",
            caption = "Sunset",
            photoB64 = "https://example.com/photo.jpg"
        )
        return CircleSpaceData(
            userAccount = account,
            circle = circle,
            members = listOf(me, friend),
            moments = emptyList(),
            posts = listOf(post),
            collectionPhotos = listOf(photo),
            threads = emptyList(),
            events = emptyList(),
            polls = emptyList(),
            places = emptyList(),
            bucketList = emptyList(),
            countdowns = emptyList()
        )
    }

    @Test
    fun `ProfileSheet displays separate windows for Highlights Pinned Posts and Photo Albums`() {
        val space = sampleSpace()
        val highlights = listOf(
            StoryHighlight(id = "h1", circleId = "c1", ownerId = "me", name = "Trips", itemCount = 3)
        )

        composeRule.setContent {
            KithTheme {
                ProfileSheet(
                    space = space,
                    currentUserId = "me",
                    customInterestsLibrary = emptyList(),
                    customGenresLibrary = emptyList(),
                    shareBatteryInitial = true,
                    resolvedSpotify = null,
                    isResolvingSpotify = false,
                    isBusy = false,
                    onPrepareAvatarPhoto = { _, _ -> },
                    onResolveSpotify = {},
                    onSaveProfile = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onTogglePinPost = {},
                    onAddCollectionPhoto = { _, _, _ -> },
                    onDeleteCollectionPhoto = {},
                    highlights = highlights,
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        val scroller = composeRule.onNodeWithTag("profile_sheet_list")
        scroller.performScrollToNode(hasTestTag("profile_highlights_window"))
        composeRule.onNodeWithTag("profile_highlights_window").assertIsDisplayed()
        scroller.performScrollToNode(hasText("Bands & Artists"))
        composeRule.onNodeWithText("Bands & Artists").assertIsDisplayed()
        scroller.performScrollToNode(hasText("Favorite Genres"))
        composeRule.onNodeWithText("Favorite Genres").assertIsDisplayed()
        scroller.performScrollToNode(hasTestTag("profile_pinned_window"))
        composeRule.onNodeWithTag("profile_pinned_window").assertIsDisplayed()
        scroller.performScrollToNode(hasTestTag("profile_albums_window"))
        composeRule.onNodeWithTag("profile_albums_window").assertIsDisplayed()
    }

    @Test
    fun `FriendProfileSheet displays separate windows for Highlights Pinned Posts and Photo Albums`() {
        val space = sampleSpace()
        val friend = space.members.first { it.userId == "friend1" }
        val highlights = listOf(
            StoryHighlight(id = "fh1", circleId = "c1", ownerId = "friend1", name = "Concerts", itemCount = 2)
        )

        composeRule.setContent {
            KithTheme {
                FriendProfileSheet(
                    member = friend,
                    space = space,
                    currentUserId = "me",
                    highlights = highlights,
                    onStartDm = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()

        val scroller = composeRule.onNodeWithTag("friend_profile_sheet_list")
        scroller.performScrollToNode(hasTestTag("friend_highlights_window"))
        composeRule.onNodeWithTag("friend_highlights_window").assertIsDisplayed()
        scroller.performScrollToNode(hasText("Bands & Artists"))
        composeRule.onNodeWithText("Bands & Artists").assertIsDisplayed()
        scroller.performScrollToNode(hasText("Favorite Genres"))
        composeRule.onNodeWithText("Favorite Genres").assertIsDisplayed()
        scroller.performScrollToNode(hasTestTag("friend_pinned_window"))
        composeRule.onNodeWithTag("friend_pinned_window").assertIsDisplayed()
        scroller.performScrollToNode(hasTestTag("friend_photos_window"))
        composeRule.onNodeWithTag("friend_photos_window").assertIsDisplayed()
    }

    @Test
    fun `ProfileHighlightsRow respects showHeader toggle and triggers create`() {
        var createClicked = false
        composeRule.setContent {
            KithTheme {
                ProfileHighlightsRow(
                    highlights = emptyList(),
                    canCreate = true,
                    showHeader = false,
                    onOpenHighlight = {},
                    onCreateHighlight = { createClicked = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_highlight_button").assertIsDisplayed().performClick()
        assertTrue(createClicked)
    }

    @Test
    fun `QuickAddToHighlightDialog validates new highlight name`() {
        var createdName: String? = null
        val moment = com.example.data.model.MomentItem(
            id = "m1",
            circleId = "c1",
            authorId = "me",
            caption = "Friday night"
        )
        composeRule.setContent {
            KithTheme {
                QuickAddToHighlightDialog(
                    moment = moment,
                    existingHighlights = emptyList(),
                    onAddToExisting = {},
                    onCreateNew = { createdName = it },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Create").assertIsNotEnabled()
        composeRule.onNodeWithText("Or create new highlight").performTextInput("Weekend")
        composeRule.onNodeWithText("Create").assertIsEnabled().performClick()
        assertEquals("Weekend", createdName)
    }

    @Test
    fun `LocationHelper isRecentSample accepts fresh samples and rejects stale or future`() {
        val now = 1_700_000_000_000L
        assertTrue(LocationHelper.isRecentSample(now - 5_000L, nowMs = now))
        assertTrue(LocationHelper.isRecentSample(now - 15L * 60_000L, nowMs = now))
        assertFalse(LocationHelper.isRecentSample(now - 16L * 60_000L, nowMs = now))
        assertFalse(LocationHelper.isRecentSample(0L, nowMs = now))
        assertFalse(LocationHelper.isRecentSample(now + 10_000L, nowMs = now))
    }

    @Test
    fun `LocationSyncStatus sealed states capture metadata accurately`() {
        val idle: com.example.ui.LocationSyncStatus = com.example.ui.LocationSyncStatus.Idle
        val updating: com.example.ui.LocationSyncStatus = com.example.ui.LocationSyncStatus.Updating
        val updated = com.example.ui.LocationSyncStatus.Updated("Zottegem", 1_700_000_000_000L)
        val err = com.example.ui.LocationSyncStatus.Error("GPS off", isGpsOff = true, needsPermission = false)
        assertTrue(idle is com.example.ui.LocationSyncStatus.Idle)
        assertTrue(updating is com.example.ui.LocationSyncStatus.Updating)
        assertEquals("Zottegem", updated.label)
        assertTrue(err.isGpsOff)
        assertFalse(err.needsPermission)
    }

    @Test
    fun `StoryHighlightItem preserves full story overlay positions and media transform defaults`() {
        val item = com.example.data.model.StoryHighlightItem(
            id = "hi1",
            highlightId = "h1",
            circleId = "c1",
            ownerId = "me",
            overlayText = "Golden hour",
            overlayX = 0.25f,
            overlayY = 0.35f,
            overlayScale = 1.4f,
            locationLabel = "Ghent",
            locationX = 0.72f,
            locationY = 0.22f,
            locationScale = 1.1f,
            trackTitle = "Nights",
            trackArtist = "Frank Ocean",
            trackId = "12345",
            musicX = 0.5f,
            musicY = 0.8f,
            musicScale = 1.25f,
            mediaZoom = 1.6f,
            mediaPanX = -0.2f,
            mediaPanY = 0.15f
        )
        assertEquals("Golden hour", item.overlayText)
        assertEquals(0.25f, item.overlayX, 0.001f)
        assertEquals(1.4f, item.overlayScale, 0.001f)
        assertEquals("Ghent", item.locationLabel)
        assertEquals(0.72f, item.locationX, 0.001f)
        assertEquals("12345", item.trackId)
        assertEquals(1.25f, item.musicScale, 0.001f)
        assertEquals(1.6f, item.mediaZoom, 0.001f)
        assertEquals(-0.2f, item.mediaPanX, 0.001f)
        assertEquals(0.15f, item.mediaPanY, 0.001f)

        val defaultItem = com.example.data.model.StoryHighlightItem()
        assertEquals(1f, defaultItem.mediaZoom, 0.001f)
        assertEquals(1f, defaultItem.overlayScale, 0.001f)
        assertEquals(0f, defaultItem.mediaPanX, 0.001f)
    }

    @Test
    fun `HighlightViewerDialog displays full text location and music stickers`() {
        val hl = StoryHighlight(id = "h1", circleId = "c1", ownerId = "me", name = "Summer", itemCount = 1)
        val item = com.example.data.model.StoryHighlightItem(
            id = "hi1",
            highlightId = "h1",
            circleId = "c1",
            ownerId = "me",
            overlayText = "Rooftop sunset",
            overlayX = 0.5f,
            overlayY = 0.35f,
            overlayScale = 1.2f,
            locationLabel = "Antwerp",
            locationX = 0.5f,
            locationY = 0.2f,
            musicX = 0.5f,
            musicY = 0.78f,
            trackTitle = "Self Control",
            trackArtist = "Frank Ocean"
        )
        composeRule.setContent {
            KithTheme {
                com.example.ui.components.HighlightViewerDialog(
                    highlight = hl,
                    items = listOf(item),
                    isLoading = false,
                    canEdit = true,
                    onEdit = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("highlight_overlay_text", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("highlight_overlay_location", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("highlight_overlay_music", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Rooftop sunset").assertIsDisplayed()
        composeRule.onNodeWithText("Antwerp").assertIsDisplayed()
        composeRule.onNodeWithText("Self Control").assertIsDisplayed()
    }

    @Test
    fun `HighlightEditorSheet renders compact cover preview upload button and Done closes editing`() {
        var dismissed = false
        var savedCount = 0
        val existingHl = StoryHighlight(
            id = "h1",
            circleId = "c1",
            ownerId = "me",
            name = "Trips",
            coverPhotoB64 = "https://example.com/cover.jpg",
            itemCount = 1,
            momentIds = listOf("m1")
        )
        val existingItem = com.example.data.model.StoryHighlightItem(
            id = "m1",
            highlightId = "h1",
            circleId = "c1",
            ownerId = "me",
            caption = "Beach day",
            mediaPreviewB64 = "https://example.com/story1.jpg"
        )
        composeRule.setContent {
            KithTheme {
                com.example.ui.components.HighlightEditorSheet(
                    existingHighlight = existingHl,
                    availableMoments = emptyList(),
                    existingItems = listOf(existingItem),
                    isBusy = false,
                    onSave = { _, _, _, _, _ -> savedCount += 1 },
                    onDelete = {},
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("highlight_cover_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("highlight_upload_cover_button").assertDoesNotExist()
        composeRule.onNodeWithTag("save_highlight_button")
            .performScrollTo()
            .assertIsEnabled()
        composeRule.onNodeWithText("Done").assertIsDisplayed()
        composeRule.onNodeWithTag("save_highlight_button").performClick()
        assertTrue(dismissed)
        assertEquals(0, savedCount)
    }

    @Test
    fun `HighlightEditorSheet auto-saves changes when editing an existing highlight`() {
        var savedName: String? = null
        var wasAutoSave = false
        val existingHl = StoryHighlight(
            id = "h1",
            circleId = "c1",
            ownerId = "me",
            name = "Trips",
            coverPhotoB64 = "https://example.com/cover.jpg",
            itemCount = 1,
            momentIds = listOf("m1")
        )
        val existingItem = com.example.data.model.StoryHighlightItem(
            id = "m1",
            highlightId = "h1",
            circleId = "c1",
            ownerId = "me",
            caption = "Beach day",
            mediaPreviewB64 = "https://example.com/story1.jpg"
        )
        composeRule.setContent {
            KithTheme {
                com.example.ui.components.HighlightEditorSheet(
                    existingHighlight = existingHl,
                    availableMoments = emptyList(),
                    existingItems = listOf(existingItem),
                    isBusy = false,
                    onSave = { name, _, _, _, autoSave ->
                        savedName = name
                        wasAutoSave = autoSave
                    },
                    onDelete = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithTag("highlight_name_input").performTextReplacement("Trips 2026")
        composeRule.mainClock.advanceTimeBy(900L)
        composeRule.waitForIdle()
        assertEquals("Trips 2026", savedName)
        assertTrue(wasAutoSave)
        composeRule.onNodeWithTag("highlight_autosave_status").assertIsDisplayed()
    }

    @Test
    fun `MomentItem poll and rating helpers replace previous entries and compute totals`() {
        val base = MomentItem(
            id = "m_poll",
            pollQuestion = "Coffee or matcha?",
            pollOptions = listOf("Coffee", "Matcha"),
            ratingPrompt = "Rate this cafe"
        )
        assertTrue(base.hasPoll())
        assertTrue(base.hasRating())
        assertEquals(0, base.totalPollVotes())
        assertNull(base.averageRating())

        var votes = MomentItem.updatePollVoteEntries(emptyList(), "u1", 0)
        votes = MomentItem.updatePollVoteEntries(votes, "u2", 1)
        // u1 switches vote from option 0 to option 1
        votes = MomentItem.updatePollVoteEntries(votes, "u1", 1)

        var ratings = MomentItem.updateRatingEntries(emptyList(), "u1", 4)
        ratings = MomentItem.updateRatingEntries(ratings, "u2", 5)
        // Out-of-bounds clamped to 1..5 and u1 replaces rating with 3
        ratings = MomentItem.updateRatingEntries(ratings, "u1", 3)
        ratings = MomentItem.updateRatingEntries(ratings, "u3", 99)

        val updated = base.copy(pollVoteEntries = votes, ratingEntries = ratings)
        assertEquals(2, updated.totalPollVotes())
        assertEquals(1, updated.userPollVoteIndex("u1"))
        assertEquals(listOf("u2", "u1").sorted(), updated.pollVotersByOption()[1].orEmpty().sorted())
        assertEquals(3, updated.userRating("u1"))
        assertEquals(5, updated.userRating("u3"))
        assertEquals((3f + 5f + 5f) / 3f, updated.averageRating() ?: 0f, 0.01f)
    }

    @Test
    fun `StoryPollStickerCard hides percentages before voting and reveals them after`() {
        var clickedIdx = -1
        composeRule.setContent {
            KithTheme {
                StoryPollStickerCard(
                    question = "Dinner?",
                    options = listOf("Pizza", "Sushi"),
                    votersByOption = mapOf(0 to listOf("u1"), 1 to listOf("u2", "u3")),
                    selectedOptionIndex = null,
                    showResults = false,
                    onSelectOption = { clickedIdx = it }
                )
            }
        }
        composeRule.onNodeWithTag("story_poll_pct_0").assertDoesNotExist()
        composeRule.onNodeWithTag("story_poll_option_1").performClick()
        assertEquals(1, clickedIdx)
    }

    @Test
    fun `StoryPollStickerCard displays percentages when showResults is true`() {
        composeRule.setContent {
            KithTheme {
                StoryPollStickerCard(
                    question = "Dinner?",
                    options = listOf("Pizza", "Sushi"),
                    votersByOption = mapOf(0 to listOf("u1"), 1 to listOf("u2", "u3")),
                    selectedOptionIndex = 1,
                    showResults = true,
                    onSelectOption = {}
                )
            }
        }
        composeRule.onNodeWithTag("story_poll_pct_0", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("story_poll_pct_1", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("33%").assertIsDisplayed()
        composeRule.onNodeWithText("67%").assertIsDisplayed()
    }

    @Test
    fun `StoryRatingStickerCard hides summary before rating and handles star tap`() {
        var rated = 0
        composeRule.setContent {
            KithTheme {
                StoryRatingStickerCard(
                    prompt = "Rate tonight",
                    userStars = null,
                    averageStars = 4.5f,
                    ratingCount = 2,
                    showResults = false,
                    interactive = true,
                    onSelectStars = { rated = it }
                )
            }
        }
        composeRule.onNodeWithTag("story_rating_summary").assertDoesNotExist()
        composeRule.onNodeWithTag("story_rating_star_5").performClick()
        assertEquals(5, rated)
    }

    @Test
    fun `StoryInsightsSheet shows poll voters ratings reactions and viewers with names`() {
        val space = sampleSpace()
        val membersById = space.members.associateBy { it.userId }
        val moment = MomentItem(
            id = "m_ins",
            authorId = "me",
            authorName = "Lars",
            pollQuestion = "Best snack?",
            pollOptions = listOf("Chips", "Chocolate"),
            pollVoteEntries = listOf("0|friend1"),
            ratingPrompt = "Rate view",
            ratingEntries = listOf("friend1|4"),
            reactionEntries = listOf("heart|friend1"),
            viewedByUids = listOf("friend1")
        )
        composeRule.setContent {
            KithTheme {
                StoryInsightsSheet(
                    moment = moment,
                    membersById = membersById,
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("story_insights_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("Best snack?", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Rate view").assertIsDisplayed()
        composeRule.onNodeWithText("4/5").assertIsDisplayed()
    }

    @Test
    fun `MomentViewerDialog shows private reply bar for non-poster and sends reply`() {
        val space = sampleSpace()
        val friend = space.members.first { it.userId == "friend1" }
        var sentReply = ""
        val moment = MomentItem(
            id = "m_friend",
            authorId = friend.userId,
            authorName = friend.displayName,
            mediaType = "NOTE",
            caption = "Sunny afternoon"
        )
        composeRule.setContent {
            KithTheme {
                MomentViewerDialog(
                    moment = moment,
                    stories = listOf(moment),
                    author = friend,
                    currentUserId = "me",
                    canManage = false,
                    playingClipId = null,
                    onTogglePlayAudio = { _, _ -> },
                    onToggleReaction = { _, _ -> },
                    onEditCaption = { _, _ -> },
                    onDelete = {},
                    members = space.members,
                    onReplyPrivately = { _, text -> sentReply = text },
                    onTapAuthor = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("story_reply_input").assertIsDisplayed().performTextInput("Love this!")
        composeRule.onNodeWithTag("story_reply_send_button").assertIsEnabled().performClick()
        assertEquals("Love this!", sentReply)
    }

    @Test
    fun `MomentViewerDialog hides reply bar for poster and opens insights sheet on eye tap`() {
        val space = sampleSpace()
        val me = space.members.first { it.userId == "me" }
        val moment = MomentItem(
            id = "m_me",
            authorId = me.userId,
            authorName = me.displayName,
            mediaType = "NOTE",
            caption = "My story",
            pollQuestion = "Go out?",
            pollOptions = listOf("Yes", "No"),
            pollVoteEntries = listOf("0|friend1"),
            viewedByUids = listOf("friend1")
        )
        composeRule.setContent {
            KithTheme {
                MomentViewerDialog(
                    moment = moment,
                    stories = listOf(moment),
                    author = me,
                    currentUserId = "me",
                    canManage = true,
                    playingClipId = null,
                    onTogglePlayAudio = { _, _ -> },
                    onToggleReaction = { _, _ -> },
                    onEditCaption = { _, _ -> },
                    onDelete = {},
                    members = space.members,
                    onTapAuthor = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("story_reply_input").assertDoesNotExist()
        composeRule.onNodeWithTag("story_bottom_action_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("story_reaction_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("story_views_button").assertIsDisplayed().assertIsEnabled().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("story_insights_sheet").assertIsDisplayed()
    }

    @Test
    fun `ProfileSheet and FriendProfileSheet expose tap-to-copy handle controls`() {
        val space = sampleSpace()
        composeRule.setContent {
            KithTheme {
                ProfileSheet(
                    space = space,
                    currentUserId = "me",
                    customInterestsLibrary = emptyList(),
                    customGenresLibrary = emptyList(),
                    shareBatteryInitial = true,
                    resolvedSpotify = null,
                    isResolvingSpotify = false,
                    isBusy = false,
                    onPrepareAvatarPhoto = { _, _ -> },
                    onResolveSpotify = {},
                    onSaveProfile = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onTogglePinPost = {},
                    onAddCollectionPhoto = { _, _, _ -> },
                    onDeleteCollectionPhoto = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_handle_copy").assertIsDisplayed().performClick()
    }

    @Test
    fun `FriendProfileSheet exposes tap-to-copy handle control`() {
        val space = sampleSpace()
        val friend = space.members.first { it.userId == "friend1" }
        composeRule.setContent {
            KithTheme {
                FriendProfileSheet(
                    member = friend,
                    space = space,
                    currentUserId = "me",
                    onStartDm = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("friend_handle_copy").assertIsDisplayed().performClick()
    }

    @Test
    fun `MomentViewerDialog shows bottom reaction dock and views pill for non-poster viewer`() {
        val space = sampleSpace()
        var reactedKey: String? = null
        val moment = MomentItem(
            id = "m_viewer_dock",
            circleId = "c1",
            authorId = "friend1",
            authorName = "Lina",
            mediaType = com.example.data.model.MomentMediaType.NOTE.name,
            caption = "Evening tea",
            viewedByUids = listOf("friend1", "me"),
            pollQuestion = "Tea or cocoa?",
            pollOptions = listOf("Tea", "Cocoa")
        )
        composeRule.setContent {
            KithTheme {
                MomentViewerDialog(
                    moment = moment,
                    stories = listOf(moment),
                    author = space.members.firstOrNull { it.userId == "friend1" },
                    currentUserId = "me",
                    canManage = false,
                    playingClipId = null,
                    onTogglePlayAudio = { _, _ -> },
                    onToggleReaction = { _, key -> reactedKey = key },
                    onEditCaption = { _, _ -> },
                    onDelete = {},
                    members = space.members,
                    onTapAuthor = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("story_reply_input").assertIsDisplayed()
        composeRule.onNodeWithTag("story_bottom_action_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("story_reaction_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("story_views_button").assertIsDisplayed()
        val firstKey = com.example.ui.theme.KithIcons.reactionOptions.first().key
        composeRule.onNodeWithTag("story_reaction_$firstKey").assertIsDisplayed().performClick()
        assertEquals(firstKey, reactedKey)
    }

    @Test
    fun `MomentItem poll and rating sticker validation matches Firestore rules constraints`() {
        val valid = MomentItem(
            id = "m_valid",
            pollQuestion = "Where tonight?",
            pollOptions = listOf("A", "B", "C", "D"),
            pollX = 0.5f,
            pollY = 0.56f,
            pollScale = 0.9f,
            ratingPrompt = "Vibe check",
            ratingX = 0.5f,
            ratingY = 0.68f,
            ratingScale = 1.2f
        )
        assertTrue(valid.hasPoll())
        assertTrue(valid.hasRating())
        assertTrue(valid.pollQuestion!!.length <= 140)
        assertTrue(valid.pollOptions.size <= 4)
        assertTrue(valid.pollX in 0f..1f && valid.pollY in 0f..1f)
        assertTrue(valid.pollScale in 0.5f..2.2f)
        assertTrue(valid.ratingPrompt!!.length <= 120)
        assertTrue(valid.ratingX in 0f..1f && valid.ratingY in 0f..1f)
        assertTrue(valid.ratingScale in 0.5f..2.2f)

        val singleOption = valid.copy(pollOptions = listOf("Only one"))
        assertFalse(singleOption.hasPoll())
        val blankPrompt = valid.copy(ratingPrompt = "   ")
        assertFalse(blankPrompt.hasRating())
    }

    @Test
    fun `CreateMomentSheet shows only Photo and Video tabs without Voice Music or Note`() {
        composeRule.setContent {
            KithTheme {
                CreateMomentSheet(
                    compressedMedia = null,
                    resolvedSpotify = null,
                    isResolvingSpotify = false,
                    isRecordingVoice = false,
                    isBusy = false,
                    onPickPhoto = {},
                    onStartVoiceRecord = {},
                    onStopVoiceRecord = {},
                    onResolveSpotify = {},
                    onPublishMoment = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("Photo").fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithText("Video").assertIsDisplayed()
        composeRule.onNodeWithText("Voice").assertDoesNotExist()
        composeRule.onNodeWithText("Music").assertDoesNotExist()
        composeRule.onNodeWithText("Note").assertDoesNotExist()
        composeRule.onNodeWithText("Choose a photo or video · 24h story").assertIsDisplayed()
    }

    @Test
    fun `CreateMomentSheet publishes poll and rating stickers with safe defaults when question or prompt left blank`() {
        var publishedPollQ: String? = null
        var publishedPollOpts: List<String> = emptyList()
        var publishedRatingP: String? = null
        val samplePhoto = CompressedMediaResult(
            previewBase64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/p9sAAAAASUVORK5CYII=",
            originalBytes = 1024L,
            compressedBytes = 512L,
            resolutionLabel = "1x1"
        )
        composeRule.setContent {
            KithTheme {
                CreateMomentSheet(
                    compressedMedia = samplePhoto,
                    resolvedSpotify = null,
                    isResolvingSpotify = false,
                    isRecordingVoice = false,
                    isBusy = false,
                    onPickPhoto = {},
                    onStartVoiceRecord = {},
                    onStopVoiceRecord = {},
                    onResolveSpotify = {},
                    onPublishMoment = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, pollQ, pollOpts, _, _, _, ratingP, _, _, _ ->
                        publishedPollQ = pollQ
                        publishedPollOpts = pollOpts
                        publishedRatingP = ratingP
                    },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("story_tool_row")
            .performScrollTo()
            .performScrollToNode(hasTestTag("story_tool_poll_button"))
        composeRule.onNodeWithTag("story_tool_poll_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("story_tool_row")
            .performScrollTo()
            .performScrollToNode(hasTestTag("story_tool_rating_button"))
        composeRule.onNodeWithTag("story_tool_rating_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Share story").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitForIdle()

        assertEquals("Quick poll", publishedPollQ)
        assertEquals(listOf("Yes", "No"), publishedPollOpts)
        assertEquals("Rate this", publishedRatingP)
    }

    @Test
    fun `MomentViewerDialog displays both poll and star rating stickers visibly to uploader`() {
        val space = sampleSpace()
        val me = space.members.first { it.userId == "me" }
        val moment = MomentItem(
            id = "m_uploader_stickers",
            circleId = "c1",
            authorId = me.userId,
            authorName = me.displayName,
            mediaType = com.example.data.model.MomentMediaType.PHOTO.name,
            caption = "Sunset check",
            mediaPreviewB64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/p9sAAAAASUVORK5CYII=",
            pollQuestion = "Best vibe?",
            pollOptions = listOf("Beach", "Rooftop"),
            pollVoteEntries = listOf("0|friend1"),
            ratingPrompt = "Rate this sunset",
            ratingEntries = emptyList(),
            viewedByUids = listOf("me", "friend1")
        )
        composeRule.setContent {
            KithTheme {
                MomentViewerDialog(
                    moment = moment,
                    stories = listOf(moment),
                    author = me,
                    currentUserId = "me",
                    canManage = true,
                    playingClipId = null,
                    onTogglePlayAudio = { _, _ -> },
                    onToggleReaction = { _, _ -> },
                    onEditCaption = { _, _ -> },
                    onDelete = {},
                    members = space.members,
                    onTapAuthor = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("story_poll_sticker").assertIsDisplayed()
        composeRule.onNodeWithTag("story_poll_pct_0", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("story_rating_sticker").assertIsDisplayed()
        (1..5).forEach { star ->
            composeRule.onNodeWithTag("story_rating_star_$star").assertIsDisplayed()
        }
        composeRule.onNodeWithText("No ratings yet").assertIsDisplayed()
    }

    @Test
    fun `ProfileHighlightsRow opens quick edit menu on long press and triggers callbacks`() {
        val hl = StoryHighlight(id = "h1", ownerId = "me", name = "Trips")
        var edited: StoryHighlight? = null
        var coverChanged: StoryHighlight? = null
        var deleted: StoryHighlight? = null
        composeRule.setContent {
            KithTheme {
                ProfileHighlightsRow(
                    highlights = listOf(hl),
                    canCreate = true,
                    onOpenHighlight = {},
                    onCreateHighlight = {},
                    onEditHighlight = { edited = it },
                    onChangeHighlightCover = { coverChanged = it },
                    onDeleteHighlight = { deleted = it }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("highlight_ring_h1").performTouchInput { longClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("highlight_menu_edit").assertIsDisplayed().performClick()
        assertEquals(hl.id, edited?.id)

        composeRule.onNodeWithTag("highlight_ring_h1").performTouchInput { longClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("highlight_menu_cover").assertIsDisplayed().performClick()
        assertEquals(hl.id, coverChanged?.id)

        composeRule.onNodeWithTag("highlight_ring_h1").performTouchInput { longClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("highlight_menu_delete").assertIsDisplayed().performClick()
        assertEquals(hl.id, deleted?.id)
    }

    @Test
    fun `ProfileHighlightsRow hides hold hint and quick edit menu when read-only`() {
        val hl = StoryHighlight(id = "h1", ownerId = "friend1", name = "Trips")
        composeRule.setContent {
            KithTheme {
                ProfileHighlightsRow(
                    highlights = listOf(hl),
                    canCreate = false,
                    onOpenHighlight = {},
                    onCreateHighlight = {},
                    onEditHighlight = {},
                    onChangeHighlightCover = {},
                    onDeleteHighlight = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("highlights_hold_hint").assertDoesNotExist()
        composeRule.onNodeWithTag("highlight_ring_h1").performTouchInput { longClick() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("highlight_menu_edit").assertDoesNotExist()
    }

    @Test
    fun `ProfileSheet removes Highlight edit button and relies on long press menu`() {
        val space = sampleSpace()
        val highlights = listOf(
            StoryHighlight(id = "h1", ownerId = "me", name = "Trips"),
            StoryHighlight(id = "h2", ownerId = "me", name = "Concerts")
        )
        composeRule.setContent {
            KithTheme {
                ProfileSheet(
                    space = space,
                    currentUserId = "me",
                    customInterestsLibrary = emptyList(),
                    customGenresLibrary = emptyList(),
                    shareBatteryInitial = true,
                    resolvedSpotify = null,
                    isResolvingSpotify = false,
                    isBusy = false,
                    highlights = highlights,
                    onPrepareAvatarPhoto = { _, _ -> },
                    onResolveSpotify = {},
                    onSaveProfile = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onTogglePinPost = {},
                    onAddCollectionPhoto = { _, _, _ -> },
                    onDeleteCollectionPhoto = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("highlights_manage_button").assertDoesNotExist()
        composeRule.onNodeWithTag("profile_highlights_window").assertIsDisplayed()
        composeRule.onNodeWithTag("highlight_ring_h1", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `MomentViewerDialog hides edit delete and insights from non-poster even if canManage is true`() {
        val space = sampleSpace()
        val author = space.members.first { it.userId == "friend1" }
        val moment = MomentItem(
            id = "m_other_secure",
            circleId = "c1",
            authorId = author.userId,
            authorName = author.displayName,
            mediaType = com.example.data.model.MomentMediaType.PHOTO.name,
            caption = "Not my story",
            mediaPreviewB64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/p9sAAAAASUVORK5CYII=",
            ratingPrompt = "Rate this",
            ratingEntries = emptyList(),
            viewedByUids = listOf("friend1", "me")
        )
        composeRule.setContent {
            KithTheme {
                MomentViewerDialog(
                    moment = moment,
                    stories = listOf(moment),
                    author = author,
                    currentUserId = "me",
                    canManage = true, // intentionally wrong flag to verify defense-in-depth
                    playingClipId = null,
                    onTogglePlayAudio = { _, _ -> },
                    onToggleReaction = { _, _ -> },
                    onEditCaption = { _, _ -> },
                    onDelete = {},
                    members = space.members,
                    onTapAuthor = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("story_views_button").assertIsNotEnabled()
        composeRule.onNodeWithText("Edit caption").assertDoesNotExist()
        composeRule.onNodeWithText("Delete story").assertDoesNotExist()
        composeRule.onNodeWithTag("story_insights_sheet").assertDoesNotExist()
    }

    @Test
    fun `MomentViewerDialog star rating works for non-poster and updates optimistically`() {
        val space = sampleSpace()
        val author = space.members.first { it.userId == "friend1" }
        val recordedRatings = mutableListOf<Int>()
        val moment = MomentItem(
            id = "m_rate_live",
            circleId = "c1",
            authorId = author.userId,
            authorName = author.displayName,
            mediaType = com.example.data.model.MomentMediaType.PHOTO.name,
            caption = "Dinner tonight",
            mediaPreviewB64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/p9sAAAAASUVORK5CYII=",
            ratingPrompt = "Rate this dish",
            ratingEntries = listOf("friend1|3"),
            viewedByUids = listOf("friend1")
        )
        composeRule.setContent {
            KithTheme {
                MomentViewerDialog(
                    moment = moment,
                    stories = listOf(moment),
                    author = author,
                    currentUserId = "me",
                    canManage = false,
                    playingClipId = null,
                    onTogglePlayAudio = { _, _ -> },
                    onToggleReaction = { _, _ -> },
                    onEditCaption = { _, _ -> },
                    onDelete = {},
                    onRateMoment = { _, stars -> recordedRatings.add(stars) },
                    members = space.members,
                    onTapAuthor = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("story_rating_star_5").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(5), recordedRatings)
        composeRule.onNodeWithTag("story_rating_user_label", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("You rated 5/5").assertIsDisplayed()
        composeRule.onNodeWithTag("story_rating_summary", useUnmergedTree = true).assertIsDisplayed()

        composeRule.onNodeWithTag("story_rating_star_4").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(5, 4), recordedRatings)
        composeRule.onNodeWithText("You rated 4/5").assertIsDisplayed()
    }

    @Test
    fun `MomentViewerDialog removes rating helper text and lets poster open insights by tapping star card`() {
        val space = sampleSpace()
        val me = space.members.first { it.userId == "me" }
        val moment = MomentItem(
            id = "m_poster_tap_insights",
            circleId = "c1",
            authorId = me.userId,
            authorName = me.displayName,
            mediaType = com.example.data.model.MomentMediaType.PHOTO.name,
            caption = "Coffee spot",
            mediaPreviewB64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/p9sAAAAASUVORK5CYII=",
            ratingPrompt = "Rate this latte",
            ratingEntries = listOf("friend1|5"),
            viewedByUids = listOf("me", "friend1")
        )
        composeRule.setContent {
            KithTheme {
                MomentViewerDialog(
                    moment = moment,
                    stories = listOf(moment),
                    author = me,
                    currentUserId = "me",
                    canManage = true,
                    playingClipId = null,
                    onTogglePlayAudio = { _, _ -> },
                    onToggleReaction = { _, _ -> },
                    onEditCaption = { _, _ -> },
                    onDelete = {},
                    members = space.members,
                    onTapAuthor = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Friends can rate · Tap eye below for results").assertDoesNotExist()
        composeRule.onNodeWithTag("story_rating_star_4").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("story_insights_sheet").assertIsDisplayed()
    }

    @Test
    fun `UnifiedReactRespondSheet hides Edit and Delete when callbacks are null`() {
        composeRule.setContent {
            KithTheme {
                com.example.ui.components.UnifiedReactRespondSheet(
                    title = "Post by Friend",
                    activeReactions = emptySet(),
                    onToggleReaction = {},
                    onCopy = {},
                    onEdit = null,
                    onDelete = null,
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Copy caption").assertIsDisplayed()
        composeRule.onNodeWithText("Edit").assertDoesNotExist()
        composeRule.onNodeWithText("Delete").assertDoesNotExist()
    }

    @Test
    fun `HighlightViewerDialog omits Hold to hide UI instructional copy`() {
        val hl = StoryHighlight(id = "h1", ownerId = "me", name = "Summer")
        val items = listOf(
            com.example.data.model.StoryHighlightItem(id = "i1", highlightId = "h1", ownerId = "me", mediaType = "NOTE", caption = "Day 1"),
            com.example.data.model.StoryHighlightItem(id = "i2", highlightId = "h1", ownerId = "me", mediaType = "NOTE", caption = "Day 2")
        )
        composeRule.setContent {
            KithTheme {
                com.example.ui.components.HighlightViewerDialog(
                    highlight = hl,
                    items = items,
                    isLoading = false,
                    canEdit = true,
                    onEdit = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 of 2").assertIsDisplayed()
        composeRule.onAllNodesWithText("Hold to hide UI", substring = true).fetchSemanticsNodes().let {
            assertTrue(it.isEmpty())
        }
    }

    @Test
    fun `FeedPost supports VOICE media type and edited indicator flag`() {
        val voicePost = FeedPost(
            id = "vp1",
            circleId = "c1",
            authorId = "me",
            authorName = "Lars",
            mediaType = com.example.data.model.PostMediaType.VOICE.name,
            caption = "Voice update",
            audioB64 = "AAAA",
            audioDurationMs = 3500L,
            edited = true
        )
        assertEquals(com.example.data.model.PostMediaType.VOICE, voicePost.mediaTypeEnum())
        assertEquals(3500L, voicePost.audioDurationMs)
        assertEquals("AAAA", voicePost.audioB64)
        assertTrue(voicePost.edited)
    }

    @Test
    fun `formatStarRating omits trailing dot zero for whole numbers`() {
        assertEquals("5", com.example.data.model.formatStarRating(5.0))
        assertEquals("4", com.example.data.model.formatStarRating(4.0f))
        assertEquals("4.5", com.example.data.model.formatStarRating(4.5))
        assertEquals("3.3", com.example.data.model.formatStarRating(3.3333))
        assertEquals("1", com.example.data.model.formatStarRating(1))
    }

    @Test
    fun `StoryRatingStickerCard displays whole average without trailing dot zero`() {
        composeRule.setContent {
            KithTheme {
                com.example.ui.screens.StoryRatingStickerCard(
                    prompt = "Rate this studio",
                    userStars = 5,
                    averageStars = 5.0f,
                    ratingCount = 2,
                    showResults = true,
                    interactive = false,
                    onSelectStars = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("5 / 5 · 2 ratings").assertIsDisplayed()
        composeRule.onAllNodesWithText("5.0", substring = true).fetchSemanticsNodes().let {
            assertTrue(it.isEmpty())
        }
    }

    @Test
    fun `HighlightViewerDialog hides Edit icon button even when canEdit is true`() {
        val hl = StoryHighlight(id = "h_noedit", ownerId = "me", name = "Weekend")
        val items = listOf(
            com.example.data.model.StoryHighlightItem(
                id = "hi1",
                highlightId = "h_noedit",
                ownerId = "me",
                mediaType = "NOTE",
                caption = "Slide 1"
            )
        )
        composeRule.setContent {
            KithTheme {
                com.example.ui.components.HighlightViewerDialog(
                    highlight = hl,
                    items = items,
                    isLoading = false,
                    canEdit = true,
                    onEdit = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onAllNodes(androidx.compose.ui.test.hasContentDescription("Edit highlight"))
            .fetchSemanticsNodes().let { assertTrue(it.isEmpty()) }
        composeRule.onNode(androidx.compose.ui.test.hasContentDescription("Close")).assertIsDisplayed()
    }

    @Test
    fun `FeedScreen removes top media filter row even with multiple post types`() {
        val base = sampleSpace()
        val space = base.copy(
            posts = listOf(
                FeedPost(
                    id = "p_photo",
                    circleId = "c1",
                    authorId = "me",
                    authorName = "Me",
                    mediaType = com.example.data.model.PostMediaType.PHOTO.name,
                    caption = "Photo post"
                ),
                FeedPost(
                    id = "p_note",
                    circleId = "c1",
                    authorId = "friend1",
                    authorName = "Friend",
                    mediaType = com.example.data.model.PostMediaType.NOTE.name,
                    caption = "Note post"
                )
            )
        )
        composeRule.setContent {
            KithTheme {
                com.example.ui.screens.FeedScreen(
                    space = space,
                    currentUserId = "me",
                    commentsState = com.example.ui.UiState.Success(emptyList()),
                    weatherByKey = emptyMap(),
                    lastSeenFeedEpochMs = 0L,
                    compressedMedia = null,
                    isCompressingMedia = false,
                    videoUploadProgress = null,
                    videoUploadLabel = null,
                    resolvedSpotify = null,
                    isResolvingSpotify = false,
                    isRecordingVoice = false,
                    playingClipId = null,
                    isBusy = false,
                    onMarkFeedSeen = {},
                    onToggleFreeStatus = { _, _, _ -> },
                    onOpenFriendProfile = {},
                    onOpenGroupChat = {},
                    onPickPhoto = {},
                    onPickVideo = {},
                    onClearMedia = {},
                    onResolveSpotify = {},
                    onClearSpotify = {},
                    onStartVoiceRecord = {},
                    onStopVoiceRecord = {},
                    onTogglePlayAudio = { _, _ -> },
                    onPublishPost = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onEditPost = { _, _, _ -> },
                    onDeletePost = {},
                    onPublishMoment = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onEditMoment = { _, _ -> },
                    onDeleteMoment = {},
                    onMarkMomentViewed = {},
                    onToggleMomentReaction = { _, _ -> },
                    onToggleReaction = { _, _ -> },
                    onTogglePinPost = {},
                    onSharePostToThread = { _, _ -> },
                    onOpenComments = {},
                    onCloseComments = {},
                    onSubmitComment = { _, _, _, _, _ -> },
                    onDeleteComment = { _, _ -> },
                    onOpenPlansTab = {},
                    onStartDm = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("feed_filter_row").assertDoesNotExist()
        composeRule.onNodeWithTag("feed_filter_all").assertDoesNotExist()
    }

    @Test
    fun `CheckInHistoryEntry identifies auto check-ins and hides generic nearby note`() {
        val auto = com.example.data.model.CheckInHistoryEntry(
            label = "Wurmendries 10, Zottegem",
            latitude = 50.87,
            longitude = 3.81,
            epochMs = 1_000L,
            note = com.example.data.model.CheckInHistoryEntry.AUTO_CHECKIN_NOTE
        )
        assertTrue(auto.isAuto())
        assertEquals("Automatic check-in", auto.displayNote())

        val generic = auto.copy(note = "Checked in nearby")
        assertFalse(generic.isAuto())
        assertEquals("", generic.displayNote())

        val custom = auto.copy(note = "Grabbing coffee")
        assertFalse(custom.isAuto())
        assertEquals("Grabbing coffee", custom.displayNote())
    }

    @Test
    fun `mergeAutoCheckInHistory adds auto entry and deduplicates rapid same-spot syncs`() {
        val baseMs = 1_700_000_000_000L
        val oldManual = com.example.data.model.CheckInHistoryEntry(
            label = "Old Spot",
            latitude = 50.80,
            longitude = 3.70,
            epochMs = baseMs - 2 * 60 * 60_000L,
            note = "Checked in nearby"
        )
        val firstAuto = com.example.data.model.CheckInHistoryEntry(
            label = "Wurmendries 10, Zottegem",
            latitude = 50.8700,
            longitude = 3.8100,
            epochMs = baseMs,
            note = com.example.data.model.CheckInHistoryEntry.AUTO_CHECKIN_NOTE
        )
        val afterFirst = com.example.data.KithRepository.mergeAutoCheckInHistory(
            existing = listOf(oldManual),
            incoming = firstAuto,
            nowMs = baseMs
        )
        assertEquals(2, afterFirst.size)
        assertTrue(afterFirst.first().isAuto())
        assertEquals("Wurmendries 10, Zottegem", afterFirst.first().label)

        // Sync again 5 minutes later at the same spot -> refreshes latest entry without duplicating
        val secondAuto = firstAuto.copy(epochMs = baseMs + 5 * 60_000L)
        val afterSecond = com.example.data.KithRepository.mergeAutoCheckInHistory(
            existing = afterFirst,
            incoming = secondAuto,
            nowMs = baseMs + 5 * 60_000L
        )
        assertEquals(2, afterSecond.size)
        assertEquals(baseMs + 5 * 60_000L, afterSecond.first().epochMs)

        // Move > 150m to a new place -> prepends new auto entry
        val movedAuto = com.example.data.model.CheckInHistoryEntry(
            label = "Station Square",
            latitude = 50.8800,
            longitude = 3.8200,
            epochMs = baseMs + 10 * 60_000L,
            note = com.example.data.model.CheckInHistoryEntry.AUTO_CHECKIN_NOTE
        )
        val afterMove = com.example.data.KithRepository.mergeAutoCheckInHistory(
            existing = afterSecond,
            incoming = movedAuto,
            nowMs = baseMs + 10 * 60_000L
        )
        assertEquals(3, afterMove.size)
        assertEquals("Station Square", afterMove.first().label)
    }

    @Test
    fun `MomentViewerDialog bottom bar renders circular reaction icons cleanly`() {
        val space = sampleSpace()
        val me = space.members.first { it.userId == "me" }
        val moment = MomentItem(
            id = "m_bar_polish",
            circleId = "c1",
            authorId = "me",
            authorName = "Lars",
            mediaType = com.example.data.model.MomentMediaType.PHOTO.name,
            caption = "Bottom bar check",
            mediaPreviewB64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/p9sAAAAASUVORK5CYII=",
            reactionEntries = listOf("heart|friend1", "fire|me"),
            viewedByUids = listOf("me", "friend1")
        )
        composeRule.setContent {
            KithTheme {
                MomentViewerDialog(
                    moment = moment,
                    stories = listOf(moment),
                    author = me,
                    currentUserId = "me",
                    canManage = true,
                    playingClipId = null,
                    onTogglePlayAudio = { _, _ -> },
                    onToggleReaction = { _, _ -> },
                    onEditCaption = { _, _ -> },
                    onDelete = {},
                    members = space.members,
                    onTapAuthor = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("story_bottom_action_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("story_views_button").assertIsDisplayed()
        com.example.ui.theme.KithIcons.reactionOptions.take(3).forEach { opt ->
            composeRule.onNodeWithTag("story_reaction_${opt.key}").assertIsDisplayed()
        }
    }

    @Test
    fun `EventCategory OTHER is available and resolves to a distinct icon`() {
        val other = com.example.data.model.EventCategory.OTHER
        assertEquals("Other", other.label)
        assertEquals("other", other.iconKey)
        assertTrue(com.example.data.model.EventCategory.entries.contains(other))
        assertEquals(
            com.example.ui.theme.KithIcons.resolveIcon("other"),
            com.example.ui.theme.KithIcons.resolveIcon(other.iconKey)
        )
        assertTrue(
            com.example.ui.theme.KithIcons.resolveIcon("other") !=
                com.example.ui.theme.KithIcons.resolveIcon("dinner")
        )
    }

    @Test
    fun `mergeAutoCheckInHistory enforces max 5 recent locations`() {
        val baseMs = 1_700_000_000_000L
        var history = emptyList<CheckInHistoryEntry>()
        for (i in 1..8) {
            val entry = CheckInHistoryEntry(
                label = "Spot $i",
                latitude = 50.80 + i * 0.02,
                longitude = 3.70 + i * 0.02,
                epochMs = baseMs + i * 60_000L,
                note = CheckInHistoryEntry.AUTO_CHECKIN_NOTE
            )
            history = com.example.data.KithRepository.mergeAutoCheckInHistory(
                existing = history,
                incoming = entry,
                nowMs = baseMs + i * 60_000L
            )
        }
        assertEquals(5, history.size)
        assertEquals("Spot 8", history.first().label)
        assertEquals("Spot 4", history.last().label)
    }

    @Test
    fun `PlansSection BUCKET label is Bucket list`() {
        assertEquals("Bucket list", com.example.ui.screens.PlansSection.BUCKET.label)
    }

    @Test
    fun `CreatePollSheet renders grouped card sections with Other category and None deadline`() {
        var createdCategory: String? = null
        var createdDeadline: Long = -1L
        composeRule.setContent {
            KithTheme {
                com.example.ui.screens.CreatePollSheet(
                    groupThreads = emptyList(),
                    isBusy = false,
                    onCreate = { _, cat, _, _, deadlineMs, _ ->
                        createdCategory = cat
                        createdDeadline = deadlineMs
                    },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("create_poll_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("poll_category_row")
            .assertIsDisplayed()
            .performScrollToNode(hasText("Other"))
        composeRule.onNodeWithText("Other").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("poll_question_input").performTextInput("Weekend hangout?")
        composeRule.onNodeWithText("Option 1").performTextInput("Park")
        composeRule.onNodeWithText("Option 2").performTextInput("Arcade")
        composeRule.onNodeWithTag("poll_deadline_row")
            .performScrollTo()
            .performScrollToNode(hasText("None"))
        composeRule.onNodeWithText("None").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("open_poll_button")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        assertEquals("Other", createdCategory)
        assertEquals(0L, createdDeadline)
    }

    @Test
    fun `PollsTab renders inline option bars and invokes vote toggle callback`() {
        var toggledIdx = -1
        val poll = com.example.data.model.GroupPoll(
            id = "poll_1",
            circleId = "c1",
            creatorId = "me",
            creatorName = "Lars",
            question = "Friday dinner?",
            category = "Food",
            options = listOf("Pizza", "Sushi"),
            voteEntries = listOf("0|me", "1|friend1", "1|friend2"),
            deadlineEpochMs = System.currentTimeMillis() + 3_600_000L
        )
        val space = sampleSpace().copy(polls = listOf(poll))
        composeRule.setContent {
            KithTheme {
                com.example.ui.screens.PollsTab(
                    space = space,
                    currentUserId = "me",
                    isAdmin = false,
                    onToggleVote = { _, idx -> toggledIdx = idx },
                    onEditPoll = { _, _, _ -> },
                    onDeletePoll = {},
                    onSharePollToChat = {},
                    onOpenCreatePoll = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Friday dinner?").assertIsDisplayed()
        composeRule.onNodeWithText("33%").assertIsDisplayed()
        composeRule.onNodeWithText("67%").assertIsDisplayed()
        composeRule.onNodeWithText("Sushi").performClick()
        assertEquals(1, toggledIdx)
    }

    @Test
    fun `BucketListTab hides shopping list card and filters legacy groceries items`() {
        val groceryItem = com.example.data.model.BucketListItem(
            id = "g1",
            circleId = "c1",
            creatorId = "me",
            creatorName = "Lars",
            title = "Buy oat milk",
            categoryKey = "groceries"
        )
        val space = sampleSpace().copy(bucketList = listOf(groceryItem))
        composeRule.setContent {
            KithTheme {
                com.example.ui.screens.BucketListTab(
                    space = space,
                    currentUserId = "me",
                    isAdmin = false,
                    weatherByKey = emptyMap(),
                    onToggleVote = {},
                    onOpenCompleteItem = {},
                    onEditItem = { _, _, _, _ -> },
                    onDeleteItem = {},
                    onOpenItemMemories = {},
                    onOpenCreateBucketItem = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("shopping_list_quick_add").assertDoesNotExist()
        composeRule.onNodeWithTag("shopping_list_card").assertDoesNotExist()
        composeRule.onNodeWithText("Buy oat milk").assertDoesNotExist()
        composeRule.onNodeWithText("Bucket list").assertIsDisplayed()
    }
}

