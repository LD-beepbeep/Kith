package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.OnThisDayHelper
import com.example.data.model.BucketListItem
import com.example.data.model.Circle
import com.example.data.model.CircleEvent
import com.example.data.model.CircleMember
import com.example.data.model.CountdownCategory
import com.example.data.model.DailySongEntry
import com.example.data.model.EventCategory
import com.example.data.model.FeedPost
import com.example.data.model.PlanBringSlot
import com.example.data.model.PlanCarpoolRide
import com.example.data.model.TripItineraryStop
import com.example.ui.components.OnThisDayBanner
import com.example.ui.components.OnThisDaySheet
import com.example.ui.components.SongOfTheDayIconButton
import com.example.ui.components.SongOfTheDaySheet
import com.example.ui.components.TripItinerarySheet
import com.example.ui.screens.CreateBucketItemSheet
import com.example.ui.screens.CreateCountdownSheet
import com.example.ui.theme.KithTheme
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KithNewDecemberRound2Test {

    @get:Rule
    val composeRule = createComposeRule()

    private val me = CircleMember(userId = "me", circleId = "c1", displayName = "Lars", handle = "@lars")
    private val friend = CircleMember(userId = "u2", circleId = "c1", displayName = "Oona", handle = "@oona")

    @Test
    fun `DailySongEntry roundtrips cleanly and enforces day key match`() {
        val today = DailySongEntry.todayKey()
        val entry = DailySongEntry(
            dayKey = today,
            title = "Nights|Remix",
            artist = "Frank Ocean",
            spotifyUrl = "https://open.spotify.com/track/1",
            artUrl = "https://i.scdn.co/image/1",
            note = "Late drive"
        )
        val decoded = DailySongEntry.decode(entry.encode())
        assertNotNull(decoded)
        assertTrue(decoded!!.isForDay(today))
        assertEquals("Nights Remix", decoded.title)
        assertEquals("Frank Ocean", decoded.artist)
        assertEquals("Late drive", decoded.note)

        val member = me.copy(dailySongEntry = entry.encode())
        assertNotNull(member.parsedDailySong(today))
        assertNull(member.parsedDailySong("2020-01-01"))
    }

    @Test
    fun `PlanBringSlot PlanCarpoolRide and TripItineraryStop roundtrip safely`() {
        val slot = PlanBringSlot("s1", "Chips & salsa", "me", "Lars")
        val slotDecoded = PlanBringSlot.decode(slot.encode())
        assertEquals("s1", slotDecoded?.id)
        assertEquals("Chips & salsa", slotDecoded?.label)
        assertTrue(slotDecoded?.isClaimed == true)

        val ride = PlanCarpoolRide("r1", "u2", "Oona", "Station 19:00", 3, listOf("me", "u3"))
        val rideDecoded = PlanCarpoolRide.decode(ride.encode())
        assertEquals(3, rideDecoded?.totalSeats)
        assertEquals(1, rideDecoded?.seatsLeft())
        assertEquals(listOf("me", "u3"), rideDecoded?.riderUids)

        val stop = TripItineraryStop("t1", 2, "10:30", "Museum", "Ghent", "me")
        val stopDecoded = TripItineraryStop.decode(stop.encode())
        assertEquals(2, stopDecoded?.dayNumber)
        assertEquals("10:30", stopDecoded?.timeLabel)
        assertEquals("Ghent", stopDecoded?.locationLabel)

        val event = CircleEvent(
            id = "e1",
            category = EventCategory.TRIP.name,
            bringEntries = listOf(slot.encode()),
            carpoolEntries = listOf(ride.encode()),
            itineraryEntries = listOf(
                TripItineraryStop("t2", 2, "14:00", "Lunch", "Center", "me").encode(),
                stop.encode(),
                TripItineraryStop("t0", 1, "09:00", "Depart", "Home", "me").encode()
            )
        )
        assertEquals(1, event.parsedBringSlots().size)
        assertEquals(1, event.parsedCarpoolRides().size)
        val sortedStops = event.parsedItineraryStops()
        assertEquals(listOf("t0", "t1", "t2"), sortedStops.map { it.id })
    }

    @Test
    fun `OnThisDayHelper returns null when empty and matches past years on same month and day`() {
        val nowCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 29, 12, 0, 0)
        }
        val lastYearCal = Calendar.getInstance().apply {
            set(2025, Calendar.DECEMBER, 29, 14, 0, 0)
        }
        val twoYearsAgoCal = Calendar.getInstance().apply {
            set(2024, Calendar.DECEMBER, 29, 18, 0, 0)
        }
        val otherDayCal = Calendar.getInstance().apply {
            set(2025, Calendar.DECEMBER, 28, 12, 0, 0)
        }

        assertNull(OnThisDayHelper.compute(emptyList(), emptyList(), emptyList(), nowCal.timeInMillis))

        val postLastYear = FeedPost(
            id = "p1",
            authorName = "Lars",
            caption = "Winter walk",
            createdAt = Timestamp(Date(lastYearCal.timeInMillis))
        )
        val postOtherDay = FeedPost(
            id = "p2",
            authorName = "Oona",
            caption = "Wrong day",
            createdAt = Timestamp(Date(otherDayCal.timeInMillis))
        )
        val eventTwoYears = CircleEvent(
            id = "ev1",
            title = "Cabin trip",
            locationName = "Ardennes",
            eventDateEpochMs = twoYearsAgoCal.timeInMillis
        )
        val bucketDone = BucketListItem(
            id = "b1",
            title = "Ice skating",
            completed = true,
            completedAtEpochMs = lastYearCal.timeInMillis
        )

        val summary = OnThisDayHelper.compute(
            posts = listOf(postLastYear, postOtherDay),
            events = listOf(eventTwoYears),
            bucketItems = listOf(bucketDone),
            nowMs = nowCal.timeInMillis
        )
        assertNotNull(summary)
        assertEquals("1 year ago today", summary!!.headline)
        assertEquals(3, summary.items.size)
        assertEquals(1, summary.items.first().yearsAgo)
        assertEquals(2, summary.items.last().yearsAgo)
    }

    @Test
    fun `CreateBucketItemSheet renders grouped cards and single-row icon picker`() {
        var createdTitle: String? = null
        var createdKey: String? = null
        composeRule.setContent {
            KithTheme {
                CreateBucketItemSheet(
                    groupThreads = emptyList(),
                    isBusy = false,
                    onCreate = { title, _, key, _, _ ->
                        createdTitle = title
                        createdKey = key
                    },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("create_bucket_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("Add bucket idea").assertIsDisplayed()
        composeRule.onNodeWithTag("add_bucket_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("bucket_title_input").performTextInput("Watch sunrise")
        composeRule.onNodeWithTag("bucket_icon_row").assertIsDisplayed()
        composeRule.onNodeWithTag("add_bucket_button").performScrollTo().assertIsEnabled().performClick()
        assertEquals("Watch sunrise", createdTitle)
        assertEquals("spark", createdKey)
    }

    @Test
    fun `CreateCountdownSheet renders grouped cards and single-row category picker`() {
        var createdTitle: String? = null
        var createdCat: CountdownCategory? = null
        composeRule.setContent {
            KithTheme {
                CreateCountdownSheet(
                    groupThreads = emptyList(),
                    isBusy = false,
                    onCreate = { title, cat, _, _, _ ->
                        createdTitle = title
                        createdCat = cat
                    },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("create_countdown_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("add_countdown_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("countdown_title_input").performTextInput("Summer trip")
        composeRule.onNodeWithTag("countdown_category_row").performScrollToNode(hasText("Trip"))
        composeRule.onNodeWithText("Trip").performClick()
        composeRule.onNodeWithTag("countdown_date_button").assertIsDisplayed()
        composeRule.onNodeWithTag("add_countdown_button").performScrollTo().assertIsEnabled().performClick()
        assertEquals("Summer trip", createdTitle)
        assertEquals(CountdownCategory.TRIP, createdCat)
    }

    @Test
    fun `OnThisDayBanner and OnThisDaySheet display memories cleanly`() {
        val summary = com.example.data.OnThisDaySummary(
            dateLabel = "Dec 29",
            headline = "1 year ago today",
            items = listOf(
                com.example.data.OnThisDayItem(
                    id = "post_1",
                    kind = com.example.data.OnThisDayKind.POST,
                    title = "Snow day photo",
                    subtitle = "Lars · 1y ago",
                    yearsAgo = 1
                )
            )
        )
        var opened = false
        composeRule.setContent {
            KithTheme {
                OnThisDayBanner(summary = summary, onOpen = { opened = true })
            }
        }
        composeRule.onNodeWithTag("on_this_day_banner").assertIsDisplayed().performClick()
        assertTrue(opened)
    }

    @Test
    fun `OnThisDaySheet lists matching flashback card`() {
        val summary = com.example.data.OnThisDaySummary(
            dateLabel = "Dec 29",
            headline = "1 year ago today",
            items = listOf(
                com.example.data.OnThisDayItem(
                    id = "post_1",
                    kind = com.example.data.OnThisDayKind.POST,
                    title = "Snow day photo",
                    subtitle = "Lars · 1y ago",
                    yearsAgo = 1
                )
            )
        )
        composeRule.setContent {
            KithTheme {
                OnThisDaySheet(summary = summary, onDismiss = {})
            }
        }
        composeRule.onNodeWithTag("on_this_day_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("Snow day photo").assertIsDisplayed()
    }

    @Test
    fun `SongOfTheDayIconButton uses accent when empty or others shared and gray when only mine`() {
        var clicked = false
        composeRule.setContent {
            KithTheme {
                SongOfTheDayIconButton(
                    hasMineToday = true,
                    hasOthersToday = false,
                    songCount = 1,
                    onClick = { clicked = true }
                )
            }
        }
        assertTrue(
            composeRule.onAllNodes(hasTestTag("sotd_badge_dot"), useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty()
        )
        composeRule.onNodeWithTag("sotd_icon_muted", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("song_of_the_day_icon_button").assertIsDisplayed().performClick()
        assertTrue(clicked)
    }

    @Test
    fun `SongOfTheDaySheet uses 3-day top nav bar without Deezer copy and disables save until track picked`() {
        val today = DailySongEntry.todayKey()
        val yesterday = DailySongEntry.dayKeyOffset(1)
        val twoDaysAgo = DailySongEntry.dayKeyOffset(2)
        val todayEntry = DailySongEntry(today, "Motion Sickness", "Phoebe Bridgers", "https://www.deezer.com/track/123")
        val yesterdayEntry = DailySongEntry(yesterday, "Green Light", "Lorde")
        val earlierEntry = DailySongEntry(twoDaysAgo, "Ribs", "Lorde")

        composeRule.setContent {
            KithTheme {
                SongOfTheDaySheet(
                    todaySongs = listOf(friend to todayEntry),
                    recentSongsByDay = listOf(
                        today to listOf(friend to todayEntry),
                        yesterday to listOf(me to yesterdayEntry),
                        twoDaysAgo to listOf(friend to earlierEntry)
                    ),
                    currentUserId = "me",
                    isBusy = false,
                    onSaveSong = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("song_of_the_day_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("sotd_day_nav_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("sotd_day_tab_$today").assertIsDisplayed()
        composeRule.onNodeWithTag("sotd_day_tab_$yesterday").assertIsDisplayed()
        composeRule.onNodeWithTag("sotd_day_tab_$twoDaysAgo").assertIsDisplayed()
        composeRule.onNodeWithText("Motion Sickness").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodes(hasText("Deezer", substring = true, ignoreCase = true))
                .fetchSemanticsNodes().isEmpty()
        )
        composeRule.onNodeWithTag("deezer_music_search_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sotd_save_button").performScrollTo().assertIsNotEnabled()

        // Switch to Yesterday and 2 days ago via top nav bar
        composeRule.onNodeWithTag("sotd_day_tab_$yesterday").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Green Light").assertIsDisplayed()

        composeRule.onNodeWithTag("sotd_day_tab_$twoDaysAgo").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Ribs").assertIsDisplayed()

        // Switch back to Today
        composeRule.onNodeWithTag("sotd_day_tab_$today").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Motion Sickness").assertIsDisplayed()
    }

    @Test
    fun `TripItinerarySheet adds stop cleanly and groups by day`() {
        var savedStops: List<TripItineraryStop> = emptyList()
        val event = CircleEvent(
            id = "e_trip",
            title = "Lisbon Weekend",
            category = EventCategory.TRIP.name,
            itineraryEntries = listOf(
                TripItineraryStop("t1", 1, "10:00", "Coffee in Alfama", "Alfama, Lisbon", "me").encode()
            )
        )
        composeRule.setContent {
            KithTheme {
                TripItinerarySheet(
                    event = event,
                    currentUserId = "me",
                    onSaveStops = { savedStops = it },
                    onDismiss = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("trip_itinerary_sheet").assertIsDisplayed()
        assertTrue(composeRule.onAllNodes(hasText("Day 1")).fetchSemanticsNodes().size >= 2)
        composeRule.onNodeWithText("Coffee in Alfama").assertIsDisplayed()
        composeRule.onNodeWithTag("itinerary_time_input").performTextInput("15:00")
        composeRule.onNodeWithTag("itinerary_title_input").performTextInput("Tram 28")
        composeRule.onNodeWithTag("itinerary_location_input").performTextInput("Lisbon")
        composeRule.onNodeWithTag("itinerary_add_button").performScrollTo().assertIsEnabled().performClick()
        assertEquals(2, savedStops.size)
        assertEquals("Tram 28", savedStops.last().title)
        assertEquals("15:00", savedStops.last().timeLabel)
    }
}
