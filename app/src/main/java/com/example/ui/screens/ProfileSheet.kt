package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.SpotifyTrackMetadata
import com.example.ui.CircleSpaceData
import com.example.ui.components.Base64Photo
import com.example.ui.components.FriendAvatarBubble
import com.example.ui.components.SpotifyTrackCard
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.KithIcons

private val PROFILE_GENRES = listOf(
    "Indie Folk", "Neo-Soul", "House", "Jazz", "Alt-Rock", "Lo-Fi", "Synth Pop", "R&B", "Ambient"
)

private val SUGGESTED_INTERESTS = listOf(
    "Film Photography", "Cooking", "Live Shows", "Hiking", "Coffee Shops",
    "Vinyl", "Road Trips", "Cinema", "Reading", "Cycling"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileSheet(
    space: CircleSpaceData,
    currentUserId: String,
    resolvedSpotify: SpotifyTrackMetadata?,
    isResolvingSpotify: Boolean,
    isBusy: Boolean,
    onPrepareAvatarPhoto: (Uri, (String) -> Unit) -> Unit,
    onResolveSpotify: (String) -> Unit,
    onSaveProfile: (
        displayName: String,
        handle: String,
        bio: String,
        iconKey: String,
        avatarPhotoB64: String?,
        interests: List<String>,
        genres: List<String>,
        artists: List<String>,
        spotifyProfileUrl: String?,
        nowSpinningTitle: String?,
        nowSpinningArtist: String?,
        nowSpinningUrl: String?,
        nowSpinningArtUrl: String?
    ) -> Unit,
    onTogglePinPost: (String) -> Unit,
    onAddCollectionPhoto: (albumTitle: String, caption: String, uri: Uri) -> Unit,
    onDeleteCollectionPhoto: (photoId: String) -> Unit,
    onGenerateInviteCode: ((String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val me = space.currentMember
    val context = LocalContext.current

    var subTab by remember { mutableIntStateOf(0) } // 0 = Overview/Albums, 1 = Edit Profile, 2 = Invites
    var displayName by remember(me) { mutableStateOf(me?.displayName ?: space.userAccount.displayName) }
    var handle by remember(me) { mutableStateOf(me?.handle ?: space.userAccount.handle) }
    var bio by remember(me) { mutableStateOf(me?.bio ?: space.userAccount.bio) }
    var iconKey by remember(me) { mutableStateOf(KithIcons.normalizeKey(me?.avatarEmoji ?: space.userAccount.avatarEmoji)) }
    var avatarPhotoB64 by remember(me) { mutableStateOf(me?.avatarPhotoB64 ?: space.userAccount.avatarPhotoB64) }

    val selectedInterests = remember(me) {
        mutableStateListOf<String>().apply { addAll(me?.interests ?: space.userAccount.interests) }
    }
    var customInterestInput by remember { mutableStateOf("") }

    val selectedGenres = remember(me) {
        mutableStateListOf<String>().apply { addAll(me?.musicGenres ?: space.userAccount.musicGenres) }
    }
    var artistsInput by remember(me) {
        mutableStateOf((me?.topArtists ?: space.userAccount.topArtists).joinToString(", "))
    }
    var spotifyProfileInput by remember(space.userAccount) {
        mutableStateOf(space.userAccount.spotifyProfileUrl.orEmpty())
    }
    var spotifyLinkInput by remember(me) { mutableStateOf(me?.nowSpinningUrl.orEmpty()) }
    var nowSpinningTitle by remember(me) { mutableStateOf(me?.nowSpinningTitle.orEmpty()) }
    var nowSpinningArtist by remember(me) { mutableStateOf(me?.nowSpinningArtist.orEmpty()) }
    var nowSpinningArtUrl by remember(me) { mutableStateOf(me?.nowSpinningArtUrl.orEmpty()) }

    var activeInviteCode by remember(space.circle.inviteCode) { mutableStateOf(space.circle.inviteCode) }
    var copiedNotice by remember { mutableStateOf(false) }

    var albumTitle by remember { mutableStateOf("Camera Roll") }
    var albumCaption by remember { mutableStateOf("") }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPrepareAvatarPhoto(uri) { b64 ->
                avatarPhotoB64 = b64
            }
        }
    }

    val collectionPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAddCollectionPhoto(albumTitle.ifBlank { "Highlights" }, albumCaption, uri)
            albumCaption = ""
        }
    }

    LaunchedEffect(resolvedSpotify) {
        if (resolvedSpotify != null) {
            nowSpinningTitle = resolvedSpotify.title
            nowSpinningArtist = resolvedSpotify.artist
            nowSpinningArtUrl = resolvedSpotify.thumbnailUrl.orEmpty()
        }
    }

    val myMoments = remember(space.moments, currentUserId) {
        space.moments.filter { it.authorId == currentUserId }.take(6)
    }
    val pinnedPosts = remember(space.posts, me?.pinnedPostIds) {
        val ids = me?.pinnedPostIds ?: space.userAccount.pinnedPostIds
        ids.mapNotNull { pid -> space.posts.firstOrNull { it.id == pid } }
    }
    val myCollectionPhotos = remember(space.collectionPhotos, currentUserId) {
        space.collectionPhotos.filter { it.ownerId == currentUserId }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Card
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FriendAvatarBubble(
                    iconKey = iconKey,
                    photoB64 = avatarPhotoB64,
                    size = 64.dp,
                    highlightRing = nowSpinningTitle.isNotBlank()
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName.ifBlank { "Your Profile" },
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "${handle.ifBlank { "@you" }} • ${space.circle.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (bio.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = bio,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 3)
                ) { Text("Showcase") }
                SegmentedButton(
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 3)
                ) { Text("Edit") }
                SegmentedButton(
                    selected = subTab == 2,
                    onClick = { subTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(2, 3)
                ) { Text("Invites") }
            }

            when (subTab) {
                0 -> {
                    // Interests
                    val allInterests = me?.interests ?: space.userAccount.interests
                    if (allInterests.isNotEmpty()) {
                        Text(text = "Interests", style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            allInterests.forEach { tag ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Favorite Music / Now Spinning
                    if (nowSpinningTitle.isNotBlank()) {
                        Text(text = "Now Spinning", style = MaterialTheme.typography.titleSmall)
                        SpotifyTrackCard(
                            title = nowSpinningTitle,
                            artist = nowSpinningArtist,
                            spotifyUrl = spotifyLinkInput.ifBlank { space.userAccount.spotifyProfileUrl },
                            artUrl = nowSpinningArtUrl.ifBlank { null }
                        )
                    }

                    // Pinned Posts
                    Text(text = "Pinned Posts", style = MaterialTheme.typography.titleSmall)
                    if (pinnedPosts.isEmpty()) {
                        Text(
                            text = "Pin any favorite post from the Feed using the pin button on a post card.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        pinnedPosts.forEach { post ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PushPin,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = post.caption.ifBlank { post.trackTitle ?: post.mediaTypeEnum().label },
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = formatRelativeTime(post.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onTogglePinPost(post.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Unpin post")
                                    }
                                }
                            }
                        }
                    }

                    // Recently Shared Moments
                    Text(text = "Recently Shared Moments", style = MaterialTheme.typography.titleSmall)
                    if (myMoments.isEmpty()) {
                        Text(
                            text = "Your recent Moments appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(myMoments, key = { it.id }) { m ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.width(140.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        if (!m.mediaPreviewB64.isNullOrBlank()) {
                                            Base64Photo(
                                                base64 = m.mediaPreviewB64,
                                                contentDescription = m.caption,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(90.dp)
                                                    .clip(MaterialTheme.shapes.small)
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                        }
                                        Text(
                                            text = m.caption.ifBlank { m.trackTitle ?: m.mediaTypeEnum().label },
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = formatRelativeTime(m.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Personal Photo Collections
                    HorizontalDivider()
                    Text(text = "Personal Photo Collections", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = albumTitle,
                            onValueChange = { albumTitle = it },
                            label = { Text("Collection / Album") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = albumCaption,
                            onValueChange = { albumCaption = it },
                            label = { Text("Note") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            collectionPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Photo to Collection")
                    }

                    val grouped = myCollectionPhotos.groupBy { it.albumTitle }
                    grouped.forEach { (album, photos) ->
                        Text(
                            text = "$album (${photos.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(photos, key = { it.id }) { photo ->
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.width(136.dp)
                                ) {
                                    Box {
                                        Column {
                                            Base64Photo(
                                                base64 = photo.photoB64,
                                                contentDescription = photo.caption,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(110.dp)
                                            )
                                            if (photo.caption.isNotBlank()) {
                                                Text(
                                                    text = photo.caption,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(8.dp)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onDeleteCollectionPhoto(photo.id) },
                                            modifier = Modifier.align(Alignment.TopEnd)
                                        ) {
                                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Remove photo",
                                                    modifier = Modifier
                                                        .padding(4.dp)
                                                        .size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Edit Profile
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (avatarPhotoB64.isNullOrBlank()) "Upload Photo" else "Change Photo")
                        }
                        if (!avatarPhotoB64.isNullOrBlank()) {
                            TextButton(onClick = { avatarPhotoB64 = null }) {
                                Text("Use Icon Only")
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        KithIcons.avatarOptions.forEach { opt ->
                            val selected = iconKey == opt.key
                            Surface(
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable { iconKey = opt.key }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = opt.icon,
                                        contentDescription = opt.label,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = handle,
                        onValueChange = { handle = it },
                        label = { Text("Handle") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Short Bio") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(text = "Interests", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (SUGGESTED_INTERESTS + selectedInterests).distinct().forEach { tag ->
                            val checked = tag in selectedInterests
                            FilterChip(
                                selected = checked,
                                onClick = {
                                    if (checked) selectedInterests.remove(tag)
                                    else if (selectedInterests.size < 12) selectedInterests.add(tag)
                                },
                                label = { Text(tag) }
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customInterestInput,
                            onValueChange = { customInterestInput = it },
                            label = { Text("Add custom interest") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val clean = customInterestInput.trim().take(28)
                                if (clean.isNotBlank() && clean !in selectedInterests && selectedInterests.size < 12) {
                                    selectedInterests.add(clean)
                                    customInterestInput = ""
                                }
                            }
                        ) { Text("Add") }
                    }

                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Album, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Text(text = "Favorite Music & Spotify", style = MaterialTheme.typography.titleSmall)
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PROFILE_GENRES.forEach { genre ->
                            val checked = genre in selectedGenres
                            FilterChip(
                                selected = checked,
                                onClick = {
                                    if (checked) selectedGenres.remove(genre)
                                    else if (selectedGenres.size < 8) selectedGenres.add(genre)
                                },
                                label = { Text(genre) },
                                leadingIcon = if (checked) {
                                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }
                    OutlinedTextField(
                        value = artistsInput,
                        onValueChange = { artistsInput = it },
                        label = { Text("Favorite Artists (comma-separated)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = spotifyProfileInput,
                        onValueChange = { spotifyProfileInput = it },
                        label = { Text("Spotify Profile Link (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = spotifyLinkInput,
                            onValueChange = { spotifyLinkInput = it },
                            label = { Text("Now Spinning Spotify Link") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { onResolveSpotify(spotifyLinkInput) },
                            enabled = spotifyLinkInput.isNotBlank() && !isResolvingSpotify
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isResolvingSpotify) "…" else "Fetch")
                        }
                    }
                    OutlinedTextField(
                        value = nowSpinningTitle,
                        onValueChange = { nowSpinningTitle = it },
                        label = { Text("Now Spinning Track") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nowSpinningArtist,
                        onValueChange = { nowSpinningArtist = it },
                        label = { Text("Artist") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onSaveProfile(
                                displayName,
                                handle,
                                bio,
                                iconKey,
                                avatarPhotoB64,
                                selectedInterests.toList(),
                                selectedGenres.toList(),
                                artistsInput.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(8),
                                spotifyProfileInput.ifBlank { null },
                                nowSpinningTitle.ifBlank { null },
                                nowSpinningArtist.ifBlank { null },
                                spotifyLinkInput.ifBlank { null },
                                nowSpinningArtUrl.ifBlank { null }
                            )
                        },
                        enabled = !isBusy && displayName.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("Save Profile")
                    }
                }

                2 -> {
                    // Invites
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "Invite Friends to ${space.circle.name}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = "Only people you share this code with can join this circle.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = activeInviteCode,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Kith Invite Code", activeInviteCode))
                                            copiedNotice = true
                                        }
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (copiedNotice) "Copied" else "Copy")
                                    }
                                    IconButton(
                                        onClick = {
                                            copiedNotice = false
                                            onGenerateInviteCode { activeInviteCode = it }
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier.testTag("refresh_invite_button")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Generate new invite code")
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
