package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SpotifyTrackMetadata
import com.example.ui.CircleSpaceData
import com.example.ui.components.Base64Photo
import com.example.ui.components.FriendAvatarBubble
import com.example.ui.components.KithEmptyState
import com.example.ui.components.KithPillTabBar
import com.example.ui.components.KithPrimaryButton
import com.example.ui.components.KithSecondaryButton
import com.example.ui.components.KithSectionHeader
import com.example.ui.components.KithSpacing
import com.example.ui.components.KithSurfaceCard
import com.example.ui.components.KithTabOption
import com.example.ui.components.KithTextField
import com.example.ui.components.KithTonalPill
import com.example.ui.components.SpotifyTrackCard
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.KithIcons
import com.example.ui.theme.KithInviteCodeTextStyle
import com.example.ui.theme.LocalKithReducedMotion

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
    val reducedMotion = LocalKithReducedMotion.current

    var subTab by remember { mutableIntStateOf(0) } // 0 = Showcase, 1 = Edit, 2 = Invites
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
    var showAlbumComposer by remember { mutableStateOf(false) }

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
            showAlbumComposer = false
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
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KithSpacing.xl)
                .padding(bottom = KithSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(KithSpacing.lg)
        ) {
            // Editorial Profile Hero
            KithSurfaceCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FriendAvatarBubble(
                        iconKey = iconKey,
                        photoB64 = avatarPhotoB64,
                        size = 72.dp,
                        highlightRing = nowSpinningTitle.isNotBlank()
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = displayName.ifBlank { "Your Profile" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${handle.ifBlank { "@you" }} • ${space.circle.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (bio.isNotBlank()) {
                            Text(
                                text = bio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            KithPillTabBar(
                options = listOf(
                    KithTabOption(value = 0, label = "Showcase", icon = Icons.Rounded.Person),
                    KithTabOption(value = 1, label = "Edit", icon = Icons.Rounded.Edit),
                    KithTabOption(value = 2, label = "Invites", icon = Icons.Rounded.Key)
                ),
                selected = subTab,
                onSelect = { subTab = it }
            )

            AnimatedContent(
                targetState = subTab,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                    }
                },
                label = "profile_sub_tab"
            ) { currentTab ->
                when (currentTab) {
                    0 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(KithSpacing.lg)) {
                            // Favorite Music / Now Spinning
                            val myGenres = me?.musicGenres ?: space.userAccount.musicGenres
                            val myArtists = me?.topArtists ?: space.userAccount.topArtists
                            if (nowSpinningTitle.isNotBlank() || myGenres.isNotEmpty() || myArtists.isNotEmpty()) {
                                KithSectionHeader(title = "Music")
                                if (nowSpinningTitle.isNotBlank()) {
                                    SpotifyTrackCard(
                                        title = nowSpinningTitle,
                                        artist = nowSpinningArtist,
                                        spotifyUrl = spotifyLinkInput.ifBlank { space.userAccount.spotifyProfileUrl },
                                        artUrl = nowSpinningArtUrl.ifBlank { null }
                                    )
                                }
                                if (myGenres.isNotEmpty() || myArtists.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        myGenres.forEach { genre ->
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                                            ) {
                                                Text(
                                                    text = genre,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                        myArtists.forEach { artist ->
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                                            ) {
                                                Text(
                                                    text = artist,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Interests
                            val allInterests = me?.interests ?: space.userAccount.interests
                            if (allInterests.isNotEmpty()) {
                                KithSectionHeader(title = "Interests")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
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

                            // Pinned Posts
                            KithSectionHeader(
                                title = "Pinned Posts",
                                countBadge = if (pinnedPosts.isNotEmpty()) pinnedPosts.size.toString() else null
                            )
                            if (pinnedPosts.isEmpty()) {
                                KithSurfaceCard(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Text(
                                        text = "Pin favorite posts from the Feed to highlight them on your profile.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pinnedPosts.forEach { post ->
                                        KithSurfaceCard(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                            contentPadding = PaddingValues(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    modifier = Modifier.size(34.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.PushPin,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = post.caption.ifBlank { post.trackTitle ?: post.mediaTypeEnum().label },
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MaterialTheme.colorScheme.onSurface,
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
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Unpin post",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Recently Shared Moments
                            if (myMoments.isNotEmpty()) {
                                KithSectionHeader(
                                    title = "Recent Moments",
                                    countBadge = myMoments.size.toString()
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(myMoments, key = { it.id }) { m ->
                                        KithSurfaceCard(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                            contentPadding = PaddingValues(8.dp),
                                            modifier = Modifier.width(146.dp)
                                        ) {
                                            if (!m.mediaPreviewB64.isNullOrBlank()) {
                                                Base64Photo(
                                                    base64 = m.mediaPreviewB64,
                                                    contentDescription = m.caption,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(104.dp)
                                                        .clip(MaterialTheme.shapes.small)
                                                )
                                                Spacer(modifier = Modifier.height(8.dp))
                                            }
                                            Text(
                                                text = m.caption.ifBlank { m.trackTitle ?: m.mediaTypeEnum().label },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = formatRelativeTime(m.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            // Personal Photo Collections
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                            KithSectionHeader(
                                title = "Photo Collections",
                                countBadge = if (myCollectionPhotos.isNotEmpty()) myCollectionPhotos.size.toString() else null,
                                actionText = if (showAlbumComposer) "Cancel" else "Add Photo",
                                onActionClick = { showAlbumComposer = !showAlbumComposer }
                            )

                            if (showAlbumComposer) {
                                KithSurfaceCard(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            KithTextField(
                                                value = albumTitle,
                                                onValueChange = { albumTitle = it },
                                                label = "Album",
                                                modifier = Modifier.weight(1f)
                                            )
                                            KithTextField(
                                                value = albumCaption,
                                                onValueChange = { albumCaption = it },
                                                label = "Caption",
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        KithPrimaryButton(
                                            text = "Choose Photo",
                                            onClick = {
                                                collectionPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            enabled = !isBusy,
                                            icon = Icons.Rounded.AddPhotoAlternate,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }

                            if (myCollectionPhotos.isEmpty()) {
                                KithEmptyState(
                                    icon = Icons.Rounded.Collections,
                                    title = "Start a personal collection",
                                    subtitle = "Curate film rolls, trips, and favorite snapshots for friends to browse.",
                                    actionLabel = if (!showAlbumComposer) "Add First Photo" else null,
                                    onAction = if (!showAlbumComposer) {
                                        { showAlbumComposer = true }
                                    } else null
                                )
                            } else {
                                val grouped = myCollectionPhotos.groupBy { it.albumTitle }
                                grouped.forEach { (album, photos) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = album,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${photos.size} ${if (photos.size == 1) "photo" else "photos"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    // 2-column Pinterest-inspired gallery rows
                                    val pairs = photos.chunked(2)
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        pairs.forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                pair.forEach { photo ->
                                                    Surface(
                                                        shape = MaterialTheme.shapes.medium,
                                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                        border = BorderStroke(
                                                            0.8.dp,
                                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                                        ),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Box {
                                                            Column {
                                                                Base64Photo(
                                                                    base64 = photo.photoB64,
                                                                    contentDescription = photo.caption.ifBlank { album },
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .height(148.dp)
                                                                )
                                                                if (photo.caption.isNotBlank()) {
                                                                    Text(
                                                                        text = photo.caption,
                                                                        style = MaterialTheme.typography.bodySmall,
                                                                        color = MaterialTheme.colorScheme.onSurface,
                                                                        maxLines = 2,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                        modifier = Modifier.padding(10.dp)
                                                                    )
                                                                }
                                                            }
                                                            IconButton(
                                                                onClick = { onDeleteCollectionPhoto(photo.id) },
                                                                modifier = Modifier.align(Alignment.TopEnd)
                                                            ) {
                                                                Surface(
                                                                    shape = CircleShape,
                                                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                                        contentDescription = "Remove photo",
                                                                        tint = MaterialTheme.colorScheme.onSurface,
                                                                        modifier = Modifier
                                                                            .padding(6.dp)
                                                                            .size(16.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                if (pair.size == 1) {
                                                    Spacer(modifier = Modifier.weight(1f))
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
                        Column(verticalArrangement = Arrangement.spacedBy(KithSpacing.lg)) {
                            KithSurfaceCard(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "Avatar & Identity",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        KithSecondaryButton(
                                            text = if (avatarPhotoB64.isNullOrBlank()) "Upload Photo" else "Change Photo",
                                            onClick = {
                                                avatarPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            icon = Icons.Rounded.PhotoCamera
                                        )
                                        if (!avatarPhotoB64.isNullOrBlank()) {
                                            TextButton(onClick = { avatarPhotoB64 = null }) {
                                                Text("Use Icon")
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
                                                else MaterialTheme.colorScheme.surfaceContainer,
                                                border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                                else BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .clickable { iconKey = opt.key }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = opt.icon,
                                                        contentDescription = opt.label,
                                                        tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    KithTextField(
                                        value = displayName,
                                        onValueChange = { displayName = it },
                                        label = "Display Name",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    KithTextField(
                                        value = handle,
                                        onValueChange = { handle = it },
                                        label = "Handle",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    KithTextField(
                                        value = bio,
                                        onValueChange = { bio = it },
                                        label = "Short Bio",
                                        singleLine = false,
                                        maxLines = 3,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            KithSurfaceCard(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "Interests",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        (SUGGESTED_INTERESTS + selectedInterests).distinct().forEach { tag ->
                                            val checked = tag in selectedInterests
                                            KithTonalPill(
                                                text = tag,
                                                selected = checked,
                                                icon = if (checked) Icons.Rounded.Check else null,
                                                onClick = {
                                                    if (checked) selectedInterests.remove(tag)
                                                    else if (selectedInterests.size < 12) selectedInterests.add(tag)
                                                }
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        KithTextField(
                                            value = customInterestInput,
                                            onValueChange = { customInterestInput = it },
                                            label = "Custom interest",
                                            modifier = Modifier.weight(1f)
                                        )
                                        KithSecondaryButton(
                                            text = "Add",
                                            icon = Icons.Rounded.Add,
                                            onClick = {
                                                val clean = customInterestInput.trim().take(28)
                                                if (clean.isNotBlank() && clean !in selectedInterests && selectedInterests.size < 12) {
                                                    selectedInterests.add(clean)
                                                    customInterestInput = ""
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            KithSurfaceCard(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Album,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Music & Now Spinning",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PROFILE_GENRES.forEach { genre ->
                                            val checked = genre in selectedGenres
                                            KithTonalPill(
                                                text = genre,
                                                selected = checked,
                                                icon = if (checked) Icons.Rounded.Check else null,
                                                onClick = {
                                                    if (checked) selectedGenres.remove(genre)
                                                    else if (selectedGenres.size < 8) selectedGenres.add(genre)
                                                }
                                            )
                                        }
                                    }

                                    KithTextField(
                                        value = artistsInput,
                                        onValueChange = { artistsInput = it },
                                        label = "Favorite Artists",
                                        placeholder = "Separate with commas",
                                        singleLine = false,
                                        maxLines = 2,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    KithTextField(
                                        value = spotifyProfileInput,
                                        onValueChange = { spotifyProfileInput = it },
                                        label = "Spotify Profile Link (optional)",
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        KithTextField(
                                            value = spotifyLinkInput,
                                            onValueChange = { spotifyLinkInput = it },
                                            label = "Now Spinning Spotify Link",
                                            modifier = Modifier.weight(1f)
                                        )
                                        KithSecondaryButton(
                                            text = if (isResolvingSpotify) "…" else "Fetch",
                                            icon = Icons.Rounded.MusicNote,
                                            enabled = spotifyLinkInput.isNotBlank() && !isResolvingSpotify,
                                            onClick = { onResolveSpotify(spotifyLinkInput) }
                                        )
                                    }

                                    KithTextField(
                                        value = nowSpinningTitle,
                                        onValueChange = { nowSpinningTitle = it },
                                        label = "Track Title",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    KithTextField(
                                        value = nowSpinningArtist,
                                        onValueChange = { nowSpinningArtist = it },
                                        label = "Artist",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            KithPrimaryButton(
                                text = "Save Profile",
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
                                isLoading = isBusy,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    2 -> {
                        // Invites & Circle Members
                        Column(verticalArrangement = Arrangement.spacedBy(KithSpacing.lg)) {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.28f)
                                                )
                                            )
                                        )
                                        .padding(18.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Invite to ${space.circle.name}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }

                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                            border = BorderStroke(
                                                0.8.dp,
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = activeInviteCode,
                                                    style = KithInviteCodeTextStyle,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                IconButton(
                                                    onClick = {
                                                        copiedNotice = false
                                                        onGenerateInviteCode { activeInviteCode = it }
                                                    },
                                                    enabled = !isBusy,
                                                    modifier = Modifier.testTag("refresh_invite_button")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Refresh,
                                                        contentDescription = "Generate new invite code",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            KithSecondaryButton(
                                                text = if (copiedNotice) "Copied" else "Copy Code",
                                                icon = if (copiedNotice) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                                onClick = {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    cm?.setPrimaryClip(ClipData.newPlainText("Kith Invite Code", activeInviteCode))
                                                    copiedNotice = true
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                            KithPrimaryButton(
                                                text = "Share Invite",
                                                icon = Icons.Rounded.Share,
                                                onClick = {
                                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(
                                                            Intent.EXTRA_TEXT,
                                                            "Join my private circle \"${space.circle.name}\" on Kith using invite code: $activeInviteCode"
                                                        )
                                                    }
                                                    context.startActivity(Intent.createChooser(sendIntent, "Share invite code"))
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }

                            KithSectionHeader(
                                title = "In This Circle",
                                countBadge = space.members.size.toString()
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                space.members.forEach { member ->
                                    KithSurfaceCard(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                        contentPadding = PaddingValues(12.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            FriendAvatarBubble(
                                                iconKey = KithIcons.normalizeKey(member.avatarEmoji),
                                                photoB64 = member.avatarPhotoB64,
                                                size = 40.dp,
                                                highlightRing = !member.nowSpinningTitle.isNullOrBlank()
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = member.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = member.handle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (member.userId == currentUserId) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        text = "You",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
    }
}
