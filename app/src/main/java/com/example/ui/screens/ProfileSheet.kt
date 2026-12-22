package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DeviceContextHelper
import com.example.data.SpotifyTrackMetadata
import com.example.data.model.CircleMember
import com.example.data.model.SpinningTrackItem
import com.example.ui.CircleSpaceData
import kotlinx.coroutines.delay
import com.example.ui.components.Base64Photo
import com.example.ui.components.BatteryBadgePill
import com.example.ui.components.FreeStatusPill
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
import com.example.data.BirthdayHelper
import com.example.ui.components.LocationSearchField
import com.example.ui.components.PhotoCropDialog
import com.example.ui.components.SpotifyTrackCard
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.KithIcons
import com.example.ui.theme.LocalKithExtendedColors

private val PROFILE_GENRES = listOf(
    "Indie Folk", "Neo-Soul", "House", "Jazz", "Alt-Rock", "Lo-Fi", "Synth Pop", "R&B", "Ambient"
)

private val SUGGESTED_INTERESTS = listOf(
    "Film Photography", "Cooking", "Live Shows", "Hiking", "Coffee Shops",
    "Vinyl", "Road Trips", "Cinema", "Reading", "Cycling"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FriendProfileSheet(
    member: CircleMember,
    space: CircleSpaceData,
    currentUserId: String,
    onStartDm: (CircleMember) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalKithExtendedColors.current
    val batteryLabel = if (member.shareBattery) {
        DeviceContextHelper.formatBatteryFreshness(
            member.batteryPercent,
            member.batteryUpdatedAtMs ?: 0L
        )
    } else null
    val showHome = member.shareHomeAddress && !member.homeAddressLabel.isNullOrBlank()
    val pinnedPosts = remember(space.posts, member.pinnedPostIds) {
        member.pinnedPostIds.mapNotNull { pid -> space.posts.firstOrNull { it.id == pid } }
    }
    val memberPhotos = remember(space.collectionPhotos, member.userId) {
        space.collectionPhotos.filter { it.ownerId == member.userId }
    }
    val friendTracks = remember(member.spinningTracks, member.nowSpinningTitle) {
        member.parsedSpinningTracks()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "friend_header") {
                KithSurfaceCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        FriendAvatarBubble(
                            iconKey = member.avatarEmoji,
                            photoB64 = member.avatarPhotoB64,
                            size = 72.dp,
                            isFreeNow = member.isFreeNow(),
                            highlightRing = !member.nowSpinningTitle.isNullOrBlank()
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = member.displayName,
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = member.handle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (member.bio.isNotBlank()) {
                                Text(
                                    text = member.bio,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (member.isFreeNow() || batteryLabel != null) {
                item(key = "friend_status") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (member.isFreeNow()) {
                            FreeStatusPill(
                                label = member.freeStatusNote?.takeIf { it.isNotBlank() } ?: "Free right now"
                            )
                        }
                        if (batteryLabel != null) {
                            BatteryBadgePill(label = batteryLabel)
                        }
                    }
                }
            }

            if (member.userId != currentUserId) {
                item(key = "friend_dm") {
                    KithPrimaryButton(
                        text = "Message ${member.displayName}",
                        icon = Icons.AutoMirrored.Rounded.Chat,
                        onClick = {
                            onDismiss()
                            onStartDm(member)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (showHome) {
                item(key = "friend_home") {
                    KithSurfaceCard(
                        onClick = {
                            DeviceContextHelper.openNavigation(
                                context,
                                member.homeLat ?: 0.0,
                                member.homeLng ?: 0.0,
                                member.homeAddressLabel.orEmpty()
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Home,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Home", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    text = member.homeAddressLabel.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Directions,
                                contentDescription = "Navigate",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (friendTracks.isNotEmpty()) {
                item(key = "friend_spinning") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        KithSectionHeader(
                            title = if (friendTracks.size == 1) "Now Spinning" else "Spinning Songs",
                            countBadge = if (friendTracks.size > 1) friendTracks.size.toString() else null
                        )
                        friendTracks.forEach { track ->
                            SpotifyTrackCard(
                                title = track.title,
                                artist = track.artist,
                                spotifyUrl = track.url,
                                artUrl = track.artUrl
                            )
                        }
                    }
                }
            }

            if (member.interests.isNotEmpty() || member.musicGenres.isNotEmpty()) {
                item(key = "friend_tags") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        KithSectionHeader(title = "Interests & Music")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            member.interests.forEach { tag ->
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            member.musicGenres.forEach { genre ->
                                Surface(shape = CircleShape, color = ext.amberBg) {
                                    Text(
                                        text = genre,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ext.amberInk,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (pinnedPosts.isNotEmpty()) {
                item(key = "friend_pinned_hdr") {
                    KithSectionHeader(title = "Pinned Posts", countBadge = pinnedPosts.size.toString())
                }
                items(pinnedPosts, key = { "fp_${it.id}" }) { post ->
                    KithSurfaceCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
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
                        }
                    }
                }
            }

            if (memberPhotos.isNotEmpty()) {
                item(key = "friend_photos") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        KithSectionHeader(title = "Photos", countBadge = memberPhotos.size.toString())
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(memberPhotos, key = { it.id }) { p ->
                                Base64Photo(
                                    base64 = p.photoB64,
                                    contentDescription = p.caption.ifBlank { p.albumTitle },
                                    modifier = Modifier
                                        .size(132.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileSheet(
    space: CircleSpaceData,
    currentUserId: String,
    customInterestsLibrary: List<String>,
    customGenresLibrary: List<String>,
    shareBatteryInitial: Boolean,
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
        nowSpinningArtUrl: String?,
        homeAddressLabel: String?,
        homeLat: Double?,
        homeLng: Double?,
        shareHomeAddress: Boolean,
        shareBattery: Boolean,
        spinningTracks: List<SpinningTrackItem>,
        birthdayMonth: Int?,
        birthdayDay: Int?,
        quiet: Boolean
    ) -> Unit,
    onTogglePinPost: (String) -> Unit,
    onAddCollectionPhoto: (albumTitle: String, caption: String, uri: Uri) -> Unit,
    onDeleteCollectionPhoto: (photoId: String) -> Unit,
    onToggleFree: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onDismiss: () -> Unit,
    autoSaveProfile: Boolean = true
) {
    val me = space.currentMember
    val ext = LocalKithExtendedColors.current

    var subTab by remember { mutableIntStateOf(0) } // 0 = Profile, 1 = Edit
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
    var customGenreInput by remember { mutableStateOf("") }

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
    val spinningTracks = remember(me) {
        mutableStateListOf<SpinningTrackItem>().apply {
            addAll(me?.parsedSpinningTracks().orEmpty())
        }
    }
    var autoSavedLabel by remember { mutableStateOf<String?>(null) }
    var initialRenderSkipped by remember { mutableStateOf(false) }

    var homeAddressLabel by remember(me) {
        mutableStateOf(me?.homeAddressLabel ?: space.userAccount.homeAddressLabel.orEmpty())
    }
    var homeLat by remember(me) { mutableStateOf(me?.homeLat ?: space.userAccount.homeLat) }
    var homeLng by remember(me) { mutableStateOf(me?.homeLng ?: space.userAccount.homeLng) }
    var shareHomeAddress by remember(me) {
        mutableStateOf(me?.shareHomeAddress ?: space.userAccount.shareHomeAddress)
    }
    var shareBattery by remember(shareBatteryInitial) { mutableStateOf(shareBatteryInitial) }
    var birthdayMonth by remember(me) { mutableStateOf(me?.birthdayMonth ?: space.userAccount.birthdayMonth) }
    var birthdayDay by remember(me) { mutableStateOf(me?.birthdayDay ?: space.userAccount.birthdayDay) }
    var pendingAvatarCropUri by remember { mutableStateOf<Uri?>(null) }

    var albumTitle by remember { mutableStateOf("Camera Roll") }
    var albumCaption by remember { mutableStateOf("") }
    var showAlbumComposer by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingAvatarCropUri = uri
        }
    }

    pendingAvatarCropUri?.let { uriToCrop ->
        PhotoCropDialog(
            sourceUri = uriToCrop,
            title = "Crop profile photo",
            isCircularMask = true,
            allowAspectChange = false,
            maxOutputDim = 512,
            onDismiss = { pendingAvatarCropUri = null },
            onCropped = { result ->
                pendingAvatarCropUri = null
                avatarPhotoB64 = result.jpegBase64
            }
        )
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
            val item = SpinningTrackItem(
                title = resolvedSpotify.title,
                artist = resolvedSpotify.artist,
                url = spotifyLinkInput,
                artUrl = resolvedSpotify.thumbnailUrl.orEmpty()
            )
            if (spinningTracks.none { it.title.equals(item.title, true) && it.artist.equals(item.artist, true) } && spinningTracks.size < 8) {
                spinningTracks.add(0, item)
            }
        }
    }

    LaunchedEffect(
        autoSaveProfile,
        subTab,
        displayName,
        handle,
        bio,
        iconKey,
        avatarPhotoB64,
        selectedInterests.toList(),
        selectedGenres.toList(),
        artistsInput,
        spotifyProfileInput,
        homeAddressLabel,
        homeLat,
        homeLng,
        shareHomeAddress,
        shareBattery,
        spinningTracks.toList(),
        birthdayMonth,
        birthdayDay
    ) {
        if (!autoSaveProfile || subTab != 1 || displayName.isBlank()) return@LaunchedEffect
        if (!initialRenderSkipped) {
            initialRenderSkipped = true
            return@LaunchedEffect
        }
        autoSavedLabel = "Saving…"
        delay(1100)
        val primary = spinningTracks.firstOrNull()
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
            primary?.title ?: nowSpinningTitle.ifBlank { null },
            primary?.artist ?: nowSpinningArtist.ifBlank { null },
            primary?.url ?: spotifyLinkInput.ifBlank { null },
            primary?.artUrl ?: nowSpinningArtUrl.ifBlank { null },
            homeAddressLabel.trim().ifBlank { null },
            homeLat,
            homeLng,
            shareHomeAddress,
            shareBattery,
            spinningTracks.toList(),
            birthdayMonth,
            birthdayDay,
            true
        )
        autoSavedLabel = "Saved"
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
    val groupedAlbums = remember(myCollectionPhotos) {
        myCollectionPhotos.groupBy { it.albumTitle }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                start = KithSpacing.xl,
                end = KithSpacing.xl,
                bottom = KithSpacing.xxl
            ),
            verticalArrangement = Arrangement.spacedBy(KithSpacing.lg)
        ) {
            item(key = "profile_header") {
                KithSurfaceCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(24.dp),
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
                            isFreeNow = me?.isFreeNow() == true,
                            highlightRing = nowSpinningTitle.isNotBlank()
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = displayName.ifBlank { "Your Profile" },
                                style = MaterialTheme.typography.headlineSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${handle.ifBlank { "@you" }} · ${space.circle.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (bio.isNotBlank()) {
                                Text(
                                    text = bio,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item(key = "profile_quick_actions") {
                val amFreeNow = me?.isFreeNow() == true
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onToggleFree,
                        shape = CircleShape,
                        color = if (amFreeNow) ext.freeBg else MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(
                            0.8.dp,
                            if (amFreeNow) ext.freeInk.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("im_free_toggle_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WavingHand,
                                contentDescription = null,
                                tint = if (amFreeNow) ext.freeInk else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (amFreeNow) "Free now" else "Set Free",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (amFreeNow) ext.freeInk else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                    Surface(
                        onClick = onOpenSettings,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            item(key = "profile_tabs") {
                KithPillTabBar(
                    options = listOf(
                        KithTabOption(value = 0, label = "Profile", icon = Icons.Rounded.Person),
                        KithTabOption(value = 1, label = "Edit", icon = Icons.Rounded.Edit)
                    ),
                    selected = subTab,
                    onSelect = { subTab = it }
                )
            }

            if (subTab == 0) {
                val myGenres = me?.musicGenres ?: space.userAccount.musicGenres
                val myArtists = me?.topArtists ?: space.userAccount.topArtists
                if (spinningTracks.isNotEmpty() || nowSpinningTitle.isNotBlank() || myGenres.isNotEmpty() || myArtists.isNotEmpty()) {
                    item(key = "profile_music") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            KithSectionHeader(
                                title = if (spinningTracks.size > 1) "Spinning Songs" else "Music",
                                countBadge = if (spinningTracks.size > 1) spinningTracks.size.toString() else null
                            )
                            if (spinningTracks.isNotEmpty()) {
                                spinningTracks.forEach { track ->
                                    SpotifyTrackCard(
                                        title = track.title,
                                        artist = track.artist,
                                        spotifyUrl = track.url ?: space.userAccount.spotifyProfileUrl,
                                        artUrl = track.artUrl
                                    )
                                }
                            } else if (nowSpinningTitle.isNotBlank()) {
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
                                        Surface(shape = CircleShape, color = ext.amberBg) {
                                            Text(
                                                text = genre,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ext.amberInk,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    myArtists.forEach { artist ->
                                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer) {
                                            Text(
                                                text = artist,
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val allInterests = me?.interests ?: space.userAccount.interests
                if (allInterests.isNotEmpty()) {
                    item(key = "profile_interests") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            KithSectionHeader(title = "Interests")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                allInterests.forEach { tag ->
                                    Surface(shape = CircleShape, color = ext.sageBg) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ext.sageInk,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "profile_pinned_hdr") {
                    KithSectionHeader(
                        title = "Pinned Posts",
                        countBadge = if (pinnedPosts.isNotEmpty()) pinnedPosts.size.toString() else null
                    )
                }
                if (pinnedPosts.isEmpty()) {
                    item(key = "profile_pinned_empty") {
                        KithSurfaceCard(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Text(
                                text = "Pin favorite posts from the Feed to keep them on your profile.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(pinnedPosts, key = { "pin_${it.id}" }) { post ->
                        KithSurfaceCard(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            contentPadding = PaddingValues(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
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

                if (myMoments.isNotEmpty()) {
                    item(key = "profile_moments") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            KithSectionHeader(title = "Recent Moments", countBadge = myMoments.size.toString())
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(myMoments, key = { it.id }) { m ->
                                    KithSurfaceCard(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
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
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }
                                        Text(
                                            text = m.caption.ifBlank { m.trackTitle ?: m.mediaTypeEnum().label },
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "profile_albums_hdr") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        KithSectionHeader(
                            title = "Photo Albums",
                            countBadge = if (myCollectionPhotos.isNotEmpty()) myCollectionPhotos.size.toString() else null,
                            actionText = if (showAlbumComposer) "Cancel" else "Add photo",
                            onActionClick = { showAlbumComposer = !showAlbumComposer }
                        )
                        if (showAlbumComposer) {
                            KithSurfaceCard(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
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
                                        text = "Choose photo",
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
                    }
                }

                if (myCollectionPhotos.isEmpty()) {
                    item(key = "profile_albums_empty") {
                        KithEmptyState(
                            icon = Icons.Rounded.Collections,
                            title = "Start a personal album",
                            subtitle = "Keep trips, film rolls, and favorite snapshots for friends.",
                            actionLabel = if (!showAlbumComposer) "Add first photo" else null,
                            onAction = if (!showAlbumComposer) { { showAlbumComposer = true } } else null
                        )
                    }
                } else {
                    groupedAlbums.forEach { (album, photos) ->
                        item(key = "album_title_$album") {
                            Text(album, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        val rows = photos.chunked(2)
                        items(rows.size, key = { idx -> "album_row_${album}_$idx" }) { idx ->
                            val pair = rows[idx]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { photo ->
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box {
                                            Column {
                                                Base64Photo(
                                                    base64 = photo.photoB64,
                                                    contentDescription = photo.caption.ifBlank { album },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(140.dp)
                                                )
                                                if (photo.caption.isNotBlank()) {
                                                    Text(
                                                        text = photo.caption,
                                                        style = MaterialTheme.typography.bodySmall,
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
                                                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.9f)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Remove photo",
                                                        modifier = Modifier.padding(6.dp).size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                // Edit Tab
                item(key = "edit_identity") {
                    KithSurfaceCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Identity", style = MaterialTheme.typography.titleSmall)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                KithSecondaryButton(
                                    text = if (avatarPhotoB64.isNullOrBlank()) "Upload photo" else "Change photo",
                                    onClick = {
                                        avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    icon = Icons.Rounded.PhotoCamera
                                )
                                if (!avatarPhotoB64.isNullOrBlank()) {
                                    TextButton(onClick = { avatarPhotoB64 = null }) { Text("Use icon") }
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
                                        else BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { iconKey = opt.key }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(opt.icon, contentDescription = opt.label, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                            KithTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = "Display name",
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
                                label = "Bio",
                                singleLine = false,
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            // Optional birthday (month & day only — shown in Countdowns)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (birthdayMonth != null && birthdayDay != null) {
                                            "Birthday: ${BirthdayHelper.MONTH_SHORT[birthdayMonth!! - 1]} $birthdayDay"
                                        } else {
                                            "Birthday (optional, month & day)"
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    if (birthdayMonth != null || birthdayDay != null) {
                                        TextButton(onClick = {
                                            birthdayMonth = null
                                            birthdayDay = null
                                        }) { Text("Clear") }
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(12) { idx ->
                                        val m = idx + 1
                                        KithTonalPill(
                                            text = BirthdayHelper.MONTH_SHORT[idx],
                                            selected = birthdayMonth == m,
                                            onClick = {
                                                birthdayMonth = m
                                                val maxD = BirthdayHelper.maxDaysInMonth(m)
                                                birthdayDay = (birthdayDay ?: 1).coerceIn(1, maxD)
                                            }
                                        )
                                    }
                                }
                                birthdayMonth?.let { m ->
                                    val maxD = BirthdayHelper.maxDaysInMonth(m)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(maxD) { idx ->
                                            val d = idx + 1
                                            KithTonalPill(
                                                text = "$d",
                                                selected = birthdayDay == d,
                                                onClick = { birthdayDay = d }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "edit_home_battery") {
                    KithSurfaceCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Home address & battery", style = MaterialTheme.typography.titleSmall)
                            LocationSearchField(
                                value = homeAddressLabel,
                                onValueChange = {
                                    homeAddressLabel = it
                                    homeLat = null
                                    homeLng = null
                                },
                                onLocationSelected = { loc ->
                                    homeAddressLabel = loc.label
                                    homeLat = loc.latitude
                                    homeLng = loc.longitude
                                },
                                label = "Home address or neighborhood (optional)",
                                leadingIcon = Icons.Rounded.Home,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Share home with circle", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "Let friends tap Navigate from your profile & map",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = shareHomeAddress, onCheckedChange = { shareHomeAddress = it })
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Share battery level", style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "Opt-in percentage on map & profile",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(checked = shareBattery, onCheckedChange = { shareBattery = it })
                            }
                        }
                    }
                }

                item(key = "edit_interests") {
                    KithSurfaceCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Interests (add anything custom)", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                (SUGGESTED_INTERESTS + customInterestsLibrary + selectedInterests).distinct().forEach { tag ->
                                    val checked = tag in selectedInterests
                                    KithTonalPill(
                                        text = tag,
                                        selected = checked,
                                        icon = if (checked) Icons.Rounded.Check else null,
                                        onClick = {
                                            if (checked) selectedInterests.remove(tag)
                                            else if (selectedInterests.size < 16) selectedInterests.add(tag)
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
                                        if (clean.isNotBlank() && clean !in selectedInterests && selectedInterests.size < 16) {
                                            selectedInterests.add(clean)
                                            customInterestInput = ""
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                item(key = "edit_music") {
                    KithSurfaceCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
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
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("Music & Now Spinning", style = MaterialTheme.typography.titleSmall)
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                (PROFILE_GENRES + customGenresLibrary + selectedGenres).distinct().forEach { genre ->
                                    val checked = genre in selectedGenres
                                    KithTonalPill(
                                        text = genre,
                                        selected = checked,
                                        icon = if (checked) Icons.Rounded.Check else null,
                                        onClick = {
                                            if (checked) selectedGenres.remove(genre)
                                            else if (selectedGenres.size < 14) selectedGenres.add(genre)
                                        }
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KithTextField(
                                    value = customGenreInput,
                                    onValueChange = { customGenreInput = it },
                                    label = "Custom genre",
                                    modifier = Modifier.weight(1f)
                                )
                                KithSecondaryButton(
                                    text = "Add",
                                    icon = Icons.Rounded.Add,
                                    onClick = {
                                        val clean = customGenreInput.trim().take(28)
                                        if (clean.isNotBlank() && clean !in selectedGenres && selectedGenres.size < 14) {
                                            selectedGenres.add(clean)
                                            customGenreInput = ""
                                        }
                                    }
                                )
                            }
                            KithTextField(
                                value = artistsInput,
                                onValueChange = { artistsInput = it },
                                label = "Favorite artists",
                                placeholder = "Comma separated",
                                modifier = Modifier.fillMaxWidth()
                            )
                            KithTextField(
                                value = spotifyProfileInput,
                                onValueChange = { spotifyProfileInput = it },
                                label = "Spotify profile link (optional)",
                                modifier = Modifier.fillMaxWidth()
                            )
                            com.example.ui.components.DeezerMusicSearchPicker(
                                selectedTrackTitle = "",
                                label = "Add a Spinning Song (${spinningTracks.size}/8)",
                                onTrackSelected = { track ->
                                    val item = SpinningTrackItem(
                                        title = track.title,
                                        artist = track.artist,
                                        url = track.externalUrl,
                                        artUrl = track.coverUrl.orEmpty()
                                    )
                                    if (spinningTracks.none { it.title.equals(item.title, true) && it.artist.equals(item.artist, true) } && spinningTracks.size < 8) {
                                        spinningTracks.add(item)
                                    }
                                    nowSpinningTitle = spinningTracks.firstOrNull()?.title ?: track.title
                                    nowSpinningArtist = spinningTracks.firstOrNull()?.artist ?: track.artist
                                    nowSpinningArtUrl = (spinningTracks.firstOrNull()?.artUrl ?: track.coverUrl).orEmpty()
                                    spotifyLinkInput = spinningTracks.firstOrNull()?.url ?: track.externalUrl
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            spinningTracks.forEachIndexed { idx, track ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        SpotifyTrackCard(
                                            title = track.title,
                                            artist = track.artist,
                                            spotifyUrl = track.url,
                                            artUrl = track.artUrl
                                        )
                                    }
                                    IconButton(onClick = {
                                        spinningTracks.removeAt(idx)
                                        val first = spinningTracks.firstOrNull()
                                        nowSpinningTitle = first?.title.orEmpty()
                                        nowSpinningArtist = first?.artist.orEmpty()
                                        nowSpinningArtUrl = first?.artUrl.orEmpty()
                                        spotifyLinkInput = first?.url.orEmpty()
                                    }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove song",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KithTextField(
                                    value = spotifyLinkInput,
                                    onValueChange = { spotifyLinkInput = it },
                                    label = "Or paste Spotify link",
                                    modifier = Modifier.weight(1f)
                                )
                                KithSecondaryButton(
                                    text = if (isResolvingSpotify) "…" else "Fetch",
                                    icon = Icons.Rounded.MusicNote,
                                    enabled = spotifyLinkInput.isNotBlank() && !isResolvingSpotify,
                                    onClick = { onResolveSpotify(spotifyLinkInput) }
                                )
                            }
                        }
                    }
                }

                item(key = "edit_save") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (autoSaveProfile && autoSavedLabel != null) {
                            Text(
                                text = "Auto-save: $autoSavedLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        KithPrimaryButton(
                            text = if (autoSaveProfile) "Save now" else "Save profile",
                            onClick = {
                                val primary = spinningTracks.firstOrNull()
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
                                    primary?.title ?: nowSpinningTitle.ifBlank { null },
                                    primary?.artist ?: nowSpinningArtist.ifBlank { null },
                                    primary?.url ?: spotifyLinkInput.ifBlank { null },
                                    primary?.artUrl ?: nowSpinningArtUrl.ifBlank { null },
                                    homeAddressLabel.trim().ifBlank { null },
                                    homeLat,
                                    homeLng,
                                    shareHomeAddress,
                                    shareBattery,
                                    spinningTracks.toList(),
                                    birthdayMonth,
                                    birthdayDay,
                                    false
                                )
                            },
                            enabled = !isBusy && displayName.isNotBlank(),
                            isLoading = isBusy,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
