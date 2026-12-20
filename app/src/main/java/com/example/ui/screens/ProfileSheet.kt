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
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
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
import com.example.ui.CircleSpaceData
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
import com.example.ui.components.SpotifyTrackCard
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.AmberBento
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.KithIcons
import com.example.ui.theme.KithInviteCodeTextStyle
import com.example.ui.theme.LocalKithReducedMotion
import com.example.ui.theme.MistySage
import com.example.ui.theme.SageConfirmed
import com.example.ui.theme.SunsetTerracotta
import com.example.ui.theme.WarmCanvas
import com.example.ui.theme.WarmSandContainer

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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = WarmCanvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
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

            if (member.isFreeNow() || batteryLabel != null) {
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

            if (member.userId != currentUserId) {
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

            if (showHome) {
                KithSurfaceCard(
                    onClick = {
                        DeviceContextHelper.openNavigation(
                            context,
                            member.homeLat ?: 0.0,
                            member.homeLng ?: 0.0,
                            member.homeAddressLabel.orEmpty()
                        )
                    },
                    containerColor = WarmSandContainer,
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.size(40.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Home, contentDescription = null, tint = CharcoalInk, modifier = Modifier.size(20.dp))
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
                        Icon(Icons.Rounded.Directions, contentDescription = "Navigate", tint = SunsetTerracotta)
                    }
                }
            }

            if (!member.nowSpinningTitle.isNullOrBlank()) {
                KithSectionHeader(title = "Now Spinning")
                SpotifyTrackCard(
                    title = member.nowSpinningTitle,
                    artist = member.nowSpinningArtist.orEmpty(),
                    spotifyUrl = member.nowSpinningUrl,
                    artUrl = member.nowSpinningArtUrl
                )
            }

            if (member.interests.isNotEmpty() || member.musicGenres.isNotEmpty()) {
                KithSectionHeader(title = "Interests & Music")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    member.interests.forEach { tag ->
                        Surface(shape = CircleShape, color = WarmSandContainer) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                    member.musicGenres.forEach { genre ->
                        Surface(shape = CircleShape, color = AmberBento) {
                            Text(
                                text = genre,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            if (pinnedPosts.isNotEmpty()) {
                KithSectionHeader(title = "Pinned Posts", countBadge = pinnedPosts.size.toString())
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pinnedPosts.forEach { post ->
                        KithSurfaceCard(
                            containerColor = WarmSandContainer,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.PushPin, contentDescription = null, tint = SunsetTerracotta, modifier = Modifier.size(16.dp))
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
            }

            if (memberPhotos.isNotEmpty()) {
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
        shareHomeAddress: Boolean,
        shareBattery: Boolean
    ) -> Unit,
    onUpdateCircleIdentity: (name: String, desc: String, coverPhotoB64: String?) -> Unit,
    onToggleCircleAdmin: (targetUid: String, makeAdmin: Boolean) -> Unit,
    onRemoveCircleMember: (targetUid: String) -> Unit,
    onOpenFriendProfile: (CircleMember) -> Unit,
    onTogglePinPost: (String) -> Unit,
    onAddCollectionPhoto: (albumTitle: String, caption: String, uri: Uri) -> Unit,
    onDeleteCollectionPhoto: (photoId: String) -> Unit,
    onGenerateInviteCode: ((String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val me = space.currentMember
    val context = LocalContext.current
    val reducedMotion = LocalKithReducedMotion.current
    val isAdmin = space.circle.isAdmin(currentUserId)

    var subTab by remember { mutableIntStateOf(0) } // 0 = Showcase, 1 = Edit, 2 = Circle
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

    var homeAddressLabel by remember(me) {
        mutableStateOf(me?.homeAddressLabel ?: space.userAccount.homeAddressLabel.orEmpty())
    }
    var shareHomeAddress by remember(me) {
        mutableStateOf(me?.shareHomeAddress ?: space.userAccount.shareHomeAddress)
    }
    var shareBattery by remember(shareBatteryInitial) { mutableStateOf(shareBatteryInitial) }

    var editCircleName by remember(space.circle.id, space.circle.name) { mutableStateOf(space.circle.name) }
    var editCircleDesc by remember(space.circle.id, space.circle.description) { mutableStateOf(space.circle.description) }
    var editCircleCover by remember(space.circle.id, space.circle.coverPhotoB64) { mutableStateOf(space.circle.coverPhotoB64) }
    var memberToRemove by remember { mutableStateOf<CircleMember?>(null) }

    var activeInviteCode by remember(space.circle.inviteCode) { mutableStateOf(space.circle.inviteCode) }
    var copiedNotice by remember { mutableStateOf(false) }

    var albumTitle by remember { mutableStateOf("Camera Roll") }
    var albumCaption by remember { mutableStateOf("") }
    var showAlbumComposer by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPrepareAvatarPhoto(uri) { b64 -> avatarPhotoB64 = b64 }
        }
    }

    val circleCoverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPrepareAvatarPhoto(uri) { b64 -> editCircleCover = b64 }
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
        containerColor = WarmCanvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KithSpacing.xl)
                .padding(bottom = KithSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(KithSpacing.lg)
        ) {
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

            KithPillTabBar(
                options = listOf(
                    KithTabOption(value = 0, label = "Profile", icon = Icons.Rounded.Person),
                    KithTabOption(value = 1, label = "Edit", icon = Icons.Rounded.Edit),
                    KithTabOption(value = 2, label = "Circle", icon = Icons.Rounded.Key)
                ),
                selected = subTab,
                onSelect = { subTab = it }
            )

            AnimatedContent(
                targetState = subTab,
                transitionSpec = {
                    if (reducedMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    else fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                },
                label = "profile_sub_tab"
            ) { currentTab ->
                when (currentTab) {
                    0 -> {
                        Column(verticalArrangement = Arrangement.spacedBy(KithSpacing.lg)) {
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
                                            Surface(shape = CircleShape, color = AmberBento) {
                                                Text(
                                                    text = genre,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                        myArtists.forEach { artist ->
                                            Surface(shape = CircleShape, color = WarmSandContainer) {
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

                            val allInterests = me?.interests ?: space.userAccount.interests
                            if (allInterests.isNotEmpty()) {
                                KithSectionHeader(title = "Interests")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    allInterests.forEach { tag ->
                                        Surface(shape = CircleShape, color = MistySage) {
                                            Text(
                                                text = tag,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = SageConfirmed,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            KithSectionHeader(
                                title = "Pinned Posts",
                                countBadge = if (pinnedPosts.isNotEmpty()) pinnedPosts.size.toString() else null
                            )
                            if (pinnedPosts.isEmpty()) {
                                KithSurfaceCard(
                                    containerColor = WarmSandContainer,
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Text(
                                        text = "Pin favorite posts from the Feed to keep them on your profile.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pinnedPosts.forEach { post ->
                                        KithSurfaceCard(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                            contentPadding = PaddingValues(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.PushPin, contentDescription = null, tint = SunsetTerracotta, modifier = Modifier.size(18.dp))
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
                            }

                            if (myMoments.isNotEmpty()) {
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

                            HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            KithSectionHeader(
                                title = "Photo Albums",
                                countBadge = if (myCollectionPhotos.isNotEmpty()) myCollectionPhotos.size.toString() else null,
                                actionText = if (showAlbumComposer) "Cancel" else "Add photo",
                                onActionClick = { showAlbumComposer = !showAlbumComposer }
                            )

                            if (showAlbumComposer) {
                                KithSurfaceCard(
                                    containerColor = WarmSandContainer,
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            KithTextField(value = albumTitle, onValueChange = { albumTitle = it }, label = "Album", modifier = Modifier.weight(1f))
                                            KithTextField(value = albumCaption, onValueChange = { albumCaption = it }, label = "Caption", modifier = Modifier.weight(1f))
                                        }
                                        KithPrimaryButton(
                                            text = "Choose photo",
                                            onClick = {
                                                collectionPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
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
                                    title = "Start a personal album",
                                    subtitle = "Keep trips, film rolls, and favorite snapshots for friends.",
                                    actionLabel = if (!showAlbumComposer) "Add first photo" else null,
                                    onAction = if (!showAlbumComposer) { { showAlbumComposer = true } } else null
                                )
                            } else {
                                val grouped = myCollectionPhotos.groupBy { it.albumTitle }
                                grouped.forEach { (album, photos) ->
                                    Text(album, style = MaterialTheme.typography.titleSmall, color = SunsetTerracotta)
                                    photos.chunked(2).forEach { pair ->
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                                                modifier = Modifier.fillMaxWidth().height(140.dp)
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
                                                            Surface(shape = CircleShape, color = WarmCanvas.copy(alpha = 0.9f)) {
                                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove photo", modifier = Modifier.padding(6.dp).size(16.dp))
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
                        }
                    }

                    1 -> {
                        // Edit Profile, Custom Interests/Genres, Home Address & Battery Opt-in
                        Column(verticalArrangement = Arrangement.spacedBy(KithSpacing.lg)) {
                            KithSurfaceCard(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Identity", style = MaterialTheme.typography.titleSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        KithSecondaryButton(
                                            text = if (avatarPhotoB64.isNullOrBlank()) "Upload photo" else "Change photo",
                                            onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                            icon = Icons.Rounded.PhotoCamera
                                        )
                                        if (!avatarPhotoB64.isNullOrBlank()) {
                                            TextButton(onClick = { avatarPhotoB64 = null }) { Text("Use icon") }
                                        }
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        KithIcons.avatarOptions.forEach { opt ->
                                            val selected = iconKey == opt.key
                                            Surface(
                                                shape = CircleShape,
                                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else WarmSandContainer,
                                                border = if (selected) BorderStroke(2.dp, SunsetTerracotta) else BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                    KithTextField(value = displayName, onValueChange = { displayName = it }, label = "Display name", modifier = Modifier.fillMaxWidth())
                                    KithTextField(value = handle, onValueChange = { handle = it }, label = "Handle", modifier = Modifier.fillMaxWidth())
                                    KithTextField(value = bio, onValueChange = { bio = it }, label = "Bio", singleLine = false, maxLines = 3, modifier = Modifier.fillMaxWidth())
                                }
                            }

                            KithSurfaceCard(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Home address & battery", style = MaterialTheme.typography.titleSmall)
                                    KithTextField(
                                        value = homeAddressLabel,
                                        onValueChange = { homeAddressLabel = it },
                                        label = "Home address or neighborhood (optional)",
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Share home with circle", style = MaterialTheme.typography.bodyMedium)
                                            Text("Let friends tap Navigate from your profile", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                            Text("Opt-in percentage on map & profile", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(checked = shareBattery, onCheckedChange = { shareBattery = it })
                                    }
                                }
                            }

                            KithSurfaceCard(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Interests (add anything custom)", style = MaterialTheme.typography.titleSmall)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        KithTextField(value = customInterestInput, onValueChange = { customInterestInput = it }, label = "Custom interest", modifier = Modifier.weight(1f))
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

                            KithSurfaceCard(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                contentPadding = PaddingValues(16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.Album, contentDescription = null, tint = SunsetTerracotta, modifier = Modifier.size(18.dp))
                                        Text("Music & Now Spinning", style = MaterialTheme.typography.titleSmall)
                                    }
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        KithTextField(value = customGenreInput, onValueChange = { customGenreInput = it }, label = "Custom genre", modifier = Modifier.weight(1f))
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
                                    KithTextField(value = artistsInput, onValueChange = { artistsInput = it }, label = "Favorite artists", placeholder = "Comma separated", modifier = Modifier.fillMaxWidth())
                                    KithTextField(value = spotifyProfileInput, onValueChange = { spotifyProfileInput = it }, label = "Spotify profile link (optional)", modifier = Modifier.fillMaxWidth())
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        KithTextField(value = spotifyLinkInput, onValueChange = { spotifyLinkInput = it }, label = "Now Spinning Spotify link", modifier = Modifier.weight(1f))
                                        KithSecondaryButton(
                                            text = if (isResolvingSpotify) "…" else "Fetch",
                                            icon = Icons.Rounded.MusicNote,
                                            enabled = spotifyLinkInput.isNotBlank() && !isResolvingSpotify,
                                            onClick = { onResolveSpotify(spotifyLinkInput) }
                                        )
                                    }
                                    KithTextField(value = nowSpinningTitle, onValueChange = { nowSpinningTitle = it }, label = "Track title", modifier = Modifier.fillMaxWidth())
                                    KithTextField(value = nowSpinningArtist, onValueChange = { nowSpinningArtist = it }, label = "Artist", modifier = Modifier.fillMaxWidth())
                                }
                            }

                            KithPrimaryButton(
                                text = "Save profile",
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
                                        nowSpinningArtUrl.ifBlank { null },
                                        homeAddressLabel.trim().ifBlank { null },
                                        shareHomeAddress,
                                        shareBattery
                                    )
                                },
                                enabled = !isBusy && displayName.isNotBlank(),
                                isLoading = isBusy,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    2 -> {
                        // Invites, Circle Identity & Multi-Admin Governance
                        Column(verticalArrangement = Arrangement.spacedBy(KithSpacing.lg)) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = AmberBento,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = SunsetTerracotta, modifier = Modifier.size(18.dp))
                                        Text("Invite to ${space.circle.name}", style = MaterialTheme.typography.titleMedium)
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = activeInviteCode, style = KithInviteCodeTextStyle, color = CharcoalInk)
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

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        KithSecondaryButton(
                                            text = if (copiedNotice) "Copied" else "Copy",
                                            icon = if (copiedNotice) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(ClipData.newPlainText("Kith Invite Code", activeInviteCode))
                                                copiedNotice = true
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        KithPrimaryButton(
                                            text = "Share",
                                            icon = Icons.Rounded.Share,
                                            onClick = {
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(
                                                        Intent.EXTRA_TEXT,
                                                        "Join my private circle \"${space.circle.name}\" on Kith using code: $activeInviteCode"
                                                    )
                                                }
                                                context.startActivity(Intent.createChooser(sendIntent, "Share invite code"))
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            if (isAdmin) {
                                KithSectionHeader(title = "Circle Identity (Admin)")
                                KithSurfaceCard(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    contentPadding = PaddingValues(16.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        if (!editCircleCover.isNullOrBlank()) {
                                            Box {
                                                Base64Photo(
                                                    base64 = editCircleCover.orEmpty(),
                                                    contentDescription = "Circle cover",
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(120.dp)
                                                        .clip(RoundedCornerShape(16.dp))
                                                )
                                                IconButton(
                                                    onClick = { editCircleCover = null },
                                                    modifier = Modifier.align(Alignment.TopEnd)
                                                ) {
                                                    Surface(shape = CircleShape, color = WarmCanvas.copy(alpha = 0.9f)) {
                                                        Icon(Icons.Rounded.Close, contentDescription = "Remove cover", modifier = Modifier.padding(4.dp).size(16.dp))
                                                    }
                                                }
                                            }
                                        }
                                        KithSecondaryButton(
                                            text = if (editCircleCover.isNullOrBlank()) "Add circle cover photo" else "Change cover photo",
                                            icon = Icons.Rounded.PhotoCamera,
                                            onClick = {
                                                circleCoverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        KithTextField(
                                            value = editCircleName,
                                            onValueChange = { editCircleName = it },
                                            label = "Circle name",
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        KithTextField(
                                            value = editCircleDesc,
                                            onValueChange = { editCircleDesc = it },
                                            label = "Description",
                                            singleLine = false,
                                            maxLines = 2,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        KithPrimaryButton(
                                            text = "Save circle identity",
                                            isLoading = isBusy,
                                            enabled = !isBusy && editCircleName.trim().length >= 2,
                                            onClick = {
                                                onUpdateCircleIdentity(editCircleName.trim(), editCircleDesc.trim(), editCircleCover)
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }

                            KithSectionHeader(title = "Members", countBadge = space.members.size.toString())
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                space.members.forEach { member ->
                                    val memberIsOwner = space.circle.isOwner(member.userId)
                                    val memberIsAdmin = space.circle.isAdmin(member.userId)
                                    KithSurfaceCard(
                                        onClick = {
                                            if (member.userId != currentUserId) {
                                                onDismiss()
                                                onOpenFriendProfile(member)
                                            }
                                        },
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        contentPadding = PaddingValues(12.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            FriendAvatarBubble(
                                                iconKey = member.avatarEmoji,
                                                photoB64 = member.avatarPhotoB64,
                                                size = 42.dp,
                                                isFreeNow = member.isFreeNow()
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(
                                                        text = member.displayName,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (memberIsOwner || memberIsAdmin) {
                                                        Surface(shape = CircleShape, color = if (memberIsOwner) AmberBento else MistySage) {
                                                            Text(
                                                                text = if (memberIsOwner) "Owner" else "Admin",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (memberIsOwner) CharcoalInk else SageConfirmed,
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = member.handle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (isAdmin && !memberIsOwner && member.userId != currentUserId) {
                                                Row {
                                                    IconButton(onClick = { onToggleCircleAdmin(member.userId, !memberIsAdmin) }) {
                                                        Icon(
                                                            Icons.Rounded.AdminPanelSettings,
                                                            contentDescription = if (memberIsAdmin) "Remove admin" else "Make admin",
                                                            tint = if (memberIsAdmin) SageConfirmed else MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    IconButton(onClick = { memberToRemove = member }) {
                                                        Icon(
                                                            Icons.Rounded.PersonRemove,
                                                            contentDescription = "Remove member",
                                                            tint = MaterialTheme.colorScheme.error
                                                        )
                                                    }
                                                }
                                            } else if (member.userId == currentUserId) {
                                                Surface(shape = CircleShape, color = WarmSandContainer) {
                                                    Text(
                                                        text = "You",
                                                        style = MaterialTheme.typography.labelSmall,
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

    memberToRemove?.let { target ->
        AlertDialog(
            onDismissRequest = { memberToRemove = null },
            title = { Text("Remove ${target.displayName}?") },
            text = { Text("They will no longer have access to ${space.circle.name}.") },
            confirmButton = {
                TextButton(onClick = {
                    onRemoveCircleMember(target.userId)
                    memberToRemove = null
                }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { memberToRemove = null }) { Text("Cancel") }
            }
        )
    }
}
