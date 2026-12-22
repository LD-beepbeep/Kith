package com.example.data

import com.example.data.model.CircleCountdown
import com.example.data.model.CircleEvent
import com.example.data.model.CircleMember
import com.example.data.model.CountdownCategory
import com.example.data.model.EventStatus
import com.example.data.model.FeedPost
import com.example.data.model.GroupPoll
import com.example.data.model.MomentItem
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

data class UpcomingBirthday(
    val id: String,
    val title: String,
    val daysAway: Int,
    val targetEpochMs: Long,
    val memberUserId: String? = null
)

data class TodayBriefSnapshot(
    val happeningToday: List<CircleEvent> = emptyList(),
    val unansweredPolls: List<GroupPoll> = emptyList(),
    val activeProposals: List<CircleEvent> = emptyList(),
    val upcomingWeekend: List<CircleEvent> = emptyList(),
    val recentFriendSharesCount: Int = 0,
    val upcomingBirthdays: List<UpcomingBirthday> = emptyList(),
    val nextConfirmedEvent: CircleEvent? = null
) {
    val itemCount: Int
        get() = listOf(
            happeningToday.isNotEmpty(),
            unansweredPolls.isNotEmpty(),
            activeProposals.isNotEmpty(),
            upcomingWeekend.isNotEmpty(),
            recentFriendSharesCount > 0,
            upcomingBirthdays.isNotEmpty()
        ).count { it }

    val isQuietDay: Boolean get() = itemCount == 0
}

object TodayBriefHelper {
    fun build(
        events: List<CircleEvent>,
        polls: List<GroupPoll>,
        posts: List<FeedPost>,
        moments: List<MomentItem>,
        countdowns: List<CircleCountdown>,
        currentUserId: String,
        lastSeenFeedEpochMs: Long,
        nowMs: Long = System.currentTimeMillis(),
        members: List<CircleMember> = emptyList()
    ): TodayBriefSnapshot {
        val calNow = Calendar.getInstance().apply { timeInMillis = nowMs }
        val todayStart = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val todayEnd = todayStart + TimeUnit.DAYS.toMillis(1) - 1L

        val confirmedEvents = events
            .filter { it.statusEnum() == EventStatus.CONFIRMED && it.eventDateEpochMs > 0L }
            .sortedBy { it.eventDateEpochMs }

        val happeningToday = confirmedEvents.filter { it.eventDateEpochMs in todayStart..todayEnd }

        val unansweredPolls = polls.filter { poll ->
            !poll.isClosed(nowMs) && poll.voteEntries.none { it.endsWith("|$currentUserId") }
        }

        val activeProposals = events
            .filter { it.statusEnum() == EventStatus.PROPOSED }
            .sortedBy { it.eventDateEpochMs }

        // Upcoming Saturday..Sunday window (or rest of current weekend if Sat/Sun)
        val (weekendStart, weekendEnd) = computeUpcomingWeekendBounds(calNow)
        val upcomingWeekend = confirmedEvents.filter {
            it.eventDateEpochMs in weekendStart..weekendEnd && it.id !in happeningToday.map { e -> e.id }
        }

        val sinceMs = if (lastSeenFeedEpochMs > 0L) {
            maxOf(lastSeenFeedEpochMs, nowMs - TimeUnit.DAYS.toMillis(1))
        } else {
            nowMs - TimeUnit.HOURS.toMillis(12)
        }
        val friendPosts = posts.count {
            it.authorId != currentUserId && (it.createdAt?.toDate()?.time ?: 0L) > sinceMs
        }
        val friendMoments = moments.count {
            it.isActive(nowMs) && it.authorId != currentUserId && (it.createdAt?.toDate()?.time ?: 0L) > sinceMs
        }

        val memberBirthdays = BirthdayHelper.computeUpcomingBirthdays(members, nowMs)
            .filter { it.daysRemaining in 0L..14L && it.userId != currentUserId }
            .map { b ->
                UpcomingBirthday(
                    id = "member_bday_${b.userId}",
                    title = b.displayName,
                    daysAway = b.daysRemaining.toInt(),
                    targetEpochMs = b.nextDateEpochMs,
                    memberUserId = b.userId
                )
            }
        val memberNamesLower = memberBirthdays.map { it.title.lowercase(Locale.ROOT) }.toSet()
        val countdownBirthdays = countdowns
            .filter { it.categoryEnum() == CountdownCategory.BIRTHDAY && it.targetDateEpochMs > 0L }
            .mapNotNull { cd ->
                val days = daysUntil(todayStart, cd.targetDateEpochMs)
                if (days in 0..14 && cd.title.lowercase(Locale.ROOT) !in memberNamesLower) {
                    UpcomingBirthday(cd.id, cd.title, days, cd.targetDateEpochMs)
                } else null
            }
        val upcomingBirthdays = (memberBirthdays + countdownBirthdays)
            .sortedWith(compareBy<UpcomingBirthday> { it.daysAway }.thenBy { it.title.lowercase(Locale.ROOT) })

        val nextConfirmed = confirmedEvents.firstOrNull { it.eventDateEpochMs >= nowMs - TimeUnit.HOURS.toMillis(2) }

        return TodayBriefSnapshot(
            happeningToday = happeningToday,
            unansweredPolls = unansweredPolls,
            activeProposals = activeProposals,
            upcomingWeekend = upcomingWeekend,
            recentFriendSharesCount = friendPosts + friendMoments,
            upcomingBirthdays = upcomingBirthdays,
            nextConfirmedEvent = nextConfirmed
        )
    }

    private fun daysUntil(todayStartMs: Long, targetMs: Long): Int {
        val targetCal = Calendar.getInstance().apply {
            timeInMillis = targetMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return TimeUnit.MILLISECONDS.toDays(targetCal.timeInMillis - todayStartMs).toInt()
    }

    private fun computeUpcomingWeekendBounds(now: Calendar): Pair<Long, Long> {
        val dayOfWeek = now.get(Calendar.DAY_OF_WEEK)
        val start = Calendar.getInstance().apply {
            timeInMillis = now.timeInMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        when (dayOfWeek) {
            Calendar.SATURDAY -> Unit
            Calendar.SUNDAY -> start.add(Calendar.DAY_OF_YEAR, -1)
            else -> {
                val daysToSat = (Calendar.SATURDAY - dayOfWeek + 7) % 7
                start.add(Calendar.DAY_OF_YEAR, daysToSat)
            }
        }
        val end = Calendar.getInstance().apply {
            timeInMillis = start.timeInMillis
            add(Calendar.DAY_OF_YEAR, 2)
            add(Calendar.MILLISECOND, -1)
        }
        return start.timeInMillis to end.timeInMillis
    }
}
