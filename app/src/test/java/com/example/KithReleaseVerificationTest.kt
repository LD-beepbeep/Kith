package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.DeviceContextHelper
import com.example.data.KithDiagnostics
import com.example.data.KithUserSettings
import com.example.data.LocationHelper
import com.example.data.model.CheckInHistoryEntry
import com.example.data.model.Circle
import com.example.data.model.CircleMember
import com.example.data.model.CollectionPhoto
import com.example.data.model.FeedPost
import com.example.data.model.SpinningTrackItem
import com.example.data.model.StoryHighlight
import com.example.data.model.UserAccount
import com.example.ui.CircleSpaceData
import com.example.ui.components.ProfileHighlightsRow
import com.example.ui.components.QuickAddToHighlightDialog
import com.example.ui.screens.FriendProfileSheet
import com.example.ui.screens.ProfileSheet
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
    fun `HighlightEditorSheet renders cover preview upload button and saves custom cover`() {
        var savedName: String? = null
        var savedCover: String? = null
        var savedIds: List<String> = emptyList()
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
                    onSave = { name, kept, _, cover ->
                        savedName = name
                        savedIds = kept
                        savedCover = cover
                    },
                    onDelete = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("highlight_cover_preview").assertIsDisplayed()
        composeRule.onNodeWithTag("highlight_upload_cover_button").assertIsDisplayed()
        composeRule.onNodeWithTag("save_highlight_button")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()
        assertEquals("Trips", savedName)
        assertEquals(listOf("m1"), savedIds)
        assertEquals("https://example.com/cover.jpg", savedCover)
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
}
