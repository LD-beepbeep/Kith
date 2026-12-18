package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityNotification
import com.example.data.AppearanceMode
import com.example.data.CardDensity
import com.example.data.CompressedMediaResult
import com.example.data.CompressionPreset
import com.example.data.CornerStyle
import com.example.data.KithNotificationHelper
import com.example.data.KithPlanningRepository
import com.example.data.KithRepository
import com.example.data.KithThemePreset
import com.example.data.KithUserSettings
import com.example.data.LocationHelper
import com.example.data.MediaCompressor
import com.example.data.NotificationCategory
import com.example.data.ResolvedLocation
import com.example.data.SettingsPreferences
import com.example.data.SpotifyClient
import com.example.data.SpotifyTrackMetadata
import com.example.data.model.BucketListItem
import com.example.data.model.BucketPhoto
import com.example.data.model.ChatMessage
import com.example.data.model.ChatMessageType
import com.example.data.model.ChatThread
import com.example.data.model.Circle
import com.example.data.model.CircleCountdown
import com.example.data.model.CircleEvent
import com.example.data.model.CircleMember
import com.example.data.model.CirclePlace
import com.example.data.model.Club
import com.example.data.model.CollectionPhoto
import com.example.data.model.CountdownCategory
import com.example.data.model.EventCategory
import com.example.data.model.EventStatus
import com.example.data.model.FeedPost
import com.example.data.model.GroupPoll
import com.example.data.model.MomentItem
import com.example.data.model.MomentMediaType
import com.example.data.model.PlaceCategory
import com.example.data.model.PostComment
import com.example.data.model.PostCommentType
import com.example.data.model.PostMediaType
import com.example.data.model.RsvpStatus
import com.example.data.model.UserAccount
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class CircleSpaceData(
    val userAccount: UserAccount,
    val circle: Circle,
    val members: List<CircleMember>,
    val clubs: List<Club>,
    val moments: List<MomentItem>,
    val posts: List<FeedPost>,
    val collectionPhotos: List<CollectionPhoto>,
    val threads: List<ChatThread>,
    val events: List<CircleEvent>,
    val polls: List<GroupPoll>,
    val places: List<CirclePlace>,
    val bucketList: List<BucketListItem>,
    val countdowns: List<CircleCountdown>
) {
    val currentMember: CircleMember?
        get() = members.firstOrNull { it.userId == userAccount.userId }
}

sealed interface GateState {
    data object Loading : GateState
    data object NeedsCircle : GateState
    data class Active(val space: CircleSpaceData) : GateState
    data class Error(val message: String) : GateState
}

class KithViewModel(
    private val repository: KithRepository,
    private val planningRepository: KithPlanningRepository,
    private val settingsPreferences: SettingsPreferences,
    private val notificationHelper: KithNotificationHelper,
    val currentUserId: String
) : ViewModel() {

    val settings: StateFlow<KithUserSettings> = settingsPreferences.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = KithUserSettings()
        )

    val userCircles: StateFlow<List<Circle>> = repository.observeUserCircles(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    private fun <T> Flow<T>.toSafeUiState(label: String): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.localizedMessage ?: "Unable to load $label"))
            }

    @OptIn(ExperimentalCoroutinesApi::class)
    val gateState: StateFlow<GateState> = repository.observeUserAccount(currentUserId)
        .toSafeUiState("account")
        .flatMapLatest { accountState ->
            when (accountState) {
                is UiState.Loading -> flowOf(GateState.Loading)
                is UiState.Error -> flowOf(GateState.Error(accountState.message))
                is UiState.Success -> {
                    val account = accountState.data
                    val circleId = account?.circleId
                    if (account == null || circleId.isNullOrBlank()) {
                        flowOf(GateState.NeedsCircle)
                    } else {
                        observeCircleSpace(account, circleId)
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = GateState.Loading
        )

    private fun observeCircleSpace(account: UserAccount, circleId: String): Flow<GateState> {
        val circleFlow = repository.observeCircle(circleId).toSafeUiState("circle")
        val membersFlow = repository.observeCircleMembers(circleId, currentUserId).toSafeUiState("members")
        val clubsFlow = repository.observeClubs(circleId, currentUserId).toSafeUiState("clubs")
        val momentsFlow = repository.observeMoments(circleId, currentUserId).toSafeUiState("moments")
        val postsFlow = repository.observePosts(circleId, currentUserId).toSafeUiState("posts")
        val collectionsFlow = repository.observeCollectionPhotos(circleId, currentUserId).toSafeUiState("collections")
        val threadsFlow = repository.observeThreads(circleId, currentUserId).toSafeUiState("threads")
        val eventsFlow = planningRepository.observeEvents(circleId, currentUserId).toSafeUiState("events")
        val pollsFlow = planningRepository.observePolls(circleId, currentUserId).toSafeUiState("polls")
        val placesFlow = planningRepository.observePlaces(circleId, currentUserId).toSafeUiState("places")
        val bucketFlow = planningRepository.observeBucketList(circleId, currentUserId).toSafeUiState("bucket list")
        val countdownsFlow = planningRepository.observeCountdowns(circleId, currentUserId).toSafeUiState("countdowns")

        return combine(
            circleFlow,
            membersFlow,
            clubsFlow,
            momentsFlow,
            postsFlow,
            collectionsFlow,
            threadsFlow,
            eventsFlow,
            pollsFlow,
            placesFlow,
            bucketFlow,
            countdownsFlow
        ) { flows ->
            @Suppress("UNCHECKED_CAST")
            val cState = flows[0] as UiState<Circle?>
            @Suppress("UNCHECKED_CAST")
            val mState = flows[1] as UiState<List<CircleMember>>
            @Suppress("UNCHECKED_CAST")
            val clState = flows[2] as UiState<List<Club>>
            @Suppress("UNCHECKED_CAST")
            val moState = flows[3] as UiState<List<MomentItem>>
            @Suppress("UNCHECKED_CAST")
            val pState = flows[4] as UiState<List<FeedPost>>
            @Suppress("UNCHECKED_CAST")
            val colState = flows[5] as UiState<List<CollectionPhoto>>
            @Suppress("UNCHECKED_CAST")
            val tState = flows[6] as UiState<List<ChatThread>>
            @Suppress("UNCHECKED_CAST")
            val eState = flows[7] as UiState<List<CircleEvent>>
            @Suppress("UNCHECKED_CAST")
            val pollState = flows[8] as UiState<List<GroupPoll>>
            @Suppress("UNCHECKED_CAST")
            val placeState = flows[9] as UiState<List<CirclePlace>>
            @Suppress("UNCHECKED_CAST")
            val bucketState = flows[10] as UiState<List<BucketListItem>>
            @Suppress("UNCHECKED_CAST")
            val cdState = flows[11] as UiState<List<CircleCountdown>>

            val allStates = listOf(
                cState, mState, clState, moState, pState, colState,
                tState, eState, pollState, placeState, bucketState, cdState
            )
            val firstError = allStates.filterIsInstance<UiState.Error>().firstOrNull()
            if (firstError != null) {
                return@combine GateState.Error(firstError.message)
            }
            if (allStates.any { it !is UiState.Success }) {
                return@combine GateState.Loading
            }

            val circle = (cState as UiState.Success<Circle?>).data ?: return@combine GateState.NeedsCircle
            if (currentUserId !in circle.memberUids) {
                return@combine GateState.NeedsCircle
            }

            val members = (mState as UiState.Success<List<CircleMember>>).data
            val knownIds = members.map { it.userId }.toSet()
            if (circle.memberUids.any { it !in knownIds }) {
                viewModelScope.launch {
                    repository.syncMemberRosterAcrossCircle(circle)
                }
            }

            GateState.Active(
                CircleSpaceData(
                    userAccount = account,
                    circle = circle,
                    members = members,
                    clubs = (clState as UiState.Success<List<Club>>).data,
                    moments = (moState as UiState.Success<List<MomentItem>>).data,
                    posts = (pState as UiState.Success<List<FeedPost>>).data,
                    collectionPhotos = (colState as UiState.Success<List<CollectionPhoto>>).data,
                    threads = (tState as UiState.Success<List<ChatThread>>).data,
                    events = (eState as UiState.Success<List<CircleEvent>>).data,
                    polls = (pollState as UiState.Success<List<GroupPoll>>).data,
                    places = (placeState as UiState.Success<List<CirclePlace>>).data,
                    bucketList = (bucketState as UiState.Success<List<BucketListItem>>).data,
                    countdowns = (cdState as UiState.Success<List<CircleCountdown>>).data
                )
            )
        }
    }

    private val baselineCircleIds = mutableSetOf<String>()
    private val knownMomentIds = mutableSetOf<String>()
    private val knownPollIds = mutableSetOf<String>()
    private val knownThreadStamps = mutableMapOf<String, Long>()
    private val knownBucketIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            gateState.collect { state ->
                if (state is GateState.Active) {
                    val space = state.space
                    val cid = space.circle.id
                    if (cid !in baselineCircleIds) {
                        baselineCircleIds += cid
                        space.moments.forEach { knownMomentIds += it.id }
                        space.polls.forEach { knownPollIds += it.id }
                        space.bucketList.forEach { knownBucketIds += it.id }
                        space.threads.forEach { t ->
                            knownThreadStamps[t.id] = (t.lastMessageAt ?: t.updatedAt)?.toDate()?.time ?: 0L
                        }
                    } else {
                        val cfg = settings.value
                        space.moments.firstOrNull { it.id !in knownMomentIds && it.authorId != currentUserId }?.let { m ->
                            knownMomentIds += m.id
                            notificationHelper.maybeNotify(
                                cfg, NotificationCategory.MOMENTS, m.id.hashCode(),
                                "${m.authorName} shared a Moment",
                                m.caption.ifBlank { m.trackTitle ?: m.mediaTypeEnum().label }
                            )
                        }
                        space.moments.forEach { knownMomentIds += it.id }

                        space.polls.firstOrNull { it.id !in knownPollIds && it.creatorId != currentUserId }?.let { p ->
                            knownPollIds += p.id
                            notificationHelper.maybeNotify(
                                cfg, NotificationCategory.POLLS, p.id.hashCode(),
                                "New poll in ${space.circle.name}",
                                p.question
                            )
                        }
                        space.polls.forEach { knownPollIds += it.id }

                        space.bucketList.firstOrNull { it.id !in knownBucketIds && it.creatorId != currentUserId }?.let { b ->
                            knownBucketIds += b.id
                            notificationHelper.maybeNotify(
                                cfg, NotificationCategory.BUCKET_LIST, b.id.hashCode(),
                                "New bucket list idea",
                                b.title
                            )
                        }
                        space.bucketList.forEach { knownBucketIds += it.id }

                        space.threads.forEach { t ->
                            val stamp = (t.lastMessageAt ?: t.updatedAt)?.toDate()?.time ?: 0L
                            val prev = knownThreadStamps[t.id] ?: 0L
                            if (stamp > prev && t.lastSenderName.isNotBlank() &&
                                t.lastSenderName != space.currentMember?.displayName
                            ) {
                                knownThreadStamps[t.id] = stamp
                                notificationHelper.maybeNotify(
                                    cfg, NotificationCategory.MESSAGES, t.id.hashCode(),
                                    t.title,
                                    "${t.lastSenderName}: ${t.lastMessageText}"
                                )
                            } else if (stamp > prev) {
                                knownThreadStamps[t.id] = stamp
                            }
                        }
                    }
                }
            }
        }
    }

    private val _selectedPostForComments = MutableStateFlow<Pair<String, String>?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val commentsState: StateFlow<UiState<List<PostComment>>> = _selectedPostForComments
        .flatMapLatest { pair ->
            if (pair == null) flowOf(UiState.Success(emptyList()))
            else repository.observeComments(pair.first, pair.second, currentUserId).toSafeUiState("comments")
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList())
        )

    private val _activeThreadId = MutableStateFlow<Pair<String, String>?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val messagesState: StateFlow<UiState<List<ChatMessage>>> = _activeThreadId
        .flatMapLatest { pair ->
            if (pair == null) flowOf(UiState.Success(emptyList()))
            else repository.observeMessages(pair.first, pair.second, currentUserId).toSafeUiState("messages")
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList())
        )

    private val _selectedBucketForPhotos = MutableStateFlow<Pair<String, String>?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val bucketPhotosState: StateFlow<UiState<List<BucketPhoto>>> = _selectedBucketForPhotos
        .flatMapLatest { pair ->
            if (pair == null) flowOf(UiState.Success(emptyList()))
            else planningRepository.observeBucketPhotos(pair.first, pair.second, currentUserId).toSafeUiState("bucket photos")
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList())
        )

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _gateError = MutableStateFlow<String?>(null)
    val gateError: StateFlow<String?> = _gateError.asStateFlow()

    private val _compressedMedia = MutableStateFlow<CompressedMediaResult?>(null)
    val compressedMedia: StateFlow<CompressedMediaResult?> = _compressedMedia.asStateFlow()

    private val _isCompressingMedia = MutableStateFlow(false)
    val isCompressingMedia: StateFlow<Boolean> = _isCompressingMedia.asStateFlow()

    private val _resolvedSpotifyTrack = MutableStateFlow<SpotifyTrackMetadata?>(null)
    val resolvedSpotifyTrack: StateFlow<SpotifyTrackMetadata?> = _resolvedSpotifyTrack.asStateFlow()

    private val _isResolvingSpotify = MutableStateFlow(false)
    val isResolvingSpotify: StateFlow<Boolean> = _isResolvingSpotify.asStateFlow()

    private val _syncedProposalLocation = MutableStateFlow<ResolvedLocation?>(null)
    val syncedProposalLocation: StateFlow<ResolvedLocation?> = _syncedProposalLocation.asStateFlow()

    fun activityNotifications(space: CircleSpaceData): List<ActivityNotification> =
        notificationHelper.buildActivityFeed(space, currentUserId)

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun openComments(circleId: String, postId: String) {
        _selectedPostForComments.value = circleId to postId
    }

    fun closeComments() {
        _selectedPostForComments.value = null
    }

    fun openChatThread(circleId: String, threadId: String) {
        _activeThreadId.value = circleId to threadId
    }

    fun closeChatThread() {
        _activeThreadId.value = null
    }

    fun openBucketPhotos(circleId: String, itemId: String) {
        _selectedBucketForPhotos.value = circleId to itemId
    }

    fun closeBucketPhotos() {
        _selectedBucketForPhotos.value = null
    }

    fun clearCompressedMedia() {
        _compressedMedia.value = null
    }

    fun clearResolvedSpotify() {
        _resolvedSpotifyTrack.value = null
    }

    fun clearProposalLocation() {
        _syncedProposalLocation.value = null
    }

    // --- Settings ---

    fun setThemePreset(preset: KithThemePreset) = viewModelScope.launch { settingsPreferences.setThemePreset(preset) }
    fun setAppearanceMode(mode: AppearanceMode) = viewModelScope.launch { settingsPreferences.setAppearanceMode(mode) }
    fun setCornerStyle(style: CornerStyle) = viewModelScope.launch { settingsPreferences.setCornerStyle(style) }
    fun setCardDensity(density: CardDensity) = viewModelScope.launch { settingsPreferences.setCardDensity(density) }
    fun setMediaQuality(preset: CompressionPreset) = viewModelScope.launch { settingsPreferences.setCompressionPreset(preset) }
    fun setStartOnOverview(enabled: Boolean) = viewModelScope.launch { settingsPreferences.setStartOnOverview(enabled) }
    fun setDefaultGhostLocation(enabled: Boolean) = viewModelScope.launch { settingsPreferences.setDefaultGhostLocation(enabled) }
    fun setNotificationToggle(category: String, enabled: Boolean) = viewModelScope.launch {
        settingsPreferences.setNotificationToggle(category, enabled)
    }

    // --- Circles & Invites ---

    fun switchCircle(circleId: String) {
        viewModelScope.launch {
            _activeThreadId.value = null
            _selectedPostForComments.value = null
            _selectedBucketForPhotos.value = null
            repository.switchActiveCircle(circleId)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not switch circles." }
        }
    }

    fun joinWithInvite(
        code: String,
        displayName: String,
        handle: String,
        emoji: String,
        genres: List<String>,
        artists: List<String>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _gateError.value = null
            val res = repository.redeemInviteAndJoinCircle(
                rawCode = code,
                displayName = displayName,
                handle = handle,
                avatarEmoji = emoji,
                accentHex = "#2E5C49",
                musicGenres = genres,
                topArtists = artists
            )
            res.onSuccess {
                _actionMessage.value = "Joined circle"
                onSuccess()
            }.onFailure {
                _gateError.value = it.localizedMessage ?: "Failed to redeem invite."
            }
            _isBusy.value = false
        }
    }

    fun createCircle(
        circleName: String,
        circleDesc: String,
        displayName: String,
        handle: String,
        emoji: String,
        genres: List<String>,
        artists: List<String>,
        seedStarterClubs: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            _gateError.value = null
            val res = repository.createCircleWithStarterSpace(
                circleName = circleName,
                circleDescription = circleDesc,
                displayName = displayName,
                handle = handle,
                avatarEmoji = emoji,
                accentHex = "#2E5C49",
                musicGenres = genres,
                topArtists = artists,
                seedStarterClubs = seedStarterClubs
            )
            res.onSuccess {
                _actionMessage.value = "Created $circleName"
                onSuccess()
            }.onFailure {
                _gateError.value = it.localizedMessage ?: "Failed to create circle."
            }
            _isBusy.value = false
        }
    }

    // --- Media & Spotify (Compression happens quietly without noisy telemetry) ---

    fun compressSelectedPhoto(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isCompressingMedia.value = true
            runCatching { MediaCompressor.compressPhoto(context, uri, settings.value.compressionPreset) }
                .onSuccess { _compressedMedia.value = it }
                .onFailure { _actionMessage.value = "Could not load selected photo." }
            _isCompressingMedia.value = false
        }
    }

    fun compressSelectedVideo(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isCompressingMedia.value = true
            runCatching { MediaCompressor.compressAndResizeVideo(context, uri, settings.value.compressionPreset) }
                .onSuccess { _compressedMedia.value = it }
                .onFailure { _actionMessage.value = "Could not prepare selected video." }
            _isCompressingMedia.value = false
        }
    }

    fun prepareAvatarPhoto(context: Context, uri: Uri, onReady: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching { MediaCompressor.compressPhoto(context, uri, CompressionPreset.COMPACT) }
                .onSuccess { onReady(it.previewBase64) }
                .onFailure { _actionMessage.value = "Could not prepare profile photo." }
            _isBusy.value = false
        }
    }

    fun resolveSpotifyLink(url: String) {
        viewModelScope.launch {
            _isResolvingSpotify.value = true
            SpotifyClient.resolveSpotifyOEmbed(url)
                .onSuccess {
                    _resolvedSpotifyTrack.value = it
                    _actionMessage.value = "Loaded \"${it.title}\""
                }
                .onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Could not look up Spotify link."
                }
            _isResolvingSpotify.value = false
        }
    }

    // --- Moments ---

    fun publishMoment(
        space: CircleSpaceData,
        mediaType: MomentMediaType,
        caption: String,
        mediaPreviewB64: String?,
        audioB64: String?,
        audioDurationMs: Long?,
        trackTitle: String?,
        trackArtist: String?,
        spotifyUrl: String?,
        locationLabel: String?
    ) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.createMoment(
                circleId = space.circle.id,
                authorName = me.displayName,
                authorIcon = me.avatarEmoji,
                mediaType = mediaType,
                caption = caption,
                mediaPreviewB64 = mediaPreviewB64,
                audioB64 = audioB64,
                audioDurationMs = audioDurationMs,
                trackTitle = trackTitle,
                trackArtist = trackArtist,
                spotifyUrl = spotifyUrl,
                locationLabel = locationLabel,
                circleMemberUids = space.circle.memberUids
            ).onSuccess {
                _compressedMedia.value = null
                _resolvedSpotifyTrack.value = null
                _actionMessage.value = "Moment shared"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not share moment."
            }
            _isBusy.value = false
        }
    }

    fun markMomentViewed(circleId: String, moment: MomentItem) {
        viewModelScope.launch {
            repository.markMomentViewed(circleId, moment)
        }
    }

    fun toggleMomentReaction(circleId: String, moment: MomentItem, reactionKey: String) {
        viewModelScope.launch {
            repository.toggleMomentReaction(circleId, moment, reactionKey)
        }
    }

    // --- Posts & Interactions ---

    fun publishPost(
        space: CircleSpaceData,
        club: Club?,
        mediaType: PostMediaType,
        caption: String,
        trackTitle: String?,
        trackArtist: String?,
        spotifyUrl: String?,
        trackArtUrl: String?,
        locationLabel: String?,
        insideJokeTag: String? = null,
        stickerKey: String? = null,
        quotedPost: FeedPost? = null
    ) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createPost(
                circleId = space.circle.id,
                authorName = me.displayName,
                authorEmoji = me.avatarEmoji,
                club = club,
                mediaType = mediaType,
                caption = caption,
                compressedMedia = _compressedMedia.value,
                trackTitle = trackTitle,
                trackArtist = trackArtist,
                spotifyUrl = spotifyUrl,
                trackArtUrl = trackArtUrl,
                locationLabel = locationLabel,
                insideJokeTag = insideJokeTag,
                stickerKey = stickerKey,
                quotedPost = quotedPost,
                circleMemberUids = space.circle.memberUids
            )
            res.onSuccess {
                _compressedMedia.value = null
                _resolvedSpotifyTrack.value = null
                _actionMessage.value = "Shared to ${club?.name ?: space.circle.name}"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not publish post."
            }
            _isBusy.value = false
        }
    }

    fun toggleReaction(circleId: String, post: FeedPost, reactionKey: String) {
        viewModelScope.launch {
            repository.togglePostReaction(circleId, post, reactionKey)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update reaction." }
        }
    }

    fun submitComment(
        space: CircleSpaceData,
        post: FeedPost,
        text: String,
        commentType: PostCommentType = PostCommentType.TEXT,
        stickerKey: String? = null,
        audioB64: String? = null,
        audioDurationMs: Long? = null
    ) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            repository.addComment(
                circleId = space.circle.id,
                post = post,
                authorName = me.displayName,
                authorEmoji = me.avatarEmoji,
                text = text,
                commentType = commentType,
                stickerKey = stickerKey,
                audioB64 = audioB64,
                audioDurationMs = audioDurationMs
            ).onFailure { _actionMessage.value = it.localizedMessage ?: "Could not post reply." }
        }
    }

    fun togglePinPost(space: CircleSpaceData, postId: String) {
        val pinned = space.currentMember?.pinnedPostIds ?: space.userAccount.pinnedPostIds
        viewModelScope.launch {
            repository.togglePinPost(space.circle.id, postId, pinned)
                .onSuccess { nowPinned ->
                    _actionMessage.value = if (nowPinned) "Pinned to your profile" else "Unpinned from profile"
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update pin." }
        }
    }

    // --- Clubs ---

    fun createClub(
        space: CircleSpaceData,
        name: String,
        description: String,
        iconKey: String,
        coverKey: String,
        accentHex: String,
        selectedMemberUids: List<String>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createClub(
                circleId = space.circle.id,
                name = name,
                description = description,
                iconKey = iconKey,
                coverKey = coverKey,
                accentHex = accentHex,
                memberUids = selectedMemberUids.ifEmpty { space.circle.memberUids }
            ).onSuccess {
                _actionMessage.value = "Created $name"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not create club."
            }
            _isBusy.value = false
        }
    }

    // --- Personal Photo Collections ---

    fun addPhotoToCollection(
        context: Context,
        space: CircleSpaceData,
        albumTitle: String,
        caption: String,
        uri: Uri
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            runCatching { MediaCompressor.compressPhoto(context, uri, CompressionPreset.COMPACT) }
                .fold(
                    onSuccess = { compressed ->
                        repository.addCollectionPhoto(
                            circleId = space.circle.id,
                            albumTitle = albumTitle,
                            caption = caption,
                            photoB64 = compressed.previewBase64,
                            circleMemberUids = space.circle.memberUids
                        ).onSuccess {
                            _actionMessage.value = "Added to $albumTitle"
                        }.onFailure {
                            _actionMessage.value = it.localizedMessage ?: "Could not save photo."
                        }
                    },
                    onFailure = { _actionMessage.value = "Could not load photo." }
                )
            _isBusy.value = false
        }
    }

    fun deleteCollectionPhoto(circleId: String, photoId: String) {
        viewModelScope.launch {
            repository.deleteCollectionPhoto(circleId, photoId)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not remove photo." }
        }
    }

    // --- Messaging ---

    fun startDm(space: CircleSpaceData, friend: CircleMember, onOpened: (String) -> Unit) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            repository.openOrCreateDmThread(space.circle.id, me, friend)
                .onSuccess { threadId ->
                    openChatThread(space.circle.id, threadId)
                    onOpened(threadId)
                }
                .onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Could not open chat."
                }
        }
    }

    fun createGroupChat(
        space: CircleSpaceData,
        title: String,
        iconKey: String,
        memberUids: List<String>,
        onOpened: (String) -> Unit
    ) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.createGroupThread(
                circleId = space.circle.id,
                creatorName = me.displayName,
                title = title,
                iconKey = iconKey,
                memberUids = memberUids
            ).onSuccess { threadId ->
                openChatThread(space.circle.id, threadId)
                onOpened(threadId)
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not start group chat."
            }
            _isBusy.value = false
        }
    }

    fun sendChatMessage(
        space: CircleSpaceData,
        thread: ChatThread,
        text: String,
        messageType: ChatMessageType = ChatMessageType.TEXT,
        attachmentTitle: String? = null,
        attachmentSubtitle: String? = null,
        attachmentUrl: String? = null,
        mediaPreviewB64: String? = null,
        audioB64: String? = null,
        audioDurationMs: Long? = null,
        replyTo: ChatMessage? = null
    ) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            repository.sendMessage(
                circleId = space.circle.id,
                thread = thread,
                senderName = me.displayName,
                senderEmoji = me.avatarEmoji,
                text = text,
                messageType = messageType,
                attachmentTitle = attachmentTitle,
                attachmentSubtitle = attachmentSubtitle,
                attachmentUrl = attachmentUrl,
                mediaPreviewB64 = mediaPreviewB64,
                audioB64 = audioB64,
                audioDurationMs = audioDurationMs,
                replyTo = replyTo
            ).onFailure {
                _actionMessage.value = it.localizedMessage ?: "Message failed to send."
            }
        }
    }

    fun sendPhotoMessage(
        context: Context,
        space: CircleSpaceData,
        thread: ChatThread,
        uri: Uri,
        caption: String,
        replyTo: ChatMessage?
    ) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            _isBusy.value = true
            runCatching { MediaCompressor.compressPhoto(context, uri, CompressionPreset.COMPACT) }
                .fold(
                    onSuccess = { media ->
                        repository.sendMessage(
                            circleId = space.circle.id,
                            thread = thread,
                            senderName = me.displayName,
                            senderEmoji = me.avatarEmoji,
                            text = caption.ifBlank { "Photo" },
                            messageType = ChatMessageType.PHOTO,
                            mediaPreviewB64 = media.previewBase64,
                            replyTo = replyTo
                        ).onFailure {
                            _actionMessage.value = it.localizedMessage ?: "Photo failed to send."
                        }
                    },
                    onFailure = { _actionMessage.value = "Could not load photo." }
                )
            _isBusy.value = false
        }
    }

    fun toggleMessageReaction(
        circleId: String,
        threadId: String,
        message: ChatMessage,
        reactionKey: String
    ) {
        viewModelScope.launch {
            repository.toggleMessageReaction(circleId, threadId, message, reactionKey)
        }
    }

    fun sharePostToThread(space: CircleSpaceData, thread: ChatThread, post: FeedPost) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            repository.sendMessage(
                circleId = space.circle.id,
                thread = thread,
                senderName = me.displayName,
                senderEmoji = me.avatarEmoji,
                text = post.caption.ifBlank { post.trackTitle ?: "Shared post" },
                messageType = ChatMessageType.POST_REPLY,
                attachmentTitle = "From ${post.authorName}",
                attachmentSubtitle = post.caption.ifBlank { post.trackTitle ?: post.mediaTypeEnum().label }.take(120)
            ).onSuccess {
                _actionMessage.value = "Shared to ${thread.title}"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not share post."
            }
        }
    }

    fun sharePollToThread(space: CircleSpaceData, thread: ChatThread, poll: GroupPoll) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            repository.sendMessage(
                circleId = space.circle.id,
                thread = thread,
                senderName = me.displayName,
                senderEmoji = me.avatarEmoji,
                text = "Vote on: ${poll.question}",
                messageType = ChatMessageType.POLL,
                attachmentTitle = poll.question,
                attachmentSubtitle = "${poll.options.size} options • ${poll.totalUniqueVoters()} voted"
            ).onSuccess {
                _actionMessage.value = "Shared poll to ${thread.title}"
            }
        }
    }

    fun sharePlaceToThread(space: CircleSpaceData, thread: ChatThread, place: CirclePlace) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            repository.sendMessage(
                circleId = space.circle.id,
                thread = thread,
                senderName = me.displayName,
                senderEmoji = me.avatarEmoji,
                text = place.note.ifBlank { "Check out ${place.title}" },
                messageType = ChatMessageType.PLACE,
                attachmentTitle = place.title,
                attachmentSubtitle = "${place.categoryEnum().label} • ${place.addressLabel}"
            ).onSuccess {
                _actionMessage.value = "Shared place to ${thread.title}"
            }
        }
    }

    // --- Location & Shared Map Places ---

    fun checkInWithGps(context: Context, circleId: String, note: String) {
        viewModelScope.launch {
            _isBusy.value = true
            LocationHelper.fetchCoarseLocation(context).fold(
                onSuccess = { resolved ->
                    repository.updateMyLocation(
                        circleId = circleId,
                        sharingEnabled = true,
                        locationLabel = resolved.label,
                        locationNote = note.ifBlank { "Checked in nearby" },
                        latitude = resolved.latitude,
                        longitude = resolved.longitude
                    ).onSuccess {
                        _actionMessage.value = "Pinned at ${resolved.label}"
                    }.onFailure {
                        _actionMessage.value = it.localizedMessage ?: "Could not update location."
                    }
                },
                onFailure = { err ->
                    _actionMessage.value = err.localizedMessage ?: "Location unavailable."
                }
            )
            _isBusy.value = false
        }
    }

    fun checkInManualSpot(
        circleId: String,
        sharingEnabled: Boolean,
        spotLabel: String,
        note: String,
        latitude: Double?,
        longitude: Double?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateMyLocation(
                circleId = circleId,
                sharingEnabled = sharingEnabled,
                locationLabel = spotLabel,
                locationNote = note,
                latitude = latitude,
                longitude = longitude
            ).onSuccess {
                _actionMessage.value = if (sharingEnabled) "Checked in at $spotLabel" else "Location hidden"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not update location."
            }
            _isBusy.value = false
        }
    }

    fun createSharedPlace(
        context: Context,
        space: CircleSpaceData,
        title: String,
        note: String,
        category: PlaceCategory,
        addressLabel: String,
        latitude: Double,
        longitude: Double,
        photoUri: Uri?
    ) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val photoB64 = photoUri?.let { uri ->
                runCatching { MediaCompressor.compressPhoto(context, uri, CompressionPreset.COMPACT).previewBase64 }.getOrNull()
            }
            planningRepository.createPlace(
                circleId = space.circle.id,
                creatorName = me.displayName,
                title = title,
                note = note,
                category = category,
                addressLabel = addressLabel,
                latitude = latitude,
                longitude = longitude,
                photoB64 = photoB64,
                circleMemberUids = space.circle.memberUids
            ).onSuccess {
                _actionMessage.value = "Pinned $title to circle map"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not save place."
            }
            _isBusy.value = false
        }
    }

    fun togglePlaceUpvote(circleId: String, place: CirclePlace) {
        viewModelScope.launch {
            planningRepository.togglePlaceUpvote(circleId, place)
        }
    }

    // --- Events, Polls, Bucket List & Countdowns ---

    fun resolveGpsForProposal(context: Context) {
        viewModelScope.launch {
            _isBusy.value = true
            LocationHelper.fetchCoarseLocation(context).fold(
                onSuccess = { resolved ->
                    _syncedProposalLocation.value = resolved
                    _actionMessage.value = "Synced spot: ${resolved.label}"
                },
                onFailure = { err ->
                    _actionMessage.value = err.localizedMessage ?: "Location unavailable."
                }
            )
            _isBusy.value = false
        }
    }

    fun createEvent(
        space: CircleSpaceData,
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
        checklistItems: List<String>
    ) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            _isBusy.value = true
            planningRepository.createEvent(
                circleId = space.circle.id,
                creatorName = me.displayName,
                club = club,
                title = title,
                description = description,
                category = category,
                status = status,
                eventDateEpochMs = eventDateEpochMs,
                proposedDateEpochs = proposedDateEpochs,
                locationName = locationName,
                latitude = latitude,
                longitude = longitude,
                checklistItems = checklistItems,
                circleMemberUids = space.circle.memberUids
            ).onSuccess {
                _syncedProposalLocation.value = null
                _actionMessage.value = if (status == EventStatus.PROPOSED) {
                    "Proposed \"$title\" for date voting"
                } else {
                    "Added \"$title\" to shared calendar"
                }
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not create event."
            }
            _isBusy.value = false
        }
    }

    fun toggleDateVote(circleId: String, event: CircleEvent, optionEpochMs: Long) {
        viewModelScope.launch { planningRepository.toggleDateVote(circleId, event, optionEpochMs) }
    }

    fun addProposedDateOption(circleId: String, event: CircleEvent, newEpochMs: Long) {
        viewModelScope.launch {
            planningRepository.addProposedDateOption(circleId, event, newEpochMs)
                .onSuccess { _actionMessage.value = "Suggested another date option" }
        }
    }

    fun confirmWinningDate(circleId: String, event: CircleEvent, winningEpochMs: Long) {
        viewModelScope.launch {
            planningRepository.confirmWinningDate(circleId, event, winningEpochMs)
                .onSuccess { _actionMessage.value = "Date locked on shared calendar" }
        }
    }

    fun syncEventLocationWithGps(context: Context, circleId: String, event: CircleEvent) {
        viewModelScope.launch {
            _isBusy.value = true
            LocationHelper.fetchCoarseLocation(context).fold(
                onSuccess = { resolved ->
                    planningRepository.syncEventLocation(
                        circleId = circleId,
                        event = event,
                        locationName = resolved.label,
                        latitude = resolved.latitude,
                        longitude = resolved.longitude
                    ).onSuccess { _actionMessage.value = "Synced event spot to ${resolved.label}" }
                },
                onFailure = { err -> _actionMessage.value = err.localizedMessage ?: "Location unavailable." }
            )
            _isBusy.value = false
        }
    }

    fun syncMyPinToEvent(circleId: String, event: CircleEvent) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateMyLocation(
                circleId = circleId,
                sharingEnabled = true,
                locationLabel = event.locationName,
                locationNote = "Heading to ${event.title}",
                latitude = event.latitude,
                longitude = event.longitude
            ).onSuccess { _actionMessage.value = "Synced your Map pin to ${event.locationName}" }
            _isBusy.value = false
        }
    }

    fun shareEventToThread(space: CircleSpaceData, thread: ChatThread, event: CircleEvent, dateSummary: String) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            repository.sendMessage(
                circleId = space.circle.id,
                thread = thread,
                senderName = me.displayName,
                senderEmoji = me.avatarEmoji,
                text = if (event.statusEnum() == EventStatus.PROPOSED) {
                    "Vote on dates for ${event.title}"
                } else {
                    "Calendar plan: ${event.title}"
                },
                messageType = ChatMessageType.EVENT,
                attachmentTitle = event.title,
                attachmentSubtitle = "$dateSummary • ${event.locationName}"
            ).onSuccess { _actionMessage.value = "Shared \"${event.title}\" to ${thread.title}" }
        }
    }

    fun setRsvp(circleId: String, event: CircleEvent, status: RsvpStatus) {
        viewModelScope.launch { planningRepository.updateRsvp(circleId, event, status) }
    }

    fun updateChecklist(circleId: String, event: CircleEvent, items: List<String>) {
        viewModelScope.launch { planningRepository.updateEventChecklist(circleId, event, items) }
    }

    fun createPoll(
        space: CircleSpaceData,
        question: String,
        category: String,
        options: List<String>,
        allowMultiple: Boolean,
        deadlineEpochMs: Long
    ) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            _isBusy.value = true
            planningRepository.createPoll(
                circleId = space.circle.id,
                creatorName = me.displayName,
                question = question,
                category = category,
                options = options,
                allowMultiple = allowMultiple,
                deadlineEpochMs = deadlineEpochMs,
                circleMemberUids = space.circle.memberUids
            ).onSuccess {
                _actionMessage.value = "Poll opened"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not create poll."
            }
            _isBusy.value = false
        }
    }

    fun togglePollVote(circleId: String, poll: GroupPoll, optionIndex: Int) {
        viewModelScope.launch {
            planningRepository.togglePollVote(circleId, poll, optionIndex)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not record vote." }
        }
    }

    fun createBucketItem(
        space: CircleSpaceData,
        title: String,
        description: String,
        categoryKey: String
    ) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            _isBusy.value = true
            planningRepository.createBucketItem(
                circleId = space.circle.id,
                creatorName = me.displayName,
                title = title,
                description = description,
                categoryKey = categoryKey,
                circleMemberUids = space.circle.memberUids
            ).onSuccess {
                _actionMessage.value = "Added to bucket list"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not add bucket list item."
            }
            _isBusy.value = false
        }
    }

    fun toggleBucketVote(circleId: String, item: BucketListItem) {
        viewModelScope.launch { planningRepository.toggleBucketVote(circleId, item) }
    }

    fun completeBucketItem(
        context: Context,
        space: CircleSpaceData,
        item: BucketListItem,
        note: String,
        photoUri: Uri?
    ) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val photoB64 = photoUri?.let { uri ->
                runCatching { MediaCompressor.compressPhoto(context, uri, CompressionPreset.COMPACT).previewBase64 }.getOrNull()
            }
            planningRepository.completeBucketItem(
                circleId = space.circle.id,
                item = item,
                authorName = me.displayName,
                note = note,
                photoB64 = photoB64
            ).onSuccess {
                _actionMessage.value = "Marked completed"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not complete item."
            }
            _isBusy.value = false
        }
    }

    fun addBucketPhoto(
        context: Context,
        space: CircleSpaceData,
        item: BucketListItem,
        caption: String,
        photoUri: Uri
    ) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            _isBusy.value = true
            runCatching { MediaCompressor.compressPhoto(context, photoUri, CompressionPreset.COMPACT) }
                .fold(
                    onSuccess = { media ->
                        planningRepository.addBucketPhoto(
                            circleId = space.circle.id,
                            item = item,
                            authorName = me.displayName,
                            caption = caption,
                            photoB64 = media.previewBase64
                        ).onSuccess { _actionMessage.value = "Memory photo added" }
                    },
                    onFailure = { _actionMessage.value = "Could not load photo." }
                )
            _isBusy.value = false
        }
    }

    fun createCountdown(
        space: CircleSpaceData,
        title: String,
        category: CountdownCategory,
        targetDateEpochMs: Long,
        note: String
    ) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            _isBusy.value = true
            planningRepository.createCountdown(
                circleId = space.circle.id,
                creatorName = me.displayName,
                title = title,
                category = category,
                targetDateEpochMs = targetDateEpochMs,
                note = note,
                circleMemberUids = space.circle.memberUids
            ).onSuccess {
                _actionMessage.value = "Countdown added"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not create countdown."
            }
            _isBusy.value = false
        }
    }

    fun deleteCountdown(circleId: String, countdownId: String) {
        viewModelScope.launch { planningRepository.deleteCountdown(circleId, countdownId) }
    }

    // --- Profile & Invites ---

    fun updateProfileAndMusic(
        space: CircleSpaceData,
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
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateProfileAndMusicDna(
                circleId = space.circle.id,
                displayName = displayName,
                handle = handle,
                bio = bio,
                avatarEmoji = avatarEmoji,
                avatarPhotoB64 = avatarPhotoB64,
                interests = interests,
                musicGenres = musicGenres,
                topArtists = topArtists,
                spotifyProfileUrl = spotifyProfileUrl,
                nowSpinningTitle = nowSpinningTitle,
                nowSpinningArtist = nowSpinningArtist,
                nowSpinningUrl = nowSpinningUrl,
                nowSpinningArtUrl = nowSpinningArtUrl
            ).onSuccess {
                _actionMessage.value = "Profile saved"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to save profile."
            }
            _isBusy.value = false
        }
    }

    fun generateFreshInviteCode(space: CircleSpaceData, onCodeGenerated: (String) -> Unit) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.generateFreshInviteCode(space.circle, me.displayName)
                .onSuccess { code ->
                    onCodeGenerated(code)
                    _actionMessage.value = "New invite code: $code"
                }
                .onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Could not create invite code."
                }
            _isBusy.value = false
        }
    }

    private companion object {
        const val TAG = "KithVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
