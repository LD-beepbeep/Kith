package com.example

import com.example.data.AnnualRecapHelper
import com.example.data.KithDataExporter
import com.example.data.KithDiagnostics
import com.example.data.model.BucketListItem
import com.example.data.model.Circle
import com.example.data.model.CircleEvent
import com.example.data.model.CircleMember
import com.example.data.model.CirclePlace
import com.example.data.model.EventStatus
import com.example.data.model.FeedPost
import com.example.data.model.PlanExpense
import com.example.data.model.PostMediaType
import com.example.data.model.UserAccount
import com.example.ui.CircleSpaceData
import com.example.ui.components.computeExpenseHistory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class KithDecemberFeaturesUnitTest {

    private fun sampleSpace(): CircleSpaceData {
        val circle = Circle(id = "c1", name = "Weekend Crew", description = "Friends forever", ownerId = "u1", memberUids = listOf("u1", "u2", "u3"))
        val members = listOf(
            CircleMember(id = "u1", userId = "u1", displayName = "Lars Dehairs", handle = "@lars"),
            CircleMember(id = "u2", userId = "u2", displayName = "Maya Lin", handle = "@maya"),
            CircleMember(id = "u3", userId = "u3", displayName = "Sam Patel", handle = "@sam")
        )
        val exp1 = PlanExpense("e1", "u1", "Lars", "Pasta & drinks", 6000L, listOf("u1", "u2", "u3"), listOf("u2"))
        val exp2 = PlanExpense("e2", "u2", "Maya", "Cinema tickets", 3000L, listOf("u1", "u2"), listOf("u1"))
        val events = listOf(
            CircleEvent(
                id = "ev1",
                title = "Friday Dinner",
                locationName = "Ghent Centro",
                status = EventStatus.CONFIRMED.name,
                eventDateEpochMs = 1_760_000_000_000L,
                goingUids = listOf("u1", "u2", "u3"),
                expenseEntries = listOf(exp1.encode()),
                wrappedUp = true,
                memoryNote = "Best tiramisu"
            ),
            CircleEvent(
                id = "ev2",
                title = "Movie Night",
                locationName = "Studio Skoop",
                status = EventStatus.CONFIRMED.name,
                eventDateEpochMs = 1_765_000_000_000L,
                goingUids = listOf("u1", "u2"),
                expenseEntries = listOf(exp2.encode())
            )
        )
        val posts = listOf(
            FeedPost(
                id = "p1",
                authorId = "u1",
                authorName = "Lars",
                mediaType = PostMediaType.PHOTO.name,
                caption = "Rooftop sunset",
                mediaPreviewB64 = "aGVsbG8=",
                locationLabel = "Antwerp",
                trackTitle = "Nightcall",
                trackArtist = "Kavinsky",
                likedByUids = listOf("u2", "u3"),
                reactionEntries = listOf("laugh|u2", "heart|u3")
            ),
            FeedPost(
                id = "p2",
                authorId = "u2",
                authorName = "Maya",
                mediaType = PostMediaType.MUSIC.name,
                caption = "Roadtrip anthem",
                trackTitle = "Nightcall",
                trackArtist = "Kavinsky",
                reactionEntries = listOf("laugh|u1", "laugh|u3")
            )
        )
        val places = listOf(CirclePlace(id = "pl1", title = "Bar Noord", addressLabel = "Antwerp"))
        val bucket = listOf(BucketListItem(id = "b1", title = "Kayak trip", completed = true))
        return CircleSpaceData(
            userAccount = UserAccount(id = "u1", userId = "u1", displayName = "Lars Dehairs", handle = "@lars"),
            circle = circle,
            members = members,
            moments = emptyList(),
            posts = posts,
            collectionPhotos = emptyList(),
            threads = emptyList(),
            events = events,
            polls = emptyList(),
            places = places,
            bucketList = bucket,
            countdowns = emptyList()
        )
    }

    @Test
    fun computeExpenseHistory_tracksSettledAndSortsNewestFirst() {
        val space = sampleSpace()
        val history = computeExpenseHistory(space.events)
        assertEquals(2, history.size)
        assertEquals("Cinema tickets", history[0].expense.title)
        assertTrue(history[0].allSettled)
        assertEquals("Pasta & drinks", history[1].expense.title)
        assertFalse(history[1].allSettled)
        assertEquals(1, history[1].settledDebtorCount)
        assertEquals(2, history[1].debtorUids.size)
    }

    @Test
    fun annualRecap_computesRealStatsAndDecemberBannerWindow() {
        val cal = Calendar.getInstance(TimeZone.getDefault())
        cal.set(2026, Calendar.DECEMBER, 19, 12, 0, 0)
        assertFalse(AnnualRecapHelper.shouldShowDecemberBanner(cal.timeInMillis))
        cal.set(2026, Calendar.DECEMBER, 20, 12, 0, 0)
        assertTrue(AnnualRecapHelper.shouldShowDecemberBanner(cal.timeInMillis))

        val stats = AnnualRecapHelper.computeAnnualRecap(sampleSpace(), year = 2026)
        assertEquals(2, stats.activitiesCount)
        assertEquals(1, stats.photoCount)
        assertEquals(1, stats.completedListItems)
        assertTrue(stats.placesVisited.contains("Bar Noord"))
        assertTrue(stats.placesVisited.contains("Ghent Centro"))
        assertEquals("Nightcall", stats.topMusic.first().title)
        assertEquals(2, stats.topMusic.first().shareCount)
        assertEquals("Friday Dinner", stats.biggestEvents.first().title)
        assertTrue(AnnualRecapHelper.formatShareText(stats).contains("Nightcall"))
    }

    @Test
    fun diagnostics_boundsBufferAndRedactsEmails() {
        KithDiagnostics.clear()
        for (i in 1..65) {
            KithDiagnostics.recordEvent("Test", "Event $i")
        }
        assertEquals(50, KithDiagnostics.snapshot().size)
        KithDiagnostics.recordError("Auth", "Failed for user@example.com")
        assertEquals(1, KithDiagnostics.totalErrorCount())
        val report = KithDiagnostics.buildReport(appVersion = "1.0.0", sdkInt = 35, deviceLabel = "Pixel 9", pushEnabled = true)
        assertTrue(report.contains("Kith Diagnostics Report"))
        assertTrue(report.contains("[redacted-email]"))
        assertFalse(report.contains("user@example.com"))
    }

    @Test
    fun dataExporter_producesValidEscapedJsonWithoutRawPhotos() {
        val json = KithDataExporter.buildCircleExportJson(sampleSpace(), exportedAtMs = 1_766_000_000_000L)
        assertTrue(json.contains("\"format\": \"kith-circle-export-v1\""))
        assertTrue(json.contains("\"name\": \"Weekend Crew\""))
        assertTrue(json.contains("\"title\": \"Pasta & drinks\""))
        assertTrue(json.contains("\"trackTitle\": \"Nightcall\""))
        assertFalse(json.contains("aGVsbG8="))
    }
}
