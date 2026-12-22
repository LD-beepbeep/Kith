package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.CompressedMediaResult
import com.example.data.RecordedVoiceClip
import com.example.data.SpotifyTrackMetadata
import com.example.data.model.CircleMember
import com.example.data.model.MomentItem
import com.example.data.model.MomentMediaType
import com.example.ui.components.Base64Photo
import com.example.ui.components.FriendAvatarBubble
import com.example.ui.components.KithPillTabBar
import com.example.ui.components.KithPrimaryButton
import com.example.ui.components.KithSecondaryButton
import com.example.ui.components.KithTabOption
import com.example.ui.components.KithTextField
import com.example.ui.components.KithTonalPill
import com.example.ui.components.SpotifyTrackCard
import com.example.ui.components.VoiceClipPill
import com.example.ui.components.formatDurationMs
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.KithIcons

@Composable
fun MomentsStrip(
    moments: List<MomentItem>,
    membersById: Map<String, CircleMember>,
    currentUserId: String,
    onAddMoment: () -> Unit,
    onOpenMoment: (MomentItem) -> Unit
) {
    val activeMoments = remember(moments) {
        val now = System.currentTimeMillis()
        moments.filter { it.isActive(now) }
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
                                    contentDescription = "Share a moment",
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

        items(activeMoments, key = { it.id }) { moment ->
            val unviewed = currentUserId !in moment.viewedByUids
            val author = membersById[moment.authorId]
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(68.dp)
                    .clickable { onOpenMoment(moment) }
            ) {
                FriendAvatarBubble(
                    iconKey = author?.avatarEmoji ?: moment.authorEmoji,
                    photoB64 = author?.avatarPhotoB64,
                    size = 62.dp,
                    highlightRing = unviewed,
                    isFreeNow = author?.isFreeNow() == true,
                    containerColor = if (unviewed) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    }
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (moment.authorId == currentUserId) "You" else moment.authorName,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (unviewed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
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
    author: CircleMember?,
    currentUserId: String,
    canManage: Boolean,
    playingClipId: String?,
    onTogglePlayAudio: (String, String) -> Unit,
    onToggleReaction: (String) -> Unit,
    onEditCaption: (String) -> Unit,
    onDelete: () -> Unit,
    onTapAuthor: () -> Unit,
    onDismiss: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var editedCaption by remember(moment.caption) { mutableStateOf(moment.caption) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF161618),
                            Color(0xFF1C1B19),
                            Color(0xFF121214)
                        )
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onTapAuthor)
                    ) {
                        FriendAvatarBubble(
                            iconKey = author?.avatarEmoji ?: moment.authorEmoji,
                            photoB64 = author?.avatarPhotoB64,
                            size = 42.dp,
                            isFreeNow = author?.isFreeNow() == true
                        )
                        Column {
                            Text(
                                text = moment.authorName,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = formatRelativeTime(moment.createdAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                                if (!moment.locationLabel.isNullOrBlank()) {
                                    Icon(
                                        Icons.Rounded.Place,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.8f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = moment.locationLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (canManage) {
                            IconButton(onClick = { showEditDialog = true }) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Edit moment",
                                    tint = Color.White
                                )
                            }
                            IconButton(onClick = {
                                onDelete()
                                onDismiss()
                            }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete moment",
                                    tint = Color.White
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            IconButton(onClick = onDismiss) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Close moment",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!moment.mediaPreviewB64.isNullOrBlank()) {
                        Base64Photo(
                            base64 = moment.mediaPreviewB64,
                            contentDescription = moment.caption,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(380.dp)
                                .clip(MaterialTheme.shapes.extraLarge)
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                    }

                    if (!moment.audioB64.isNullOrBlank()) {
                        VoiceClipPill(
                            clipId = "moment_${moment.id}",
                            audioB64 = moment.audioB64,
                            durationMs = moment.audioDurationMs ?: 0L,
                            isPlaying = playingClipId == "moment_${moment.id}",
                            onTogglePlay = onTogglePlayAudio
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    if (!moment.trackTitle.isNullOrBlank()) {
                        SpotifyTrackCard(
                            title = moment.trackTitle,
                            artist = moment.trackArtist.orEmpty(),
                            spotifyUrl = moment.spotifyUrl,
                            artUrl = null,
                            trackId = moment.trackId
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    if (moment.caption.isNotBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = Color.White.copy(alpha = 0.1f),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = moment.caption,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KithIcons.reactionOptions.forEach { reaction ->
                            val entry = "${reaction.key}|$currentUserId"
                            val reacted = entry in moment.reactionEntries
                            val count = moment.reactionEntries.count { it.startsWith("${reaction.key}|") }
                            KithTonalPill(
                                text = if (count > 0) "${reaction.label} $count" else reaction.label,
                                selected = reacted,
                                icon = reaction.icon,
                                containerColor = if (reacted) MaterialTheme.colorScheme.primary
                                else Color.White.copy(alpha = 0.14f),
                                contentColor = Color.White,
                                onClick = { onToggleReaction(reaction.key) }
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = Color.White.copy(alpha = 0.72f)
                        )
                        Text(
                            text = "Seen by ${moment.viewedByUids.size} friend${if (moment.viewedByUids.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit moment caption") },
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
                        onEditCaption(editedCaption.trim())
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateMomentSheet(
    compressedMedia: CompressedMediaResult?,
    resolvedSpotify: SpotifyTrackMetadata?,
    isResolvingSpotify: Boolean,
    isRecordingVoice: Boolean,
    isBusy: Boolean,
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
        locationLabel: String?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var type by remember { mutableStateOf(MomentMediaType.PHOTO) }
    var caption by remember { mutableStateOf("") }
    var locationLabel by remember { mutableStateOf("") }
    var spotifyUrl by remember { mutableStateOf("") }
    var trackTitle by remember { mutableStateOf("") }
    var trackArtist by remember { mutableStateOf("") }
    var recordedClip by remember { mutableStateOf<RecordedVoiceClip?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickPhoto(uri) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) onStartVoiceRecord() }

    LaunchedEffect(resolvedSpotify) {
        if (resolvedSpotify != null) {
            trackTitle = resolvedSpotify.title
            trackArtist = resolvedSpotify.artist
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Share a Moment", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Visible to your circle for 24 hours",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            KithPillTabBar(
                options = listOf(
                    KithTabOption(MomentMediaType.PHOTO, "Photo", Icons.Rounded.PhotoCamera),
                    KithTabOption(MomentMediaType.VOICE, "Voice", Icons.Rounded.Mic),
                    KithTabOption(MomentMediaType.MUSIC, "Music", Icons.Rounded.Album),
                    KithTabOption(MomentMediaType.NOTE, "Note", Icons.Rounded.EditNote)
                ),
                selected = type,
                onSelect = { type = it },
                scrollable = true
            )

            when (type) {
                MomentMediaType.PHOTO -> {
                    KithSecondaryButton(
                        text = if (compressedMedia != null) "Change photo" else "Choose photo",
                        icon = Icons.Rounded.PhotoCamera,
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    compressedMedia?.previewBase64?.let { b64 ->
                        Base64Photo(
                            base64 = b64,
                            contentDescription = "Moment preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(MaterialTheme.shapes.large)
                        )
                    }
                }

                MomentMediaType.VOICE -> {
                    KithPrimaryButton(
                        text = when {
                            isRecordingVoice -> "Tap to stop recording"
                            recordedClip != null -> "Re-record (${formatDurationMs(recordedClip!!.durationMs)})"
                            else -> "Record voice moment"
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

                MomentMediaType.MUSIC -> {
                    var trackArtUrl by remember { mutableStateOf<String?>(null) }
                    LaunchedEffect(resolvedSpotify) {
                        if (resolvedSpotify?.thumbnailUrl != null) {
                            trackArtUrl = resolvedSpotify.thumbnailUrl
                        }
                    }
                    com.example.ui.components.DeezerMusicSearchPicker(
                        selectedTrackTitle = trackTitle,
                        label = "Search song or artist",
                        onTrackSelected = { track ->
                            trackTitle = track.title
                            trackArtist = track.artist
                            spotifyUrl = track.externalUrl
                            trackArtUrl = track.coverUrl
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (trackTitle.isNotBlank()) {
                        com.example.ui.components.SpotifyTrackCard(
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
                            label = "Or paste Spotify link",
                            modifier = Modifier.weight(1f)
                        )
                        KithSecondaryButton(
                            text = if (isResolvingSpotify) "..." else "Fetch",
                            enabled = spotifyUrl.isNotBlank() && !isResolvingSpotify,
                            onClick = { onResolveSpotify(spotifyUrl) }
                        )
                    }
                }

                MomentMediaType.NOTE -> Unit
            }

            KithTextField(
                value = caption,
                onValueChange = { caption = it },
                label = "Caption or quick thought",
                singleLine = false,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            KithTextField(
                value = locationLabel,
                onValueChange = { locationLabel = it },
                label = "Location (optional)",
                leadingIcon = Icons.Rounded.Place,
                modifier = Modifier.fillMaxWidth()
            )

            val ready = when (type) {
                MomentMediaType.PHOTO -> compressedMedia != null
                MomentMediaType.VOICE -> recordedClip != null
                MomentMediaType.MUSIC -> trackTitle.isNotBlank()
                MomentMediaType.NOTE -> caption.isNotBlank()
            }

            KithPrimaryButton(
                text = "Share moment",
                isLoading = isBusy,
                enabled = ready && !isBusy,
                onClick = {
                    onPublishMoment(
                        type,
                        caption,
                        if (type == MomentMediaType.PHOTO) compressedMedia?.previewBase64 else null,
                        if (type == MomentMediaType.VOICE) recordedClip?.base64 else null,
                        if (type == MomentMediaType.VOICE) recordedClip?.durationMs else null,
                        if (type == MomentMediaType.MUSIC) trackTitle else null,
                        if (type == MomentMediaType.MUSIC) trackArtist else null,
                        if (type == MomentMediaType.MUSIC) spotifyUrl.ifBlank { null } else null,
                        locationLabel.ifBlank { null }
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
