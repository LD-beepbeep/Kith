package com.example.ui.screens

import com.example.ui.components.KithSheetDragHandle
import com.example.ui.components.rememberKithLockedSheetState

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import com.example.ui.components.rememberKithHaptics
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.CompressedMediaResult
import com.example.data.DraftsPreferences
import com.example.data.MediaCompressor
import com.example.data.MediaDownloadHelper
import com.example.data.MomentDraft
import com.example.data.MusicPreviewPlayer
import com.example.data.RecordedVoiceClip
import com.example.data.SpotifyTrackMetadata
import com.example.data.model.CircleMember
import com.example.data.model.MomentItem
import com.example.data.model.MomentMediaType
import com.example.ui.components.Base64Photo
import com.example.ui.components.CropAspectPreset
import com.example.ui.components.FriendAvatarBubble
import com.example.ui.components.KithPillTabBar
import com.example.ui.components.KithPrimaryButton
import com.example.ui.components.KithSecondaryButton
import com.example.ui.components.KithTabOption
import com.example.ui.components.KithTextField
import com.example.ui.components.KithInAppNoticeOverlay
import com.example.ui.components.KithNoticeBus
import com.example.ui.components.KithTonalPill
import com.example.ui.components.LocationSearchField
import com.example.ui.components.MentionAutocompleteRow
import com.example.ui.components.PhotoCropDialog
import com.example.ui.components.PhotoEditParams
import com.example.ui.components.PhotoFilterEditor
import com.example.ui.components.PhotoFilterPreset
import com.example.ui.components.SpotifyTrackCard
import com.example.ui.components.VoiceClipPill
import com.example.ui.components.bakePhotoEditsToBase64
import com.example.ui.components.formatDurationMs
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.KithIcons
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

private data class GroupedUserStories(
    val authorId: String,
    val authorName: String,
    val authorEmoji: String,
    val stories: List<MomentItem>,
    val hasUnviewed: Boolean
)

@Composable
fun MomentsStrip(
    moments: List<MomentItem>,
    membersById: Map<String, CircleMember>,
    currentUserId: String,
    onAddMoment: () -> Unit,
    onOpenMoment: (MomentItem) -> Unit
) {
    val groupedUsers = remember(moments, currentUserId) {
        val now = System.currentTimeMillis()
        val active = moments.filter { it.isActive(now) }
        active
            .groupBy { it.authorId }
            .entries
            .map { (authorId, userMoments) ->
                val sorted = userMoments.sortedBy { it.createdAt?.toDate()?.time ?: 0L }
                val latest = sorted.last()
                val hasUnviewed = sorted.any { currentUserId !in it.viewedByUids }
                GroupedUserStories(
                    authorId = authorId,
                    authorName = latest.authorName,
                    authorEmoji = latest.authorEmoji,
                    stories = sorted,
                    hasUnviewed = hasUnviewed
                )
            }
            .sortedWith(
                compareByDescending<GroupedUserStories> { it.authorId == currentUserId }
                    .thenByDescending { it.hasUnviewed }
                    .thenByDescending { it.stories.lastOrNull()?.createdAt?.toDate()?.time ?: 0L }
            )
    }

    LazyRow(
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "add_moment") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(68.dp)
                    .clickable(onClick = onAddMoment)
                    .testTag("add_moment_button")
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                    modifier = Modifier.size(62.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Share a story",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Share",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        items(groupedUsers, key = { it.authorId }) { group ->
            val author = membersById[group.authorId]
            val firstToOpen = remember(group.stories, currentUserId) {
                group.stories.firstOrNull { currentUserId !in it.viewedByUids } ?: group.stories.first()
            }
            val ringColor = if (group.hasUnviewed) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(68.dp)
                    .clickable { onOpenMoment(firstToOpen) }
                    .testTag("story_user_${group.authorId}")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .border(
                                width = if (group.hasUnviewed) 2.4.dp else 1.4.dp,
                                color = ringColor,
                                shape = CircleShape
                            )
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        FriendAvatarBubble(
                            iconKey = author?.avatarEmoji ?: group.authorEmoji,
                            photoB64 = author?.avatarPhotoB64,
                            size = 58.dp,
                            highlightRing = false,
                            isFreeNow = author?.isFreeNow() == true,
                            containerColor = if (group.hasUnviewed) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            }
                        )
                    }
                    if (group.stories.size > 1) {
                        Surface(
                            shape = CircleShape,
                            color = if (group.hasUnviewed) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHighest,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.background),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = (-1).dp, y = (-1).dp)
                        ) {
                            Text(
                                text = "${group.stories.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (group.hasUnviewed) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (group.authorId == currentUserId) "You" else group.authorName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (group.hasUnviewed) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (group.hasUnviewed) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MomentViewerDialog(
    moment: MomentItem,
    stories: List<MomentItem> = listOf(moment),
    author: CircleMember?,
    currentUserId: String,
    canManage: Boolean,
    playingClipId: String?,
    onTogglePlayAudio: (String, String) -> Unit,
    onMarkViewed: (MomentItem) -> Unit = {},
    onToggleReaction: (MomentItem, String) -> Unit,
    onEditCaption: (MomentItem, String) -> Unit,
    onDelete: (MomentItem) -> Unit,
    onAddToHighlight: ((MomentItem) -> Unit)? = null,
    onTapAuthor: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberKithHaptics()
    val previewState by MusicPreviewPlayer.state.collectAsStateWithLifecycle()

    val orderedStories = remember(stories, moment) {
        val base = if (stories.isNotEmpty()) stories else listOf(moment)
        base.sortedBy { it.createdAt?.toDate()?.time ?: 0L }
    }
    var currentIndex by remember(moment.id) {
        val start = orderedStories.indexOfFirst { it.id == moment.id }.coerceAtLeast(0)
        mutableIntStateOf(start)
    }
    val safeIndex = currentIndex.coerceIn(0, (orderedStories.size - 1).coerceAtLeast(0))
    val active = orderedStories[safeIndex]

    var showEditDialog by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var editedCaption by remember(active.id, active.caption) { mutableStateOf(active.caption) }
    val trackKey = remember(active.id, active.trackTitle) { "moment_track_${active.id}" }

    // Mark viewed & auto-play preview whenever stepping onto a story
    LaunchedEffect(active.id, active.trackTitle, active.trackArtist) {
        onMarkViewed(active)
        if (!active.trackTitle.isNullOrBlank()) {
            MusicPreviewPlayer.toggleTrackPreview(
                trackKey = trackKey,
                title = active.trackTitle,
                artist = active.trackArtist.orEmpty(),
                trackId = active.trackId
            )
        } else if (MusicPreviewPlayer.state.value.activeKey?.startsWith("moment_track_") == true) {
            MusicPreviewPlayer.stop()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            if (MusicPreviewPlayer.state.value.activeKey?.startsWith("moment_track_") == true) {
                MusicPreviewPlayer.stop()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0E0E10))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Full-bleed vertical story frame with Instagram tap-left / tap-right navigation
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF23211E), Color(0xFF151417))
                            )
                        )
                        .pointerInput(orderedStories.size, safeIndex) {
                            detectTapGestures { offset ->
                                if (offset.x < size.width * 0.35f) {
                                    if (safeIndex > 0) {
                                        haptics.tap()
                                        currentIndex = safeIndex - 1
                                    }
                                } else {
                                    haptics.tap()
                                    if (safeIndex < orderedStories.lastIndex) {
                                        currentIndex = safeIndex + 1
                                    } else {
                                        onDismiss()
                                    }
                                }
                            }
                        }
                        .pointerInput(orderedStories.size, safeIndex) {
                            var dragX = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { dragX = 0f },
                                onHorizontalDrag = { _, amount -> dragX += amount },
                                onDragEnd = {
                                    if (dragX < -72f) {
                                        haptics.tap()
                                        if (safeIndex < orderedStories.lastIndex) {
                                            currentIndex = safeIndex + 1
                                        } else {
                                            onDismiss()
                                        }
                                    } else if (dragX > 72f && safeIndex > 0) {
                                        haptics.tap()
                                        currentIndex = safeIndex - 1
                                    }
                                    dragX = 0f
                                },
                                onDragCancel = { dragX = 0f }
                            )
                        }
                ) {
                    val density = LocalDensity.current
                    val canvasW = with(density) { maxWidth.toPx() }
                    val canvasH = with(density) { maxHeight.toPx() }

                    // Media layer (Video, Photo, or Voice) with saved crop/zoom framing
                    val viewerZoom = active.mediaZoom.coerceIn(1f, 3f)
                    val viewerPanX = active.mediaPanX.coerceIn(-1f, 1f)
                    val viewerPanY = active.mediaPanY.coerceIn(-1f, 1f)
                    val mediaFrameModifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = viewerZoom
                            scaleY = viewerZoom
                            translationX = viewerPanX * size.width * 0.5f
                            translationY = viewerPanY * size.height * 0.5f
                        }

                    if (active.mediaTypeEnum() == MomentMediaType.VIDEO && !active.videoUrl.isNullOrBlank()) {
                        var buffering by remember(active.videoUrl) { mutableStateOf(true) }
                        if (!active.mediaPreviewB64.isNullOrBlank()) {
                            Base64Photo(
                                base64 = active.mediaPreviewB64,
                                contentDescription = active.caption,
                                contentScale = ContentScale.Crop,
                                modifier = mediaFrameModifier
                            )
                        }
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    setOnPreparedListener { mp ->
                                        buffering = false
                                        mp.isLooping = true
                                        start()
                                    }
                                    setOnErrorListener { _, _, _ ->
                                        buffering = false
                                        true
                                    }
                                }
                            },
                            update = { vv ->
                                val target = Uri.parse(active.videoUrl)
                                if (vv.tag != active.videoUrl) {
                                    vv.tag = active.videoUrl
                                    vv.setVideoURI(target)
                                }
                            },
                            modifier = mediaFrameModifier
                        )
                        if (buffering) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    } else if (!active.mediaPreviewB64.isNullOrBlank()) {
                        Base64Photo(
                            base64 = active.mediaPreviewB64,
                            contentDescription = active.caption,
                            contentScale = ContentScale.Crop,
                            modifier = mediaFrameModifier
                        )
                        if (active.mediaTypeEnum() == MomentMediaType.VIDEO && active.videoUrl.isNullOrBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.6f),
                                modifier = Modifier.align(Alignment.Center)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Video is almost ready…",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    } else if (!active.audioB64.isNullOrBlank()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            VoiceClipPill(
                                clipId = "moment_${active.id}",
                                audioB64 = active.audioB64,
                                durationMs = active.audioDurationMs ?: 0L,
                                isPlaying = playingClipId == "moment_${active.id}",
                                onTogglePlay = onTogglePlayAudio
                            )
                        }
                    }

                    // Subtle top and bottom scrims
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
                                )
                            )
                    )
                    if (active.caption.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                                    )
                                )
                        )
                    }

                    // Draggable & zoomable text sticker rendered at saved normalized position & scale
                    if (!active.overlayText.isNullOrBlank()) {
                        var stickerSize by remember(active.id) { mutableStateOf(IntSize.Zero) }
                        val xPx = (active.overlayX.coerceIn(0.08f, 0.92f) * canvasW - stickerSize.width / 2f)
                            .coerceIn(16f, (canvasW - stickerSize.width - 16f).coerceAtLeast(16f))
                        val yPx = (active.overlayY.coerceIn(0.14f, 0.86f) * canvasH - stickerSize.height / 2f)
                            .coerceIn(92f, (canvasH - stickerSize.height - 80f).coerceAtLeast(92f))
                        val safeScale = active.overlayScale.coerceIn(0.55f, 2.2f)
                        StoryTextStickerPill(
                            text = active.overlayText,
                            modifier = Modifier
                                .onSizeChanged { stickerSize = it }
                                .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                                .graphicsLayer {
                                    scaleX = safeScale
                                    scaleY = safeScale
                                }
                        )
                    }

                    // Draggable & zoomable location sticker rendered at saved normalized position & scale
                    if (!active.locationLabel.isNullOrBlank()) {
                        var locSize by remember(active.id) { mutableStateOf(IntSize.Zero) }
                        val lxPx = (active.locationX.coerceIn(0.1f, 0.9f) * canvasW - locSize.width / 2f)
                            .coerceIn(16f, (canvasW - locSize.width - 16f).coerceAtLeast(16f))
                        val lyPx = (active.locationY.coerceIn(0.14f, 0.88f) * canvasH - locSize.height / 2f)
                            .coerceIn(90f, (canvasH - locSize.height - 64f).coerceAtLeast(90f))
                        val safeLocScale = active.locationScale.coerceIn(0.55f, 2.2f)
                        StoryLocationStickerPill(
                            label = active.locationLabel,
                            modifier = Modifier
                                .onSizeChanged { locSize = it }
                                .offset { IntOffset(lxPx.roundToInt(), lyPx.roundToInt()) }
                                .graphicsLayer {
                                    scaleX = safeLocScale
                                    scaleY = safeLocScale
                                }
                        )
                    }

                    // Music sticker rendered at saved normalized position & scale with live preview play/pause
                    if (!active.trackTitle.isNullOrBlank()) {
                        var musicSize by remember(active.id) { mutableStateOf(IntSize.Zero) }
                        val mxPx = (active.musicX.coerceIn(0.1f, 0.9f) * canvasW - musicSize.width / 2f)
                            .coerceIn(16f, (canvasW - musicSize.width - 16f).coerceAtLeast(16f))
                        val myPx = (active.musicY.coerceIn(0.16f, 0.90f) * canvasH - musicSize.height / 2f)
                            .coerceIn(96f, (canvasH - musicSize.height - 64f).coerceAtLeast(96f))
                        val safeMusicScale = active.musicScale.coerceIn(0.55f, 2.2f)
                        val isPlaying = previewState.activeKey == trackKey && previewState.isPlaying
                        val isBuffering = previewState.activeKey == trackKey && previewState.isBuffering
                        StoryMusicStickerPill(
                            title = active.trackTitle,
                            artist = active.trackArtist.orEmpty(),
                            artUrl = active.trackArtUrl,
                            isPlaying = isPlaying,
                            isBuffering = isBuffering,
                            onTogglePlay = {
                                MusicPreviewPlayer.toggleTrackPreview(
                                    trackKey = trackKey,
                                    title = active.trackTitle,
                                    artist = active.trackArtist.orEmpty(),
                                    trackId = active.trackId
                                )
                            },
                            modifier = Modifier
                                .onSizeChanged { musicSize = it }
                                .offset { IntOffset(mxPx.roundToInt(), myPx.roundToInt()) }
                                .graphicsLayer {
                                    scaleX = safeMusicScale
                                    scaleY = safeMusicScale
                                }
                        )
                    }

                    // Segmented story progress bars + header overlay
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (orderedStories.size > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                orderedStories.forEachIndexed { idx, _ ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(3.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (idx <= safeIndex) Color.White
                                                else Color.White.copy(alpha = 0.34f)
                                            )
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(onClick = onTapAuthor)
                            ) {
                                FriendAvatarBubble(
                                    iconKey = author?.avatarEmoji ?: active.authorEmoji,
                                    photoB64 = author?.avatarPhotoB64,
                                    size = 38.dp,
                                    isFreeNow = author?.isFreeNow() == true
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = active.authorName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatRelativeTime(active.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.8f),
                                        maxLines = 1
                                    )
                                }
                            }

                            if (!active.mediaPreviewB64.isNullOrBlank() || canManage || (onAddToHighlight != null && active.authorId == currentUserId)) {
                                Box {
                                    IconButton(
                                        onClick = { showMenu = true },
                                        modifier = Modifier
                                            .background(Color.Black.copy(alpha = 0.35f), CircleShape)
                                    ) {
                                        Icon(
                                            Icons.Rounded.MoreVert,
                                            contentDescription = "Story options",
                                            tint = Color.White
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showMenu,
                                        onDismissRequest = { showMenu = false }
                                    ) {
                                        if (!active.videoUrl.isNullOrBlank()) {
                                            DropdownMenuItem(
                                                text = { Text("Save video") },
                                                leadingIcon = { Icon(Icons.Rounded.Download, null) },
                                                onClick = {
                                                    showMenu = false
                                                    scope.launch {
                                                        MediaDownloadHelper.saveVideo(
                                                            context = context,
                                                            videoUrl = active.videoUrl,
                                                            localVideoPath = null,
                                                            filePrefix = "Kith_Story"
                                                        ).onSuccess {
                                                            KithNoticeBus.success("Saved to Movies/Kith")
                                                        }.onFailure { err ->
                                                            KithNoticeBus.error(err.localizedMessage ?: "Could not save video.")
                                                        }
                                                    }
                                                }
                                            )
                                        } else if (!active.mediaPreviewB64.isNullOrBlank()) {
                                            DropdownMenuItem(
                                                text = { Text("Save to gallery") },
                                                leadingIcon = { Icon(Icons.Rounded.Download, null) },
                                                onClick = {
                                                    showMenu = false
                                                    scope.launch {
                                                        MediaDownloadHelper.savePhoto(context, active.mediaPreviewB64, "Kith_Story")
                                                            .onSuccess {
                                                                KithNoticeBus.success("Saved to Pictures/Kith")
                                                            }
                                                            .onFailure { err ->
                                                                KithNoticeBus.error(err.localizedMessage ?: "Could not save story.")
                                                            }
                                                    }
                                                }
                                            )
                                        }
                                        if (onAddToHighlight != null && active.authorId == currentUserId) {
                                            DropdownMenuItem(
                                                text = { Text("Add to highlight") },
                                                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null) },
                                                onClick = {
                                                    showMenu = false
                                                    haptics.tap()
                                                    onAddToHighlight(active)
                                                }
                                            )
                                        }
                                        if (canManage) {
                                            DropdownMenuItem(
                                                text = { Text("Edit caption") },
                                                leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                                onClick = {
                                                    showMenu = false
                                                    showEditDialog = true
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Delete story") },
                                                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) },
                                                onClick = {
                                                    showMenu = false
                                                    onDelete(active)
                                                    if (orderedStories.size <= 1) onDismiss()
                                                    else if (safeIndex >= orderedStories.lastIndex) currentIndex = (safeIndex - 1).coerceAtLeast(0)
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .background(Color.Black.copy(alpha = 0.35f), CircleShape)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Close story",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    if (active.caption.isNotBlank()) {
                        Text(
                            text = active.caption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp)
                        )
                    }
                }

                // Compact single-row horizontal reaction strip + seen count
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(KithIcons.reactionOptions, key = { it.key }) { reaction ->
                            val entry = "${reaction.key}|$currentUserId"
                            val reacted = entry in active.reactionEntries
                            val count = active.reactionEntries.count { it.startsWith("${reaction.key}|") }
                            KithTonalPill(
                                text = if (count > 0) "${reaction.label} $count" else reaction.label,
                                selected = reacted,
                                icon = reaction.icon,
                                containerColor = if (reacted) MaterialTheme.colorScheme.primary
                                else Color.White.copy(alpha = 0.14f),
                                contentColor = Color.White,
                                onClick = { onToggleReaction(active, reaction.key) }
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Visibility,
                                contentDescription = "Seen by ${active.viewedByUids.size}",
                                modifier = Modifier.size(14.dp),
                                tint = Color.White.copy(alpha = 0.78f)
                            )
                            Text(
                                text = "${active.viewedByUids.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
            KithInAppNoticeOverlay(modifier = Modifier.align(Alignment.TopCenter))
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit story caption") },
            text = {
                KithTextField(
                    value = editedCaption,
                    onValueChange = { editedCaption = it },
                    label = "Caption",
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEditCaption(active, editedCaption.trim())
                        showEditDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun StoryTextStickerPill(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Black.copy(alpha = 0.62f),
        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
        )
    }
}

@Composable
internal fun StoryLocationStickerPill(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.66f),
        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.26f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Place,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun StoryMusicStickerPill(
    title: String,
    artist: String,
    artUrl: String?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onTogglePlay,
        shape = RoundedCornerShape(18.dp),
        color = Color.Black.copy(alpha = 0.68f),
        border = BorderStroke(
            0.9.dp,
            if (isPlaying) MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
            else Color.White.copy(alpha = 0.24f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(start = 7.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!artUrl.isNullOrBlank()) {
                AsyncImage(
                    model = artUrl,
                    contentDescription = "$title cover",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Album,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.width(126.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (artist.isNotBlank()) {
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (isBuffering) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause preview" else "Play preview",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun StoryToolbarButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceContainerLow
    val fg = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurface
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(
            0.8.dp,
            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.height(58.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private enum class StoryToolPanel { NONE, FILTER, TEXT, MUSIC, LOCATION }
private enum class StoryStickerKind(val label: String) {
    LOCATION("Location size"),
    TEXT("Text size"),
    MUSIC("Music size")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateMomentSheet(
    compressedMedia: CompressedMediaResult?,
    resolvedSpotify: SpotifyTrackMetadata?,
    isResolvingSpotify: Boolean,
    isRecordingVoice: Boolean,
    isBusy: Boolean,
    members: List<CircleMember> = emptyList(),
    currentUserId: String = "",
    defaultPhotoFilter: String = PhotoFilterPreset.ORIGINAL.key,
    onPickPhoto: (Uri) -> Unit,
    onStartVoiceRecord: () -> Unit,
    onStopVoiceRecord: ((RecordedVoiceClip) -> Unit) -> Unit,
    onResolveSpotify: (String) -> Unit,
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
        locationScale: Float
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
        locationScale: Float
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val previewState by MusicPreviewPlayer.state.collectAsStateWithLifecycle()
    var savedDrafts by remember { mutableStateOf(DraftsPreferences.loadMomentDrafts(context)) }
    var activeDraftId by remember { mutableStateOf<String?>(null) }
    var activeDraftMediaPath by remember { mutableStateOf<String?>(null) }
    var showDraftsList by remember { mutableStateOf(false) }

    var type by remember { mutableStateOf(MomentMediaType.PHOTO) }
    var caption by remember { mutableStateOf("") }
    var overlayText by remember { mutableStateOf("") }
    var overlayX by remember { mutableFloatStateOf(0.5f) }
    var overlayY by remember { mutableFloatStateOf(0.42f) }
    var overlayScale by remember { mutableFloatStateOf(1f) }
    var locationLabel by remember { mutableStateOf("") }
    var locationX by remember { mutableFloatStateOf(0.5f) }
    var locationY by remember { mutableFloatStateOf(0.22f) }
    var locationScale by remember { mutableFloatStateOf(1f) }
    var musicX by remember { mutableFloatStateOf(0.5f) }
    var musicY by remember { mutableFloatStateOf(0.84f) }
    var musicScale by remember { mutableFloatStateOf(1f) }
    var selectedSticker by remember { mutableStateOf<StoryStickerKind?>(null) }
    var mediaZoom by remember { mutableFloatStateOf(1f) }
    var mediaPanX by remember { mutableFloatStateOf(0f) }
    var mediaPanY by remember { mutableFloatStateOf(0f) }
    var spotifyUrl by remember { mutableStateOf("") }
    var trackTitle by remember { mutableStateOf("") }
    var trackArtist by remember { mutableStateOf("") }
    var trackArtUrl by remember { mutableStateOf<String?>(null) }
    var recordedClip by remember { mutableStateOf<RecordedVoiceClip?>(null) }

    // Photo & crop tracking so "Crop" can always re-open on the last picked source
    var rawPhotoSourceUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    // Video story state
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraVideoUri by remember { mutableStateOf<Uri?>(null) }
    var videoDurationMs by remember { mutableStateOf(0L) }
    var videoDurationError by remember { mutableStateOf<String?>(null) }

    var activeTool by remember { mutableStateOf(StoryToolPanel.NONE) }
    var showMediaMenu by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    var photoEdits by remember(defaultPhotoFilter) {
        mutableStateOf(PhotoEditParams(preset = PhotoFilterPreset.fromKey(defaultPhotoFilter)))
    }

    val draftTrackKey = "story_studio_preview"
    DisposableEffect(Unit) {
        onDispose {
            if (MusicPreviewPlayer.state.value.activeKey == draftTrackKey) {
                MusicPreviewPlayer.stop()
            }
        }
    }

    LaunchedEffect(selectedVideoUri) {
        val uri = selectedVideoUri
        if (uri == null) {
            videoDurationMs = 0L
            videoDurationError = null
        } else {
            val dur = MediaCompressor.readVideoDurationMs(context, uri)
            videoDurationMs = dur
            videoDurationError = if (dur > MediaCompressor.MAX_VIDEO_DURATION_MS) {
                "Videos for stories can be up to 60 seconds (selected: ${formatDurationMs(dur)})."
            } else null
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            rawPhotoSourceUri = uri
            pendingCropUri = uri
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedVideoUri = uri
        }
    }

    val cameraPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraUri != null) {
            rawPhotoSourceUri = pendingCameraUri
            pendingCropUri = pendingCameraUri
        }
        pendingCameraUri = null
    }

    val cameraVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success ->
        if (success && pendingCameraVideoUri != null) {
            selectedVideoUri = pendingCameraVideoUri
        }
        pendingCameraVideoUri = null
    }

    val launchCameraPhoto: () -> Unit = {
        val uri = createMomentCameraUri(context, "jpg")
        if (uri != null) {
            pendingCameraUri = uri
            cameraPhotoLauncher.launch(uri)
        } else {
            KithNoticeBus.error("Could not open camera. Please try Gallery instead.")
        }
    }

    val launchCameraVideo: () -> Unit = {
        val uri = createMomentCameraUri(context, "mp4")
        if (uri != null) {
            pendingCameraVideoUri = uri
            cameraVideoLauncher.launch(uri)
        } else {
            KithNoticeBus.error("Could not open video camera. Please try Gallery instead.")
        }
    }

    val cameraPermissionForPhoto = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCameraPhoto()
        else KithNoticeBus.error("Allow camera access in Settings to take a story photo.")
    }

    val cameraPermissionForVideo = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCameraVideo()
        else KithNoticeBus.error("Allow camera access in Settings to record a video story.")
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) onStartVoiceRecord() }

    LaunchedEffect(resolvedSpotify) {
        if (resolvedSpotify != null) {
            trackTitle = resolvedSpotify.title
            trackArtist = resolvedSpotify.artist
            if (resolvedSpotify.thumbnailUrl != null) trackArtUrl = resolvedSpotify.thumbnailUrl
        }
    }

    pendingCropUri?.let { uriToCrop ->
        PhotoCropDialog(
            sourceUri = uriToCrop,
            title = "Crop story (9:16)",
            isCircularMask = false,
            allowAspectChange = true,
            initialAspect = CropAspectPreset.PORTRAIT,
            maxOutputDim = 1080,
            onDismiss = { pendingCropUri = null },
            onCropped = { result ->
                pendingCropUri = null
                onPickPhoto(result.cacheUri)
            }
        )
    }

    val isEditingCanvas = (type == MomentMediaType.PHOTO && compressedMedia?.previewBase64 != null) ||
        (type == MomentMediaType.VIDEO && selectedVideoUri != null) ||
        type == MomentMediaType.NOTE

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        sheetState = rememberKithLockedSheetState(),
        dragHandle = { KithSheetDragHandle(onDismiss = onDismiss) }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Fixed, always-visible header so the user always knows which screen they are in
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isEditingCanvas) "Edit story" else "New story",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = if (isEditingCanvas) "Drag stickers on the preview · 24h story"
                        else "Choose photo, video, voice, music, or note",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            val persistedMediaPath: String? = when {
                                type == MomentMediaType.VIDEO && selectedVideoUri != null -> {
                                    val src = selectedVideoUri!!
                                    if (src.scheme == "file" && src.path == activeDraftMediaPath && !activeDraftMediaPath.isNullOrBlank()) {
                                        activeDraftMediaPath
                                    } else {
                                        DraftsPreferences.copyMediaForDraft(context, src, "mp4")
                                    }
                                }
                                type == MomentMediaType.PHOTO && compressedMedia?.previewBase64 != null -> {
                                    val finalB64 = if (photoEdits.isEdited) {
                                        bakePhotoEditsToBase64(compressedMedia.previewBase64, photoEdits)
                                    } else compressedMedia.previewBase64
                                    val raw = runCatching { Base64.decode(finalB64, Base64.DEFAULT) }.getOrNull()
                                    if (raw != null) DraftsPreferences.writePhotoBytesForDraft(context, raw)
                                    else rawPhotoSourceUri?.let { DraftsPreferences.copyMediaForDraft(context, it, "jpg") }
                                }
                                type == MomentMediaType.PHOTO && rawPhotoSourceUri != null -> {
                                    DraftsPreferences.copyMediaForDraft(context, rawPhotoSourceUri!!, "jpg")
                                }
                                else -> activeDraftMediaPath
                            }
                            val draftId = activeDraftId ?: UUID.randomUUID().toString()
                            val count = DraftsPreferences.saveMomentDraft(
                                context,
                                MomentDraft(
                                    id = draftId,
                                    mediaType = type.name,
                                    caption = caption,
                                    overlayText = overlayText,
                                    overlayX = overlayX,
                                    overlayY = overlayY,
                                    locationLabel = locationLabel,
                                    locationX = locationX,
                                    locationY = locationY,
                                    trackTitle = trackTitle,
                                    trackArtist = trackArtist,
                                    spotifyUrl = spotifyUrl,
                                    trackArtUrl = trackArtUrl.orEmpty(),
                                    musicX = musicX,
                                    musicY = musicY,
                                    mediaPath = persistedMediaPath,
                                    mediaZoom = mediaZoom,
                                    mediaPanX = mediaPanX,
                                    mediaPanY = mediaPanY
                                )
                            )
                            KithNoticeBus.success("Story draft saved ($count/3 · kept 30 days)")
                            onDismiss()
                        },
                        modifier = Modifier.testTag("save_moment_draft_button")
                    ) {
                        Icon(Icons.Rounded.BookmarkBorder, contentDescription = "Save draft")
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close story editor")
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (savedDrafts.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showDraftsList = !showDraftsList }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.BookmarkBorder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Saved drafts (${savedDrafts.size}/3 · kept 30 days)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    if (showDraftsList) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = "Toggle saved drafts",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            AnimatedVisibility(visible = showDraftsList) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    savedDrafts.forEach { draft ->
                                        val draftFile = draft.mediaPath?.let { File(it) }?.takeIf { it.exists() }
                                        val daysOld = ((System.currentTimeMillis() - draft.savedAtEpochMs) / 86_400_000L).toInt().coerceAtLeast(0)
                                        val ageLabel = if (daysOld == 0) "Today" else "${daysOld}d ago"
                                        val previewTitle = draft.overlayText.ifBlank {
                                            draft.caption.ifBlank {
                                                draft.trackTitle.ifBlank { draft.mediaType.lowercase().replaceFirstChar { it.uppercase() } + " draft" }
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                if (draftFile != null && draft.mediaType == MomentMediaType.PHOTO.name) {
                                                    AsyncImage(
                                                        model = draftFile,
                                                        contentDescription = "Draft preview",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .size(44.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                    )
                                                } else {
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                        modifier = Modifier.size(44.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                when (draft.mediaType) {
                                                                    MomentMediaType.VIDEO.name -> Icons.Rounded.Videocam
                                                                    MomentMediaType.VOICE.name -> Icons.Rounded.Mic
                                                                    MomentMediaType.MUSIC.name -> Icons.Rounded.Album
                                                                    else -> Icons.Rounded.EditNote
                                                                },
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = previewTitle,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = buildString {
                                                            append(ageLabel)
                                                            append(" · ")
                                                            append(draft.mediaType.lowercase().replaceFirstChar { it.uppercase() })
                                                            if (draftFile != null) append(" saved")
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1
                                                    )
                                                }
                                                TextButton(onClick = {
                                                    val parsedType = runCatching { MomentMediaType.valueOf(draft.mediaType) }
                                                        .getOrDefault(MomentMediaType.PHOTO)
                                                    type = parsedType
                                                    activeDraftId = draft.id
                                                    activeDraftMediaPath = draft.mediaPath
                                                    caption = draft.caption
                                                    overlayText = draft.overlayText
                                                    overlayX = draft.overlayX
                                                    overlayY = draft.overlayY
                                                    locationLabel = draft.locationLabel
                                                    locationX = draft.locationX
                                                    locationY = draft.locationY
                                                    trackTitle = draft.trackTitle
                                                    trackArtist = draft.trackArtist
                                                    spotifyUrl = draft.spotifyUrl
                                                    trackArtUrl = draft.trackArtUrl.ifBlank { null }
                                                    musicX = draft.musicX
                                                    musicY = draft.musicY
                                                    mediaZoom = draft.mediaZoom.coerceIn(1f, 3f)
                                                    mediaPanX = draft.mediaPanX.coerceIn(-1f, 1f)
                                                    mediaPanY = draft.mediaPanY.coerceIn(-1f, 1f)
                                                    if (draftFile != null) {
                                                        val fileUri = Uri.fromFile(draftFile)
                                                        if (parsedType == MomentMediaType.VIDEO) {
                                                            selectedVideoUri = fileUri
                                                        } else if (parsedType == MomentMediaType.PHOTO) {
                                                            rawPhotoSourceUri = fileUri
                                                            onPickPhoto(fileUri)
                                                        }
                                                    }
                                                    showDraftsList = false
                                                }) { Text("Resume") }
                                                IconButton(
                                                    onClick = {
                                                        DraftsPreferences.deleteMomentDraft(context, draft.id)
                                                        if (activeDraftId == draft.id) {
                                                            activeDraftId = null
                                                            activeDraftMediaPath = null
                                                        }
                                                        savedDrafts = DraftsPreferences.loadMomentDrafts(context)
                                                    }
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Delete draft",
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

                KithPillTabBar(
                    options = listOf(
                        KithTabOption(MomentMediaType.PHOTO, "Photo", Icons.Rounded.PhotoCamera),
                        KithTabOption(MomentMediaType.VIDEO, "Video", Icons.Rounded.Videocam),
                        KithTabOption(MomentMediaType.VOICE, "Voice", Icons.Rounded.Mic),
                        KithTabOption(MomentMediaType.MUSIC, "Music", Icons.Rounded.Album),
                        KithTabOption(MomentMediaType.NOTE, "Note", Icons.Rounded.EditNote)
                    ),
                    selected = type,
                    onSelect = {
                        type = it
                        activeTool = if (it == MomentMediaType.MUSIC) StoryToolPanel.MUSIC else StoryToolPanel.NONE
                    },
                    scrollable = true
                )

                // Step 1a: Select photo if none yet
                if (type == MomentMediaType.PHOTO && compressedMedia == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchCameraPhoto()
                                else cameraPermissionForPhoto.launch(Manifest.permission.CAMERA)
                            },
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier
                                .weight(1f)
                                .height(132.dp)
                                .testTag("moment_camera_button")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.PhotoCamera,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Take photo",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .height(132.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text("Choose photo", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }

                // Step 1b: Select video if none yet
                if (type == MomentMediaType.VIDEO && selectedVideoUri == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) launchCameraVideo()
                                else cameraPermissionForVideo.launch(Manifest.permission.CAMERA)
                            },
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier
                                .weight(1f)
                                .height(132.dp)
                                .testTag("moment_record_video_button")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Record video",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            },
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .height(132.dp)
                                .testTag("moment_choose_video_button")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.VideoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text("Choose video", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }

                if (type == MomentMediaType.VIDEO && videoDurationError != null) {
                    com.example.ui.components.KithErrorBanner(message = videoDurationError.orEmpty())
                }

                // Step 2: Interactive 9:16 Drag-and-Drop Story Canvas (Photo, Video, or Note)
                if (isEditingCanvas) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .aspectRatio(9f / 16f)
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF282420), Color(0xFF171618))
                                )
                            )
                            .pointerInput(selectedSticker) {
                                if (selectedSticker != null) {
                                    detectTransformGestures { _, _, zoom, _ ->
                                        if (zoom != 1f) {
                                            when (selectedSticker) {
                                                StoryStickerKind.LOCATION -> locationScale = (locationScale * zoom).coerceIn(0.55f, 2.2f)
                                                StoryStickerKind.TEXT -> overlayScale = (overlayScale * zoom).coerceIn(0.55f, 2.2f)
                                                StoryStickerKind.MUSIC -> musicScale = (musicScale * zoom).coerceIn(0.55f, 2.2f)
                                                null -> Unit
                                            }
                                        }
                                    }
                                }
                            }
                    ) {
                        val density = LocalDensity.current
                        val wPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                        val hPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

                        if (type == MomentMediaType.PHOTO && compressedMedia?.previewBase64 != null) {
                            val previewB64 = remember(compressedMedia.previewBase64, photoEdits) {
                                if (photoEdits.isEdited) bakePhotoEditsToBase64(compressedMedia.previewBase64, photoEdits)
                                else compressedMedia.previewBase64
                            }
                            Base64Photo(
                                base64 = previewB64,
                                contentDescription = "Story preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (type == MomentMediaType.VIDEO && selectedVideoUri != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(wPx, hPx) {
                                        detectTransformGestures { _, pan, gestureZoom, _ ->
                                            val nextZoom = (mediaZoom * gestureZoom).coerceIn(1f, 3f)
                                            mediaZoom = nextZoom
                                            if (nextZoom <= 1.02f) {
                                                mediaPanX = 0f
                                                mediaPanY = 0f
                                            } else {
                                                val maxPan = ((nextZoom - 1f) / nextZoom).coerceIn(0f, 1f)
                                                mediaPanX = (mediaPanX + (pan.x / (wPx * 0.5f))).coerceIn(-maxPan, maxPan)
                                                mediaPanY = (mediaPanY + (pan.y / (hPx * 0.5f))).coerceIn(-maxPan, maxPan)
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
                                        val key = selectedVideoUri.toString()
                                        if (vv.tag != key) {
                                            vv.tag = key
                                            vv.setVideoURI(selectedVideoUri)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = mediaZoom
                                            scaleY = mediaZoom
                                            translationX = mediaPanX * size.width * 0.5f
                                            translationY = mediaPanY * size.height * 0.5f
                                        }
                                )
                            }
                            if (videoDurationMs > 0L) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = formatDurationMs(videoDurationMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        } else if (overlayText.isBlank() && locationLabel.isBlank()) {
                            Text(
                                text = "Tap Text or Place below to decorate",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.6f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 24.dp)
                            )
                        }

                        // Draggable & easily zoomable location sticker (scale clamped 0.55x–2.2x)
                        if (locationLabel.isNotBlank()) {
                            var locSize by remember { mutableStateOf(IntSize.Zero) }
                            val isSelected = selectedSticker == StoryStickerKind.LOCATION
                            val lx = (locationX * wPx - locSize.width / 2f)
                                .coerceIn(8f, (wPx - locSize.width - 8f).coerceAtLeast(8f))
                            val ly = (locationY * hPx - locSize.height / 2f)
                                .coerceIn(12f, (hPx - locSize.height - 12f).coerceAtLeast(12f))
                            StoryLocationStickerPill(
                                label = locationLabel,
                                modifier = Modifier
                                    .onSizeChanged { locSize = it }
                                    .offset { IntOffset(lx.roundToInt(), ly.roundToInt()) }
                                    .graphicsLayer {
                                        scaleX = locationScale
                                        scaleY = locationScale
                                    }
                                    .then(
                                        if (isSelected) Modifier.border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(20.dp))
                                        else Modifier
                                    )
                                    .clickable { selectedSticker = if (isSelected) null else StoryStickerKind.LOCATION }
                                    .pointerInput(wPx, hPx) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            selectedSticker = StoryStickerKind.LOCATION
                                            locationX = (locationX + pan.x / wPx).coerceIn(0.12f, 0.88f)
                                            locationY = (locationY + pan.y / hPx).coerceIn(0.12f, 0.88f)
                                            locationScale = (locationScale * zoom).coerceIn(0.55f, 2.2f)
                                        }
                                    }
                            )
                        }

                        // Draggable & easily zoomable text sticker (scale clamped 0.55x–2.2x)
                        if (overlayText.isNotBlank()) {
                            var textSize by remember { mutableStateOf(IntSize.Zero) }
                            val isSelected = selectedSticker == StoryStickerKind.TEXT
                            val tx = (overlayX * wPx - textSize.width / 2f)
                                .coerceIn(8f, (wPx - textSize.width - 8f).coerceAtLeast(8f))
                            val ty = (overlayY * hPx - textSize.height / 2f)
                                .coerceIn(12f, (hPx - textSize.height - 12f).coerceAtLeast(12f))
                            StoryTextStickerPill(
                                text = overlayText,
                                modifier = Modifier
                                    .onSizeChanged { textSize = it }
                                    .offset { IntOffset(tx.roundToInt(), ty.roundToInt()) }
                                    .graphicsLayer {
                                        scaleX = overlayScale
                                        scaleY = overlayScale
                                    }
                                    .then(
                                        if (isSelected) Modifier.border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                                        else Modifier
                                    )
                                    .clickable { selectedSticker = if (isSelected) null else StoryStickerKind.TEXT }
                                    .pointerInput(wPx, hPx) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            selectedSticker = StoryStickerKind.TEXT
                                            overlayX = (overlayX + pan.x / wPx).coerceIn(0.12f, 0.88f)
                                            overlayY = (overlayY + pan.y / hPx).coerceIn(0.12f, 0.88f)
                                            overlayScale = (overlayScale * zoom).coerceIn(0.55f, 2.2f)
                                        }
                                    }
                            )
                        }

                        // Draggable & easily zoomable music sticker (scale clamped 0.55x–2.2x)
                        if (trackTitle.isNotBlank()) {
                            var musicSize by remember { mutableStateOf(IntSize.Zero) }
                            val isSelected = selectedSticker == StoryStickerKind.MUSIC
                            val mx = (musicX * wPx - musicSize.width / 2f)
                                .coerceIn(8f, (wPx - musicSize.width - 8f).coerceAtLeast(8f))
                            val my = (musicY * hPx - musicSize.height / 2f)
                                .coerceIn(12f, (hPx - musicSize.height - 12f).coerceAtLeast(12f))
                            val isPlaying = previewState.activeKey == draftTrackKey && previewState.isPlaying
                            val isBuffering = previewState.activeKey == draftTrackKey && previewState.isBuffering
                            StoryMusicStickerPill(
                                title = trackTitle,
                                artist = trackArtist,
                                artUrl = trackArtUrl,
                                isPlaying = isPlaying,
                                isBuffering = isBuffering,
                                onTogglePlay = {
                                    selectedSticker = StoryStickerKind.MUSIC
                                    MusicPreviewPlayer.toggleTrackPreview(
                                        trackKey = draftTrackKey,
                                        title = trackTitle,
                                        artist = trackArtist
                                    )
                                },
                                modifier = Modifier
                                    .onSizeChanged { musicSize = it }
                                    .offset { IntOffset(mx.roundToInt(), my.roundToInt()) }
                                    .graphicsLayer {
                                        scaleX = musicScale
                                        scaleY = musicScale
                                    }
                                    .then(
                                        if (isSelected) Modifier.border(1.5.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                                        else Modifier
                                    )
                                    .clickable { selectedSticker = if (isSelected) null else StoryStickerKind.MUSIC }
                                    .pointerInput(wPx, hPx) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            selectedSticker = StoryStickerKind.MUSIC
                                            musicX = (musicX + pan.x / wPx).coerceIn(0.15f, 0.85f)
                                            musicY = (musicY + pan.y / hPx).coerceIn(0.14f, 0.90f)
                                            musicScale = (musicScale * zoom).coerceIn(0.55f, 2.2f)
                                        }
                                    }
                            )
                        }
                    }

                    // Effortless one-thumb sticker size slider whenever a sticker is selected (or tap any sticker)
                    val activeSticker = selectedSticker?.takeIf { kind ->
                        when (kind) {
                            StoryStickerKind.LOCATION -> locationLabel.isNotBlank()
                            StoryStickerKind.TEXT -> overlayText.isNotBlank()
                            StoryStickerKind.MUSIC -> trackTitle.isNotBlank()
                        }
                    }
                    AnimatedVisibility(visible = activeSticker != null) {
                        activeSticker?.let { kind ->
                            val currentScale = when (kind) {
                                StoryStickerKind.LOCATION -> locationScale
                                StoryStickerKind.TEXT -> overlayScale
                                StoryStickerKind.MUSIC -> musicScale
                            }
                            val setScale: (Float) -> Unit = { v ->
                                val clamped = v.coerceIn(0.55f, 2.2f)
                                when (kind) {
                                    StoryStickerKind.LOCATION -> locationScale = clamped
                                    StoryStickerKind.TEXT -> overlayScale = clamped
                                    StoryStickerKind.MUSIC -> musicScale = clamped
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${kind.label} · ${(currentScale * 100).roundToInt()}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TextButton(
                                                onClick = { setScale(1f) },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                            ) { Text("Reset", style = MaterialTheme.typography.labelSmall) }
                                            TextButton(
                                                onClick = { selectedSticker = null },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                            ) { Text("Done", style = MaterialTheme.typography.labelSmall) }
                                        }
                                    }
                                    Slider(
                                        value = currentScale,
                                        onValueChange = setScale,
                                        valueRange = 0.55f..2.2f,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    // Video crop & zoom framing strip
                    if (type == MomentMediaType.VIDEO && selectedVideoUri != null) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            listOf(1f to "1×", 1.25f to "1.25×", 1.5f to "1.5×", 2f to "2×").forEach { (presetZoom, label) ->
                                item(key = "story_zoom_$label") {
                                    KithTonalPill(
                                        text = label,
                                        selected = kotlin.math.abs(mediaZoom - presetZoom) < 0.08f,
                                        onClick = {
                                            mediaZoom = presetZoom
                                            if (presetZoom <= 1.01f) {
                                                mediaPanX = 0f
                                                mediaPanY = 0f
                                            }
                                        }
                                    )
                                }
                            }
                            if (mediaZoom > 1.02f || mediaPanX != 0f || mediaPanY != 0f) {
                                item(key = "story_zoom_reset") {
                                    KithTonalPill(
                                        text = "Reset",
                                        selected = false,
                                        onClick = {
                                            mediaZoom = 1f
                                            mediaPanX = 0f
                                            mediaPanY = 0f
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Equal-width compact toolbar: EVERY button fits cleanly with zero clipping
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (type == MomentMediaType.PHOTO || type == MomentMediaType.VIDEO) {
                            Box(modifier = Modifier.weight(1f)) {
                                StoryToolbarButton(
                                    label = "Media",
                                    icon = Icons.Rounded.Crop,
                                    selected = showMediaMenu,
                                    onClick = { showMediaMenu = true },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                DropdownMenu(
                                    expanded = showMediaMenu,
                                    onDismissRequest = { showMediaMenu = false }
                                ) {
                                    if (type == MomentMediaType.PHOTO && rawPhotoSourceUri != null) {
                                        DropdownMenuItem(
                                            text = { Text("Crop photo") },
                                            leadingIcon = { Icon(Icons.Rounded.Crop, null) },
                                            onClick = {
                                                showMediaMenu = false
                                                pendingCropUri = rawPhotoSourceUri
                                            }
                                        )
                                    }
                                    if (type == MomentMediaType.PHOTO) {
                                        DropdownMenuItem(
                                            text = { Text("Replace from gallery") },
                                            leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, null) },
                                            onClick = {
                                                showMediaMenu = false
                                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Retake photo") },
                                            leadingIcon = { Icon(Icons.Rounded.PhotoCamera, null) },
                                            onClick = {
                                                showMediaMenu = false
                                                val granted = ContextCompat.checkSelfPermission(
                                                    context, Manifest.permission.CAMERA
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (granted) launchCameraPhoto()
                                                else cameraPermissionForPhoto.launch(Manifest.permission.CAMERA)
                                            }
                                        )
                                    } else {
                                        DropdownMenuItem(
                                            text = { Text("Replace from gallery") },
                                            leadingIcon = { Icon(Icons.Rounded.VideoLibrary, null) },
                                            onClick = {
                                                showMediaMenu = false
                                                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Record new video") },
                                            leadingIcon = { Icon(Icons.Rounded.Videocam, null) },
                                            onClick = {
                                                showMediaMenu = false
                                                val granted = ContextCompat.checkSelfPermission(
                                                    context, Manifest.permission.CAMERA
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (granted) launchCameraVideo()
                                                else cameraPermissionForVideo.launch(Manifest.permission.CAMERA)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        if (type == MomentMediaType.PHOTO) {
                            StoryToolbarButton(
                                label = "Filter",
                                icon = Icons.Rounded.AutoAwesome,
                                selected = activeTool == StoryToolPanel.FILTER,
                                onClick = {
                                    activeTool = if (activeTool == StoryToolPanel.FILTER) StoryToolPanel.NONE else StoryToolPanel.FILTER
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        StoryToolbarButton(
                            label = "Text",
                            icon = Icons.Rounded.Title,
                            selected = activeTool == StoryToolPanel.TEXT,
                            onClick = {
                                activeTool = if (activeTool == StoryToolPanel.TEXT) StoryToolPanel.NONE else StoryToolPanel.TEXT
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StoryToolbarButton(
                            label = if (trackTitle.isNotBlank()) "Song" else "Music",
                            icon = Icons.Rounded.Album,
                            selected = activeTool == StoryToolPanel.MUSIC,
                            onClick = {
                                activeTool = if (activeTool == StoryToolPanel.MUSIC) StoryToolPanel.NONE else StoryToolPanel.MUSIC
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StoryToolbarButton(
                            label = "Place",
                            icon = Icons.Rounded.Place,
                            selected = activeTool == StoryToolPanel.LOCATION || locationLabel.isNotBlank(),
                            onClick = {
                                activeTool = if (activeTool == StoryToolPanel.LOCATION) StoryToolPanel.NONE else StoryToolPanel.LOCATION
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (type == MomentMediaType.VOICE) {
                    KithPrimaryButton(
                        text = when {
                            isRecordingVoice -> "Tap to stop recording"
                            recordedClip != null -> "Re-record (${formatDurationMs(recordedClip!!.durationMs)})"
                            else -> "Record voice story"
                        },
                        icon = if (isRecordingVoice) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        onClick = {
                            if (isRecordingVoice) {
                                onStopVoiceRecord { recordedClip = it }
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

                // Expandable tool drawer for whichever sticker/tool is selected
                AnimatedVisibility(visible = activeTool == StoryToolPanel.FILTER && type == MomentMediaType.PHOTO && compressedMedia?.previewBase64 != null) {
                    compressedMedia?.previewBase64?.let { b64 ->
                        PhotoFilterEditor(
                            base64 = b64,
                            edits = photoEdits,
                            onEditsChange = { photoEdits = it }
                        )
                    }
                }

                AnimatedVisibility(visible = activeTool == StoryToolPanel.TEXT) {
                    KithTextField(
                        value = overlayText,
                        onValueChange = {
                            if (it.length <= 160) {
                                overlayText = it
                                if (it.isNotBlank()) selectedSticker = StoryStickerKind.TEXT
                            }
                        },
                        label = "Sticker text (drag on preview)",
                        leadingIcon = Icons.Rounded.Title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("moment_overlay_text_input")
                    )
                }

                AnimatedVisibility(visible = activeTool == StoryToolPanel.MUSIC || type == MomentMediaType.MUSIC) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.example.ui.components.DeezerMusicSearchPicker(
                            selectedTrackTitle = trackTitle,
                            label = "Search song or artist",
                            onTrackSelected = { track ->
                                trackTitle = track.title
                                trackArtist = track.artist
                                spotifyUrl = track.externalUrl
                                trackArtUrl = track.coverUrl
                                selectedSticker = StoryStickerKind.MUSIC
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KithTextField(
                                value = spotifyUrl,
                                onValueChange = { spotifyUrl = it },
                                label = "Or paste music link",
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

                AnimatedVisibility(visible = activeTool == StoryToolPanel.LOCATION) {
                    LocationSearchField(
                        value = locationLabel,
                        onValueChange = { locationLabel = it },
                        onLocationSelected = { resolved -> locationLabel = resolved.label },
                        label = "Location sticker (drag on preview)",
                        leadingIcon = Icons.Rounded.Place,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("moment_location_sticker_input")
                    )
                }

                // Expandable Advanced Settings card (matching Posts!)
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
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                KithTextField(
                                    value = caption,
                                    onValueChange = { caption = it },
                                    label = "Caption (use @ to mention friends)",
                                    singleLine = false,
                                    maxLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                MentionAutocompleteRow(
                                    text = caption,
                                    members = members,
                                    currentUserId = currentUserId,
                                    onInsertMention = { caption = it }
                                )
                            }
                        }
                    }
                }

                val ready = when (type) {
                    MomentMediaType.PHOTO -> compressedMedia != null
                    MomentMediaType.VIDEO -> selectedVideoUri != null && videoDurationError == null
                    MomentMediaType.VOICE -> recordedClip != null
                    MomentMediaType.MUSIC -> trackTitle.isNotBlank()
                    MomentMediaType.NOTE -> caption.isNotBlank() || overlayText.isNotBlank()
                }

                KithPrimaryButton(
                    text = "Share story",
                    isLoading = isBusy,
                    enabled = ready && !isBusy,
                    onClick = {
                        if (type == MomentMediaType.VIDEO && selectedVideoUri != null) {
                            onPublishVideoMoment(
                                selectedVideoUri!!,
                                caption.trim(),
                                trackTitle.ifBlank { null },
                                trackArtist.ifBlank { null },
                                spotifyUrl.ifBlank { null },
                                locationLabel.ifBlank { null },
                                trackArtUrl?.ifBlank { null },
                                overlayText.trim().ifBlank { null },
                                overlayX,
                                overlayY,
                                musicX,
                                musicY,
                                locationX,
                                locationY,
                                mediaZoom,
                                mediaPanX,
                                mediaPanY,
                                overlayScale,
                                musicScale,
                                locationScale
                            )
                        } else {
                            val finalPhotoB64 = if (type == MomentMediaType.PHOTO && compressedMedia?.previewBase64 != null) {
                                if (photoEdits.isEdited) bakePhotoEditsToBase64(compressedMedia.previewBase64, photoEdits)
                                else compressedMedia.previewBase64
                            } else null
                            onPublishMoment(
                                type,
                                caption.trim(),
                                finalPhotoB64,
                                if (type == MomentMediaType.VOICE) recordedClip?.base64 else null,
                                if (type == MomentMediaType.VOICE) recordedClip?.durationMs else null,
                                trackTitle.ifBlank { null },
                                trackArtist.ifBlank { null },
                                spotifyUrl.ifBlank { null },
                                locationLabel.ifBlank { null },
                                trackArtUrl?.ifBlank { null },
                                overlayText.trim().ifBlank { null },
                                overlayX,
                                overlayY,
                                musicX,
                                musicY,
                                locationX,
                                locationY,
                                mediaZoom,
                                mediaPanX,
                                mediaPanY,
                                overlayScale,
                                musicScale,
                                locationScale
                            )
                        }
                        activeDraftId?.let { id -> DraftsPreferences.deleteMomentDraft(context, id) }
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private fun createMomentCameraUri(context: Context, ext: String = "jpg"): Uri? = runCatching {
    val dir = File(context.cacheDir, "shared_files").apply { mkdirs() }
    val file = File(dir, "kith_story_${System.currentTimeMillis()}.$ext")
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}.getOrNull()
