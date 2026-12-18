package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Comment
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.CardDensity
import com.example.data.CompressedMediaResult
import com.example.data.RecordedVoiceClip
import com.example.data.SpotifyTrackMetadata
import com.example.data.model.ChatThread
import com.example.data.model.CircleMember
import com.example.data.model.Club
import com.example.data.model.FeedPost
import com.example.data.model.MomentItem
import com.example.data.model.MomentMediaType
import com.example.data.model.PostComment
import com.example.data.model.PostCommentType
import com.example.data.model.PostMediaType
import com.example.ui.CircleSpaceData
import com.example.ui.UiState
import com.example.ui.components.Base64Photo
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
import com.example.ui.components.KithTonalPill
import com.example.ui.components.SpotifyTrackCard
import com.example.ui.components.StickerBadge
import com.example.ui.components.VideoPlayerDialog
import com.example.ui.components.VoiceClipPill
import com.example.ui.components.formatDurationMs
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.KithIcons
import com.example.ui.theme.LocalKithReducedMotion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    space: CircleSpaceData,
    currentUserId: String,
    commentsState: UiState<List<PostComment>>,
    compressedMedia: CompressedMediaResult?,
    isCompressingMedia: Boolean,
    resolvedSpotify: SpotifyTrackMetadata?,
    isResolvingSpotify: Boolean,
    isRecordingVoice: Boolean,
    playingClipId: String?,
    isBusy: Boolean,
    showOverviewStrip: Boolean,
    cardDensity: CardDensity,
    selectedClubFilterId: String?,
    onSelectClubFilter: (String?) -> Unit,
    onPickPhoto: (Uri) -> Unit,
    onPickVideo: (Uri) -> Unit,
    onClearMedia: () -> Unit,
    onResolveSpotify: (String) -> Unit,
    onClearSpotify: () -> Unit,
    onStartVoiceRecord: () -> Unit,
    onStopVoiceRecord: ((RecordedVoiceClip) -> Unit) -> Unit,
    onTogglePlayAudio: (String, String) -> Unit,
    onPublishPost: (
        club: Club?,
        mediaType: PostMediaType,
        caption: String,
        trackTitle: String?,
        trackArtist: String?,
        spotifyUrl: String?,
        trackArtUrl: String?,
        locationLabel: String?,
        insideJokeTag: String?,
        stickerKey: String?,
        quotedPost: FeedPost?
    ) -> Unit,
    onPublishMoment: (
        type: MomentMediaType,
        caption: String,
        photoB64: String?,
        audioB64: String?,
        audioDurationMs: Long?,
        trackTitle: String?,
        trackArtist: String?,
        spotifyUrl: String?,
        locationLabel: String?
    ) -> Unit,
    onMarkMomentViewed: (MomentItem) -> Unit,
    onToggleMomentReaction: (MomentItem, String) -> Unit,
    onToggleReaction: (FeedPost, String) -> Unit,
    onTogglePinPost: (FeedPost) -> Unit,
    onSharePostToThread: (ChatThread, FeedPost) -> Unit,
    onOpenComments: (FeedPost) -> Unit,
    onCloseComments: () -> Unit,
    onSubmitComment: (
        post: FeedPost,
        text: String,
        commentType: PostCommentType,
        stickerKey: String?,
        audioB64: String?,
        audioDurationMs: Long?
    ) -> Unit,
    onOpenPlansTab: () -> Unit
) {
    var showComposer by remember { mutableStateOf(false) }
    var quotedPostForReply by remember { mutableStateOf<FeedPost?>(null) }
    var showMomentComposer by remember { mutableStateOf(false) }
    var activeMoment by remember { mutableStateOf<MomentItem?>(null) }
    var activeCommentsPost by remember { mutableStateOf<FeedPost?>(null) }
    var shareTargetPost by remember { mutableStateOf<FeedPost?>(null) }
    var playingVideoPost by remember { mutableStateOf<FeedPost?>(null) }

    val membersById = remember(space.members) { space.members.associateBy { it.userId } }
    val pinnedPostIds = remember(space.currentMember?.pinnedPostIds, space.userAccount.pinnedPostIds) {
        (space.currentMember?.pinnedPostIds ?: space.userAccount.pinnedPostIds).toSet()
    }

    val filteredPosts = remember(space.posts, selectedClubFilterId) {
        if (selectedClubFilterId == null) space.posts
        else space.posts.filter { it.clubId == selectedClubFilterId }
    }

    val cardSpacing = if (cardDensity == CardDensity.COZY) 12.dp else 18.dp

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(cardSpacing)
        ) {
            if (showOverviewStrip) {
                item(key = "overview_strip") {
                    CircleOverviewStrip(
                        space = space,
                        onOpenPlans = onOpenPlansTab
                    )
                }
            }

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

            if (space.clubs.isNotEmpty()) {
                item(key = "club_filter_row") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            KithTonalPill(
                                text = "All Circle",
                                selected = selectedClubFilterId == null,
                                onClick = { onSelectClubFilter(null) }
                            )
                        }
                        items(space.clubs, key = { it.id }) { club ->
                            KithTonalPill(
                                text = club.name,
                                selected = selectedClubFilterId == club.id,
                                icon = KithIcons.resolveIcon(club.emoji),
                                onClick = {
                                    onSelectClubFilter(if (selectedClubFilterId == club.id) null else club.id)
                                }
                            )
                        }
                    }
                }
            }

            if (filteredPosts.isEmpty()) {
                item(key = "empty_feed") {
                    KithEmptyState(
                        icon = Icons.Rounded.PhotoCamera,
                        title = "Your Circle Roll Is Quiet",
                        subtitle = "Share a photo, video clip, track, or note with ${space.circle.name}.",
                        actionLabel = "Share First Post",
                        onAction = {
                            quotedPostForReply = null
                            showComposer = true
                        }
                    )
                }
            } else {
                items(filteredPosts, key = { it.id }) { post ->
                    FeedPostCard(
                        post = post,
                        author = membersById[post.authorId],
                        currentUserId = currentUserId,
                        isPinned = post.id in pinnedPostIds,
                        isCozy = cardDensity == CardDensity.COZY,
                        onToggleReaction = { key -> onToggleReaction(post, key) },
                        onOpenComments = {
                            activeCommentsPost = post
                            onOpenComments(post)
                        },
                        onRespondWithPost = {
                            quotedPostForReply = post
                            showComposer = true
                        },
                        onShareToChat = { shareTargetPost = post },
                        onTogglePin = { onTogglePinPost(post) },
                        onPlayVideo = { playingVideoPost = post }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = {
                quotedPostForReply = null
                showComposer = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 16.dp)
                .testTag("compose_post_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Share post")
        }
    }

    if (showComposer) {
        PostComposerSheet(
            clubs = space.clubs,
            quotedPost = quotedPostForReply,
            compressedMedia = compressedMedia,
            isCompressingMedia = isCompressingMedia,
            resolvedSpotify = resolvedSpotify,
            isResolvingSpotify = isResolvingSpotify,
            isBusy = isBusy,
            onPickPhoto = onPickPhoto,
            onPickVideo = onPickVideo,
            onClearMedia = onClearMedia,
            onResolveSpotify = onResolveSpotify,
            onClearSpotify = onClearSpotify,
            onPublish = { club, type, caption, title, artist, url, art, loc, joke, sticker ->
                onPublishPost(club, type, caption, title, artist, url, art, loc, joke, sticker, quotedPostForReply)
                quotedPostForReply = null
                showComposer = false
            },
            onDismiss = {
                onClearMedia()
                onClearSpotify()
                quotedPostForReply = null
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
            onPickPhoto = onPickPhoto,
            onStartVoiceRecord = onStartVoiceRecord,
            onStopVoiceRecord = onStopVoiceRecord,
            onResolveSpotify = onResolveSpotify,
            onPublishMoment = onPublishMoment,
            onDismiss = {
                onClearMedia()
                onClearSpotify()
                showMomentComposer = false
            }
        )
    }

    activeMoment?.let { m ->
        val freshMoment = space.moments.firstOrNull { it.id == m.id } ?: m
        MomentViewerDialog(
            moment = freshMoment,
            author = membersById[freshMoment.authorId],
            currentUserId = currentUserId,
            playingClipId = playingClipId,
            onTogglePlayAudio = onTogglePlayAudio,
            onToggleReaction = { key -> onToggleMomentReaction(freshMoment, key) },
            onDismiss = { activeMoment = null }
        )
    }

    activeCommentsPost?.let { post ->
        val freshPost = space.posts.firstOrNull { it.id == post.id } ?: post
        CommentsBottomSheet(
            post = freshPost,
            commentsState = commentsState,
            isRecordingVoice = isRecordingVoice,
            playingClipId = playingClipId,
            onStartVoiceRecord = onStartVoiceRecord,
            onStopVoiceRecord = onStopVoiceRecord,
            onTogglePlayAudio = onTogglePlayAudio,
            onSubmit = { text, type, stickerKey, audioB64, audioMs ->
                onSubmitComment(freshPost, text, type, stickerKey, audioB64, audioMs)
            },
            onDismiss = {
                activeCommentsPost = null
                onCloseComments()
            }
        )
    }

    shareTargetPost?.let { post ->
        ModalBottomSheet(
            onDismissRequest = { shareTargetPost = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Send Post to a Chat", style = MaterialTheme.typography.headlineSmall)
                if (space.threads.isEmpty()) {
                    Text(
                        text = "Start a conversation in the Chats tab first.",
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
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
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
        post.localVideoPath?.let { path ->
            VideoPlayerDialog(
                videoPath = path,
                title = post.caption.ifBlank { "${post.authorName}'s Video" },
                onDismiss = { playingVideoPost = null }
            )
        }
    }
}

@Composable
private fun CircleOverviewStrip(
    space: CircleSpaceData,
    onOpenPlans: () -> Unit
) {
    val now = remember { System.currentTimeMillis() }
    val activePolls = space.polls.count { !it.isClosed(now) }
    val nextCountdown = space.countdowns.firstOrNull { it.targetDateEpochMs >= now - 86_400_000L }
    val openBucket = space.bucketList.count { !it.completed }

    if (activePolls == 0 && nextCountdown == null && openBucket == 0) return

    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (nextCountdown != null) {
            item(key = "overview_countdown") {
                OverviewCard(
                    icon = KithIcons.countdownIcon(nextCountdown.category),
                    title = "${nextCountdown.daysRemaining(now)}d left",
                    subtitle = nextCountdown.title,
                    onClick = onOpenPlans
                )
            }
        }
        if (activePolls > 0) {
            item(key = "overview_polls") {
                OverviewCard(
                    icon = Icons.Rounded.Poll,
                    title = "$activePolls open poll${if (activePolls == 1) "" else "s"}",
                    subtitle = space.polls.firstOrNull { !it.isClosed(now) }?.question ?: "Tap to vote",
                    onClick = onOpenPlans
                )
            }
        }
        if (openBucket > 0) {
            item(key = "overview_bucket") {
                OverviewCard(
                    icon = Icons.Rounded.Checklist,
                    title = "Bucket List",
                    subtitle = "$openBucket ideas to do",
                    onClick = onOpenPlans
                )
            }
        }
    }
}

@Composable
private fun OverviewCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    KithSurfaceCard(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier.width(184.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeedPostCard(
    post: FeedPost,
    author: CircleMember?,
    currentUserId: String,
    isPinned: Boolean,
    isCozy: Boolean,
    onToggleReaction: (String) -> Unit,
    onOpenComments: () -> Unit,
    onRespondWithPost: () -> Unit,
    onShareToChat: () -> Unit,
    onTogglePin: () -> Unit,
    onPlayVideo: () -> Unit
) {
    val reducedMotion = LocalKithReducedMotion.current
    var showReactionPicker by remember { mutableStateOf(false) }
    val reactionsMap = remember(post.reactionEntries, post.likedByUids) {
        val base = post.reactionsByKey().toMutableMap()
        if ("heart" !in base && post.likedByUids.isNotEmpty()) {
            base["heart"] = post.likedByUids
        }
        base
    }
    val pad = if (isCozy) 14.dp else 18.dp

    KithSurfaceCard(
        contentPadding = PaddingValues(pad),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Author Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FriendAvatarBubble(
                    iconKey = author?.avatarEmoji ?: post.authorEmoji,
                    photoB64 = author?.avatarPhotoB64,
                    size = 42.dp,
                    highlightRing = !author?.nowSpinningTitle.isNullOrBlank()
                )
                Spacer(modifier = Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = post.authorName,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        post.clubName?.let { club ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                            ) {
                                Text(
                                    text = club,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                )
                            }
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
                        if (!post.locationLabel.isNullOrBlank()) {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Icon(
                                imageVector = Icons.Rounded.Place,
                                contentDescription = null,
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
                }

                if (post.authorId == currentUserId) {
                    IconButton(onClick = onTogglePin) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = if (isPinned) "Unpin post" else "Pin post to profile",
                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Inside Joke Tag
            if (!post.insideJokeTag.isNullOrBlank()) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.TheaterComedy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = post.insideJokeTag,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Quoted Post Block
            if (!post.quotedPostId.isNullOrBlank() && !post.quotedPostSnippet.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Responding to ${post.quotedPostAuthor ?: "Friend"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = post.quotedPostSnippet,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Media Showcase
            when (post.mediaTypeEnum()) {
                PostMediaType.PHOTO -> {
                    post.mediaPreviewB64?.let { b64 ->
                        Base64Photo(
                            base64 = b64,
                            contentDescription = post.caption.ifBlank { "Friend photo" },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isCozy) 216.dp else 264.dp)
                                .clip(MaterialTheme.shapes.medium)
                        )
                    }
                }

                PostMediaType.VIDEO -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCozy) 216.dp else 264.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(onClick = onPlayVideo)
                    ) {
                        if (!post.mediaPreviewB64.isNullOrBlank()) {
                            Base64Photo(
                                base64 = post.mediaPreviewB64,
                                contentDescription = "Video thumbnail",
                                modifier = Modifier.fillMaxSize()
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
                            color = Color.Black.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .size(56.dp)
                                .align(Alignment.Center)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play video",
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        post.videoDurationMs?.takeIf { it > 0L }?.let { dur ->
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f),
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

                PostMediaType.MUSIC, PostMediaType.NOTE -> Unit
            }

            if (!post.trackTitle.isNullOrBlank()) {
                SpotifyTrackCard(
                    title = post.trackTitle,
                    artist = post.trackArtist.orEmpty(),
                    spotifyUrl = post.spotifyUrl,
                    artUrl = post.trackArtUrl
                )
            }

            if (post.caption.isNotBlank()) {
                Text(
                    text = post.caption,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (!post.stickerKey.isNullOrBlank()) {
                StickerBadge(stickerKey = post.stickerKey)
            }

            // Compact Reaction Summary Pills (only reactions that have counts, plus Love button)
            val populatedReactions = KithIcons.reactionOptions.filter {
                (reactionsMap[it.key]?.isNotEmpty() == true)
            }
            if (populatedReactions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    populatedReactions.forEach { reaction ->
                        val uids = reactionsMap[reaction.key].orEmpty()
                        val selected = currentUserId in uids
                        val bounce by animateFloatAsState(
                            targetValue = if (selected && !reducedMotion) 1.04f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "reaction_bounce"
                        )
                        KithTonalPill(
                            text = "${uids.size}",
                            selected = selected,
                            icon = reaction.icon,
                            onClick = { onToggleReaction(reaction.key) },
                            modifier = Modifier.graphicsLayer {
                                scaleX = bounce
                                scaleY = bounce
                            }
                        )
                    }
                }
            }

            // Expandable Reaction Picker Drawer
            AnimatedVisibility(visible = showReactionPicker) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FlowRow(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KithIcons.reactionOptions.forEach { reaction ->
                            val uids = reactionsMap[reaction.key].orEmpty()
                            val selected = currentUserId in uids
                            KithTonalPill(
                                text = reaction.label,
                                selected = selected,
                                icon = reaction.icon,
                                onClick = {
                                    onToggleReaction(reaction.key)
                                    showReactionPicker = false
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.6.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )

            // Clean Action Footer
            val heartUids = reactionsMap["heart"].orEmpty()
            val heartSelected = currentUserId in heartUids
            val heartOpt = KithIcons.resolveReaction("heart")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PostActionPill(
                        icon = heartOpt.icon,
                        label = if (heartUids.isNotEmpty()) "${heartUids.size}" else "Love",
                        active = heartSelected,
                        onClick = { onToggleReaction("heart") }
                    )
                    PostActionPill(
                        icon = Icons.AutoMirrored.Rounded.Comment,
                        label = if (post.commentCount > 0) "${post.commentCount}" else "Reply",
                        active = false,
                        onClick = onOpenComments
                    )
                    PostActionPill(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "React",
                        active = showReactionPicker,
                        onClick = { showReactionPicker = !showReactionPicker }
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onRespondWithPost) {
                        Icon(
                            Icons.Rounded.FormatQuote,
                            contentDescription = "Respond with post",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onShareToChat) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send to chat",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PostActionPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f) else Color.Transparent,
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PostComposerSheet(
    clubs: List<Club>,
    quotedPost: FeedPost?,
    compressedMedia: CompressedMediaResult?,
    isCompressingMedia: Boolean,
    resolvedSpotify: SpotifyTrackMetadata?,
    isResolvingSpotify: Boolean,
    isBusy: Boolean,
    onPickPhoto: (Uri) -> Unit,
    onPickVideo: (Uri) -> Unit,
    onClearMedia: () -> Unit,
    onResolveSpotify: (String) -> Unit,
    onClearSpotify: () -> Unit,
    onPublish: (
        club: Club?,
        mediaType: PostMediaType,
        caption: String,
        trackTitle: String?,
        trackArtist: String?,
        spotifyUrl: String?,
        trackArtUrl: String?,
        locationLabel: String?,
        insideJokeTag: String?,
        stickerKey: String?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var mediaType by remember {
        mutableStateOf(if (quotedPost != null) PostMediaType.NOTE else PostMediaType.PHOTO)
    }
    var selectedClub by remember { mutableStateOf<Club?>(null) }
    var caption by remember { mutableStateOf("") }
    var locationLabel by remember { mutableStateOf("") }
    var insideJokeTag by remember { mutableStateOf("") }
    var selectedStickerKey by remember { mutableStateOf<String?>(null) }
    var spotifyUrl by remember { mutableStateOf("") }
    var trackTitle by remember { mutableStateOf("") }
    var trackArtist by remember { mutableStateOf("") }
    var trackArtUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(resolvedSpotify) {
        if (resolvedSpotify != null) {
            trackTitle = resolvedSpotify.title
            trackArtist = resolvedSpotify.artist
            trackArtUrl = resolvedSpotify.thumbnailUrl
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickPhoto(uri)
    }
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickVideo(uri)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (quotedPost != null) "Respond with a Post" else "Share with Friends",
                style = MaterialTheme.typography.headlineSmall
            )

            if (quotedPost != null) {
                KithSurfaceCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Quoting ${quotedPost.authorName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = quotedPost.caption.ifBlank { quotedPost.trackTitle ?: quotedPost.mediaTypeEnum().label },
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            KithPillTabBar(
                options = listOf(
                    KithTabOption(PostMediaType.PHOTO, "Photo", Icons.Rounded.PhotoCamera),
                    KithTabOption(PostMediaType.VIDEO, "Video", Icons.Rounded.Videocam),
                    KithTabOption(PostMediaType.MUSIC, "Music", Icons.Rounded.Album),
                    KithTabOption(PostMediaType.NOTE, "Note", Icons.Rounded.EditNote)
                ),
                selected = mediaType,
                onSelect = { type ->
                    if (mediaType != type) {
                        onClearMedia()
                        onClearSpotify()
                    }
                    mediaType = type
                },
                scrollable = true
            )

            if (clubs.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        KithTonalPill(
                            text = "Whole Circle",
                            selected = selectedClub == null,
                            onClick = { selectedClub = null }
                        )
                    }
                    items(clubs, key = { it.id }) { club ->
                        KithTonalPill(
                            text = club.name,
                            selected = selectedClub?.id == club.id,
                            icon = KithIcons.resolveIcon(club.emoji),
                            onClick = { selectedClub = club }
                        )
                    }
                }
            }

            if (mediaType == PostMediaType.PHOTO || mediaType == PostMediaType.VIDEO) {
                KithSecondaryButton(
                    text = when {
                        isCompressingMedia -> "Preparing media…"
                        compressedMedia != null -> "Change Selection"
                        mediaType == PostMediaType.PHOTO -> "Pick a Photo"
                        else -> "Pick a Video"
                    },
                    icon = if (mediaType == PostMediaType.PHOTO) Icons.Rounded.PhotoCamera else Icons.Rounded.Videocam,
                    enabled = !isCompressingMedia,
                    onClick = {
                        if (mediaType == PostMediaType.PHOTO) {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        } else {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                compressedMedia?.let { media ->
                    KithSurfaceCard(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (media.previewBase64.isNotBlank()) {
                                Base64Photo(
                                    base64 = media.previewBase64,
                                    contentDescription = "Selected preview",
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(MaterialTheme.shapes.small)
                                )
                            }
                            Text(
                                text = if (mediaType == PostMediaType.VIDEO) "Video clip ready" else "Photo ready",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onClearMedia) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove")
                            }
                        }
                    }
                }
            }

            if (mediaType == PostMediaType.MUSIC) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KithTextField(
                        value = spotifyUrl,
                        onValueChange = { spotifyUrl = it },
                        label = "Spotify Track Link",
                        modifier = Modifier.weight(1f)
                    )
                    KithSecondaryButton(
                        text = if (isResolvingSpotify) "…" else "Fetch",
                        enabled = spotifyUrl.isNotBlank() && !isResolvingSpotify,
                        onClick = { onResolveSpotify(spotifyUrl) }
                    )
                }
                KithTextField(
                    value = trackTitle,
                    onValueChange = { trackTitle = it },
                    label = "Track Title",
                    modifier = Modifier.fillMaxWidth()
                )
                KithTextField(
                    value = trackArtist,
                    onValueChange = { trackArtist = it },
                    label = "Artist",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            KithTextField(
                value = caption,
                onValueChange = { caption = it },
                label = "Caption or note",
                singleLine = false,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_caption_input")
            )

            KithTextField(
                value = insideJokeTag,
                onValueChange = { insideJokeTag = it },
                label = "Inside Joke Tag (optional)",
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "Sticker Badge",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KithIcons.stickerOptions.forEach { sticker ->
                    val selected = selectedStickerKey == sticker.key
                    KithTonalPill(
                        text = sticker.label,
                        selected = selected,
                        icon = sticker.icon,
                        onClick = { selectedStickerKey = if (selected) null else sticker.key }
                    )
                }
            }

            KithTextField(
                value = locationLabel,
                onValueChange = { locationLabel = it },
                label = "Place or neighborhood (optional)",
                leadingIcon = Icons.Rounded.Place,
                modifier = Modifier.fillMaxWidth()
            )

            val readyToPost = when (mediaType) {
                PostMediaType.PHOTO, PostMediaType.VIDEO -> compressedMedia != null || caption.isNotBlank()
                PostMediaType.MUSIC -> trackTitle.isNotBlank() || spotifyUrl.isNotBlank()
                PostMediaType.NOTE -> caption.isNotBlank()
            }

            KithPrimaryButton(
                text = "Post to Circle",
                isLoading = isBusy,
                enabled = readyToPost && !isBusy && !isCompressingMedia,
                onClick = {
                    onPublish(
                        selectedClub,
                        mediaType,
                        caption,
                        trackTitle.ifBlank { null },
                        trackArtist.ifBlank { null },
                        spotifyUrl.ifBlank { null },
                        trackArtUrl,
                        locationLabel.ifBlank { null },
                        insideJokeTag.ifBlank { null },
                        selectedStickerKey
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("publish_post_button")
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CommentsBottomSheet(
    post: FeedPost,
    commentsState: UiState<List<PostComment>>,
    isRecordingVoice: Boolean,
    playingClipId: String?,
    onStartVoiceRecord: () -> Unit,
    onStopVoiceRecord: ((RecordedVoiceClip) -> Unit) -> Unit,
    onTogglePlayAudio: (String, String) -> Unit,
    onSubmit: (
        text: String,
        commentType: PostCommentType,
        stickerKey: String?,
        audioB64: String?,
        audioDurationMs: Long?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var replyMode by remember { mutableStateOf(PostCommentType.TEXT) }
    var commentText by remember { mutableStateOf("") }
    var selectedStickerKey by remember { mutableStateOf<String?>(null) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartVoiceRecord()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Replies to ${post.authorName}", style = MaterialTheme.typography.headlineSmall)

            when (commentsState) {
                is UiState.Loading -> KithLoadingState(message = "Loading replies…")
                is UiState.Error -> KithErrorBanner(message = commentsState.message)
                is UiState.Success -> {
                    if (commentsState.data.isEmpty()) {
                        Text(
                            text = "No replies yet. Drop a note, sticker, or voice reaction.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            commentsState.data.forEach { comment ->
                                KithSurfaceCard(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    contentPadding = PaddingValues(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        FriendAvatarBubble(iconKey = comment.authorEmoji, size = 34.dp)
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(comment.authorName, style = MaterialTheme.typography.labelLarge)
                                                if (comment.typeEnum() == PostCommentType.JOKE) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = MaterialTheme.colorScheme.primaryContainer
                                                    ) {
                                                        Text(
                                                            text = "Inside joke",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            if (!comment.audioB64.isNullOrBlank()) {
                                                VoiceClipPill(
                                                    clipId = "comment_${comment.id}",
                                                    audioB64 = comment.audioB64,
                                                    durationMs = comment.audioDurationMs ?: 0L,
                                                    isPlaying = playingClipId == "comment_${comment.id}",
                                                    onTogglePlay = onTogglePlayAudio
                                                )
                                            } else if (!comment.stickerKey.isNullOrBlank()) {
                                                StickerBadge(stickerKey = comment.stickerKey)
                                                if (comment.text.isNotBlank()) {
                                                    Text(comment.text, style = MaterialTheme.typography.bodySmall)
                                                }
                                            } else {
                                                Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.6.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )

            KithPillTabBar(
                options = listOf(
                    KithTabOption(PostCommentType.TEXT, "Note"),
                    KithTabOption(PostCommentType.VOICE, "Voice", Icons.Rounded.Mic),
                    KithTabOption(PostCommentType.STICKER, "Sticker", Icons.Rounded.AutoAwesome),
                    KithTabOption(PostCommentType.JOKE, "Joke", Icons.Rounded.TheaterComedy)
                ),
                selected = replyMode,
                onSelect = { replyMode = it },
                scrollable = true
            )

            when (replyMode) {
                PostCommentType.VOICE -> {
                    KithPrimaryButton(
                        text = if (isRecordingVoice) "Stop & Send Voice" else "Record Voice Reaction",
                        icon = if (isRecordingVoice) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        onClick = {
                            if (isRecordingVoice) {
                                onStopVoiceRecord { clip ->
                                    onSubmit(
                                        "Voice reaction",
                                        PostCommentType.VOICE,
                                        null,
                                        clip.base64,
                                        clip.durationMs
                                    )
                                }
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) onStartVoiceRecord()
                                else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                PostCommentType.STICKER -> {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KithIcons.stickerOptions.forEach { sticker ->
                            KithTonalPill(
                                text = sticker.label,
                                selected = selectedStickerKey == sticker.key,
                                icon = sticker.icon,
                                onClick = { selectedStickerKey = sticker.key }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KithTextField(
                            value = commentText,
                            onValueChange = { commentText = it },
                            label = "Optional caption",
                            modifier = Modifier.weight(1f)
                        )
                        KithPrimaryButton(
                            text = "Send",
                            onClick = {
                                val key = selectedStickerKey ?: KithIcons.stickerOptions.first().key
                                onSubmit(commentText, PostCommentType.STICKER, key, null, null)
                                commentText = ""
                                selectedStickerKey = null
                            }
                        )
                    }
                }

                PostCommentType.TEXT, PostCommentType.JOKE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KithTextField(
                            value = commentText,
                            onValueChange = { commentText = it },
                            label = if (replyMode == PostCommentType.JOKE) "Drop inside joke…" else "Write a reply…",
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (commentText.isNotBlank()) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            IconButton(
                                onClick = {
                                    if (commentText.isNotBlank()) {
                                        onSubmit(commentText, replyMode, null, null, null)
                                        commentText = ""
                                    }
                                },
                                enabled = commentText.isNotBlank()
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send reply",
                                    tint = if (commentText.isNotBlank()) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
