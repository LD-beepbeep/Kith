package com.example.data

import com.example.data.model.BucketListItem
import com.example.data.model.BucketPhoto
import com.example.data.model.CircleCountdown
import com.example.data.model.CircleEvent
import com.example.data.model.CirclePlace
import com.example.data.model.Club
import com.example.data.model.CountdownCategory
import com.example.data.model.EventCategory
import com.example.data.model.EventStatus
import com.example.data.model.GroupPoll
import com.example.data.model.PlaceCategory
import com.example.data.model.RsvpStatus
import com.example.ui.theme.KithIcons
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class KithPlanningRepository(private val core: KithRepository) {
    private val db get() = core.db

    fun observeEvents(circleId: String, currentUserId: String): Flow<List<CircleEvent>> = flow {
        val uid = core.requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/events"
        with(core) {
            emitAll(
                db.collection("circles").document(circleId)
                    .collection("events")
                    .whereArrayContains("memberUids", currentUserId)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(CircleEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedBy { it.eventDateEpochMs }
                    }
                    .logFirestoreErrors(path, OperationType.LIST, uid)
            )
        }
    }

    fun observePolls(circleId: String, currentUserId: String): Flow<List<GroupPoll>> = flow {
        val uid = core.requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/polls"
        with(core) {
            emitAll(
                db.collection("circles").document(circleId)
                    .collection("polls")
                    .whereArrayContains("memberUids", currentUserId)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(GroupPoll::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    }
                    .logFirestoreErrors(path, OperationType.LIST, uid)
            )
        }
    }

    fun observePlaces(circleId: String, currentUserId: String): Flow<List<CirclePlace>> = flow {
        val uid = core.requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/places"
        with(core) {
            emitAll(
                db.collection("circles").document(circleId)
                    .collection("places")
                    .whereArrayContains("memberUids", currentUserId)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(CirclePlace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    }
                    .logFirestoreErrors(path, OperationType.LIST, uid)
            )
        }
    }

    fun observeBucketList(circleId: String, currentUserId: String): Flow<List<BucketListItem>> = flow {
        val uid = core.requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/bucketList"
        with(core) {
            emitAll(
                db.collection("circles").document(circleId)
                    .collection("bucketList")
                    .whereArrayContains("memberUids", currentUserId)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(BucketListItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedWith(
                                compareBy<BucketListItem> { it.completed }
                                    .thenByDescending { it.voteUids.size }
                            )
                    }
                    .logFirestoreErrors(path, OperationType.LIST, uid)
            )
        }
    }

    fun observeBucketPhotos(circleId: String, itemId: String, currentUserId: String): Flow<List<BucketPhoto>> = flow {
        val uid = core.requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/bucketList/$itemId/photos"
        with(core) {
            emitAll(
                db.collection("circles").document(circleId)
                    .collection("bucketList").document(itemId)
                    .collection("photos")
                    .whereArrayContains("memberUids", currentUserId)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(BucketPhoto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    }
                    .logFirestoreErrors(path, OperationType.LIST, uid)
            )
        }
    }

    fun observeCountdowns(circleId: String, currentUserId: String): Flow<List<CircleCountdown>> = flow {
        val uid = core.requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/countdowns"
        with(core) {
            emitAll(
                db.collection("circles").document(circleId)
                    .collection("countdowns")
                    .whereArrayContains("memberUids", currentUserId)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(CircleCountdown::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedBy { it.targetDateEpochMs }
                    }
                    .logFirestoreErrors(path, OperationType.LIST, uid)
            )
        }
    }

    // --- Calendar Events ---

    suspend fun createEvent(
        circleId: String,
        creatorName: String,
        club: Club?,
        title: String,
        description: String,
        category: EventCategory,
        status: EventStatus,
        eventDateEpochMs: Long,
        proposedDateEpochs: List<Long>,
        locationName: String,
        latitude: Double?,
        longitude: Double?,
        checklistItems: List<String>,
        circleMemberUids: List<String>
    ): Result<Unit> {
        var path = "circles/$circleId/events"
        return try {
            val uid = core.requireUserId()
            val cleanTitle = title.trim().take(60)
            require(cleanTitle.length >= 2) { "Event title must be at least 2 characters." }
            val cleanLocation = locationName.trim().take(100)
            require(cleanLocation.isNotEmpty()) { "Location name is required." }

            val cleanProposed = proposedDateEpochs.filter { it > 0L }.distinct().sorted().take(8)
            val primaryDate = cleanProposed.firstOrNull() ?: eventDateEpochMs
            require(primaryDate > 0L) { "Please pick a date for this activity." }

            val initialVotes = if (status == EventStatus.PROPOSED && cleanProposed.isNotEmpty()) {
                cleanProposed.map { "${it}|${uid}" }.take(250)
            } else {
                emptyList()
            }

            val eventRef = db.collection("circles").document(circleId).collection("events").document()
            path = eventRef.path
            val targetMembers = ((club?.memberUids ?: circleMemberUids) + uid).distinct().take(50)

            val payload = buildMap<String, Any> {
                put("circleId", circleId)
                put("creatorId", uid)
                put("creatorName", creatorName.trim().take(50).ifBlank { "Friend" })
                club?.id?.let { put("clubId", it) }
                club?.name?.take(40)?.let { put("clubName", it) }
                put("title", cleanTitle)
                put("description", description.trim().take(400))
                put("category", category.name)
                put("status", status.name)
                put("eventDateEpochMs", primaryDate)
                put("proposedDateEpochs", cleanProposed)
                put("dateVoteEntries", initialVotes)
                put("locationName", cleanLocation)
                latitude?.let { put("latitude", it.coerceIn(-90.0, 90.0)) }
                longitude?.let { put("longitude", it.coerceIn(-180.0, 180.0)) }
                put("goingUids", listOf(uid))
                put("maybeUids", emptyList<String>())
                put("declinedUids", emptyList<String>())
                put("checklistItems", checklistItems.map { it.trim() }.filter { it.isNotBlank() }.take(30))
                put("memberUids", targetMembers)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            eventRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleDateVote(circleId: String, event: CircleEvent, optionEpochMs: Long): Result<Unit> {
        var path = "circles/$circleId/events/${event.id}"
        return try {
            val uid = core.requireUserId()
            val eventRef = db.collection("circles").document(circleId).collection("events").document(event.id)
            path = eventRef.path
            val entry = "${optionEpochMs}|${uid}"
            val updated = if (entry in event.dateVoteEntries) {
                event.dateVoteEntries.filter { it != entry }
            } else {
                (event.dateVoteEntries + entry).distinct().take(250)
            }
            eventRef.update(mapOf("dateVoteEntries" to updated, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addProposedDateOption(circleId: String, event: CircleEvent, newEpochMs: Long): Result<Unit> {
        var path = "circles/$circleId/events/${event.id}"
        return try {
            val uid = core.requireUserId()
            require(newEpochMs > 0L) { "Invalid date option." }
            val eventRef = db.collection("circles").document(circleId).collection("events").document(event.id)
            path = eventRef.path
            val baseOptions = if (event.proposedDateEpochs.isEmpty()) {
                listOf(event.eventDateEpochMs, newEpochMs)
            } else {
                event.proposedDateEpochs + newEpochMs
            }
            val updatedOptions = baseOptions.distinct().sorted().take(8)
            val updatedVotes = (event.dateVoteEntries + "${newEpochMs}|${uid}").distinct().take(250)
            eventRef.update(
                mapOf(
                    "proposedDateEpochs" to updatedOptions,
                    "dateVoteEntries" to updatedVotes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun confirmWinningDate(circleId: String, event: CircleEvent, winningEpochMs: Long): Result<Unit> {
        var path = "circles/$circleId/events/${event.id}"
        return try {
            val uid = core.requireUserId()
            check(uid == event.creatorId) { "Only the organizer can lock the final date." }
            val eventRef = db.collection("circles").document(circleId).collection("events").document(event.id)
            path = eventRef.path
            eventRef.update(
                mapOf(
                    "status" to EventStatus.CONFIRMED.name,
                    "eventDateEpochMs" to winningEpochMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncEventLocation(
        circleId: String,
        event: CircleEvent,
        locationName: String,
        latitude: Double?,
        longitude: Double?
    ): Result<Unit> {
        var path = "circles/$circleId/events/${event.id}"
        return try {
            val uid = core.requireUserId()
            check(uid == event.creatorId) { "Only the organizer can update the event location." }
            val cleanLoc = locationName.trim().take(100)
            require(cleanLoc.isNotEmpty()) { "Location name cannot be empty." }
            val eventRef = db.collection("circles").document(circleId).collection("events").document(event.id)
            path = eventRef.path
            val updates = buildMap<String, Any> {
                put("locationName", cleanLoc)
                latitude?.let { put("latitude", it.coerceIn(-90.0, 90.0)) }
                longitude?.let { put("longitude", it.coerceIn(-180.0, 180.0)) }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            eventRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRsvp(circleId: String, event: CircleEvent, status: RsvpStatus): Result<Unit> {
        var path = "circles/$circleId/events/${event.id}"
        return try {
            val uid = core.requireUserId()
            val eventRef = db.collection("circles").document(circleId).collection("events").document(event.id)
            path = eventRef.path
            val going = event.goingUids.filter { it != uid }.toMutableList()
            val maybe = event.maybeUids.filter { it != uid }.toMutableList()
            val declined = event.declinedUids.filter { it != uid }.toMutableList()
            when (status) {
                RsvpStatus.GOING -> going.add(uid)
                RsvpStatus.MAYBE -> maybe.add(uid)
                RsvpStatus.DECLINED -> declined.add(uid)
            }
            eventRef.update(
                mapOf(
                    "goingUids" to going.distinct().take(50),
                    "maybeUids" to maybe.distinct().take(50),
                    "declinedUids" to declined.distinct().take(50),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateEventChecklist(circleId: String, event: CircleEvent, newItems: List<String>): Result<Unit> {
        var path = "circles/$circleId/events/${event.id}"
        return try {
            core.requireUserId()
            val eventRef = db.collection("circles").document(circleId).collection("events").document(event.id)
            path = eventRef.path
            eventRef.update(
                mapOf(
                    "checklistItems" to newItems.map { it.trim() }.filter { it.isNotBlank() }.take(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Group Decision Polls ---

    suspend fun createPoll(
        circleId: String,
        creatorName: String,
        question: String,
        category: String,
        options: List<String>,
        allowMultiple: Boolean,
        deadlineEpochMs: Long,
        circleMemberUids: List<String>
    ): Result<Unit> {
        var path = "circles/$circleId/polls"
        return try {
            val uid = core.requireUserId()
            val cleanQ = question.trim().take(140)
            require(cleanQ.length >= 2) { "Question must be at least 2 characters." }
            val cleanOpts = options.map { it.trim().take(80) }.filter { it.isNotBlank() }.distinct().take(8)
            require(cleanOpts.size >= 2) { "Add at least 2 options." }
            require(deadlineEpochMs > System.currentTimeMillis()) { "Deadline must be in the future." }

            val ref = db.collection("circles").document(circleId).collection("polls").document()
            path = ref.path
            ref.set(
                mapOf(
                    "circleId" to circleId,
                    "creatorId" to uid,
                    "creatorName" to creatorName.trim().take(50).ifBlank { "Friend" },
                    "question" to cleanQ,
                    "category" to category.trim().ifBlank { "General" }.take(40),
                    "options" to cleanOpts,
                    "allowMultiple" to allowMultiple,
                    "deadlineEpochMs" to deadlineEpochMs,
                    "voteEntries" to emptyList<String>(),
                    "memberUids" to (circleMemberUids + uid).distinct().take(50),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePollVote(circleId: String, poll: GroupPoll, optionIndex: Int): Result<Unit> {
        var path = "circles/$circleId/polls/${poll.id}"
        return try {
            val uid = core.requireUserId()
            if (poll.isClosed()) {
                return Result.failure(IllegalStateException("Voting has closed for this poll."))
            }
            require(optionIndex in poll.options.indices) { "Invalid option." }
            val targetEntry = "$optionIndex|$uid"
            val updated = if (poll.allowMultiple) {
                if (targetEntry in poll.voteEntries) {
                    poll.voteEntries.filter { it != targetEntry }
                } else {
                    (poll.voteEntries + targetEntry).distinct().take(250)
                }
            } else {
                val withoutUser = poll.voteEntries.filterNot { it.endsWith("|$uid") }
                if (targetEntry in poll.voteEntries) withoutUser else (withoutUser + targetEntry).take(250)
            }
            val ref = db.collection("circles").document(circleId).collection("polls").document(poll.id)
            path = ref.path
            ref.update(mapOf("voteEntries" to updated, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Shared Places on Map ---

    suspend fun createPlace(
        circleId: String,
        creatorName: String,
        title: String,
        note: String,
        category: PlaceCategory,
        addressLabel: String,
        latitude: Double,
        longitude: Double,
        photoB64: String?,
        circleMemberUids: List<String>
    ): Result<Unit> {
        var path = "circles/$circleId/places"
        return try {
            val uid = core.requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.length >= 2) { "Place name must be at least 2 characters." }
            val ref = db.collection("circles").document(circleId).collection("places").document()
            path = ref.path
            val payload = buildMap<String, Any> {
                put("circleId", circleId)
                put("creatorId", uid)
                put("creatorName", creatorName.trim().take(50).ifBlank { "Friend" })
                put("title", cleanTitle)
                put("note", note.trim().take(240))
                put("category", category.name)
                put("addressLabel", addressLabel.trim().take(100))
                put("latitude", latitude.coerceIn(-90.0, 90.0))
                put("longitude", longitude.coerceIn(-180.0, 180.0))
                photoB64?.takeIf { it.isNotBlank() }?.take(280_000)?.let { put("photoB64", it) }
                put("upvotedByUids", listOf(uid))
                put("memberUids", (circleMemberUids + uid).distinct().take(50))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePlaceUpvote(circleId: String, place: CirclePlace): Result<Unit> {
        var path = "circles/$circleId/places/${place.id}"
        return try {
            val uid = core.requireUserId()
            val updated = if (uid in place.upvotedByUids) {
                place.upvotedByUids - uid
            } else {
                (place.upvotedByUids + uid).distinct().take(50)
            }
            val ref = db.collection("circles").document(circleId).collection("places").document(place.id)
            path = ref.path
            ref.update(mapOf("upvotedByUids" to updated, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Group Bucket List ---

    suspend fun createBucketItem(
        circleId: String,
        creatorName: String,
        title: String,
        description: String,
        categoryKey: String,
        circleMemberUids: List<String>
    ): Result<Unit> {
        var path = "circles/$circleId/bucketList"
        return try {
            val uid = core.requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.length >= 2) { "Bucket list title must be at least 2 characters." }
            val ref = db.collection("circles").document(circleId).collection("bucketList").document()
            path = ref.path
            ref.set(
                mapOf(
                    "circleId" to circleId,
                    "creatorId" to uid,
                    "creatorName" to creatorName.trim().take(50).ifBlank { "Friend" },
                    "title" to cleanTitle,
                    "description" to description.trim().take(280),
                    "categoryKey" to KithIcons.normalizeKey(categoryKey),
                    "voteUids" to listOf(uid),
                    "completed" to false,
                    "memberUids" to (circleMemberUids + uid).distinct().take(50),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBucketVote(circleId: String, item: BucketListItem): Result<Unit> {
        var path = "circles/$circleId/bucketList/${item.id}"
        return try {
            val uid = core.requireUserId()
            val updated = if (uid in item.voteUids) {
                item.voteUids - uid
            } else {
                (item.voteUids + uid).distinct().take(50)
            }
            val ref = db.collection("circles").document(circleId).collection("bucketList").document(item.id)
            path = ref.path
            ref.update(mapOf("voteUids" to updated, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeBucketItem(
        circleId: String,
        item: BucketListItem,
        authorName: String,
        note: String,
        photoB64: String?
    ): Result<Unit> {
        var path = "circles/$circleId/bucketList/${item.id}"
        return try {
            val uid = core.requireUserId()
            val itemRef = db.collection("circles").document(circleId).collection("bucketList").document(item.id)
            path = itemRef.path
            val batch = db.batch()
            val updates = buildMap<String, Any> {
                put("completed", true)
                put("completedAtEpochMs", System.currentTimeMillis())
                note.trim().takeIf { it.isNotBlank() }?.take(280)?.let { put("completionNote", it) }
                photoB64?.takeIf { it.isNotBlank() }?.take(280_000)?.let { put("completionPhotoB64", it) }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.update(itemRef, updates)

            if (!photoB64.isNullOrBlank() && photoB64.length >= 10) {
                val photoRef = itemRef.collection("photos").document()
                batch.set(
                    photoRef,
                    mapOf(
                        "itemId" to item.id,
                        "circleId" to circleId,
                        "authorId" to uid,
                        "authorName" to authorName.trim().take(50).ifBlank { "Friend" },
                        "caption" to note.trim().take(160).ifBlank { "Completed together" },
                        "photoB64" to photoB64.take(280_000),
                        "memberUids" to (item.memberUids + uid).distinct().take(50),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addBucketPhoto(
        circleId: String,
        item: BucketListItem,
        authorName: String,
        caption: String,
        photoB64: String
    ): Result<Unit> {
        var path = "circles/$circleId/bucketList/${item.id}/photos"
        return try {
            val uid = core.requireUserId()
            require(photoB64.length in 10..280_000) { "Photo could not be processed." }
            val ref = db.collection("circles").document(circleId)
                .collection("bucketList").document(item.id)
                .collection("photos").document()
            path = ref.path
            ref.set(
                mapOf(
                    "itemId" to item.id,
                    "circleId" to circleId,
                    "authorId" to uid,
                    "authorName" to authorName.trim().take(50).ifBlank { "Friend" },
                    "caption" to caption.trim().take(160),
                    "photoB64" to photoB64,
                    "memberUids" to (item.memberUids + uid).distinct().take(50),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Shared Countdowns ---

    suspend fun createCountdown(
        circleId: String,
        creatorName: String,
        title: String,
        category: CountdownCategory,
        targetDateEpochMs: Long,
        note: String,
        circleMemberUids: List<String>
    ): Result<Unit> {
        var path = "circles/$circleId/countdowns"
        return try {
            val uid = core.requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.length >= 2) { "Countdown title must be at least 2 characters." }
            require(targetDateEpochMs > 0L) { "Pick a valid target date." }
            val ref = db.collection("circles").document(circleId).collection("countdowns").document()
            path = ref.path
            ref.set(
                mapOf(
                    "circleId" to circleId,
                    "creatorId" to uid,
                    "creatorName" to creatorName.trim().take(50).ifBlank { "Friend" },
                    "title" to cleanTitle,
                    "category" to category.name,
                    "targetDateEpochMs" to targetDateEpochMs,
                    "note" to note.trim().take(200),
                    "memberUids" to (circleMemberUids + uid).distinct().take(50),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCountdown(circleId: String, countdownId: String): Result<Unit> {
        val path = "circles/$circleId/countdowns/$countdownId"
        return try {
            core.requireUserId()
            db.collection("circles").document(circleId).collection("countdowns").document(countdownId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
