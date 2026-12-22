package com.example.data

import com.example.data.model.CircleEvent
import com.example.data.model.CircleMember
import java.util.Calendar
import java.util.Locale

enum class EventRecurrence(val label: String, val shortLabel: String) {
    NONE("Once", ""),
    WEEKLY("Weekly", "Weekly"),
    BIWEEKLY("Biweekly", "Every 2 wks"),
    MONTHLY("Monthly", "Monthly");

    companion object {
        fun fromRaw(raw: String?): EventRecurrence =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

data class PlanDraft(
    val title: String = "",
    val description: String = "",
    val locationName: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val categoryName: String = "HANGOUT",
    val isPollMode: Boolean = false,
    val fixedDateMs: Long = 0L,
    val pollDates: List<Long> = emptyList(),
    val checklistRaw: String = "",
    val recurrenceRule: String = "NONE",
    val linkedThreadId: String? = null,
    val savedAtMs: Long = 0L
) {
    fun hasMeaningfulContent(): Boolean =
        title.isNotBlank() ||
            description.isNotBlank() ||
            locationName.isNotBlank() ||
            checklistRaw.isNotBlank() ||
            pollDates.isNotEmpty() ||
            recurrenceRule != "NONE"

    fun encode(): String {
        val parts = listOf(
            title.replace(SEP, " "),
            description.replace(SEP, " "),
            locationName.replace(SEP, " "),
            latitude?.toString().orEmpty(),
            longitude?.toString().orEmpty(),
            categoryName,
            if (isPollMode) "1" else "0",
            fixedDateMs.toString(),
            pollDates.filter { it > 0L }.joinToString(","),
            checklistRaw.replace(SEP, " "),
            EventRecurrence.fromRaw(recurrenceRule).name,
            linkedThreadId.orEmpty(),
            savedAtMs.toString()
        )
        return parts.joinToString(SEP)
    }

    companion object {
        private const val SEP = "\u001E"

        fun decode(raw: String?): PlanDraft? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split(SEP)
            if (parts.size < 13) return null
            val draft = PlanDraft(
                title = parts[0],
                description = parts[1],
                locationName = parts[2],
                latitude = parts[3].toDoubleOrNull(),
                longitude = parts[4].toDoubleOrNull(),
                categoryName = parts[5].ifBlank { "HANGOUT" },
                isPollMode = parts[6] == "1",
                fixedDateMs = parts[7].toLongOrNull() ?: 0L,
                pollDates = parts[8].split(",").mapNotNull { it.trim().toLongOrNull() }.filter { it > 0L },
                checklistRaw = parts[9],
                recurrenceRule = EventRecurrence.fromRaw(parts[10]).name,
                linkedThreadId = parts[11].takeIf { it.isNotBlank() },
                savedAtMs = parts[12].toLongOrNull() ?: 0L
            )
            return if (draft.hasMeaningfulContent()) draft else null
        }
    }
}

data class ChecklistTemplate(
    val id: String,
    val label: String,
    val iconKey: String,
    val items: List<String>,
    val defaultTitle: String = "",
    val defaultCategory: String = "HANGOUT",
    val isCustom: Boolean = false
) {
    fun encode(): String = listOf(
        id.replace(FIELD_SEP, " "),
        label.replace(FIELD_SEP, " ").take(36),
        iconKey.replace(FIELD_SEP, ""),
        items.map { it.replace(FIELD_SEP, " ").replace(ITEM_SEP, " ").trim() }.filter { it.isNotBlank() }.take(30).joinToString(ITEM_SEP),
        defaultTitle.replace(FIELD_SEP, " ").take(60),
        defaultCategory.replace(FIELD_SEP, "")
    ).joinToString(FIELD_SEP)

    companion object {
        private const val REC_SEP = "\u001D"
        private const val FIELD_SEP = "\u001E"
        private const val ITEM_SEP = "\u001F"

        fun decode(raw: String?): ChecklistTemplate? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split(FIELD_SEP)
            if (parts.size < 6) return null
            val id = parts[0].trim()
            val label = parts[1].trim()
            if (id.isBlank() || label.isBlank()) return null
            return ChecklistTemplate(
                id = id,
                label = label,
                iconKey = parts[2].ifBlank { "hangout" },
                items = parts[3].split(ITEM_SEP).map { it.trim() }.filter { it.isNotBlank() },
                defaultTitle = parts[4].ifBlank { label },
                defaultCategory = parts[5].ifBlank { "HANGOUT" },
                isCustom = true
            )
        }

        fun encodeList(list: List<ChecklistTemplate>): String =
            list.take(25).joinToString(REC_SEP) { it.encode() }

        fun decodeList(raw: String?): List<ChecklistTemplate> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(REC_SEP).mapNotNull { decode(it) }
        }
    }
}

object PlanTemplates {
    val eventChecklists: List<ChecklistTemplate> = listOf(
        ChecklistTemplate(
            id = "dinner_party",
            label = "Dinner party",
            iconKey = "supper",
            defaultTitle = "Dinner Party",
            defaultCategory = "DINNER",
            items = listOf(
                "Plan menu & check dietary needs",
                "Pick up drinks & dessert",
                "Prep table & candles",
                "Queue a relaxed playlist",
                "Bring leftovers containers"
            )
        ),
        ChecklistTemplate(
            id = "movie_night",
            label = "Movie night",
            iconKey = "film",
            defaultTitle = "Movie Night",
            defaultCategory = "MOVIE",
            items = listOf(
                "Pick 2-3 movie options to vote on",
                "Popcorn & sweet snacks",
                "Drinks & ice",
                "Extra blankets & pillows"
            )
        ),
        ChecklistTemplate(
            id = "weekend_trip",
            label = "Weekend trip",
            iconKey = "trip",
            defaultTitle = "Weekend Getaway",
            defaultCategory = "TRIP",
            items = listOf(
                "Confirm accommodation & check-in time",
                "Book transport or assign drivers",
                "Pack chargers & toiletries",
                "Bring snacks & water for the road",
                "Split deposit & fuel receipts"
            )
        ),
        ChecklistTemplate(
            id = "bbq",
            label = "BBQ",
            iconKey = "restaurant",
            defaultTitle = "Backyard BBQ",
            defaultCategory = "DINNER",
            items = listOf(
                "Charcoal / gas & lighter",
                "Mains & veggie options",
                "Drinks & ice",
                "Plates, cups & napkins",
                "Portable speaker"
            )
        ),
        ChecklistTemplate(
            id = "groceries",
            label = "Groceries",
            iconKey = "wishlist",
            defaultTitle = "Weekly Groceries",
            defaultCategory = "HANGOUT",
            items = listOf(
                "Fruit & fresh veggies",
                "Bread, eggs & dairy",
                "Pantry staples & pasta",
                "Snacks & drinks",
                "Household essentials"
            )
        ),
        ChecklistTemplate(
            id = "game_night",
            label = "Game night",
            iconKey = "games",
            defaultTitle = "Game Night",
            defaultCategory = "HANGOUT",
            items = listOf(
                "Pick 2-3 board or party games",
                "Chips, dips & drinks",
                "Extra seating or cushions",
                "Playlist queued up"
            )
        ),
        ChecklistTemplate(
            id = "beach_day",
            label = "Day trip",
            iconKey = "outdoors",
            defaultTitle = "Day Trip",
            defaultCategory = "OUTDOORS",
            items = listOf(
                "Sunscreen & sunglasses",
                "Towels & extra layer",
                "Refillable water bottles",
                "Portable battery pack",
                "Check return transit time"
            )
        )
    )

    val listIdeas: List<ChecklistTemplate> = listOf(
        ChecklistTemplate(
            id = "list_weekend_trip",
            label = "Weekend trip",
            iconKey = "trip",
            defaultTitle = "Plan a weekend road trip",
            items = listOf(
                "Pick a coastal town or cabin within 2 hours, book together, and split groceries."
            )
        ),
        ChecklistTemplate(
            id = "list_bbq",
            label = "BBQ",
            iconKey = "restaurant",
            defaultTitle = "Host a sunset BBQ",
            items = listOf(
                "Everyone brings one side or drink; grill mains and hang out outside."
            )
        ),
        ChecklistTemplate(
            id = "list_groceries",
            label = "Weekly groceries",
            iconKey = "wishlist",
            defaultTitle = "Weekly shared grocery run",
            items = listOf(
                "Basics, produce, coffee, and dinner ingredients for the week."
            )
        ),
        ChecklistTemplate(
            id = "list_game_night",
            label = "Game night",
            iconKey = "games",
            defaultTitle = "Host a board game night",
            items = listOf(
                "Bring your favorite game and a snack to share."
            )
        ),
        ChecklistTemplate(
            id = "list_sunday_dinner",
            label = "Sunday dinner",
            iconKey = "supper",
            defaultTitle = "Rotating Sunday dinner",
            items = listOf(
                "Take turns picking a recipe and hosting once a month."
            )
        )
    )
}

object RecurrenceHelper {
    const val DAY_MS = 86_400_000L

    fun dayKey(epochMs: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun nextOccurrenceAfter(baseEpochMs: Long, ruleRaw: String?, nowMs: Long): Long {
        if (baseEpochMs <= 0L) return 0L
        val rule = EventRecurrence.fromRaw(ruleRaw)
        if (rule == EventRecurrence.NONE || baseEpochMs >= nowMs) return baseEpochMs
        val cal = Calendar.getInstance().apply { timeInMillis = baseEpochMs }
        val originalDom = cal.get(Calendar.DAY_OF_MONTH)
        var guard = 0
        while (cal.timeInMillis < nowMs && guard < 240) {
            when (rule) {
                EventRecurrence.WEEKLY -> cal.add(Calendar.DAY_OF_YEAR, 7)
                EventRecurrence.BIWEEKLY -> cal.add(Calendar.DAY_OF_YEAR, 14)
                EventRecurrence.MONTHLY -> {
                    cal.set(Calendar.DAY_OF_MONTH, 1)
                    cal.add(Calendar.MONTH, 1)
                    val maxDom = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                    cal.set(Calendar.DAY_OF_MONTH, originalDom.coerceAtMost(maxDom))
                }
                EventRecurrence.NONE -> break
            }
            guard++
        }
        return cal.timeInMillis
    }

    fun occursInMonth(event: CircleEvent, year: Int, monthZeroBased: Int): Set<Int> {
        val base = event.eventDateEpochMs
        if (base <= 0L) return emptySet()
        val startCal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1, 0, 0, 0)
        }
        val endCal = Calendar.getInstance().apply {
            timeInMillis = startCal.timeInMillis
            add(Calendar.MONTH, 1)
        }
        val startMs = startCal.timeInMillis
        val endMs = endCal.timeInMillis

        val result = mutableSetOf<Int>()
        val rule = EventRecurrence.fromRaw(event.recurrenceRule)
        if (rule == EventRecurrence.NONE) {
            if (base in startMs until endMs) {
                val c = Calendar.getInstance().apply { timeInMillis = base }
                result.add(c.get(Calendar.DAY_OF_MONTH))
            }
            return result
        }

        val cal = Calendar.getInstance().apply { timeInMillis = base }
        val originalDom = cal.get(Calendar.DAY_OF_MONTH)
        var guard = 0
        while (cal.timeInMillis < endMs && guard < 240) {
            val t = cal.timeInMillis
            if (t >= startMs) {
                result.add(cal.get(Calendar.DAY_OF_MONTH))
            }
            when (rule) {
                EventRecurrence.WEEKLY -> cal.add(Calendar.DAY_OF_YEAR, 7)
                EventRecurrence.BIWEEKLY -> cal.add(Calendar.DAY_OF_YEAR, 14)
                EventRecurrence.MONTHLY -> {
                    cal.set(Calendar.DAY_OF_MONTH, 1)
                    cal.add(Calendar.MONTH, 1)
                    val maxDom = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                    cal.set(Calendar.DAY_OF_MONTH, originalDom.coerceAtMost(maxDom))
                }
                EventRecurrence.NONE -> break
            }
            guard++
        }
        return result
    }

    fun isEventOnDay(event: CircleEvent, targetYear: Int, targetMonthZeroBased: Int, targetDay: Int): Boolean {
        if (event.eventDateEpochMs in 1..Long.MAX_VALUE) {
            if (targetDay in occursInMonth(event, targetYear, targetMonthZeroBased)) return true
        }
        return event.proposedDateEpochs.any { p ->
            val c = Calendar.getInstance().apply { timeInMillis = p }
            c.get(Calendar.YEAR) == targetYear &&
                c.get(Calendar.MONTH) == targetMonthZeroBased &&
                c.get(Calendar.DAY_OF_MONTH) == targetDay
        }
    }
}

data class BirthdayCountdownItem(
    val userId: String,
    val displayName: String,
    val avatarEmoji: String,
    val avatarPhotoB64: String?,
    val accentHex: String,
    val month: Int,
    val day: Int,
    val nextDateEpochMs: Long,
    val daysRemaining: Long,
    val isToday: Boolean
) {
    fun dateLabel(): String {
        val mName = BirthdayHelper.MONTH_SHORT.getOrElse(month - 1) { "" }
        return "$mName $day"
    }
}

object BirthdayHelper {
    val MONTH_NAMES = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val MONTH_SHORT = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun maxDaysInMonth(month: Int): Int = when (month) {
        2 -> 29
        4, 6, 9, 11 -> 30
        else -> 31
    }

    fun isValidMonthDay(month: Int?, day: Int?): Boolean =
        month != null && day != null && month in 1..12 && day in 1..maxDaysInMonth(month)

    private fun resolveDayForYear(year: Int, month: Int, day: Int): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return day.coerceAtMost(cal.getActualMaximum(Calendar.DAY_OF_MONTH))
    }

    fun nextBirthdayInfo(month: Int, day: Int, nowMs: Long): Pair<Long, Long> {
        val today = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val year = today.get(Calendar.YEAR)
        val candidate = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, resolveDayForYear(year, month, day), 0, 0, 0)
        }
        if (candidate.timeInMillis < today.timeInMillis) {
            val nextYear = year + 1
            candidate.clear()
            candidate.set(nextYear, month - 1, resolveDayForYear(nextYear, month, day), 0, 0, 0)
        }
        val diffDays = Math.round((candidate.timeInMillis - today.timeInMillis).toDouble() / 86_400_000.0)
        return candidate.timeInMillis to diffDays.coerceAtLeast(0L)
    }

    fun computeUpcomingBirthdays(
        members: List<CircleMember>,
        nowMs: Long = System.currentTimeMillis()
    ): List<BirthdayCountdownItem> = members
        .filter { isValidMonthDay(it.birthdayMonth, it.birthdayDay) }
        .map { member ->
            val m = member.birthdayMonth!!
            val d = member.birthdayDay!!
            val (nextMs, days) = nextBirthdayInfo(m, d, nowMs)
            BirthdayCountdownItem(
                userId = member.userId,
                displayName = member.displayName,
                avatarEmoji = member.avatarEmoji,
                avatarPhotoB64 = member.avatarPhotoB64,
                accentHex = member.accentHex,
                month = m,
                day = d,
                nextDateEpochMs = nextMs,
                daysRemaining = days,
                isToday = days == 0L
            )
        }
        .sortedWith(compareBy<BirthdayCountdownItem> { it.daysRemaining }.thenBy { it.displayName.lowercase(Locale.ROOT) })
}
