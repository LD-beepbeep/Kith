package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityNotification
import com.example.data.CalendarBusyBlock
import com.example.data.CompressedMediaResult
import com.example.data.CompressionPreset
import com.example.data.DeviceCalendarEvent
import com.example.data.DeviceContextHelper
import com.example.data.KithNotificationHelper
import com.example.data.KithPlanningRepository
import com.example.data.KithRepository
import com.example.data.KithUserSettings
import com.example.data.LocationHelper
import com.example.data.MediaCompressor
import com.example.data.NotificationCategory
import com.example.data.ResolvedLocation
import com.example.data.SettingsPreferences
import com.example.data.SpotifyClient
import com.example.data.SpotifyTrackMetadata
import com.example.data.WeatherForecast
import com.example.data.WeatherService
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
import com.example.data.model.CollectionPhoto
import com.example.data.model.CountdownCategory
import com.example.data.model.EventCategory
import com.example.data.model.EventStatus
import com.example.data.model.FeedPost
import com.example.data.model.GroupPoll
import com.example.data.model.MomentItem
import com.example.data.model.MomentMediaType
import com.example.data.model.PlaceCategory
import android.util.Base64
import com.example.data.model.PlanExpense
import com.example.data.model.PostComment
import com.example.data.model.PostCommentType
import com.example.data.model.PostMediaType
import com.example.data.model.RsvpStatus
import com.example.data.model.SpinningTrackItem
import com.example.data.model.UserAccount
import com.example.widget.KithWidgetCache
import com.example.widget.KithWidgetSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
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
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/**
 * Ref-counted busy state tracker that guarantees `isBusy` always clears
 * even when multiple actions overlap, fail with exceptions, or cancel/time out.
 */
internal class BusyTracker(
    private val busyFlow: MutableStateFlow<Boolean> = MutableStateFlow(false)
) {
    private val activeCount = AtomicInteger(0)
    val isBusy: StateFlow<Boolean> = busyFlow.asStateFlow()

    suspend fun <T> run(quiet: Boolean = false, block: suspend () -> T): T {
        if (!quiet) {
            if (activeCount.incrementAndGet() > 0) {
                busyFlow.value = true
            }
        }
        return try {
            block()
        } finally {
            if (!quiet) {
                val remaining = activeCount.decrementAndGet()
                if (remaining <= 0) {
                    activeCount.set(0)
                    busyFlow.value = false
                }
            }
        }
    }

    fun forceReset() {
        activeCount.set(0)
        busyFlow.value = false
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class CircleSpaceData(
    val userAccount: UserAccount,
    val circle: Circle,
    val members: List<CircleMember>,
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

    val groupThreads: List<ChatThread>
        get() = threads.filter { it.isGroup() }

    fun freeFriends(currentUid: String, nowMs: Long = System.currentTimeMillis()): List<CircleMember> =
        members.filter { it.userId != currentUid && it.isFreeNow(nowMs) }

    fun nextUpcomingEvent(nowMs: Long = System.currentTimeMillis()): CircleEvent? =
        events
            .filter { !it.wrappedUp }
            .mapNotNull { ev ->
                val t = ev.eventDateEpochMs.takeIf { it > 0L } ?: ev.leadingProposedDateEpochMs()
                if (t != null && t >= nowMs - 6 * 3_600_000L) ev to t else null
            }
            .minByOrNull { it.second }
            ?.first
}

sealed interface GateState {
    data object Loading : GateState
    data object NeedsCircle : GateState
    data class Active(val space: CircleSpaceData) : GateState
    data class Error(val message: String) : GateState
}

sealed interface LocationSyncStatus {
    data object Idle : LocationSyncStatus
    data object Updating : LocationSyncStatus
    data class Updated(val label: String, val atMs: Long) : LocationSyncStatus
    data class Error(
        val reason: String,
        val isGpsOff: Boolean = false,
        val needsPermission: Boolean = false
    ) : LocationSyncStatus
}

class KithViewModel(
    private val repository: KithRepository,
    private val planningRepository: KithPlanningRepository,
    private val settingsPreferences: SettingsPreferences,
    private val notificationHelper: KithNotificationHelper,
    private val appContext: Context,
    val currentUserId: String
) : ViewModel() {

    val settings: StateFlow<KithUserSettings> = settingsPreferences.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = KithUserSettings()
        )

    val userCircles: StateFlow<List<Circle>> = repository.observeUserCircles(currentUserId)
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    private val _gateRetryNonce = MutableStateFlow(0)
    private val _postLimit = MutableStateFlow(25L)
    val postLimit: StateFlow<Long> = _postLimit.asStateFlow()
    private val _messageLimit = MutableStateFlow(50L)
    val messageLimit: StateFlow<Long> = _messageLimit.asStateFlow()
    val pendingLocalVideos: StateFlow<List<com.example.data.PendingLocalVideo>> = com.example.data.VideoUploadQueue.items

    private val activeCircleIdFlow = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val highlights: StateFlow<List<com.example.data.model.StoryHighlight>> = activeCircleIdFlow
        .flatMapLatest { cid ->
            if (cid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeHighlights(cid, currentUserId).catch { emit(emptyList()) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    fun loadHighlightItems(
        circleId: String,
        highlightId: String,
        onResult: (List<com.example.data.model.StoryHighlightItem>) -> Unit
    ) {
        viewModelScope.launch {
            val items = repository.loadHighlightItems(circleId, highlightId).getOrDefault(emptyList())
            onResult(items)
        }
    }

    private val _locationSyncStatus = MutableStateFlow<LocationSyncStatus>(LocationSyncStatus.Idle)
    val locationSyncStatus: StateFlow<LocationSyncStatus> = _locationSyncStatus.asStateFlow()

    fun saveHighlight(
        space: CircleSpaceData,
        existing: com.example.data.model.StoryHighlight?,
        name: String,
        keptExistingItemIds: List<String>,
        addedMoments: List<MomentItem>,
        customCoverPhotoB64: String? = null,
        quiet: Boolean = false,
        onDone: () -> Unit = {}
    ) {
        launchBusy(quiet = quiet) {
            repository.saveHighlight(
                circleId = space.circle.id,
                memberUids = space.circle.memberUids,
                existingHighlight = existing,
                name = name,
                keptExistingItemIds = keptExistingItemIds,
                addedMoments = addedMoments,
                customCoverPhotoB64 = customCoverPhotoB64
            ).onSuccess {
                if (!quiet) {
                    _actionMessage.value = if (existing == null) "Highlight created" else "Highlight updated"
                }
                onDone()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not save highlight."
            }
        }
    }

    fun deleteHighlight(circleId: String, highlightId: String, onDone: () -> Unit = {}) {
        launchBusy {
            repository.deleteHighlight(circleId, highlightId)
                .onSuccess {
                    _actionMessage.value = "Highlight deleted"
                    onDone()
                }
                .onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Could not delete highlight."
                }
        }
    }

    fun loadMorePosts() {
        _postLimit.value = (_postLimit.value + 25L).coerceAtMost(200L)
    }

    fun loadMoreMessages() {
        _messageLimit.value = (_messageLimit.value + 50L).coerceAtMost(300L)
    }

    fun retryLoadCircle() {
        viewModelScope.launch {
            repository.refreshAuthToken(forceRefresh = true)
            _gateRetryNonce.value += 1
        }
    }

    private fun isPermissionDeniedError(error: Throwable): Boolean {
        val fs = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return fs?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
    }

    private fun <T> Flow<T>.toSafeUiState(label: String): Flow<UiState<T>> =
        retryWhen { cause, attempt ->
            if (attempt < 2L && isPermissionDeniedError(cause)) {
                repository.refreshAuthToken(forceRefresh = true)
                delay(450L * (attempt + 1))
                true
            } else {
                false
            }
        }
            .map<T, UiState<T>> { UiState.Success(it) }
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
    val gateState: StateFlow<GateState> = _gateRetryNonce
        .flatMapLatest {
            repository.observeUserAccount(currentUserId)
                .toSafeUiState("account")
        }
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
        val momentsFlow = repository.observeMoments(circleId, currentUserId).toSafeUiState("moments")
        val postsFlow = _postLimit.flatMapLatest { lim ->
            repository.observePosts(circleId, currentUserId, lim)
        }.toSafeUiState("posts")
        val collectionsFlow = repository.observeCollectionPhotos(circleId, currentUserId).toSafeUiState("collections")
        val threadsFlow = repository.observeThreads(circleId, currentUserId).toSafeUiState("threads")
        val eventsFlow = planningRepository.observeEvents(circleId, currentUserId).toSafeUiState("events")
        val pollsFlow = planningRepository.observePolls(circleId, currentUserId).toSafeUiState("polls")
        val placesFlow = planningRepository.observePlaces(circleId, currentUserId).toSafeUiState("places")
        val bucketFlow = planningRepository.observeBucketList(circleId, currentUserId).toSafeUiState("shared list")
        val countdownsFlow = planningRepository.observeCountdowns(circleId, currentUserId).toSafeUiState("countdowns")

        return combine(
            circleFlow,
            membersFlow,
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
            val moState = flows[2] as UiState<List<MomentItem>>
            @Suppress("UNCHECKED_CAST")
            val pState = flows[3] as UiState<List<FeedPost>>
            @Suppress("UNCHECKED_CAST")
            val colState = flows[4] as UiState<List<CollectionPhoto>>
            @Suppress("UNCHECKED_CAST")
            val tState = flows[5] as UiState<List<ChatThread>>
            @Suppress("UNCHECKED_CAST")
            val eState = flows[6] as UiState<List<CircleEvent>>
            @Suppress("UNCHECKED_CAST")
            val pollState = flows[7] as UiState<List<GroupPoll>>
            @Suppress("UNCHECKED_CAST")
            val placeState = flows[8] as UiState<List<CirclePlace>>
            @Suppress("UNCHECKED_CAST")
            val bucketState = flows[9] as UiState<List<BucketListItem>>
            @Suppress("UNCHECKED_CAST")
            val cdState = flows[10] as UiState<List<CircleCountdown>>

            val allStates = listOf(
                cState, mState, moState, pState, colState,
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

    private val _weatherByKey = MutableStateFlow<Map<String, WeatherForecast>>(emptyMap())
    val weatherByKey: StateFlow<Map<String, WeatherForecast>> = _weatherByKey.asStateFlow()

    private val _busyBlocks = MutableStateFlow<List<CalendarBusyBlock>>(emptyList())
    val busyBlocks: StateFlow<List<CalendarBusyBlock>> = _busyBlocks.asStateFlow()

    private val _personalCalendarEvents = MutableStateFlow<List<DeviceCalendarEvent>>(emptyList())
    val personalCalendarEvents: StateFlow<List<DeviceCalendarEvent>> = _personalCalendarEvents.asStateFlow()

    private val baselineCircleIds = mutableSetOf<String>()
    private val knownMomentIds = mutableSetOf<String>()
    private val knownPollIds = mutableSetOf<String>()
    private val knownThreadStamps = mutableMapOf<String, Long>()
    private val knownBucketIds = mutableSetOf<String>()
    private val knownFreeUntilByUid = mutableMapOf<String, Long>()
    private var lastBatterySyncedCircleId: String? = null
    private var lastBatterySyncAtMs: Long = 0L
    private var lastLocationSyncAtMs: Long = 0L
    private val locationSyncInFlight = java.util.concurrent.atomic.AtomicBoolean(false)
    private var lastBatterySyncedPercent: Int? = null
    private val archivedCircleIds = mutableSetOf<String>()
    private val syncedHistoryKeyByCircle = mutableMapOf<String, String>()
    private var lastWidgetSnapshot: KithWidgetSnapshot? = null
    private val crossCircleJobs = mutableMapOf<String, kotlinx.coroutines.Job>()
    private val crossBaselineThreads = mutableSetOf<String>()
    private val crossBaselineMoments = mutableSetOf<String>()
    private val crossBaselinePolls = mutableSetOf<String>()
    private val crossBaselineMembers = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            MediaCompressor.pruneOldLocalVideos(appContext)
        }
        // Watch ALL other joined circles so notifications arrive even when browsing a different circle
        viewModelScope.launch {
            combine(userCircles, activeCircleIdFlow) { circles, activeId ->
                circles to activeId
            }.collect { (circles, activeId) ->
                val targetOtherIds = circles
                    .filter { it.id != activeId }
                    .map { it.id }
                    .toSet()
                val toCancel = crossCircleJobs.keys.filter { it !in targetOtherIds }
                toCancel.forEach { cid ->
                    crossCircleJobs.remove(cid)?.cancel()
                }
                circles.filter { it.id in targetOtherIds }.forEach { otherCircle ->
                    val cid = otherCircle.id
                    if (cid in crossCircleJobs) return@forEach
                    crossCircleJobs[cid] = viewModelScope.launch {
                        // Threads (new messages in other circles)
                        launch {
                            repository.observeThreads(cid, currentUserId)
                                .catch { }
                                .collect { threads ->
                                    val cfg = settings.value
                                    if (cid !in crossBaselineThreads) {
                                        crossBaselineThreads += cid
                                        threads.forEach { t ->
                                            knownThreadStamps[t.id] = (t.lastMessageAt ?: t.updatedAt)?.toDate()?.time ?: 0L
                                        }
                                        return@collect
                                    }
                                    val myName = (gateState.value as? GateState.Active)?.space?.userAccount?.displayName
                                    threads.forEach { t ->
                                        val stamp = (t.lastMessageAt ?: t.updatedAt)?.toDate()?.time ?: 0L
                                        val prev = knownThreadStamps[t.id] ?: 0L
                                        if (stamp > prev && t.lastSenderName.isNotBlank() && t.lastSenderName != myName) {
                                            knownThreadStamps[t.id] = stamp
                                            notificationHelper.maybeNotify(
                                                settings = cfg,
                                                category = NotificationCategory.MESSAGES,
                                                notifId = t.id.hashCode(),
                                                title = "${otherCircle.name} · ${t.title}",
                                                body = "${t.lastSenderName}: ${t.lastMessageText}",
                                                openTab = "chats",
                                                openThreadId = t.id,
                                                openCircleId = cid
                                            )
                                        } else if (stamp > prev) {
                                            knownThreadStamps[t.id] = stamp
                                        }
                                    }
                                }
                        }
                        // Moments (new stories in other circles)
                        launch {
                            repository.observeMoments(cid, currentUserId)
                                .catch { }
                                .collect { moments ->
                                    val cfg = settings.value
                                    if (cid !in crossBaselineMoments) {
                                        crossBaselineMoments += cid
                                        moments.forEach { knownMomentIds += it.id }
                                        return@collect
                                    }
                                    moments.firstOrNull { it.id !in knownMomentIds && it.authorId != currentUserId }?.let { m ->
                                        notificationHelper.maybeNotify(
                                            settings = cfg,
                                            category = NotificationCategory.MOMENTS,
                                            notifId = m.id.hashCode(),
                                            title = "${otherCircle.name} · ${m.authorName}",
                                            body = "Shared a Moment: ${m.caption.ifBlank { m.trackTitle ?: m.mediaTypeEnum().label }}",
                                            openTab = "feed",
                                            openCircleId = cid
                                        )
                                    }
                                    moments.forEach { knownMomentIds += it.id }
                                }
                        }
                        // Polls (new polls in other circles)
                        launch {
                            planningRepository.observePolls(cid, currentUserId)
                                .catch { }
                                .collect { polls ->
                                    val cfg = settings.value
                                    if (cid !in crossBaselinePolls) {
                                        crossBaselinePolls += cid
                                        polls.forEach { knownPollIds += it.id }
                                        return@collect
                                    }
                                    polls.firstOrNull { it.id !in knownPollIds && it.creatorId != currentUserId }?.let { p ->
                                        notificationHelper.maybeNotify(
                                            settings = cfg,
                                            category = NotificationCategory.POLLS,
                                            notifId = p.id.hashCode(),
                                            title = "New poll in ${otherCircle.name}",
                                            body = p.question,
                                            openTab = "plans",
                                            openCircleId = cid,
                                            openPlansSection = "polls"
                                        )
                                    }
                                    polls.forEach { knownPollIds += it.id }
                                }
                        }
                        // Free now pings in other circles
                        launch {
                            repository.observeCircleMembers(cid, currentUserId)
                                .catch { }
                                .collect { members ->
                                    val cfg = settings.value
                                    val now = System.currentTimeMillis()
                                    if (cid !in crossBaselineMembers) {
                                        crossBaselineMembers += cid
                                        members.forEach { m ->
                                            knownFreeUntilByUid["${cid}_${m.userId}"] = m.freeUntilEpochMs ?: 0L
                                        }
                                        return@collect
                                    }
                                    members.filter { it.userId != currentUserId }.forEach { m ->
                                        val key = "${cid}_${m.userId}"
                                        val prevUntil = knownFreeUntilByUid[key] ?: 0L
                                        val currUntil = m.freeUntilEpochMs ?: 0L
                                        if (currUntil > prevUntil && m.isFreeNow(now)) {
                                            knownFreeUntilByUid[key] = currUntil
                                            notificationHelper.maybeNotify(
                                                settings = cfg,
                                                category = NotificationCategory.FREE_PINGS,
                                                notifId = ("free_$key").hashCode(),
                                                title = "${m.displayName} is free (${otherCircle.name})",
                                                body = m.freeStatusNote.orEmpty().ifBlank { "Tap to message them directly." },
                                                openTab = "chats",
                                                openDmUid = m.userId,
                                                openCircleId = cid
                                            )
                                        } else if (currUntil != prevUntil) {
                                            knownFreeUntilByUid[key] = currUntil
                                        }
                                    }
                                }
                        }
                    }
                }
            }
        }
        // Automatically pull & update location across all circles as soon as BOTH a circle and the opt-in setting are ready
        viewModelScope.launch {
            combine(activeCircleIdFlow, settings) { cid, cfg ->
                Triple(cid, cfg.autoUpdateLocationOnOpen, cfg.defaultGhostLocation)
            }.collect { (cid, autoLoc, ghost) ->
                if (cid != null && autoLoc && !ghost) {
                    refreshLocationIfOptedIn(cid, appContext, force = false)
                }
            }
        }
        viewModelScope.launch {
            gateState.collect { state ->
                if (state is GateState.Active) {
                    val space = state.space
                    val cid = space.circle.id
                    if (activeCircleIdFlow.value != cid) activeCircleIdFlow.value = cid
                    val now = System.currentTimeMillis()
                    val cfg = settings.value

                    // Sync opt-in battery percentage, FCM token & local calendars once per circle open
                    if (lastBatterySyncedCircleId != cid) {
                        lastBatterySyncedCircleId = cid
                        viewModelScope.launch {
                            com.example.data.KithMessagingService.syncCurrentToken(appContext, cfg)
                            com.example.data.KithBackgroundCheckService.markCheckedNow(appContext)
                            com.example.data.KithBackgroundCheckService.schedule(appContext)
                        }
                        if (cfg.shareBattery) {
                            refreshBatteryIfOptedIn(cid, true, force = true)
                        }
                        if (cfg.showCalendarBusy) {
                            refreshCalendarBusyBlocks()
                        }
                        if (cfg.showPersonalCalendar) {
                            refreshPersonalCalendarEvents()
                        }
                    }

                    // Gentle one-time background pass per circle: slim older photos & delete expired 24h moments
                    if (cid !in archivedCircleIds) {
                        archivedCircleIds += cid
                        optimizeOlderOwnedPosts(space)
                        viewModelScope.launch {
                            val removed = repository.purgeExpiredMoments(cid, space.moments)
                            if (removed > 0) {
                                com.example.data.KithDiagnostics.recordEvent("Cleanup", "Deleted $removed expired moments")
                            }
                            val removedPosts = repository.purgeExpiredPosts(cid, space.posts)
                            if (removedPosts > 0) {
                                com.example.data.KithDiagnostics.recordEvent("Cleanup", "Deleted $removedPosts expired posts")
                            }
                            repository.purgeStaleDebtReminders(cid, space.circle.isAdmin(currentUserId))
                        }
                    }

                    // Re-sync existing circle history whenever roster or share toggle changes
                    val rosterSyncKey = "${space.circle.memberUids.sorted().joinToString(",")}|${space.circle.shareExistingInfoWithNewMembers}"
                    if (syncedHistoryKeyByCircle[cid] != rosterSyncKey) {
                        syncedHistoryKeyByCircle[cid] = rosterSyncKey
                        viewModelScope.launch {
                            repository.syncCircleWideHistoryForMembers(space.circle)
                        }
                    }

                    // Fetch Open-Meteo weather for upcoming events & outdoor bucket list items
                    refreshWeatherForSpace(space)

                    // Update Android Home Screen Widget snapshot
                    pushWidgetUpdate(space)

                    if (cid !in baselineCircleIds) {
                        baselineCircleIds += cid
                        space.moments.forEach { knownMomentIds += it.id }
                        space.polls.forEach { knownPollIds += it.id }
                        space.bucketList.forEach { knownBucketIds += it.id }
                        space.members.forEach { m ->
                            knownFreeUntilByUid["${cid}_${m.userId}"] = m.freeUntilEpochMs ?: 0L
                        }
                        space.threads.forEach { t ->
                            knownThreadStamps[t.id] = (t.lastMessageAt ?: t.updatedAt)?.toDate()?.time ?: 0L
                        }
                    } else {
                        // I'm Free / IRL Ping alert (opens direct chat on tap)
                        space.members.filter { it.userId != currentUserId }.forEach { m ->
                            val freeKey = "${cid}_${m.userId}"
                            val prevUntil = knownFreeUntilByUid[freeKey] ?: 0L
                            val currUntil = m.freeUntilEpochMs ?: 0L
                            if (currUntil > prevUntil && m.isFreeNow(now)) {
                                knownFreeUntilByUid[freeKey] = currUntil
                                notificationHelper.maybeNotify(
                                    settings = cfg,
                                    category = NotificationCategory.FREE_PINGS,
                                    notifId = ("free_$freeKey").hashCode(),
                                    title = "${m.displayName} is free right now",
                                    body = m.freeStatusNote.orEmpty().ifBlank { "Tap to message them directly." },
                                    openTab = "chats",
                                    openDmUid = m.userId,
                                    openCircleId = cid
                                )
                            } else if (currUntil != prevUntil) {
                                knownFreeUntilByUid[freeKey] = currUntil
                            }
                        }

                        space.moments.firstOrNull { it.id !in knownMomentIds && it.authorId != currentUserId }?.let { m ->
                            notificationHelper.maybeNotify(
                                cfg, NotificationCategory.MOMENTS, m.id.hashCode(),
                                "${m.authorName} shared a Moment",
                                m.caption.ifBlank { m.trackTitle ?: m.mediaTypeEnum().label },
                                openTab = "feed",
                                openCircleId = cid
                            )
                        }
                        space.moments.forEach { knownMomentIds += it.id }

                        space.polls.firstOrNull { it.id !in knownPollIds && it.creatorId != currentUserId }?.let { p ->
                            notificationHelper.maybeNotify(
                                cfg, NotificationCategory.POLLS, p.id.hashCode(),
                                "New poll in ${space.circle.name}",
                                p.question,
                                openTab = "plans",
                                openCircleId = cid,
                                openPlansSection = "polls"
                            )
                        }
                        space.polls.forEach { knownPollIds += it.id }

                        space.bucketList.firstOrNull { it.id !in knownBucketIds && it.creatorId != currentUserId }?.let { b ->
                            notificationHelper.maybeNotify(
                                cfg, NotificationCategory.BUCKET_LIST, b.id.hashCode(),
                                "New shared list idea",
                                b.title,
                                openTab = "plans",
                                openCircleId = cid,
                                openPlansSection = "bucket"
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
                                    "${t.lastSenderName}: ${t.lastMessageText}",
                                    openTab = "chats",
                                    openThreadId = t.id,
                                    openCircleId = cid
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

    private fun refreshWeatherForSpace(space: CircleSpaceData) {
        viewModelScope.launch {
            val updates = _weatherByKey.value.toMutableMap()
            var changed = false
            val now = System.currentTimeMillis()
            space.events.take(8).forEach { ev ->
                val lat = ev.latitude
                val lng = ev.longitude
                val targetMs = ev.eventDateEpochMs.takeIf { it > 0L } ?: ev.leadingProposedDateEpochMs() ?: now
                if (lat != null && lng != null && !updates.containsKey("ev_${ev.id}")) {
                    WeatherService.getForecast(lat, lng, targetMs)?.let { fc ->
                        updates["ev_${ev.id}"] = fc
                        changed = true
                    }
                }
            }
            space.bucketList.filter { !it.completed }.take(6).forEach { b ->
                val lat = b.latitude
                val lng = b.longitude
                if (lat != null && lng != null && !updates.containsKey("bk_${b.id}")) {
                    WeatherService.getForecast(lat, lng, now)?.let { fc ->
                        updates["bk_${b.id}"] = fc
                        changed = true
                    }
                }
            }
            if (changed) {
                _weatherByKey.value = updates
                pushWidgetUpdate(space)
            }
        }
    }

    private fun pushWidgetUpdate(space: CircleSpaceData) {
        val nextEv = space.nextUpcomingEvent()
        val freeList = space.freeFriends(currentUserId)
        val weather = nextEv?.let { _weatherByKey.value["ev_${it.id}"]?.badgeText }
            ?: _weatherByKey.value.values.firstOrNull()?.badgeText
            ?: "Open Kith"
        val planMeta = if (nextEv != null) {
            val t = nextEv.eventDateEpochMs.takeIf { it > 0L } ?: nextEv.leadingProposedDateEpochMs() ?: 0L
            val fmt = if (t > 0L) SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault()).format(Date(t)) else "Date voting"
            "$fmt · ${nextEv.locationName.ifBlank { space.circle.name }}"
        } else {
            "Tap to propose a plan with your circle"
        }
        val now = System.currentTimeMillis()
        val nextCountdown = space.countdowns
            .filter { it.targetDateEpochMs >= now - 86_400_000L }
            .minByOrNull { it.targetDateEpochMs }
        val countdownBadge = when {
            nextCountdown != null -> {
                val d = nextCountdown.daysRemaining(now)
                if (d == 0L) "Today" else "${d}d"
            }
            nextEv != null -> {
                val t = nextEv.eventDateEpochMs.takeIf { it > 0L } ?: nextEv.leadingProposedDateEpochMs() ?: 0L
                if (t > now) {
                    val d = ((t - now) / 86_400_000L)
                    if (d == 0L) "Today" else "${d}d"
                } else ""
            }
            else -> ""
        }
        val countdownTitle = nextCountdown?.title ?: nextEv?.title ?: "No countdown yet"
        val countdownDays = when {
            nextCountdown != null -> {
                val d = nextCountdown.daysRemaining(now)
                if (d == 0L) "Today" else "${d}d"
            }
            nextEv != null -> {
                val t = nextEv.eventDateEpochMs.takeIf { it > 0L } ?: nextEv.leadingProposedDateEpochMs() ?: 0L
                if (t > now) {
                    val d = ((t - now) / 86_400_000L)
                    if (d == 0L) "Today" else "${d}d"
                } else "—"
            }
            else -> "—"
        }
        val countdownDateLabel = when {
            nextCountdown != null -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(nextCountdown.targetDateEpochMs))
            nextEv != null -> {
                val t = nextEv.eventDateEpochMs.takeIf { it > 0L } ?: nextEv.leadingProposedDateEpochMs() ?: 0L
                if (t > 0L) SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(t)) else "Date voting"
            }
            else -> "Tap to add one"
        }
        val freeLabel = when (freeList.size) {
            0 -> "No one marked free yet"
            1 -> "${freeList.first().displayName} is free"
            else -> "${freeList.first().displayName} + ${freeList.size - 1} free"
        }
        val snapshot = KithWidgetSnapshot(
            circleId = space.circle.id,
            circleName = space.circle.name,
            planTitle = nextEv?.title ?: "No upcoming plan yet",
            planMeta = planMeta,
            weatherBadge = weather,
            countdownBadge = countdownBadge,
            countdownTitle = countdownTitle,
            countdownDays = countdownDays,
            countdownDateLabel = countdownDateLabel,
            freeLabel = freeLabel,
            freeCount = freeList.size,
            firstFreeUid = freeList.firstOrNull()?.userId
        )
        if (snapshot == lastWidgetSnapshot) return
        lastWidgetSnapshot = snapshot
        KithWidgetCache.saveAndRefresh(appContext, snapshot)
    }

    fun refreshCalendarBusyBlocks() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val end = now + 30L * 86_400_000L
            _busyBlocks.value = DeviceContextHelper.loadBusyBlocks(appContext, now - 86_400_000L, end)
        }
    }

    fun refreshPersonalCalendarEvents() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val start = now - 14L * 86_400_000L
            val end = now + 60L * 86_400_000L
            _personalCalendarEvents.value = DeviceContextHelper.loadPersonalCalendarEvents(appContext, start, end)
        }
    }

    fun refreshBatteryIfOptedIn(circleId: String, shareEnabled: Boolean, force: Boolean = false) {
        viewModelScope.launch {
            val pct = if (shareEnabled) DeviceContextHelper.readBatteryPercent(appContext) else null
            val now = System.currentTimeMillis()
            val shouldWrite = force ||
                !shareEnabled ||
                lastBatterySyncedCircleId != circleId ||
                pct != lastBatterySyncedPercent ||
                (now - lastBatterySyncAtMs) >= 60_000L
            if (!shouldWrite) return@launch
            lastBatterySyncedCircleId = circleId
            lastBatterySyncedPercent = pct
            lastBatterySyncAtMs = now
            repository.updateBatteryStatus(circleId, shareEnabled, pct)
        }
    }

    fun refreshLocationIfOptedIn(
        circleId: String? = activeCircleIdFlow.value,
        context: Context,
        force: Boolean = false,
        ignoreSettingsFlag: Boolean = false,
        ignoreGhostFlag: Boolean = false,
        bypassCooldown: Boolean = false,
        showFeedbackToast: Boolean = false
    ) {
        val cfg = settings.value
        if (!ignoreSettingsFlag && !cfg.autoUpdateLocationOnOpen) return
        if (!ignoreGhostFlag && cfg.defaultGhostLocation) {
            _locationSyncStatus.value = LocationSyncStatus.Error("Paused while Private check-ins is on")
            if (showFeedbackToast) _actionMessage.value = "Turn off Private check-ins to update your pin."
            return
        }
        val hasFine = androidx.core.content.ContextCompat.checkSelfPermission(
            appContext,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val hasCoarse = androidx.core.content.ContextCompat.checkSelfPermission(
            appContext,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) {
            _locationSyncStatus.value = LocationSyncStatus.Error(
                reason = "Location permission needed",
                needsPermission = true
            )
            if (showFeedbackToast) _actionMessage.value = "Grant location permission to update your pin."
            return
        }
        if (!LocationHelper.isDeviceLocationEnabled(appContext)) {
            _locationSyncStatus.value = LocationSyncStatus.Error(
                reason = "Device GPS/Location is turned off",
                isGpsOff = true
            )
            if (showFeedbackToast) _actionMessage.value = "Turn on Location (GPS) in device settings."
            return
        }

        val now = System.currentTimeMillis()
        val cooldownMs = if (force) 15_000L else 60_000L
        if (!bypassCooldown && lastLocationSyncAtMs > 0L && (now - lastLocationSyncAtMs) < cooldownMs) return
        if (!locationSyncInFlight.compareAndSet(false, true)) return

        _locationSyncStatus.value = LocationSyncStatus.Updating
        viewModelScope.launch {
            try {
                LocationHelper.fetchAppOpenLocation(appContext).onSuccess { resolved ->
                    repository.updateLocationAcrossAllCircles(
                        circleId = circleId,
                        locationLabel = resolved.label,
                        latitude = resolved.latitude,
                        longitude = resolved.longitude
                    ).onSuccess {
                        val syncedAt = System.currentTimeMillis()
                        lastLocationSyncAtMs = syncedAt
                        _locationSyncStatus.value = LocationSyncStatus.Updated(resolved.label, syncedAt)
                        if (showFeedbackToast) {
                            _actionMessage.value = "Location updated: ${resolved.label}"
                        }
                        com.example.data.KithDiagnostics.recordEvent(
                            "LocationSync",
                            "Updated pin: ${resolved.label}"
                        )
                    }.onFailure { err ->
                        val msg = err.localizedMessage?.take(90) ?: "Could not save location to circle"
                        _locationSyncStatus.value = LocationSyncStatus.Error(msg)
                        if (showFeedbackToast) _actionMessage.value = msg
                        com.example.data.KithDiagnostics.recordError(
                            "LocationSync",
                            "Failed writing location across circles",
                            err
                        )
                    }
                }.onFailure { err ->
                    val gpsOff = err.message?.contains("turned off", ignoreCase = true) == true
                    val perm = err is SecurityException
                    val msg = err.localizedMessage?.take(90) ?: "Location unavailable right now"
                    _locationSyncStatus.value = LocationSyncStatus.Error(
                        reason = msg,
                        isGpsOff = gpsOff,
                        needsPermission = perm
                    )
                    if (showFeedbackToast) _actionMessage.value = msg
                    com.example.data.KithDiagnostics.recordError(
                        "LocationSync",
                        "App-open location fetch failed",
                        err
                    )
                }
            } finally {
                locationSyncInFlight.set(false)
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
    val messagesState: StateFlow<UiState<List<ChatMessage>>> = combine(_activeThreadId, _messageLimit) { pair, limit ->
        pair to limit
    }
        .flatMapLatest { (pair, limit) ->
            if (pair == null) flowOf(UiState.Success(emptyList()))
            else repository.observeMessages(pair.first, pair.second, currentUserId, limitCount = limit).toSafeUiState("messages")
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
    private val busyTracker = BusyTracker(_isBusy)
    val isBusy: StateFlow<Boolean> = busyTracker.isBusy

    private fun launchBusy(
        quiet: Boolean = false,
        timeoutMs: Long = BUSY_TIMEOUT_MILLIS,
        onTimeoutMessage: String = "Taking too long — check your connection and try again.",
        onFailureMessage: ((Throwable) -> String)? = null,
        block: suspend () -> Unit
    ) {
        viewModelScope.launch {
            try {
                busyTracker.run(quiet = quiet) {
                    withTimeout(timeoutMs) {
                        block()
                    }
                }
            } catch (_: TimeoutCancellationException) {
                if (!quiet) _actionMessage.value = onTimeoutMessage
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.w(TAG, "Busy action failed", e)
                if (!quiet) {
                    _actionMessage.value = onFailureMessage?.invoke(e)
                        ?: e.localizedMessage
                        ?: "Something went wrong. Please try again."
                }
            }
        }
    }

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _gateError = MutableStateFlow<String?>(null)
    val gateError: StateFlow<String?> = _gateError.asStateFlow()

    private val _compressedMedia = MutableStateFlow<CompressedMediaResult?>(null)
    val compressedMedia: StateFlow<CompressedMediaResult?> = _compressedMedia.asStateFlow()

    private val _isCompressingMedia = MutableStateFlow(false)
    val isCompressingMedia: StateFlow<Boolean> = _isCompressingMedia.asStateFlow()

    private val _videoUploadProgress = MutableStateFlow<Float?>(null)
    val videoUploadProgress: StateFlow<Float?> = _videoUploadProgress.asStateFlow()

    private val _videoUploadLabel = MutableStateFlow<String?>(null)
    val videoUploadLabel: StateFlow<String?> = _videoUploadLabel.asStateFlow()

    private val _pendingOnboardingCircleId = MutableStateFlow<String?>(null)
    val pendingOnboardingCircleId: StateFlow<String?> = _pendingOnboardingCircleId.asStateFlow()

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

    // --- Auto-Saving Settings ---

    fun setShareBattery(circleId: String, enabled: Boolean) = viewModelScope.launch {
        settingsPreferences.setShareBattery(enabled)
        refreshBatteryIfOptedIn(circleId, enabled)
    }

    fun setAutoUpdateLocationOnOpen(circleId: String? = activeCircleIdFlow.value, enabled: Boolean) = viewModelScope.launch {
        settingsPreferences.setAutoUpdateLocationOnOpen(enabled)
        if (enabled) {
            if (settings.value.defaultGhostLocation) {
                settingsPreferences.setDefaultGhostLocation(false)
            }
            refreshLocationIfOptedIn(
                circleId = circleId,
                context = appContext,
                force = true,
                ignoreSettingsFlag = true,
                ignoreGhostFlag = true,
                bypassCooldown = true
            )
        }
    }

    fun setDefaultGhostLocation(enabled: Boolean) = viewModelScope.launch {
        settingsPreferences.setDefaultGhostLocation(enabled)
    }

    fun setShowCalendarBusy(enabled: Boolean) = viewModelScope.launch {
        settingsPreferences.setShowCalendarBusy(enabled)
        if (enabled) refreshCalendarBusyBlocks() else _busyBlocks.value = emptyList()
    }

    fun setShowPersonalCalendar(enabled: Boolean) = viewModelScope.launch {
        settingsPreferences.setShowPersonalCalendar(enabled)
        if (enabled) refreshPersonalCalendarEvents() else _personalCalendarEvents.value = emptyList()
    }

    fun setThemeId(themeId: String) = viewModelScope.launch {
        settingsPreferences.setThemeId(themeId)
    }

    fun setNavBarStyle(style: String) = viewModelScope.launch {
        settingsPreferences.setNavBarStyle(style)
    }

    fun setShareNowSpinning(enabled: Boolean) = viewModelScope.launch {
        settingsPreferences.setShareNowSpinning(enabled)
    }

    fun setMediaDataSaver(enabled: Boolean) = viewModelScope.launch {
        settingsPreferences.setMediaDataSaver(enabled)
    }

    fun setNotificationToggle(category: String, enabled: Boolean) = viewModelScope.launch {
        settingsPreferences.setNotificationToggle(category, enabled)
        // Push updated alert preferences to the device's FCM record so Cloud Functions respect them
        val updated = when (category) {
            "messages" -> settings.value.copy(notifyMessages = enabled)
            "free" -> settings.value.copy(notifyFreePings = enabled)
            "moments" -> settings.value.copy(notifyMoments = enabled)
            "polls" -> settings.value.copy(notifyPolls = enabled)
            "events" -> settings.value.copy(notifyEventsCountdowns = enabled)
            "bucket" -> settings.value.copy(notifyBucketList = enabled)
            "burst" -> settings.value.copy(groupBurstAlerts = enabled)
            "mentions_only" -> settings.value.copy(onlyMentionsInGroups = enabled)
            else -> settings.value
        }
        com.example.data.KithDiagnostics.recordEvent("Settings", "Notification $category = $enabled")
        com.example.data.KithMessagingService.syncCurrentToken(appContext, updated)
    }

    fun setShowDecemberRecap(enabled: Boolean) = viewModelScope.launch {
        settingsPreferences.setShowDecemberRecap(enabled)
    }

    fun reportActionMessage(message: String) {
        _actionMessage.value = message
    }

    fun setShowReadReceipts(enabled: Boolean) = viewModelScope.launch {
        settingsPreferences.setShowReadReceipts(enabled)
    }

    fun setShowTypingIndicator(enabled: Boolean) = viewModelScope.launch {
        settingsPreferences.setShowTypingIndicator(enabled)
    }

    fun setDefaultPhotoFilter(filterId: String) = viewModelScope.launch {
        settingsPreferences.setDefaultPhotoFilter(filterId)
    }

    fun setDefaultTravelMode(mode: String) = viewModelScope.launch {
        settingsPreferences.setDefaultTravelMode(mode)
    }

    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch {
        settingsPreferences.setHapticsEnabled(enabled)
    }

    fun setAutoSaveProfile(enabled: Boolean) = viewModelScope.launch {
        settingsPreferences.setAutoSaveProfile(enabled)
    }

    fun savePlanDraft(draft: com.example.data.PlanDraft) = viewModelScope.launch {
        if (draft.hasMeaningfulContent()) {
            settingsPreferences.savePlanDraft(draft.copy(savedAtMs = System.currentTimeMillis()).encode())
        } else {
            settingsPreferences.clearPlanDraft()
        }
    }

    fun clearPlanDraft() = viewModelScope.launch {
        settingsPreferences.clearPlanDraft()
    }

    fun saveCustomPlanTemplate(template: com.example.data.ChecklistTemplate) = viewModelScope.launch {
        settingsPreferences.saveCustomPlanTemplate(template)
        _actionMessage.value = "Saved \"${template.label}\" as template"
    }

    fun deleteCustomPlanTemplate(templateId: String) = viewModelScope.launch {
        settingsPreferences.deleteCustomPlanTemplate(templateId)
        _actionMessage.value = "Template removed"
    }

    fun resyncPushNotifications() = launchBusy(timeoutMs = 8_000L) {
        runCatching {
            com.example.data.KithMessagingService.syncCurrentToken(appContext, settings.value)
        }.onSuccess {
            _actionMessage.value = "Push notifications refreshed"
        }.onFailure {
            _actionMessage.value = "Could not refresh notification token"
        }
    }

    private fun optimizeOlderOwnedPosts(space: CircleSpaceData) {
        val archiveCutoffMs = System.currentTimeMillis() - 7L * 86_400_000L
        val candidates = space.posts
            .filter { post ->
                post.authorId == currentUserId &&
                    !post.mediaPreviewB64.isNullOrBlank() &&
                    !post.mediaPreviewB64.startsWith("http") &&
                    post.mediaPreviewB64.length > 82_000 &&
                    (post.createdAt?.toDate()?.time ?: Long.MAX_VALUE) < archiveCutoffMs
            }
            .take(3)
        if (candidates.isEmpty()) return

        viewModelScope.launch {
            for (post in candidates) {
                val original = post.mediaPreviewB64 ?: continue
                val slimmer = MediaCompressor.recompressBase64ForArchive(original) ?: continue
                repository.shrinkPostMediaPreview(space.circle.id, post.id, slimmer)
            }
        }
    }

    fun markFeedSeen(epochMs: Long = System.currentTimeMillis()) = viewModelScope.launch {
        settingsPreferences.setLastSeenFeedEpochMs(epochMs)
    }

    fun completeOnboarding(circleId: String?) = viewModelScope.launch {
        _pendingOnboardingCircleId.value = null
        settingsPreferences.setOnboardingCompleted(true)
        repository.markOnboardingDone()
        if (circleId != null && settings.value.shareBattery) {
            refreshBatteryIfOptedIn(circleId, true)
        }
    }

    fun restartOnboarding(circleId: String?) = viewModelScope.launch {
        settingsPreferences.setOnboardingCompleted(false)
        _pendingOnboardingCircleId.value = circleId
    }

    // --- I'm Free / IRL Ping ---

    fun toggleFreeStatus(space: CircleSpaceData, freeNow: Boolean, note: String = "", durationHours: Int = 2) {
        viewModelScope.launch {
            val untilMs = if (freeNow) System.currentTimeMillis() + durationHours * 3_600_000L else 0L
            repository.setFreeStatus(space.circle.id, freeNow, note.trim(), durationHours)
                .onSuccess {
                    _actionMessage.value = if (freeNow) "Marked free for ${durationHours}h" else "Status cleared"
                }
                .onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Could not update availability."
                }
        }
    }

    // --- Circles & Admin Governance ---

    fun switchCircle(circleId: String) {
        viewModelScope.launch {
            _activeThreadId.value = null
            _selectedPostForComments.value = null
            _selectedBucketForPhotos.value = null
            repository.switchActiveCircle(circleId)
                .onSuccess {
                    // Sync spinning tracks asynchronously so switching circles feels instant
                    viewModelScope.launch(Dispatchers.IO) {
                        repository.syncSpinningTracksToCircle(circleId)
                    }
                }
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
        launchBusy {
            _gateError.value = null
            val res = repository.redeemInviteAndJoinCircle(
                rawCode = code,
                displayName = displayName,
                handle = handle,
                avatarEmoji = emoji,
                accentHex = "#D9622B",
                musicGenres = genres,
                topArtists = artists
            )
            res.onSuccess {
                _actionMessage.value = "Joined circle"
                onSuccess()
            }.onFailure {
                _gateError.value = it.localizedMessage ?: "Failed to redeem invite."
            }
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
        seedStarterSpaces: Boolean = true,
        circleType: String = "FRIENDS",
        onSuccess: () -> Unit = {}
    ) {
        launchBusy {
            _gateError.value = null
            val res = repository.createCircleWithStarterSpace(
                circleName = circleName,
                circleDescription = circleDesc,
                displayName = displayName,
                handle = handle,
                avatarEmoji = emoji,
                accentHex = "#D9622B",
                musicGenres = genres,
                topArtists = artists,
                seedStarterGroups = seedStarterSpaces,
                circleType = circleType
            )
            res.onSuccess { newCircleId ->
                // Trigger creator onboarding flow whenever a brand new circle is created
                _pendingOnboardingCircleId.value = newCircleId
                _actionMessage.value = "Created $circleName"
                onSuccess()
            }.onFailure {
                _gateError.value = it.localizedMessage ?: "Failed to create circle."
            }
        }
    }

    fun deleteCircle(space: CircleSpaceData, allCircleIds: List<String>, onDeleted: () -> Unit = {}) {
        launchBusy {
            _activeThreadId.value = null
            _selectedPostForComments.value = null
            _selectedBucketForPhotos.value = null
            repository.deleteCircle(space.circle, allCircleIds)
                .onSuccess {
                    _actionMessage.value = "Deleted ${space.circle.name}"
                    onDeleted()
                }
                .onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Could not delete circle."
                }
        }
    }

    fun updateCircleIdentity(
        space: CircleSpaceData,
        name: String,
        description: String,
        coverPhotoB64: String?
    ) {
        launchBusy {
            repository.updateCircleIdentity(space.circle, name, description, coverPhotoB64)
                .onSuccess { _actionMessage.value = "Circle updated" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update circle." }
        }
    }

    fun toggleCircleAdmin(space: CircleSpaceData, targetUid: String, makeAdmin: Boolean) {
        viewModelScope.launch {
            repository.toggleCircleAdmin(space.circle, targetUid, makeAdmin)
                .onSuccess { _actionMessage.value = if (makeAdmin) "Promoted to admin" else "Removed admin role" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update admin role." }
        }
    }

    fun removeCircleMember(space: CircleSpaceData, targetUid: String) {
        viewModelScope.launch {
            repository.removeCircleMember(space.circle, targetUid)
                .onSuccess { _actionMessage.value = "Member removed" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not remove member." }
        }
    }

    // --- Media & Spotify (quiet, fast optimization) ---

    private fun activePreset(): CompressionPreset =
        if (settings.value.mediaDataSaver) CompressionPreset.COMPACT else CompressionPreset.BALANCED

    fun compressSelectedPhoto(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isCompressingMedia.value = true
            runCatching { MediaCompressor.compressPhoto(context, uri, activePreset()) }
                .onSuccess { _compressedMedia.value = it }
                .onFailure { _actionMessage.value = "Could not load selected photo." }
            _isCompressingMedia.value = false
        }
    }

    fun compressSelectedVideo(context: Context, uri: Uri) {
        viewModelScope.launch {
            _isCompressingMedia.value = true
            _videoUploadProgress.value = 0.05f
            _videoUploadLabel.value = "Reading video…"

            runCatching {
                MediaCompressor.compressAndResizeVideo(
                    context = context,
                    uri = uri,
                    preset = activePreset(),
                    onProgress = { pct, label ->
                        _videoUploadProgress.value = pct.coerceIn(0.05f, 0.98f)
                        _videoUploadLabel.value = label
                    }
                )
            }.onSuccess {
                _videoUploadProgress.value = 1f
                _videoUploadLabel.value = "Ready to post"
                _compressedMedia.value = it
                delay(180L)
                _videoUploadProgress.value = null
                _videoUploadLabel.value = null
            }.onFailure {
                _videoUploadProgress.value = null
                _videoUploadLabel.value = null
                _actionMessage.value = "Could not prepare selected video."
            }
            _isCompressingMedia.value = false
        }
    }

    fun prepareAvatarPhoto(context: Context, uri: Uri, onReady: (String) -> Unit) {
        launchBusy {
            runCatching { MediaCompressor.compressPhoto(context, uri, CompressionPreset.COMPACT) }
                .onSuccess { onReady(it.previewBase64) }
                .onFailure { _actionMessage.value = "Could not prepare photo." }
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
        locationLabel: String?,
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
    ) {
        val me = space.currentMember ?: return
        launchBusy {
            repository.createMoment(
                circleId = space.circle.id,
                authorName = me.displayName,
                authorEmoji = me.avatarEmoji,
                mediaType = mediaType,
                caption = caption,
                mediaPreviewB64 = mediaPreviewB64,
                audioB64 = audioB64,
                audioDurationMs = audioDurationMs,
                trackTitle = trackTitle,
                trackArtist = trackArtist,
                spotifyUrl = spotifyUrl,
                locationLabel = locationLabel,
                circleMemberUids = space.circle.memberUids,
                trackArtUrl = trackArtUrl,
                overlayText = overlayText,
                overlayX = overlayX,
                overlayY = overlayY,
                overlayScale = overlayScale,
                musicX = musicX,
                musicY = musicY,
                musicScale = musicScale,
                locationX = locationX,
                locationY = locationY,
                locationScale = locationScale,
                mediaZoom = mediaZoom,
                mediaPanX = mediaPanX,
                mediaPanY = mediaPanY,
                pollQuestion = pollQuestion,
                pollOptions = pollOptions,
                pollX = pollX,
                pollY = pollY,
                pollScale = pollScale,
                ratingPrompt = ratingPrompt,
                ratingX = ratingX,
                ratingY = ratingY,
                ratingScale = ratingScale
            ).onSuccess {
                _compressedMedia.value = null
                _resolvedSpotifyTrack.value = null
                _actionMessage.value = "Story shared"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not share story."
            }
        }
    }

    fun publishVideoMoment(
        context: Context,
        space: CircleSpaceData,
        videoUri: Uri,
        caption: String,
        trackTitle: String?,
        trackArtist: String?,
        spotifyUrl: String?,
        locationLabel: String?,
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
    ) {
        val me = space.currentMember ?: return
        val appContext = context.applicationContext
        viewModelScope.launch {
            val createResult = try {
                busyTracker.run {
                    withTimeout(30_000L) {
                        val (posterB64, durationMs) = MediaCompressor.extractQuickPosterBase64(appContext, videoUri)
                        if (durationMs > MediaCompressor.MAX_VIDEO_DURATION_MS) {
                            _actionMessage.value = "Video stories must be 60 seconds or shorter."
                            return@withTimeout null
                        }
                        repository.createMoment(
                            circleId = space.circle.id,
                            authorName = me.displayName,
                            authorEmoji = me.avatarEmoji,
                            mediaType = MomentMediaType.VIDEO,
                            caption = caption,
                            mediaPreviewB64 = posterB64,
                            videoDurationMs = durationMs.takeIf { it > 0L },
                            trackTitle = trackTitle,
                            trackArtist = trackArtist,
                            spotifyUrl = spotifyUrl,
                            locationLabel = locationLabel,
                            circleMemberUids = space.circle.memberUids,
                            trackArtUrl = trackArtUrl,
                            overlayText = overlayText,
                            overlayX = overlayX,
                            overlayY = overlayY,
                            overlayScale = overlayScale,
                            musicX = musicX,
                            musicY = musicY,
                            musicScale = musicScale,
                            locationX = locationX,
                            locationY = locationY,
                            locationScale = locationScale,
                            mediaZoom = mediaZoom,
                            mediaPanX = mediaPanX,
                            mediaPanY = mediaPanY,
                            pollQuestion = pollQuestion,
                            pollOptions = pollOptions,
                            pollX = pollX,
                            pollY = pollY,
                            pollScale = pollScale,
                            ratingPrompt = ratingPrompt,
                            ratingX = ratingX,
                            ratingY = ratingY,
                            ratingScale = ratingScale
                        )
                    }
                }
            } catch (_: TimeoutCancellationException) {
                _actionMessage.value = "Taking too long — check your connection and try again."
                null
            } ?: return@launch
            createResult.onSuccess { momentId ->
                _compressedMedia.value = null
                _resolvedSpotifyTrack.value = null
                _actionMessage.value = "Posting video story in background…"
                launch(Dispatchers.IO) {
                    val compressed = runCatching {
                        MediaCompressor.compressAndResizeVideo(
                            context = appContext,
                            uri = videoUri,
                            preset = CompressionPreset.COMPACT
                        )
                    }.getOrNull()
                    val tempFile = compressed?.localVideoPath?.let { java.io.File(it) }
                        ?.takeIf { it.exists() && it.length() > 0L }
                    if (tempFile == null) {
                        _actionMessage.value = "Could not prepare video story."
                        return@launch
                    }
                    val uploadRes = com.example.data.CloudinaryUploader.uploadCompressedVideo(tempFile) {}
                    runCatching { tempFile.delete() }
                    uploadRes.onSuccess { secureUrl ->
                        repository.updateMomentVideoUrl(space.circle.id, momentId, secureUrl)
                        _actionMessage.value = "Video story shared"
                    }.onFailure { err ->
                        _actionMessage.value = err.localizedMessage ?: "Could not upload video story."
                    }
                }
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not share video story."
            }
        }
    }

    fun editMomentCaption(circleId: String, momentId: String, caption: String) {
        viewModelScope.launch {
            repository.editMoment(circleId, momentId, caption)
                .onSuccess { _actionMessage.value = "Moment updated" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update moment." }
        }
    }

    fun deleteMoment(circleId: String, momentId: String) {
        val target = (gateState.value as? GateState.Active)
            ?.space
            ?.moments
            ?.firstOrNull { it.id == momentId }
        viewModelScope.launch {
            repository.deleteMoment(circleId, momentId)
                .onSuccess {
                    _actionMessage.value = "Moment deleted"
                    if (target != null) {
                        launch(Dispatchers.IO) {
                            cleanupCloudinaryAssets(
                                listOfNotNull(
                                    target.videoUrl?.let { it to "video" },
                                    target.mediaPreviewB64?.takeIf { it.startsWith("http") }?.let { it to "image" }
                                )
                            )
                        }
                    }
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not delete moment." }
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

    fun voteMomentPoll(circleId: String, moment: MomentItem, optionIndex: Int) {
        viewModelScope.launch {
            repository.voteMomentPoll(circleId, moment, optionIndex)
                .onFailure {
                    val msg = it.localizedMessage ?: "Could not save vote."
                    _actionMessage.value = msg
                    com.example.ui.components.KithNoticeBus.error(msg)
                }
        }
    }

    fun rateMoment(circleId: String, moment: MomentItem, stars: Int) {
        val clamped = stars.coerceIn(1, 5)
        viewModelScope.launch {
            repository.rateMoment(circleId, moment, clamped)
                .onSuccess {
                    com.example.ui.components.KithNoticeBus.success("Rated $clamped/5")
                }
                .onFailure {
                    val msg = it.localizedMessage ?: "Could not save rating."
                    _actionMessage.value = msg
                    com.example.ui.components.KithNoticeBus.error(msg)
                }
        }
    }

    fun replyToStoryPrivately(
        space: CircleSpaceData,
        moment: MomentItem,
        replyText: String,
        onSent: () -> Unit = {}
    ) {
        val clean = replyText.trim()
        if (clean.isEmpty()) return
        val me = space.currentMember ?: return
        val author = space.members.firstOrNull { it.userId == moment.authorId } ?: return
        if (author.userId == currentUserId) return
        viewModelScope.launch {
            repository.openOrCreateDmThread(space.circle.id, me, author, space.threads)
                .onSuccess { threadId ->
                    val existing = space.threads.firstOrNull { it.id == threadId }
                    val dmThread = existing ?: ChatThread(
                        id = threadId,
                        circleId = space.circle.id,
                        threadType = com.example.data.model.ChatThreadType.DM.name,
                        title = author.displayName,
                        memberUids = listOf(me.userId, author.userId).distinct()
                    )
                    val subtitle = moment.caption.ifBlank {
                        moment.overlayText ?: moment.pollQuestion ?: moment.ratingPrompt ?: moment.mediaTypeEnum().label
                    }.take(60)
                    repository.sendMessage(
                        circleId = space.circle.id,
                        thread = dmThread,
                        senderName = me.displayName,
                        senderEmoji = me.avatarEmoji,
                        text = clean,
                        attachmentTitle = "Replied to story",
                        attachmentSubtitle = subtitle,
                        mediaPreviewB64 = moment.mediaPreviewB64?.take(60_000)
                    ).onSuccess {
                        _actionMessage.value = "Reply sent to ${author.displayName}"
                        onSent()
                    }.onFailure { err ->
                        _actionMessage.value = err.localizedMessage ?: "Could not send reply."
                    }
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "Could not open private chat."
                }
        }
    }

    // --- Posts & Comments ---

    fun publishPost(
        space: CircleSpaceData,
        linkedThread: ChatThread?,
        mediaType: PostMediaType,
        caption: String,
        trackTitle: String?,
        trackArtist: String?,
        spotifyUrl: String?,
        trackArtUrl: String?,
        locationLabel: String?,
        overridePhotoBase64: String? = null,
        linkedEventId: String? = null,
        linkedEventTitle: String? = null,
        expiresAtEpochMs: Long = 0L,
        extraPhotoUris: List<Uri> = emptyList(),
        audioB64: String? = null,
        audioDurationMs: Long? = null
    ) {
        val me = space.currentMember ?: return
        launchBusy(timeoutMs = 35_000L) {
            val baseMedia = _compressedMedia.value?.let { base ->
                if (mediaType == PostMediaType.PHOTO && !overridePhotoBase64.isNullOrBlank()) {
                    base.copy(previewBase64 = overridePhotoBase64)
                } else {
                    base
                }
            }
            val mediaToSend = if (
                mediaType == PostMediaType.PHOTO &&
                baseMedia != null &&
                baseMedia.previewBase64.isNotBlank() &&
                !baseMedia.previewBase64.startsWith("http") &&
                com.example.data.CloudinaryUploader.isConfigured()
            ) {
                com.example.data.CloudinaryUploader.uploadPhotoBase64(baseMedia.previewBase64)
                    .map { cloudUrl -> baseMedia.copy(previewBase64 = cloudUrl) }
                    .getOrElse { baseMedia }
            } else {
                baseMedia
            }
            val extraPayloads = if (mediaType == PostMediaType.PHOTO && extraPhotoUris.isNotEmpty()) {
                val preset = if (settings.value.mediaDataSaver) CompressionPreset.COMPACT else CompressionPreset.BALANCED
                kotlinx.coroutines.withContext(Dispatchers.IO) {
                    extraPhotoUris.take(5).mapNotNull { uri ->
                        val comp = runCatching {
                            MediaCompressor.compressPhoto(appContext, uri, preset)
                        }.getOrNull() ?: return@mapNotNull null
                        if (com.example.data.CloudinaryUploader.isConfigured()) {
                            com.example.data.CloudinaryUploader.uploadPhotoBase64(comp.previewBase64)
                                .getOrNull()
                                ?: comp.previewBase64.takeIf { it.length <= 160_000 }
                        } else {
                            comp.previewBase64.takeIf { it.length <= 160_000 }
                        }
                    }
                }
            } else emptyList()

            val resolvedTrackId = _resolvedSpotifyTrack.value?.let {
                com.example.data.MusicSearchClient.extractDeezerTrackId(it.spotifyUrl)
            } ?: com.example.data.MusicSearchClient.extractDeezerTrackId(spotifyUrl)
            val res = repository.createPost(
                circleId = space.circle.id,
                authorName = me.displayName,
                authorEmoji = me.avatarEmoji,
                mediaType = mediaType,
                caption = caption,
                compressedMedia = mediaToSend,
                extraPhotoPayloads = extraPayloads,
                audioB64 = audioB64,
                audioDurationMs = audioDurationMs,
                trackTitle = trackTitle,
                trackArtist = trackArtist,
                spotifyUrl = spotifyUrl,
                trackId = resolvedTrackId,
                trackArtUrl = trackArtUrl,
                locationLabel = locationLabel,
                threadId = linkedThread?.id,
                threadTitle = linkedThread?.title,
                linkedEventId = linkedEventId,
                linkedEventTitle = linkedEventTitle,
                targetMemberUids = space.circle.memberUids,
                expiresAtEpochMs = expiresAtEpochMs
            )
            res.onSuccess {
                _compressedMedia.value = null
                _resolvedSpotifyTrack.value = null
                _actionMessage.value = if (!linkedEventTitle.isNullOrBlank()) {
                    "Shared & added to $linkedEventTitle memories"
                } else {
                    "Shared to ${linkedThread?.title ?: space.circle.name}"
                }
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not publish post."
            }
        }
    }

    /**
     * Shows the selected video immediately on the uploader's device playing directly from
     * its original URI, while VideoUploadService prepares and posts it in the background
     * with a calm notification so it finishes even if the user closes Kith.
     */
    fun queueLocalVideoPost(
        context: Context,
        space: CircleSpaceData,
        videoUri: Uri,
        caption: String,
        locationLabel: String? = null,
        linkedEventId: String? = null,
        linkedEventTitle: String? = null,
        expiresAtEpochMs: Long = 0L,
        mediaZoom: Float = 1f,
        mediaPanX: Float = 0f,
        mediaPanY: Float = 0f
    ) {
        val me = space.currentMember ?: return
        val appContext = context.applicationContext
        val localId = "local_vid_${System.nanoTime()}"
        val item = com.example.data.PendingLocalVideo(
            localId = localId,
            circleId = space.circle.id,
            authorName = me.displayName,
            authorEmoji = me.avatarEmoji,
            sourceUri = videoUri,
            caption = caption.trim(),
            locationLabel = locationLabel?.takeIf { it.isNotBlank() },
            linkedEventId = linkedEventId,
            linkedEventTitle = linkedEventTitle,
            expiresAtEpochMs = expiresAtEpochMs,
            mediaZoom = mediaZoom.coerceIn(1f, 3f),
            mediaPanX = mediaPanX.coerceIn(-1f, 1f),
            mediaPanY = mediaPanY.coerceIn(-1f, 1f),
            stage = com.example.data.PendingVideoStage.POSTING,
            progress = 0.08f
        )
        com.example.data.VideoUploadQueue.enqueue(item)
        viewModelScope.launch {
            val (posterB64, durationMs) = MediaCompressor.extractQuickPosterBase64(appContext, videoUri)
            com.example.data.VideoUploadQueue.update(localId) {
                it.copy(
                    instantPosterB64 = posterB64 ?: it.instantPosterB64,
                    durationMs = if (durationMs > 0L) durationMs else it.durationMs
                )
            }
        }
        com.example.data.VideoUploadService.enqueueAndStart(
            context = appContext,
            item = item,
            memberUids = space.circle.memberUids,
            useDataSaver = settings.value.mediaDataSaver
        )
        _actionMessage.value = "Posting video in the background"
    }

    fun retryPendingVideo(context: Context, space: CircleSpaceData, localId: String) {
        val existing = com.example.data.VideoUploadQueue.find(localId) ?: return
        val reset = existing.copy(
            stage = com.example.data.PendingVideoStage.POSTING,
            progress = 0.08f,
            errorMessage = null
        )
        com.example.data.VideoUploadQueue.update(localId) { reset }
        com.example.data.VideoUploadService.enqueueAndStart(
            context = context.applicationContext,
            item = reset,
            memberUids = space.circle.memberUids,
            useDataSaver = settings.value.mediaDataSaver
        )
    }

    fun discardPendingVideo(localId: String) {
        com.example.data.VideoUploadQueue.remove(localId)
    }

    fun editPost(circleId: String, postId: String, caption: String, locationLabel: String?) {
        viewModelScope.launch {
            repository.editPost(circleId, postId, caption, locationLabel)
                .onSuccess { _actionMessage.value = "Post updated" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update post." }
        }
    }

    fun deletePost(circleId: String, postId: String) {
        val target = (gateState.value as? GateState.Active)
            ?.space
            ?.posts
            ?.firstOrNull { it.id == postId }
        viewModelScope.launch {
            repository.deletePost(circleId, postId)
                .onSuccess {
                    _actionMessage.value = "Post deleted"
                    if (target != null) {
                        launch(Dispatchers.IO) {
                            target.localVideoPath?.takeIf { it.isNotBlank() }?.let { p ->
                                runCatching { java.io.File(p).delete() }
                            }
                            val assets = buildList {
                                target.videoUrl?.let { add(it to "video") }
                                target.allPhotoPayloads()
                                    .filter { it.startsWith("http") }
                                    .forEach { add(it to "image") }
                            }
                            cleanupCloudinaryAssets(assets)
                        }
                    }
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not delete post." }
        }
    }

    private suspend fun cleanupCloudinaryAssets(assets: List<Pair<String, String>>) {
        if (assets.isEmpty()) return
        val idToken = runCatching<String?> {
            com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()?.token
        }.getOrNull()
        assets.forEach { (url, resourceType) ->
            com.example.data.CloudinaryUploader.deleteMediaForUrl(
                url = url,
                firebaseIdToken = idToken,
                resourceTypeHint = resourceType
            )
        }
    }

    fun toggleReaction(circleId: String, post: FeedPost, reactionKey: String) {
        if (reactionKey == "heart" && post.authorId == currentUserId) {
            _actionMessage.value = "You can't like your own post"
            return
        }
        viewModelScope.launch {
            repository.togglePostReaction(circleId, post, reactionKey)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update reaction." }
        }
    }

    fun markPostViewed(circleId: String, post: FeedPost) {
        if (post.authorId == currentUserId || currentUserId in post.viewedByUids) return
        viewModelScope.launch {
            repository.markPostViewed(circleId, post)
        }
    }

    fun submitComment(
        space: CircleSpaceData,
        post: FeedPost,
        text: String,
        commentType: PostCommentType = PostCommentType.TEXT,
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
                audioB64 = audioB64,
                audioDurationMs = audioDurationMs
            ).onFailure { _actionMessage.value = it.localizedMessage ?: "Could not post reply." }
        }
    }

    fun toggleCommentLike(circleId: String, post: FeedPost, comment: PostComment) {
        if (comment.authorId == currentUserId) {
            _actionMessage.value = "You can't like your own reply"
            return
        }
        viewModelScope.launch {
            repository.toggleCommentLike(circleId, post.id, comment)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update reply heart." }
        }
    }

    fun editComment(circleId: String, post: FeedPost, commentId: String, newText: String) {
        viewModelScope.launch {
            repository.editComment(circleId, post.id, commentId, newText)
                .onSuccess { _actionMessage.value = "Reply updated" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not edit reply." }
        }
    }

    fun deleteComment(circleId: String, post: FeedPost, commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(circleId, post.id, commentId)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not delete reply." }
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

    // --- Photo Collections ---

    fun addPhotoToCollection(
        context: Context,
        space: CircleSpaceData,
        albumTitle: String,
        caption: String,
        uri: Uri,
        linkedEventId: String? = null
    ) {
        launchBusy(timeoutMs = 30_000L) {
            runCatching { MediaCompressor.compressPhoto(context, uri, CompressionPreset.COMPACT) }
                .fold(
                    onSuccess = { compressed ->
                        val payload = if (com.example.data.CloudinaryUploader.isConfigured()) {
                            com.example.data.CloudinaryUploader.uploadPhotoBase64(compressed.previewBase64)
                                .getOrElse { compressed.previewBase64 }
                        } else {
                            compressed.previewBase64
                        }
                        repository.addCollectionPhoto(
                            circleId = space.circle.id,
                            albumTitle = albumTitle,
                            caption = caption,
                            photoB64 = payload,
                            circleMemberUids = space.circle.memberUids,
                            linkedEventId = linkedEventId
                        ).onSuccess {
                            _actionMessage.value = if (!linkedEventId.isNullOrBlank()) {
                                "Shot added to $albumTitle roll"
                            } else {
                                "Added to $albumTitle"
                            }
                        }.onFailure {
                            _actionMessage.value = it.localizedMessage ?: "Could not save photo."
                        }
                    },
                    onFailure = { _actionMessage.value = "Could not load photo." }
                )
        }
    }

    fun deleteCollectionPhoto(circleId: String, photoId: String) {
        viewModelScope.launch {
            repository.deleteCollectionPhoto(circleId, photoId)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not remove photo." }
        }
    }

    // --- Messaging & Group Spaces ---

    fun startDm(space: CircleSpaceData, friend: CircleMember, onOpened: (String) -> Unit) {
        val me = space.currentMember ?: return
        viewModelScope.launch {
            repository.openOrCreateDmThread(space.circle.id, me, friend, space.threads)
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
        description: String,
        iconKey: String,
        coverPhotoB64: String?,
        memberUids: List<String>,
        includeAllMembers: Boolean = false,
        onOpened: (String) -> Unit
    ) {
        val me = space.currentMember ?: return
        launchBusy {
            val finalMembers = if (includeAllMembers) {
                (memberUids + space.members.map { it.userId }).distinct()
            } else memberUids
            repository.createGroupThread(
                circleId = space.circle.id,
                creatorName = me.displayName,
                title = title,
                description = description,
                iconKey = iconKey,
                coverPhotoB64 = coverPhotoB64,
                memberUids = finalMembers,
                includeAllMembers = includeAllMembers
            ).onSuccess { threadId ->
                openChatThread(space.circle.id, threadId)
                onOpened(threadId)
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not create group space."
            }
        }
    }

    fun updateGroupThread(
        space: CircleSpaceData,
        threadId: String,
        title: String,
        description: String,
        iconKey: String,
        coverPhotoB64: String?,
        memberUids: List<String>,
        includeAllMembers: Boolean? = null
    ) {
        launchBusy {
            val finalMembers = if (includeAllMembers == true) {
                (memberUids + space.members.map { it.userId }).distinct()
            } else memberUids
            repository.updateGroupThread(
                space.circle.id,
                threadId,
                title,
                description,
                iconKey,
                coverPhotoB64,
                finalMembers,
                includeAllMembers
            )
                .onSuccess { _actionMessage.value = "Group updated" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update group." }
        }
    }

    fun deleteGroupThread(space: CircleSpaceData, threadId: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteGroupThread(space.circle.id, threadId)
                .onSuccess {
                    _activeThreadId.value = null
                    _actionMessage.value = "Group removed"
                    onDeleted()
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not delete group." }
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

    fun editMessage(circleId: String, threadId: String, messageId: String, newText: String) {
        viewModelScope.launch {
            repository.editMessage(circleId, threadId, messageId, newText)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not edit message." }
        }
    }

    fun deleteMessage(circleId: String, threadId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteMessage(circleId, threadId, messageId)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not delete message." }
        }
    }

    fun togglePinMessage(circleId: String, thread: ChatThread, messageId: String) {
        viewModelScope.launch {
            repository.togglePinMessage(circleId, thread, messageId)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not pin message." }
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
        launchBusy(timeoutMs = 25_000L) {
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
        }
    }

    fun markThreadRead(circleId: String, thread: ChatThread, readAtMs: Long = System.currentTimeMillis()) {
        if (!settings.value.showReadReceipts) return
        val existingTs = thread.readTimestampByUid()[currentUserId] ?: 0L
        if (readAtMs - existingTs < 1_500L) return
        viewModelScope.launch {
            repository.markThreadRead(circleId, thread, readAtMs)
        }
    }

    fun setThreadTyping(circleId: String, thread: ChatThread, isTyping: Boolean) {
        if (!settings.value.showTypingIndicator) return
        viewModelScope.launch {
            repository.setThreadTyping(circleId, thread, isTyping)
        }
    }

    fun sendFileMessage(
        context: Context,
        space: CircleSpaceData,
        thread: ChatThread,
        uri: Uri,
        replyTo: ChatMessage?
    ) {
        val me = space.currentMember ?: return
        launchBusy(timeoutMs = 25_000L) {
            runCatching {
                withContext(Dispatchers.IO) {
                    val cr = context.contentResolver
                    val mime = cr.getType(uri) ?: "application/octet-stream"
                    var displayName = "attachment"
                    var declaredSize = -1L
                    cr.query(
                        uri,
                        arrayOf(android.provider.OpenableColumns.DISPLAY_NAME, android.provider.OpenableColumns.SIZE),
                        null, null, null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            cursor.getString(0)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                            if (!cursor.isNull(1)) declaredSize = cursor.getLong(1)
                        }
                    }
                    if (declaredSize > 200_000L) {
                        error("File is too large (max 200 KB).")
                    }
                    val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Could not read selected file.")
                    if (bytes.size > 200_000) {
                        error("File is too large (max 200 KB).")
                    }
                    val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    val kbLabel = if (bytes.size >= 1024) "${(bytes.size / 1024)} KB" else "${bytes.size} B"
                    Triple(displayName.take(90), "$kbLabel · $mime".take(140), b64)
                }
            }.fold(
                onSuccess = { (fileName, subtitle, b64) ->
                    repository.sendMessage(
                        circleId = space.circle.id,
                        thread = thread,
                        senderName = me.displayName,
                        senderEmoji = me.avatarEmoji,
                        text = fileName,
                        messageType = ChatMessageType.FILE,
                        attachmentTitle = fileName,
                        attachmentSubtitle = subtitle,
                        mediaPreviewB64 = b64,
                        replyTo = replyTo
                    ).onFailure {
                        _actionMessage.value = it.localizedMessage ?: "File failed to send."
                    }
                },
                onFailure = { err ->
                    _actionMessage.value = err.localizedMessage ?: "Could not attach file."
                }
            )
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
                messageType = ChatMessageType.TEXT,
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
                attachmentSubtitle = "${poll.options.size} options · ${poll.totalUniqueVoters()} voted"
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
                attachmentSubtitle = "${place.categoryEnum().label} · ${place.addressLabel}"
            ).onSuccess {
                _actionMessage.value = "Shared spot to ${thread.title}"
            }
        }
    }

    // --- Location & Saved Map Spots ---

    fun checkInWithGps(context: Context, circleId: String, note: String) {
        launchBusy(timeoutMs = 15_000L) {
            LocationHelper.fetchExactLocation(context).fold(
                onSuccess = { resolved ->
                    repository.updateMyLocation(
                        circleId = circleId,
                        sharing = true,
                        locationLabel = resolved.label,
                        locationNote = note.ifBlank { "Checked in nearby" },
                        latitude = resolved.latitude,
                        longitude = resolved.longitude
                    ).onSuccess {
                        _actionMessage.value = "Checked in at ${resolved.label}"
                    }.onFailure {
                        _actionMessage.value = it.localizedMessage ?: "Could not update check-in."
                    }
                },
                onFailure = { err ->
                    _actionMessage.value = err.localizedMessage ?: "Location unavailable."
                }
            )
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
        launchBusy {
            repository.updateMyLocation(
                circleId = circleId,
                sharing = sharingEnabled,
                locationLabel = spotLabel,
                locationNote = note,
                latitude = latitude,
                longitude = longitude
            ).onSuccess {
                _actionMessage.value = if (sharingEnabled) "Checked in at $spotLabel" else "Check-in hidden"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not update check-in."
            }
        }
    }

    fun createSharedPlace(
        context: Context,
        space: CircleSpaceData,
        title: String,
        note: String,
        recommendedDish: String,
        category: PlaceCategory,
        addressLabel: String,
        latitude: Double,
        longitude: Double,
        photoUri: Uri?,
        linkedThread: ChatThread?
    ) {
        val me = space.currentMember ?: return
        launchBusy(timeoutMs = 25_000L) {
            val photoB64 = photoUri?.let { uri ->
                runCatching { MediaCompressor.compressPhoto(context, uri, CompressionPreset.COMPACT).previewBase64 }.getOrNull()
            }
            planningRepository.createPlace(
                circleId = space.circle.id,
                creatorName = me.displayName,
                title = title,
                note = note,
                recommendedDish = recommendedDish,
                category = category,
                addressLabel = addressLabel,
                latitude = latitude,
                longitude = longitude,
                photoB64 = photoB64,
                linkedThread = linkedThread,
                circleMemberUids = space.circle.memberUids
            ).onSuccess {
                _actionMessage.value = "Saved $title"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not save spot."
            }
        }
    }

    fun editSharedPlace(
        space: CircleSpaceData,
        placeId: String,
        title: String,
        note: String,
        recommendedDish: String,
        category: PlaceCategory,
        addressLabel: String
    ) {
        viewModelScope.launch {
            planningRepository.editPlace(space.circle.id, placeId, title, note, recommendedDish, category, addressLabel)
                .onSuccess { _actionMessage.value = "Spot updated" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update spot." }
        }
    }

    fun deleteSharedPlace(circleId: String, placeId: String) {
        viewModelScope.launch {
            planningRepository.deletePlace(circleId, placeId)
                .onSuccess { _actionMessage.value = "Spot deleted" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not delete spot." }
        }
    }

    fun togglePlaceUpvote(circleId: String, place: CirclePlace) {
        viewModelScope.launch {
            planningRepository.togglePlaceUpvote(circleId, place)
        }
    }

    // --- Events, Polls, Bucket List, Countdowns & Memory Bridge ---

    fun resolveGpsForProposal(context: Context) {
        launchBusy(timeoutMs = 15_000L) {
            LocationHelper.fetchExactLocation(context).fold(
                onSuccess = { resolved ->
                    _syncedProposalLocation.value = resolved
                    _actionMessage.value = "Synced spot: ${resolved.label}"
                },
                onFailure = { err ->
                    _actionMessage.value = err.localizedMessage ?: "Location unavailable."
                }
            )
        }
    }

    fun createEvent(
        space: CircleSpaceData,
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
        recurrenceRule: String = "NONE",
        invitedUids: List<String> = emptyList()
    ) {
        val me = space.currentMember ?: return
        launchBusy {
            planningRepository.createEvent(
                circleId = space.circle.id,
                creatorName = me.displayName,
                linkedThread = linkedThread,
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
                circleMemberUids = space.circle.memberUids,
                recurrenceRule = recurrenceRule,
                invitedUids = invitedUids
            ).onSuccess {
                _syncedProposalLocation.value = null
                settingsPreferences.clearPlanDraft()
                if (linkedThread != null) {
                    val dateMs = proposedDateEpochs.minOrNull() ?: eventDateEpochMs
                    val dateLabel = if (dateMs > 0L) {
                        SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault()).format(Date(dateMs))
                    } else "Date voting"
                    val summaryText = if (status == EventStatus.PROPOSED) {
                        "Proposed plan: $title — vote on a date in Plans"
                    } else {
                        "New plan: $title"
                    }
                    repository.sendMessage(
                        circleId = space.circle.id,
                        thread = linkedThread,
                        senderName = me.displayName,
                        senderEmoji = me.avatarEmoji,
                        text = summaryText,
                        messageType = ChatMessageType.EVENT,
                        attachmentTitle = title,
                        attachmentSubtitle = "$dateLabel · $locationName"
                    ).onSuccess { msgId ->
                        repository.togglePinMessage(space.circle.id, linkedThread, msgId)
                    }
                }
                _actionMessage.value = if (status == EventStatus.PROPOSED) {
                    if (linkedThread != null) "Proposed & pinned in ${linkedThread.title}"
                    else "Proposed \"$title\" for voting"
                } else {
                    if (linkedThread != null) "Added & pinned in ${linkedThread.title}"
                    else "Added \"$title\" to calendar"
                }
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not create plan."
            }
        }
    }

    fun editEvent(
        circleId: String,
        eventId: String,
        title: String,
        description: String,
        category: EventCategory,
        locationName: String,
        recurrenceRule: String? = null
    ) {
        viewModelScope.launch {
            planningRepository.editEvent(
                circleId = circleId,
                eventId = eventId,
                title = title,
                description = description,
                category = category,
                locationName = locationName,
                recurrenceRule = recurrenceRule
            )
                .onSuccess { _actionMessage.value = "Plan updated" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update plan." }
        }
    }

    fun deleteEvent(circleId: String, eventId: String) {
        viewModelScope.launch {
            planningRepository.deleteEvent(circleId, eventId)
                .onSuccess { _actionMessage.value = "Plan deleted" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not delete plan." }
        }
    }

    fun wrapUpEventMemory(
        context: Context,
        space: CircleSpaceData,
        event: CircleEvent,
        note: String,
        photoUri: Uri?,
        shareToFeed: Boolean
    ) {
        val me = space.currentMember ?: return
        launchBusy(timeoutMs = 25_000L) {
            val compressed = photoUri?.let { uri ->
                runCatching { MediaCompressor.compressPhoto(context, uri, CompressionPreset.COMPACT) }.getOrNull()
            }
            planningRepository.wrapUpEventMemory(
                circleId = space.circle.id,
                eventId = event.id,
                note = note,
                photoB64 = compressed?.previewBase64
            ).onSuccess {
                val linkedThread = event.threadId?.let { tid -> space.threads.firstOrNull { it.id == tid } }
                if (linkedThread != null) {
                    repository.sendMessage(
                        circleId = space.circle.id,
                        thread = linkedThread,
                        senderName = me.displayName,
                        senderEmoji = me.avatarEmoji,
                        text = note.ifBlank { "Wrapped up ${event.title}" },
                        messageType = ChatMessageType.MEMORY,
                        attachmentTitle = event.title,
                        attachmentSubtitle = "Memory from ${event.locationName}",
                        mediaPreviewB64 = compressed?.previewBase64
                    )
                }
                if (shareToFeed) {
                    repository.createPost(
                        circleId = space.circle.id,
                        authorName = me.displayName,
                        authorEmoji = me.avatarEmoji,
                        mediaType = if (compressed != null) PostMediaType.PHOTO else PostMediaType.NOTE,
                        caption = note.ifBlank { "Good times at ${event.title}" },
                        compressedMedia = compressed,
                        trackTitle = null,
                        trackArtist = null,
                        spotifyUrl = null,
                        trackArtUrl = null,
                        locationLabel = event.locationName,
                        threadId = linkedThread?.id,
                        threadTitle = linkedThread?.title,
                        linkedEventId = event.id,
                        linkedEventTitle = event.title,
                        targetMemberUids = space.circle.memberUids
                    )
                }
                _actionMessage.value = "Memory saved"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not save memory."
            }
        }
    }

    fun toggleDateVote(circleId: String, event: CircleEvent, optionEpochMs: Long) {
        viewModelScope.launch { planningRepository.toggleDateVote(circleId, event, optionEpochMs) }
    }

    fun addProposedDateOption(circleId: String, event: CircleEvent, newEpochMs: Long) {
        viewModelScope.launch {
            planningRepository.addProposedDateOption(circleId, event, newEpochMs)
                .onSuccess { _actionMessage.value = "Suggested another date" }
        }
    }

    fun confirmWinningDate(circleId: String, event: CircleEvent, winningEpochMs: Long) {
        viewModelScope.launch {
            planningRepository.confirmWinningDate(circleId, event, winningEpochMs)
                .onSuccess { _actionMessage.value = "Date locked on calendar" }
        }
    }

    fun syncEventLocationWithGps(context: Context, circleId: String, event: CircleEvent) {
        launchBusy(timeoutMs = 15_000L) {
            LocationHelper.fetchExactLocation(context).fold(
                onSuccess = { resolved ->
                    planningRepository.syncEventLocation(
                        circleId = circleId,
                        event = event,
                        locationName = resolved.label,
                        latitude = resolved.latitude,
                        longitude = resolved.longitude
                    ).onSuccess { _actionMessage.value = "Synced spot to ${resolved.label}" }
                },
                onFailure = { err -> _actionMessage.value = err.localizedMessage ?: "Location unavailable." }
            )
        }
    }

    fun syncMyPinToEvent(circleId: String, event: CircleEvent) {
        launchBusy {
            repository.updateMyLocation(
                circleId = circleId,
                sharing = true,
                locationLabel = event.locationName,
                locationNote = "Heading to ${event.title}",
                latitude = event.latitude,
                longitude = event.longitude
            ).onSuccess { _actionMessage.value = "Updated your check-in to ${event.locationName}" }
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
                    "Plan: ${event.title}"
                },
                messageType = ChatMessageType.EVENT,
                attachmentTitle = event.title,
                attachmentSubtitle = "$dateSummary · ${event.locationName}"
            ).onSuccess { _actionMessage.value = "Shared \"${event.title}\" to ${thread.title}" }
        }
    }

    fun setRsvp(circleId: String, event: CircleEvent, status: RsvpStatus) {
        viewModelScope.launch { planningRepository.updateRsvp(circleId, event, status) }
    }

    fun updateChecklist(circleId: String, event: CircleEvent, items: List<String>) {
        viewModelScope.launch { planningRepository.updateEventChecklist(circleId, event, items) }
    }

    fun updateEventExpenses(circleId: String, eventId: String, expenses: List<PlanExpense>, toast: String? = null) {
        viewModelScope.launch {
            planningRepository.updateEventExpenses(circleId, eventId, expenses)
                .onSuccess { if (!toast.isNullOrBlank()) _actionMessage.value = toast }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update expenses." }
        }
    }

    fun updateMyDailySong(
        circleId: String,
        entry: com.example.data.model.DailySongEntry?,
        existingMember: CircleMember? = null
    ) {
        viewModelScope.launch {
            repository.updateMyDailySong(circleId, entry, existingMember)
                .onSuccess {
                    _actionMessage.value = if (entry != null) "Song of the day shared" else "Song removed"
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update song." }
        }
    }

    fun updateEventItinerary(
        circleId: String,
        eventId: String,
        stops: List<com.example.data.model.TripItineraryStop>
    ) {
        viewModelScope.launch {
            planningRepository.updateEventItinerary(circleId, eventId, stops)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update itinerary." }
        }
    }

    fun setChatLocked(threadId: String, locked: Boolean) {
        viewModelScope.launch {
            settingsPreferences.setChatLocked(threadId, locked)
            _actionMessage.value = if (locked) "Chat locked" else "Chat unlocked"
        }
    }

    fun sendOnMyWayPing(space: CircleSpaceData, event: CircleEvent, etaText: String?) {
        val me = space.currentMember ?: return
        val targetThread = event.threadId?.let { tid -> space.threads.firstOrNull { it.id == tid } }
            ?: space.threads.firstOrNull { it.isGroup() && it.includeAllMembers }
            ?: space.threads.firstOrNull { it.isGroup() }
            ?: space.threads.firstOrNull()
        if (targetThread == null) {
            _actionMessage.value = "Create a group chat first to send an ETA ping."
            return
        }
        val text = com.example.data.TravelTimeHelper.buildOnMyWayMessage(event.title, etaText)
        viewModelScope.launch {
            repository.sendMessage(
                circleId = space.circle.id,
                thread = targetThread,
                senderName = me.displayName,
                senderEmoji = me.avatarEmoji,
                text = text,
                messageType = ChatMessageType.TEXT
            ).onSuccess {
                _actionMessage.value = "Sent ETA to ${targetThread.title}"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not send ping."
            }
        }
    }

    fun settleAllWithMember(space: CircleSpaceData, otherUid: String, otherName: String) {
        viewModelScope.launch {
            var touched = 0
            for (ev in space.events) {
                val list = ev.parsedExpenses()
                if (list.isEmpty()) continue
                var changed = false
                val updated = list.map { exp ->
                    val involvesPair = (exp.payerUid == currentUserId && otherUid in exp.splitUids && otherUid !in exp.settledUids) ||
                        (exp.payerUid == otherUid && currentUserId in exp.splitUids && currentUserId !in exp.settledUids)
                    if (involvesPair) {
                        changed = true
                        val debtorUid = if (exp.payerUid == currentUserId) otherUid else currentUserId
                        exp.copy(settledUids = (exp.settledUids + debtorUid).distinct())
                    } else exp
                }
                if (changed) {
                    touched++
                    planningRepository.updateEventExpenses(space.circle.id, ev.id, updated)
                }
            }
            if (touched > 0) {
                _actionMessage.value = "Settled up with $otherName"
            }
        }
    }

    fun sendDebtReminder(
        space: CircleSpaceData,
        recipientUid: String,
        recipientName: String,
        amountCents: Long,
        eventId: String? = null,
        eventTitle: String? = null
    ) {
        viewModelScope.launch {
            val senderName = space.currentMember?.displayName
                ?: space.userAccount.displayName.ifBlank { "A friend" }
            planningRepository.sendDebtReminder(
                circleId = space.circle.id,
                senderName = senderName,
                recipientUid = recipientUid,
                recipientName = recipientName,
                amountCents = amountCents,
                eventId = eventId,
                eventTitle = eventTitle
            ).onSuccess {
                _actionMessage.value = "Friendly reminder sent to $recipientName"
            }.onFailure {
                _actionMessage.value = "Could not send reminder right now"
            }
        }
    }

    fun createPoll(
        space: CircleSpaceData,
        question: String,
        category: String,
        options: List<String>,
        allowMultiple: Boolean,
        deadlineEpochMs: Long,
        linkedThread: ChatThread?
    ) {
        val me = space.currentMember ?: return
        launchBusy {
            planningRepository.createPoll(
                circleId = space.circle.id,
                creatorName = me.displayName,
                question = question,
                category = category,
                options = options,
                allowMultiple = allowMultiple,
                deadlineEpochMs = deadlineEpochMs,
                linkedThread = linkedThread,
                circleMemberUids = space.circle.memberUids
            ).onSuccess {
                _actionMessage.value = "Poll opened"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not create poll."
            }
        }
    }

    fun editPoll(circleId: String, pollId: String, question: String, category: String) {
        viewModelScope.launch {
            planningRepository.editPoll(circleId, pollId, question, category)
                .onSuccess { _actionMessage.value = "Poll updated" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update poll." }
        }
    }

    fun deletePoll(circleId: String, pollId: String) {
        viewModelScope.launch {
            planningRepository.deletePoll(circleId, pollId)
                .onSuccess { _actionMessage.value = "Poll deleted" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not delete poll." }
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
        categoryKey: String,
        locationName: String?,
        linkedThread: ChatThread?
    ) {
        val me = space.currentMember ?: return
        launchBusy {
            planningRepository.createBucketItem(
                circleId = space.circle.id,
                creatorName = me.displayName,
                title = title,
                description = description,
                categoryKey = categoryKey,
                locationName = locationName,
                latitude = null,
                longitude = null,
                linkedThread = linkedThread,
                circleMemberUids = space.circle.memberUids
            ).onSuccess {
                _actionMessage.value = "Added to list"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not add idea."
            }
        }
    }

    fun editBucketItem(circleId: String, itemId: String, title: String, description: String, categoryKey: String) {
        viewModelScope.launch {
            planningRepository.editBucketItem(circleId, itemId, title, description, categoryKey)
                .onSuccess { _actionMessage.value = "Updated" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update item." }
        }
    }

    fun deleteBucketItem(circleId: String, itemId: String) {
        viewModelScope.launch {
            planningRepository.deleteBucketItem(circleId, itemId)
                .onSuccess { _actionMessage.value = "Deleted" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not delete item." }
        }
    }

    fun toggleBucketVote(circleId: String, item: BucketListItem) {
        viewModelScope.launch { planningRepository.toggleBucketVote(circleId, item) }
    }

    fun completeBucketItemWithMemory(
        context: Context,
        space: CircleSpaceData,
        item: BucketListItem,
        note: String,
        photoUri: Uri?,
        shareToFeed: Boolean
    ) {
        val me = space.currentMember ?: return
        launchBusy(timeoutMs = 25_000L) {
            val compressed = photoUri?.let { uri ->
                runCatching { MediaCompressor.compressPhoto(context, uri, CompressionPreset.COMPACT) }.getOrNull()
            }
            planningRepository.completeBucketItem(
                circleId = space.circle.id,
                item = item,
                authorName = me.displayName,
                note = note,
                photoB64 = compressed?.previewBase64
            ).onSuccess {
                val linkedThread = item.threadId?.let { tid -> space.threads.firstOrNull { it.id == tid } }
                if (linkedThread != null) {
                    repository.sendMessage(
                        circleId = space.circle.id,
                        thread = linkedThread,
                        senderName = me.displayName,
                        senderEmoji = me.avatarEmoji,
                        text = note.ifBlank { "Checked off: ${item.title}" },
                        messageType = ChatMessageType.MEMORY,
                        attachmentTitle = item.title,
                        attachmentSubtitle = "List item completed",
                        mediaPreviewB64 = compressed?.previewBase64
                    )
                }
                if (shareToFeed) {
                    repository.createPost(
                        circleId = space.circle.id,
                        authorName = me.displayName,
                        authorEmoji = me.avatarEmoji,
                        mediaType = if (compressed != null) PostMediaType.PHOTO else PostMediaType.NOTE,
                        caption = note.ifBlank { "Checked off \"${item.title}\" from the list" },
                        compressedMedia = compressed,
                        trackTitle = null,
                        trackArtist = null,
                        spotifyUrl = null,
                        trackArtUrl = null,
                        locationLabel = item.locationName,
                        threadId = linkedThread?.id,
                        threadTitle = linkedThread?.title,
                        linkedBucketId = item.id,
                        targetMemberUids = space.circle.memberUids
                    )
                }
                _actionMessage.value = "Marked done & memory saved"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not complete item."
            }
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
        launchBusy(timeoutMs = 25_000L) {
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
        }
    }

    fun createCountdown(
        space: CircleSpaceData,
        title: String,
        category: CountdownCategory,
        targetDateEpochMs: Long,
        note: String,
        linkedThread: ChatThread?
    ) {
        val me = space.currentMember ?: return
        launchBusy {
            planningRepository.createCountdown(
                circleId = space.circle.id,
                creatorName = me.displayName,
                title = title,
                category = category,
                targetDateEpochMs = targetDateEpochMs,
                note = note,
                linkedThread = linkedThread,
                circleMemberUids = space.circle.memberUids
            ).onSuccess {
                _actionMessage.value = "Countdown added"
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not create countdown."
            }
        }
    }

    fun editCountdown(circleId: String, countdownId: String, title: String, category: CountdownCategory, note: String) {
        viewModelScope.launch {
            planningRepository.editCountdown(circleId, countdownId, title, category, note)
                .onSuccess { _actionMessage.value = "Countdown updated" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update countdown." }
        }
    }

    fun deleteCountdown(circleId: String, countdownId: String) {
        viewModelScope.launch { planningRepository.deleteCountdown(circleId, countdownId) }
    }

    // --- Profile, Home Address & Invites ---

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
        nowSpinningArtUrl: String?,
        homeAddressLabel: String? = null,
        homeLat: Double? = null,
        homeLng: Double? = null,
        shareHomeAddress: Boolean = false,
        shareBattery: Boolean = settings.value.shareBattery,
        spinningTracks: List<SpinningTrackItem>? = null,
        birthdayMonth: Int? = null,
        birthdayDay: Int? = null,
        updateBirthday: Boolean = false,
        socialLinks: List<String>? = null,
        quiet: Boolean = false
    ) {
        launchBusy(quiet = quiet, timeoutMs = 20_000L) {
            // Auto-geocode home address so friend homes pin accurately on the map
            val resolvedHome = if ((homeLat == null || homeLng == null || (homeLat == 0.0 && homeLng == 0.0)) && !homeAddressLabel.isNullOrBlank()) {
                LocationHelper.geocodeSingle(appContext, homeAddressLabel)
            } else null
            val finalHomeLat = homeLat?.takeIf { it != 0.0 } ?: resolvedHome?.latitude
            val finalHomeLng = homeLng?.takeIf { it != 0.0 } ?: resolvedHome?.longitude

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
                nowSpinningArtUrl = nowSpinningArtUrl,
                homeAddressLabel = homeAddressLabel,
                homeLat = finalHomeLat,
                homeLng = finalHomeLng,
                shareHomeAddress = shareHomeAddress,
                shareBattery = shareBattery,
                spinningTracks = spinningTracks,
                birthdayMonth = birthdayMonth,
                birthdayDay = birthdayDay,
                updateBirthday = updateBirthday,
                socialLinks = socialLinks
            ).onSuccess {
                settingsPreferences.setShareBattery(shareBattery)
                if (!quiet) {
                    refreshBatteryIfOptedIn(space.circle.id, shareBattery)
                    _actionMessage.value = "Profile saved across all circles"
                }
            }.onFailure {
                if (!quiet) _actionMessage.value = it.localizedMessage ?: "Failed to save profile. Check your connection and try again."
            }
        }
    }

    fun generateFreshInviteCode(space: CircleSpaceData, onCodeGenerated: (String) -> Unit) {
        val me = space.currentMember ?: return
        launchBusy {
            repository.generateFreshInviteCode(space.circle, me.displayName)
                .onSuccess { code ->
                    onCodeGenerated(code)
                    _actionMessage.value = "New invite code: $code"
                }
                .onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Could not create invite code."
                }
        }
    }

    fun updateShareExistingInfo(space: CircleSpaceData, share: Boolean) {
        launchBusy {
            repository.updateShareExistingInfo(space.circle, share)
                .onSuccess {
                    syncedHistoryKeyByCircle[space.circle.id] =
                        "${space.circle.memberUids.sorted().joinToString(",")}|$share"
                    _actionMessage.value = if (share) {
                        "Sharing existing circle info with new members."
                    } else {
                        "Only new items will be shared with future members."
                    }
                }
                .onFailure {
                    _actionMessage.value = it.localizedMessage ?: "Could not update sharing setting."
                }
        }
    }

    fun syncExistingCircleInfoNow(space: CircleSpaceData) {
        launchBusy {
            val count = repository.syncCircleWideHistoryForMembers(space.circle)
            _actionMessage.value = if (count > 0) {
                "Synced $count item${if (count == 1) "" else "s"} for everyone in ${space.circle.name}."
            } else {
                "Everything is already shared with everyone."
            }
        }
    }

    private companion object {
        const val TAG = "KithVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val BUSY_TIMEOUT_MILLIS = 18_000L
    }
}
