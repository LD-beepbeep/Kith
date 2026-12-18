package com.example.data

import android.content.Context
import com.example.R
import com.example.data.model.ChatMessage
import com.example.data.model.ChatMessageType
import com.example.data.model.ChatThread
import com.example.data.model.ChatThreadType
import com.example.data.model.Circle
import com.example.data.model.CircleMember
import com.example.data.model.Club
import com.example.data.model.CollectionPhoto
import com.example.data.model.FeedPost
import com.example.data.model.Invite
import com.example.data.model.MomentItem
import com.example.data.model.MomentMediaType
import com.example.data.model.PostComment
import com.example.data.model.PostCommentType
import com.example.data.model.PostMediaType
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
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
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
                .whereArrayContains("memberUids", currentUserId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CircleMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .logFirestoreErrors(path, OperationType.LIST, uid)
        )
    }

    fun observeClubs(circleId: String, currentUserId: String): Flow<List<Club>> = flow {
        val uid = requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/clubs"
        emitAll(
            db.collection("circles").document(circleId)
                .collection("clubs")
                .whereArrayContains("memberUids", currentUserId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Club::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .logFirestoreErrors(path, OperationType.LIST, uid)
        )
    }

    fun observeMoments(circleId: String, currentUserId: String): Flow<List<MomentItem>> = flow {
        val uid = requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/moments"
        emitAll(
            db.collection("circles").document(circleId)
                .collection("moments")
                .whereArrayContains("memberUids", currentUserId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MomentItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(path, OperationType.LIST, uid)
        )
    }

    fun observePosts(circleId: String, currentUserId: String): Flow<List<FeedPost>> = flow {
        val uid = requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/posts"
        emitAll(
            db.collection("circles").document(circleId)
                .collection("posts")
                .whereArrayContains("memberUids", currentUserId)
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
                .whereArrayContains("memberUids", currentUserId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(path, OperationType.LIST, uid)
        )
    }

    fun observeCollectionPhotos(circleId: String, currentUserId: String): Flow<List<CollectionPhoto>> = flow {
        val uid = requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/collectionPhotos"
        emitAll(
            db.collection("circles").document(circleId)
                .collection("collectionPhotos")
                .whereArrayContains("memberUids", currentUserId)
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

    fun observeMessages(circleId: String, threadId: String, currentUserId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        check(uid == currentUserId)
        val path = "circles/$circleId/threads/$threadId/messages"
        emitAll(
            db.collection("circles").document(circleId)
                .collection("threads").document(threadId)
                .collection("messages")
                .whereArrayContains("memberUids", currentUserId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logFirestoreErrors(path, OperationType.LIST, uid)
        )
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
                    "circleIds" to FieldValue.arrayUnion(circleId),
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
        seedStarterClubs: Boolean
    ): Result<String> {
        var path = "circles"
        return try {
            val uid = requireUserId()
            val cleanCircleName = circleName.trim().take(40)
            require(cleanCircleName.length >= 2) { "Circle name must be at least 2 characters." }
            val cleanDesc = circleDescription.trim().take(160)

            val userRef = db.collection("users").document(uid)
            val existingSnap = userRef.get().await()
            val existingAccount = if (existingSnap.exists()) {
                existingSnap.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null

            val cleanName = displayName.trim().take(50)
                .ifBlank { existingAccount?.displayName ?: "Friend" }
            val cleanHandle = formatHandle(handle.ifBlank { existingAccount?.handle ?: "" }, cleanName)
            val cleanIcon = KithIcons.normalizeKey(avatarEmoji.ifBlank { existingAccount?.avatarEmoji ?: "leaf" })
            val cleanGenres = musicGenres.map { it.trim() }.filter { it.isNotBlank() }.take(8)
                .ifEmpty { existingAccount?.musicGenres ?: emptyList() }
            val cleanArtists = topArtists.map { it.trim() }.filter { it.isNotBlank() }.take(8)
                .ifEmpty { existingAccount?.topArtists ?: emptyList() }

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
                    "description" to cleanDesc,
                    "ownerId" to uid,
                    "memberUids" to listOf(uid),
                    "inviteCode" to inviteCode,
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
                put("interests", (existingAccount?.interests ?: emptyList()).take(12))
                put("pinnedPostIds", emptyList<String>())
                put("musicGenres", cleanGenres)
                put("topArtists", cleanArtists)
                put("locationSharing", false)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(memberRef, memberPayload)

            if (existingAccount != null) {
                val mergedCircleIds = (existingAccount.circleIds + listOfNotNull(existingAccount.circleId) + circleId)
                    .distinct()
                    .take(25)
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
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            if (seedStarterClubs) {
                createClubInternal(
                    circleId = circleId,
                    creatorId = uid,
                    name = "Sunday Vinyl",
                    description = "Album rotations, playlists, and deep-cut track shares.",
                    iconKey = "vinyl",
                    coverKey = "vinyl",
                    accentHex = "#B87D28",
                    memberUids = listOf(uid)
                )
                createClubInternal(
                    circleId = circleId,
                    creatorId = uid,
                    name = "Supper Club",
                    description = "Dinner recipes, late-night spots, and potluck plans.",
                    iconKey = "supper",
                    coverKey = "supper",
                    accentHex = "#C85A32",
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

            val cleanName = displayName.trim().take(50)
                .ifBlank { existingAccount?.displayName ?: "Friend" }
            val cleanHandle = formatHandle(handle.ifBlank { existingAccount?.handle ?: "" }, cleanName)
            val cleanIcon = KithIcons.normalizeKey(avatarEmoji.ifBlank { existingAccount?.avatarEmoji ?: "leaf" })
            val cleanGenres = musicGenres.map { it.trim() }.filter { it.isNotBlank() }.take(8)
                .ifEmpty { existingAccount?.musicGenres ?: emptyList() }
            val cleanArtists = topArtists.map { it.trim() }.filter { it.isNotBlank() }.take(8)
                .ifEmpty { existingAccount?.topArtists ?: emptyList() }

            val circleId = invite.circleId
            val circleRef = db.collection("circles").document(circleId)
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
                db.collection("invites").document(code),
                mapOf(
                    "usesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val initialMemberUids = listOf(invite.createdByUid, uid).distinct()
            val memberPayload = buildMap<String, Any> {
                put("userId", uid)
                put("circleId", circleId)
                put("memberUids", initialMemberUids)
                put("displayName", cleanName)
                put("handle", cleanHandle)
                put("bio", existingAccount?.bio.orEmpty().take(200))
                put("avatarEmoji", cleanIcon)
                existingAccount?.avatarPhotoB64?.takeIf { it.isNotBlank() }?.let { put("avatarPhotoB64", it) }
                put("accentHex", existingAccount?.accentHex ?: accentHex)
                put("interests", (existingAccount?.interests ?: emptyList()).take(12))
                put("pinnedPostIds", emptyList<String>())
                put("musicGenres", cleanGenres)
                put("topArtists", cleanArtists)
                put("locationSharing", false)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.set(circleRef.collection("members").document(uid), memberPayload)

            if (existingAccount != null) {
                val mergedCircleIds = (existingAccount.circleIds + listOfNotNull(existingAccount.circleId) + circleId)
                    .distinct()
                    .take(25)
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
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(circleId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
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
                    "circleName" to circle.name,
                    "createdByUid" to uid,
                    "createdByName" to creatorName.take(50).ifBlank { "Friend" },
                    "active" to true,
                    "usesCount" to 0L,
                    "maxUses" to 25L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (circle.ownerId == uid) {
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
        nowSpinningArtUrl: String?
    ): Result<Unit> {
        var path = "circles/$circleId/members"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(50).ifBlank { "Friend" }
            val cleanHandle = formatHandle(handle, cleanName)
            val cleanBio = bio.trim().take(200)
            val cleanIcon = KithIcons.normalizeKey(avatarEmoji)
            val cleanInterests = interests.map { it.trim() }.filter { it.isNotBlank() }.take(12)
            val cleanGenres = musicGenres.map { it.trim() }.filter { it.isNotBlank() }.take(8)
            val cleanArtists = topArtists.map { it.trim() }.filter { it.isNotBlank() }.take(8)

            val memberRef = db.collection("circles").document(circleId).collection("members").document(uid)
            val userRef = db.collection("users").document(uid)
            path = memberRef.path

            val memberUpdates = buildMap<String, Any> {
                put("displayName", cleanName)
                put("handle", cleanHandle)
                put("bio", cleanBio)
                put("avatarEmoji", cleanIcon)
                avatarPhotoB64?.takeIf { it.isNotBlank() }?.take(240_000)?.let { put("avatarPhotoB64", it) }
                put("interests", cleanInterests)
                put("musicGenres", cleanGenres)
                put("topArtists", cleanArtists)
                nowSpinningTitle?.trim()?.takeIf { it.isNotBlank() }?.take(100)?.let { put("nowSpinningTitle", it) }
                nowSpinningArtist?.trim()?.takeIf { it.isNotBlank() }?.take(80)?.let { put("nowSpinningArtist", it) }
                nowSpinningUrl?.trim()?.takeIf { it.isNotBlank() }?.take(300)?.let { put("nowSpinningUrl", it) }
                nowSpinningArtUrl?.trim()?.takeIf { it.isNotBlank() }?.take(400)?.let { put("nowSpinningArtUrl", it) }
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val userUpdates = buildMap<String, Any> {
                put("displayName", cleanName)
                put("handle", cleanHandle)
                put("bio", cleanBio)
                put("avatarEmoji", cleanIcon)
                avatarPhotoB64?.takeIf { it.isNotBlank() }?.take(240_000)?.let { put("avatarPhotoB64", it) }
                put("interests", cleanInterests)
                put("musicGenres", cleanGenres)
                put("topArtists", cleanArtists)
                spotifyProfileUrl?.trim()?.takeIf { it.isNotBlank() }?.take(300)?.let { put("spotifyProfileUrl", it) }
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

    suspend fun togglePinPost(circleId: String, postId: String, currentPinnedIds: List<String>): Result<Boolean> {
        var path = "circles/$circleId/members"
        return try {
            val uid = requireUserId()
            val memberRef = db.collection("circles").document(circleId).collection("members").document(uid)
            val userRef = db.collection("users").document(uid)
            path = memberRef.path
            val isAlreadyPinned = postId in currentPinnedIds
            val updated = if (isAlreadyPinned) {
                currentPinnedIds.filter { it != postId }
            } else {
                (listOf(postId) + currentPinnedIds).distinct().take(6)
            }
            val batch = db.batch()
            batch.update(memberRef, mapOf("pinnedPostIds" to updated, "updatedAt" to FieldValue.serverTimestamp()))
            batch.update(userRef, mapOf("pinnedPostIds" to updated, "updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()
            Result.success(!isAlreadyPinned)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMyLocation(
        circleId: String,
        sharingEnabled: Boolean,
        locationLabel: String?,
        locationNote: String?,
        latitude: Double?,
        longitude: Double?
    ): Result<Unit> {
        var path = "circles/$circleId/members"
        return try {
            val uid = requireUserId()
            val memberRef = db.collection("circles").document(circleId).collection("members").document(uid)
            path = memberRef.path

            val payload = mutableMapOf<String, Any>(
                "locationSharing" to sharingEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (sharingEnabled) {
                locationLabel?.trim()?.takeIf { it.isNotBlank() }?.let {
                    payload["locationLabel"] = it.take(80)
                }
                locationNote?.trim()?.takeIf { it.isNotBlank() }?.let {
                    payload["locationNote"] = it.take(120)
                }
                if (latitude != null && longitude != null) {
                    payload["latitude"] = latitude.coerceIn(-90.0, 90.0)
                    payload["longitude"] = longitude.coerceIn(-180.0, 180.0)
                }
                payload["locationUpdatedAt"] = FieldValue.serverTimestamp()
            }

            memberRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createClub(
        circleId: String,
        name: String,
        description: String,
        iconKey: String,
        coverKey: String,
        accentHex: String,
        memberUids: List<String>
    ): Result<Unit> {
        var path = "circles/$circleId/clubs"
        return try {
            val uid = requireUserId()
            val clubId = createClubInternal(
                circleId = circleId,
                creatorId = uid,
                name = name,
                description = description,
                iconKey = iconKey,
                coverKey = coverKey,
                accentHex = accentHex,
                memberUids = (memberUids + uid).distinct().take(50)
            )
            path = "circles/$circleId/clubs/$clubId"
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun createClubInternal(
        circleId: String,
        creatorId: String,
        name: String,
        description: String,
        iconKey: String,
        coverKey: String,
        accentHex: String,
        memberUids: List<String>
    ): String {
        val cleanName = name.trim().take(40)
        require(cleanName.length >= 2) { "Club name must be at least 2 characters." }
        val validCover = if (coverKey in listOf("vinyl", "supper", "film", "custom")) coverKey else "custom"
        val cleanIcon = KithIcons.normalizeKey(iconKey)
        val clubRef = db.collection("circles").document(circleId).collection("clubs").document()
        val threadRef = db.collection("circles").document(circleId).collection("threads").document("club_${clubRef.id}")
        val cleanMembers = (memberUids + creatorId).distinct().take(50)

        val batch = db.batch()
        batch.set(
            clubRef,
            mapOf(
                "circleId" to circleId,
                "creatorId" to creatorId,
                "name" to cleanName,
                "description" to description.trim().take(180),
                "emoji" to cleanIcon,
                "coverKey" to validCover,
                "accentHex" to accentHex,
                "memberUids" to cleanMembers,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            threadRef,
            mapOf(
                "circleId" to circleId,
                "threadType" to ChatThreadType.CLUB.name,
                "clubId" to clubRef.id,
                "title" to cleanName,
                "emoji" to cleanIcon,
                "memberUids" to cleanMembers,
                "lastMessageText" to "Club chat opened",
                "lastSenderName" to "Kith",
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        return clubRef.id
    }

    // --- Moments / Stories ---

    suspend fun createMoment(
        circleId: String,
        authorName: String,
        authorIcon: String,
        mediaType: MomentMediaType,
        caption: String,
        mediaPreviewB64: String?,
        audioB64: String?,
        audioDurationMs: Long?,
        trackTitle: String?,
        trackArtist: String?,
        spotifyUrl: String?,
        locationLabel: String?,
        circleMemberUids: List<String>
    ): Result<Unit> {
        var path = "circles/$circleId/moments"
        return try {
            val uid = requireUserId()
            val ref = db.collection("circles").document(circleId).collection("moments").document()
            path = ref.path
            val expiresAt = System.currentTimeMillis() + 86_400_000L
            val payload = buildMap<String, Any> {
                put("circleId", circleId)
                put("authorId", uid)
                put("authorName", authorName.trim().take(50).ifBlank { "Friend" })
                put("authorEmoji", KithIcons.normalizeKey(authorIcon))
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
                put("expiresAtEpochMs", expiresAt)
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

    suspend fun markMomentViewed(circleId: String, moment: MomentItem): Result<Unit> {
        var path = "circles/$circleId/moments/${moment.id}"
        return try {
            val uid = requireUserId()
            if (uid in moment.viewedByUids) return Result.success(Unit)
            val ref = db.collection("circles").document(circleId).collection("moments").document(moment.id)
            path = ref.path
            ref.update(
                mapOf(
                    "viewedByUids" to (moment.viewedByUids + uid).distinct().take(50),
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

    suspend fun toggleMomentReaction(circleId: String, moment: MomentItem, reactionKey: String): Result<Unit> {
        var path = "circles/$circleId/moments/${moment.id}"
        return try {
            val uid = requireUserId()
            val cleanKey = KithIcons.normalizeKey(reactionKey)
            val entry = "$cleanKey|$uid"
            val updated = if (entry in moment.reactionEntries) {
                moment.reactionEntries.filter { it != entry }
            } else {
                (moment.reactionEntries + entry).distinct().take(200)
            }
            val ref = db.collection("circles").document(circleId).collection("moments").document(moment.id)
            path = ref.path
            ref.update(mapOf("reactionEntries" to updated, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Posts, Reactions, Stickers, Inside Jokes, Voice/Sticker Comments, Quote Posts ---

    suspend fun createPost(
        circleId: String,
        authorName: String,
        authorEmoji: String,
        club: Club?,
        mediaType: PostMediaType,
        caption: String,
        compressedMedia: CompressedMediaResult?,
        trackTitle: String?,
        trackArtist: String?,
        spotifyUrl: String?,
        trackArtUrl: String?,
        locationLabel: String?,
        insideJokeTag: String?,
        stickerKey: String?,
        quotedPost: FeedPost?,
        circleMemberUids: List<String>
    ): Result<Unit> {
        var path = "circles/$circleId/posts"
        return try {
            val uid = requireUserId()
            val postRef = db.collection("circles").document(circleId).collection("posts").document()
            path = postRef.path

            val targetMembers = ((club?.memberUids ?: circleMemberUids) + uid).distinct().take(50)
            val payload = buildMap<String, Any> {
                put("circleId", circleId)
                put("authorId", uid)
                put("authorName", authorName.trim().take(50).ifBlank { "Friend" })
                put("authorEmoji", KithIcons.normalizeKey(authorEmoji))
                club?.id?.let { put("clubId", it) }
                club?.name?.take(40)?.let { put("clubName", it) }
                put("mediaType", mediaType.name)
                put("caption", caption.trim().take(500))
                compressedMedia?.previewBase64?.takeIf { it.isNotBlank() }?.take(350_000)?.let { put("mediaPreviewB64", it) }
                compressedMedia?.localVideoPath?.take(300)?.let { put("localVideoPath", it) }
                compressedMedia?.originalBytes?.let { put("originalBytes", it) }
                compressedMedia?.compressedBytes?.let { put("compressedBytes", it) }
                compressedMedia?.resolutionLabel?.take(30)?.let { put("mediaResolution", it) }
                compressedMedia?.durationMs?.takeIf { it > 0L }?.let { put("videoDurationMs", it) }
                trackTitle?.trim()?.takeIf { it.isNotBlank() }?.take(100)?.let { put("trackTitle", it) }
                trackArtist?.trim()?.takeIf { it.isNotBlank() }?.take(80)?.let { put("trackArtist", it) }
                spotifyUrl?.trim()?.takeIf { it.isNotBlank() }?.take(300)?.let { put("spotifyUrl", it) }
                trackArtUrl?.trim()?.takeIf { it.isNotBlank() }?.take(400)?.let { put("trackArtUrl", it) }
                locationLabel?.trim()?.takeIf { it.isNotBlank() }?.take(80)?.let { put("locationLabel", it) }
                insideJokeTag?.trim()?.takeIf { it.isNotBlank() }?.take(80)?.let { put("insideJokeTag", it) }
                stickerKey?.trim()?.takeIf { it.isNotBlank() }?.take(40)?.let { put("stickerKey", it) }
                if (quotedPost != null) {
                    put("quotedPostId", quotedPost.id)
                    put("quotedPostAuthor", quotedPost.authorName.take(50))
                    val snippet = quotedPost.caption.ifBlank {
                        quotedPost.trackTitle ?: quotedPost.mediaTypeEnum().label
                    }.take(180)
                    put("quotedPostSnippet", snippet)
                }
                put("likedByUids", emptyList<String>())
                put("reactionEntries", emptyList<String>())
                put("commentCount", 0L)
                put("memberUids", targetMembers)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            postRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePostReaction(circleId: String, post: FeedPost, reactionKey: String): Result<Unit> {
        var path = "circles/$circleId/posts/${post.id}"
        return try {
            val uid = requireUserId()
            val postRef = db.collection("circles").document(circleId).collection("posts").document(post.id)
            path = postRef.path
            val cleanKey = KithIcons.normalizeKey(reactionKey)
            val entry = "$cleanKey|$uid"
            val updatedEntries = if (entry in post.reactionEntries) {
                post.reactionEntries.filter { it != entry }
            } else {
                (post.reactionEntries + entry).distinct().take(200)
            }
            val updatedLikes = if (cleanKey == "heart") {
                if (uid in post.likedByUids) post.likedByUids - uid else (post.likedByUids + uid).distinct().take(50)
            } else {
                post.likedByUids
            }
            postRef.update(
                mapOf(
                    "reactionEntries" to updatedEntries,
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
        stickerKey: String? = null,
        audioB64: String? = null,
        audioDurationMs: Long? = null
    ): Result<Unit> {
        var path = "circles/$circleId/posts/${post.id}/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(300).ifBlank {
                when (commentType) {
                    PostCommentType.VOICE -> "Voice reaction"
                    PostCommentType.STICKER -> KithIcons.resolveSticker(stickerKey)?.label ?: "Sticker"
                    PostCommentType.JOKE -> "Inside joke"
                    PostCommentType.TEXT -> ""
                }
            }
            require(cleanText.isNotEmpty()) { "Comment cannot be empty." }

            val postRef = db.collection("circles").document(circleId).collection("posts").document(post.id)
            val commentRef = postRef.collection("comments").document()
            path = commentRef.path

            val commentPayload = buildMap<String, Any> {
                put("postId", post.id)
                put("circleId", circleId)
                put("authorId", uid)
                put("authorName", authorName.trim().take(50).ifBlank { "Friend" })
                put("authorEmoji", KithIcons.normalizeKey(authorEmoji))
                put("text", cleanText)
                put("commentType", commentType.name)
                stickerKey?.takeIf { it.isNotBlank() }?.take(40)?.let { put("stickerKey", it) }
                audioB64?.takeIf { it.isNotBlank() }?.take(180_000)?.let { put("audioB64", it) }
                audioDurationMs?.takeIf { it >= 0L }?.let { put("audioDurationMs", it) }
                put("memberUids", (post.memberUids + uid).distinct().take(50))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val batch = db.batch()
            batch.set(commentRef, commentPayload)
            batch.update(
                postRef,
                mapOf(
                    "commentCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Personal Photo Collections ---

    suspend fun addCollectionPhoto(
        circleId: String,
        albumTitle: String,
        caption: String,
        photoB64: String,
        circleMemberUids: List<String>
    ): Result<Unit> {
        var path = "circles/$circleId/collectionPhotos"
        return try {
            val uid = requireUserId()
            val cleanAlbum = albumTitle.trim().take(40).ifBlank { "Highlights" }
            require(photoB64.length >= 10 && photoB64.length <= 280_000) { "Photo could not be processed." }
            val ref = db.collection("circles").document(circleId).collection("collectionPhotos").document()
            path = ref.path
            ref.set(
                mapOf(
                    "circleId" to circleId,
                    "ownerId" to uid,
                    "albumTitle" to cleanAlbum,
                    "caption" to caption.trim().take(160),
                    "photoB64" to photoB64,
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

    // --- Messaging (1-on-1 DMs, Group Chats, Club Chats, Photos, Voice, Replies, Reactions) ---

    suspend fun openOrCreateDmThread(
        circleId: String,
        me: CircleMember,
        friend: CircleMember
    ): Result<String> {
        val sortedUids = listOf(me.userId, friend.userId).sorted()
        val threadId = "dm_${sortedUids[0].take(18)}_${sortedUids[1].take(18)}"
        val path = "circles/$circleId/threads/$threadId"
        return try {
            val uid = requireUserId()
            check(uid == me.userId)
            val ref = db.collection("circles").document(circleId).collection("threads").document(threadId)
            val existing = ref.get().await()
            if (!existing.exists()) {
                ref.set(
                    mapOf(
                        "circleId" to circleId,
                        "threadType" to ChatThreadType.DM.name,
                        "title" to "${me.displayName} & ${friend.displayName}".take(60),
                        "emoji" to KithIcons.normalizeKey(friend.avatarEmoji),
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
        iconKey: String,
        memberUids: List<String>
    ): Result<String> {
        var path = "circles/$circleId/threads"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(60)
            require(cleanTitle.isNotEmpty()) { "Group chat title cannot be empty." }
            val cleanMembers = (memberUids + uid).distinct().take(50)
            val ref = db.collection("circles").document(circleId).collection("threads").document()
            path = ref.path
            ref.set(
                mapOf(
                    "circleId" to circleId,
                    "threadType" to ChatThreadType.GROUP.name,
                    "title" to cleanTitle,
                    "emoji" to KithIcons.normalizeKey(iconKey),
                    "memberUids" to cleanMembers,
                    "lastMessageText" to "Group chat created",
                    "lastSenderName" to creatorName.trim().take(50).ifBlank { "Friend" },
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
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
        mediaPreviewB64: String? = null,
        audioB64: String? = null,
        audioDurationMs: Long? = null,
        replyTo: ChatMessage? = null
    ): Result<Unit> {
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
                    ChatMessageType.PLACE -> attachmentTitle ?: "Shared a place"
                    ChatMessageType.POST_REPLY -> attachmentTitle ?: "Responded to a post"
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
                attachmentSubtitle?.trim()?.takeIf { it.isNotBlank() }?.take(120)?.let { put("attachmentSubtitle", it) }
                attachmentUrl?.trim()?.takeIf { it.isNotBlank() }?.take(300)?.let { put("attachmentUrl", it) }
                mediaPreviewB64?.takeIf { it.isNotBlank() }?.take(280_000)?.let { put("mediaPreviewB64", it) }
                audioB64?.takeIf { it.isNotBlank() }?.take(180_000)?.let { put("audioB64", it) }
                audioDurationMs?.takeIf { it >= 0L }?.let { put("audioDurationMs", it) }
                if (replyTo != null) {
                    put("replyToMessageId", replyTo.id)
                    put("replyToSenderName", replyTo.senderName.take(50))
                    val snippet = replyTo.text.ifBlank { replyTo.attachmentTitle ?: "Attachment" }.take(160)
                    put("replyToSnippet", snippet)
                }
                put("reactionEntries", emptyList<String>())
                put("memberUids", (thread.memberUids + uid).distinct().take(50))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val preview = when (messageType) {
                ChatMessageType.MUSIC -> "Track: ${attachmentTitle ?: cleanText}"
                ChatMessageType.LOCATION -> "Pin: ${attachmentTitle ?: cleanText}"
                ChatMessageType.EVENT -> "Plan: ${attachmentTitle ?: cleanText}"
                ChatMessageType.PHOTO -> "Photo: $cleanText"
                ChatMessageType.VOICE -> "Voice message"
                ChatMessageType.POLL -> "Poll: ${attachmentTitle ?: cleanText}"
                ChatMessageType.PLACE -> "Place: ${attachmentTitle ?: cleanText}"
                ChatMessageType.POST_REPLY -> "Post reply: $cleanText"
                ChatMessageType.TEXT -> cleanText
            }.take(300)

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(
                threadRef,
                mapOf(
                    "lastMessageText" to preview,
                    "lastSenderName" to senderName.trim().take(50).ifBlank { "Friend" },
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMessageReaction(
        circleId: String,
        threadId: String,
        message: ChatMessage,
        reactionKey: String
    ): Result<Unit> {
        var path = "circles/$circleId/threads/$threadId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val cleanKey = KithIcons.normalizeKey(reactionKey)
            val entry = "$cleanKey|$uid"
            val updated = if (entry in message.reactionEntries) {
                message.reactionEntries.filter { it != entry }
            } else {
                (message.reactionEntries + entry).distinct().take(150)
            }
            val msgRef = db.collection("circles").document(circleId)
                .collection("threads").document(threadId)
                .collection("messages").document(message.id)
            path = msgRef.path
            msgRef.update(mapOf("reactionEntries" to updated, "updatedAt" to FieldValue.serverTimestamp())).await()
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
