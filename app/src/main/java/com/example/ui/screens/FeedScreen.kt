package com.example.ui.screens

import com.example.ui.components.KithSheetDragHandle
import com.example.ui.components.rememberKithLockedSheetState

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import com.example.data.DraftsPreferences
import com.example.data.PostDraft
import com.example.ui.components.MentionAutocompleteRow
import com.example.ui.components.MentionClickableText
import java.io.File
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import android.widget.VideoView
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.CompressedMediaResult
import com.example.data.RecordedVoiceClip
import com.example.data.SpotifyTrackMetadata
import com.example.data.WeatherForecast
import com.example.data.model.ChatThread
import com.example.data.model.CircleMember
import com.example.data.model.FeedPost
import com.example.data.model.MomentItem
import com.example.data.model.MomentMediaType
import com.example.data.model.PostComment
import com.example.data.model.PostCommentType
import com.example.data.model.PostMediaType
import com.example.ui.CircleSpaceData
import com.example.ui.UiState
import com.example.ui.components.Base64Photo
import com.example.ui.components.FreeStatusPill
import com.example.ui.components.FriendAvatarBubble
import com.example.ui.components.KithEmptyState
import com.example.ui.components.KithErrorBanner
import com.example.ui.components.KithLoadingState
import com.example.ui.components.KithPillTabBar
import com.example.ui.components.KithPrimaryButton
import com.example.ui.components.KithSecondaryButton
import com.example.ui.components.KithSurfaceCard
import com.example.ui.components.KithTabOption
import com.example.ui.components.KithTextField
import com.example.ui.components.KithNoticeBus
import com.example.ui.components.KithTonalPill
import com.example.ui.components.LocationSearchField
import com.example.ui.components.CropAspectPreset
import com.example.ui.components.PhotoCropDialog
import com.example.ui.components.PhotoEditParams
import com.example.ui.components.PhotoFilterEditor
import com.example.ui.components.PhotoFilterPreset
import com.example.data.AnnualRecapHelper
import com.example.data.PendingLocalVideo
import com.example.data.PendingVideoStage
import com.example.data.TodayBriefHelper
import com.example.data.model.CircleEvent
import com.example.data.model.EventStatus
import com.example.data.OnThisDayHelper
import com.example.data.model.DailySongEntry
import com.example.ui.components.AnnualRecapBanner
import com.example.ui.components.AnnualRecapSheet
import com.example.ui.components.BackgroundMusicStrip
import com.example.ui.components.OnThisDayBanner
import com.example.ui.components.OnThisDaySheet
import com.example.ui.components.SongOfTheDayIconButton
import com.example.ui.components.SongOfTheDaySheet
import com.example.ui.components.SpotifyTrackCard
import com.example.ui.components.TodayBriefCard
import com.example.ui.components.UnifiedReactRespondSheet
import com.example.ui.components.VideoPlayerDialog
import com.example.ui.components.ZoomablePhotoDialog
import com.example.ui.components.VoiceClipPill
import com.example.ui.components.WeatherBadgePill
import com.example.ui.components.bakePhotoEditsToBase64
import com.example.ui.components.formatDurationMs
import com.example.ui.components.formatEventDateTime
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.KithIcons
import com.example.ui.theme.LocalKithBottomNavPadding
import com.example.ui.theme.LocalKithExtendedColors
import com.example.ui.theme.LocalKithReducedMotion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    space: CircleSpaceData,
    currentUserId: String,
    commentsState: UiState<List<PostComment>>,
    weatherByKey: Map<String, WeatherForecast>,
    lastSeenFeedEpochMs: Long,
    compressedMedia: CompressedMediaResult?,
    isCompressingMedia: Boolean,
    videoUploadProgress: Float? = null,
    videoUploadLabel: String? = null,
    resolvedSpotify: SpotifyTrackMetadata?,
    isResolvingSpotify: Boolean,
    isRecordingVoice: Boolean,
    playingClipId: String?,
    isBusy: Boolean,
    onMarkFeedSeen: (Long) -> Unit,
    onToggleFreeStatus: (freeNow: Boolean, note: String, hours: Int) -> Unit,
    onOpenFriendProfile: (CircleMember) -> Unit,
    onOpenGroupChat: (String) -> Unit,
    onPickPhoto: (Uri) -> Unit,
    onPickVideo: (Uri) -> Unit,
    onClearMedia: () -> Unit,
    onResolveSpotify: (String) -> Unit,
    onClearSpotify: () -> Unit,
    onStartVoiceRecord: () -> Unit,
    onStopVoiceRecord: ((RecordedVoiceClip) -> Unit) -> Unit,
    onTogglePlayAudio: (String, String) -> Unit,
    onPublishPost: (
        linkedThread: ChatThread?,
        mediaType: PostMediaType,
        caption: String,
        trackTitle: String?,
        trackArtist: String?,
        spotifyUrl: String?,
        trackArtUrl: String?,
        locationLabel: String?,
        overridePhotoBase64: String?,
        linkedEventId: String?,
        linkedEventTitle: String?,
        expiresAtEpochMs: Long,
        extraPhotoUris: List<Uri>,
        audioB64: String?,
        audioDurationMs: Long?
    ) -> Unit,
    onEditPost: (postId: String, caption: String, locationLabel: String?) -> Unit,
    onDeletePost: (postId: String) -> Unit,
    onPublishMoment: (
        type: MomentMediaType,
        caption: String,
        photoB64: String?,
        audioB64: String?,
        audioDurationMs: Long?,
        trackTitle: String?,
        trackArtist: String?,
        spotifyUrl: String?,
        locationLabel: String?,
        trackArtUrl: String?,
        overlayText: String?,
        overlayX: Float,
        overlayY: Float,
        musicX: Float,
        musicY: Float,
        locationX: Float,
        locationY: Float,
        mediaZoom: Float,
        mediaPanX: Float,
        mediaPanY: Float,
        overlayScale: Float,
        musicScale: Float,
        locationScale: Float,
        pollQuestion: String?,
        pollOptions: List<String>,
        pollX: Float,
        pollY: Float,
        pollScale: Float,
        ratingPrompt: String?,
        ratingX: Float,
        ratingY: Float,
        ratingScale: Float
    ) -> Unit,
    onPublishVideoMoment: (
        videoUri: Uri,
        caption: String,
        trackTitle: String?,
        trackArtist: String?,
        spotifyUrl: String?,
        locationLabel: String?,
        trackArtUrl: String?,
        overlayText: String?,
        overlayX: Float,
        overlayY: Float,
        musicX: Float,
        musicY: Float,
        locationX: Float,
        locationY: Float,
        mediaZoom: Float,
        mediaPanX: Float,
        mediaPanY: Float,
        overlayScale: Float,
        musicScale: Float,
        locationScale: Float,
        pollQuestion: String?,
        pollOptions: List<String>,
        pollX: Float,
        pollY: Float,
        pollScale: Float,
        ratingPrompt: String?,
        ratingX: Float,
        ratingY: Float,
        ratingScale: Float
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onEditMoment: (momentId: String, caption: String) -> Unit,
    onDeleteMoment: (momentId: String) -> Unit,
    onMarkMomentViewed: (MomentItem) -> Unit,
    onMarkPostViewed: (FeedPost) -> Unit = {},
    onToggleMomentReaction: (MomentItem, String) -> Unit,
    onVoteMomentPoll: (MomentItem, Int) -> Unit = { _, _ -> },
    onRateMoment: (MomentItem, Int) -> Unit = { _, _ -> },
    onReplyStoryPrivately: (MomentItem, String) -> Unit = { _, _ -> },
    onToggleReaction: (FeedPost, String) -> Unit,
    onTogglePinPost: (FeedPost) -> Unit,
    onSharePostToThread: (ChatThread, FeedPost) -> Unit,
    onOpenComments: (FeedPost) -> Unit,
    onCloseComments: () -> Unit,
    onSubmitComment: (
        post: FeedPost,
        text: String,
        commentType: PostCommentType,
        audioB64: String?,
        audioDurationMs: Long?
    ) -> Unit,
    onDeleteComment: (post: FeedPost, commentId: String) -> Unit,
    onToggleCommentLike: (post: FeedPost, comment: PostComment) -> Unit = { _, _ -> },
    onEditComment: (post: FeedPost, commentId: String, newText: String) -> Unit = { _, _, _ -> },
    defaultPhotoFilter: String = "ORIGINAL",
    showDecemberRecap: Boolean = true,
    onOpenAnnualRecap: () -> Unit = {},
    onOpenPlansTab: () -> Unit,
    onOpenPlansSection: (String) -> Unit = { onOpenPlansTab() },
    pendingLocalVideos: List<PendingLocalVideo> = emptyList(),
    postLimit: Long = 25L,
    onLoadMorePosts: () -> Unit = {},
    onQueueLocalVideo: (videoUri: Uri, caption: String, locationLabel: String?, linkedEventId: String?, linkedEventTitle: String?, expiresAtEpochMs: Long, mediaZoom: Float, mediaPanX: Float, mediaPanY: Float) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onRetryPendingVideo: (localId: String) -> Unit = {},
    onDiscardPendingVideo: (localId: String) -> Unit = {},
    onAddMomentToHighlight: ((MomentItem) -> Unit)? = null,
    onSaveDailySong: (DailySongEntry?) -> Unit = {},
    onStartDm: (CircleMember) -> Unit
) {
    var showComposer by remember { mutableStateOf(false) }
    var showMomentComposer by remember { mutableStateOf(false) }
    var showFreeSheet by remember { mutableStateOf(false) }
    var activeMoment by remember { mutableStateOf<MomentItem?>(null) }
    var activeCommentsPost by remember { mutableStateOf<FeedPost?>(null) }
    var actionMenuPost by remember { mutableStateOf<FeedPost?>(null) }
    var editingPost by remember { mutableStateOf<FeedPost?>(null) }
    var shareTargetPost by remember { mutableStateOf<FeedPost?>(null) }
    var playingVideoPost by remember { mutableStateOf<FeedPost?>(null) }
    var playingPendingVideo by remember { mutableStateOf<PendingLocalVideo?>(null) }
    var zoomingPhotoPost by remember { mutableStateOf<Pair<FeedPost, String>?>(null) }
    var activitySheetTarget by remember { mutableStateOf<Pair<FeedPost, PostActivityTab>?>(null) }
    val showRecapBanner = remember(showDecemberRecap) {
        showDecemberRecap && AnnualRecapHelper.shouldShowDecemberBanner()
    }
    val recapStats = remember(space, showRecapBanner) {
        if (showRecapBanner) AnnualRecapHelper.computeAnnualRecap(space) else null
    }
    var showOnThisDaySheet by remember { mutableStateOf(false) }
    var showSongOfTheDaySheet by remember { mutableStateOf(false) }
    val onThisDaySummary = remember(space.posts, space.events, space.bucketList) {
        OnThisDayHelper.compute(space)
    }
    val todayKey = remember { DailySongEntry.todayKey() }
    val recentDayKeys = remember { DailySongEntry.recentDayKeys(3) }
    val recentSongsByDay = remember(space.members, recentDayKeys) {
        recentDayKeys.mapNotNull { key ->
            val songs = space.members.mapNotNull { member ->
                member.parsedDailySongsLastDays(3)
                    .firstOrNull { it.isForDay(key) }
                    ?.let { member to it }
            }
            if (songs.isEmpty()) null else key to songs
        }
    }
    val todaySongs = remember(recentSongsByDay, todayKey) {
        recentSongsByDay.firstOrNull { it.first == todayKey }?.second.orEmpty()
    }
    val hasMineToday = remember(todaySongs, currentUserId) {
        todaySongs.any { it.first.userId == currentUserId }
    }
    val hasOthersToday = remember(todaySongs, currentUserId) {
        todaySongs.any { it.first.userId != currentUserId }
    }

    val extColors = LocalKithExtendedColors.current
    val membersById = remember(space.members) { space.members.associateBy { it.userId } }
    val me = space.currentMember
    val isAdmin = space.circle.isAdmin(currentUserId)
    val pinnedPostIds = remember(me?.pinnedPostIds, space.userAccount.pinnedPostIds) {
        (me?.pinnedPostIds ?: space.userAccount.pinnedPostIds).toSet()
    }

    val clipboardManager = LocalClipboardManager.current
    val eventsById = remember(space.events) { space.events.associateBy { it.id } }
    val allVisiblePosts = remember(space.posts, eventsById, currentUserId) {
        val now = System.currentTimeMillis()
        space.posts.filter { post ->
            if (!post.isVisible(now)) return@filter false
            val linkedId = post.linkedEventId?.takeIf { it.isNotBlank() }
            if (linkedId != null && post.authorId != currentUserId) {
                val linkedEv = eventsById[linkedId]
                if (linkedEv != null && !linkedEv.canView(currentUserId)) return@filter false
            }
            true
        }
    }
    val filteredPosts = allVisiblePosts
    val visiblePendingVideos = remember(pendingLocalVideos, space.circle.id) {
        pendingLocalVideos.filter { it.circleId.isBlank() || it.circleId == space.circle.id }
    }
    val recapReleaseMs = remember(recapStats?.year) {
        recapStats?.let { AnnualRecapHelper.decemberRecapReleaseEpochMs(it.year) } ?: Long.MAX_VALUE
    }
    val recapInsertIndex = remember(filteredPosts, recapStats, recapReleaseMs) {
        if (recapStats == null) -1
        else {
            val idx = filteredPosts.indexOfFirst { (it.createdAt?.toDate()?.time ?: 0L) < recapReleaseMs }
            if (idx == -1) filteredPosts.size else idx
        }
    }

    val snapshotSeenMs = remember(space.circle.id) { lastSeenFeedEpochMs }
    val newestPostMs = remember(space.posts) {
        space.posts.maxOfOrNull { it.createdAt?.toDate()?.time ?: 0L } ?: 0L
    }
    val hasNewPosts = newestPostMs > snapshotSeenMs && snapshotSeenMs > 0L

    LaunchedEffect(newestPostMs) {
        if (newestPostMs > lastSeenFeedEpochMs) {
            onMarkFeedSeen(newestPostMs)
        }
    }

    val firstSeenDividerIndex = remember(filteredPosts, snapshotSeenMs) {
        if (snapshotSeenMs <= 0L) -1
        else filteredPosts.indexOfFirst { (it.createdAt?.toDate()?.time ?: 0L) <= snapshotSeenMs }
    }

    val freeFriends = remember(space.members, currentUserId) { space.freeFriends(currentUserId) }
    val nextEvent = remember(space.events) { space.nextUpcomingEvent() }
    val nextWeather = nextEvent?.let { weatherByKey["ev_${it.id}"] }
    val todayBrief = remember(space.events, space.polls, space.posts, space.moments, space.countdowns, space.members, currentUserId, snapshotSeenMs) {
        TodayBriefHelper.build(
            events = space.events,
            polls = space.polls,
            posts = space.posts,
            moments = space.moments,
            countdowns = space.countdowns,
            currentUserId = currentUserId,
            lastSeenFeedEpochMs = snapshotSeenMs,
            members = space.members
        )
    }
    val linkableEvents = remember(space.events, currentUserId) {
        space.events
            .filter { (it.statusEnum() == EventStatus.CONFIRMED || it.wrappedUp) && it.canView(currentUserId) }
            .sortedByDescending { it.eventDateEpochMs }
            .take(8)
    }

    val bottomNavPadding = LocalKithBottomNavPadding.current
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp + bottomNavPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            item(key = "today_brief_card", contentType = "today_brief") {
                TodayBriefCard(
                    circleName = space.circle.name,
                    snapshot = todayBrief,
                    onOpenPlans = { section -> onOpenPlansSection(section) },
                    onScrollToPosts = {},
                    onOpenFriendBirthday = { bday ->
                        val member = bday.memberUserId?.let { uid -> membersById[uid] }
                        if (member != null) onOpenFriendProfile(member)
                        else onOpenPlansSection("COUNTDOWNS")
                    },
                    trailingHeaderAction = {
                        SongOfTheDayIconButton(
                            hasMineToday = hasMineToday,
                            hasOthersToday = hasOthersToday,
                            songCount = todaySongs.size,
                            onClick = { showSongOfTheDaySheet = true }
                        )
                    }
                )
            }

            if (visiblePendingVideos.isNotEmpty()) {
                items(visiblePendingVideos, key = { it.localId }, contentType = { "pending_video" }) { pending ->
                    PendingLocalVideoCard(
                        item = pending,
                        onPlay = { playingPendingVideo = pending },
                        onRetry = { onRetryPendingVideo(pending.localId) },
                        onDiscard = { onDiscardPendingVideo(pending.localId) }
                    )
                }
            }

            // Smooth staged progress banner when preparing/uploading a video
            item(key = "video_progress_banner") {
                AnimatedVisibility(visible = videoUploadProgress != null) {
                    val target = (videoUploadProgress ?: 0f).coerceIn(0f, 1f)
                    val animProg by animateFloatAsState(
                        targetValue = target,
                        animationSpec = tween(220),
                        label = "feed_video_upload_progress"
                    )
                    KithSurfaceCard(
                        shape = RoundedCornerShape(20.dp),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        borderColor = Color.Transparent,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Videocam,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = videoUploadLabel ?: "Preparing video…",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Text(
                                    text = "${(animProg * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            LinearProgressIndicator(
                                progress = { animProg },
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                }
            }

            // Show compact free-friends strip only when someone is actively free right now
            if (freeFriends.isNotEmpty()) {
                item(key = "free_friends_strip") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(freeFriends, key = { it.userId }) { friend ->
                            Surface(
                                onClick = { onOpenFriendProfile(friend) },
                                shape = CircleShape,
                                color = extColors.freeBg.copy(alpha = 0.78f),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FriendAvatarBubble(
                                        iconKey = friend.avatarEmoji,
                                        photoB64 = friend.avatarPhotoB64,
                                        size = 28.dp,
                                        isFreeNow = true
                                    )
                                    Column {
                                        Text(
                                            text = friend.displayName.substringBefore(" ").ifBlank { friend.displayName },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = extColors.freeInk,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!friend.freeStatusNote.isNullOrBlank()) {
                                            Text(
                                                text = friend.freeStatusNote,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = extColors.freeInk.copy(alpha = 0.85f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Moments Strip
            item(key = "moments_strip") {
                MomentsStrip(
                    moments = space.moments,
                    membersById = membersById,
                    currentUserId = currentUserId,
                    onAddMoment = {
                        onClearMedia()
                        onClearSpotify()
                        showMomentComposer = true
                    },
                    onOpenMoment = { moment ->
                        activeMoment = moment
                        onMarkMomentViewed(moment)
                    }
                )
            }

            // On this day flashback banner (only appears when matching past-year memories exist)
            if (onThisDaySummary != null) {
                item(key = "on_this_day_banner_item") {
                    OnThisDayBanner(
                        summary = onThisDaySummary,
                        onOpen = { showOnThisDaySheet = true }
                    )
                }
            }

            // "All Caught Up" banner when nothing newer than last visit
            if (filteredPosts.isNotEmpty() && !hasNewPosts) {
                item(key = "all_caught_up_banner") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = extColors.sageBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = extColors.sageInk,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "You're all caught up with ${space.circle.name}",
                                style = MaterialTheme.typography.labelLarge,
                                color = extColors.sageInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (filteredPosts.isEmpty()) {
                if (recapStats != null) {
                    item(key = "annual_recap_post_${recapStats.year}") {
                        AnnualRecapBanner(
                            stats = recapStats,
                            onOpen = onOpenAnnualRecap
                        )
                    }
                }
                item(key = "empty_feed") {
                    KithEmptyState(
                        icon = Icons.Rounded.PhotoCamera,
                        title = "Quiet in ${space.circle.name}",
                        subtitle = "Share a photo, short clip, track, or note with your friends.",
                        actionLabel = "Share post",
                        onAction = { showComposer = true }
                    )
                }
            } else {
                filteredPosts.forEachIndexed { index, post ->
                    if (recapStats != null && index == recapInsertIndex) {
                        item(key = "annual_recap_post_${recapStats.year}") {
                            AnnualRecapBanner(
                                stats = recapStats,
                                onOpen = onOpenAnnualRecap
                            )
                        }
                    }
                    if (hasNewPosts && index == firstSeenDividerIndex && index > 0) {
                        item(key = "seen_divider_${post.id}") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                                Text(
                                    text = "Caught up",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extColors.sageInk
                                )
                                HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                    item(key = post.id, contentType = "feed_post") {
                        LaunchedEffect(post.id) {
                            if (post.authorId != currentUserId && currentUserId !in post.viewedByUids) {
                                kotlinx.coroutines.delay(450L)
                                onMarkPostViewed(post)
                            }
                        }
                        Box {
                            FeedPostCard(
                                post = post,
                                author = membersById[post.authorId],
                                members = space.members,
                                currentUserId = currentUserId,
                                onTapAuthor = {
                                    membersById[post.authorId]?.let(onOpenFriendProfile)
                                },
                                onTapMember = onOpenFriendProfile,
                                onToggleReaction = { key -> onToggleReaction(post, key) },
                                onOpenComments = {
                                    activeCommentsPost = post
                                    onOpenComments(post)
                                },
                                onOpenActivity = { tab -> activitySheetTarget = post to tab },
                                onOpenUnifiedMenu = { actionMenuPost = post },
                                onPlayVideo = { playingVideoPost = post },
                                onZoomPhoto = { payload -> zoomingPhotoPost = post to payload },
                                playingClipId = playingClipId,
                                onTogglePlayAudio = onTogglePlayAudio
                            )
                        }
                    }
                }
                if (recapStats != null && recapInsertIndex == filteredPosts.size) {
                    item(key = "annual_recap_post_${recapStats.year}") {
                        AnnualRecapBanner(
                            stats = recapStats,
                            onOpen = onOpenAnnualRecap
                        )
                    }
                }
                if (space.posts.size >= postLimit) {
                    item(key = "load_older_posts") {
                        KithSecondaryButton(
                            text = "Load older posts",
                            onClick = onLoadMorePosts,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("load_older_posts_button")
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showComposer = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 14.dp + bottomNavPadding)
                .testTag("compose_post_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Share post")
        }
    }

    if (showFreeSheet) {
        FreePingSheet(
            onConfirm = { note, hours ->
                onToggleFreeStatus(true, note, hours)
                showFreeSheet = false
            },
            onDismiss = { showFreeSheet = false }
        )
    }

    if (showComposer) {
        PostComposerSheet(
            compressedMedia = compressedMedia,
            isCompressingMedia = isCompressingMedia,
            videoUploadProgress = videoUploadProgress,
            videoUploadLabel = videoUploadLabel,
            resolvedSpotify = resolvedSpotify,
            isResolvingSpotify = isResolvingSpotify,
            isRecordingVoice = isRecordingVoice,
            playingClipId = playingClipId,
            isBusy = isBusy,
            defaultPhotoFilter = defaultPhotoFilter,
            linkableEvents = linkableEvents,
            members = space.members,
            currentUserId = currentUserId,
            onPickPhoto = onPickPhoto,
            onPickVideo = onPickVideo,
            onStartVoiceRecord = onStartVoiceRecord,
            onStopVoiceRecord = onStopVoiceRecord,
            onTogglePlayAudio = onTogglePlayAudio,
            onQueueLocalVideo = { uri, cap, loc, evId, evTitle, expMs, zoom, panX, panY ->
                onQueueLocalVideo(uri, cap, loc, evId, evTitle, expMs, zoom, panX, panY)
                showComposer = false
            },
            onClearMedia = onClearMedia,
            onResolveSpotify = onResolveSpotify,
            onClearSpotify = onClearSpotify,
            onPublish = { thread, type, caption, title, artist, url, art, loc, editedB64, evId, evTitle, expMs, extras, audioB64, audioMs ->
                onPublishPost(thread, type, caption, title, artist, url, art, loc, editedB64, evId, evTitle, expMs, extras, audioB64, audioMs)
                showComposer = false
            },
            onDismiss = {
                onClearMedia()
                onClearSpotify()
                showComposer = false
            }
        )
    }

    if (showMomentComposer) {
        CreateMomentSheet(
            compressedMedia = compressedMedia,
            resolvedSpotify = resolvedSpotify,
            isResolvingSpotify = isResolvingSpotify,
            isRecordingVoice = isRecordingVoice,
            isBusy = isBusy,
            members = space.members,
            currentUserId = currentUserId,
            defaultPhotoFilter = defaultPhotoFilter,
            onPickPhoto = onPickPhoto,
            onStartVoiceRecord = onStartVoiceRecord,
            onStopVoiceRecord = onStopVoiceRecord,
            onResolveSpotify = onResolveSpotify,
            onPublishMoment = onPublishMoment,
            onPublishVideoMoment = onPublishVideoMoment,
            onDismiss = {
                onClearMedia()
                onClearSpotify()
                showMomentComposer = false
            }
        )
    }

    activeMoment?.let { m ->
        val freshMoment = space.moments.firstOrNull { it.id == m.id } ?: m
        val author = membersById[freshMoment.authorId]
        val nowMs = System.currentTimeMillis()
        val userStories = remember(space.moments, freshMoment.authorId, nowMs) {
            space.moments
                .filter { it.authorId == freshMoment.authorId && it.isActive(nowMs) }
                .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                .ifEmpty { listOf(freshMoment) }
        }
        MomentViewerDialog(
            moment = freshMoment,
            stories = userStories,
            author = author,
            currentUserId = currentUserId,
            canManage = freshMoment.authorId == currentUserId,
            playingClipId = playingClipId,
            onTogglePlayAudio = onTogglePlayAudio,
            onMarkViewed = onMarkMomentViewed,
            onToggleReaction = { target, key -> onToggleMomentReaction(target, key) },
            onEditCaption = { target, cap -> onEditMoment(target.id, cap) },
            onDelete = { target -> onDeleteMoment(target.id) },
            onAddToHighlight = onAddMomentToHighlight,
            members = space.members,
            onVotePoll = onVoteMomentPoll,
            onRateMoment = onRateMoment,
            onReplyPrivately = onReplyStoryPrivately,
            onTapAuthor = {
                activeMoment = null
                author?.let(onOpenFriendProfile)
            },
            onDismiss = { activeMoment = null }
        )
    }

    actionMenuPost?.let { post ->
        val activeKeys = KithIcons.reactionOptions.filter { opt ->
            post.reactionsByKey()[opt.key]?.contains(currentUserId) == true ||
                (opt.key == "heart" && currentUserId in post.likedByUids)
        }.map { it.key }.toSet()
        val canManage = post.authorId == currentUserId
        UnifiedReactRespondSheet(
            title = "Post by ${post.authorName}",
            activeReactions = activeKeys,
            onToggleReaction = { key -> onToggleReaction(post, key) },
            replyLabel = if (post.commentCount > 0) "Reply (${post.commentCount})" else "Reply",
            onReply = {
                activeCommentsPost = post
                onOpenComments(post)
            },
            onShareToChat = { shareTargetPost = post },
            onCopy = if (post.caption.isNotBlank()) {
                {
                    clipboardManager.setText(AnnotatedString(post.caption))
                    KithNoticeBus.success("Caption copied")
                }
            } else null,
            pinLabel = if (post.authorId == currentUserId) {
                if (post.id in pinnedPostIds) "Unpin from profile" else "Pin to profile"
            } else null,
            onPin = if (post.authorId == currentUserId) { { onTogglePinPost(post) } } else null,
            onEdit = if (canManage) { { editingPost = post } } else null,
            onDelete = if (canManage) { { onDeletePost(post.id) } } else null,
            onDismiss = { actionMenuPost = null }
        )
    }

    editingPost?.let { post ->
        if (post.authorId != currentUserId) {
            LaunchedEffect(post.id) { editingPost = null }
            return@let
        }
        var cap by remember(post.id) { mutableStateOf(post.caption) }
        var loc by remember(post.id) { mutableStateOf(post.locationLabel.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editingPost = null },
            title = { Text("Edit post") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    KithTextField(
                        value = cap,
                        onValueChange = { cap = it },
                        label = "Caption",
                        singleLine = false,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LocationSearchField(
                        value = loc,
                        onValueChange = { loc = it },
                        onLocationSelected = { resolved -> loc = resolved.label },
                        label = "Location (optional)",
                        leadingIcon = Icons.Rounded.Place,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEditPost(post.id, cap.trim(), loc.trim().ifBlank { null })
                        editingPost = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingPost = null }) { Text("Cancel") }
            }
        )
    }

    activeCommentsPost?.let { post ->
        val freshPost = space.posts.firstOrNull { it.id == post.id } ?: post
        CommentsBottomSheet(
            post = freshPost,
            commentsState = commentsState,
            currentUserId = currentUserId,
            isAdmin = isAdmin,
            isRecordingVoice = isRecordingVoice,
            playingClipId = playingClipId,
            onStartVoiceRecord = onStartVoiceRecord,
            onStopVoiceRecord = onStopVoiceRecord,
            onTogglePlayAudio = onTogglePlayAudio,
            onSubmit = { text, type, audioB64, audioMs ->
                onSubmitComment(freshPost, text, type, audioB64, audioMs)
            },
            onDeleteComment = { commentId -> onDeleteComment(freshPost, commentId) },
            onToggleCommentLike = { comment -> onToggleCommentLike(freshPost, comment) },
            onEditComment = { commentId, newText -> onEditComment(freshPost, commentId, newText) },
            onDismiss = {
                activeCommentsPost = null
                onCloseComments()
            }
        )
    }

    shareTargetPost?.let { post ->
        ModalBottomSheet(
            onDismissRequest = { shareTargetPost = null },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Send post to a chat", style = MaterialTheme.typography.titleLarge)
                if (space.threads.isEmpty()) {
                    Text(
                        text = "Start a conversation in Chats first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    space.threads.forEach { thread ->
                        KithSurfaceCard(
                            onClick = {
                                onSharePostToThread(thread, post)
                                shareTargetPost = null
                            },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(KithIcons.resolveIcon(thread.emoji), contentDescription = null)
                                Text(thread.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send")
                            }
                        }
                    }
                }
            }
        }
    }

    playingVideoPost?.let { post ->
        VideoPlayerDialog(
            videoPath = post.localVideoPath,
            videoUrl = post.videoUrl,
            title = post.caption.ifBlank { "${post.authorName}'s Video" },
            initialZoom = post.mediaZoom,
            initialPanX = post.mediaPanX,
            initialPanY = post.mediaPanY,
            onDismiss = { playingVideoPost = null }
        )
    }

    playingPendingVideo?.let { pending ->
        VideoPlayerDialog(
            videoPath = null,
            videoUri = pending.sourceUri,
            title = pending.caption.ifBlank { "Your video" },
            initialZoom = pending.mediaZoom,
            initialPanX = pending.mediaPanX,
            initialPanY = pending.mediaPanY,
            onDismiss = { playingPendingVideo = null }
        )
    }

    activitySheetTarget?.let { (targetPost, initialTab) ->
        val freshPost = space.posts.firstOrNull { it.id == targetPost.id } ?: targetPost
        PostActivitySheet(
            post = freshPost,
            membersById = membersById,
            initialTab = initialTab,
            onTapMember = { member ->
                activitySheetTarget = null
                onOpenFriendProfile(member)
            },
            onDismiss = { activitySheetTarget = null }
        )
    }

    if (showOnThisDaySheet && onThisDaySummary != null) {
        OnThisDaySheet(
            summary = onThisDaySummary,
            onDismiss = { showOnThisDaySheet = false }
        )
    }

    if (showSongOfTheDaySheet) {
        SongOfTheDaySheet(
            todaySongs = todaySongs,
            recentSongsByDay = recentSongsByDay,
            currentUserId = currentUserId,
            isBusy = isBusy,
            onSaveSong = onSaveDailySong,
            onDismiss = { showSongOfTheDaySheet = false }
        )
    }

    zoomingPhotoPost?.let { (post, payload) ->
        ZoomablePhotoDialog(
            photoPayload = payload,
            title = post.caption.ifBlank { "${post.authorName}'s Photo" },
            onDismiss = { zoomingPhotoPost = null }
        )
    }
}

@Composable
private fun BentoGreetingCard(
    me: CircleMember?,
    circleName: String,
    freeFriends: List<CircleMember>,
    onToggleFree: () -> Unit,
    onTapFriend: (CircleMember) -> Unit
) {
    val extColors = LocalKithExtendedColors.current
    val amFree = me?.isFreeNow() == true
    val firstName = me?.displayName?.substringBefore(" ").orEmpty().ifBlank { "Friend" }

    KithSurfaceCard(
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentPadding = PaddingValues(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hey $firstName",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (freeFriends.isNotEmpty()) {
                            "${freeFriends.size} friend${if (freeFriends.size == 1) "" else "s"} free in $circleName"
                        } else {
                            "Quiet in $circleName right now"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    onClick = onToggleFree,
                    shape = CircleShape,
                    color = if (amFree) extColors.freeBg else MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("im_free_toggle_button")
                ) {
                    Text(
                        text = if (amFree) "Free now" else "I'm free",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (amFree) extColors.freeInk else MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }

            if (freeFriends.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(freeFriends, key = { it.userId }) { friend ->
                        Surface(
                            onClick = { onTapFriend(friend) },
                            shape = CircleShape,
                            color = extColors.freeBg.copy(alpha = 0.72f),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FriendAvatarBubble(
                                    iconKey = friend.avatarEmoji,
                                    photoB64 = friend.avatarPhotoB64,
                                    size = 30.dp,
                                    isFreeNow = true
                                )
                                Column {
                                    Text(
                                        text = friend.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = extColors.freeInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!friend.freeStatusNote.isNullOrBlank()) {
                                        Text(
                                            text = friend.freeStatusNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extColors.freeInk.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FreePingSheet(
    onConfirm: (note: String, hours: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember { mutableStateOf("") }
    var hours by remember { mutableIntStateOf(2) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Ping your circle", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Friends get a quiet alert and can tap straight into a DM with you.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            KithTextField(
                value = note,
                onValueChange = { note = it },
                label = "What are you up for?",
                placeholder = "Coffee, walk, grabbing dinner",
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2, 4).forEach { h ->
                    KithTonalPill(
                        text = "${h}h",
                        selected = hours == h,
                        onClick = { hours = h }
                    )
                }
            }
            KithPrimaryButton(
                text = "Broadcast I'm free",
                onClick = { onConfirm(note, hours) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private enum class PostActivityTab { LIKES, VIEWS }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeedPostCard(
    post: FeedPost,
    author: CircleMember?,
    members: List<CircleMember> = emptyList(),
    currentUserId: String,
    onTapAuthor: () -> Unit,
    onTapMember: (CircleMember) -> Unit = {},
    onToggleReaction: (String) -> Unit,
    onOpenComments: () -> Unit,
    onOpenActivity: (PostActivityTab) -> Unit = {},
    onOpenUnifiedMenu: () -> Unit,
    onPlayVideo: () -> Unit,
    onZoomPhoto: (String) -> Unit = {},
    playingClipId: String? = null,
    onTogglePlayAudio: (String, String) -> Unit = { _, _ -> }
) {
    val reactionsMap = remember(post.reactionEntries, post.likedByUids) {
        val base = post.reactionsByKey().toMutableMap()
        if ("heart" !in base && post.likedByUids.isNotEmpty()) {
            base["heart"] = post.likedByUids
        }
        base
    }

    KithSurfaceCard(
        shape = MaterialTheme.shapes.large,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onTapAuthor),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FriendAvatarBubble(
                        iconKey = author?.avatarEmoji ?: post.authorEmoji,
                        photoB64 = author?.avatarPhotoB64,
                        size = 42.dp,
                        highlightRing = !author?.nowSpinningTitle.isNullOrBlank(),
                        isFreeNow = author?.isFreeNow() == true
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = post.authorName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (author?.isFreeNow() == true) {
                                FreeStatusPill(label = "Free")
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = formatRelativeTime(post.createdAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (post.edited) {
                                Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "Edited",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("post_edited_badge_${post.id}")
                                )
                            }
                            if (!post.locationLabel.isNullOrBlank()) {
                                val locationClipboard = LocalClipboardManager.current
                                Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            locationClipboard.setText(AnnotatedString(post.locationLabel))
                                            KithNoticeBus.success("Location copied")
                                        }
                                        .weight(1f, fill = false)
                                ) {
                                    Icon(
                                        Icons.Rounded.Place,
                                        contentDescription = "Copy location",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = post.locationLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (post.expiresAtEpochMs > 0L) {
                                val remainingMs = post.expiresAtEpochMs - System.currentTimeMillis()
                                val expiryLabel = when {
                                    remainingMs <= 0L -> "Expiring"
                                    remainingMs < 86_400_000L -> "Expires today"
                                    else -> "Expires in ${kotlin.math.ceil(remainingMs / 86_400_000.0).toInt()}d"
                                }
                                Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = expiryLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Top-right stays clean; reactions, reply, and more live distinctly in the bottom bar
            }

            val mediaReducedMotion = LocalKithReducedMotion.current
            var mediaEntered by remember(post.id) { mutableStateOf(mediaReducedMotion) }
            LaunchedEffect(post.id) { mediaEntered = true }
            val mediaEnterAlpha by animateFloatAsState(
                targetValue = if (mediaEntered) 1f else 0f,
                animationSpec = tween(if (mediaReducedMotion) 0 else 280),
                label = "feed_media_alpha"
            )
            val mediaEnterScale by animateFloatAsState(
                targetValue = if (mediaEntered) 1f else 0.96f,
                animationSpec = if (mediaReducedMotion) tween(0) else spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "feed_media_scale"
            )
            val mediaEnterOffset by animateFloatAsState(
                targetValue = if (mediaEntered) 0f else 18f,
                animationSpec = tween(if (mediaReducedMotion) 0 else 280),
                label = "feed_media_offset"
            )

            when (post.mediaTypeEnum()) {
                PostMediaType.PHOTO -> {
                    val photos = remember(post.mediaPreviewB64, post.extraPhotoPayloads) {
                        post.allPhotoPayloads()
                    }
                    if (photos.size == 1) {
                        val b64 = photos.first()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(250.dp)
                                .graphicsLayer {
                                    alpha = mediaEnterAlpha
                                    scaleX = mediaEnterScale
                                    scaleY = mediaEnterScale
                                    translationY = mediaEnterOffset
                                }
                                .clip(RoundedCornerShape(18.dp))
                                .border(
                                    width = 0.6.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable { onZoomPhoto(b64) }
                                .testTag("feed_photo_item_${post.id}")
                        ) {
                            Base64Photo(
                                base64 = b64,
                                contentDescription = post.caption.ifBlank { "Friend photo" },
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.42f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                                    .size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Fullscreen,
                                        contentDescription = "Zoom photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    } else if (photos.size > 1) {
                        val pagerState = rememberPagerState(pageCount = { photos.size })
                        val carouselHaptics = com.example.ui.components.rememberKithHaptics()
                        var lastSettledPage by remember(post.id) { mutableIntStateOf(0) }
                        LaunchedEffect(pagerState.settledPage) {
                            if (pagerState.settledPage != lastSettledPage) {
                                lastSettledPage = pagerState.settledPage
                                carouselHaptics.tap()
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .graphicsLayer {
                                    alpha = mediaEnterAlpha
                                    scaleX = mediaEnterScale
                                    scaleY = mediaEnterScale
                                    translationY = mediaEnterOffset
                                }
                                .clip(RoundedCornerShape(18.dp))
                                .border(
                                    width = 0.6.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .testTag("feed_photo_carousel_${post.id}")
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                val payload = photos[page]
                                Base64Photo(
                                    base64 = payload,
                                    contentDescription = "${post.caption.ifBlank { "Friend photo" }} ${page + 1} of ${photos.size}",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clickable { onZoomPhoto(payload) }
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.56f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "${pagerState.currentPage + 1}/${photos.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 10.dp)
                                    .background(Color.Black.copy(alpha = 0.34f), CircleShape)
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(photos.size) { idx ->
                                    val selected = pagerState.currentPage == idx
                                    Box(
                                        modifier = Modifier
                                            .size(if (selected) 7.dp else 5.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) Color.White else Color.White.copy(alpha = 0.45f))
                                    )
                                }
                            }
                        }
                    }
                }

                PostMediaType.VIDEO -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .graphicsLayer {
                                alpha = mediaEnterAlpha
                                scaleX = mediaEnterScale
                                scaleY = mediaEnterScale
                                translationY = mediaEnterOffset
                            }
                            .clip(RoundedCornerShape(18.dp))
                            .border(
                                width = 0.6.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable(onClick = onPlayVideo)
                            .testTag("feed_video_item_${post.id}")
                    ) {
                        val thumbZoom = post.mediaZoom.coerceIn(1f, 3f)
                        val thumbPanX = post.mediaPanX.coerceIn(-1f, 1f)
                        val thumbPanY = post.mediaPanY.coerceIn(-1f, 1f)
                        if (!post.mediaPreviewB64.isNullOrBlank()) {
                            Base64Photo(
                                base64 = post.mediaPreviewB64,
                                contentDescription = "Video thumbnail",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = thumbZoom
                                        scaleY = thumbZoom
                                        translationX = thumbPanX * size.width * 0.5f
                                        translationY = thumbPanY * size.height * 0.5f
                                    }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.6f),
                            modifier = Modifier
                                .size(54.dp)
                                .align(Alignment.Center)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = "Play video",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        post.videoDurationMs?.takeIf { it > 0L }?.let { dur ->
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.68f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = formatDurationMs(dur),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                PostMediaType.VOICE -> {
                    val b64 = post.audioB64
                    if (!b64.isNullOrBlank()) {
                        val clipId = "post_${post.id}"
                        VoiceClipPill(
                            clipId = clipId,
                            audioB64 = b64,
                            durationMs = post.audioDurationMs ?: 0L,
                            isPlaying = playingClipId == clipId,
                            onTogglePlay = onTogglePlayAudio,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("post_voice_pill_${post.id}")
                        )
                    }
                }

                PostMediaType.MUSIC, PostMediaType.NOTE -> Unit
            }

            if (!post.trackTitle.isNullOrBlank()) {
                if (post.mediaTypeEnum() == PostMediaType.MUSIC) {
                    SpotifyTrackCard(
                        title = post.trackTitle,
                        artist = post.trackArtist.orEmpty(),
                        spotifyUrl = post.spotifyUrl,
                        artUrl = post.trackArtUrl,
                        trackId = post.trackId
                    )
                } else {
                    BackgroundMusicStrip(
                        title = post.trackTitle,
                        artist = post.trackArtist.orEmpty(),
                        spotifyUrl = post.spotifyUrl,
                        artUrl = post.trackArtUrl,
                        trackId = post.trackId
                    )
                }
            }

            if (post.caption.isNotBlank()) {
                MentionClickableText(
                    text = post.caption,
                    members = members,
                    onTapMember = onTapMember,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            val populatedReactions = remember(reactionsMap) {
                KithIcons.reactionOptions.filter {
                    it.key != "heart" && reactionsMap[it.key]?.isNotEmpty() == true
                }
            }
            if (populatedReactions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    populatedReactions.forEach { reaction ->
                        val uids = reactionsMap[reaction.key].orEmpty()
                        KithTonalPill(
                            text = "${uids.size}",
                            selected = currentUserId in uids,
                            icon = reaction.icon,
                            onClick = { onToggleReaction(reaction.key) }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            val reducedMotion = LocalKithReducedMotion.current
            val heartUids = remember(reactionsMap, post.likedByUids) {
                (reactionsMap["heart"].orEmpty() + post.likedByUids).distinct()
            }
            val isHearted = currentUserId in heartUids
            val heartScale by animateFloatAsState(
                targetValue = if (isHearted) 1.18f else 1f,
                animationSpec = if (reducedMotion) tween(0) else spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "heart_pop_scale"
            )

            val haptics = LocalHapticFeedback.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. Heart button: toggles like on friends' posts, opens Likes sheet on your own posts
                    val isOwnPost = post.authorId == currentUserId
                    Surface(
                        onClick = {
                            if (isOwnPost) {
                                onOpenActivity(PostActivityTab.LIKES)
                            } else {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleReaction("heart")
                            }
                        },
                        shape = CircleShape,
                        color = if (isHearted) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("post_heart_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isHearted || (isOwnPost && heartUids.isNotEmpty())) {
                                    Icons.Rounded.Favorite
                                } else {
                                    Icons.Rounded.FavoriteBorder
                                },
                                contentDescription = when {
                                    isOwnPost -> "See who liked your post"
                                    isHearted -> "Unlike post"
                                    else -> "Like post"
                                },
                                tint = when {
                                    isHearted || (isOwnPost && heartUids.isNotEmpty()) -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier
                                    .size(18.dp)
                                    .scale(heartScale)
                            )
                            Text(
                                text = when {
                                    heartUids.isNotEmpty() -> "${heartUids.size}"
                                    isOwnPost -> "0"
                                    else -> "Like"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = when {
                                    isHearted -> MaterialTheme.colorScheme.onErrorContainer
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // 2. Direct Reply button (opens Comments sheet)
                    Surface(
                        onClick = onOpenComments,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("post_reply_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Comment,
                                contentDescription = "Reply to post",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = if (post.commentCount > 0) "${post.commentCount}" else "Reply",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // 3. Views counter on own posts (tappable to open who viewed & liked)
                    if (isOwnPost) {
                        Surface(
                            onClick = { onOpenActivity(PostActivityTab.VIEWS) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("post_views_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Visibility,
                                    contentDescription = "See who viewed your post",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${post.viewedByUids.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // 3. More actions (extra reactions, share to chat, pin, edit, delete)
                IconButton(
                    onClick = onOpenUnifiedMenu,
                    modifier = Modifier.testTag("post_more_button")
                ) {
                    Icon(
                        Icons.Rounded.MoreHoriz,
                        contentDescription = "More reactions and post options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostComposerSheet(
    compressedMedia: CompressedMediaResult?,
    isCompressingMedia: Boolean,
    videoUploadProgress: Float?,
    videoUploadLabel: String?,
    resolvedSpotify: SpotifyTrackMetadata?,
    isResolvingSpotify: Boolean,
    isRecordingVoice: Boolean = false,
    playingClipId: String? = null,
    isBusy: Boolean,
    defaultPhotoFilter: String,
    linkableEvents: List<CircleEvent> = emptyList(),
    members: List<CircleMember> = emptyList(),
    currentUserId: String = "",
    onPickPhoto: (Uri) -> Unit,
    onPickVideo: (Uri) -> Unit,
    onStartVoiceRecord: () -> Unit = {},
    onStopVoiceRecord: ((RecordedVoiceClip) -> Unit) -> Unit = {},
    onTogglePlayAudio: (String, String) -> Unit = { _, _ -> },
    onQueueLocalVideo: (videoUri: Uri, caption: String, locationLabel: String?, linkedEventId: String?, linkedEventTitle: String?, expiresAtEpochMs: Long, mediaZoom: Float, mediaPanX: Float, mediaPanY: Float) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onClearMedia: () -> Unit,
    onResolveSpotify: (String) -> Unit,
    onClearSpotify: () -> Unit,
    onPublish: (
        linkedThread: ChatThread?,
        mediaType: PostMediaType,
        caption: String,
        trackTitle: String?,
        trackArtist: String?,
        spotifyUrl: String?,
        trackArtUrl: String?,
        locationLabel: String?,
        overridePhotoBase64: String?,
        linkedEventId: String?,
        linkedEventTitle: String?,
        expiresAtEpochMs: Long,
        extraPhotoUris: List<Uri>,
        audioB64: String?,
        audioDurationMs: Long?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val initialDraft = remember { DraftsPreferences.loadPostDraft(context) }
    var mediaType by remember { mutableStateOf(PostMediaType.PHOTO) }
    var caption by remember { mutableStateOf("") }
    var locationLabel by remember { mutableStateOf("") }
    var spotifyUrl by remember { mutableStateOf("") }
    var trackTitle by remember { mutableStateOf("") }
    var trackArtist by remember { mutableStateOf("") }
    var trackArtUrl by remember { mutableStateOf<String?>(null) }
    var recordedVoiceClip by remember { mutableStateOf<RecordedVoiceClip?>(null) }
    var showAdvanced by remember { mutableStateOf(false) }
    var selectedLinkedEvent by remember { mutableStateOf<CircleEvent?>(null) }
    var selectedExpiryDays by remember { mutableStateOf<Int?>(null) }
    var selectedLocalVideoUri by remember { mutableStateOf<Uri?>(null) }
    var videoZoom by remember { mutableFloatStateOf(1f) }
    var videoPanX by remember { mutableFloatStateOf(0f) }
    var videoPanY by remember { mutableFloatStateOf(0f) }
    var videoDurationMs by remember { mutableStateOf(0L) }
    var videoDurationError by remember { mutableStateOf<String?>(null) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    var cropQueue by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var cropBatchTotal by remember { mutableStateOf(0) }
    var cropBatchDone by remember { mutableStateOf(0) }
    var cropReeditIndex by remember { mutableStateOf<Int?>(null) }
    var selectedExtraIdx by remember { mutableStateOf<Int?>(null) }
    var pendingCameraPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraVideoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraIsVideo by remember { mutableStateOf(false) }
    var hasResumeDraft by remember { mutableStateOf(initialDraft != null) }
    var extraPhotoUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var photoEdits by remember(defaultPhotoFilter) {
        mutableStateOf(PhotoEditParams(preset = PhotoFilterPreset.fromKey(defaultPhotoFilter)))
    }

    LaunchedEffect(selectedLocalVideoUri) {
        val uri = selectedLocalVideoUri
        if (uri == null) {
            videoDurationMs = 0L
            videoDurationError = null
        } else {
            val dur = com.example.data.MediaCompressor.readVideoDurationMs(context, uri)
            videoDurationMs = dur
            videoDurationError = if (dur > com.example.data.MediaCompressor.MAX_VIDEO_DURATION_MS) {
                "Videos must be 1 minute or shorter."
            } else {
                null
            }
        }
    }

    LaunchedEffect(resolvedSpotify) {
        if (resolvedSpotify != null) {
            trackTitle = resolvedSpotify.title
            trackArtist = resolvedSpotify.artist
            trackArtUrl = resolvedSpotify.thumbnailUrl
        }
    }

    val startCropBatch: (List<Uri>, Boolean) -> Unit = { uris, replaceAll ->
        val limited = if (replaceAll) uris.take(6) else uris.take((5 - extraPhotoUris.size).coerceAtLeast(0))
        if (limited.isNotEmpty()) {
            if (replaceAll) {
                onClearMedia()
                extraPhotoUris = emptyList()
                selectedExtraIdx = null
            }
            cropReeditIndex = null
            cropBatchTotal = limited.size
            cropBatchDone = 0
            pendingCropUri = limited.first()
            cropQueue = limited.drop(1)
        }
    }

    val advanceCropQueue: () -> Unit = {
        val next = cropQueue.firstOrNull()
        if (next != null) {
            pendingCropUri = next
            cropQueue = cropQueue.drop(1)
        } else {
            pendingCropUri = null
            cropBatchTotal = 0
            cropBatchDone = 0
            cropReeditIndex = null
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(6)
    ) { uris ->
        if (uris.isNotEmpty()) startCropBatch(uris, true)
    }
    val addMorePhotosPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(5)
    ) { uris ->
        if (uris.isNotEmpty()) startCropBatch(uris, compressedMedia == null)
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            selectedLocalVideoUri = uri
        }
    }
    val cameraPhotoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok && pendingCameraPhotoUri != null) {
            startCropBatch(listOf(pendingCameraPhotoUri!!), compressedMedia == null)
        }
        pendingCameraPhotoUri = null
    }
    val cameraVideoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { ok ->
        if (ok && pendingCameraVideoUri != null) {
            selectedLocalVideoUri = pendingCameraVideoUri
        }
        pendingCameraVideoUri = null
    }
    val launchPostCamera: (Boolean) -> Unit = { isVideo ->
        val uri = createPostCameraUri(context, if (isVideo) "mp4" else "jpg")
        if (uri != null) {
            if (isVideo) {
                pendingCameraVideoUri = uri
                cameraVideoLauncher.launch(uri)
            } else {
                pendingCameraPhotoUri = uri
                cameraPhotoLauncher.launch(uri)
            }
        } else {
            KithNoticeBus.error("Could not open camera storage.")
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchPostCamera(pendingCameraIsVideo)
        else KithNoticeBus.error("Camera permission is needed to capture media.")
    }
    val audioPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onStartVoiceRecord()
        else KithNoticeBus.error("Microphone permission is needed to record a voice note.")
    }

    pendingCropUri?.let { uriToCrop ->
        val cropTitle = when {
            cropReeditIndex != null -> "Recrop photo ${cropReeditIndex!! + 2}"
            cropBatchTotal > 1 -> "Crop photo ${cropBatchDone + 1} of $cropBatchTotal"
            else -> "Crop feed photo"
        }
        PhotoCropDialog(
            sourceUri = uriToCrop,
            title = cropTitle,
            isCircularMask = false,
            allowAspectChange = true,
            initialAspect = CropAspectPreset.LANDSCAPE,
            maxOutputDim = 1080,
            onDismiss = {
                cropBatchDone += 1
                advanceCropQueue()
            },
            onCropped = { result ->
                val reedit = cropReeditIndex
                if (reedit != null && reedit in extraPhotoUris.indices) {
                    extraPhotoUris = extraPhotoUris.toMutableList().also { it[reedit] = result.cacheUri }
                } else if (compressedMedia == null && cropBatchDone == 0 && extraPhotoUris.isEmpty()) {
                    onPickPhoto(result.cacheUri)
                } else if (extraPhotoUris.size < 5) {
                    extraPhotoUris = extraPhotoUris + result.cacheUri
                }
                cropBatchDone += 1
                advanceCropQueue()
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        sheetState = rememberKithLockedSheetState(),
        dragHandle = { KithSheetDragHandle(onDismiss = onDismiss) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Share with friends", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                TextButton(
                    onClick = {
                        DraftsPreferences.savePostDraft(
                            context,
                            PostDraft(
                                mediaType = mediaType.name,
                                caption = caption,
                                locationLabel = locationLabel
                            )
                        )
                        KithNoticeBus.success("Post draft saved")
                        onDismiss()
                    },
                    modifier = Modifier.testTag("save_post_draft_button")
                ) {
                    Icon(Icons.Rounded.BookmarkBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save draft")
                }
            }

            if (hasResumeDraft && initialDraft != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Saved draft available",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            mediaType = runCatching { PostMediaType.valueOf(initialDraft.mediaType) }
                                .getOrDefault(PostMediaType.PHOTO)
                            caption = initialDraft.caption
                            locationLabel = initialDraft.locationLabel
                            hasResumeDraft = false
                        }) { Text("Resume") }
                        TextButton(onClick = {
                            DraftsPreferences.clearPostDraft(context)
                            hasResumeDraft = false
                        }) { Text("Discard") }
                    }
                }
            }

            KithPillTabBar(
                options = listOf(
                    KithTabOption(PostMediaType.PHOTO, "Photo", Icons.Rounded.PhotoCamera),
                    KithTabOption(PostMediaType.VIDEO, "Video", Icons.Rounded.Videocam),
                    KithTabOption(PostMediaType.MUSIC, "Music", Icons.Rounded.Album),
                    KithTabOption(PostMediaType.VOICE, "Voice", Icons.Rounded.Mic),
                    KithTabOption(PostMediaType.NOTE, "Note", Icons.Rounded.EditNote)
                ),
                selected = mediaType,
                onSelect = { type ->
                    if (mediaType != type) {
                        onClearMedia()
                        onClearSpotify()
                        if (type != PostMediaType.VOICE && isRecordingVoice) {
                            onStopVoiceRecord { }
                        }
                        mediaType = type
                    }
                },
                scrollable = true
            )

            when (mediaType) {
                PostMediaType.PHOTO -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KithSecondaryButton(
                            text = "Camera",
                            icon = Icons.Rounded.PhotoCamera,
                            onClick = {
                                pendingCameraIsVideo = false
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchPostCamera(false)
                                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("post_camera_button")
                        )
                        KithSecondaryButton(
                            text = when {
                                isCompressingMedia -> "Preparing..."
                                compressedMedia != null -> "Change"
                                else -> "Gallery"
                            },
                            icon = Icons.Rounded.PhotoLibrary,
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    compressedMedia?.previewBase64?.let { b64 ->
                        PhotoFilterEditor(
                            base64 = b64,
                            edits = photoEdits,
                            onEditsChange = { photoEdits = it }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${1 + extraPhotoUris.size}/6 photos",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (extraPhotoUris.size < 5) {
                                TextButton(
                                    onClick = {
                                        addMorePhotosPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("post_add_more_photos_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add photos")
                                }
                            }
                        }
                        if (extraPhotoUris.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    itemsIndexed(extraPhotoUris, key = { idx, uri -> "${idx}_$uri" }) { idx, uri ->
                                        val isSelected = selectedExtraIdx == idx
                                        Box(
                                            modifier = Modifier
                                                .size(66.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .border(
                                                    width = if (isSelected) 2.dp else 0.8.dp,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                                .clickable { selectedExtraIdx = if (isSelected) null else idx }
                                        ) {
                                            coil.compose.AsyncImage(
                                                model = uri,
                                                contentDescription = "Photo ${idx + 2}",
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = Color.Black.copy(alpha = 0.62f),
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(4.dp)
                                            ) {
                                                Text(
                                                    text = "${idx + 2}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                selectedExtraIdx?.takeIf { it in extraPhotoUris.indices }?.let { idx ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Photo ${idx + 2}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        KithTonalPill(
                                            text = "Crop again",
                                            icon = Icons.Rounded.Crop,
                                            selected = false,
                                            onClick = {
                                                cropReeditIndex = idx
                                                cropBatchTotal = 1
                                                cropBatchDone = 0
                                                cropQueue = emptyList()
                                                pendingCropUri = extraPhotoUris[idx]
                                            }
                                        )
                                        KithTonalPill(
                                            text = "Remove",
                                            icon = Icons.Rounded.DeleteOutline,
                                            selected = false,
                                            onClick = {
                                                extraPhotoUris = extraPhotoUris.filterIndexed { i, _ -> i != idx }
                                                selectedExtraIdx = null
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                PostMediaType.VIDEO -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KithSecondaryButton(
                            text = "Record",
                            icon = Icons.Rounded.Videocam,
                            onClick = {
                                pendingCameraIsVideo = true
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchPostCamera(true)
                                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("post_record_video_button")
                        )
                        KithSecondaryButton(
                            text = if (selectedLocalVideoUri != null || compressedMedia != null) "Change" else "Gallery",
                            icon = Icons.Rounded.VideoLibrary,
                            onClick = {
                                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (videoDurationError != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = videoDurationError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else if (selectedLocalVideoUri != null) {
                        val localUri = selectedLocalVideoUri!!
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0xFF171618))
                                    .pointerInput(localUri) {
                                        detectTransformGestures { _, pan, gestureZoom, _ ->
                                            val nextZoom = (videoZoom * gestureZoom).coerceIn(1f, 3f)
                                            videoZoom = nextZoom
                                            if (nextZoom <= 1.02f) {
                                                videoPanX = 0f
                                                videoPanY = 0f
                                            } else {
                                                val maxPan = ((nextZoom - 1f) / nextZoom).coerceIn(0f, 1f)
                                                videoPanX = (videoPanX + (pan.x / (size.width * 0.5f))).coerceIn(-maxPan, maxPan)
                                                videoPanY = (videoPanY + (pan.y / (size.height * 0.5f))).coerceIn(-maxPan, maxPan)
                                            }
                                        }
                                    }
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        VideoView(ctx).apply {
                                            setOnPreparedListener { mp ->
                                                mp.isLooping = true
                                                start()
                                            }
                                        }
                                    },
                                    update = { vv ->
                                        val key = localUri.toString()
                                        if (vv.tag != key) {
                                            vv.tag = key
                                            vv.setVideoURI(localUri)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = videoZoom
                                            scaleY = videoZoom
                                            translationX = videoPanX * size.width * 0.5f
                                            translationY = videoPanY * size.height * 0.5f
                                        }
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.62f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = if (videoDurationMs > 0L) "Pinch to crop · ${formatDurationMs(videoDurationMs)}" else "Pinch to crop/zoom",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(1f to "1×", 1.25f to "1.25×", 1.5f to "1.5×", 2f to "2×").forEach { (presetZoom, label) ->
                                    item(key = "post_zoom_$label") {
                                        KithTonalPill(
                                            text = label,
                                            selected = kotlin.math.abs(videoZoom - presetZoom) < 0.08f,
                                            onClick = {
                                                videoZoom = presetZoom
                                                if (presetZoom <= 1.01f) {
                                                    videoPanX = 0f
                                                    videoPanY = 0f
                                                }
                                            }
                                        )
                                    }
                                }
                                if (videoZoom > 1.02f || videoPanX != 0f || videoPanY != 0f) {
                                    item(key = "post_zoom_reset") {
                                        KithTonalPill(
                                            text = "Reset",
                                            selected = false,
                                            onClick = {
                                                videoZoom = 1f
                                                videoPanX = 0f
                                                videoPanY = 0f
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Up to 1 minute.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    // Progress shown calmly in the feed card & notification shade once posted
                    compressedMedia?.previewBase64?.takeIf { it.isNotBlank() && selectedLocalVideoUri == null }?.let { b64 ->
                        Base64Photo(
                            base64 = b64,
                            contentDescription = "Video preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
                    }
                }

                PostMediaType.MUSIC -> {
                    com.example.ui.components.DeezerMusicSearchPicker(
                        selectedTrackTitle = trackTitle,
                        label = "Search song or artist",
                        onTrackSelected = { track ->
                            trackTitle = track.title
                            trackArtist = track.artist
                            trackArtUrl = track.coverUrl
                            spotifyUrl = track.externalUrl
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (trackTitle.isNotBlank()) {
                        SpotifyTrackCard(
                            title = trackTitle,
                            artist = trackArtist,
                            spotifyUrl = spotifyUrl.ifBlank { null },
                            artUrl = trackArtUrl
                        )
                    }
                }

                PostMediaType.VOICE -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val currentClip = recordedVoiceClip
                            var recordingElapsedMs by remember(isRecordingVoice) { mutableStateOf(0L) }
                            LaunchedEffect(isRecordingVoice) {
                                if (isRecordingVoice) {
                                    val startedAt = System.currentTimeMillis()
                                    while (true) {
                                        recordingElapsedMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(0L)
                                        kotlinx.coroutines.delay(250L)
                                    }
                                } else {
                                    recordingElapsedMs = 0L
                                }
                            }
                            if (currentClip != null && !isRecordingVoice) {
                                VoiceClipPill(
                                    clipId = "draft_voice_post",
                                    audioB64 = currentClip.base64,
                                    durationMs = currentClip.durationMs,
                                    isPlaying = playingClipId == "draft_voice_post",
                                    onTogglePlay = onTogglePlayAudio,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("post_voice_draft_preview")
                                )
                            } else if (isRecordingVoice) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.testTag("post_voice_recording_timer")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.error)
                                    )
                                    Text(
                                        text = "Recording · ${formatDurationMs(recordingElapsedMs)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            } else {
                                Text(
                                    text = "Record a short voice update for your circle.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KithSecondaryButton(
                                    text = when {
                                        isRecordingVoice -> "Stop recording"
                                        currentClip != null -> "Re-record"
                                        else -> "Record voice"
                                    },
                                    icon = if (isRecordingVoice) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                    onClick = {
                                        if (isRecordingVoice) {
                                            onStopVoiceRecord { clip -> recordedVoiceClip = clip }
                                        } else {
                                            val granted = ContextCompat.checkSelfPermission(
                                                context, Manifest.permission.RECORD_AUDIO
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) onStartVoiceRecord()
                                            else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("post_voice_record_button")
                                )
                                if (currentClip != null && !isRecordingVoice) {
                                    TextButton(onClick = { recordedVoiceClip = null }) {
                                        Text("Clear")
                                    }
                                }
                            }
                        }
                    }
                }

                PostMediaType.NOTE -> Unit
            }

            KithTextField(
                value = caption,
                onValueChange = { caption = it },
                label = "Caption (use @ to mention friends)",
                singleLine = false,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
            MentionAutocompleteRow(
                text = caption,
                members = members,
                currentUserId = currentUserId,
                onInsertMention = { caption = it }
            )

            // Expandable Advanced Settings for optional extras
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAdvanced = !showAdvanced }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Advanced settings", style = MaterialTheme.typography.labelLarge)
                        }
                        Icon(
                            if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showAdvanced) "Hide advanced settings" else "Show advanced settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = showAdvanced) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LocationSearchField(
                                value = locationLabel,
                                onValueChange = { locationLabel = it },
                                onLocationSelected = { resolved -> locationLabel = resolved.label },
                                label = "Location (optional)",
                                leadingIcon = Icons.Rounded.Place,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (mediaType == PostMediaType.PHOTO || mediaType == PostMediaType.VIDEO) {
                                Text(
                                    text = "Auto-expire (optional)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.testTag("post_expiry_row")
                                ) {
                                    item(key = "expiry_never") {
                                        KithTonalPill(
                                            text = "Never",
                                            selected = selectedExpiryDays == null,
                                            onClick = { selectedExpiryDays = null }
                                        )
                                    }
                                    items(FeedPost.EXPIRY_DAY_OPTIONS, key = { "expiry_$it" }) { days ->
                                        KithTonalPill(
                                            text = "${days}d",
                                            selected = selectedExpiryDays == days,
                                            onClick = {
                                                selectedExpiryDays = if (selectedExpiryDays == days) null else days
                                            }
                                        )
                                    }
                                }
                            }
                            if (linkableEvents.isNotEmpty() && mediaType == PostMediaType.PHOTO) {
                                Text(
                                    text = "Link to plan / shared memory (optional)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item(key = "no_linked_event") {
                                        KithTonalPill(
                                            text = "None",
                                            selected = selectedLinkedEvent == null,
                                            onClick = { selectedLinkedEvent = null }
                                        )
                                    }
                                    items(linkableEvents, key = { it.id }) { ev ->
                                        KithTonalPill(
                                            text = ev.title,
                                            selected = selectedLinkedEvent?.id == ev.id,
                                            icon = Icons.Rounded.CalendarMonth,
                                            onClick = {
                                                selectedLinkedEvent = if (selectedLinkedEvent?.id == ev.id) null else ev
                                            }
                                        )
                                    }
                                }
                            }
                            if (mediaType != PostMediaType.MUSIC) {
                                Text(
                                    text = "Background music (optional)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                com.example.ui.components.DeezerMusicSearchPicker(
                                    selectedTrackTitle = trackTitle,
                                    label = "Search song or artist",
                                    onTrackSelected = { track ->
                                        trackTitle = track.title
                                        trackArtist = track.artist
                                        trackArtUrl = track.coverUrl
                                        spotifyUrl = track.externalUrl
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (trackTitle.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            SpotifyTrackCard(
                                                title = trackTitle,
                                                artist = trackArtist,
                                                spotifyUrl = spotifyUrl.ifBlank { null },
                                                artUrl = trackArtUrl
                                            )
                                        }
                                        TextButton(onClick = {
                                            trackTitle = ""
                                            trackArtist = ""
                                            trackArtUrl = null
                                            spotifyUrl = ""
                                        }) {
                                            Text("Clear")
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    KithTextField(
                                        value = spotifyUrl,
                                        onValueChange = { spotifyUrl = it },
                                        label = "Paste music link",
                                        modifier = Modifier.weight(1f)
                                    )
                                    KithSecondaryButton(
                                        text = if (isResolvingSpotify) "..." else "Fetch",
                                        enabled = spotifyUrl.isNotBlank() && !isResolvingSpotify,
                                        onClick = { onResolveSpotify(spotifyUrl) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val ready = when (mediaType) {
                PostMediaType.PHOTO -> compressedMedia != null && !isCompressingMedia
                PostMediaType.VIDEO -> videoDurationError == null && (selectedLocalVideoUri != null || (compressedMedia != null && !isCompressingMedia))
                PostMediaType.MUSIC -> trackTitle.isNotBlank()
                PostMediaType.VOICE -> recordedVoiceClip != null && !isRecordingVoice
                PostMediaType.NOTE -> caption.isNotBlank()
            }
            KithPrimaryButton(
                text = "Post",
                isLoading = isBusy,
                enabled = ready && !isBusy,
                onClick = {
                    val expiresAtMs = if (mediaType == PostMediaType.PHOTO || mediaType == PostMediaType.VIDEO) {
                        selectedExpiryDays?.let { System.currentTimeMillis() + it * 86_400_000L } ?: 0L
                    } else {
                        0L
                    }
                    if (mediaType == PostMediaType.VIDEO && selectedLocalVideoUri != null) {
                        onQueueLocalVideo(
                            selectedLocalVideoUri!!,
                            caption.trim(),
                            locationLabel.ifBlank { null },
                            selectedLinkedEvent?.id,
                            selectedLinkedEvent?.title,
                            expiresAtMs,
                            videoZoom,
                            videoPanX,
                            videoPanY
                        )
                    } else {
                        val editedPhotoB64 = if (mediaType == PostMediaType.PHOTO && compressedMedia?.previewBase64 != null && photoEdits.isEdited) {
                            bakePhotoEditsToBase64(compressedMedia.previewBase64, photoEdits)
                        } else null
                        val voiceClip = if (mediaType == PostMediaType.VOICE) recordedVoiceClip else null
                        onPublish(
                            null,
                            mediaType,
                            caption.trim(),
                            trackTitle.ifBlank { null },
                            trackArtist.ifBlank { null },
                            spotifyUrl.ifBlank { null },
                            trackArtUrl,
                            locationLabel.ifBlank { null },
                            editedPhotoB64,
                            selectedLinkedEvent?.id,
                            selectedLinkedEvent?.title,
                            expiresAtMs,
                            if (mediaType == PostMediaType.PHOTO) extraPhotoUris else emptyList(),
                            voiceClip?.base64,
                            voiceClip?.durationMs
                        )
                    }
                    DraftsPreferences.clearPostDraft(context)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun createPostCameraUri(context: Context, ext: String): Uri? = runCatching {
    val dir = File(context.cacheDir, "shared_files").apply { mkdirs() }
    val file = File(dir, "kith_post_${System.currentTimeMillis()}.$ext")
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}.getOrNull()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsBottomSheet(
    post: FeedPost,
    commentsState: UiState<List<PostComment>>,
    currentUserId: String,
    isAdmin: Boolean,
    isRecordingVoice: Boolean,
    playingClipId: String?,
    onStartVoiceRecord: () -> Unit,
    onStopVoiceRecord: ((RecordedVoiceClip) -> Unit) -> Unit,
    onTogglePlayAudio: (String, String) -> Unit,
    onSubmit: (String, PostCommentType, String?, Long?) -> Unit,
    onDeleteComment: (String) -> Unit,
    onToggleCommentLike: (PostComment) -> Unit = {},
    onEditComment: (String, String) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var editingComment by remember { mutableStateOf<PostComment?>(null) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) onStartVoiceRecord() }

    editingComment?.let { target ->
        var editDraft by remember(target.id) { mutableStateOf(target.text) }
        AlertDialog(
            onDismissRequest = { editingComment = null },
            title = { Text("Edit reply") },
            text = {
                KithTextField(
                    value = editDraft,
                    onValueChange = { editDraft = it },
                    label = "Reply",
                    singleLine = false,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = editDraft.isNotBlank(),
                    onClick = {
                        onEditComment(target.id, editDraft.trim())
                        editingComment = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingComment = null }) { Text("Cancel") }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        sheetState = rememberKithLockedSheetState(),
        dragHandle = { KithSheetDragHandle(onDismiss = onDismiss) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Replies on ${post.authorName}'s post", style = MaterialTheme.typography.titleLarge)

            when (commentsState) {
                is UiState.Loading -> KithLoadingState("Loading replies...")
                is UiState.Error -> KithErrorBanner(commentsState.message)
                is UiState.Success -> {
                    val list = commentsState.data
                    if (list.isEmpty()) {
                        Text(
                            text = "No replies yet. Start the thread.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            list.forEach { comment ->
                                val isMine = comment.authorId == currentUserId
                                val isLikedByMe = currentUserId in comment.likedByUids
                                KithSurfaceCard(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    contentPadding = PaddingValues(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(top = 2.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = comment.authorName,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = buildString {
                                                            append(formatRelativeTime(comment.createdAt))
                                                            if (comment.edited) append(" · edited")
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1
                                                    )
                                                }
                                                if (!comment.audioB64.isNullOrBlank()) {
                                                    VoiceClipPill(
                                                        clipId = "c_${comment.id}",
                                                        audioB64 = comment.audioB64,
                                                        durationMs = comment.audioDurationMs ?: 0L,
                                                        isPlaying = playingClipId == "c_${comment.id}",
                                                        onTogglePlay = onTogglePlayAudio
                                                    )
                                                }
                                                if (comment.text.isNotBlank()) {
                                                    Text(
                                                        text = comment.text,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(start = 6.dp)
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable(enabled = !isMine) { onToggleCommentLike(comment) }
                                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                                        .testTag("reply_like_button_${comment.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = if (isLikedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                        contentDescription = if (isMine) "Your reply likes" else if (isLikedByMe) "Unlike reply" else "Like reply",
                                                        tint = when {
                                                            isLikedByMe -> MaterialTheme.colorScheme.error
                                                            isMine -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    if (comment.likedByUids.isNotEmpty()) {
                                                        Text(
                                                            text = comment.likedByUids.size.toString(),
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 11.sp,
                                                                lineHeight = 12.sp,
                                                                fontWeight = FontWeight.Medium
                                                            ),
                                                            color = if (isLikedByMe) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier
                                                                .padding(top = 1.dp)
                                                                .testTag("reply_like_count_${comment.id}")
                                                        )
                                                    }
                                                }
                                                if (isMine && comment.commentType == PostCommentType.TEXT.name) {
                                                    IconButton(onClick = { editingComment = comment }) {
                                                        Icon(
                                                            Icons.Rounded.Edit,
                                                            contentDescription = "Edit reply",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                }
                                                if (isMine) {
                                                    IconButton(onClick = { onDeleteComment(comment.id) }) {
                                                        Icon(
                                                            Icons.Rounded.DeleteOutline,
                                                            contentDescription = "Delete reply",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        if (isRecordingVoice) {
                            onStopVoiceRecord { clip ->
                                onSubmit("Voice reply", PostCommentType.VOICE, clip.base64, clip.durationMs)
                            }
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onStartVoiceRecord()
                            else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                ) {
                    Icon(
                        if (isRecordingVoice) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isRecordingVoice) "Stop and send voice reply" else "Record voice reply",
                        tint = if (isRecordingVoice) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("Write a reply…") },
                    singleLine = false,
                    minLines = 1,
                    maxLines = 4,
                    shape = RoundedCornerShape(22.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("reply_text_input")
                )
                IconButton(
                    enabled = text.isNotBlank(),
                    onClick = {
                        onSubmit(text.trim(), PostCommentType.TEXT, null, null)
                        text = ""
                    },
                    modifier = Modifier.testTag("reply_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send reply")
                }
            }
        }
    }
}

@Composable
private fun PendingLocalVideoCard(
    item: PendingLocalVideo,
    onPlay: () -> Unit,
    onRetry: () -> Unit,
    onDiscard: () -> Unit
) {
    val isFailed = item.stage == PendingVideoStage.FAILED
    val animProg by animateFloatAsState(
        targetValue = item.progress.coerceIn(0.05f, 1f),
        animationSpec = tween(220),
        label = "pending_local_video_progress"
    )
    KithSurfaceCard(
        shape = MaterialTheme.shapes.large,
        containerColor = if (isFailed) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_local_video_${item.localId}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    FriendAvatarBubble(
                        iconKey = item.authorEmoji,
                        photoB64 = null,
                        size = 42.dp
                    )
                    Column {
                        Text(
                            text = item.authorName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isFailed) "Couldn't post" else "Posting…",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isFailed) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.primary
                            )
                            if (!isFailed) {
                                Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "Only you for now",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(
                        width = 0.6.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .clickable(onClick = onPlay)
                    .testTag("pending_local_video_play_${item.localId}")
            ) {
                if (!item.instantPosterB64.isNullOrBlank()) {
                    Base64Photo(
                        base64 = item.instantPosterB64,
                        contentDescription = "Your video preview",
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val z = item.mediaZoom.coerceIn(1f, 3f)
                                scaleX = z
                                scaleY = z
                                translationX = item.mediaPanX.coerceIn(-1f, 1f) * size.width * 0.5f
                                translationY = item.mediaPanY.coerceIn(-1f, 1f) * size.height * 0.5f
                            }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.6f),
                    modifier = Modifier
                        .size(54.dp)
                        .align(Alignment.Center)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.PlayArrow,
                            contentDescription = "Play video",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                if (item.durationMs > 0L) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.62f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = formatDurationMs(item.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (item.caption.isNotBlank()) {
                Text(
                    text = item.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isFailed) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
                )
            }

            if (!isFailed) {
                LinearProgressIndicator(
                    progress = { animProg },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                )
            } else {
                item.errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KithSecondaryButton(
                        text = "Retry",
                        onClick = onRetry,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onDiscard,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Discard")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostActivitySheet(
    post: FeedPost,
    membersById: Map<String, CircleMember>,
    initialTab: PostActivityTab,
    onTapMember: (CircleMember) -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember(post.id, initialTab) { mutableStateOf(initialTab) }
    val likedUids = remember(post.reactionEntries, post.likedByUids) {
        (post.reactionsByKey()["heart"].orEmpty() + post.likedByUids).distinct()
    }
    val viewedUids = remember(post.viewedByUids) { post.viewedByUids.distinct() }
    val shownUids = if (activeTab == PostActivityTab.LIKES) likedUids else viewedUids

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        sheetState = rememberKithLockedSheetState(),
        dragHandle = { KithSheetDragHandle(onDismiss = onDismiss) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Post activity",
                style = MaterialTheme.typography.headlineSmall
            )
            KithPillTabBar(
                options = listOf(
                    KithTabOption(PostActivityTab.LIKES, "Likes (${likedUids.size})", Icons.Rounded.Favorite),
                    KithTabOption(PostActivityTab.VIEWS, "Views (${viewedUids.size})", Icons.Rounded.Visibility)
                ),
                selected = activeTab,
                onSelect = { activeTab = it }
            )
            if (shownUids.isEmpty()) {
                Text(
                    text = if (activeTab == PostActivityTab.LIKES) "No likes yet." else "No views yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    shownUids.forEach { uid ->
                        val member = membersById[uid]
                        KithSurfaceCard(
                            onClick = if (member != null) { { onTapMember(member) } } else null,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                FriendAvatarBubble(
                                    iconKey = member?.avatarEmoji ?: "sparkle",
                                    photoB64 = member?.avatarPhotoB64,
                                    size = 38.dp,
                                    isFreeNow = member?.isFreeNow() == true
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member?.displayName ?: "Circle member",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val handle = member?.handle.orEmpty()
                                    if (handle.isNotBlank()) {
                                        Text(
                                            text = "@${handle.removePrefix("@")}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (activeTab == PostActivityTab.LIKES) {
                                    Icon(
                                        Icons.Rounded.Favorite,
                                        contentDescription = "Liked",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        Icons.Rounded.Visibility,
                                        contentDescription = "Viewed",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


