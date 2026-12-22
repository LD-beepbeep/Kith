package com.example

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.example.data.TodayBriefSnapshot
import com.example.data.UpcomingBirthday
import com.example.data.model.Circle
import com.example.data.model.CircleEvent
import com.example.data.model.CircleMember
import com.example.data.model.EventStatus
import com.example.data.model.GroupPoll
import com.example.data.model.UserAccount
import com.example.ui.CircleSpaceData
import com.example.ui.auth.OnboardingScreen
import com.example.ui.components.TodayBriefCard
import com.example.ui.theme.KithTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class KithUpgradeUiScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun saveScreenshot(name: String) {
        runCatching {
            val bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()
            val dir = File("build/outputs/screenshots").apply { mkdirs() }
            val outFile = File(dir, "$name.png")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
            }
        }
    }

    @Test
    fun todayBriefCard_rendersPopulatedAndCollapsesCleanly() {
        val now = System.currentTimeMillis()
        val snapshot = TodayBriefSnapshot(
            happeningToday = listOf(
                CircleEvent(id = "e1", title = "Rooftop Concert", status = EventStatus.CONFIRMED.name, eventDateEpochMs = now)
            ),
            unansweredPolls = listOf(
                GroupPoll(id = "p1", question = "Friday dinner?", options = listOf("Ramen", "Tacos"))
            ),
            activeProposals = listOf(
                CircleEvent(id = "e2", title = "Weekend cabin", status = EventStatus.PROPOSED.name)
            ),
            upcomingWeekend = listOf(
                CircleEvent(id = "e3", title = "Brunch", status = EventStatus.CONFIRMED.name, eventDateEpochMs = now + 86_400_000L * 2)
            ),
            recentFriendSharesCount = 3,
            upcomingBirthdays = listOf(
                UpcomingBirthday(id = "b1", title = "Maya's Birthday", daysAway = 4, targetEpochMs = now + 86_400_000L * 4)
            )
        )

        var lastSection: String? = null
        composeRule.setContent {
            KithTheme {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(16.dp)
                ) {
                    TodayBriefCard(
                        circleName = "Sunday Crew",
                        snapshot = snapshot,
                        onOpenPlans = { lastSection = it },
                        onScrollToPosts = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("today_brief_card").assertIsDisplayed()
        composeRule.onNodeWithTag("brief_row_today").assertIsDisplayed()
        composeRule.onNodeWithTag("brief_row_polls").assertIsDisplayed()
        composeRule.onNodeWithTag("brief_row_birthdays").assertIsDisplayed()
        saveScreenshot("today_brief_populated")

        composeRule.onNodeWithTag("brief_row_polls").performClick()
        assertTrue("Expected POLLS callback, got $lastSection", lastSection == "POLLS")

        composeRule.onNodeWithTag("today_brief_toggle").performClick()
        composeRule.onNodeWithTag("brief_row_today").assertDoesNotExist()
        saveScreenshot("today_brief_collapsed")
    }

    @Test
    fun todayBriefCard_showsQuietDayState() {
        composeRule.setContent {
            KithTheme {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(16.dp)
                ) {
                    TodayBriefCard(
                        circleName = "Family",
                        snapshot = TodayBriefSnapshot(),
                        onOpenPlans = {},
                        onScrollToPosts = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("today_brief_quiet_text").assertIsDisplayed()
        saveScreenshot("today_brief_quiet")
    }

    @Test
    fun onboarding_showsKeepExistingInfo_andAdvancesThroughAllPermissionSteps() {
        val me = CircleMember(id = "u1", userId = "u1", displayName = "Lars", handle = "@lars")
        val space = CircleSpaceData(
            userAccount = UserAccount(userId = "u1", displayName = "Lars", onboardingDone = true, circleIds = listOf("c1", "c2")),
            circle = Circle(id = "c2", name = "Travel Crew", ownerId = "u1", memberUids = listOf("u1")),
            members = listOf(me),
            moments = emptyList(),
            posts = emptyList(),
            collectionPhotos = emptyList(),
            threads = emptyList(),
            events = emptyList(),
            polls = emptyList(),
            places = emptyList(),
            bucketList = emptyList(),
            countdowns = emptyList()
        )

        composeRule.setContent {
            KithTheme {
                OnboardingScreen(
                    space = space,
                    initialShareBattery = false,
                    initialShowCalendarBusy = false,
                    hasExistingCircle = true,
                    onSaveProfileBasics = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onToggleCalendarBusy = {},
                    onFinish = {}
                )
            }
        }

        composeRule.onNodeWithTag("onboarding_keep_existing_button").assertIsDisplayed()
        saveScreenshot("onboarding_step1_keep_existing")

        // Step 0 -> 1 -> 2 -> 3 -> 4 (Calendar) -> 5 (Microphone)
        repeat(4) {
            composeRule.onNodeWithTag("onboarding_continue_button").performClick()
        }
        composeRule.onNodeWithTag("onboarding_calendar_button").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_calendar_skip").assertIsDisplayed()
        saveScreenshot("onboarding_step5_calendar")

        composeRule.onNodeWithTag("onboarding_calendar_skip").performClick()
        composeRule.onNodeWithTag("onboarding_mic_button").assertIsDisplayed()
        composeRule.onNodeWithText("Enter Travel Crew").assertIsDisplayed()
        saveScreenshot("onboarding_step6_microphone")
    }
}
