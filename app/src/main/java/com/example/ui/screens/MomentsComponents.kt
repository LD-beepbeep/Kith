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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
                    .width(72.dp)
                    .clickable(onClick = onAddMoment)
                    .testTag("add_moment_button")
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier.size(58.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Share a moment",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Your Moment",
                    style = MaterialTheme.typography.labelSmall,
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
                    .width(72.dp)
                    .clickable { onOpenMoment(moment) }
            ) {
                FriendAvatarBubble(
                    iconKey = author?.avatarEmoji ?: moment.authorEmoji,
                    photoB64 = author?.avatarPhotoB64,
                    size = 58.dp,
                    highlightRing = unviewed,
                    containerColor = if (unviewed) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (moment.authorId == currentUserId) "You" else moment.authorName,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (unviewed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
    playingClipId: String?,
    onTogglePlayAudio: (String, String) -> Unit,
    onToggleReaction: (String) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FriendAvatarBubble(
                            iconKey = author?.avatarEmoji ?: moment.authorEmoji,
                            photoB64 = author?.avatarPhotoB64,
                            size = 44.dp
                        )
                        Column {
                            Text(moment.authorName, style = MaterialTheme.typography.titleMedium)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = formatRelativeTime(moment.createdAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!moment.locationLabel.isNullOrBlank()) {
                                    Icon(Icons.Rounded.Place, contentDescription = null, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = moment.locationLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close moment")
                    }
                }

                // Content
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
                                .height(340.dp)
                                .clip(MaterialTheme.shapes.extraLarge)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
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
                            artUrl = null
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    if (moment.caption.isNotBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = moment.caption,
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                }

                // Reactions & Views Footer
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KithIcons.reactionOptions.forEach { reaction ->
                            val entry = "${reaction.key}|$currentUserId"
                            val reacted = entry in moment.reactionEntries
                            val count = moment.reactionEntries.count { it.startsWith("${reaction.key}|") }
                            FilterChip(
                                selected = reacted,
                                onClick = { onToggleReaction(reaction.key) },
                                leadingIcon = {
                                    Icon(reaction.icon, contentDescription = reaction.label, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(if (count > 0) "${reaction.label} $count" else reaction.label) }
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
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Seen by ${moment.viewedByUids.size} friend${if (moment.viewedByUids.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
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
    ) { uri ->
        if (uri != null) onPickPhoto(uri)
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartVoiceRecord()
    }

    LaunchedEffect(resolvedSpotify) {
        if (resolvedSpotify != null) {
            trackTitle = resolvedSpotify.title
            trackArtist = resolvedSpotify.artist
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Share a 24h Moment", style = MaterialTheme.typography.headlineSmall)

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val options = listOf(
                    MomentMediaType.PHOTO to Icons.Rounded.PhotoCamera,
                    MomentMediaType.VOICE to Icons.Rounded.Mic,
                    MomentMediaType.MUSIC to Icons.Rounded.Album,
                    MomentMediaType.NOTE to Icons.Rounded.EditNote
                )
                options.forEachIndexed { idx, (mType, icon) ->
                    SegmentedButton(
                        selected = type == mType,
                        onClick = { type = mType },
                        shape = SegmentedButtonDefaults.itemShape(idx, options.size),
                        icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    ) {
                        Text(mType.label)
                    }
                }
            }

            when (type) {
                MomentMediaType.PHOTO -> {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (compressedMedia != null) "Change Photo" else "Choose Photo")
                    }
                    compressedMedia?.previewBase64?.let { b64 ->
                        Base64Photo(
                            base64 = b64,
                            contentDescription = "Moment preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(MaterialTheme.shapes.medium)
                        )
                    }
                }

                MomentMediaType.VOICE -> {
                    Button(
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
                    ) {
                        Icon(
                            if (isRecordingVoice) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            when {
                                isRecordingVoice -> "Tap to Stop Recording"
                                recordedClip != null -> "Re-record (${formatDurationMs(recordedClip!!.durationMs)})"
                                else -> "Record Quick Voice Moment"
                            }
                        )
                    }
                }

                MomentMediaType.MUSIC -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = spotifyUrl,
                            onValueChange = { spotifyUrl = it },
                            label = { Text("Spotify Link") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { onResolveSpotify(spotifyUrl) },
                            enabled = spotifyUrl.isNotBlank() && !isResolvingSpotify
                        ) { Text(if (isResolvingSpotify) "…" else "Fetch") }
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

                MomentMediaType.NOTE -> Unit
            }

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                label = { Text("Caption or quick thought") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = locationLabel,
                onValueChange = { locationLabel = it },
                label = { Text("Location (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            val ready = when (type) {
                MomentMediaType.PHOTO -> compressedMedia != null
                MomentMediaType.VOICE -> recordedClip != null
                MomentMediaType.MUSIC -> trackTitle.isNotBlank()
                MomentMediaType.NOTE -> caption.isNotBlank()
            }

            Button(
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
                enabled = ready && !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Share Moment")
            }
        }
    }
}
