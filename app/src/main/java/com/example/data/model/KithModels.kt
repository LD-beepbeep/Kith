package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PostMediaType(val label: String) {
    PHOTO("Photo"),
    VIDEO("Video"),
    MUSIC("Track"),
    VOICE("Voice"),
    NOTE("Note");

    companion object {
        fun fromRaw(raw: String?): PostMediaType =
            entries.firstOrNull { it.name == raw } ?: NOTE
    }
}

enum class PostCommentType {
    TEXT,
    VOICE;

    companion object {
        fun fromRaw(raw: String?): PostCommentType =
            entries.firstOrNull { it.name == raw } ?: TEXT
    }
}

enum class MomentMediaType(val label: String) {
    PHOTO("Photo"),
    VIDEO("Video"),
    NOTE("Note"),
    MUSIC("Track"),
    VOICE("Voice");

    companion object {
        fun fromRaw(raw: String?): MomentMediaType =
            entries.firstOrNull { it.name == raw } ?: NOTE
    }
}

enum class ChatThreadType {
    DM,
    GROUP;

    companion object {
        fun fromRaw(raw: String?): ChatThreadType = when (raw) {
            "DM" -> DM
            else -> GROUP
        }
    }
}

enum class ChatMessageType {
    TEXT,
    MUSIC,
    LOCATION,
    EVENT,
    PHOTO,
    VOICE,
    POLL,
    PLACE,
    MEMORY,
    FILE;

    companion object {
        fun fromRaw(raw: String?): ChatMessageType =
            entries.firstOrNull { it.name == raw } ?: TEXT
    }
}

data class SpinningTrackItem(
    val title: String,
    val artist: String,
    val url: String = "",
    val artUrl: String = ""
) {
    fun encode(): String = listOf(title, artist, url, artUrl)
        .joinToString("\u001F") { it.replace("\u001F", " ").trim() }

    companion object {
        fun decode(raw: String): SpinningTrackItem? {
            val parts = raw.split("\u001F")
            if (parts.isEmpty() || parts[0].isBlank()) return null
            return SpinningTrackItem(
                title = parts.getOrNull(0).orEmpty().trim(),
                artist = parts.getOrNull(1).orEmpty().trim(),
                url = parts.getOrNull(2).orEmpty().trim(),
                artUrl = parts.getOrNull(3).orEmpty().trim()
            )
        }
    }
}

data class CheckInHistoryEntry(
    val label: String,
    val latitude: Double,
    val longitude: Double,
    val epochMs: Long,
    val note: String = ""
) {
    fun isAuto(): Boolean = note.equals(AUTO_CHECKIN_NOTE, ignoreCase = true)

    fun displayNote(): String = when {
        isAuto() -> "Automatic check-in"
        note.equals("Checked in nearby", ignoreCase = true) -> ""
        else -> note
    }

    fun encode(): String = listOf(label, latitude.toString(), longitude.toString(), epochMs.toString(), note)
        .joinToString("\u001F") { it.replace("\u001F", " ").trim() }

    companion object {
        const val AUTO_CHECKIN_NOTE = "Auto check-in"

        fun decode(raw: String): CheckInHistoryEntry? {
            val parts = raw.split("\u001F")
            val label = parts.getOrNull(0)?.trim().orEmpty()
            val lat = parts.getOrNull(1)?.toDoubleOrNull() ?: return null
            val lng = parts.getOrNull(2)?.toDoubleOrNull() ?: return null
            val ts = parts.getOrNull(3)?.toLongOrNull() ?: 0L
            if (label.isBlank()) return null
            return CheckInHistoryEntry(
                label = label,
                latitude = lat,
                longitude = lng,
                epochMs = ts,
                note = parts.getOrNull(4).orEmpty().trim()
            )
        }
    }
}

fun formatStarRating(value: Number): String {
    val d = value.toDouble()
    val rounded = kotlin.math.round(d * 10.0) / 10.0
    return if (rounded % 1.0 == 0.0) {
        rounded.toInt().toString()
    } else {
        String.format(java.util.Locale.US, "%.1f", rounded)
    }
}

data class PlanExpense(
    val id: String,
    val payerUid: String,
    val payerName: String,
    val title: String,
    val amountCents: Long,
    val splitUids: List<String>,
    val settledUids: List<String> = emptyList()
) {
    val shareCents: Long
        get() = if (splitUids.isEmpty()) amountCents else (amountCents / splitUids.size.toLong()).coerceAtLeast(1L)

    fun encode(): String = listOf(
        id,
        payerUid,
        payerName.replace("|", " ").trim(),
        title.replace("|", " ").trim(),
        amountCents.toString(),
        splitUids.distinct().joinToString(","),
        settledUids.distinct().joinToString(",")
    ).joinToString("|")

    companion object {
        fun decode(raw: String): PlanExpense? {
            val parts = raw.split("|")
            if (parts.size < 6) return null
            val amount = parts[4].toLongOrNull() ?: return null
            val splits = parts[5].split(",").map { it.trim() }.filter { it.isNotBlank() }
            val settled = parts.getOrNull(6).orEmpty().split(",").map { it.trim() }.filter { it.isNotBlank() }
            return PlanExpense(
                id = parts[0],
                payerUid = parts[1],
                payerName = parts[2].ifBlank { "Friend" },
                title = parts[3].ifBlank { "Expense" },
                amountCents = amount.coerceAtLeast(0L),
                splitUids = splits,
                settledUids = settled
            )
        }
    }
}

data class DailySongEntry(
    val dayKey: String,
    val title: String,
    val artist: String,
    val spotifyUrl: String = "",
    val artUrl: String = "",
    val note: String = ""
) {
    fun encode(): String {
        fun clean(s: String, maxLen: Int) = s.replace("|", " ").replace("\n", " ").trim().take(maxLen)
        return listOf(
            clean(dayKey, 16),
            clean(title, 90),
            clean(artist, 70),
            clean(spotifyUrl, 240),
            clean(artUrl, 240),
            clean(note, 80)
        ).joinToString("|")
    }

    fun isForDay(targetDayKey: String): Boolean = dayKey == targetDayKey && title.isNotBlank()

    companion object {
        fun todayKey(nowMs: Long = System.currentTimeMillis()): String =
            dayKeyOffset(daysAgo = 0, nowMs = nowMs)

        fun dayKeyOffset(daysAgo: Int, nowMs: Long = System.currentTimeMillis()): String {
            val cal = java.util.Calendar.getInstance().apply {
                timeInMillis = nowMs
                add(java.util.Calendar.DAY_OF_YEAR, -daysAgo)
            }
            return "%04d-%02d-%02d".format(
                java.util.Locale.US,
                cal.get(java.util.Calendar.YEAR),
                cal.get(java.util.Calendar.MONTH) + 1,
                cal.get(java.util.Calendar.DAY_OF_MONTH)
            )
        }

        fun recentDayKeys(days: Int = 3, nowMs: Long = System.currentTimeMillis()): List<String> =
            (0 until days.coerceAtLeast(1)).map { dayKeyOffset(it, nowMs) }

        fun daySectionLabel(dayKey: String, nowMs: Long = System.currentTimeMillis()): String {
            if (dayKey == dayKeyOffset(0, nowMs)) return "Today"
            if (dayKey == dayKeyOffset(1, nowMs)) return "Yesterday"
            val parts = dayKey.split("-")
            if (parts.size == 3) {
                val year = parts[0].toIntOrNull()
                val month = parts[1].toIntOrNull()
                val day = parts[2].toIntOrNull()
                if (year != null && month != null && day != null && month in 1..12) {
                    val cal = java.util.Calendar.getInstance().apply {
                        set(java.util.Calendar.YEAR, year)
                        set(java.util.Calendar.MONTH, month - 1)
                        set(java.util.Calendar.DAY_OF_MONTH, day)
                    }
                    return java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault()).format(cal.time)
                }
            }
            return dayKey
        }

        fun mergeHistory(
            existingRaw: List<String>,
            existingLegacy: String?,
            newEntry: DailySongEntry?,
            nowMs: Long = System.currentTimeMillis(),
            maxDays: Int = 3
        ): List<String> {
            val allowedKeys = recentDayKeys(maxDays, nowMs).toSet()
            val today = dayKeyOffset(0, nowMs)
            val byDay = linkedMapOf<String, DailySongEntry>()
            (existingRaw + listOfNotNull(existingLegacy))
                .mapNotNull { decode(it) }
                .filter { it.dayKey in allowedKeys && it.title.isNotBlank() }
                .forEach { byDay.putIfAbsent(it.dayKey, it) }
            if (newEntry != null && newEntry.title.isNotBlank()) {
                byDay[newEntry.dayKey] = newEntry
            } else {
                byDay.remove(today)
            }
            return byDay.values
                .sortedByDescending { it.dayKey }
                .take(maxDays.coerceAtLeast(1))
                .map { it.encode() }
        }

        fun decode(raw: String?): DailySongEntry? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split("|")
            if (parts.size < 3) return null
            val day = parts[0].trim()
            val title = parts[1].trim()
            if (day.isBlank() || title.isBlank()) return null
            return DailySongEntry(
                dayKey = day,
                title = title,
                artist = parts.getOrNull(2).orEmpty().trim(),
                spotifyUrl = parts.getOrNull(3).orEmpty().trim(),
                artUrl = parts.getOrNull(4).orEmpty().trim(),
                note = parts.getOrNull(5).orEmpty().trim()
            )
        }
    }
}

data class SpinningSyncSnapshot(
    val spinningTracks: List<String> = emptyList(),
    val nowSpinningTitle: String? = null,
    val nowSpinningArtist: String? = null,
    val nowSpinningUrl: String? = null,
    val nowSpinningArtUrl: String? = null
) {
    val hasAny: Boolean
        get() = spinningTracks.isNotEmpty() || !nowSpinningTitle.isNullOrBlank()

    fun toFirestoreMap(): Map<String, Any> = buildMap {
        val cleanTracks = spinningTracks.mapNotNull { SpinningTrackItem.decode(it) }.take(12)
        if (cleanTracks.isNotEmpty()) {
            put("spinningTracks", cleanTracks.map { it.encode() })
            val first = cleanTracks.first()
            put("nowSpinningTitle", first.title.trim().take(100))
            if (first.artist.isNotBlank()) put("nowSpinningArtist", first.artist.trim().take(80))
            if (first.url.isNotBlank()) put("nowSpinningUrl", first.url.trim().take(300))
            if (first.artUrl.isNotBlank()) put("nowSpinningArtUrl", first.artUrl.trim().take(400))
        } else if (!nowSpinningTitle.isNullOrBlank()) {
            put("nowSpinningTitle", nowSpinningTitle.trim().take(100))
            nowSpinningArtist?.trim()?.takeIf { it.isNotBlank() }?.let { put("nowSpinningArtist", it.take(80)) }
            nowSpinningUrl?.trim()?.takeIf { it.isNotBlank() }?.let { put("nowSpinningUrl", it.take(300)) }
            nowSpinningArtUrl?.trim()?.takeIf { it.isNotBlank() }?.let { put("nowSpinningArtUrl", it.take(400)) }
            put(
                "spinningTracks",
                listOf(
                    SpinningTrackItem(
                        title = nowSpinningTitle.trim().take(100),
                        artist = nowSpinningArtist.orEmpty().trim().take(80),
                        url = nowSpinningUrl.orEmpty().trim().take(300),
                        artUrl = nowSpinningArtUrl.orEmpty().trim().take(400)
                    ).encode()
                )
            )
        }
    }

    companion object {
        fun resolve(account: UserAccount?, existingMembers: List<CircleMember>): SpinningSyncSnapshot {
            val memberBest = existingMembers
                .filter { it.parsedSpinningTracks().isNotEmpty() }
                .maxByOrNull { it.updatedAt?.toDate()?.time ?: 0L }

            val accountTracks = account?.spinningTracks.orEmpty().mapNotNull { SpinningTrackItem.decode(it) }
            val memberTracks = memberBest?.parsedSpinningTracks().orEmpty()

            val chosenTracks = when {
                memberTracks.isNotEmpty() && accountTracks.isEmpty() -> memberTracks
                accountTracks.isNotEmpty() && memberTracks.isEmpty() -> accountTracks
                memberTracks.isNotEmpty() && accountTracks.isNotEmpty() -> {
                    val memberUpdatedMs = memberBest?.updatedAt?.toDate()?.time ?: 0L
                    val accountUpdatedMs = account?.updatedAt?.toDate()?.time ?: 0L
                    if (memberUpdatedMs > accountUpdatedMs) memberTracks else accountTracks
                }
                else -> emptyList()
            }

            if (chosenTracks.isNotEmpty()) {
                val first = chosenTracks.first()
                return SpinningSyncSnapshot(
                    spinningTracks = chosenTracks.take(12).map { it.encode() },
                    nowSpinningTitle = first.title.trim().take(100),
                    nowSpinningArtist = first.artist.trim().takeIf { it.isNotBlank() }?.take(80),
                    nowSpinningUrl = first.url.trim().takeIf { it.isNotBlank() }?.take(300),
                    nowSpinningArtUrl = first.artUrl.trim().takeIf { it.isNotBlank() }?.take(400)
                )
            }

            val legacyTitle = account?.nowSpinningTitle?.trim()?.takeIf { it.isNotBlank() }
                ?: memberBest?.nowSpinningTitle?.trim()?.takeIf { it.isNotBlank() }
            return if (legacyTitle != null) {
                val useAccount = !account?.nowSpinningTitle.isNullOrBlank()
                SpinningSyncSnapshot(
                    nowSpinningTitle = legacyTitle.take(100),
                    nowSpinningArtist = (if (useAccount) account?.nowSpinningArtist else memberBest?.nowSpinningArtist)?.trim()?.takeIf { it.isNotBlank() }?.take(80),
                    nowSpinningUrl = (if (useAccount) account?.nowSpinningUrl else memberBest?.nowSpinningUrl)?.trim()?.takeIf { it.isNotBlank() }?.take(300),
                    nowSpinningArtUrl = (if (useAccount) account?.nowSpinningArtUrl else memberBest?.nowSpinningArtUrl)?.trim()?.takeIf { it.isNotBlank() }?.take(400)
                )
            } else {
                SpinningSyncSnapshot()
            }
        }
    }
}

data class PlanBringSlot(
    val id: String,
    val label: String,
    val claimedByUid: String = "",
    val claimedByName: String = ""
) {
    val isClaimed: Boolean get() = claimedByUid.isNotBlank()

    fun encode(): String {
        fun clean(s: String, maxLen: Int) = s.replace("|", " ").replace("\n", " ").trim().take(maxLen)
        return listOf(clean(id, 32), clean(label, 60), clean(claimedByUid, 64), clean(claimedByName, 40)).joinToString("|")
    }

    companion object {
        fun decode(raw: String): PlanBringSlot? {
            val parts = raw.split("|")
            if (parts.size < 2) return null
            val label = parts[1].trim()
            if (label.isBlank()) return null
            return PlanBringSlot(
                id = parts[0].trim().ifBlank { java.util.UUID.randomUUID().toString().take(8) },
                label = label,
                claimedByUid = parts.getOrNull(2).orEmpty().trim(),
                claimedByName = parts.getOrNull(3).orEmpty().trim()
            )
        }
    }
}

data class PlanCarpoolRide(
    val id: String,
    val driverUid: String,
    val driverName: String,
    val departureLabel: String,
    val totalSeats: Int,
    val riderUids: List<String> = emptyList()
) {
    fun seatsLeft(): Int = (totalSeats - riderUids.size).coerceAtLeast(0)

    fun encode(): String {
        fun clean(s: String, maxLen: Int) = s.replace("|", " ").replace(",", " ").replace("\n", " ").trim().take(maxLen)
        return listOf(
            clean(id, 32),
            clean(driverUid, 64),
            clean(driverName, 40),
            clean(departureLabel, 60),
            totalSeats.coerceIn(1, 8).toString(),
            riderUids.distinct().take(8).joinToString(",")
        ).joinToString("|")
    }

    companion object {
        fun decode(raw: String): PlanCarpoolRide? {
            val parts = raw.split("|")
            if (parts.size < 5) return null
            val driverUid = parts[1].trim()
            if (driverUid.isBlank()) return null
            val seats = parts[4].toIntOrNull()?.coerceIn(1, 8) ?: return null
            val riders = parts.getOrNull(5).orEmpty().split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct()
            return PlanCarpoolRide(
                id = parts[0].trim().ifBlank { java.util.UUID.randomUUID().toString().take(8) },
                driverUid = driverUid,
                driverName = parts[2].trim().ifBlank { "Driver" },
                departureLabel = parts[3].trim(),
                totalSeats = seats,
                riderUids = riders
            )
        }
    }
}

data class TripItineraryStop(
    val id: String,
    val dayNumber: Int,
    val timeLabel: String,
    val title: String,
    val locationLabel: String = "",
    val addedByUid: String = ""
) {
    fun encode(): String {
        fun clean(s: String, maxLen: Int) = s.replace("|", " ").replace("\n", " ").trim().take(maxLen)
        return listOf(
            clean(id, 32),
            dayNumber.coerceIn(1, 30).toString(),
            clean(timeLabel, 16),
            clean(title, 60),
            clean(locationLabel, 80),
            clean(addedByUid, 64)
        ).joinToString("|")
    }

    companion object {
        fun decode(raw: String): TripItineraryStop? {
            val parts = raw.split("|")
            if (parts.size < 4) return null
            val day = parts[1].toIntOrNull()?.coerceIn(1, 30) ?: return null
            val title = parts[3].trim()
            if (title.isBlank()) return null
            return TripItineraryStop(
                id = parts[0].trim().ifBlank { java.util.UUID.randomUUID().toString().take(8) },
                dayNumber = day,
                timeLabel = parts[2].trim(),
                title = title,
                locationLabel = parts.getOrNull(4).orEmpty().trim(),
                addedByUid = parts.getOrNull(5).orEmpty().trim()
            )
        }
    }
}

data class DebtBalance(
    val otherUid: String,
    val otherName: String,
    /** Positive means they owe you; negative means you owe them. */
    val netCents: Long
)

enum class EventCategory(val label: String, val iconKey: String) {
    DINNER("Dinner", "dinner"),
    CONCERT("Music", "concert"),
    OUTDOORS("Outdoors", "outdoors"),
    MOVIE("Film", "movie"),
    TRIP("Trip", "trip"),
    HANGOUT("Hangout", "hangout"),
    OTHER("Other", "other");

    companion object {
        fun fromRaw(raw: String?): EventCategory =
            entries.firstOrNull { it.name == raw } ?: HANGOUT
    }
}

enum class RsvpStatus {
    GOING,
    MAYBE,
    DECLINED
}

enum class EventStatus(val label: String) {
    PROPOSED("Voting"),
    CONFIRMED("Confirmed");

    companion object {
        fun fromRaw(raw: String?): EventStatus =
            entries.firstOrNull { it.name == raw } ?: CONFIRMED
    }
}

enum class PlaceCategory(val label: String, val iconKey: String) {
    FAVORITE("Saved", "favorite"),
    RESTAURANT("Food", "restaurant"),
    VENUE("Venues", "venue"),
    HOLIDAY("Trips", "holiday"),
    WISHLIST("Wishlist", "wishlist");

    companion object {
        fun fromRaw(raw: String?): PlaceCategory =
            entries.firstOrNull { it.name == raw } ?: FAVORITE
    }
}

enum class CountdownCategory(val label: String, val iconKey: String) {
    BIRTHDAY("Birthday", "birthday"),
    HOLIDAY("Holiday", "holiday"),
    FESTIVAL("Festival", "festival"),
    CONCERT("Concert", "concert"),
    TRIP("Trip", "trip"),
    MILESTONE("Milestone", "milestone");

    companion object {
        fun fromRaw(raw: String?): CountdownCategory =
            entries.firstOrNull { it.name == raw } ?: MILESTONE
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val avatarEmoji: String = "leaf",
    val avatarPhotoB64: String? = null,
    val accentHex: String = "#D9622B",
    val bio: String = "",
    val circleId: String? = null,
    val circleIds: List<String> = emptyList(),
    val interests: List<String> = emptyList(),
    val pinnedPostIds: List<String> = emptyList(),
    val musicGenres: List<String> = emptyList(),
    val topArtists: List<String> = emptyList(),
    val spotifyProfileUrl: String? = null,
    val nowSpinningTitle: String? = null,
    val nowSpinningArtist: String? = null,
    val nowSpinningUrl: String? = null,
    val nowSpinningArtUrl: String? = null,
    val spinningTracks: List<String> = emptyList(),
    val homeAddressLabel: String? = null,
    val homeLat: Double? = null,
    val homeLng: Double? = null,
    val shareHomeAddress: Boolean = false,
    val shareBattery: Boolean = false,
    val birthdayMonth: Int? = null,
    val birthdayDay: Int? = null,
    val socialLinks: List<String> = emptyList(),
    val onboardingDone: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Circle(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val coverPhotoB64: String? = null,
    val ownerId: String = "",
    val adminUids: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    val inviteCode: String = "",
    val circleType: String = "FRIENDS",
    val shareExistingInfoWithNewMembers: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isAdmin(uid: String): Boolean = uid == ownerId || uid in adminUids
    fun isOwner(uid: String): Boolean = uid == ownerId
    fun isFamily(): Boolean = circleType.equals("FAMILY", ignoreCase = true)
}

@Keep
@IgnoreExtraProperties
data class Invite(
    @DocumentId val code: String = "",
    val circleId: String = "",
    val circleName: String = "",
    val createdByUid: String = "",
    val createdByName: String = "",
    val active: Boolean = true,
    val usesCount: Long = 0L,
    val maxUses: Long = 25L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CircleMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val circleId: String = "",
    val memberUids: List<String> = emptyList(),
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val avatarEmoji: String = "leaf",
    val avatarPhotoB64: String? = null,
    val accentHex: String = "#D9622B",
    val interests: List<String> = emptyList(),
    val pinnedPostIds: List<String> = emptyList(),
    val musicGenres: List<String> = emptyList(),
    val topArtists: List<String> = emptyList(),
    val nowSpinningTitle: String? = null,
    val nowSpinningArtist: String? = null,
    val nowSpinningUrl: String? = null,
    val nowSpinningArtUrl: String? = null,
    val spinningTracks: List<String> = emptyList(),
    val dailySongEntry: String? = null,
    val dailySongHistory: List<String> = emptyList(),
    val locationLabel: String? = null,
    val locationNote: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationSharing: Boolean = false,
    val locationUpdatedAt: Timestamp? = null,
    val checkInHistory: List<String> = emptyList(),
    val freeStatusNote: String? = null,
    val freeUntilEpochMs: Long? = null,
    val batteryPercent: Int? = null,
    val batteryUpdatedAtMs: Long? = null,
    val shareBattery: Boolean = false,
    val homeAddressLabel: String? = null,
    val homeLat: Double? = null,
    val homeLng: Double? = null,
    val shareHomeAddress: Boolean = false,
    val birthdayMonth: Int? = null,
    val birthdayDay: Int? = null,
    val socialLinks: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isFreeNow(nowMs: Long = System.currentTimeMillis()): Boolean =
        (freeUntilEpochMs ?: 0L) > nowMs

    fun parsedDailySong(dayKey: String = DailySongEntry.todayKey()): DailySongEntry? =
        parsedDailySongsLastDays(days = 7, nowMs = System.currentTimeMillis())
            .firstOrNull { it.isForDay(dayKey) }
            ?: DailySongEntry.decode(dailySongEntry)?.takeIf { it.isForDay(dayKey) }

    fun parsedDailySongsLastDays(
        days: Int = 3,
        nowMs: Long = System.currentTimeMillis()
    ): List<DailySongEntry> {
        val allowed = DailySongEntry.recentDayKeys(days, nowMs).toSet()
        val byDay = linkedMapOf<String, DailySongEntry>()
        (dailySongHistory + listOfNotNull(dailySongEntry))
            .mapNotNull { DailySongEntry.decode(it) }
            .filter { it.dayKey in allowed && it.title.isNotBlank() }
            .forEach { byDay.putIfAbsent(it.dayKey, it) }
        return byDay.values.sortedByDescending { it.dayKey }.take(days.coerceAtLeast(1))
    }

    fun parsedSpinningTracks(): List<SpinningTrackItem> {
        val list = spinningTracks.mapNotNull { SpinningTrackItem.decode(it) }
        if (list.isNotEmpty()) return list
        val legacyTitle = nowSpinningTitle?.trim().orEmpty()
        return if (legacyTitle.isNotBlank()) {
            listOf(
                SpinningTrackItem(
                    title = legacyTitle,
                    artist = nowSpinningArtist.orEmpty(),
                    url = nowSpinningUrl.orEmpty(),
                    artUrl = nowSpinningArtUrl.orEmpty()
                )
            )
        } else emptyList()
    }

    fun parsedCheckInHistory(): List<CheckInHistoryEntry> =
        checkInHistory.mapNotNull { CheckInHistoryEntry.decode(it) }
            .sortedByDescending { it.epochMs }
}

@Keep
@IgnoreExtraProperties
data class MomentItem(
    @DocumentId val id: String = "",
    val circleId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorEmoji: String = "leaf",
    val mediaType: String = MomentMediaType.NOTE.name,
    val caption: String = "",
    val mediaPreviewB64: String? = null,
    val videoUrl: String? = null,
    val videoDurationMs: Long? = null,
    val audioB64: String? = null,
    val audioDurationMs: Long? = null,
    val trackTitle: String? = null,
    val trackArtist: String? = null,
    val spotifyUrl: String? = null,
    val trackId: String? = null,
    val trackArtUrl: String? = null,
    val overlayText: String? = null,
    val overlayX: Float = 0.5f,
    val overlayY: Float = 0.45f,
    val overlayScale: Float = 1f,
    val musicX: Float = 0.5f,
    val musicY: Float = 0.84f,
    val musicScale: Float = 1f,
    val locationLabel: String? = null,
    val locationX: Float = 0.5f,
    val locationY: Float = 0.22f,
    val locationScale: Float = 1f,
    val mediaZoom: Float = 1f,
    val mediaPanX: Float = 0f,
    val mediaPanY: Float = 0f,
    val pollQuestion: String? = null,
    val pollOptions: List<String> = emptyList(),
    val pollVoteEntries: List<String> = emptyList(),
    val pollX: Float = 0.5f,
    val pollY: Float = 0.56f,
    val pollScale: Float = 1f,
    val ratingPrompt: String? = null,
    val ratingEntries: List<String> = emptyList(),
    val ratingX: Float = 0.5f,
    val ratingY: Float = 0.68f,
    val ratingScale: Float = 1f,
    val viewedByUids: List<String> = emptyList(),
    val reactionEntries: List<String> = emptyList(),
    val expiresAtEpochMs: Long = 0L,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun mediaTypeEnum(): MomentMediaType = MomentMediaType.fromRaw(mediaType)
    fun isActive(nowMs: Long = System.currentTimeMillis()): Boolean =
        expiresAtEpochMs <= 0L || expiresAtEpochMs > nowMs

    fun hasPoll(): Boolean = !pollQuestion.isNullOrBlank() && pollOptions.size >= 2
    fun hasRating(): Boolean = !ratingPrompt.isNullOrBlank()

    fun pollVotersByOption(): Map<Int, List<String>> =
        pollVoteEntries.mapNotNull { entry ->
            val sep = entry.indexOf('|')
            if (sep > 0 && sep < entry.lastIndex) {
                val idx = entry.substring(0, sep).toIntOrNull()
                val uid = entry.substring(sep + 1)
                if (idx != null && idx in pollOptions.indices && uid.isNotBlank()) idx to uid else null
            } else null
        }.groupBy({ it.first }, { it.second }).mapValues { it.value.distinct() }

    fun userPollVoteIndex(uid: String): Int? =
        pollVoteEntries.firstNotNullOfOrNull { entry ->
            val sep = entry.indexOf('|')
            if (sep > 0 && sep < entry.lastIndex && entry.substring(sep + 1) == uid) {
                entry.substring(0, sep).toIntOrNull()?.takeIf { it in pollOptions.indices }
            } else null
        }

    fun totalPollVotes(): Int = pollVotersByOption().values.sumOf { it.size }

    fun ratingsByUid(): Map<String, Int> =
        ratingEntries.mapNotNull { entry ->
            val sep = entry.indexOf('|')
            if (sep > 0 && sep < entry.lastIndex) {
                val uid = entry.substring(0, sep)
                val stars = entry.substring(sep + 1).toIntOrNull()
                if (uid.isNotBlank() && stars != null && stars in 1..5) uid to stars else null
            } else null
        }.toMap()

    fun userRating(uid: String): Int? = ratingsByUid()[uid]

    fun averageRating(): Float? {
        val values = ratingsByUid().values
        return if (values.isEmpty()) null else values.average().toFloat()
    }

    fun reactionsByKey(): Map<String, List<String>> =
        reactionEntries.mapNotNull { entry ->
            val sep = entry.indexOf('|')
            if (sep > 0 && sep < entry.lastIndex) {
                entry.substring(0, sep) to entry.substring(sep + 1)
            } else null
        }.groupBy({ it.first }, { it.second }).mapValues { it.value.distinct() }

    companion object {
        fun updatePollVoteEntries(existing: List<String>, uid: String, optionIndex: Int): List<String> =
            (existing.filterNot { it.endsWith("|$uid") } + "$optionIndex|$uid").distinct().take(200)

        fun updateRatingEntries(existing: List<String>, uid: String, stars: Int): List<String> =
            (existing.filterNot { it.startsWith("$uid|") } + "$uid|${stars.coerceIn(1, 5)}").distinct().take(200)
    }
}

@Keep
@IgnoreExtraProperties
data class StoryHighlight(
    @DocumentId val id: String = "",
    val circleId: String = "",
    val ownerId: String = "",
    val name: String = "",
    val coverPhotoB64: String? = null,
    val itemCount: Long = 0L,
    val momentIds: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoryHighlightItem(
    @DocumentId val id: String = "",
    val highlightId: String = "",
    val circleId: String = "",
    val ownerId: String = "",
    val mediaType: String = MomentMediaType.NOTE.name,
    val caption: String = "",
    val mediaPreviewB64: String? = null,
    val videoUrl: String? = null,
    val videoDurationMs: Long? = null,
    val audioB64: String? = null,
    val audioDurationMs: Long? = null,
    val trackTitle: String? = null,
    val trackArtist: String? = null,
    val spotifyUrl: String? = null,
    val trackId: String? = null,
    val trackArtUrl: String? = null,
    val overlayText: String? = null,
    val overlayX: Float = 0.5f,
    val overlayY: Float = 0.30f,
    val overlayScale: Float = 1f,
    val musicX: Float = 0.5f,
    val musicY: Float = 0.78f,
    val musicScale: Float = 1f,
    val locationLabel: String? = null,
    val locationX: Float = 0.5f,
    val locationY: Float = 0.18f,
    val locationScale: Float = 1f,
    val mediaZoom: Float = 1f,
    val mediaPanX: Float = 0f,
    val mediaPanY: Float = 0f,
    val pollQuestion: String? = null,
    val pollOptions: List<String> = emptyList(),
    val pollVoteEntries: List<String> = emptyList(),
    val pollX: Float = 0.5f,
    val pollY: Float = 0.56f,
    val pollScale: Float = 1f,
    val ratingPrompt: String? = null,
    val ratingEntries: List<String> = emptyList(),
    val ratingX: Float = 0.5f,
    val ratingY: Float = 0.68f,
    val ratingScale: Float = 1f,
    val savedAtEpochMs: Long = 0L,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun mediaTypeEnum(): MomentMediaType = MomentMediaType.fromRaw(mediaType)
}

@Keep
@IgnoreExtraProperties
data class FeedPost(
    @DocumentId val id: String = "",
    val circleId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorEmoji: String = "leaf",
    val threadId: String? = null,
    val threadTitle: String? = null,
    val linkedEventId: String? = null,
    val linkedBucketId: String? = null,
    val mediaType: String = PostMediaType.NOTE.name,
    val caption: String = "",
    val mediaPreviewB64: String? = null,
    val extraPhotoPayloads: List<String> = emptyList(),
    val localVideoPath: String? = null,
    val videoUrl: String? = null,
    val videoDurationMs: Long? = null,
    val audioB64: String? = null,
    val audioDurationMs: Long? = null,
    val uploadStatus: String? = null,
    val trackTitle: String? = null,
    val trackArtist: String? = null,
    val spotifyUrl: String? = null,
    val trackId: String? = null,
    val trackArtUrl: String? = null,
    val locationLabel: String? = null,
    val mediaZoom: Float = 1f,
    val mediaPanX: Float = 0f,
    val mediaPanY: Float = 0f,
    val likedByUids: List<String> = emptyList(),
    val viewedByUids: List<String> = emptyList(),
    val reactionEntries: List<String> = emptyList(),
    val commentCount: Long = 0L,
    val expiresAtEpochMs: Long = 0L,
    val edited: Boolean = false,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun mediaTypeEnum(): PostMediaType = PostMediaType.fromRaw(mediaType)

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        expiresAtEpochMs > 0L && expiresAtEpochMs <= nowMs

    fun isVisible(nowMs: Long = System.currentTimeMillis()): Boolean = !isExpired(nowMs)

    fun allPhotoPayloads(): List<String> = buildList {
        mediaPreviewB64?.takeIf { it.isNotBlank() }?.let { add(it) }
        extraPhotoPayloads.forEach { if (it.isNotBlank()) add(it) }
    }

    fun reactionsByKey(): Map<String, List<String>> =
        reactionEntries.mapNotNull { entry ->
            val sep = entry.indexOf('|')
            if (sep > 0 && sep < entry.lastIndex) {
                entry.substring(0, sep) to entry.substring(sep + 1)
            } else null
        }.groupBy({ it.first }, { it.second }).mapValues { it.value.distinct() }

    fun hasReacted(key: String, uid: String): Boolean =
        "${key}|${uid}" in reactionEntries

    companion object {
        val EXPIRY_DAY_OPTIONS = listOf(2, 4, 6, 8, 10, 20, 30, 40, 50)
    }
}

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val circleId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorEmoji: String = "leaf",
    val text: String = "",
    val commentType: String = PostCommentType.TEXT.name,
    val audioB64: String? = null,
    val audioDurationMs: Long? = null,
    val likedByUids: List<String> = emptyList(),
    val edited: Boolean = false,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): PostCommentType = PostCommentType.fromRaw(commentType)
}

@Keep
@IgnoreExtraProperties
data class CollectionPhoto(
    @DocumentId val id: String = "",
    val circleId: String = "",
    val ownerId: String = "",
    val albumTitle: String = "",
    val caption: String = "",
    val photoB64: String = "",
    val linkedEventId: String? = null,
    val linkedPostId: String? = null,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val circleId: String = "",
    val threadType: String = ChatThreadType.GROUP.name,
    val creatorId: String? = null,
    val title: String = "",
    val description: String = "",
    val emoji: String = "coffee",
    val coverPhotoB64: String? = null,
    val pinnedMessageIds: List<String> = emptyList(),
    val readReceiptEntries: List<String> = emptyList(),
    val typingEntries: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    val includeAllMembers: Boolean = false,
    val lastMessageText: String = "",
    val lastSenderName: String = "",
    val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): ChatThreadType = ChatThreadType.fromRaw(threadType)
    fun isGroup(): Boolean = typeEnum() != ChatThreadType.DM

    fun readTimestampByUid(): Map<String, Long> =
        readReceiptEntries.mapNotNull { entry ->
            val sep = entry.indexOf('|')
            if (sep > 0 && sep < entry.lastIndex) {
                val uid = entry.substring(0, sep)
                val ts = entry.substring(sep + 1).toLongOrNull() ?: return@mapNotNull null
                uid to ts
            } else null
        }.groupBy({ it.first }, { it.second }).mapValues { it.value.maxOrNull() ?: 0L }

    fun activeTypingUids(excludeUid: String, nowMs: Long = System.currentTimeMillis()): List<String> =
        typingEntries.mapNotNull { entry ->
            val sep = entry.indexOf('|')
            if (sep > 0 && sep < entry.lastIndex) {
                val uid = entry.substring(0, sep)
                val ts = entry.substring(sep + 1).toLongOrNull() ?: return@mapNotNull null
                if (uid != excludeUid && nowMs - ts in 0L..7_000L) uid else null
            } else null
        }.distinct()
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val threadId: String = "",
    val circleId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderEmoji: String = "leaf",
    val text: String = "",
    val messageType: String = ChatMessageType.TEXT.name,
    val attachmentTitle: String? = null,
    val attachmentSubtitle: String? = null,
    val attachmentUrl: String? = null,
    val trackId: String? = null,
    val mediaPreviewB64: String? = null,
    val audioB64: String? = null,
    val audioDurationMs: Long? = null,
    val replyToMessageId: String? = null,
    val replyToSenderName: String? = null,
    val replyToSnippet: String? = null,
    val reactionEntries: List<String> = emptyList(),
    val edited: Boolean = false,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): ChatMessageType = ChatMessageType.fromRaw(messageType)

    fun reactionsByKey(): Map<String, List<String>> =
        reactionEntries.mapNotNull { entry ->
            val sep = entry.indexOf('|')
            if (sep > 0 && sep < entry.lastIndex) {
                entry.substring(0, sep) to entry.substring(sep + 1)
            } else null
        }.groupBy({ it.first }, { it.second }).mapValues { it.value.distinct() }
}

@Keep
@IgnoreExtraProperties
data class CircleEvent(
    @DocumentId val id: String = "",
    val circleId: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val threadId: String? = null,
    val threadTitle: String? = null,
    val invitedUids: List<String> = emptyList(),
    val memoryAlbumTitle: String? = null,
    val title: String = "",
    val description: String = "",
    val category: String = EventCategory.HANGOUT.name,
    val status: String = EventStatus.CONFIRMED.name,
    val eventDateEpochMs: Long = 0L,
    val proposedDateEpochs: List<Long> = emptyList(),
    val dateVoteEntries: List<String> = emptyList(),
    val locationName: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val goingUids: List<String> = emptyList(),
    val maybeUids: List<String> = emptyList(),
    val declinedUids: List<String> = emptyList(),
    val checklistItems: List<String> = emptyList(),
    val expenseEntries: List<String> = emptyList(),
    val bringEntries: List<String> = emptyList(),
    val carpoolEntries: List<String> = emptyList(),
    val itineraryEntries: List<String> = emptyList(),
    val recurrenceRule: String = "NONE",
    val wrappedUp: Boolean = false,
    val memoryNote: String? = null,
    val memoryPhotoB64: String? = null,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): EventCategory = EventCategory.fromRaw(category)
    fun statusEnum(): EventStatus = EventStatus.fromRaw(status)

    fun isPrivateToSelected(): Boolean = invitedUids.isNotEmpty()
    fun isParticipant(uid: String): Boolean =
        uid == creatorId || uid in invitedUids || uid in goingUids || uid in maybeUids
    fun canView(uid: String): Boolean = !isPrivateToSelected() || isParticipant(uid)

    fun parsedExpenses(): List<PlanExpense> =
        expenseEntries.mapNotNull { PlanExpense.decode(it) }

    fun parsedBringSlots(): List<PlanBringSlot> =
        bringEntries.mapNotNull { PlanBringSlot.decode(it) }

    fun parsedCarpoolRides(): List<PlanCarpoolRide> =
        carpoolEntries.mapNotNull { PlanCarpoolRide.decode(it) }

    fun parsedItineraryStops(): List<TripItineraryStop> =
        itineraryEntries.mapNotNull { TripItineraryStop.decode(it) }
            .sortedWith(compareBy<TripItineraryStop> { it.dayNumber }.thenBy { it.timeLabel })

    fun votesForDate(epochMs: Long): List<String> {
        val prefix = "${epochMs}|"
        return dateVoteEntries
            .filter { it.startsWith(prefix) }
            .map { it.removePrefix(prefix) }
            .distinct()
    }

    fun hasVotedForDate(epochMs: Long, uid: String): Boolean =
        "${epochMs}|${uid}" in dateVoteEntries

    fun leadingProposedDateEpochMs(): Long? =
        proposedDateEpochs.maxByOrNull { votesForDate(it).size }

    fun isDateVotingActive(): Boolean =
        statusEnum() == EventStatus.PROPOSED && proposedDateEpochs.isNotEmpty()

    fun isAudienceRestricted(): Boolean =
        !threadId.isNullOrBlank() || invitedUids.isNotEmpty()
}

@Keep
@IgnoreExtraProperties
data class GroupPoll(
    @DocumentId val id: String = "",
    val circleId: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val threadId: String? = null,
    val threadTitle: String? = null,
    val question: String = "",
    val category: String = "General",
    val options: List<String> = emptyList(),
    val allowMultiple: Boolean = false,
    val deadlineEpochMs: Long = 0L,
    val voteEntries: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isClosed(nowMs: Long = System.currentTimeMillis()): Boolean =
        deadlineEpochMs > 0L && nowMs >= deadlineEpochMs

    fun votesForOption(index: Int): List<String> {
        val prefix = "${index}|"
        return voteEntries
            .filter { it.startsWith(prefix) }
            .map { it.removePrefix(prefix) }
            .distinct()
    }

    fun hasVotedOption(index: Int, uid: String): Boolean =
        "${index}|${uid}" in voteEntries

    fun totalUniqueVoters(): Int =
        voteEntries.mapNotNull { entry ->
            val sep = entry.indexOf('|')
            if (sep > 0 && sep < entry.lastIndex) entry.substring(sep + 1) else null
        }.distinct().size

    fun winningOptionIndices(): List<Int> {
        if (options.isEmpty()) return emptyList()
        val counts = options.indices.map { idx -> idx to votesForOption(idx).size }
        val maxVotes = counts.maxOfOrNull { it.second } ?: 0
        if (maxVotes <= 0) return emptyList()
        return counts.filter { it.second == maxVotes }.map { it.first }
    }
}

@Keep
@IgnoreExtraProperties
data class CirclePlace(
    @DocumentId val id: String = "",
    val circleId: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val threadId: String? = null,
    val threadTitle: String? = null,
    val title: String = "",
    val note: String = "",
    val recommendedDish: String? = null,
    val category: String = PlaceCategory.FAVORITE.name,
    val addressLabel: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val photoB64: String? = null,
    val upvotedByUids: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): PlaceCategory = PlaceCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class BucketListItem(
    @DocumentId val id: String = "",
    val circleId: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val threadId: String? = null,
    val threadTitle: String? = null,
    val title: String = "",
    val description: String = "",
    val categoryKey: String = "spark",
    val locationName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val voteUids: List<String> = emptyList(),
    val completed: Boolean = false,
    val completedAtEpochMs: Long? = null,
    val completionNote: String? = null,
    val completionPhotoB64: String? = null,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BucketPhoto(
    @DocumentId val id: String = "",
    val itemId: String = "",
    val circleId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val caption: String = "",
    val photoB64: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CircleCountdown(
    @DocumentId val id: String = "",
    val circleId: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val threadId: String? = null,
    val threadTitle: String? = null,
    val title: String = "",
    val category: String = CountdownCategory.MILESTONE.name,
    val targetDateEpochMs: Long = 0L,
    val note: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): CountdownCategory = CountdownCategory.fromRaw(category)

    fun daysRemaining(nowMs: Long = System.currentTimeMillis()): Long {
        val diff = targetDateEpochMs - nowMs
        return if (diff <= 0L) 0L else (diff / 86_400_000L) + if (diff % 86_400_000L > 0L) 1L else 0L
    }
}
