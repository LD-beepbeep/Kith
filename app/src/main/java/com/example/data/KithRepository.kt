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
import com.example.data.model.StoryHighlight
import com.example.data.model.StoryHighlightItem
import com.example.data.model.UserAccount
import com.example.ui.theme.KithIcons
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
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

    private suspend fun fetchSpinningSyncSnapshot(
        uid: String,
        existingAccount: UserAccount?
    ): com.example.data.model.SpinningSyncSnapshot {
        val circleIds = buildSet {
            existingAccount?.circleIds?.forEach { if (it.isNotBlank()) add(it) }
            existingAccount?.circleId?.takeIf { it.isNotBlank() }?.let { add(it) }
        }
        if (circleIds.isEmpty()) {
            return com.example.data.model.SpinningSyncSnapshot.resolve(existingAccount, emptyList())
        }
        val existingMembers = withTimeoutOrNull(4_000L) {
            coroutineScope {
                circleIds.map { cid ->
                    async {
                        runCatching {
                            val memberRef = db.collection("circles").document(cid).collection("members").document(uid)
                            val snap = runCatching { memberRef.get(Source.CACHE).await() }.getOrNull()
                                ?.takeIf { it.exists() }
                                ?: memberRef.get().await()
                            if (snap.exists()) {
                                snap.toObject(CircleMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            } else null
                        }.getOrNull()
                    }
                }.awaitAll().filterNotNull()
            }
        }.orEmpty()
        return com.example.data.model.SpinningSyncSnapshot.resolve(existingAccount, existingMembers)
    }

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

    suspend fun syncSpinningTracksToCircle(circleId: String) {
        runCatching {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val userSnap = withTimeoutOrNull(3_000L) {
                runCatching { userRef.get(Source.CACHE).await() }.getOrNull()
                    ?.takeIf { it.exists() }
                    ?: userRef.get().await()
            }
            val account = if (userSnap != null && userSnap.exists()) {
                userSnap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            val spinning = fetchSpinningSyncSnapshot(uid, account)
            if (spinning.hasAny) {
                val updates = spinning.toFirestoreMap() + ("updatedAt" to FieldValue.serverTimestamp())
                withTimeoutOrNull(4_000L) {
                    db.collection("circles").document(circleId).collection("members").document(uid)
                        .update(updates).await()
                }
            }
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
            val spinningSnapshot = fetchSpinningSyncSnapshot(uid, existingAccount)
            val spinningFields = spinningSnapshot.toFirestoreMap()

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
                    "shareExistingInfoWithNewMembers" to true,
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
                putAll(spinningFields)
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
                val userUpdate = buildMap<String, Any> {
                    put("circleId", circleId)
                    put("circleIds", mergedCircleIds)
                    putAll(spinningFields)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(userRef, userUpdate)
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
            val spinningSnapshot = fetchSpinningSyncSnapshot(uid, existingAccount)
            val spinningFields = spinningSnapshot.toFirestoreMap()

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
                    putAll(spinningFields)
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
                val userUpdate = buildMap<String, Any> {
                    put("circleId", circleId)
                    put("circleIds", mergedCircleIds)
                    putAll(spinningFields)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(userRef, userUpdate)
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

            // Read circle preference (standard YES) after joining so backfill respects admin setting
            val shareExistingInfo = runCatching {
                circleRef.get().await().getBoolean("shareExistingInfoWithNewMembers") ?: true
            }.getOrDefault(true)

            // Backfill retroactive access to circle-wide history & group chats (never touches DMs!)
            backfillCircleWideHistoryForMember(circleId, uid, shareExistingInfo)

            Result.success(circleId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun backfillCircleWideHistoryForMember(
        circleId: String,
        memberUid: String,
        shareExistingInfo: Boolean = true
    ): Int {
        val circleRef = db.collection("circles").document(circleId)
        var updatedCount = 0

        if (shareExistingInfo) {
            // 1. Circle-wide media & story collections (allow list permits isCircleMember)
            val directReadableCollections = listOf("moments", "posts", "collectionPhotos", "highlights")
            for (colName in directReadableCollections) {
                runCatching {
                    val snap = circleRef.collection(colName).get().await()
                    val docsToUpdate = snap.documents.filter { doc ->
                        val threadId = doc.getString("threadId")
                        val invitedUids = (doc.get("invitedUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        val existingUids = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        threadId.isNullOrBlank() && invitedUids.isEmpty() && memberUid !in existingUids
                    }
                    updatedCount += batchAddMemberUid(docsToUpdate, memberUid)

                    if (colName == "posts") {
                        val publicPosts = snap.documents.filter { doc ->
                            val tid = doc.getString("threadId")
                            tid.isNullOrBlank()
                        }
                        for (postDoc in publicPosts.take(60)) {
                            runCatching {
                                val comments = postDoc.reference.collection("comments").get().await()
                                val needUpdate = comments.documents.filter { c ->
                                    val uids = (c.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                                    memberUid !in uids
                                }
                                updatedCount += batchAddMemberUid(needUpdate, memberUid)
                            }
                        }
                    } else if (colName == "highlights") {
                        for (hlDoc in snap.documents.take(40)) {
                            runCatching {
                                val items = hlDoc.reference.collection("items").get().await()
                                val needUpdate = items.documents.filter { it ->
                                    val uids = (it.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                                    memberUid !in uids
                                }
                                updatedCount += batchAddMemberUid(needUpdate, memberUid)
                            }
                        }
                    }
                }
            }
        }

        // 2. Group chats (NEVER DMs!). When sharing existing info is ON, join all GROUP chats;
        //    otherwise join only those explicitly marked includeAllMembers = true.
        runCatching {
            val threadQuery = if (shareExistingInfo) {
                circleRef.collection("threads")
                    .whereEqualTo("threadType", ChatThreadType.GROUP.name)
            } else {
                circleRef.collection("threads")
                    .whereEqualTo("threadType", ChatThreadType.GROUP.name)
                    .whereEqualTo("includeAllMembers", true)
            }
            val groupThreads = threadQuery.get().await()
            val joinedThreadIds = groupThreads.documents.map { it.id }.toSet()
            val threadsToJoin = groupThreads.documents.filter { doc ->
                val existingUids = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                memberUid !in existingUids
            }
            updatedCount += batchAddMemberUid(threadsToJoin, memberUid)

            // Backfill messages inside every group thread the member now belongs to
            for (threadDoc in groupThreads.documents.take(40)) {
                runCatching {
                    val msgs = threadDoc.reference.collection("messages").limit(200L).get().await()
                    val msgsToUpdate = msgs.documents.filter { msg ->
                        val existingUids = (msg.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        memberUid !in existingUids
                    }
                    updatedCount += batchAddMemberUid(msgsToUpdate, memberUid)
                }
            }

            if (shareExistingInfo || joinedThreadIds.isNotEmpty()) {
                // Best-effort sync on planning collections; skips safely if mixed restricted docs exist
                for (planCol in listOf("events", "polls", "places", "bucketList", "countdowns")) {
                    runCatching {
                        val snap = circleRef.collection(planCol).get().await()
                        val docs = snap.documents.filter { doc ->
                            val tid = doc.getString("threadId")
                            val invitedUids = (doc.get("invitedUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                            val existingUids = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                            val isCircleWide = tid.isNullOrBlank() && invitedUids.isEmpty()
                            val inSharedGroup = tid != null && tid in joinedThreadIds
                            ((shareExistingInfo && isCircleWide) || inSharedGroup) && memberUid !in existingUids
                        }
                        updatedCount += batchAddMemberUid(docs, memberUid)
                    }
                }
            }
        }
        return updatedCount
    }

    private suspend fun batchAddMemberUid(
        docs: List<com.google.firebase.firestore.DocumentSnapshot>,
        memberUid: String
    ): Int {
        var count = 0
        for (chunk in docs.chunked(200)) {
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
            count += chunk.size
        }
        return count
    }

    private suspend fun batchSetMemberUids(
        docs: List<com.google.firebase.firestore.DocumentSnapshot>,
        targetUids: List<String>
    ): Int {
        var count = 0
        for (chunk in docs.chunked(150)) {
            val b = db.batch()
            chunk.forEach { doc ->
                b.update(
                    doc.reference,
                    mapOf(
                        "memberUids" to targetUids,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            b.commit().await()
            count += chunk.size
        }
        return count
    }

    /**
     * Run by existing circle members when opening a circle, when a new member joins, or when
     * an admin taps "Sync existing info now" so new members receive access to all circle-wide
     * historical polls, events, places, bucket list items, countdowns, posts, comments, stories,
     * collection photos, highlights, group chats, and group messages (never DMs or invitedUids events).
     */
    suspend fun syncCircleWideHistoryForMembers(circle: Circle): Int {
        val uid = auth.currentUser?.uid ?: return 0
        if (uid !in circle.memberUids) return 0
        val shareAll = circle.shareExistingInfoWithNewMembers
        val targetUids = circle.memberUids.distinct().take(50)
        val targetSet = targetUids.toSet()
        val circleRef = db.collection("circles").document(circle.id)
        var syncedCount = 0

        if (shareAll) {
            // 1. Circle-wide plans, polls, spots, bucket list, countdowns
            val audienceScopedCollections = listOf("events", "polls", "places", "bucketList", "countdowns")
            for (colName in audienceScopedCollections) {
                runCatching {
                    val snap = circleRef.collection(colName)
                        .whereArrayContains("memberUids", uid)
                        .limit(150L)
                        .get()
                        .await()
                    val docsToUpdate = snap.documents.filter { doc ->
                        val threadId = doc.getString("threadId")
                        val invitedUids = (doc.get("invitedUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        val existingUids = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet()
                        threadId.isNullOrBlank() && invitedUids.isEmpty() && !existingUids.containsAll(targetSet)
                    }
                    syncedCount += batchSetMemberUids(docsToUpdate, targetUids)

                    if (colName == "bucketList") {
                        snap.documents.filter { it.getString("threadId").isNullOrBlank() }.take(40).forEach { itemDoc ->
                            runCatching {
                                val photos = itemDoc.reference.collection("photos").get().await()
                                val need = photos.documents.filter { p ->
                                    val existing = (p.get("memberUids") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet()
                                    !existing.containsAll(targetSet)
                                }
                                syncedCount += batchSetMemberUids(need, targetUids)
                            }
                        }
                    }
                }
            }

            // 2. Circle-wide stories, posts (+ comments), collection photos, highlights (+ items)
            for (colName in listOf("moments", "posts", "collectionPhotos", "highlights")) {
                runCatching {
                    val snap = circleRef.collection(colName)
                        .limit(150L)
                        .get()
                        .await()
                    val docsToUpdate = snap.documents.filter { doc ->
                        val threadId = doc.getString("threadId")
                        val invitedUids = (doc.get("invitedUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        val existingUids = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet()
                        threadId.isNullOrBlank() && invitedUids.isEmpty() && !existingUids.containsAll(targetSet)
                    }
                    syncedCount += batchSetMemberUids(docsToUpdate, targetUids)

                    if (colName == "posts") {
                        snap.documents.filter { it.getString("threadId").isNullOrBlank() }.take(60).forEach { postDoc ->
                            runCatching {
                                val comments = postDoc.reference.collection("comments").get().await()
                                val need = comments.documents.filter { c ->
                                    val existing = (c.get("memberUids") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet()
                                    !existing.containsAll(targetSet)
                                }
                                syncedCount += batchSetMemberUids(need, targetUids)
                            }
                        }
                    } else if (colName == "highlights") {
                        snap.documents.take(40).forEach { hlDoc ->
                            runCatching {
                                val items = hlDoc.reference.collection("items").get().await()
                                val need = items.documents.filter { it ->
                                    val existing = (it.get("memberUids") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet()
                                    !existing.containsAll(targetSet)
                                }
                                syncedCount += batchSetMemberUids(need, targetUids)
                            }
                        }
                    }
                }
            }
        }

        // 3. GROUP threads (+ their messages) — NEVER DMs!
        runCatching {
            val threadQuery = if (shareAll) {
                circleRef.collection("threads")
                    .whereEqualTo("threadType", ChatThreadType.GROUP.name)
            } else {
                circleRef.collection("threads")
                    .whereEqualTo("threadType", ChatThreadType.GROUP.name)
                    .whereEqualTo("includeAllMembers", true)
            }
            val groupThreads = threadQuery.get().await()
            val threadsToUpdate = groupThreads.documents.filter { doc ->
                val existingUids = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet()
                !existingUids.containsAll(targetSet)
            }
            syncedCount += batchSetMemberUids(threadsToUpdate, targetUids)

            groupThreads.documents.take(40).forEach { threadDoc ->
                runCatching {
                    val msgs = threadDoc.reference.collection("messages").limit(200L).get().await()
                    val need = msgs.documents.filter { m ->
                        val existing = (m.get("memberUids") as? List<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet()
                        !existing.containsAll(targetSet)
                    }
                    syncedCount += batchSetMemberUids(need, targetUids)
                }
            }
        }

        return syncedCount
    }

    suspend fun updateShareExistingInfo(circle: Circle, share: Boolean): Result<Unit> {
        val path = "circles/${circle.id}"
        return try {
            val uid = requireUserId()
            require(circle.isAdmin(uid)) { "Only circle admins can change this setting." }
            db.collection("circles").document(circle.id)
                .update(
                    mapOf(
                        "shareExistingInfoWithNewMembers" to share,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            if (share) {
                syncCircleWideHistoryForMembers(circle.copy(shareExistingInfoWithNewMembers = true))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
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
        updateBirthday: Boolean = false,
        socialLinks: List<String>? = null
    ): Result<Unit> {
        var path = "circles/$circleId/members"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(50).ifBlank { "Friend" }
            val cleanHandle = formatHandle(handle, cleanName)
            val cleanBio = bio.trim().take(150)
            val cleanIcon = KithIcons.normalizeKey(avatarEmoji)
            val cleanInterests = interests.map { it.trim().take(28) }.filter { it.isNotBlank() }.distinct().take(20)
            val cleanGenres = musicGenres.map { it.trim().take(28) }.filter { it.isNotBlank() }.distinct().take(16)
            val cleanArtists = topArtists.map { it.trim().take(40) }.filter { it.isNotBlank() }.distinct().take(16)
            val cleanSocials = socialLinks?.map { it.trim().take(140) }?.filter { it.isNotBlank() }?.distinct()?.take(20)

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
                if (cleanSocials != null) put("socialLinks", cleanSocials)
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
                if (cleanSocials != null) put("socialLinks", cleanSocials)
                put("updatedAt", FieldValue.serverTimestamp())
            }

            // Read all circleIds so profile changes stay unified across every circle the user belongs to
            val userSnap = runCatching { userRef.get().await() }.getOrNull()
            val allCircleIds = buildSet {
                add(circleId)
                (userSnap?.get("circleIds") as? List<*>)?.filterIsInstance<String>()?.forEach { if (it.isNotBlank()) add(it) }
                userSnap?.getString("circleId")?.takeIf { it.isNotBlank() }?.let { add(it) }
            }

            val batch = db.batch()
            batch.update(userRef, userUpdates)
            batch.update(memberRef, memberUpdates)
            batch.commit().await()

            // Propagate profile updates to every other circle best-effort
            val otherCircles = allCircleIds.filter { it != circleId }
            if (otherCircles.isNotEmpty()) {
                val crossBatch = db.batch()
                otherCircles.forEach { otherId ->
                    val otherMemberRef = db.collection("circles").document(otherId).collection("members").document(uid)
                    crossBatch.update(otherMemberRef, memberUpdates)
                }
                runCatching { crossBatch.commit().await() }
            }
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

    suspend fun updateMyDailySong(
        circleId: String,
        entry: com.example.data.model.DailySongEntry?,
        existingMember: CircleMember? = null
    ): Result<Unit> {
        var path = "circles/$circleId/members"
        return try {
            val uid = requireUserId()
            val ref = db.collection("circles").document(circleId).collection("members").document(uid)
            path = ref.path
            val existingHistory: List<String>
            val existingLegacy: String?
            if (existingMember != null) {
                existingHistory = existingMember.dailySongHistory
                existingLegacy = existingMember.dailySongEntry
            } else {
                val currentSnap = runCatching { ref.get(Source.CACHE).await() }.getOrNull()
                    ?.takeIf { it.exists() }
                    ?: withTimeoutOrNull(2_000L) { runCatching { ref.get().await() }.getOrNull() }
                existingHistory = (currentSnap?.get("dailySongHistory") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                existingLegacy = currentSnap?.getString("dailySongEntry")
            }
            val mergedHistory = com.example.data.model.DailySongEntry.mergeHistory(
                existingRaw = existingHistory,
                existingLegacy = existingLegacy,
                newEntry = entry,
                maxDays = 3
            )
            val updates = if (entry != null) {
                mapOf(
                    "dailySongEntry" to entry.encode(),
                    "dailySongHistory" to mergedHistory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "dailySongEntry" to FieldValue.delete(),
                    "dailySongHistory" to mergedHistory,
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
            val userSnap = runCatching { userRef.get().await() }.getOrNull()
            val allCircleIds = buildSet {
                add(circleId)
                (userSnap?.get("circleIds") as? List<*>)?.filterIsInstance<String>()?.forEach { if (it.isNotBlank()) add(it) }
                userSnap?.getString("circleId")?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
            val batch = db.batch()
            batch.update(ref, updates)
            batch.update(userRef, mapOf("shareBattery" to shareBattery, "updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()
            val otherCircles = allCircleIds.filter { it != circleId }
            if (otherCircles.isNotEmpty()) {
                val crossBatch = db.batch()
                otherCircles.forEach { otherId ->
                    crossBatch.update(
                        db.collection("circles").document(otherId).collection("members").document(uid),
                        updates
                    )
                }
                runCatching { crossBatch.commit().await() }
            }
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
                }).take(5).map { it.encode() }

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

    /**
     * Updates the user's location pin across every circle they belong to
     * without overwriting any custom status note, and records a deduplicated
     * automatic check-in entry so recent automatic visits appear in the location sheet.
     */
    suspend fun updateLocationAcrossAllCircles(
        circleId: String?,
        locationLabel: String,
        latitude: Double,
        longitude: Double
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val userSnap = runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
            val allCircleIds = buildSet {
                if (!circleId.isNullOrBlank()) add(circleId)
                (userSnap?.get("circleIds") as? List<*>)?.filterIsInstance<String>()?.forEach { if (it.isNotBlank()) add(it) }
                userSnap?.getString("circleId")?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
            if (allCircleIds.isEmpty()) return Result.success(Unit)
            val cleanLabel = locationLabel.trim().take(80).ifBlank { "Nearby" }
            val clampedLat = latitude.coerceIn(-90.0, 90.0)
            val clampedLng = longitude.coerceIn(-180.0, 180.0)
            val nowMs = System.currentTimeMillis()
            val autoEntry = CheckInHistoryEntry(
                label = cleanLabel,
                latitude = clampedLat,
                longitude = clampedLng,
                epochMs = nowMs,
                note = CheckInHistoryEntry.AUTO_CHECKIN_NOTE
            )
            var succeededCount = 0
            var primaryError: Exception? = null
            var lastError: Exception? = null
            allCircleIds.forEach { cid ->
                runCatching {
                    val memberRef = db.collection("circles").document(cid).collection("members").document(uid)
                    val existingHistory = runCatching {
                        val snap = memberRef.get().await()
                        (snap.get("checkInHistory") as? List<*>)?.filterIsInstance<String>()
                            ?.mapNotNull { CheckInHistoryEntry.decode(it) }
                            ?: emptyList()
                    }.getOrDefault(emptyList())
                    val mergedHistory = mergeAutoCheckInHistory(existingHistory, autoEntry, nowMs)
                        .map { it.encode() }
                    val updates = mapOf<String, Any>(
                        "locationSharing" to true,
                        "locationLabel" to cleanLabel,
                        "latitude" to clampedLat,
                        "longitude" to clampedLng,
                        "checkInHistory" to mergedHistory,
                        "locationUpdatedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    memberRef.update(updates).await()
                }.onSuccess {
                    succeededCount++
                }.onFailure { err ->
                    KithDiagnostics.recordError("LocationSync", "Failed updating circle $cid", err)
                    if (err is Exception) {
                        lastError = err
                        if (cid == circleId) primaryError = err
                    }
                }
            }
            when {
                primaryError != null -> Result.failure(primaryError)
                succeededCount == 0 && lastError != null -> Result.failure(lastError)
                else -> Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/locationSync")
            Result.failure(e)
        }
    }

    internal fun mergeAutoCheckInHistory(
        existing: List<CheckInHistoryEntry>,
        incoming: CheckInHistoryEntry,
        nowMs: Long,
        sameSpotWindowMs: Long = 30 * 60_000L,
        sameSpotRadiusMeters: Double = 150.0,
        maxEntries: Int = 5
    ): List<CheckInHistoryEntry> = Companion.mergeAutoCheckInHistory(
        existing = existing,
        incoming = incoming,
        nowMs = nowMs,
        sameSpotWindowMs = sameSpotWindowMs,
        sameSpotRadiusMeters = sameSpotRadiusMeters,
        maxEntries = maxEntries
    )

    companion object {
        internal fun mergeAutoCheckInHistory(
            existing: List<CheckInHistoryEntry>,
            incoming: CheckInHistoryEntry,
            nowMs: Long,
            sameSpotWindowMs: Long = 30 * 60_000L,
            sameSpotRadiusMeters: Double = 150.0,
            maxEntries: Int = 5
        ): List<CheckInHistoryEntry> {
            val sorted = existing.sortedByDescending { it.epochMs }
            val latest = sorted.firstOrNull()
            if (latest != null) {
                val ageMs = (nowMs - latest.epochMs).coerceAtLeast(0L)
                val sameLabel = latest.label.equals(incoming.label, ignoreCase = true)
                val distanceM = haversineMeters(
                    latest.latitude, latest.longitude,
                    incoming.latitude, incoming.longitude
                )
                if ((sameLabel || distanceM <= sameSpotRadiusMeters) && ageMs < sameSpotWindowMs) {
                    // Refresh timestamp on the latest automatic entry without spamming duplicate rows.
                    if (latest.isAuto()) {
                        return (listOf(incoming) + sorted.drop(1)).take(maxEntries)
                    }
                    // Keep a recent manual check-in intact.
                    return sorted.take(maxEntries)
                }
            }
            val cleaned = sorted.filterNot {
                it.isAuto() &&
                    it.label.equals(incoming.label, ignoreCase = true) &&
                    (nowMs - it.epochMs).coerceAtLeast(0L) < sameSpotWindowMs
            }
            return (listOf(incoming) + cleaned).take(maxEntries)
        }

        private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6_371_000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
                kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
                kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
            return r * 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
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
        videoUrl: String? = null,
        videoDurationMs: Long? = null,
        audioB64: String? = null,
        audioDurationMs: Long? = null,
        trackTitle: String? = null,
        trackArtist: String? = null,
        spotifyUrl: String? = null,
        locationLabel: String? = null,
        circleMemberUids: List<String>,
        trackArtUrl: String? = null,
        overlayText: String? = null,
        overlayX: Float = 0.5f,
        overlayY: Float = 0.45f,
        overlayScale: Float = 1f,
        musicX: Float = 0.5f,
        musicY: Float = 0.84f,
        musicScale: Float = 1f,
        locationX: Float = 0.5f,
        locationY: Float = 0.22f,
        locationScale: Float = 1f,
        mediaZoom: Float = 1f,
        mediaPanX: Float = 0f,
        mediaPanY: Float = 0f,
        pollQuestion: String? = null,
        pollOptions: List<String> = emptyList(),
        pollX: Float = 0.5f,
        pollY: Float = 0.56f,
        pollScale: Float = 1f,
        ratingPrompt: String? = null,
        ratingX: Float = 0.5f,
        ratingY: Float = 0.68f,
        ratingScale: Float = 1f
    ): Result<String> {
        var path = "circles/$circleId/moments"
        return try {
            val uid = requireUserId()
            val ref = db.collection("circles").document(circleId).collection("moments").document()
            path = ref.path
            val cleanPollOpts = pollOptions.map { it.trim().take(48) }.filter { it.isNotBlank() }.take(4)
            val payload = buildMap<String, Any> {
                put("circleId", circleId)
                put("authorId", uid)
                put("authorName", authorName.trim().take(50).ifBlank { "Friend" })
                put("authorEmoji", KithIcons.normalizeKey(authorEmoji))
                put("mediaType", mediaType.name)
                put("caption", caption.trim().take(300))
                mediaPreviewB64?.takeIf { it.isNotBlank() }?.take(280_000)?.let { put("mediaPreviewB64", it) }
                videoUrl?.trim()?.takeIf { it.startsWith("https://") }?.take(400)?.let { put("videoUrl", it) }
                videoDurationMs?.takeIf { it >= 0L }?.let { put("videoDurationMs", it) }
                audioB64?.takeIf { it.isNotBlank() }?.take(180_000)?.let { put("audioB64", it) }
                audioDurationMs?.takeIf { it >= 0L }?.let { put("audioDurationMs", it) }
                trackTitle?.trim()?.takeIf { it.isNotBlank() }?.take(100)?.let { put("trackTitle", it) }
                trackArtist?.trim()?.takeIf { it.isNotBlank() }?.take(80)?.let { put("trackArtist", it) }
                spotifyUrl?.trim()?.takeIf { it.isNotBlank() }?.take(300)?.let { put("spotifyUrl", it) }
                trackArtUrl?.trim()?.takeIf { it.isNotBlank() }?.take(400)?.let { put("trackArtUrl", it) }
                overlayText?.trim()?.takeIf { it.isNotBlank() }?.take(160)?.let { put("overlayText", it) }
                put("overlayX", overlayX.finiteIn(0f, 1f, 0.5f).toDouble())
                put("overlayY", overlayY.finiteIn(0f, 1f, 0.45f).toDouble())
                put("overlayScale", overlayScale.finiteIn(0.55f, 2.2f, 1f).toDouble())
                put("musicX", musicX.finiteIn(0f, 1f, 0.5f).toDouble())
                put("musicY", musicY.finiteIn(0f, 1f, 0.84f).toDouble())
                put("musicScale", musicScale.finiteIn(0.55f, 2.2f, 1f).toDouble())
                locationLabel?.trim()?.takeIf { it.isNotBlank() }?.take(80)?.let { put("locationLabel", it) }
                put("locationX", locationX.finiteIn(0f, 1f, 0.5f).toDouble())
                put("locationY", locationY.finiteIn(0f, 1f, 0.22f).toDouble())
                put("locationScale", locationScale.finiteIn(0.55f, 2.2f, 1f).toDouble())
                put("mediaZoom", mediaZoom.finiteIn(1f, 3f, 1f).toDouble())
                put("mediaPanX", mediaPanX.finiteIn(-1f, 1f, 0f).toDouble())
                put("mediaPanY", mediaPanY.finiteIn(-1f, 1f, 0f).toDouble())
                if (!pollQuestion.isNullOrBlank() && cleanPollOpts.size >= 2) {
                    put("pollQuestion", pollQuestion.trim().take(140))
                    put("pollOptions", cleanPollOpts)
                    put("pollVoteEntries", emptyList<String>())
                    put("pollX", pollX.finiteIn(0f, 1f, 0.5f).toDouble())
                    put("pollY", pollY.finiteIn(0f, 1f, 0.56f).toDouble())
                    put("pollScale", pollScale.finiteIn(0.55f, 2.2f, 1f).toDouble())
                }
                ratingPrompt?.trim()?.takeIf { it.isNotBlank() }?.take(120)?.let { prompt ->
                    put("ratingPrompt", prompt)
                    put("ratingEntries", emptyList<String>())
                    put("ratingX", ratingX.finiteIn(0f, 1f, 0.5f).toDouble())
                    put("ratingY", ratingY.finiteIn(0f, 1f, 0.68f).toDouble())
                    put("ratingScale", ratingScale.finiteIn(0.55f, 2.2f, 1f).toDouble())
                }
                put("viewedByUids", listOf(uid))
                put("reactionEntries", emptyList<String>())
                put("expiresAtEpochMs", System.currentTimeMillis() + 86_400_000L)
                put("memberUids", (circleMemberUids + uid).distinct().take(50))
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

    suspend fun updateMomentVideoUrl(circleId: String, momentId: String, videoUrl: String): Result<Unit> {
        val path = "circles/$circleId/moments/$momentId"
        return try {
            requireUserId()
            db.collection("circles").document(circleId).collection("moments").document(momentId)
                .update(
                    mapOf(
                        "videoUrl" to videoUrl.trim().take(400),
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

    suspend fun voteMomentPoll(circleId: String, moment: MomentItem, optionIndex: Int): Result<Unit> {
        val path = "circles/$circleId/moments/${moment.id}"
        return try {
            val uid = requireUserId()
            if (optionIndex !in moment.pollOptions.indices) return Result.success(Unit)
            val updated = MomentItem.updatePollVoteEntries(moment.pollVoteEntries, uid, optionIndex)
            db.collection("circles").document(circleId).collection("moments").document(moment.id)
                .update(mapOf("pollVoteEntries" to updated, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rateMoment(circleId: String, moment: MomentItem, stars: Int): Result<Unit> {
        val path = "circles/$circleId/moments/${moment.id}"
        return try {
            val uid = requireUserId()
            val updated = MomentItem.updateRatingEntries(moment.ratingEntries, uid, stars)
            db.collection("circles").document(circleId).collection("moments").document(moment.id)
                .update(mapOf("ratingEntries" to updated, "updatedAt" to FieldValue.serverTimestamp()))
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
        extraPhotoPayloads: List<String> = emptyList(),
        videoUrl: String? = null,
        audioB64: String? = null,
        audioDurationMs: Long? = null,
        uploadStatus: String? = null,
        trackTitle: String? = null,
        trackArtist: String? = null,
        spotifyUrl: String? = null,
        trackId: String? = null,
        trackArtUrl: String? = null,
        locationLabel: String? = null,
        mediaZoom: Float = 1f,
        mediaPanX: Float = 0f,
        mediaPanY: Float = 0f,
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
                val cleanExtras = extraPhotoPayloads.map { it.trim() }.filter { it.isNotBlank() }.take(5)
                if (cleanExtras.isNotEmpty()) put("extraPhotoPayloads", cleanExtras)
                compressedMedia?.localVideoPath?.takeIf { it.isNotBlank() }?.take(300)?.let { put("localVideoPath", it) }
                videoUrl?.trim()?.takeIf { it.isNotBlank() }?.take(400)?.let { put("videoUrl", it) }
                compressedMedia?.durationMs?.takeIf { it > 0L }?.let { put("videoDurationMs", it) }
                audioB64?.takeIf { it.isNotBlank() }?.take(180_000)?.let { put("audioB64", it) }
                audioDurationMs?.takeIf { it > 0L }?.let { put("audioDurationMs", it) }
                put("uploadStatus", resolvedStatus)
                if (expiresAtEpochMs > 0L) put("expiresAtEpochMs", expiresAtEpochMs)
                trackTitle?.trim()?.takeIf { it.isNotBlank() }?.take(100)?.let { put("trackTitle", it) }
                trackArtist?.trim()?.takeIf { it.isNotBlank() }?.take(80)?.let { put("trackArtist", it) }
                spotifyUrl?.trim()?.takeIf { it.isNotBlank() }?.take(300)?.let { put("spotifyUrl", it) }
                trackId?.trim()?.takeIf { it.isNotBlank() }?.take(40)?.let { put("trackId", it) }
                trackArtUrl?.trim()?.takeIf { it.isNotBlank() }?.take(400)?.let { put("trackArtUrl", it) }
                locationLabel?.trim()?.takeIf { it.isNotBlank() }?.take(80)?.let { put("locationLabel", it) }
                put("mediaZoom", mediaZoom.coerceIn(1f, 3f).toDouble())
                put("mediaPanX", mediaPanX.coerceIn(-1f, 1f).toDouble())
                put("mediaPanY", mediaPanY.coerceIn(-1f, 1f).toDouble())
                put("likedByUids", emptyList<String>())
                put("viewedByUids", listOf(uid))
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
                put("edited", true)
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

    suspend fun markPostViewed(circleId: String, post: FeedPost): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (uid in post.viewedByUids) return Result.success(Unit)
        val path = "circles/$circleId/posts/${post.id}"
        return try {
            db.collection("circles").document(circleId).collection("posts").document(post.id)
                .update(
                    mapOf(
                        "viewedByUids" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(Unit)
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
        memberUids: List<String>,
        includeAllMembers: Boolean = false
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
                put("includeAllMembers", includeAllMembers)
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
        memberUids: List<String>? = null,
        includeAllMembers: Boolean? = null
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
                includeAllMembers?.let { put("includeAllMembers", it) }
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

    // --- Profile Story Highlights ---

    fun observeHighlights(circleId: String, currentUserId: String): Flow<List<StoryHighlight>> = callbackFlow {
        val reg = db.collection("circles").document(circleId).collection("highlights")
            .whereArrayContains("memberUids", currentUserId)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { doc ->
                    doc.toObject(StoryHighlight::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }?.sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun loadHighlightItems(circleId: String, highlightId: String): Result<List<StoryHighlightItem>> {
        val path = "circles/$circleId/highlights/$highlightId/items"
        return try {
            val uid = requireUserId()
            val snap = db.collection("circles").document(circleId)
                .collection("highlights").document(highlightId)
                .collection("items")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            val items = snap.documents.mapNotNull { doc ->
                doc.toObject(StoryHighlightItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.sortedBy { it.savedAtEpochMs }
            Result.success(items)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun saveHighlight(
        circleId: String,
        memberUids: List<String>,
        existingHighlight: StoryHighlight?,
        name: String,
        keptExistingItemIds: List<String>,
        addedMoments: List<MomentItem>,
        customCoverPhotoB64: String? = null
    ): Result<String> {
        var path = "circles/$circleId/highlights"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(36)
            require(cleanName.isNotEmpty()) { "Please enter a highlight name." }
            val highlightsCol = db.collection("circles").document(circleId).collection("highlights")
            val highlightRef = if (existingHighlight != null) {
                highlightsCol.document(existingHighlight.id)
            } else {
                highlightsCol.document()
            }
            path = highlightRef.path
            val itemsCol = highlightRef.collection("items")
            val normalizedMembers = (memberUids + uid).distinct().take(50)

            // Determine removed existing items if editing
            val existingIds = existingHighlight?.momentIds.orEmpty()
            val removedIds = existingIds.filterNot { it in keptExistingItemIds }

            val batch = db.batch()
            val nowMs = System.currentTimeMillis()
            addedMoments.forEachIndexed { idx, m ->
                val itemRef = itemsCol.document(m.id)
                val itemPayload = buildMap<String, Any> {
                    put("highlightId", highlightRef.id)
                    put("circleId", circleId)
                    put("ownerId", uid)
                    put("mediaType", m.mediaType)
                    put("caption", m.caption.take(300))
                    m.mediaPreviewB64?.takeIf { it.isNotBlank() }?.let { put("mediaPreviewB64", it.take(280_000)) }
                    m.videoUrl?.takeIf { it.isNotBlank() }?.let { put("videoUrl", it.take(400)) }
                    m.videoDurationMs?.takeIf { it >= 0L }?.let { put("videoDurationMs", it) }
                    m.audioB64?.takeIf { it.isNotBlank() }?.let { put("audioB64", it.take(180_000)) }
                    m.audioDurationMs?.takeIf { it >= 0L }?.let { put("audioDurationMs", it) }
                    m.trackTitle?.takeIf { it.isNotBlank() }?.let { put("trackTitle", it.take(100)) }
                    m.trackArtist?.takeIf { it.isNotBlank() }?.let { put("trackArtist", it.take(80)) }
                    m.spotifyUrl?.takeIf { it.isNotBlank() }?.let { put("spotifyUrl", it.take(300)) }
                    m.trackId?.takeIf { it.isNotBlank() }?.let { put("trackId", it.take(40)) }
                    m.trackArtUrl?.takeIf { it.isNotBlank() }?.let { put("trackArtUrl", it.take(400)) }
                    m.overlayText?.takeIf { it.isNotBlank() }?.let { put("overlayText", it.take(160)) }
                    put("overlayX", m.overlayX.finiteIn(0f, 1f, 0.5f).toDouble())
                    put("overlayY", m.overlayY.finiteIn(0f, 1f, 0.45f).toDouble())
                    put("overlayScale", m.overlayScale.finiteIn(0.55f, 2.2f, 1f).toDouble())
                    put("musicX", m.musicX.finiteIn(0f, 1f, 0.5f).toDouble())
                    put("musicY", m.musicY.finiteIn(0f, 1f, 0.84f).toDouble())
                    put("musicScale", m.musicScale.finiteIn(0.55f, 2.2f, 1f).toDouble())
                    m.locationLabel?.takeIf { it.isNotBlank() }?.let { put("locationLabel", it.take(80)) }
                    put("locationX", m.locationX.finiteIn(0f, 1f, 0.5f).toDouble())
                    put("locationY", m.locationY.finiteIn(0f, 1f, 0.22f).toDouble())
                    put("locationScale", m.locationScale.finiteIn(0.55f, 2.2f, 1f).toDouble())
                    put("mediaZoom", m.mediaZoom.finiteIn(1f, 3f, 1f).toDouble())
                    put("mediaPanX", m.mediaPanX.finiteIn(-1f, 1f, 0f).toDouble())
                    put("mediaPanY", m.mediaPanY.finiteIn(-1f, 1f, 0f).toDouble())
                    if (m.hasPoll()) {
                        put("pollQuestion", m.pollQuestion!!.trim().take(140))
                        put("pollOptions", m.pollOptions.map { it.trim().take(48) }.filter { it.isNotBlank() }.take(4))
                        put("pollVoteEntries", m.pollVoteEntries.take(200))
                        put("pollX", m.pollX.finiteIn(0f, 1f, 0.5f).toDouble())
                        put("pollY", m.pollY.finiteIn(0f, 1f, 0.56f).toDouble())
                        put("pollScale", m.pollScale.finiteIn(0.55f, 2.2f, 1f).toDouble())
                    }
                    if (m.hasRating()) {
                        put("ratingPrompt", m.ratingPrompt!!.trim().take(120))
                        put("ratingEntries", m.ratingEntries.take(200))
                        put("ratingX", m.ratingX.finiteIn(0f, 1f, 0.5f).toDouble())
                        put("ratingY", m.ratingY.finiteIn(0f, 1f, 0.68f).toDouble())
                        put("ratingScale", m.ratingScale.finiteIn(0.55f, 2.2f, 1f).toDouble())
                    }
                    put("savedAtEpochMs", (m.createdAt?.toDate()?.time ?: (nowMs + idx)).coerceAtLeast(1L))
                    put("memberUids", normalizedMembers)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(itemRef, itemPayload)
            }
            removedIds.forEach { rid ->
                batch.delete(itemsCol.document(rid))
            }

            val allMomentIds = (keptExistingItemIds + addedMoments.map { it.id }).distinct().take(30)
            val coverB64 = customCoverPhotoB64?.takeIf { it.isNotBlank() }
                ?: existingHighlight?.coverPhotoB64?.takeIf { it.isNotBlank() }
                ?: addedMoments.firstOrNull { !it.mediaPreviewB64.isNullOrBlank() }?.mediaPreviewB64
            if (existingHighlight == null) {
                val payload = buildMap<String, Any> {
                    put("circleId", circleId)
                    put("ownerId", uid)
                    put("name", cleanName)
                    if (!coverB64.isNullOrBlank()) put("coverPhotoB64", coverB64.take(240_000))
                    put("itemCount", allMomentIds.size.toLong())
                    put("momentIds", allMomentIds)
                    put("memberUids", normalizedMembers)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(highlightRef, payload)
            } else {
                val updates = buildMap<String, Any> {
                    put("name", cleanName)
                    if (!coverB64.isNullOrBlank()) put("coverPhotoB64", coverB64.take(240_000))
                    put("itemCount", allMomentIds.size.toLong())
                    put("momentIds", allMomentIds)
                    put("memberUids", normalizedMembers)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(highlightRef, updates)
            }
            batch.commit().await()
            Result.success(highlightRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHighlight(circleId: String, highlightId: String): Result<Unit> {
        val path = "circles/$circleId/highlights/$highlightId"
        return try {
            val highlightRef = db.collection("circles").document(circleId)
                .collection("highlights").document(highlightId)
            val itemsSnap = runCatching { highlightRef.collection("items").get().await() }.getOrNull()
            val batch = db.batch()
            itemsSnap?.documents?.forEach { batch.delete(it.reference) }
            batch.delete(highlightRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun Float.finiteIn(min: Float, max: Float, fallback: Float): Float =
        if (this.isFinite()) this.coerceIn(min, max) else fallback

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
