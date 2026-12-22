package com.example

import com.example.data.BirthdayHelper
import com.example.data.EventRecurrence
import com.example.data.PlanDraft
import com.example.data.PlanTemplates
import com.example.data.RecurrenceHelper
import com.example.data.TravelTimeHelper
import com.example.data.model.CircleEvent
import com.example.data.model.CircleMember
import com.example.data.model.PlanExpense
import com.example.ui.components.computeDebtBalances
import com.example.ui.theme.KithIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class KithNewFeaturesUnitTest {

    @Test
    fun planDraft_encodeDecodeRoundTrip_preservesAllFields() {
        val original = PlanDraft(
            title = "Coastal Road Trip",
            description = "Leave early Saturday",
            locationName = "Brighton",
            latitude = 50.8225,
            longitude = -0.1372,
            categoryName = "TRIP",
            isPollMode = true,
            fixedDateMs = 1_800_000_000_000L,
            pollDates = listOf(1_800_000_000_000L, 1_800_086_400_000L),
            checklistRaw = "Book car\nBring snacks",
            recurrenceRule = EventRecurrence.MONTHLY.name,
            linkedThreadId = "thread_1",
            savedAtMs = 1_799_999_999_000L
        )
        assertTrue(original.hasMeaningfulContent())
        val decoded = PlanDraft.decode(original.encode())
        assertNotNull(decoded)
        assertEquals(original, decoded)
    }

    @Test
    fun planDraft_emptyDraft_decodesAsNull() {
        val empty = PlanDraft()
        assertFalse(empty.hasMeaningfulContent())
        assertNull(PlanDraft.decode(empty.encode()))
        assertNull(PlanDraft.decode(""))
        assertNull(PlanDraft.decode("corrupted"))
    }

    @Test
    fun recurrenceHelper_weeklyAndBiweekly_matchExpectedDaysInMonth() {
        val base = Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.MARCH, 2, 18, 0, 0)
        }.timeInMillis
        val weekly = CircleEvent(
            id = "e_weekly",
            eventDateEpochMs = base,
            recurrenceRule = EventRecurrence.WEEKLY.name
        )
        assertEquals(setOf(2, 9, 16, 23, 30), RecurrenceHelper.occursInMonth(weekly, 2026, Calendar.MARCH))
        assertTrue(RecurrenceHelper.isEventOnDay(weekly, 2026, Calendar.MARCH, 16))
        assertFalse(RecurrenceHelper.isEventOnDay(weekly, 2026, Calendar.MARCH, 17))

        val biweekly = weekly.copy(recurrenceRule = EventRecurrence.BIWEEKLY.name)
        assertEquals(setOf(2, 16, 30), RecurrenceHelper.occursInMonth(biweekly, 2026, Calendar.MARCH))
    }

    @Test
    fun recurrenceHelper_monthly_clampsMonthEndAndAdvancesPastNow() {
        val jan31 = Calendar.getInstance().apply {
            clear()
            set(2025, Calendar.JANUARY, 31, 12, 0, 0)
        }.timeInMillis
        val monthly = CircleEvent(
            id = "e_monthly",
            eventDateEpochMs = jan31,
            recurrenceRule = EventRecurrence.MONTHLY.name
        )
        // 2025 is non-leap year: Feb has 28 days, Mar returns to 31
        assertEquals(setOf(28), RecurrenceHelper.occursInMonth(monthly, 2025, Calendar.FEBRUARY))
        assertEquals(setOf(31), RecurrenceHelper.occursInMonth(monthly, 2025, Calendar.MARCH))

        val feb10 = Calendar.getInstance().apply {
            clear()
            set(2025, Calendar.FEBRUARY, 10, 12, 0, 0)
        }.timeInMillis
        val next = RecurrenceHelper.nextOccurrenceAfter(jan31, EventRecurrence.MONTHLY.name, feb10)
        assertEquals("2025-02-28", RecurrenceHelper.dayKey(next))
    }

    @Test
    fun birthdayHelper_sortsTodayUpcomingAndHandlesLeapDay() {
        val todayMs = Calendar.getInstance().apply {
            clear()
            set(2025, Calendar.FEBRUARY, 27, 9, 0, 0)
        }.timeInMillis

        val members = listOf(
            CircleMember(userId = "u_past", displayName = "Zoe", birthdayMonth = 1, birthdayDay = 10),
            CircleMember(userId = "u_leap", displayName = "Leo", birthdayMonth = 2, birthdayDay = 29),
            CircleMember(userId = "u_today", displayName = "Maya", birthdayMonth = 2, birthdayDay = 27),
            CircleMember(userId = "u_none", displayName = "Sam", birthdayMonth = null, birthdayDay = null),
            CircleMember(userId = "u_bad", displayName = "Bad", birthdayMonth = 2, birthdayDay = 31)
        )

        val upcoming = BirthdayHelper.computeUpcomingBirthdays(members, todayMs)
        assertEquals(listOf("Maya", "Leo", "Zoe"), upcoming.map { it.displayName })
        assertTrue(upcoming[0].isToday)
        assertEquals(0L, upcoming[0].daysRemaining)
        // In non-leap year 2025, Feb 29 clamps to Feb 28 (1 day after Feb 27)
        assertEquals(1L, upcoming[1].daysRemaining)
        assertFalse(upcoming[1].isToday)
        // Past birthday Jan 10 rolls to next year (2026)
        assertTrue(upcoming[2].daysRemaining > 300L)
    }

    @Test
    fun planTemplates_arePopulatedWithValidIcons() {
        assertTrue(PlanTemplates.eventChecklists.isNotEmpty())
        assertTrue(PlanTemplates.listIdeas.isNotEmpty())
        PlanTemplates.eventChecklists.forEach { t ->
            assertTrue(t.items.isNotEmpty())
            assertEquals(t.iconKey, KithIcons.normalizeKey(t.iconKey))
        }
        PlanTemplates.listIdeas.forEach { t ->
            assertTrue(t.items.isNotEmpty())
            assertEquals(t.iconKey, KithIcons.normalizeKey(t.iconKey))
        }
    }

    @Test
    fun computeDebtBalances_netsDebtsAndSkipsSettled() {
        val exp1 = PlanExpense(
            id = "x1",
            payerUid = "me",
            payerName = "Me",
            title = "Dinner",
            amountCents = 6000,
            splitUids = listOf("me", "alice", "bob"),
            settledUids = listOf("bob")
        )
        val exp2 = PlanExpense(
            id = "x2",
            payerUid = "alice",
            payerName = "Alice",
            title = "Drinks",
            amountCents = 1000,
            splitUids = listOf("me", "alice"),
            settledUids = emptyList()
        )
        val ev = CircleEvent(id = "e1", expenseEntries = listOf(exp1.encode(), exp2.encode()))
        val members = mapOf(
            "alice" to CircleMember(userId = "alice", displayName = "Alice"),
            "bob" to CircleMember(userId = "bob", displayName = "Bob")
        )
        val balances = computeDebtBalances(listOf(ev), "me", members)
        assertEquals(1, balances.size)
        assertEquals("alice", balances[0].otherUid)
        // Alice owes 2000 from Dinner, I owe 500 from Drinks => +1500 net owed to me
        assertEquals(1500L, balances[0].netCents)
    }

    @Test
    fun travelTimeHelper_computesReasonableEtasAcrossModes() {
        val km = TravelTimeHelper.distanceKm(51.5074, -0.1278, 51.5155, -0.1419)
        assertTrue(km > 1.0 && km < 2.0)
        assertTrue(TravelTimeHelper.formatEta(51.5074, -0.1278, 51.5155, -0.1419, "WALK").endsWith("walk"))
        assertTrue(TravelTimeHelper.formatEta(51.5074, -0.1278, 51.5155, -0.1419, "BIKE").endsWith("bike"))
        assertTrue(TravelTimeHelper.formatEta(51.5074, -0.1278, 51.5155, -0.1419, "DRIVE").endsWith("drive"))
        assertEquals("850 m", TravelTimeHelper.formatDistance(0.85))
        assertEquals("2.4 km", TravelTimeHelper.formatDistance(2.42))
    }

    @Test
    fun checklistTemplates_includeCorePresets_andCustomRoundTrips() {
        val labels = PlanTemplates.eventChecklists.map { it.label }
        assertTrue("Dinner party" in labels)
        assertTrue("Movie night" in labels)
        assertTrue("Weekend trip" in labels)

        val custom = listOf(
            com.example.data.ChecklistTemplate(
                id = "custom_1",
                label = "Sunday brunch",
                iconKey = "supper",
                items = listOf("Eggs", "Croissants", "Coffee"),
                defaultTitle = "Sunday Brunch",
                defaultCategory = "DINNER",
                isCustom = true
            ),
            com.example.data.ChecklistTemplate(
                id = "custom_2",
                label = "Road trip",
                iconKey = "trip",
                items = listOf("Playlist", "Snacks"),
                defaultTitle = "Road Trip",
                defaultCategory = "TRIP",
                isCustom = true
            )
        )
        val encoded = com.example.data.ChecklistTemplate.encodeList(custom)
        val decoded = com.example.data.ChecklistTemplate.decodeList(encoded)
        assertEquals(custom, decoded)
    }
}
