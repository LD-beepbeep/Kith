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
    NOTE("Note"),
    MUSIC("Track"),
    VOICE("Voice");

    companion object {
        fun fromRaw(raw: String?): MomentMediaType =
            entries.firstOrNull { it.name == raw } ?: NOTE
    }
}

enum class ChatThreadType {
    CLUB, // Legacy value kept only for reading old docs — treated as GROUP everywhere in UI
    DM,
    GROUP;

    companion object {
        fun fromRaw(raw: String?): ChatThreadType = when (raw) {
            "DM" -> DM
            "GROUP", "CLUB" -> GROUP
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
    MEMORY;

    companion object {
        fun fromRaw(raw: String?): ChatMessageType =
            entries.firstOrNull { it.name == raw } ?: TEXT
    }
}

enum class EventCategory(val label: String, val iconKey: String) {
    DINNER("Dinner", "dinner"),
    CONCERT("Music", "concert"),
    OUTDOORS("Outdoors", "outdoors"),
    MOVIE("Film", "movie"),
    TRIP("Trip", "trip"),
    HANGOUT("Hangout", "hangout");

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
    val homeAddressLabel: String? = null,
    val homeLat: Double? = null,
    val homeLng: Double? = null,
    val shareHomeAddress: Boolean = false,
    val shareBattery: Boolean = false,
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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isAdmin(uid: String): Boolean = uid == ownerId || uid in adminUids
    fun isOwner(uid: String): Boolean = uid == ownerId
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
    val locationLabel: String? = null,
    val locationNote: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationSharing: Boolean = false,
    val locationUpdatedAt: Timestamp? = null,
    val freeStatusNote: String? = null,
    val freeUntilEpochMs: Long? = null,
    val batteryPercent: Int? = null,
    val batteryUpdatedAtMs: Long? = null,
    val shareBattery: Boolean = false,
    val homeAddressLabel: String? = null,
    val homeLat: Double? = null,
    val homeLng: Double? = null,
    val shareHomeAddress: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isFreeNow(nowMs: Long = System.currentTimeMillis()): Boolean =
        (freeUntilEpochMs ?: 0L) > nowMs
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
    val audioB64: String? = null,
    val audioDurationMs: Long? = null,
    val trackTitle: String? = null,
    val trackArtist: String? = null,
    val spotifyUrl: String? = null,
    val locationLabel: String? = null,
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
    val clubId: String? = null,
    val clubName: String? = null,
    val mediaType: String = PostMediaType.NOTE.name,
    val caption: String = "",
    val mediaPreviewB64: String? = null,
    val localVideoPath: String? = null,
    val videoDurationMs: Long? = null,
    val trackTitle: String? = null,
    val trackArtist: String? = null,
    val spotifyUrl: String? = null,
    val trackArtUrl: String? = null,
    val locationLabel: String? = null,
    val likedByUids: List<String> = emptyList(),
    val reactionEntries: List<String> = emptyList(),
    val commentCount: Long = 0L,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun mediaTypeEnum(): PostMediaType = PostMediaType.fromRaw(mediaType)

    fun reactionsByKey(): Map<String, List<String>> =
        reactionEntries.mapNotNull { entry ->
            val sep = entry.indexOf('|')
            if (sep > 0 && sep < entry.lastIndex) {
                entry.substring(0, sep) to entry.substring(sep + 1)
            } else null
        }.groupBy({ it.first }, { it.second }).mapValues { it.value.distinct() }

    fun hasReacted(key: String, uid: String): Boolean =
        "${key}|${uid}" in reactionEntries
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
    val memberUids: List<String> = emptyList(),
    val lastMessageText: String = "",
    val lastSenderName: String = "",
    val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun typeEnum(): ChatThreadType = ChatThreadType.fromRaw(threadType)
    fun isGroup(): Boolean = typeEnum() != ChatThreadType.DM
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
    val wrappedUp: Boolean = false,
    val memoryNote: String? = null,
    val memoryPhotoB64: String? = null,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): EventCategory = EventCategory.fromRaw(category)
    fun statusEnum(): EventStatus = EventStatus.fromRaw(status)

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
