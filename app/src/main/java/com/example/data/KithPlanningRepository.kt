package com.example.data

import com.example.data.model.BucketListItem
import com.example.data.model.BucketPhoto
import com.example.data.model.ChatThread
import com.example.data.model.CircleCountdown
import com.example.data.model.CircleEvent
import com.example.data.model.CirclePlace
import com.example.data.model.CountdownCategory
import com.example.data.model.EventCategory
import com.example.data.model.EventStatus
import com.example.data.model.GroupPoll
import com.example.data.model.PlaceCategory
import com.example.data.model.PlanBringSlot
import com.example.data.model.PlanCarpoolRide
import com.example.data.model.PlanExpense
import com.example.data.model.RsvpStatus
import com.example.data.model.TripItineraryStop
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

    fun observeEvents(circleId: String, currentUserId: String, limitCount: Long = 60L): Flow<List<CircleEvent>> = flow {
        val uid = core.requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/events"
        with(core) {
            emitAll(
                db.collection("circles").document(circleId)
                    .collection("events")
                    .whereArrayContains("memberUids", currentUserId)
                    .limit(limitCount.coerceIn(20L, 250L))
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(CircleEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedBy { it.eventDateEpochMs }
                    }
                    .logFirestoreErrors(path, OperationType.LIST, uid)
            )
        }
    }

    fun observePolls(circleId: String, currentUserId: String, limitCount: Long = 40L): Flow<List<GroupPoll>> = flow {
        val uid = core.requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/polls"
        with(core) {
            emitAll(
                db.collection("circles").document(circleId)
                    .collection("polls")
                    .whereArrayContains("memberUids", currentUserId)
                    .limit(limitCount.coerceIn(15L, 120L))
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(GroupPoll::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    }
                    .logFirestoreErrors(path, OperationType.LIST, uid)
            )
        }
    }

    fun observePlaces(circleId: String, currentUserId: String, limitCount: Long = 80L): Flow<List<CirclePlace>> = flow {
        val uid = core.requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/places"
        with(core) {
            emitAll(
                db.collection("circles").document(circleId)
                    .collection("places")
                    .whereArrayContains("memberUids", currentUserId)
                    .limit(limitCount.coerceIn(20L, 200L))
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(CirclePlace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    }
                    .logFirestoreErrors(path, OperationType.LIST, uid)
            )
        }
    }

    fun observeBucketList(circleId: String, currentUserId: String, limitCount: Long = 80L): Flow<List<BucketListItem>> = flow {
        val uid = core.requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/bucketList"
        with(core) {
            emitAll(
                db.collection("circles").document(circleId)
                    .collection("bucketList")
                    .whereArrayContains("memberUids", currentUserId)
                    .limit(limitCount.coerceIn(20L, 200L))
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
                    .limit(60L)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(BucketPhoto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    }
                    .logFirestoreErrors(path, OperationType.LIST, uid)
            )
        }
    }

    fun observeCountdowns(circleId: String, currentUserId: String, limitCount: Long = 40L): Flow<List<CircleCountdown>> = flow {
        val uid = core.requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/countdowns"
        with(core) {
            emitAll(
                db.collection("circles").document(circleId)
                    .collection("countdowns")
                    .whereArrayContains("memberUids", currentUserId)
                    .limit(limitCount.coerceIn(15L, 120L))
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(CircleCountdown::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedBy { it.targetDateEpochMs }
                    }
                    .logFirestoreErrors(path, OperationType.LIST, uid)
            )
        }
    }

    // --- Calendar Events (Linked to Group Chat Space, Edit, Delete, Memory Bridge) ---

    suspend fun createEvent(
        circleId: String,
        creatorName: String,
        linkedThread: ChatThread?,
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
        circleMemberUids: List<String>,
        recurrenceRule: String = "NONE",
        invitedUids: List<String> = emptyList(),
        memoryAlbumTitle: String? = null
    ): Result<String> {
        var path = "circles/$circleId/events"
        return try {
            val uid = core.requireUserId()
            val cleanTitle = title.trim().take(60)
            require(cleanTitle.length >= 2) { "Plan title must be at least 2 characters." }
            val cleanLocation = locationName.trim().take(100)
            require(cleanLocation.isNotEmpty()) { "Location name is required." }

            val cleanProposed = proposedDateEpochs.filter { it > 0L }.distinct().sorted().take(8)
            val primaryDate = cleanProposed.firstOrNull() ?: eventDateEpochMs
            require(primaryDate > 0L) { "Please pick a date for this plan." }

            val initialVotes = if (status == EventStatus.PROPOSED && cleanProposed.isNotEmpty()) {
                cleanProposed.map { "${it}|${uid}" }.take(250)
            } else emptyList()

            val eventRef = db.collection("circles").document(circleId).collection("events").document()
            path = eventRef.path
            val cleanInvited = invitedUids.filter { it.isNotBlank() && it != uid }.distinct().take(49)
            val targetMembers = when {
                linkedThread != null -> (linkedThread.memberUids + uid).distinct().take(50)
                cleanInvited.isNotEmpty() -> (cleanInvited + uid).distinct().take(50)
                else -> (circleMemberUids + uid).distinct().take(50)
            }

            val payload = buildMap<String, Any> {
                put("circleId", circleId)
                put("creatorId", uid)
                put("creatorName", creatorName.trim().take(50).ifBlank { "Friend" })
                linkedThread?.id?.let { put("threadId", it) }
                linkedThread?.title?.take(60)?.let { put("threadTitle", it) }
                if (linkedThread == null && cleanInvited.isNotEmpty()) {
                    put("invitedUids", cleanInvited)
                }
                memoryAlbumTitle?.trim()?.takeIf { it.isNotBlank() }?.take(60)?.let { put("memoryAlbumTitle", it) }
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
                put("recurrenceRule", EventRecurrence.fromRaw(recurrenceRule).name)
                put("wrappedUp", false)
                put("memberUids", targetMembers)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            eventRef.set(payload).await()
            Result.success(eventRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun editEvent(
        circleId: String,
        eventId: String,
        title: String,
        description: String,
        category: EventCategory,
        locationName: String,
        eventDateEpochMs: Long? = null,
        recurrenceRule: String? = null
    ): Result<Unit> {
        val path = "circles/$circleId/events/$eventId"
        return try {
            core.requireUserId()
            val cleanTitle = title.trim().take(60)
            require(cleanTitle.length >= 2) { "Plan title must be at least 2 characters." }
            val updates = buildMap<String, Any> {
                put("title", cleanTitle)
                put("description", description.trim().take(400))
                put("category", category.name)
                if (eventDateEpochMs != null && eventDateEpochMs > 0L) {
                    put("eventDateEpochMs", eventDateEpochMs)
                }
                if (recurrenceRule != null) {
                    put("recurrenceRule", EventRecurrence.fromRaw(recurrenceRule).name)
                }
                put("locationName", locationName.trim().take(100).ifBlank { "TBD" })
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("circles").document(circleId).collection("events").document(eventId)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addProposedDateOption(circleId: String, event: CircleEvent, newEpochMs: Long): Result<Unit> {
        val path = "circles/$circleId/events/${event.id}"
        return try {
            val uid = core.requireUserId()
            require(newEpochMs > 0L) { "Pick a valid date." }
            val updatedDates = (event.proposedDateEpochs + newEpochMs).distinct().sorted().take(8)
            val entry = "${newEpochMs}|${uid}"
            val updatedVotes = (event.dateVoteEntries + entry).distinct().take(250)
            db.collection("circles").document(circleId).collection("events").document(event.id)
                .update(
                    mapOf(
                        "proposedDateEpochs" to updatedDates,
                        "dateVoteEntries" to updatedVotes,
                        "status" to EventStatus.PROPOSED.name,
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
        latitude: Double,
        longitude: Double
    ): Result<Unit> {
        val path = "circles/$circleId/events/${event.id}"
        return try {
            core.requireUserId()
            db.collection("circles").document(circleId).collection("events").document(event.id)
                .update(
                    mapOf(
                        "locationName" to locationName.trim().take(100).ifBlank { "Nearby" },
                        "latitude" to latitude.coerceIn(-90.0, 90.0),
                        "longitude" to longitude.coerceIn(-180.0, 180.0),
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

    suspend fun deleteEvent(circleId: String, eventId: String): Result<Unit> {
        val path = "circles/$circleId/events/$eventId"
        return try {
            core.requireUserId()
            db.collection("circles").document(circleId).collection("events").document(eventId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun wrapUpEventMemory(
        circleId: String,
        eventId: String,
        note: String,
        photoB64: String?
    ): Result<Unit> {
        val path = "circles/$circleId/events/$eventId"
        return try {
            core.requireUserId()
            val updates = buildMap<String, Any> {
                put("wrappedUp", true)
                note.trim().takeIf { it.isNotBlank() }?.take(300)?.let { put("memoryNote", it) }
                photoB64?.takeIf { it.isNotBlank() }?.take(280_000)?.let { put("memoryPhotoB64", it) }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("circles").document(circleId).collection("events").document(eventId)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleDateVote(circleId: String, event: CircleEvent, optionEpochMs: Long): Result<Unit> {
        val path = "circles/$circleId/events/${event.id}"
        return try {
            val uid = core.requireUserId()
            val entry = "${optionEpochMs}|${uid}"
            val updated = if (entry in event.dateVoteEntries) {
                event.dateVoteEntries.filter { it != entry }
            } else {
                (event.dateVoteEntries + entry).distinct().take(250)
            }
            db.collection("circles").document(circleId).collection("events").document(event.id)
                .update(mapOf("dateVoteEntries" to updated, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun confirmWinningDate(circleId: String, event: CircleEvent, winningEpochMs: Long): Result<Unit> {
        val path = "circles/$circleId/events/${event.id}"
        return try {
            core.requireUserId()
            db.collection("circles").document(circleId).collection("events").document(event.id)
                .update(
                    mapOf(
                        "eventDateEpochMs" to winningEpochMs,
                        "status" to EventStatus.CONFIRMED.name,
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

    suspend fun updateRsvp(circleId: String, event: CircleEvent, status: RsvpStatus): Result<Unit> {
        val path = "circles/$circleId/events/${event.id}"
        return try {
            val uid = core.requireUserId()
            val going = event.goingUids.filter { it != uid }.toMutableList()
            val maybe = event.maybeUids.filter { it != uid }.toMutableList()
            val declined = event.declinedUids.filter { it != uid }.toMutableList()
            when (status) {
                RsvpStatus.GOING -> going += uid
                RsvpStatus.MAYBE -> maybe += uid
                RsvpStatus.DECLINED -> declined += uid
            }
            db.collection("circles").document(circleId).collection("events").document(event.id)
                .update(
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
        val path = "circles/$circleId/events/${event.id}"
        return try {
            core.requireUserId()
            db.collection("circles").document(circleId).collection("events").document(event.id)
                .update(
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

    suspend fun updateEventExpenses(circleId: String, eventId: String, expenses: List<PlanExpense>): Result<Unit> {
        val path = "circles/$circleId/events/$eventId"
        return try {
            core.requireUserId()
            val encoded = expenses.take(40).map { it.encode() }
            db.collection("circles").document(circleId).collection("events").document(eventId)
                .update(
                    mapOf(
                        "expenseEntries" to encoded,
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

    suspend fun updateEventItinerary(
        circleId: String,
        eventId: String,
        stops: List<TripItineraryStop>
    ): Result<Unit> {
        val path = "circles/$circleId/events/$eventId"
        return try {
            core.requireUserId()
            db.collection("circles").document(circleId).collection("events").document(eventId)
                .update(
                    mapOf(
                        "itineraryEntries" to stops.take(60).map { it.encode() },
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

    suspend fun sendDebtReminder(
        circleId: String,
        senderName: String,
        recipientUid: String,
        recipientName: String,
        amountCents: Long,
        eventId: String? = null,
        eventTitle: String? = null
    ): Result<Unit> {
        val docRef = db.collection("circles").document(circleId).collection("debtReminders").document()
        val path = docRef.path
        return try {
            val senderId = core.requireUserId()
            if (recipientUid.isBlank() || recipientUid == senderId || amountCents <= 0L) {
                return Result.failure(IllegalArgumentException("Invalid reminder target"))
            }
            val euros = String.format(java.util.Locale.getDefault(), "€%.2f", amountCents / 100.0)
            val body = if (!eventTitle.isNullOrBlank()) {
                "Quick friendly reminder about $euros from \"$eventTitle\" — no rush!"
            } else {
                "Quick friendly reminder about $euros — whenever you get a moment!"
            }
            val data = buildMap<String, Any> {
                put("circleId", circleId)
                put("senderId", senderId)
                put("senderName", senderName.trim().ifBlank { "A friend" }.take(50))
                put("recipientId", recipientUid)
                put("recipientName", recipientName.trim().ifBlank { "Friend" }.take(50))
                put("amountCents", amountCents.coerceAtMost(10_000_000L))
                put("message", body.take(200))
                if (!eventId.isNullOrBlank()) put("eventId", eventId.take(128))
                put("createdAt", FieldValue.serverTimestamp())
            }
            docRef.set(data).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Group & Circle Polls ---

    suspend fun createPoll(
        circleId: String,
        creatorName: String,
        linkedThread: ChatThread?,
        question: String,
        category: String,
        options: List<String>,
        allowMultiple: Boolean,
        deadlineEpochMs: Long,
        circleMemberUids: List<String>
    ): Result<String> {
        var path = "circles/$circleId/polls"
        return try {
            val uid = core.requireUserId()
            val cleanQuestion = question.trim().take(140)
            require(cleanQuestion.length >= 2) { "Question must be at least 2 characters." }
            val cleanOptions = options.map { it.trim().take(80) }.filter { it.isNotBlank() }.distinct().take(8)
            require(cleanOptions.size >= 2) { "Add at least 2 options." }
            val targetMembers = ((linkedThread?.memberUids ?: circleMemberUids) + uid).distinct().take(50)

            val ref = db.collection("circles").document(circleId).collection("polls").document()
            path = ref.path
            val payload = buildMap<String, Any> {
                put("circleId", circleId)
                put("creatorId", uid)
                put("creatorName", creatorName.trim().take(50).ifBlank { "Friend" })
                linkedThread?.id?.let { put("threadId", it) }
                linkedThread?.title?.take(60)?.let { put("threadTitle", it) }
                put("question", cleanQuestion)
                put("category", category.trim().take(40).ifBlank { "General" })
                put("options", cleanOptions)
                put("allowMultiple", allowMultiple)
                put("deadlineEpochMs", if (deadlineEpochMs > 0L) deadlineEpochMs else System.currentTimeMillis() + 86_400_000L * 2)
                put("voteEntries", emptyList<String>())
                put("memberUids", targetMembers)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun editPoll(
        circleId: String,
        pollId: String,
        question: String,
        category: String
    ): Result<Unit> {
        val path = "circles/$circleId/polls/$pollId"
        return try {
            core.requireUserId()
            val cleanQuestion = question.trim().take(140)
            require(cleanQuestion.length >= 2) { "Question must be at least 2 characters." }
            db.collection("circles").document(circleId).collection("polls").document(pollId)
                .update(
                    mapOf(
                        "question" to cleanQuestion,
                        "category" to category.trim().take(40).ifBlank { "General" },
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

    suspend fun deletePoll(circleId: String, pollId: String): Result<Unit> {
        val path = "circles/$circleId/polls/$pollId"
        return try {
            core.requireUserId()
            db.collection("circles").document(circleId).collection("polls").document(pollId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePollVote(circleId: String, poll: GroupPoll, optionIndex: Int): Result<Unit> {
        val path = "circles/$circleId/polls/${poll.id}"
        return try {
            val uid = core.requireUserId()
            if (poll.isClosed()) return Result.failure(IllegalStateException("This poll is already closed."))
            val entry = "$optionIndex|$uid"
            val updated = if (poll.allowMultiple) {
                if (entry in poll.voteEntries) poll.voteEntries.filter { it != entry }
                else (poll.voteEntries + entry).distinct().take(250)
            } else {
                val withoutMine = poll.voteEntries.filter { !it.endsWith("|$uid") }
                if (entry in poll.voteEntries) withoutMine else (withoutMine + entry).take(250)
            }
            db.collection("circles").document(circleId).collection("polls").document(poll.id)
                .update(mapOf("voteEntries" to updated, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Shared Map Places ---

    suspend fun createPlace(
        circleId: String,
        creatorName: String,
        linkedThread: ChatThread?,
        title: String,
        note: String,
        recommendedDish: String?,
        category: PlaceCategory,
        addressLabel: String,
        latitude: Double,
        longitude: Double,
        photoB64: String?,
        circleMemberUids: List<String>
    ): Result<String> {
        var path = "circles/$circleId/places"
        return try {
            val uid = core.requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.length >= 2) { "Spot name must be at least 2 characters." }
            val ref = db.collection("circles").document(circleId).collection("places").document()
            path = ref.path
            val targetMembers = ((linkedThread?.memberUids ?: circleMemberUids) + uid).distinct().take(50)
            val payload = buildMap<String, Any> {
                put("circleId", circleId)
                put("creatorId", uid)
                put("creatorName", creatorName.trim().take(50).ifBlank { "Friend" })
                linkedThread?.id?.let { put("threadId", it) }
                linkedThread?.title?.take(60)?.let { put("threadTitle", it) }
                put("title", cleanTitle)
                put("note", note.trim().take(240))
                recommendedDish?.trim()?.takeIf { it.isNotBlank() }?.take(100)?.let { put("recommendedDish", it) }
                put("category", category.name)
                put("addressLabel", addressLabel.trim().take(120))
                put("latitude", latitude.coerceIn(-90.0, 90.0))
                put("longitude", longitude.coerceIn(-180.0, 180.0))
                photoB64?.takeIf { it.isNotBlank() }?.take(280_000)?.let { put("photoB64", it) }
                put("upvotedByUids", listOf(uid))
                put("memberUids", targetMembers)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun editPlace(
        circleId: String,
        placeId: String,
        title: String,
        note: String,
        recommendedDish: String?,
        category: PlaceCategory,
        addressLabel: String? = null
    ): Result<Unit> {
        val path = "circles/$circleId/places/$placeId"
        return try {
            core.requireUserId()
            val updates = buildMap<String, Any> {
                put("title", title.trim().take(80))
                put("note", note.trim().take(240))
                if (!recommendedDish.isNullOrBlank()) put("recommendedDish", recommendedDish.trim().take(100))
                else put("recommendedDish", FieldValue.delete())
                put("category", category.name)
                if (addressLabel != null) put("addressLabel", addressLabel.trim().take(120))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("circles").document(circleId).collection("places").document(placeId)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePlace(circleId: String, placeId: String): Result<Unit> {
        val path = "circles/$circleId/places/$placeId"
        return try {
            core.requireUserId()
            db.collection("circles").document(circleId).collection("places").document(placeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePlaceUpvote(circleId: String, place: CirclePlace): Result<Unit> {
        val path = "circles/$circleId/places/${place.id}"
        return try {
            val uid = core.requireUserId()
            val updated = if (uid in place.upvotedByUids) {
                place.upvotedByUids.filter { it != uid }
            } else {
                (place.upvotedByUids + uid).distinct().take(50)
            }
            db.collection("circles").document(circleId).collection("places").document(place.id)
                .update(mapOf("upvotedByUids" to updated, "updatedAt" to FieldValue.serverTimestamp())).await()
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
        linkedThread: ChatThread?,
        title: String,
        description: String,
        categoryKey: String,
        locationName: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        circleMemberUids: List<String>
    ): Result<String> {
        var path = "circles/$circleId/bucketList"
        return try {
            val uid = core.requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.length >= 2) { "Idea title must be at least 2 characters." }
            val ref = db.collection("circles").document(circleId).collection("bucketList").document()
            path = ref.path
            val targetMembers = ((linkedThread?.memberUids ?: circleMemberUids) + uid).distinct().take(50)
            val payload = buildMap<String, Any> {
                put("circleId", circleId)
                put("creatorId", uid)
                put("creatorName", creatorName.trim().take(50).ifBlank { "Friend" })
                linkedThread?.id?.let { put("threadId", it) }
                linkedThread?.title?.take(60)?.let { put("threadTitle", it) }
                put("title", cleanTitle)
                put("description", description.trim().take(280))
                put("categoryKey", KithIcons.normalizeKey(categoryKey))
                locationName?.trim()?.takeIf { it.isNotBlank() }?.take(100)?.let { put("locationName", it) }
                latitude?.let { put("latitude", it.coerceIn(-90.0, 90.0)) }
                longitude?.let { put("longitude", it.coerceIn(-180.0, 180.0)) }
                put("voteUids", listOf(uid))
                put("completed", false)
                put("memberUids", targetMembers)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun editBucketItem(
        circleId: String,
        itemId: String,
        title: String,
        description: String,
        categoryKey: String
    ): Result<Unit> {
        val path = "circles/$circleId/bucketList/$itemId"
        return try {
            core.requireUserId()
            val updates = buildMap<String, Any> {
                put("title", title.trim().take(100))
                put("description", description.trim().take(280))
                put("categoryKey", KithIcons.normalizeKey(categoryKey))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("circles").document(circleId).collection("bucketList").document(itemId)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBucketItem(circleId: String, itemId: String): Result<Unit> {
        val path = "circles/$circleId/bucketList/$itemId"
        return try {
            core.requireUserId()
            db.collection("circles").document(circleId).collection("bucketList").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBucketVote(circleId: String, item: BucketListItem): Result<Unit> {
        val path = "circles/$circleId/bucketList/${item.id}"
        return try {
            val uid = core.requireUserId()
            val updated = if (uid in item.voteUids) item.voteUids.filter { it != uid }
            else (item.voteUids + uid).distinct().take(50)
            db.collection("circles").document(circleId).collection("bucketList").document(item.id)
                .update(mapOf("voteUids" to updated, "updatedAt" to FieldValue.serverTimestamp())).await()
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
        val path = "circles/$circleId/bucketList/${item.id}"
        return try {
            val uid = core.requireUserId()
            val itemRef = db.collection("circles").document(circleId).collection("bucketList").document(item.id)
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
        linkedThread: ChatThread?,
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
            val targetMembers = ((linkedThread?.memberUids ?: circleMemberUids) + uid).distinct().take(50)
            val payload = buildMap<String, Any> {
                put("circleId", circleId)
                put("creatorId", uid)
                put("creatorName", creatorName.trim().take(50).ifBlank { "Friend" })
                linkedThread?.id?.let { put("threadId", it) }
                linkedThread?.title?.take(60)?.let { put("threadTitle", it) }
                put("title", cleanTitle)
                put("category", category.name)
                put("targetDateEpochMs", targetDateEpochMs)
                put("note", note.trim().take(200))
                put("memberUids", targetMembers)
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

    suspend fun editCountdown(
        circleId: String,
        countdownId: String,
        title: String,
        category: CountdownCategory,
        note: String
    ): Result<Unit> {
        val path = "circles/$circleId/countdowns/$countdownId"
        return try {
            core.requireUserId()
            db.collection("circles").document(circleId).collection("countdowns").document(countdownId)
                .update(
                    mapOf(
                        "title" to title.trim().take(80),
                        "category" to category.name,
                        "note" to note.trim().take(200),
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
