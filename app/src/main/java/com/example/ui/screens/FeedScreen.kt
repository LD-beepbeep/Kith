package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.ui.components.SpotifyTrackCard
import com.example.ui.components.StickerBadge
import com.example.ui.components.VideoPlayerDialog
import com.example.ui.components.VoiceClipPill
import com.example.ui.components.formatDurationMs
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.KithIcons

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

    val cardSpacing = if (cardDensity == CardDensity.COZY) 10.dp else 16.dp

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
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
                            FilterChip(
                                selected = selectedClubFilterId == null,
                                onClick = { onSelectClubFilter(null) },
                                label = { Text("All Circle") }
                            )
                        }
                        items(space.clubs, key = { it.id }) { club ->
                            FilterChip(
                                selected = selectedClubFilterId == club.id,
                                onClick = {
                                    onSelectClubFilter(if (selectedClubFilterId == club.id) null else club.id)
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = KithIcons.resolveIcon(club.emoji),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = { Text(club.name) }
                            )
                        }
                    }
                }
            }

            if (filteredPosts.isEmpty()) {
                item(key = "empty_feed") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Your Circle Roll Is Quiet",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Share a photo, video clip, favorite track, or an inside joke with ${space.circle.name}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    quotedPostForReply = null
                                    showComposer = true
                                }
                            ) {
                                Text("Share First Post")
                            }
                        }
                    }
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
        ModalBottomSheet(onDismissRequest = { shareTargetPost = null }) {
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
                        text = "Start a DM or Group Chat in the Chats tab first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    space.threads.forEach { thread ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSharePostToThread(thread, post)
                                    shareTargetPost = null
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                    subtitle = "$openBucket ideas to do together",
                    onClick = onOpenPlans
                )
            }
        }
    }
}

@Composable
private fun OverviewCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(176.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(18.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
    var showAllReactions by remember { mutableStateOf(false) }
    val reactionsMap = remember(post.reactionEntries, post.likedByUids) {
        val base = post.reactionsByKey().toMutableMap()
        if ("heart" !in base && post.likedByUids.isNotEmpty()) {
            base["heart"] = post.likedByUids
        }
        base
    }
    val padding = if (isCozy) 12.dp else 16.dp

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(padding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Author Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FriendAvatarBubble(
                    iconKey = author?.avatarEmoji ?: post.authorEmoji,
                    photoB64 = author?.avatarPhotoB64,
                    size = 40.dp,
                    highlightRing = !author?.nowSpinningTitle.isNullOrBlank()
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(text = post.authorName, style = MaterialTheme.typography.titleSmall)
                        post.clubName?.let { club ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = club,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = formatRelativeTime(post.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (post.authorId == currentUserId) {
                    IconButton(onClick = onTogglePin) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = if (isPinned) "Unpin post" else "Pin post to profile",
                            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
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
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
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
                            text = "Inside joke: ${post.insideJokeTag}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Quoted Post Block
            if (!post.quotedPostId.isNullOrBlank() && !post.quotedPostSnippet.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Rounded.FormatQuote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Responding to ${post.quotedPostAuthor ?: "Friend"}",
                                style = MaterialTheme.typography.labelSmall,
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

            // Media Preview (clean — NO compression metrics!)
            when (post.mediaTypeEnum()) {
                PostMediaType.PHOTO -> {
                    post.mediaPreviewB64?.let { b64 ->
                        Base64Photo(
                            base64 = b64,
                            contentDescription = post.caption.ifBlank { "Friend photo" },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isCozy) 200.dp else 245.dp)
                                .clip(MaterialTheme.shapes.medium)
                        )
                    }
                }

                PostMediaType.VIDEO -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCozy) 200.dp else 245.dp)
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
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxSize()
                            ) {}
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            modifier = Modifier
                                .size(54.dp)
                                .align(Alignment.Center)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play video",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        post.videoDurationMs?.takeIf { it > 0L }?.let { dur ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = formatDurationMs(dur),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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

            if (!post.locationLabel.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Place,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = post.locationLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            // Custom Reactions Strip
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val activeKeys = KithIcons.reactionOptions.filter { opt ->
                    showAllReactions || (reactionsMap[opt.key]?.isNotEmpty() == true) || opt.key == "heart"
                }
                activeKeys.forEach { reaction ->
                    val uids = reactionsMap[reaction.key].orEmpty()
                    val selected = currentUserId in uids
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleReaction(reaction.key) },
                        leadingIcon = {
                            Icon(
                                imageVector = reaction.icon,
                                contentDescription = reaction.label,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = { Text(if (uids.isNotEmpty()) "${uids.size}" else reaction.label) }
                    )
                }
                FilterChip(
                    selected = showAllReactions,
                    onClick = { showAllReactions = !showAllReactions },
                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = "More reactions", modifier = Modifier.size(15.dp)) },
                    label = { Text(if (showAllReactions) "Less" else "React") }
                )
            }

            // Action Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onOpenComments) {
                    Icon(Icons.AutoMirrored.Rounded.Comment, contentDescription = "Replies", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Replies (${post.commentCount})")
                }
                Row {
                    TextButton(onClick = onRespondWithPost) {
                        Icon(Icons.Rounded.FormatQuote, contentDescription = "Respond with post", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Respond")
                    }
                    IconButton(onClick = onShareToChat) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send to chat", modifier = Modifier.size(18.dp))
                    }
                }
            }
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
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (quotedPost != null) "Respond with a Post" else "Share with Friends",
                style = MaterialTheme.typography.headlineSmall
            )

            if (quotedPost != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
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
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val types = listOf(
                    PostMediaType.PHOTO to Icons.Rounded.PhotoCamera,
                    PostMediaType.VIDEO to Icons.Rounded.Videocam,
                    PostMediaType.MUSIC to Icons.Rounded.Album,
                    PostMediaType.NOTE to Icons.Rounded.EditNote
                )
                types.forEachIndexed { idx, (type, icon) ->
                    SegmentedButton(
                        selected = mediaType == type,
                        onClick = {
                            if (mediaType != type) {
                                onClearMedia()
                                onClearSpotify()
                            }
                            mediaType = type
                        },
                        shape = SegmentedButtonDefaults.itemShape(idx, types.size),
                        icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    ) {
                        Text(type.label)
                    }
                }
            }

            if (clubs.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedClub == null,
                            onClick = { selectedClub = null },
                            label = { Text("Whole Circle") }
                        )
                    }
                    items(clubs, key = { it.id }) { club ->
                        FilterChip(
                            selected = selectedClub?.id == club.id,
                            onClick = { selectedClub = club },
                            label = { Text(club.name) }
                        )
                    }
                }
            }

            if (mediaType == PostMediaType.PHOTO || mediaType == PostMediaType.VIDEO) {
                OutlinedButton(
                    onClick = {
                        if (mediaType == PostMediaType.PHOTO) {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        } else {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        }
                    },
                    enabled = !isCompressingMedia,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isCompressingMedia) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Preparing media…")
                    } else {
                        Icon(
                            if (mediaType == PostMediaType.PHOTO) Icons.Rounded.PhotoCamera else Icons.Rounded.Videocam,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            when {
                                compressedMedia != null -> "Change Selection"
                                mediaType == PostMediaType.PHOTO -> "Pick a Photo"
                                else -> "Pick a Video"
                            }
                        )
                    }
                }

                compressedMedia?.let { media ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                text = if (mediaType == PostMediaType.VIDEO) "Video clip ready to share" else "Photo ready to share",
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
                    OutlinedTextField(
                        value = spotifyUrl,
                        onValueChange = { spotifyUrl = it },
                        label = { Text("Spotify Track Link") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { onResolveSpotify(spotifyUrl) },
                        enabled = spotifyUrl.isNotBlank() && !isResolvingSpotify
                    ) {
                        Text(if (isResolvingSpotify) "…" else "Fetch")
                    }
                }
                OutlinedTextField(
                    value = trackTitle,
                    onValueChange = { trackTitle = it },
                    label = { Text("Track Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = trackArtist,
                    onValueChange = { trackArtist = it },
                    label = { Text("Artist") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                label = { Text("Caption or note") },
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_caption_input")
            )

            OutlinedTextField(
                value = insideJokeTag,
                onValueChange = { insideJokeTag = it },
                label = { Text("Inside Joke Tag (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Sticker Badge (optional)", style = MaterialTheme.typography.labelMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KithIcons.stickerOptions.forEach { sticker ->
                    val selected = selectedStickerKey == sticker.key
                    FilterChip(
                        selected = selected,
                        onClick = { selectedStickerKey = if (selected) null else sticker.key },
                        leadingIcon = { Icon(sticker.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(sticker.label) }
                    )
                }
            }

            OutlinedTextField(
                value = locationLabel,
                onValueChange = { locationLabel = it },
                label = { Text("Place / Neighborhood (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            val readyToPost = when (mediaType) {
                PostMediaType.PHOTO, PostMediaType.VIDEO -> compressedMedia != null || caption.isNotBlank()
                PostMediaType.MUSIC -> trackTitle.isNotBlank() || spotifyUrl.isNotBlank()
                PostMediaType.NOTE -> caption.isNotBlank()
            }

            Button(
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
                enabled = readyToPost && !isBusy && !isCompressingMedia,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("publish_post_button")
            ) {
                Text("Post to Circle")
            }

            Spacer(modifier = Modifier.height(16.dp))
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
                is UiState.Loading -> CircularProgressIndicator()
                is UiState.Error -> Text(commentsState.message, color = MaterialTheme.colorScheme.error)
                is UiState.Success -> {
                    if (commentsState.data.isEmpty()) {
                        Text(
                            text = "No replies yet. Drop a note, sticker, inside joke, or voice reaction.",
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
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        FriendAvatarBubble(iconKey = comment.authorEmoji, size = 32.dp)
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
                                                            style = MaterialTheme.typography.labelSmall,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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

            HorizontalDivider()

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = replyMode == PostCommentType.TEXT,
                    onClick = { replyMode = PostCommentType.TEXT },
                    label = { Text("Note") }
                )
                FilterChip(
                    selected = replyMode == PostCommentType.VOICE,
                    onClick = { replyMode = PostCommentType.VOICE },
                    leadingIcon = { Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Voice") }
                )
                FilterChip(
                    selected = replyMode == PostCommentType.STICKER,
                    onClick = { replyMode = PostCommentType.STICKER },
                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Sticker") }
                )
                FilterChip(
                    selected = replyMode == PostCommentType.JOKE,
                    onClick = { replyMode = PostCommentType.JOKE },
                    leadingIcon = { Icon(Icons.Rounded.TheaterComedy, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Inside Joke") }
                )
            }

            when (replyMode) {
                PostCommentType.VOICE -> {
                    Button(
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
                    ) {
                        Icon(
                            if (isRecordingVoice) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isRecordingVoice) "Stop & Send Voice Reaction" else "Record Voice Reaction")
                    }
                }

                PostCommentType.STICKER -> {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KithIcons.stickerOptions.forEach { sticker ->
                            FilterChip(
                                selected = selectedStickerKey == sticker.key,
                                onClick = { selectedStickerKey = sticker.key },
                                leadingIcon = { Icon(sticker.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(sticker.label) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = commentText,
                            onValueChange = { commentText = it },
                            label = { Text("Optional caption") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val key = selectedStickerKey ?: KithIcons.stickerOptions.first().key
                                onSubmit(commentText, PostCommentType.STICKER, key, null, null)
                                commentText = ""
                                selectedStickerKey = null
                            }
                        ) {
                            Text("Send")
                        }
                    }
                }

                PostCommentType.TEXT, PostCommentType.JOKE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = commentText,
                            onValueChange = { commentText = it },
                            label = {
                                Text(if (replyMode == PostCommentType.JOKE) "Drop inside joke…" else "Write a reply…")
                            },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (commentText.isNotBlank()) {
                                    onSubmit(commentText, replyMode, null, null, null)
                                    commentText = ""
                                }
                            },
                            enabled = commentText.isNotBlank()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send reply")
                        }
                    }
                }
            }
        }
    }
}
