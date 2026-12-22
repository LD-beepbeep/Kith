package com.example.data

import android.content.Context
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.ChatMessageType
import com.example.data.model.ChatThread
import com.example.data.model.ChatThreadType
import com.example.data.model.CheckInHistoryEntry
import com.example.data.model.Circle
import com.example.data.model.CircleMember
import com.example.data.model.CollectionPhoto
import com.example.data.model.FeedPost
import com.example.data.model.Invite
import com.example.data.model.MomentItem
import com.example.data.model.MomentMediaType
import com.example.data.model.PostComment
import com.example.data.model.PostCommentType
import com.example.data.model.PostMediaType
import com.example.data.model.SpinningTrackItem
import com.example.data.model.UserAccount
import com.example.ui.theme.KithIcons
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

class KithRepository(
    internal val db: FirebaseFirestore,
    internal val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val random = SecureRandom()

    internal fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    suspend fun refreshAuthToken(forceRefresh: Boolean = true) {
        runCatching { auth.currentUser?.getIdToken(forceRefresh)?.await() }
    }

    internal fun <T> Flow<T>.logFirestoreErrors(
        path: String,
        operation: OperationType,
        expectedUid: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(toLog, operation, path)
        }
        throw error
    }

    // --- Real-Time Streams ---

    fun observeUserAccount(userId: String): Flow<UserAccount?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user account read." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(path, OperationType.GET, uid)
        )
    }

    fun observeUserCircles(currentUserId: String): Flow<List<Circle>> = flow {
        val uid = requireUserId()
        check(uid == currentUserId)
        val path = "circles"
        emitAll(
            db.collection("circles")
                .whereArrayContains("memberUids", currentUserId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Circle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .logFirestoreErrors(path, OperationType.LIST, uid)
        )
    }

    fun observeCircle(circleId: String): Flow<Circle?> = flow {
        val uid = requireUserId()
        val path = "circles/$circleId"
        emitAll(
            db.collection("circles").document(circleId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(Circle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(path, OperationType.GET, uid)
        )
    }

    fun observeCircleMembers(circleId: String, currentUserId: String): Flow<List<CircleMember>> = flow {
        val uid = requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/members"
        emitAll(
            db.collection("circles").document(circleId)
                .collection("members")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CircleMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .logFirestoreErrors(path, OperationType.LIST, uid)
        )
    }

    fun observeMoments(circleId: String, currentUserId: String, limitCount: Long = 40L): Flow<List<MomentItem>> = flow {
        val uid = requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/moments"
        emitAll(
            db.collection("circles").document(circleId)
                .collection("moments")
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(limitCount.coerceIn(10L, 100L))
                .snapshots()
                .map { snap ->
                    snap.toObjects(MomentItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(path, OperationType.LIST, uid)
        )
    }

    fun observePosts(circleId: String, currentUserId: String, limitCount: Long = 25L): Flow<List<FeedPost>> = flow {
        val uid = requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/posts"
        emitAll(
            db.collection("circles").document(circleId)
                .collection("posts")
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(limitCount.coerceIn(10L, 200L))
                .snapshots()
                .map { snap ->
                    snap.toObjects(FeedPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(path, OperationType.LIST, uid)
        )
    }

    fun observeComments(circleId: String, postId: String, currentUserId: String): Flow<List<PostComment>> = flow {
        val uid = requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/posts/$postId/comments"
        emitAll(
            db.collection("circles").document(circleId)
                .collection("posts").document(postId)
                .collection("comments")
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.ASCENDING)
                .limit(120L)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(path, OperationType.LIST, uid)
        )
    }

    fun observeCollectionPhotos(circleId: String, currentUserId: String, limitCount: Long = 100L): Flow<List<CollectionPhoto>> = flow {
        val uid = requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/collectionPhotos"
        emitAll(
            db.collection("circles").document(circleId)
                .collection("collectionPhotos")
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(limitCount.coerceIn(20L, 250L))
                .snapshots()
                .map { snap ->
                    snap.toObjects(CollectionPhoto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(path, OperationType.LIST, uid)
        )
    }

    fun observeThreads(circleId: String, currentUserId: String): Flow<List<ChatThread>> = flow {
        val uid = requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/threads"
        emitAll(
            db.collection("circles").document(circleId)
                .collection("threads")
                .whereArrayContains("memberUids", currentUserId)
                .limit(50L)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending {
                            (it.lastMessageAt ?: it.updatedAt ?: it.createdAt)?.toDate()?.time ?: 0L
                        }
                }
                .logFirestoreErrors(path, OperationType.LIST, uid)
        )
    }

    fun observeMessages(circleId: String, threadId: String, currentUserId: String, limitCount: Long = 50L): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/threads/$threadId/messages"
        emitAll(
            db.collection("circles").document(circleId)
                .collection("threads").document(threadId)
                .collection("messages")
                .whereArrayContains("memberUids", currentUserId)
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(limitCount.coerceIn(20L, 300L))
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(path, OperationType.LIST, uid)
        )
    }

    // --- Circle Lifecycle, Identity & Multi-Admin Governance ---

    suspend fun switchActiveCircle(circleId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            userRef.update(
                mapOf(
                    "circleId" to circleId,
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

    suspend fun createCircleWithStarterSpace(
        circleName: String,
        circleDescription: String,
        displayName: String,
        handle: String,
        avatarEmoji: String,
        accentHex: String,
        musicGenres: List<String>,
        topArtists: List<String>,
        seedStarterGroups: Boolean = true,
        circleType: String = "FRIENDS"
    ): Result<String> {
        var path = "circles"
        return try {
            val uid = requireUserId()
            val cleanCircleName = circleName.trim().take(40)
            require(cleanCircleName.length >= 2) { "Circle name must be at least 2 characters." }
            val cleanName = displayName.trim().take(50).ifBlank { "Friend" }
            val cleanHandle = formatHandle(handle, cleanName)
            val cleanIcon = KithIcons.normalizeKey(avatarEmoji)
            val cleanGenres = musicGenres.map { it.trim().take(28) }.filter { it.isNotBlank() }.distinct().take(16)
            val cleanArtists = topArtists.map { it.trim().take(40) }.filter { it.isNotBlank() }.distinct().take(16)

            val userRef = db.collection("users").document(uid)
            val existingSnap = userRef.get().await()
            val existingAccount = if (existingSnap.exists()) {
                existingSnap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null

            val circleRef = db.collection("circles").document()
            val circleId = circleRef.id
            path = circleRef.path
            val inviteCode = generateInviteCode()
            val inviteRef = db.collection("invites").document(inviteCode)
            val memberRef = circleRef.collection("members").document(uid)

            val batch = db.batch()
            batch.set(
                circleRef,
                mapOf(
                    "name" to cleanCircleName,
                    "description" to circleDescription.trim().take(180),
                    "ownerId" to uid,
                    "adminUids" to listOf(uid),
                    "memberUids" to listOf(uid),
                    "inviteCode" to inviteCode,
                    "circleType" to if (circleType.equals("FAMILY", ignoreCase = true)) "FAMILY" else "FRIENDS",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                inviteRef,
                mapOf(
                    "circleId" to circleId,
                    "circleName" to cleanCircleName,
                    "createdByUid" to uid,
                    "createdByName" to cleanName,
                    "active" to true,
                    "usesCount" to 0L,
                    "maxUses" to 25L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val memberPayload = buildMap<String, Any> {
                put("userId", uid)
                put("circleId", circleId)
                put("memberUids", listOf(uid))
                put("displayName", cleanName)
                put("handle", cleanHandle)
                put("bio", existingAccount?.bio.orEmpty().take(200))
                put("avatarEmoji", cleanIcon)
                existingAccount?.avatarPhotoB64?.takeIf { it.isNotBlank() }?.let { put("avatarPhotoB64", it) }
                put("accentHex", existingAccount?.accentHex ?: accentHex)
                put("interests", (existingAccount?.interests ?: emptyList()).take(20))
                put("pinnedPostIds", emptyList<String>())
                put("musicGenres", cleanGenres)
                put("topArtists", cleanArtists)
                put("locationSharing", false)
                put("shareBattery", existingAccount?.shareBattery ?: false)
                put("shareHomeAddress", existingAccount?.shareHomeAddress ?: false)
                existingAccount?.homeAddressLabel?.takeIf { it.isNotBlank() }?.let { put("homeAddressLabel", it) }
                existingAccount?.homeLat?.let { put("homeLat", it) }
                existingAccount?.homeLng?.let { put("homeLng", it) }
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(memberRef, memberPayload)

            if (existingAccount != null) {
                val mergedCircleIds = (existingAccount.circleIds + listOfNotNull(existingAccount.circleId) + circleId)
                    .distinct().take(25)
                batch.update(
                    userRef,
                    mapOf(
                        "circleId" to circleId,
                        "circleIds" to mergedCircleIds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    userRef,
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "handle" to cleanHandle,
                        "avatarEmoji" to cleanIcon,
                        "accentHex" to accentHex,
                        "bio" to "",
                        "circleId" to circleId,
                        "circleIds" to listOf(circleId),
                        "interests" to emptyList<String>(),
                        "pinnedPostIds" to emptyList<String>(),
                        "musicGenres" to cleanGenres,
                        "topArtists" to cleanArtists,
                        "shareHomeAddress" to false,
                        "shareBattery" to false,
                        "onboardingDone" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            if (seedStarterGroups) {
                val isFamily = circleType.equals("FAMILY", ignoreCase = true)
                createGroupThread(
                    circleId = circleId,
                    creatorName = cleanName,
                    title = if (isFamily) "Family Hub" else "Main Hangout",
                    description = if (isFamily) {
                        "Shared calendar, errands, dinner ideas, and family updates."
                    } else {
                        "General chat, plans, and quick check-ins for everyone."
                    },
                    iconKey = if (isFamily) "home" else "coffee",
                    memberUids = listOf(uid)
                )
            }

            Result.success(circleId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemInviteAndJoinCircle(
        rawCode: String,
        displayName: String,
        handle: String,
        avatarEmoji: String,
        accentHex: String,
        musicGenres: List<String>,
        topArtists: List<String>
    ): Result<String> {
        val code = rawCode.trim().uppercase()
        var path = "invites/$code"
        return try {
            val uid = requireUserId()
            require(code.matches(Regex("^[A-Z0-9\\-]{6,16}$"))) {
                "Invite codes look like KITH-7F3A (6-16 letters/numbers)."
            }

            val inviteSnap = db.collection("invites").document(code).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("No invite found for code $code."))
            }
            val invite = inviteSnap.toObject(Invite::class.java)
                ?: return Result.failure(IllegalStateException("Invalid invite record."))
            if (!invite.active || invite.usesCount >= invite.maxUses) {
                return Result.failure(IllegalStateException("This invite code has expired or reached its limit."))
            }

            val userRef = db.collection("users").document(uid)
            val existingSnap = userRef.get().await()
            val existingAccount = if (existingSnap.exists()) {
                existingSnap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null

            val cleanName = displayName.trim().take(50).ifBlank { existingAccount?.displayName ?: "Friend" }
            val cleanHandle = formatHandle(handle.ifBlank { existingAccount?.handle ?: "" }, cleanName)
            val cleanIcon = KithIcons.normalizeKey(avatarEmoji)
            val cleanGenres = musicGenres.map { it.trim().take(28) }.filter { it.isNotBlank() }.distinct().take(16)
            val cleanArtists = topArtists.map { it.trim().take(40) }.filter { it.isNotBlank() }.distinct().take(16)

            val circleId = invite.circleId
            val circleRef = db.collection("circles").document(circleId)
            val inviteRef = db.collection("invites").document(code)
            val memberRef = circleRef.collection("members").document(uid)
            path = circleRef.path

            val batch = db.batch()
            batch.update(
                circleRef,
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                inviteRef,
                mapOf(
                    "usesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                memberRef,
                buildMap<String, Any> {
                    put("userId", uid)
                    put("circleId", circleId)
                    put("memberUids", listOf(uid))
                    put("displayName", cleanName)
                    put("handle", cleanHandle)
                    put("bio", existingAccount?.bio.orEmpty().take(200))
                    put("avatarEmoji", cleanIcon)
                    existingAccount?.avatarPhotoB64?.takeIf { it.isNotBlank() }?.let { put("avatarPhotoB64", it) }
                    put("accentHex", existingAccount?.accentHex ?: accentHex)
                    put("interests", (existingAccount?.interests ?: emptyList()).take(20))
                    put("pinnedPostIds", emptyList<String>())
                    put("musicGenres", cleanGenres)
                    put("topArtists", cleanArtists)
                    put("locationSharing", false)
                    put("shareBattery", existingAccount?.shareBattery ?: false)
                    put("shareHomeAddress", existingAccount?.shareHomeAddress ?: false)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
            )
            if (existingAccount != null) {
                val mergedCircleIds = (existingAccount.circleIds + listOfNotNull(existingAccount.circleId) + circleId)
                    .distinct().take(25)
                batch.update(
                    userRef,
                    mapOf(
                        "circleId" to circleId,
                        "circleIds" to mergedCircleIds,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    userRef,
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "handle" to cleanHandle,
                        "avatarEmoji" to cleanIcon,
                        "accentHex" to accentHex,
                        "bio" to "",
                        "circleId" to circleId,
                        "circleIds" to listOf(circleId),
                        "interests" to emptyList<String>(),
                        "pinnedPostIds" to emptyList<String>(),
                        "musicGenres" to cleanGenres,
                        "topArtists" to cleanArtists,
                        "shareHomeAddress" to false,
                        "shareBattery" to false,
                        "onboardingDone" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            // Backfill retroactive access to circle-wide history (never touches private group threads!)
            backfillCircleWideHistoryForMember(circleId, uid)

            Result.success(circleId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun backfillCircleWideHistoryForMember(circleId: String, memberUid: String) {
        val circleRef = db.collection("circles").document(circleId)
        val directReadableCollections = listOf("moments", "posts", "collectionPhotos")
        for (colName in directReadableCollections) {
            runCatching {
                val snap = circleRef.collection(colName).get().await()
                val docsToUpdate = snap.documents.filter { doc ->
                    val threadId = doc.getString("threadId")
                    val invitedUids = (doc.get("invitedUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    val existingUids = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    threadId.isNullOrBlank() && invitedUids.isEmpty() && memberUid !in existingUids
                }
                for (chunk in docsToUpdate.chunked(200)) {
                    val b = db.batch()
                    chunk.forEach { doc ->
                        b.update(
                            doc.reference,
                            mapOf(
                                "memberUids" to FieldValue.arrayUnion(memberUid),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    b.commit().await()
                }
            }
        }
    }

    /**
     * Run by existing circle members when opening a circle so newly joined members receive
     * access to all circle-wide historical plans, polls, spots, shared list items, and countdowns
     * without ever touching private group chats or friend-targeted plans (invitedUids).
     */
    suspend fun syncCircleWideHistoryForMembers(circle: Circle) {
        val uid = auth.currentUser?.uid ?: return
        if (uid !in circle.memberUids) return
        val targetSet = circle.memberUids.toSet()
        val circleRef = db.collection("circles").document(circle.id)
        val audienceScopedCollections = listOf("events", "polls", "places", "bucketList", "countdowns")
        for (colName in audienceScopedCollections) {
            runCatching {
                val snap = circleRef.collection(colName)
                    .whereArrayContains("memberUids", uid)
                    .limit(120L)
                    .get()
                    .await()
                val docsToUpdate = snap.documents.filter { doc ->
                    val threadId = doc.getString("threadId")
                    val invitedUids = (doc.get("invitedUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    val existingUids = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet()
                    threadId.isNullOrBlank() && invitedUids.isEmpty() && !existingUids.containsAll(targetSet)
                }
                for (chunk in docsToUpdate.chunked(150)) {
                    val b = db.batch()
                    chunk.forEach { doc ->
                        b.update(
                            doc.reference,
                            mapOf(
                                "memberUids" to circle.memberUids.take(50),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    b.commit().await()
                }
            }
        }
    }

    /**
     * Permanently deletes expired 24-hour Moments from Firestore ($0/month Spark cleanup).
     * Guarded by firestore.rules so only documents past expiresAtEpochMs can be deleted by peers.
     */
    suspend fun purgeExpiredMoments(circleId: String, moments: List<MomentItem>, nowMs: Long = System.currentTimeMillis()): Int {
        if (auth.currentUser?.uid == null) return 0
        val expired = moments.filter { it.expiresAtEpochMs > 0L && it.expiresAtEpochMs <= nowMs }
        if (expired.isEmpty()) return 0
        var deleted = 0
        val col = db.collection("circles").document(circleId).collection("moments")
        for (moment in expired.take(25)) {
            val ok = runCatching { col.document(moment.id).delete().await() }.isSuccess
            if (ok) deleted++
        }
        return deleted
    }

    /**
     * Permanently deletes expired photo/video posts from Firestore once past expiresAtEpochMs.
     */
    suspend fun purgeExpiredPosts(circleId: String, posts: List<FeedPost>, nowMs: Long = System.currentTimeMillis()): Int {
        if (auth.currentUser?.uid == null) return 0
        val expired = posts.filter { it.expiresAtEpochMs > 0L && it.expiresAtEpochMs <= nowMs }
        if (expired.isEmpty()) return 0
        var deleted = 0
        val col = db.collection("circles").document(circleId).collection("posts")
        for (post in expired.take(25)) {
            val ok = runCatching { col.document(post.id).delete().await() }.isSuccess
            if (ok) deleted++
        }
        return deleted
    }

    /**
     * Opportunistically deletes debtReminders older than 30 days ($0/month Spark cleanup).
     */
    suspend fun purgeStaleDebtReminders(circleId: String, isAdmin: Boolean) {
        val uid = auth.currentUser?.uid ?: return
        val cutoffMs = System.currentTimeMillis() - 30L * 86_400_000L
        runCatching {
            val col = db.collection("circles").document(circleId).collection("debtReminders")
            val query = if (isAdmin) col.limit(40L) else col.whereEqualTo("senderId", uid).limit(20L)
            val snap = query.get().await()
            val stale = snap.documents.filter { doc ->
                val ts = doc.getTimestamp("createdAt")?.toDate()?.time ?: Long.MAX_VALUE
                ts < cutoffMs
            }
            stale.forEach { doc -> runCatching { doc.reference.delete().await() } }
        }
    }

    suspend fun syncMemberRosterAcrossCircle(circle: Circle) {
        try {
            val uid = requireUserId()
            if (uid !in circle.memberUids) return
            val targetUids = circle.memberUids
            val circleRef = db.collection("circles").document(circle.id)

            for (memberUid in targetUids) {
                runCatching {
                    val mRef = circleRef.collection("members").document(memberUid)
                    val snap = mRef.get().await()
                    val existingUids = (snap.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    if (existingUids.toSet() != targetUids.toSet()) {
                        mRef.update(
                            mapOf(
                                "memberUids" to targetUids,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-blocking background sync
        }
    }

    suspend fun updateCircleIdentity(
        circle: Circle,
        name: String,
        description: String,
        coverPhotoB64: String?
    ): Result<Unit> {
        val path = "circles/${circle.id}"
        return try {
            val uid = requireUserId()
            require(circle.isAdmin(uid)) { "Only circle admins can update circle identity." }
            val cleanName = name.trim().take(40)
            require(cleanName.length >= 2) { "Circle name must be at least 2 characters." }
            val updates = buildMap<String, Any> {
                put("name", cleanName)
                put("description", description.trim().take(180))
                if (!coverPhotoB64.isNullOrBlank()) {
                    put("coverPhotoB64", coverPhotoB64.take(280_000))
                } else if (coverPhotoB64 == "") {
                    put("coverPhotoB64", FieldValue.delete())
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("circles").document(circle.id).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCircleAdmin(circle: Circle, targetUid: String, makeAdmin: Boolean? = null): Result<Boolean> {
        val path = "circles/${circle.id}"
        return try {
            val uid = requireUserId()
            require(circle.isAdmin(uid)) { "Only admins can manage admin roles." }
            require(targetUid != circle.ownerId) { "The circle creator is always an admin." }
            val currentAdmins = (circle.adminUids + circle.ownerId).distinct()
            val shouldBeAdmin = makeAdmin ?: (targetUid !in currentAdmins)
            val updated = if (shouldBeAdmin) {
                (currentAdmins + targetUid).distinct().take(20)
            } else {
                currentAdmins.filter { it != targetUid || it == circle.ownerId }
            }
            db.collection("circles").document(circle.id).update(
                mapOf(
                    "adminUids" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(shouldBeAdmin)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeCircleMember(circle: Circle, targetUid: String): Result<Unit> {
        val path = "circles/${circle.id}"
        return try {
            val uid = requireUserId()
            require(circle.isAdmin(uid)) { "Only admins can remove members." }
            require(targetUid != circle.ownerId) { "Cannot remove the circle creator." }
            val circleRef = db.collection("circles").document(circle.id)
            val updatedMembers = circle.memberUids.filter { it != targetUid }
            val updatedAdmins = circle.adminUids.filter { it != targetUid }
            val batch = db.batch()
            batch.update(
                circleRef,
                mapOf(
                    "memberUids" to updatedMembers,
                    "adminUids" to updatedAdmins,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.delete(circleRef.collection("members").document(targetUid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCircle(circle: Circle, remainingCircleIds: List<String>): Result<String?> {
        val path = "circles/${circle.id}"
        return try {
            val uid = requireUserId()
            require(circle.ownerId == uid) { "Only the creator of this circle can delete it." }
            val nextCircleId = remainingCircleIds.firstOrNull { it != circle.id }
            val circleRef = db.collection("circles").document(circle.id)
            val userRef = db.collection("users").document(uid)

            // Best-effort cleanup of the circle's invites & subcollection docs
            runCatching {
                val invites = db.collection("invites").whereEqualTo("circleId", circle.id).get().await()
                invites.documents.chunked(200).forEach { chunk ->
                    val b = db.batch()
                    chunk.forEach { b.delete(it.reference) }
                    b.commit().await()
                }
            }
            val subCollections = listOf(
                "moments", "posts", "collectionPhotos", "threads",
                "events", "polls", "places", "bucketList", "countdowns", "members"
            )
            for (sub in subCollections) {
                runCatching {
                    val snap = circleRef.collection(sub).get().await()
                    snap.documents.chunked(200).forEach { chunk ->
                        val b = db.batch()
                        chunk.forEach { b.delete(it.reference) }
                        b.commit().await()
                    }
                }
            }

            val updatedCircleIds = remainingCircleIds.filter { it != circle.id }.distinct()
            val userUpdates = buildMap<String, Any> {
                put("circleIds", updatedCircleIds)
                if (nextCircleId != null) put("circleId", nextCircleId)
                else put("circleId", FieldValue.delete())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val batch = db.batch()
            batch.update(userRef, userUpdates)
            batch.delete(circleRef)
            batch.commit().await()

            Result.success(nextCircleId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun generateFreshInviteCode(circle: Circle, creatorName: String): Result<String> {
        var path = "invites"
        return try {
            val uid = requireUserId()
            val newCode = generateInviteCode()
            val inviteRef = db.collection("invites").document(newCode)
            path = inviteRef.path
            val batch = db.batch()
            batch.set(
                inviteRef,
                mapOf(
                    "circleId" to circle.id,
                    "circleName" to circle.name.take(40),
                    "createdByUid" to uid,
                    "createdByName" to creatorName.trim().take(50).ifBlank { "Friend" },
                    "active" to true,
                    "usesCount" to 0L,
                    "maxUses" to 25L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (circle.isAdmin(uid)) {
                batch.update(
                    db.collection("circles").document(circle.id),
                    mapOf(
                        "inviteCode" to newCode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(newCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Profile, IRL Free Status, Battery & Home Address ---

    suspend fun markOnboardingDone(): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            ref.update(mapOf("onboardingDone" to true, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileAndMusicDna(
        circleId: String,
        displayName: String,
        handle: String,
        bio: String,
        avatarEmoji: String,
        avatarPhotoB64: String?,
        interests: List<String>,
        musicGenres: List<String>,
        topArtists: List<String>,
        spotifyProfileUrl: String?,
        nowSpinningTitle: String?,
        nowSpinningArtist: String?,
        nowSpinningUrl: String?,
        nowSpinningArtUrl: String?,
        homeAddressLabel: String? = null,
        homeLat: Double? = null,
        homeLng: Double? = null,
        shareHomeAddress: Boolean? = null,
        shareBattery: Boolean? = null,
        spinningTracks: List<SpinningTrackItem>? = null,
        birthdayMonth: Int? = null,
        birthdayDay: Int? = null,
        updateBirthday: Boolean = false
    ): Result<Unit> {
        var path = "circles/$circleId/members"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(50).ifBlank { "Friend" }
            val cleanHandle = formatHandle(handle, cleanName)
            val cleanBio = bio.trim().take(200)
            val cleanIcon = KithIcons.normalizeKey(avatarEmoji)
            val cleanInterests = interests.map { it.trim().take(28) }.filter { it.isNotBlank() }.distinct().take(20)
            val cleanGenres = musicGenres.map { it.trim().take(28) }.filter { it.isNotBlank() }.distinct().take(16)
            val cleanArtists = topArtists.map { it.trim().take(40) }.filter { it.isNotBlank() }.distinct().take(16)

            val memberRef = db.collection("circles").document(circleId).collection("members").document(uid)
            val userRef = db.collection("users").document(uid)
            path = memberRef.path

            val memberUpdates = buildMap<String, Any> {
                put("displayName", cleanName)
                put("handle", cleanHandle)
                put("bio", cleanBio)
                put("avatarEmoji", cleanIcon)
                if (!avatarPhotoB64.isNullOrBlank()) {
                    put("avatarPhotoB64", avatarPhotoB64.take(240_000))
                } else {
                    put("avatarPhotoB64", FieldValue.delete())
                }
                put("interests", cleanInterests)
                put("musicGenres", cleanGenres)
                put("topArtists", cleanArtists)
                if (spinningTracks != null) {
                    val cleanTracks = spinningTracks.filter { it.title.isNotBlank() }.take(8)
                    put("spinningTracks", cleanTracks.map { it.encode() })
                    val first = cleanTracks.firstOrNull()
                    if (first != null) {
                        put("nowSpinningTitle", first.title.trim().take(100))
                        if (first.artist.isNotBlank()) put("nowSpinningArtist", first.artist.trim().take(80))
                        else put("nowSpinningArtist", FieldValue.delete())
                        if (first.url.isNotBlank()) put("nowSpinningUrl", first.url.trim().take(300))
                        else put("nowSpinningUrl", FieldValue.delete())
                        if (first.artUrl.isNotBlank()) put("nowSpinningArtUrl", first.artUrl.trim().take(400))
                        else put("nowSpinningArtUrl", FieldValue.delete())
                    } else {
                        put("nowSpinningTitle", FieldValue.delete())
                        put("nowSpinningArtist", FieldValue.delete())
                        put("nowSpinningUrl", FieldValue.delete())
                        put("nowSpinningArtUrl", FieldValue.delete())
                    }
                } else {
                    if (!nowSpinningTitle.isNullOrBlank()) put("nowSpinningTitle", nowSpinningTitle.trim().take(100))
                    else put("nowSpinningTitle", FieldValue.delete())
                    if (!nowSpinningArtist.isNullOrBlank()) put("nowSpinningArtist", nowSpinningArtist.trim().take(80))
                    else put("nowSpinningArtist", FieldValue.delete())
                    if (!nowSpinningUrl.isNullOrBlank()) put("nowSpinningUrl", nowSpinningUrl.trim().take(300))
                    else put("nowSpinningUrl", FieldValue.delete())
                    if (!nowSpinningArtUrl.isNullOrBlank()) put("nowSpinningArtUrl", nowSpinningArtUrl.trim().take(400))
                    else put("nowSpinningArtUrl", FieldValue.delete())
                }
                if (homeAddressLabel != null) {
                    if (homeAddressLabel.isNotBlank()) put("homeAddressLabel", homeAddressLabel.trim().take(140))
                    else put("homeAddressLabel", FieldValue.delete())
                }
                if (homeLat != null && homeLng != null) {
                    put("homeLat", homeLat.coerceIn(-90.0, 90.0))
                    put("homeLng", homeLng.coerceIn(-180.0, 180.0))
                }
                shareHomeAddress?.let { put("shareHomeAddress", it) }
                shareBattery?.let { put("shareBattery", it) }
                if (updateBirthday) {
                    if (BirthdayHelper.isValidMonthDay(birthdayMonth, birthdayDay)) {
                        put("birthdayMonth", birthdayMonth!!)
                        put("birthdayDay", birthdayDay!!)
                    } else {
                        put("birthdayMonth", FieldValue.delete())
                        put("birthdayDay", FieldValue.delete())
                    }
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val userUpdates = buildMap<String, Any> {
                put("displayName", cleanName)
                put("handle", cleanHandle)
                put("bio", cleanBio)
                put("avatarEmoji", cleanIcon)
                if (!avatarPhotoB64.isNullOrBlank()) {
                    put("avatarPhotoB64", avatarPhotoB64.take(240_000))
                } else {
                    put("avatarPhotoB64", FieldValue.delete())
                }
                put("interests", cleanInterests)
                put("musicGenres", cleanGenres)
                put("topArtists", cleanArtists)
                if (!spotifyProfileUrl.isNullOrBlank()) put("spotifyProfileUrl", spotifyProfileUrl.trim().take(300))
                else put("spotifyProfileUrl", FieldValue.delete())
                if (homeAddressLabel != null) {
                    if (homeAddressLabel.isNotBlank()) put("homeAddressLabel", homeAddressLabel.trim().take(140))
                    else put("homeAddressLabel", FieldValue.delete())
                }
                if (homeLat != null && homeLng != null) {
                    put("homeLat", homeLat.coerceIn(-90.0, 90.0))
                    put("homeLng", homeLng.coerceIn(-180.0, 180.0))
                }
                shareHomeAddress?.let { put("shareHomeAddress", it) }
                shareBattery?.let { put("shareBattery", it) }
                if (updateBirthday) {
                    if (BirthdayHelper.isValidMonthDay(birthdayMonth, birthdayDay)) {
                        put("birthdayMonth", birthdayMonth!!)
                        put("birthdayDay", birthdayDay!!)
                    } else {
                        put("birthdayMonth", FieldValue.delete())
                        put("birthdayDay", FieldValue.delete())
                    }
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val batch = db.batch()
            batch.update(memberRef, memberUpdates)
            batch.update(userRef, userUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setFreeStatus(
        circleId: String,
        isFree: Boolean,
        note: String = "",
        durationHours: Int = 3
    ): Result<Unit> {
        var path = "circles/$circleId/members"
        return try {
            val uid = requireUserId()
            val ref = db.collection("circles").document(circleId).collection("members").document(uid)
            path = ref.path
            val updates = if (isFree) {
                mapOf(
                    "freeStatusNote" to note.trim().take(100).ifBlank { "Free to hang out" },
                    "freeUntilEpochMs" to (System.currentTimeMillis() + durationHours.coerceIn(1, 12) * 3_600_000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "freeStatusNote" to FieldValue.delete(),
                    "freeUntilEpochMs" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateBatteryStatus(
        circleId: String,
        shareBattery: Boolean,
        batteryPercent: Int?
    ): Result<Unit> {
        var path = "circles/$circleId/members"
        return try {
            val uid = requireUserId()
            val ref = db.collection("circles").document(circleId).collection("members").document(uid)
            val userRef = db.collection("users").document(uid)
            path = ref.path
            val updates = buildMap<String, Any> {
                put("shareBattery", shareBattery)
                if (shareBattery && batteryPercent != null) {
                    put("batteryPercent", batteryPercent.coerceIn(0, 100))
                    put("batteryUpdatedAtMs", System.currentTimeMillis())
                } else if (!shareBattery) {
                    put("batteryPercent", FieldValue.delete())
                    put("batteryUpdatedAtMs", FieldValue.delete())
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val batch = db.batch()
            batch.update(ref, updates)
            batch.update(userRef, mapOf("shareBattery" to shareBattery, "updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePinPost(circleId: String, postId: String, currentPinnedIds: List<String>): Result<Boolean> {
        var path = "circles/$circleId/members"
        return try {
            val uid = requireUserId()
            val updated = if (postId in currentPinnedIds) {
                currentPinnedIds.filter { it != postId }
            } else {
                (listOf(postId) + currentPinnedIds).distinct().take(6)
            }
            val isPinned = postId in updated
            val memberRef = db.collection("circles").document(circleId).collection("members").document(uid)
            val userRef = db.collection("users").document(uid)
            path = memberRef.path
            val batch = db.batch()
            batch.update(memberRef, mapOf("pinnedPostIds" to updated, "updatedAt" to FieldValue.serverTimestamp()))
            batch.update(userRef, mapOf("pinnedPostIds" to updated, "updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()
            Result.success(isPinned)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMyLocation(
        circleId: String,
        sharing: Boolean,
        locationLabel: String? = null,
        locationNote: String? = null,
        latitude: Double? = null,
        longitude: Double? = null
    ): Result<Unit> {
        var path = "circles/$circleId/members"
        return try {
            val uid = requireUserId()
            val memberRef = db.collection("circles").document(circleId).collection("members").document(uid)
            path = memberRef.path
            val updates = if (sharing && latitude != null && longitude != null) {
                val cleanLabel = locationLabel?.trim()?.take(80).orEmpty().ifBlank { "Nearby" }
                val cleanNote = locationNote?.trim()?.take(120).orEmpty()
                val clampedLat = latitude.coerceIn(-90.0, 90.0)
                val clampedLng = longitude.coerceIn(-180.0, 180.0)
                val nowMs = System.currentTimeMillis()
                val existingHistory = runCatching {
                    val snap = memberRef.get().await()
                    (snap.get("checkInHistory") as? List<*>)?.filterIsInstance<String>()
                        ?.mapNotNull { CheckInHistoryEntry.decode(it) }
                        ?: emptyList()
                }.getOrDefault(emptyList())
                val newEntry = CheckInHistoryEntry(
                    label = cleanLabel,
                    latitude = clampedLat,
                    longitude = clampedLng,
                    epochMs = nowMs,
                    note = cleanNote
                )
                val mergedHistory = (listOf(newEntry) + existingHistory.filterNot {
                    it.label.equals(cleanLabel, ignoreCase = true) && nowMs - it.epochMs < 5 * 60_000L
                }).take(15).map { it.encode() }

                buildMap<String, Any> {
                    put("locationSharing", true)
                    put("locationLabel", cleanLabel)
                    if (cleanNote.isNotBlank()) put("locationNote", cleanNote)
                    else put("locationNote", FieldValue.delete())
                    put("latitude", clampedLat)
                    put("longitude", clampedLng)
                    put("checkInHistory", mergedHistory)
                    put("locationUpdatedAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
            } else {
                mapOf(
                    "locationSharing" to false,
                    "locationLabel" to FieldValue.delete(),
                    "locationNote" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            memberRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Moments / Stories (Create, Edit, Delete, View, React) ---

    suspend fun createMoment(
        circleId: String,
        authorName: String,
        authorEmoji: String,
        mediaType: MomentMediaType,
        caption: String,
        mediaPreviewB64: String? = null,
        audioB64: String? = null,
        audioDurationMs: Long? = null,
        trackTitle: String? = null,
        trackArtist: String? = null,
        spotifyUrl: String? = null,
        locationLabel: String? = null,
        circleMemberUids: List<String>
    ): Result<Unit> {
        var path = "circles/$circleId/moments"
        return try {
            val uid = requireUserId()
            val ref = db.collection("circles").document(circleId).collection("moments").document()
            path = ref.path
            val payload = buildMap<String, Any> {
                put("circleId", circleId)
                put("authorId", uid)
                put("authorName", authorName.trim().take(50).ifBlank { "Friend" })
                put("authorEmoji", KithIcons.normalizeKey(authorEmoji))
                put("mediaType", mediaType.name)
                put("caption", caption.trim().take(300))
                mediaPreviewB64?.takeIf { it.isNotBlank() }?.take(280_000)?.let { put("mediaPreviewB64", it) }
                audioB64?.takeIf { it.isNotBlank() }?.take(180_000)?.let { put("audioB64", it) }
                audioDurationMs?.takeIf { it >= 0L }?.let { put("audioDurationMs", it) }
                trackTitle?.trim()?.takeIf { it.isNotBlank() }?.take(100)?.let { put("trackTitle", it) }
                trackArtist?.trim()?.takeIf { it.isNotBlank() }?.take(80)?.let { put("trackArtist", it) }
                spotifyUrl?.trim()?.takeIf { it.isNotBlank() }?.take(300)?.let { put("spotifyUrl", it) }
                locationLabel?.trim()?.takeIf { it.isNotBlank() }?.take(80)?.let { put("locationLabel", it) }
                put("viewedByUids", listOf(uid))
                put("reactionEntries", emptyList<String>())
                put("expiresAtEpochMs", System.currentTimeMillis() + 86_400_000L)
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

    suspend fun editMoment(circleId: String, momentId: String, caption: String): Result<Unit> {
        val path = "circles/$circleId/moments/$momentId"
        return try {
            requireUserId()
            db.collection("circles").document(circleId).collection("moments").document(momentId)
                .update(mapOf("caption" to caption.trim().take(300), "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMoment(circleId: String, momentId: String): Result<Unit> {
        val path = "circles/$circleId/moments/$momentId"
        return try {
            requireUserId()
            db.collection("circles").document(circleId).collection("moments").document(momentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markMomentViewed(circleId: String, moment: MomentItem): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (uid in moment.viewedByUids) return Result.success(Unit)
        val path = "circles/$circleId/moments/${moment.id}"
        return try {
            db.collection("circles").document(circleId).collection("moments").document(moment.id)
                .update(mapOf("viewedByUids" to FieldValue.arrayUnion(uid), "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMomentReaction(circleId: String, moment: MomentItem, reactionKey: String): Result<Unit> {
        val path = "circles/$circleId/moments/${moment.id}"
        return try {
            val uid = requireUserId()
            val entry = "${KithIcons.normalizeKey(reactionKey)}|$uid"
            val updated = if (entry in moment.reactionEntries) {
                moment.reactionEntries.filter { it != entry }
            } else {
                (moment.reactionEntries + entry).distinct().take(200)
            }
            db.collection("circles").document(circleId).collection("moments").document(moment.id)
                .update(mapOf("reactionEntries" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Feed Posts (Create, Edit, Delete, React, Comments) ---

    suspend fun createPost(
        circleId: String,
        authorName: String,
        authorEmoji: String,
        threadId: String? = null,
        threadTitle: String? = null,
        linkedEventId: String? = null,
        linkedEventTitle: String? = null,
        linkedBucketId: String? = null,
        mediaType: PostMediaType,
        caption: String,
        compressedMedia: CompressedMediaResult? = null,
        videoUrl: String? = null,
        uploadStatus: String? = null,
        trackTitle: String? = null,
        trackArtist: String? = null,
        spotifyUrl: String? = null,
        trackId: String? = null,
        trackArtUrl: String? = null,
        locationLabel: String? = null,
        expiresAtEpochMs: Long = 0L,
        targetMemberUids: List<String>
    ): Result<String> {
        var path = "circles/$circleId/posts"
        return try {
            val uid = requireUserId()
            val postRef = db.collection("circles").document(circleId).collection("posts").document()
            path = postRef.path
            val safeMembers = (targetMemberUids + uid).distinct().take(50)
            val resolvedStatus = uploadStatus ?: when (mediaType) {
                PostMediaType.VIDEO -> if (!videoUrl.isNullOrBlank()) "READY" else "LOCAL_ONLY"
                else -> "READY"
            }
            val payload = buildMap<String, Any> {
                put("circleId", circleId)
                put("authorId", uid)
                put("authorName", authorName.trim().take(50).ifBlank { "Friend" })
                put("authorEmoji", KithIcons.normalizeKey(authorEmoji))
                threadId?.takeIf { it.isNotBlank() }?.let { put("threadId", it) }
                threadTitle?.trim()?.takeIf { it.isNotBlank() }?.take(60)?.let { put("threadTitle", it) }
                linkedEventId?.takeIf { it.isNotBlank() }?.let { put("linkedEventId", it) }
                linkedBucketId?.takeIf { it.isNotBlank() }?.let { put("linkedBucketId", it) }
                put("mediaType", mediaType.name)
                put("caption", caption.trim().take(600))
                compressedMedia?.previewBase64?.takeIf { it.isNotBlank() }?.take(350_000)?.let { put("mediaPreviewB64", it) }
                compressedMedia?.localVideoPath?.takeIf { it.isNotBlank() }?.take(300)?.let { put("localVideoPath", it) }
                videoUrl?.trim()?.takeIf { it.isNotBlank() }?.take(400)?.let { put("videoUrl", it) }
                compressedMedia?.durationMs?.takeIf { it > 0L }?.let { put("videoDurationMs", it) }
                put("uploadStatus", resolvedStatus)
                if (expiresAtEpochMs > 0L) put("expiresAtEpochMs", expiresAtEpochMs)
                trackTitle?.trim()?.takeIf { it.isNotBlank() }?.take(100)?.let { put("trackTitle", it) }
                trackArtist?.trim()?.takeIf { it.isNotBlank() }?.take(80)?.let { put("trackArtist", it) }
                spotifyUrl?.trim()?.takeIf { it.isNotBlank() }?.take(300)?.let { put("spotifyUrl", it) }
                trackId?.trim()?.takeIf { it.isNotBlank() }?.take(40)?.let { put("trackId", it) }
                trackArtUrl?.trim()?.takeIf { it.isNotBlank() }?.take(400)?.let { put("trackArtUrl", it) }
                locationLabel?.trim()?.takeIf { it.isNotBlank() }?.take(80)?.let { put("locationLabel", it) }
                put("likedByUids", emptyList<String>())
                put("reactionEntries", emptyList<String>())
                put("commentCount", 0L)
                put("memberUids", safeMembers)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val batch = db.batch()
            batch.set(postRef, payload)
            // Automatically mirror event-linked photos into the Shared Memory Collection album
            val b64 = compressedMedia?.previewBase64?.takeIf { it.length in 10..280_000 }
            if (!linkedEventId.isNullOrBlank() && b64 != null && mediaType == PostMediaType.PHOTO) {
                val albumTitle = linkedEventTitle?.trim()?.take(40)?.ifBlank { "Event Memories" } ?: "Event Memories"
                val colRef = db.collection("circles").document(circleId).collection("collectionPhotos").document()
                batch.set(
                    colRef,
                    mapOf(
                        "circleId" to circleId,
                        "ownerId" to uid,
                        "albumTitle" to albumTitle,
                        "caption" to caption.trim().take(160),
                        "photoB64" to b64,
                        "linkedEventId" to linkedEventId,
                        "linkedPostId" to postRef.id,
                        "memberUids" to safeMembers,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(postRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun editPost(
        circleId: String,
        postId: String,
        caption: String,
        locationLabel: String?
    ): Result<Unit> {
        val path = "circles/$circleId/posts/$postId"
        return try {
            requireUserId()
            val updates = buildMap<String, Any> {
                put("caption", caption.trim().take(600))
                if (!locationLabel.isNullOrBlank()) put("locationLabel", locationLabel.trim().take(80))
                else put("locationLabel", FieldValue.delete())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("circles").document(circleId).collection("posts").document(postId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun shrinkPostMediaPreview(
        circleId: String,
        postId: String,
        compactBase64: String
    ): Result<Unit> {
        val path = "circles/$circleId/posts/$postId"
        return try {
            requireUserId()
            db.collection("circles").document(circleId).collection("posts").document(postId)
                .update(
                    mapOf(
                        "mediaPreviewB64" to compactBase64.take(240_000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(circleId: String, postId: String): Result<Unit> {
        val path = "circles/$circleId/posts/$postId"
        return try {
            requireUserId()
            db.collection("circles").document(circleId).collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePostReaction(circleId: String, post: FeedPost, reactionKey: String): Result<Unit> {
        val path = "circles/$circleId/posts/${post.id}"
        return try {
            val uid = requireUserId()
            val cleanKey = KithIcons.normalizeKey(reactionKey)
            if (cleanKey == "heart" && post.authorId == uid) {
                return Result.failure(IllegalArgumentException("You can't like your own post."))
            }
            val entry = "$cleanKey|$uid"
            val updatedReactions = if (entry in post.reactionEntries) {
                post.reactionEntries.filter { it != entry }
            } else {
                (post.reactionEntries + entry).distinct().take(200)
            }
            val updatedLikes = if (cleanKey == "heart") {
                if (uid in post.likedByUids) post.likedByUids.filter { it != uid }
                else (post.likedByUids + uid).distinct()
            } else post.likedByUids
            db.collection("circles").document(circleId).collection("posts").document(post.id)
                .update(
                    mapOf(
                        "reactionEntries" to updatedReactions,
                        "likedByUids" to updatedLikes,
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

    suspend fun addComment(
        circleId: String,
        post: FeedPost,
        authorName: String,
        authorEmoji: String,
        text: String,
        commentType: PostCommentType = PostCommentType.TEXT,
        audioB64: String? = null,
        audioDurationMs: Long? = null
    ): Result<Unit> {
        var path = "circles/$circleId/posts/${post.id}/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(300).ifBlank {
                if (commentType == PostCommentType.VOICE) "Voice reply" else ""
            }
            require(cleanText.isNotEmpty()) { "Reply cannot be empty." }
            val postRef = db.collection("circles").document(circleId).collection("posts").document(post.id)
            val commentRef = postRef.collection("comments").document()
            path = commentRef.path
            val payload = buildMap<String, Any> {
                put("postId", post.id)
                put("circleId", circleId)
                put("authorId", uid)
                put("authorName", authorName.trim().take(50).ifBlank { "Friend" })
                put("authorEmoji", KithIcons.normalizeKey(authorEmoji))
                put("text", cleanText)
                put("commentType", commentType.name)
                audioB64?.takeIf { it.isNotBlank() }?.take(180_000)?.let { put("audioB64", it) }
                audioDurationMs?.takeIf { it >= 0L }?.let { put("audioDurationMs", it) }
                put("memberUids", (post.memberUids + uid).distinct().take(50))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val batch = db.batch()
            batch.set(commentRef, payload)
            batch.update(postRef, mapOf("commentCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCommentLike(circleId: String, postId: String, comment: PostComment): Result<Unit> {
        val path = "circles/$circleId/posts/$postId/comments/${comment.id}"
        return try {
            val uid = requireUserId()
            if (comment.authorId == uid) {
                return Result.failure(IllegalArgumentException("You can't like your own reply."))
            }
            val updated = if (uid in comment.likedByUids) {
                comment.likedByUids.filter { it != uid }
            } else {
                (comment.likedByUids + uid).distinct().take(100)
            }
            db.collection("circles").document(circleId)
                .collection("posts").document(postId)
                .collection("comments").document(comment.id)
                .update(mapOf("likedByUids" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun editComment(circleId: String, postId: String, commentId: String, newText: String): Result<Unit> {
        val path = "circles/$circleId/posts/$postId/comments/$commentId"
        return try {
            requireUserId()
            val clean = newText.trim().take(300)
            require(clean.isNotEmpty()) { "Reply cannot be empty." }
            db.collection("circles").document(circleId)
                .collection("posts").document(postId)
                .collection("comments").document(commentId)
                .update(mapOf("text" to clean, "edited" to true, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(circleId: String, postId: String, commentId: String): Result<Unit> {
        val path = "circles/$circleId/posts/$postId/comments/$commentId"
        return try {
            requireUserId()
            val postRef = db.collection("circles").document(circleId).collection("posts").document(postId)
            val batch = db.batch()
            batch.delete(postRef.collection("comments").document(commentId))
            batch.update(postRef, mapOf("commentCount" to FieldValue.increment(-1L), "updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Personal Photo Collections ---

    suspend fun addCollectionPhoto(
        circleId: String,
        albumTitle: String,
        caption: String,
        photoB64: String,
        circleMemberUids: List<String>,
        linkedEventId: String? = null
    ): Result<Unit> {
        var path = "circles/$circleId/collectionPhotos"
        return try {
            val uid = requireUserId()
            require(photoB64.length in 10..280_000) { "Photo could not be processed." }
            val ref = db.collection("circles").document(circleId).collection("collectionPhotos").document()
            path = ref.path
            val payload = buildMap<String, Any> {
                put("circleId", circleId)
                put("ownerId", uid)
                put("albumTitle", albumTitle.trim().take(40).ifBlank { "Highlights" })
                put("caption", caption.trim().take(160))
                put("photoB64", photoB64)
                put("memberUids", (circleMemberUids + uid).distinct().take(50))
                linkedEventId?.trim()?.takeIf { it.isNotBlank() }?.let { put("linkedEventId", it.take(128)) }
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

    suspend fun deleteCollectionPhoto(circleId: String, photoId: String): Result<Unit> {
        val path = "circles/$circleId/collectionPhotos/$photoId"
        return try {
            requireUserId()
            db.collection("circles").document(circleId).collection("collectionPhotos").document(photoId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Group Chat Spaces & Direct Messages ---

    suspend fun openOrCreateDmThread(
        circleId: String,
        me: CircleMember,
        friend: CircleMember,
        cachedThreads: List<ChatThread> = emptyList()
    ): Result<String> {
        val sortedUids = listOf(me.userId, friend.userId).sorted()
        val threadId = "dm_${sortedUids[0].take(18)}_${sortedUids[1].take(18)}"
        cachedThreads.firstOrNull { it.id == threadId }?.let { return Result.success(it.id) }
        val path = "circles/$circleId/threads/$threadId"
        return try {
            val uid = requireUserId()
            check(uid == me.userId)
            val ref = db.collection("circles").document(circleId).collection("threads").document(threadId)
            val existing = runCatching { ref.get().await() }.getOrNull()
            if (existing == null || !existing.exists()) {
                ref.set(
                    mapOf(
                        "circleId" to circleId,
                        "threadType" to ChatThreadType.DM.name,
                        "creatorId" to uid,
                        "title" to "${me.displayName} & ${friend.displayName}".take(60),
                        "description" to "",
                        "emoji" to KithIcons.normalizeKey(friend.avatarEmoji),
                        "pinnedMessageIds" to emptyList<String>(),
                        "memberUids" to sortedUids,
                        "lastMessageText" to "Private conversation started",
                        "lastSenderName" to me.displayName.take(50),
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(threadId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createGroupThread(
        circleId: String,
        creatorName: String,
        title: String,
        description: String = "",
        iconKey: String,
        coverPhotoB64: String? = null,
        memberUids: List<String>
    ): Result<String> {
        var path = "circles/$circleId/threads"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(60)
            require(cleanTitle.isNotEmpty()) { "Group name cannot be empty." }
            val cleanMembers = (memberUids + uid).distinct().take(50)
            val ref = db.collection("circles").document(circleId).collection("threads").document()
            path = ref.path
            val payload = buildMap<String, Any> {
                put("circleId", circleId)
                put("threadType", ChatThreadType.GROUP.name)
                put("creatorId", uid)
                put("title", cleanTitle)
                put("description", description.trim().take(200))
                put("emoji", KithIcons.normalizeKey(iconKey))
                coverPhotoB64?.takeIf { it.isNotBlank() }?.take(280_000)?.let { put("coverPhotoB64", it) }
                put("pinnedMessageIds", emptyList<String>())
                put("memberUids", cleanMembers)
                put("lastMessageText", "Group space created")
                put("lastSenderName", creatorName.trim().take(50).ifBlank { "Friend" })
                put("lastMessageAt", FieldValue.serverTimestamp())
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

    suspend fun updateGroupThread(
        circleId: String,
        threadId: String,
        title: String,
        description: String,
        iconKey: String,
        coverPhotoB64: String? = null,
        memberUids: List<String>? = null
    ): Result<Unit> {
        val path = "circles/$circleId/threads/$threadId"
        return try {
            requireUserId()
            val cleanTitle = title.trim().take(60)
            require(cleanTitle.isNotEmpty()) { "Group name cannot be empty." }
            val updates = buildMap<String, Any> {
                put("title", cleanTitle)
                put("description", description.trim().take(200))
                put("emoji", KithIcons.normalizeKey(iconKey))
                if (!coverPhotoB64.isNullOrBlank()) put("coverPhotoB64", coverPhotoB64.take(280_000))
                memberUids?.let { put("memberUids", it.distinct().take(50)) }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("circles").document(circleId).collection("threads").document(threadId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGroupThread(circleId: String, threadId: String): Result<Unit> {
        val path = "circles/$circleId/threads/$threadId"
        return try {
            requireUserId()
            db.collection("circles").document(circleId).collection("threads").document(threadId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePinMessage(circleId: String, thread: ChatThread, messageId: String): Result<Boolean> {
        val path = "circles/$circleId/threads/${thread.id}"
        return try {
            requireUserId()
            val updated = if (messageId in thread.pinnedMessageIds) {
                thread.pinnedMessageIds.filter { it != messageId }
            } else {
                (listOf(messageId) + thread.pinnedMessageIds).distinct().take(20)
            }
            db.collection("circles").document(circleId).collection("threads").document(thread.id)
                .update(mapOf("pinnedMessageIds" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(messageId in updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markThreadRead(circleId: String, thread: ChatThread, readAtMs: Long = System.currentTimeMillis()): Result<Unit> {
        val path = "circles/$circleId/threads/${thread.id}"
        return try {
            val uid = requireUserId()
            val existing = thread.readReceiptEntries.filterNot { it.startsWith("$uid|") }
            val updated = (existing + "$uid|$readAtMs").takeLast(50)
            db.collection("circles").document(circleId).collection("threads").document(thread.id)
                .update(mapOf("readReceiptEntries" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Could not update read receipt."))
        }
    }

    suspend fun setThreadTyping(circleId: String, thread: ChatThread, isTyping: Boolean): Result<Unit> {
        val path = "circles/$circleId/threads/${thread.id}"
        return try {
            val uid = requireUserId()
            val now = System.currentTimeMillis()
            val activeOthers = thread.typingEntries.filter { entry ->
                val sep = entry.indexOf('|')
                if (sep > 0 && sep < entry.lastIndex) {
                    val entryUid = entry.substring(0, sep)
                    val ts = entry.substring(sep + 1).toLongOrNull() ?: 0L
                    entryUid != uid && now - ts in 0L..10_000L
                } else false
            }
            val updated = if (isTyping) (activeOthers + "$uid|$now").takeLast(30) else activeOthers
            db.collection("circles").document(circleId).collection("threads").document(thread.id)
                .update(mapOf("typingEntries" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Could not update typing state."))
        }
    }

    suspend fun sendMessage(
        circleId: String,
        thread: ChatThread,
        senderName: String,
        senderEmoji: String,
        text: String,
        messageType: ChatMessageType = ChatMessageType.TEXT,
        attachmentTitle: String? = null,
        attachmentSubtitle: String? = null,
        attachmentUrl: String? = null,
        trackId: String? = null,
        mediaPreviewB64: String? = null,
        audioB64: String? = null,
        audioDurationMs: Long? = null,
        replyTo: ChatMessage? = null
    ): Result<String> {
        var path = "circles/$circleId/threads/${thread.id}/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(800).ifBlank {
                when (messageType) {
                    ChatMessageType.PHOTO -> "Shared a photo"
                    ChatMessageType.VOICE -> "Voice message"
                    ChatMessageType.MUSIC -> attachmentTitle ?: "Shared a track"
                    ChatMessageType.LOCATION -> attachmentTitle ?: "Shared a location"
                    ChatMessageType.EVENT -> attachmentTitle ?: "Shared a plan"
                    ChatMessageType.POLL -> attachmentTitle ?: "Shared a poll"
                    ChatMessageType.PLACE -> attachmentTitle ?: "Shared a spot"
                    ChatMessageType.MEMORY -> attachmentTitle ?: "Added a hangout memory"
                    ChatMessageType.FILE -> attachmentTitle ?: "Shared a file"
                    ChatMessageType.TEXT -> ""
                }
            }
            require(cleanText.isNotEmpty()) { "Message cannot be empty." }

            val threadRef = db.collection("circles").document(circleId).collection("threads").document(thread.id)
            val msgRef = threadRef.collection("messages").document()
            path = msgRef.path

            val msgPayload = buildMap<String, Any> {
                put("threadId", thread.id)
                put("circleId", circleId)
                put("senderId", uid)
                put("senderName", senderName.trim().take(50).ifBlank { "Friend" })
                put("senderEmoji", KithIcons.normalizeKey(senderEmoji))
                put("text", cleanText)
                put("messageType", messageType.name)
                attachmentTitle?.trim()?.takeIf { it.isNotBlank() }?.take(100)?.let { put("attachmentTitle", it) }
                attachmentSubtitle?.trim()?.takeIf { it.isNotBlank() }?.take(160)?.let { put("attachmentSubtitle", it) }
                attachmentUrl?.trim()?.takeIf { it.isNotBlank() }?.take(300)?.let { put("attachmentUrl", it) }
                trackId?.trim()?.takeIf { it.isNotBlank() }?.take(40)?.let { put("trackId", it) }
                mediaPreviewB64?.takeIf { it.isNotBlank() }?.take(280_000)?.let { put("mediaPreviewB64", it) }
                audioB64?.takeIf { it.isNotBlank() }?.take(180_000)?.let { put("audioB64", it) }
                audioDurationMs?.takeIf { it >= 0L }?.let { put("audioDurationMs", it) }
                if (replyTo != null) {
                    put("replyToMessageId", replyTo.id)
                    put("replyToSenderName", replyTo.senderName.take(50))
                    put("replyToSnippet", replyTo.text.ifBlank { replyTo.attachmentTitle ?: "Attachment" }.take(160))
                }
                put("reactionEntries", emptyList<String>())
                put("edited", false)
                put("memberUids", (thread.memberUids + uid).distinct().take(50))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val preview = when (messageType) {
                ChatMessageType.MUSIC -> "Track: ${attachmentTitle ?: cleanText}"
                ChatMessageType.LOCATION -> "Check-in: ${attachmentTitle ?: cleanText}"
                ChatMessageType.EVENT -> "Plan: ${attachmentTitle ?: cleanText}"
                ChatMessageType.PHOTO -> "Photo: $cleanText"
                ChatMessageType.VOICE -> "Voice message"
                ChatMessageType.POLL -> "Poll: ${attachmentTitle ?: cleanText}"
                ChatMessageType.PLACE -> "Spot: ${attachmentTitle ?: cleanText}"
                ChatMessageType.MEMORY -> "Memory: ${attachmentTitle ?: cleanText}"
                ChatMessageType.FILE -> "File: ${attachmentTitle ?: cleanText}"
                ChatMessageType.TEXT -> cleanText
            }.take(300)

            val clearedTyping = thread.typingEntries.filterNot { it.startsWith("$uid|") }
            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(
                threadRef,
                mapOf(
                    "lastMessageText" to preview,
                    "lastSenderName" to senderName.trim().take(50).ifBlank { "Friend" },
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "typingEntries" to clearedTyping,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun editMessage(
        circleId: String,
        threadId: String,
        messageId: String,
        newText: String
    ): Result<Unit> {
        val path = "circles/$circleId/threads/$threadId/messages/$messageId"
        return try {
            requireUserId()
            val clean = newText.trim().take(800)
            require(clean.isNotEmpty()) { "Message cannot be empty." }
            db.collection("circles").document(circleId)
                .collection("threads").document(threadId)
                .collection("messages").document(messageId)
                .update(mapOf("text" to clean, "edited" to true, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(
        circleId: String,
        threadId: String,
        messageId: String
    ): Result<Unit> {
        val path = "circles/$circleId/threads/$threadId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("circles").document(circleId)
                .collection("threads").document(threadId)
                .collection("messages").document(messageId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMessageReaction(
        circleId: String,
        threadId: String,
        message: ChatMessage,
        reactionKey: String
    ): Result<Unit> {
        val path = "circles/$circleId/threads/$threadId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val cleanKey = KithIcons.normalizeReactionKey(reactionKey)
            val alreadyHasCanonical = message.reactionEntries.any { existing ->
                val sep = existing.indexOf('|')
                if (sep > 0 && sep < existing.lastIndex) {
                    val existingKey = KithIcons.normalizeReactionKey(existing.substring(0, sep))
                    val existingUid = existing.substring(sep + 1)
                    existingKey == cleanKey && existingUid == uid
                } else false
            }
            val withoutDuplicates = message.reactionEntries.filterNot { existing ->
                val sep = existing.indexOf('|')
                if (sep > 0 && sep < existing.lastIndex) {
                    val existingKey = KithIcons.normalizeReactionKey(existing.substring(0, sep))
                    val existingUid = existing.substring(sep + 1)
                    existingKey == cleanKey && existingUid == uid
                } else false
            }
            val updated = if (alreadyHasCanonical) {
                withoutDuplicates
            } else {
                (withoutDuplicates + "$cleanKey|$uid").distinct().take(150)
            }
            db.collection("circles").document(circleId)
                .collection("threads").document(threadId)
                .collection("messages").document(message.id)
                .update(mapOf("reactionEntries" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun generateInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (1..4).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
        return "KITH-$suffix"
    }

    private fun formatHandle(rawHandle: String, fallbackName: String): String {
        val cleaned = rawHandle.trim().lowercase().replace(Regex("[^a-z0-9_@]"), "")
        val base = when {
            cleaned.startsWith("@") && cleaned.length >= 2 -> cleaned
            cleaned.isNotBlank() -> "@$cleaned"
            else -> "@" + fallbackName.lowercase().replace(Regex("[^a-z0-9_]"), "").ifBlank { "friend" }
        }
        return base.take(30)
    }
}
