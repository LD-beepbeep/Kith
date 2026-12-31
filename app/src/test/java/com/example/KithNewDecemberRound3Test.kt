package com.example

import android.content.Context
import android.view.LayoutInflater
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.fragment.app.FragmentActivity
import androidx.test.core.app.ApplicationProvider
import com.example.data.SettingsPreferences
import com.example.data.TodayBriefHelper
import com.example.data.TravelTimeHelper
import com.example.data.model.ChatThread
import com.example.data.model.Circle
import com.example.data.model.CircleMember
import com.example.data.model.GroupPoll
import com.example.data.model.UserAccount
import com.example.ui.CircleSpaceData
import com.example.ui.UiState
import com.example.ui.components.SongOfTheDayIconButton
import com.example.ui.components.TieBreakerWheelDialog
import com.example.ui.components.TodayBriefCard
import com.example.ui.components.computeTargetWheelRotation
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.PollsTab
import com.example.ui.theme.KithTheme
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
class KithNewDecemberRound3Test {

    @get:Rule
    val composeRule = createComposeRule()

    private val me = CircleMember(userId = "me", circleId = "c1", displayName = "Lars", handle = "@lars")
    private val oona = CircleMember(userId = "u2", circleId = "c1", displayName = "Oona", handle = "@oona")
    private val circle = Circle(id = "c1", name = "Crew", memberUids = listOf("me", "u2"))
    private val meAccount = UserAccount(userId = "me", displayName = "Lars")

    private fun makeSpace(
        threads: List<ChatThread> = emptyList(),
        polls: List<GroupPoll> = emptyList()
    ) = CircleSpaceData(
        userAccount = meAccount,
        circle = circle,
        members = listOf(me, oona),
        moments = emptyList(),
        posts = emptyList(),
        collectionPhotos = emptyList(),
        threads = threads,
        events = emptyList(),
        polls = polls,
        places = emptyList(),
        bucketList = emptyList(),
        countdowns = emptyList()
    )

    @Test
    fun `MainActivity extends FragmentActivity for BiometricPrompt support`() {
        assertTrue(FragmentActivity::class.java.isAssignableFrom(MainActivity::class.java))
    }

    @Test
    fun `computeTargetWheelRotation aligns picked slice center under top pointer`() {
        val sliceCount = 4
        val sweep = 360f / sliceCount
        for (winner in 0 until sliceCount) {
            val target = computeTargetWheelRotation(
                currentRotation = 35f,
                sliceCount = sliceCount,
                winnerIndex = winner,
                extraTurns = 5
            )
            assertTrue(target >= 35f + 5 * 360f)
            val sliceCenter = (winner + 0.5f) * sweep
            val landedAngle = ((sliceCenter + target) % 360f + 360f) % 360f
            assertEquals(270f, landedAngle, 0.01f)
        }
    }

    @Test
    fun `buildOnMyWayMessage formats cleanly with and without ETA`() {
        assertEquals(
            "On my way to Rooftop Dinner · ETA 14 min bike",
            TravelTimeHelper.buildOnMyWayMessage("Rooftop Dinner", "14 min bike")
        )
        assertEquals(
            "On my way to Movie Night",
            TravelTimeHelper.buildOnMyWayMessage("Movie Night", null)
        )
        assertEquals(
            "On my way to Movie Night",
            TravelTimeHelper.buildOnMyWayMessage("Movie Night", "   ")
        )
    }

    @Test
    fun `SettingsPreferences persists and toggles lockedChatThreadIds locally`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SettingsPreferences(context)
        prefs.setChatLocked("thread_secret", true)
        prefs.setChatLocked("thread_dm", true)
        val afterLock = prefs.settingsFlow.first().lockedChatThreadIds
        assertTrue("thread_secret" in afterLock)
        assertTrue("thread_dm" in afterLock)

        prefs.setChatLocked("thread_secret", false)
        val afterUnlock = prefs.settingsFlow.first().lockedChatThreadIds
        assertFalse("thread_secret" in afterUnlock)
        assertTrue("thread_dm" in afterUnlock)
    }

    @Test
    fun `home plan widget inflates cleanly without cluttered free or action bars`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val root = LayoutInflater.from(context).inflate(R.layout.widget_kith_home, null, false)
        assertNotNull(root.findViewById(R.id.widget_brand))
        assertNotNull(root.findViewById(R.id.widget_countdown))
        assertNotNull(root.findViewById(R.id.widget_plan_title))
        assertNotNull(root.findViewById(R.id.widget_plan_meta))
    }

    @Test
    fun `TieBreakerWheelDialog spins and announces deterministic winner`() {
        composeRule.setContent {
            KithTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    com.example.ui.theme.LocalKithReducedMotion provides true
                ) {
                    TieBreakerWheelDialog(
                        question = "Friday food?",
                        options = listOf("Sushi", "Tacos", "Pasta"),
                        onDismiss = {},
                        randomIndexPicker = { 1 }
                    )
                }
            }
        }
        composeRule.onNodeWithTag("tie_breaker_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Sushi").assertIsDisplayed()
        composeRule.onNodeWithText("Tacos").assertIsDisplayed()
        composeRule.onNodeWithTag("tie_breaker_spin_button")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            composeRule.onAllNodes(androidx.compose.ui.test.hasTestTag("tie_breaker_winner_text"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tie_breaker_winner_text").assertExists()
        composeRule.onNodeWithText("Winner: Tacos").assertExists()
        composeRule.onNodeWithText("Spin again").assertExists()
    }

    @Test
    fun `PollsTab displays redesigned options and opens tie-breaker wheel on tied poll`() {
        val tiedPoll = GroupPoll(
            id = "p_tie",
            circleId = "c1",
            creatorId = "me",
            creatorName = "Lars",
            question = "Where to eat?",
            options = listOf("Ramen", "Pizza"),
            voteEntries = listOf("0|me", "1|u2"),
            deadlineEpochMs = System.currentTimeMillis() - 60_000L
        )
        val space = makeSpace(polls = listOf(tiedPoll))
        composeRule.setContent {
            KithTheme {
                PollsTab(
                    space = space,
                    currentUserId = "me",
                    isAdmin = true,
                    onToggleVote = { _, _ -> },
                    onEditPoll = { _, _, _ -> },
                    onDeletePoll = {},
                    onSharePollToChat = {},
                    onOpenCreatePoll = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Tie between 2 options").assertIsDisplayed()
        composeRule.onNodeWithTag("poll_option_p_tie_0").assertIsDisplayed()
        composeRule.onNodeWithTag("poll_option_p_tie_1").assertIsDisplayed()
        composeRule.onNodeWithTag("poll_break_tie_p_tie").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tie_breaker_dialog").assertIsDisplayed()
    }

    @Test
    fun `ChatsScreen hides message preview and shows lock icon for locked threads`() {
        val lockedThread = ChatThread(
            id = "t_locked",
            circleId = "c1",
            title = "Secret",
            threadType = "DM",
            memberUids = listOf("me", "u2"),
            lastMessageText = "Top secret surprise!"
        )
        val openThread = ChatThread(
            id = "t_open",
            circleId = "c1",
            title = "Weekend Crew",
            threadType = "GROUP",
            memberUids = listOf("me", "u2"),
            lastMessageText = "See you at 8"
        )
        val space = makeSpace(threads = listOf(lockedThread, openThread))
        composeRule.setContent {
            KithTheme {
                ChatsScreen(
                    space = space,
                    currentUserId = "me",
                    activeThreadId = null,
                    messagesState = UiState.Success(emptyList()),
                    weatherByKey = emptyMap(),
                    isRecordingVoice = false,
                    playingClipId = null,
                    isBusy = false,
                    lockedThreadIds = setOf("t_locked"),
                    onSelectThread = {},
                    onCloseThread = {},
                    onStartDm = {},
                    onCreateGroupChat = { _, _, _, _, _, _ -> },
                    onUpdateGroup = { _, _, _, _, _, _, _ -> },
                    onDeleteGroup = {},
                    onPrepareCoverPhoto = { _, _ -> },
                    onStartVoiceRecord = {},
                    onStopVoiceRecord = {},
                    onTogglePlayAudio = { _, _ -> },
                    onSendPhotoMessage = { _, _, _, _ -> },
                    onToggleMessageReaction = { _, _, _ -> },
                    onTogglePinMessage = { _, _ -> },
                    onEditMessage = { _, _, _ -> },
                    onDeleteMessage = { _, _ -> },
                    onOpenFriendProfile = {},
                    onOpenPlansTab = {},
                    onOpenMapTab = {},
                    onSendMessage = { _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_thread_locked_badge_t_locked", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("chat_thread_preview_t_locked", useUnmergedTree = true).assertTextContains("Locked chat")
        composeRule.onNodeWithTag("chat_thread_preview_t_open", useUnmergedTree = true).assertTextContains("See you at 8")
        assertNull(runCatching { composeRule.onNodeWithText("Top secret surprise!", useUnmergedTree = true).fetchSemanticsNode() }.getOrNull())
    }

    @Test
    fun `TodayBriefCard hosts compact SongOfTheDayIconButton in header`() {
        var opened = false
        val brief = TodayBriefHelper.build(
            events = emptyList(),
            polls = emptyList(),
            posts = emptyList(),
            moments = emptyList(),
            countdowns = emptyList(),
            currentUserId = "me",
            lastSeenFeedEpochMs = 0L,
            members = listOf(me)
        )
        composeRule.setContent {
            KithTheme {
                TodayBriefCard(
                    circleName = "Crew",
                    snapshot = brief,
                    onOpenPlans = {},
                    onScrollToPosts = {},
                    trailingHeaderAction = {
                        SongOfTheDayIconButton(
                            hasMineToday = false,
                            hasOthersToday = true,
                            songCount = 1,
                            onClick = { opened = true }
                        )
                    }
                )
            }
        }
        composeRule.onNodeWithTag("sotd_icon_accent", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("song_of_the_day_icon_button").assertIsDisplayed().performClick()
        assertTrue(opened)
    }

    @Test
    fun `songOfTheDayUsesAccent matches all four mine and others states`() {
        assertTrue(com.example.ui.components.songOfTheDayUsesAccent(hasMineToday = false, hasOthersToday = false))
        assertTrue(com.example.ui.components.songOfTheDayUsesAccent(hasMineToday = false, hasOthersToday = true))
        assertFalse(com.example.ui.components.songOfTheDayUsesAccent(hasMineToday = true, hasOthersToday = false))
        assertTrue(com.example.ui.components.songOfTheDayUsesAccent(hasMineToday = true, hasOthersToday = true))
    }

    @Test
    fun `DailySongEntry mergeHistory keeps latest 3 days dedupes same day and drops older`() {
        val nowMs = System.currentTimeMillis()
        val d0 = com.example.data.model.DailySongEntry.dayKeyOffset(0, nowMs)
        val d1 = com.example.data.model.DailySongEntry.dayKeyOffset(1, nowMs)
        val d2 = com.example.data.model.DailySongEntry.dayKeyOffset(2, nowMs)
        val d3 = com.example.data.model.DailySongEntry.dayKeyOffset(3, nowMs)

        val existing = listOf(
            com.example.data.model.DailySongEntry(d1, "Yesterday Track", "Artist B").encode(),
            com.example.data.model.DailySongEntry(d2, "Two Days Ago", "Artist C").encode(),
            com.example.data.model.DailySongEntry(d3, "Too Old", "Artist D").encode()
        )
        val merged = com.example.data.model.DailySongEntry.mergeHistory(
            existingRaw = existing,
            existingLegacy = com.example.data.model.DailySongEntry(d0, "Old Today", "Artist A").encode(),
            newEntry = com.example.data.model.DailySongEntry(d0, "New Today", "Artist Z"),
            nowMs = nowMs,
            maxDays = 3
        )
        assertEquals(3, merged.size)
        val decoded = merged.mapNotNull { com.example.data.model.DailySongEntry.decode(it) }
        assertEquals(listOf(d0, d1, d2), decoded.map { it.dayKey })
        assertEquals("New Today", decoded.first().title)

        val member = me.copy(dailySongHistory = merged)
        assertEquals(3, member.parsedDailySongsLastDays(3, nowMs).size)
        assertEquals("Today", com.example.data.model.DailySongEntry.daySectionLabel(d0, nowMs))
        assertEquals("Yesterday", com.example.data.model.DailySongEntry.daySectionLabel(d1, nowMs))

        val afterClearToday = com.example.data.model.DailySongEntry.mergeHistory(
            existingRaw = merged,
            existingLegacy = null,
            newEntry = null,
            nowMs = nowMs,
            maxDays = 3
        )
        assertEquals(listOf(d1, d2), afterClearToday.mapNotNull { com.example.data.model.DailySongEntry.decode(it)?.dayKey })
    }

    @Test
    fun `SpinningSyncSnapshot copies tracks from existing circle member when user account is empty`() {
        val track = com.example.data.model.SpinningTrackItem(
            title = "Nights",
            artist = "Frank Ocean",
            url = "https://www.deezer.com/track/42",
            artUrl = "https://cdn.example/art.jpg"
        )
        val memberWithTracks = me.copy(
            circleId = "c_old",
            spinningTracks = listOf(track.encode()),
            nowSpinningTitle = "Nights",
            nowSpinningArtist = "Frank Ocean",
            updatedAt = com.google.firebase.Timestamp(java.util.Date(5000L))
        )
        val snapshot = com.example.data.model.SpinningSyncSnapshot.resolve(
            account = meAccount.copy(spinningTracks = emptyList(), nowSpinningTitle = null),
            existingMembers = listOf(memberWithTracks)
        )
        assertTrue(snapshot.hasAny)
        assertEquals("Nights", snapshot.nowSpinningTitle)
        assertEquals("Frank Ocean", snapshot.nowSpinningArtist)
        assertEquals(1, snapshot.spinningTracks.size)

        val fields = snapshot.toFirestoreMap()
        assertEquals("Nights", fields["nowSpinningTitle"])
        assertEquals(listOf(track.encode()), fields["spinningTracks"])
    }

    @Test
    fun `EventCard shows On my way button visibly without horizontal scrolling on confirmed plans`() {
        var pinged = false
        val confirmedEvent = com.example.data.model.CircleEvent(
            id = "ev_confirm",
            circleId = "c1",
            creatorId = "me",
            creatorName = "Lars",
            title = "Dinner at Mario's",
            locationName = "Downtown",
            status = com.example.data.model.EventStatus.CONFIRMED.name,
            eventDateEpochMs = System.currentTimeMillis() + 3_600_000L,
            goingUids = listOf("me", "u2"),
            latitude = 51.05,
            longitude = 3.72
        )
        composeRule.setContent {
            KithTheme {
                com.example.ui.screens.EventCard(
                    event = confirmedEvent,
                    members = listOf(me, oona),
                    currentUserId = "me",
                    canManage = true,
                    forecast = null,
                    myCoords = 51.04 to 3.71,
                    defaultTravelMode = "BIKE",
                    onToggleDateVote = {},
                    onSuggestDate = {},
                    onConfirmDate = {},
                    onSyncEventGps = {},
                    onSyncMyPinHere = {},
                    onOpenOnCircleMap = {},
                    onShareToChat = {},
                    onRsvp = {},
                    onOpenChecklist = {},
                    onEdit = {},
                    onDelete = {},
                    onWrapUpMemory = {},
                    onSaveAsTemplate = {},
                    onDuplicate = {},
                    onUpdateExpenses = { _, _ -> },
                    onSendExpenseReminder = { _, _, _, _ -> },
                    onSendOnMyWayPing = { pinged = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("event_on_my_way_button_ev_confirm")
            .assertIsDisplayed()
            .performClick()
        assertTrue(pinged)
    }

    @Test
    fun `BusyTracker always resets isBusy on success exception overlap and forceReset`() = runBlocking {
        val tracker = com.example.ui.BusyTracker()
        assertFalse(tracker.isBusy.value)

        // Normal completion resets to false
        tracker.run {
            assertTrue(tracker.isBusy.value)
        }
        assertFalse(tracker.isBusy.value)

        // Exception still resets to false
        var threw = false
        try {
            tracker.run {
                assertTrue(tracker.isBusy.value)
                error("boom")
            }
        } catch (_: IllegalStateException) {
            threw = true
        }
        assertTrue(threw)
        assertFalse(tracker.isBusy.value)

        // Overlapping operations keep isBusy true until both finish
        val first = kotlinx.coroutines.CompletableDeferred<Unit>()
        val second = kotlinx.coroutines.CompletableDeferred<Unit>()
        val j1 = async(kotlinx.coroutines.Dispatchers.Default) {
            tracker.run { first.await() }
        }
        val j2 = async(kotlinx.coroutines.Dispatchers.Default) {
            tracker.run { second.await() }
        }
        composeRule.waitUntil(2_000L) { tracker.isBusy.value }
        first.complete(Unit)
        j1.await()
        assertTrue(tracker.isBusy.value)
        second.complete(Unit)
        j2.await()
        assertFalse(tracker.isBusy.value)

        // Quiet calls never toggle isBusy
        tracker.run(quiet = true) {
            assertFalse(tracker.isBusy.value)
        }
        assertFalse(tracker.isBusy.value)
    }

    @Test
    fun `ChatsScreen thread header moves actions into three-dots overflow menu`() {
        val groupThread = ChatThread(
            id = "t_grp",
            circleId = "c1",
            title = "Sunday Crew Chat",
            threadType = "GROUP",
            memberUids = listOf("me", "u2")
        )
        val space = makeSpace(threads = listOf(groupThread))
        composeRule.setContent {
            KithTheme {
                ChatsScreen(
                    space = space,
                    currentUserId = "me",
                    activeThreadId = "t_grp",
                    messagesState = UiState.Success(emptyList()),
                    weatherByKey = emptyMap(),
                    isRecordingVoice = false,
                    playingClipId = null,
                    isBusy = false,
                    lockedThreadIds = emptySet(),
                    onSelectThread = {},
                    onCloseThread = {},
                    onStartDm = {},
                    onCreateGroupChat = { _, _, _, _, _, _ -> },
                    onUpdateGroup = { _, _, _, _, _, _, _ -> },
                    onDeleteGroup = {},
                    onPrepareCoverPhoto = { _, _ -> },
                    onStartVoiceRecord = {},
                    onStopVoiceRecord = {},
                    onTogglePlayAudio = { _, _ -> },
                    onSendPhotoMessage = { _, _, _, _ -> },
                    onToggleMessageReaction = { _, _, _ -> },
                    onTogglePinMessage = { _, _ -> },
                    onEditMessage = { _, _, _ -> },
                    onDeleteMessage = { _, _ -> },
                    onOpenFriendProfile = {},
                    onOpenPlansTab = {},
                    onOpenMapTab = {},
                    onSendMessage = { _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sunday Crew Chat").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_header_more_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chat_search_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_shared_media_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_lock_toggle_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_space_button").assertIsDisplayed()
    }

    @Test
    fun `EventCard renders weather badge and RSVP buttons with full text`() {
        val confirmedEvent = com.example.data.model.CircleEvent(
            id = "ev_weather",
            circleId = "c1",
            creatorId = "me",
            creatorName = "Lars",
            title = "Dinner night",
            locationName = "Wurmendries 12, Zottegem",
            status = com.example.data.model.EventStatus.CONFIRMED.name,
            eventDateEpochMs = System.currentTimeMillis() + 3_600_000L,
            goingUids = listOf("me", "u2"),
            maybeUids = listOf()
        )
        val forecast = com.example.data.WeatherForecast(
            temperatureC = 9,
            condition = "Drizzle",
            precipitationProb = 40,
            isRainy = true,
            isCloudy = true,
            isClear = false,
            badgeText = "9°C · Drizzle",
            outdoorHint = "Bring a light jacket"
        )
        composeRule.setContent {
            KithTheme {
                com.example.ui.screens.EventCard(
                    event = confirmedEvent,
                    members = listOf(me, oona),
                    currentUserId = "me",
                    canManage = true,
                    forecast = forecast,
                    myCoords = null,
                    defaultTravelMode = "BIKE",
                    onToggleDateVote = {},
                    onSuggestDate = {},
                    onConfirmDate = {},
                    onSyncEventGps = {},
                    onSyncMyPinHere = {},
                    onOpenOnCircleMap = {},
                    onShareToChat = {},
                    onRsvp = {},
                    onOpenChecklist = {},
                    onEdit = {},
                    onDelete = {},
                    onWrapUpMemory = {},
                    onSaveAsTemplate = {},
                    onDuplicate = {},
                    onUpdateExpenses = { _, _ -> },
                    onSendExpenseReminder = { _, _, _, _ -> },
                    onSendOnMyWayPing = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText(forecast.badgeText).assertIsDisplayed()
        composeRule.onNodeWithText("Wurmendries 12, Zottegem").assertIsDisplayed()
        composeRule.onNodeWithTag("event_rsvp_going_ev_weather").assertIsDisplayed()
        composeRule.onNodeWithTag("event_rsvp_maybe_ev_weather").assertIsDisplayed()
        composeRule.onNodeWithTag("event_rsvp_declined_ev_weather").assertIsDisplayed()
        composeRule.onNodeWithText("Going (2)").assertIsDisplayed()
        composeRule.onNodeWithText("Maybe (0)").assertIsDisplayed()
        composeRule.onNodeWithText("Can't").assertIsDisplayed()
    }

    @Test
    fun `proposed EventCard renders full Suggest date and Lock top date buttons and handles taps`() {
        val epoch1 = System.currentTimeMillis() + 86_400_000L
        val epoch2 = epoch1 + 172_800_000L
        var votedEpoch: Long? = null
        var suggested = false
        var confirmedEpoch: Long? = null
        val proposedEvent = com.example.data.model.CircleEvent(
            id = "ev_poll",
            circleId = "c1",
            creatorId = "me",
            creatorName = "Lars",
            title = "Dinner vote",
            locationName = "Wurmendries 10, Zottegem",
            status = com.example.data.model.EventStatus.PROPOSED.name,
            eventDateEpochMs = epoch1,
            proposedDateEpochs = listOf(epoch1, epoch2),
            dateVoteEntries = listOf("${epoch1}|me", "${epoch2}|me"),
            goingUids = listOf("me")
        )
        composeRule.setContent {
            KithTheme {
                com.example.ui.screens.EventCard(
                    event = proposedEvent,
                    members = listOf(me, oona),
                    currentUserId = "me",
                    canManage = true,
                    forecast = null,
                    myCoords = null,
                    defaultTravelMode = "WALK",
                    onToggleDateVote = { votedEpoch = it },
                    onSuggestDate = { suggested = true },
                    onConfirmDate = { confirmedEpoch = it },
                    onSyncEventGps = {},
                    onSyncMyPinHere = {},
                    onOpenOnCircleMap = {},
                    onShareToChat = {},
                    onRsvp = {},
                    onOpenChecklist = {},
                    onEdit = {},
                    onDelete = {},
                    onWrapUpMemory = {},
                    onSaveAsTemplate = {},
                    onDuplicate = {},
                    onUpdateExpenses = { _, _ -> },
                    onSendExpenseReminder = { _, _, _, _ -> },
                    onSendOnMyWayPing = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Vote on best date").assertIsDisplayed()
        composeRule.onNodeWithTag("date_vote_option_$epoch2").assertIsDisplayed().performClick()
        assertEquals(epoch2, votedEpoch)

        composeRule.onNodeWithTag("suggest_date_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Suggest date", useUnmergedTree = true).assertIsDisplayed()
        assertTrue(suggested)

        composeRule.onNodeWithTag("lock_winning_date_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Lock top date", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(epoch1, confirmedEpoch)
    }

    @Test
    fun `HighlightViewerDialog displays cleanly with reduced motion enabled`() {
        val highlight = com.example.data.model.StoryHighlight(
            id = "hl_1",
            ownerId = "me",
            name = "Summer"
        )
        val item = com.example.data.model.StoryHighlightItem(
            id = "hli_1",
            highlightId = "hl_1",
            mediaType = "NOTE",
            caption = "Beach day"
        )
        composeRule.setContent {
            KithTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    com.example.ui.theme.LocalKithReducedMotion provides true
                ) {
                    com.example.ui.components.HighlightViewerDialog(
                        highlight = highlight,
                        items = listOf(item),
                        isLoading = false,
                        canEdit = false,
                        onEdit = {},
                        onDismiss = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Summer").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodes(androidx.compose.ui.test.hasText("Beach day"))
                .fetchSemanticsNodes().isNotEmpty()
        )
    }

    @Test
    fun `Circle defaults shareExistingInfoWithNewMembers to true`() {
        val defaultCircle = Circle(id = "c_def", name = "Porch")
        assertTrue(defaultCircle.shareExistingInfoWithNewMembers)
    }

    @Test
    fun `SettingsSheet shows Share existing circle info toggle defaulting on next to invite code for admins`() {
        var toggledValue: Boolean? = null
        var synced = false
        val adminCircle = Circle(
            id = "c1",
            name = "Crew",
            ownerId = "me",
            adminUids = listOf("me"),
            memberUids = listOf("me", "u2"),
            inviteCode = "KITH-1234",
            shareExistingInfoWithNewMembers = true
        )
        val space = makeSpace().copy(circle = adminCircle)
        composeRule.setContent {
            KithTheme {
                com.example.ui.screens.SettingsSheet(
                    space = space,
                    currentUserId = "me",
                    settings = com.example.data.KithUserSettings(),
                    isBusy = false,
                    onSetThemeId = {},
                    onSetNavBarStyle = {},
                    onSetShareBattery = {},
                    onSetDefaultGhostLocation = {},
                    onSetShowCalendarBusy = {},
                    onSetShowPersonalCalendar = {},
                    onSetShareNowSpinning = {},
                    onSetMediaDataSaver = {},
                    onSetNotificationToggle = { _, _ -> },
                    onSaveHomeSettings = { _, _, _, _ -> },
                    onPrepareCoverPhoto = { _, _ -> },
                    onUpdateCircleIdentity = { _, _, _ -> },
                    onToggleCircleAdmin = { _, _ -> },
                    onRemoveCircleMember = {},
                    onGenerateInviteCode = {},
                    onSetShareExistingInfo = { toggledValue = it },
                    onSyncExistingInfoNow = { synced = true },
                    onDeleteCircle = {},
                    onOpenFriendProfile = {},
                    onOpenCircleManager = {},
                    onSignOut = {},
                    onDismiss = {},
                    initialExpandCircle = true
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("share_existing_info_switch").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(false, toggledValue)
        composeRule.onNodeWithTag("sync_existing_info_button").performScrollTo().assertIsDisplayed().performClick()
        assertTrue(synced)
    }
}
