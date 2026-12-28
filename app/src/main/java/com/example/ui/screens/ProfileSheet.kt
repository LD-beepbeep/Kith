package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material.icons.rounded.Close
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.rounded.Groups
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
import com.example.data.model.FeedPost
import com.example.data.model.MomentItem
import com.example.data.model.PostMediaType
import com.example.data.model.SpinningTrackItem
import com.example.ui.CircleSpaceData
import kotlinx.coroutines.delay
import com.example.ui.components.Base64Photo
import com.example.ui.components.BatteryBadgePill
import com.example.ui.components.FreeStatusPill
import com.example.ui.components.FriendAvatarBubble
import com.example.ui.components.KithEmptyState
import com.example.ui.components.KithInAppNoticeOverlay
import com.example.ui.components.KithNoticeBus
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
import com.example.data.SocialLinksHelper
import com.example.data.SocialPlatform
import com.example.ui.components.ExpandableBioText
import com.example.ui.components.LocationSearchField
import com.example.ui.components.PhotoCropDialog
import com.example.ui.components.MAX_TOP_SOCIAL_LINKS
import com.example.ui.components.SocialLinksDisplaySection
import com.example.ui.components.SocialLinksEditorCard
import com.example.ui.components.ZoomablePhotoDialog
import com.example.data.model.StoryHighlight
import com.example.data.model.StoryHighlightItem
import com.example.ui.components.HighlightEditorSheet
import com.example.ui.components.HighlightViewerDialog
import com.example.ui.components.ProfileHighlightsRow
import com.example.ui.components.SpotifyTrackCard
import com.example.ui.components.VoiceClipPill
import com.example.ui.components.encodeSocialLinksWithStars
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

@Composable
private fun ProfileSectionWindow(
    title: String,
    countBadge: String? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    actionTestTag: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!countBadge.isNullOrBlank()) {
                        Text(
                            text = countBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (!actionText.isNullOrBlank() && onActionClick != null) {
                    TextButton(
                        onClick = onActionClick,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier
                    ) {
                        Text(
                            text = actionText,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FriendProfileSheet(
    member: CircleMember,
    space: CircleSpaceData,
    currentUserId: String,
    highlights: List<StoryHighlight> = emptyList(),
    onLoadHighlightItems: (String, (List<StoryHighlightItem>) -> Unit) -> Unit = { _, cb -> cb(emptyList()) },
    onStartDm: (CircleMember) -> Unit,
    onOpenPost: (FeedPost) -> Unit = {},
    onOpenMoment: (MomentItem) -> Unit = {},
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
    val friendMoments = remember(space.moments, member.userId) {
        space.moments
            .filter { it.authorId == member.userId }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            .take(6)
    }
    val memberPhotos = remember(space.collectionPhotos, member.userId) {
        space.collectionPhotos.filter { it.ownerId == member.userId }
    }
    val friendTracks = remember(member.spinningTracks, member.nowSpinningTitle) {
        member.parsedSpinningTracks()
    }
    var zoomAvatarPayload by remember { mutableStateOf<String?>(null) }

    zoomAvatarPayload?.let { payload ->
        ZoomablePhotoDialog(
            photoPayload = payload,
            title = member.displayName,
            onDismiss = { zoomAvatarPayload = null }
        )
    }

    val friendHighlights = remember(highlights, member.userId) {
        highlights.filter { it.ownerId == member.userId }
    }
    var viewingHighlight by remember { mutableStateOf<StoryHighlight?>(null) }
    var viewingHighlightItems by remember { mutableStateOf<List<StoryHighlightItem>>(emptyList()) }
    var isLoadingHighlight by remember { mutableStateOf(false) }

    viewingHighlight?.let { hl ->
        HighlightViewerDialog(
            highlight = hl,
            items = viewingHighlightItems,
            isLoading = isLoadingHighlight,
            canEdit = false,
            onEdit = {},
            onDismiss = { viewingHighlight = null }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = com.example.ui.components.rememberKithLockedSheetState(),
        dragHandle = { com.example.ui.components.KithSheetDragHandle(onDismiss = onDismiss) },
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("friend_profile_sheet_list"),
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
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .then(
                                    if (!member.avatarPhotoB64.isNullOrBlank()) {
                                        Modifier.clickable { zoomAvatarPayload = member.avatarPhotoB64 }
                                    } else Modifier
                                )
                                .testTag("friend_profile_avatar_zoom")
                        ) {
                            FriendAvatarBubble(
                                iconKey = member.avatarEmoji,
                                photoB64 = member.avatarPhotoB64,
                                size = 72.dp,
                                isFreeNow = member.isFreeNow(),
                                highlightRing = !member.nowSpinningTitle.isNullOrBlank()
                            )
                        }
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
                            val friendHandleText = member.handle.trim()
                            val friendContext = LocalContext.current
                            val friendHaptics = com.example.ui.components.rememberKithHaptics()
                            if (friendHandleText.isNotBlank()) {
                                val normalizedHandle = if (friendHandleText.startsWith("@")) friendHandleText else "@$friendHandleText"
                                Text(
                                    text = normalizedHandle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            val cm = friendContext.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                            cm?.setPrimaryClip(android.content.ClipData.newPlainText("Kith handle", normalizedHandle))
                                            friendHaptics.tap()
                                            KithNoticeBus.success("Copied $normalizedHandle")
                                        }
                                        .padding(vertical = 2.dp)
                                        .testTag("friend_handle_copy")
                                )
                            }
                            if (member.bio.isNotBlank()) {
                                ExpandableBioText(bio = member.bio, collapsedMaxLines = 2)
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

            if (friendHighlights.isNotEmpty()) {
                item(key = "friend_highlights") {
                    ProfileSectionWindow(
                        title = "Highlights",
                        countBadge = friendHighlights.size.toString(),
                        modifier = Modifier.testTag("friend_highlights_window")
                    ) {
                        ProfileHighlightsRow(
                            highlights = friendHighlights,
                            canCreate = false,
                            showHeader = false,
                            onOpenHighlight = { hl ->
                                viewingHighlight = hl
                                isLoadingHighlight = true
                                viewingHighlightItems = emptyList()
                                onLoadHighlightItems(hl.id) { loaded ->
                                    viewingHighlightItems = loaded
                                    isLoadingHighlight = false
                                }
                            },
                            onCreateHighlight = {}
                        )
                    }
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

            if (member.topArtists.isNotEmpty()) {
                item(key = "friend_favorite_bands") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Bands & Artists",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                member.topArtists.forEach { artist ->
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = artist,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (member.musicGenres.isNotEmpty()) {
                item(key = "friend_genres") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Favorite Genres",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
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
            }

            if (member.interests.isNotEmpty()) {
                item(key = "friend_interests") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Interests",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                member.interests.forEach { tag ->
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
            }

            if (member.socialLinks.isNotEmpty()) {
                item(key = "friend_socials") {
                    SocialLinksDisplaySection(socialLinksRaw = member.socialLinks)
                }
            }

            if (pinnedPosts.isNotEmpty()) {
                item(key = "friend_pinned_window") {
                    ProfileSectionWindow(
                        title = "Pinned Posts",
                        countBadge = pinnedPosts.size.toString(),
                        modifier = Modifier.testTag("friend_pinned_window")
                    ) {
                        pinnedPosts.forEachIndexed { idx, post ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenPost(post) }
                                    .padding(vertical = 4.dp)
                                    .testTag("friend_pinned_post_${post.id}")
                            ) {
                                if (!post.mediaPreviewB64.isNullOrBlank()) {
                                    Base64Photo(
                                        base64 = post.mediaPreviewB64,
                                        contentDescription = post.caption,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PushPin,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = post.caption.ifBlank { post.trackTitle ?: post.mediaTypeEnum().label },
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${post.mediaTypeEnum().label} · ${formatRelativeTime(post.createdAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (idx < pinnedPosts.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                }
            }

            if (friendMoments.isNotEmpty()) {
                item(key = "friend_moments") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        KithSectionHeader(title = "Recent Moments", countBadge = friendMoments.size.toString())
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(friendMoments, key = { "fm_${it.id}" }) { m ->
                                val isActive = m.isActive(System.currentTimeMillis())
                                KithSurfaceCard(
                                    onClick = {
                                        if (isActive) onOpenMoment(m)
                                        else KithNoticeBus.error("This story has expired and is no longer available.")
                                    },
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    contentPadding = PaddingValues(8.dp),
                                    modifier = Modifier
                                        .width(146.dp)
                                        .testTag("friend_moment_${m.id}")
                                ) {
                                    Box {
                                        if (!m.mediaPreviewB64.isNullOrBlank()) {
                                            Base64Photo(
                                                base64 = m.mediaPreviewB64,
                                                contentDescription = m.caption,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(104.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .graphicsLayer { alpha = if (isActive) 1f else 0.55f }
                                            )
                                        }
                                        if (!isActive) {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color.Black.copy(alpha = 0.7f),
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
                                            ) {
                                                Text(
                                                    text = "Expired",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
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

            if (memberPhotos.isNotEmpty()) {
                item(key = "friend_photos") {
                    ProfileSectionWindow(
                        title = "Photo Albums",
                        countBadge = memberPhotos.size.toString(),
                        modifier = Modifier.testTag("friend_photos_window")
                    ) {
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
        KithInAppNoticeOverlay(modifier = Modifier.align(Alignment.TopCenter))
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
        socialLinks: List<String>,
        quiet: Boolean
    ) -> Unit,
    onTogglePinPost: (String) -> Unit,
    onOpenPost: (FeedPost) -> Unit = {},
    onOpenMoment: (MomentItem) -> Unit = {},
    onAddCollectionPhoto: (albumTitle: String, caption: String, uri: Uri) -> Unit,
    onDeleteCollectionPhoto: (photoId: String) -> Unit,
    onToggleFree: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    highlights: List<StoryHighlight> = emptyList(),
    onLoadHighlightItems: (String, (List<StoryHighlightItem>) -> Unit) -> Unit = { _, cb -> cb(emptyList()) },
    onSaveHighlight: (existing: StoryHighlight?, name: String, keptIds: List<String>, addedMoments: List<MomentItem>, customCoverPhotoB64: String?, quiet: Boolean, onDone: () -> Unit) -> Unit = { _, _, _, _, _, _, done -> done() },
    onDeleteHighlight: (highlightId: String, onDone: () -> Unit) -> Unit = { _, done -> done() },
    onDismiss: () -> Unit,
    autoSaveProfile: Boolean = true
) {
    val me = space.currentMember
    val ext = LocalKithExtendedColors.current

    var subTab by remember { mutableIntStateOf(0) } // 0 = Profile, 1 = Edit
    var displayName by remember(currentUserId) {
        mutableStateOf(me?.displayName?.takeIf { it.isNotBlank() } ?: space.userAccount.displayName)
    }
    var handle by remember(currentUserId) {
        mutableStateOf(me?.handle?.takeIf { it.isNotBlank() } ?: space.userAccount.handle)
    }
    var bio by remember(currentUserId) {
        mutableStateOf(me?.bio?.takeIf { it.isNotBlank() } ?: space.userAccount.bio)
    }
    var iconKey by remember(currentUserId) {
        mutableStateOf(KithIcons.normalizeKey(me?.avatarEmoji?.takeIf { it.isNotBlank() } ?: space.userAccount.avatarEmoji))
    }
    var avatarPhotoB64 by remember(currentUserId) {
        mutableStateOf(me?.avatarPhotoB64?.takeIf { it.isNotBlank() } ?: space.userAccount.avatarPhotoB64)
    }

    val selectedInterests = remember(currentUserId) {
        mutableStateListOf<String>().apply {
            addAll(me?.interests?.takeIf { it.isNotEmpty() } ?: space.userAccount.interests)
        }
    }
    var customInterestInput by remember { mutableStateOf("") }

    val selectedGenres = remember(currentUserId) {
        mutableStateListOf<String>().apply {
            addAll(me?.musicGenres?.takeIf { it.isNotEmpty() } ?: space.userAccount.musicGenres)
        }
    }
    var customGenreInput by remember { mutableStateOf("") }

    val selectedArtists = remember(currentUserId) {
        mutableStateListOf<String>().apply {
            addAll(me?.topArtists?.takeIf { it.isNotEmpty() } ?: space.userAccount.topArtists)
        }
    }
    var customArtistInput by remember { mutableStateOf("") }
    var spotifyProfileInput by remember(currentUserId) {
        mutableStateOf(space.userAccount.spotifyProfileUrl.orEmpty())
    }
    var spotifyLinkInput by remember(currentUserId) { mutableStateOf(me?.nowSpinningUrl.orEmpty()) }
    var nowSpinningTitle by remember(currentUserId) { mutableStateOf(me?.nowSpinningTitle.orEmpty()) }
    var nowSpinningArtist by remember(currentUserId) { mutableStateOf(me?.nowSpinningArtist.orEmpty()) }
    var nowSpinningArtUrl by remember(currentUserId) { mutableStateOf(me?.nowSpinningArtUrl.orEmpty()) }
    val spinningTracks = remember(currentUserId) {
        mutableStateListOf<SpinningTrackItem>().apply {
            addAll(me?.parsedSpinningTracks().orEmpty())
        }
    }
    var autoSavedLabel by remember { mutableStateOf<String?>(null) }
    var initialRenderSkipped by remember { mutableStateOf(false) }

    var homeAddressLabel by remember(currentUserId) {
        mutableStateOf(me?.homeAddressLabel?.takeIf { it.isNotBlank() } ?: space.userAccount.homeAddressLabel.orEmpty())
    }
    var homeLat by remember(currentUserId) { mutableStateOf(me?.homeLat ?: space.userAccount.homeLat) }
    var homeLng by remember(currentUserId) { mutableStateOf(me?.homeLng ?: space.userAccount.homeLng) }
    var shareHomeAddress by remember(currentUserId) {
        mutableStateOf(me?.shareHomeAddress ?: space.userAccount.shareHomeAddress)
    }
    var shareBattery by remember(shareBatteryInitial) { mutableStateOf(shareBatteryInitial) }
    var birthdayMonth by remember(currentUserId) { mutableStateOf(me?.birthdayMonth ?: space.userAccount.birthdayMonth) }
    var birthdayDay by remember(currentUserId) { mutableStateOf(me?.birthdayDay ?: space.userAccount.birthdayDay) }
    var socialLinksMap by remember(currentUserId) {
        val raw = (me?.socialLinks?.takeIf { it.isNotEmpty() } ?: space.userAccount.socialLinks)
        mutableStateOf(SocialLinksHelper.decode(raw))
    }
    var starredSocialPlatforms by remember(currentUserId) {
        val raw = (me?.socialLinks?.takeIf { it.isNotEmpty() } ?: space.userAccount.socialLinks)
        mutableStateOf(SocialLinksHelper.decode(raw).keys.take(MAX_TOP_SOCIAL_LINKS).toList())
    }
    var spinningLimitError by remember { mutableStateOf<String?>(null) }
    var pendingAvatarCropUri by remember { mutableStateOf<Uri?>(null) }
    var zoomAvatarPayload by remember { mutableStateOf<String?>(null) }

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

    zoomAvatarPayload?.let { payload ->
        ZoomablePhotoDialog(
            photoPayload = payload,
            title = displayName.ifBlank { "Your profile photo" },
            onDismiss = { zoomAvatarPayload = null }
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
        selectedArtists.toList(),
        spotifyProfileInput,
        homeAddressLabel,
        homeLat,
        homeLng,
        shareHomeAddress,
        shareBattery,
        spinningTracks.toList(),
        birthdayMonth,
        birthdayDay,
        socialLinksMap,
        starredSocialPlatforms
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
            bio.take(150),
            iconKey,
            avatarPhotoB64,
            selectedInterests.toList(),
            selectedGenres.toList(),
            selectedArtists.toList().take(8),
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
            encodeSocialLinksWithStars(socialLinksMap, starredSocialPlatforms),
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

    val myHighlights = remember(highlights, currentUserId) {
        highlights.filter { it.ownerId == currentUserId }
    }
    var viewingHighlight by remember { mutableStateOf<StoryHighlight?>(null) }
    var viewingHighlightItems by remember { mutableStateOf<List<StoryHighlightItem>>(emptyList()) }
    var isLoadingHighlight by remember { mutableStateOf(false) }
    var editingHighlight by remember { mutableStateOf<StoryHighlight?>(null) }
    var showHighlightEditor by remember { mutableStateOf(false) }
    var editingHighlightItems by remember { mutableStateOf<List<StoryHighlightItem>>(emptyList()) }
    var autoOpenHighlightCover by remember { mutableStateOf(false) }
    var showHighlightsManageDialog by remember { mutableStateOf(false) }

    val openHighlightEditor: (StoryHighlight, Boolean) -> Unit = { hl, launchCover ->
        editingHighlight = hl
        editingHighlightItems = emptyList()
        autoOpenHighlightCover = launchCover
        showHighlightEditor = true
        onLoadHighlightItems(hl.id) { loaded ->
            if (editingHighlight?.id == hl.id) {
                editingHighlightItems = loaded
            }
        }
    }

    viewingHighlight?.let { hl ->
        HighlightViewerDialog(
            highlight = hl,
            items = viewingHighlightItems,
            isLoading = isLoadingHighlight,
            canEdit = true,
            onEdit = {
                editingHighlight = hl
                editingHighlightItems = viewingHighlightItems
                autoOpenHighlightCover = false
                viewingHighlight = null
                showHighlightEditor = true
            },
            onDismiss = { viewingHighlight = null }
        )
    }

    if (showHighlightsManageDialog) {
        AlertDialog(
            onDismissRequest = { showHighlightsManageDialog = false },
            title = { Text("Manage highlights") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (myHighlights.isEmpty()) {
                        Text(
                            text = "No highlights yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        myHighlights.forEach { hl ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!hl.coverPhotoB64.isNullOrBlank()) {
                                            Base64Photo(
                                                base64 = hl.coverPhotoB64,
                                                contentDescription = hl.name,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = hl.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            showHighlightsManageDialog = false
                                            openHighlightEditor(hl, true)
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.PhotoCamera,
                                            contentDescription = "Change cover for ${hl.name}",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            showHighlightsManageDialog = false
                                            openHighlightEditor(hl, false)
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = "Edit ${hl.name}",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteHighlight(hl.id) {} }
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete ${hl.name}",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showHighlightsManageDialog = false
                        editingHighlight = null
                        editingHighlightItems = emptyList()
                        autoOpenHighlightCover = false
                        showHighlightEditor = true
                    }
                ) {
                    Text("New highlight")
                }
            },
            dismissButton = {
                TextButton(onClick = { showHighlightsManageDialog = false }) {
                    Text("Close")
                }
            },
            modifier = Modifier.testTag("highlights_manage_dialog")
        )
    }

    if (showHighlightEditor) {
        val allMyMoments = remember(space.moments, space.posts, currentUserId) {
            val directMoments = space.moments.filter { it.authorId == currentUserId }
            val momentIds = directMoments.map { it.id }.toSet()
            val photoPostMoments = space.posts
                .filter { it.authorId == currentUserId && !it.mediaPreviewB64.isNullOrBlank() && "post_${it.id}" !in momentIds }
                .take(24)
                .map { p ->
                    MomentItem(
                        id = "post_${p.id}",
                        circleId = p.circleId,
                        authorId = p.authorId,
                        authorName = p.authorName,
                        authorEmoji = p.authorEmoji,
                        mediaType = if (p.mediaTypeEnum() == PostMediaType.VIDEO) "VIDEO" else "PHOTO",
                        caption = p.caption,
                        mediaPreviewB64 = p.mediaPreviewB64,
                        videoUrl = p.videoUrl,
                        trackTitle = p.trackTitle,
                        trackArtist = p.trackArtist,
                        spotifyUrl = p.spotifyUrl,
                        trackId = p.trackId,
                        trackArtUrl = p.trackArtUrl,
                        locationLabel = p.locationLabel,
                        mediaZoom = p.mediaZoom,
                        mediaPanX = p.mediaPanX,
                        mediaPanY = p.mediaPanY,
                        createdAt = p.createdAt
                    )
                }
            directMoments + photoPostMoments
        }
        HighlightEditorSheet(
            existingHighlight = editingHighlight,
            availableMoments = allMyMoments,
            existingItems = editingHighlightItems,
            isBusy = isBusy,
            autoLaunchCoverPicker = autoOpenHighlightCover,
            onSave = { name, keptIds, addedMoments, customCoverB64, autoSave ->
                onSaveHighlight(editingHighlight, name, keptIds, addedMoments, customCoverB64, autoSave) {
                    if (!autoSave) {
                        showHighlightEditor = false
                        editingHighlight = null
                        editingHighlightItems = emptyList()
                        autoOpenHighlightCover = false
                    }
                }
            },
            onDelete = editingHighlight?.let { hl ->
                {
                    onDeleteHighlight(hl.id) {
                        showHighlightEditor = false
                        editingHighlight = null
                        editingHighlightItems = emptyList()
                        autoOpenHighlightCover = false
                    }
                }
            },
            onDismiss = {
                showHighlightEditor = false
                editingHighlight = null
                editingHighlightItems = emptyList()
                autoOpenHighlightCover = false
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = com.example.ui.components.rememberKithLockedSheetState(),
        dragHandle = { com.example.ui.components.KithSheetDragHandle(onDismiss = onDismiss) },
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_sheet_list"),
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
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .then(
                                    if (!avatarPhotoB64.isNullOrBlank()) {
                                        Modifier.clickable { zoomAvatarPayload = avatarPhotoB64 }
                                    } else Modifier
                                )
                                .testTag("own_profile_avatar_zoom")
                        ) {
                            FriendAvatarBubble(
                                iconKey = iconKey,
                                photoB64 = avatarPhotoB64,
                                size = 72.dp,
                                isFreeNow = me?.isFreeNow() == true,
                                highlightRing = nowSpinningTitle.isNotBlank()
                            )
                        }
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
                            val ownHandleRaw = handle.ifBlank { "@you" }
                            val ownNormalized = if (ownHandleRaw.startsWith("@")) ownHandleRaw else "@$ownHandleRaw"
                            val ownCtx = LocalContext.current
                            val ownHaptics = com.example.ui.components.rememberKithHaptics()
                            Text(
                                text = "$ownNormalized · ${space.circle.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        val cm = ownCtx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                        cm?.setPrimaryClip(android.content.ClipData.newPlainText("Kith handle", ownNormalized))
                                        ownHaptics.tap()
                                        KithNoticeBus.success("Copied $ownNormalized")
                                    }
                                    .padding(vertical = 2.dp)
                                    .testTag("profile_handle_copy")
                            )
                            if (bio.isNotBlank()) {
                                ExpandableBioText(bio = bio, collapsedMaxLines = 2)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    val myPostCount = remember(space.posts, currentUserId) { space.posts.count { it.authorId == currentUserId } }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileStatChip(value = "$myPostCount", label = "Posts")
                        ProfileStatChip(value = "${myCollectionPhotos.size}", label = "Photos")
                        ProfileStatChip(value = "${spinningTracks.size}", label = "Songs")
                        ProfileStatChip(value = "${space.userAccount.circleIds.size.coerceAtLeast(1)}", label = "Circles")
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
                item(key = "profile_highlights") {
                    ProfileSectionWindow(
                        title = "Highlights",
                        countBadge = myHighlights.takeIf { it.isNotEmpty() }?.size?.toString(),
                        actionText = if (myHighlights.isNotEmpty()) "Edit" else null,
                        onActionClick = if (myHighlights.isNotEmpty()) {
                            {
                                if (myHighlights.size == 1) {
                                    openHighlightEditor(myHighlights.first(), false)
                                } else {
                                    showHighlightsManageDialog = true
                                }
                            }
                        } else null,
                        actionTestTag = "highlights_manage_button",
                        modifier = Modifier.testTag("profile_highlights_window")
                    ) {
                        ProfileHighlightsRow(
                            highlights = myHighlights,
                            canCreate = true,
                            showHeader = false,
                            onOpenHighlight = { hl ->
                                viewingHighlight = hl
                                isLoadingHighlight = true
                                viewingHighlightItems = emptyList()
                                onLoadHighlightItems(hl.id) { loaded ->
                                    viewingHighlightItems = loaded
                                    isLoadingHighlight = false
                                }
                            },
                            onCreateHighlight = {
                                editingHighlight = null
                                editingHighlightItems = emptyList()
                                autoOpenHighlightCover = false
                                showHighlightEditor = true
                            },
                            onEditHighlight = { hl ->
                                openHighlightEditor(hl, false)
                            },
                            onChangeHighlightCover = { hl ->
                                openHighlightEditor(hl, true)
                            },
                            onDeleteHighlight = { hl ->
                                onDeleteHighlight(hl.id) {}
                            }
                        )
                    }
                }

                val myGenres = selectedGenres.toList().ifEmpty {
                    me?.musicGenres?.takeIf { it.isNotEmpty() } ?: space.userAccount.musicGenres
                }
                val myArtists = selectedArtists.toList().ifEmpty {
                    me?.topArtists?.takeIf { it.isNotEmpty() } ?: space.userAccount.topArtists
                }
                if (spinningTracks.isNotEmpty() || nowSpinningTitle.isNotBlank()) {
                    item(key = "profile_spinning_songs") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Spinning Songs",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (spinningTracks.size > 1) {
                                        Text(
                                            text = "${spinningTracks.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (spinningTracks.isNotEmpty()) {
                                    spinningTracks.forEachIndexed { index, track ->
                                        SpotifyTrackCard(
                                            title = track.title,
                                            artist = track.artist,
                                            spotifyUrl = track.url ?: space.userAccount.spotifyProfileUrl,
                                            artUrl = track.artUrl
                                        )
                                        if (index < spinningTracks.lastIndex) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                            )
                                        }
                                    }
                                } else if (nowSpinningTitle.isNotBlank()) {
                                    SpotifyTrackCard(
                                        title = nowSpinningTitle,
                                        artist = nowSpinningArtist,
                                        spotifyUrl = spotifyLinkInput.ifBlank { space.userAccount.spotifyProfileUrl },
                                        artUrl = nowSpinningArtUrl.ifBlank { null }
                                    )
                                }
                            }
                        }
                    }
                }

                if (myArtists.isNotEmpty()) {
                    item(key = "profile_music_bands") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Bands & Artists",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    myArtists.forEach { artist ->
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.secondaryContainer
                                        ) {
                                            Text(
                                                text = artist,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (myGenres.isNotEmpty()) {
                    item(key = "profile_music_genres") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Favorite Genres",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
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
                                }
                            }
                        }
                    }
                }

                val allInterests = me?.interests ?: space.userAccount.interests
                if (allInterests.isNotEmpty()) {
                    item(key = "profile_interests") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Interests",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    allInterests.forEach { tag ->
                                        Surface(shape = CircleShape, color = ext.sageBg) {
                                            Text(
                                                text = tag,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ext.sageInk,
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val encodedMySocials = encodeSocialLinksWithStars(socialLinksMap, starredSocialPlatforms)
                if (encodedMySocials.isNotEmpty()) {
                    item(key = "profile_socials") {
                        SocialLinksDisplaySection(socialLinksRaw = encodedMySocials)
                    }
                }

                item(key = "profile_pinned_window") {
                    ProfileSectionWindow(
                        title = "Pinned Posts",
                        countBadge = if (pinnedPosts.isNotEmpty()) pinnedPosts.size.toString() else null,
                        modifier = Modifier.testTag("profile_pinned_window")
                    ) {
                        if (pinnedPosts.isEmpty()) {
                            Text(
                                text = "Pin favorite posts from the Feed to keep them on your profile.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            pinnedPosts.forEachIndexed { idx, post ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenPost(post) }
                                        .padding(vertical = 4.dp)
                                        .testTag("profile_pinned_post_${post.id}")
                                ) {
                                    if (!post.mediaPreviewB64.isNullOrBlank()) {
                                        Base64Photo(
                                            base64 = post.mediaPreviewB64,
                                            contentDescription = post.caption,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            modifier = Modifier.size(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PushPin,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = post.caption.ifBlank { post.trackTitle ?: post.mediaTypeEnum().label },
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${post.mediaTypeEnum().label} · ${formatRelativeTime(post.createdAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onTogglePinPost(post.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Unpin post")
                                    }
                                }
                                if (idx < pinnedPosts.lastIndex) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    )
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
                                    val isActive = m.isActive(System.currentTimeMillis())
                                    KithSurfaceCard(
                                        onClick = {
                                            if (isActive) onOpenMoment(m)
                                            else KithNoticeBus.error("This story has expired and is no longer available.")
                                        },
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        contentPadding = PaddingValues(8.dp),
                                        modifier = Modifier
                                            .width(146.dp)
                                            .testTag("profile_moment_${m.id}")
                                    ) {
                                        Box {
                                            if (!m.mediaPreviewB64.isNullOrBlank()) {
                                                Base64Photo(
                                                    base64 = m.mediaPreviewB64,
                                                    contentDescription = m.caption,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(104.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .graphicsLayer { alpha = if (isActive) 1f else 0.55f }
                                                )
                                            }
                                            if (!isActive) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = Color.Black.copy(alpha = 0.7f),
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp)
                                                ) {
                                                    Text(
                                                        text = "Expired",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (!m.mediaPreviewB64.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(6.dp))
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

                item(key = "profile_albums_window") {
                    ProfileSectionWindow(
                        title = "Photo Albums",
                        countBadge = if (myCollectionPhotos.isNotEmpty()) myCollectionPhotos.size.toString() else null,
                        actionText = if (showAlbumComposer) "Cancel" else "Add photo",
                        onActionClick = { showAlbumComposer = !showAlbumComposer },
                        modifier = Modifier.testTag("profile_albums_window")
                    ) {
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

                        if (myCollectionPhotos.isEmpty()) {
                            KithEmptyState(
                                icon = Icons.Rounded.Collections,
                                title = "Start a personal album",
                                subtitle = "Keep trips, film rolls, and favorite snapshots for friends.",
                                actionLabel = if (!showAlbumComposer) "Add first photo" else null,
                                onAction = if (!showAlbumComposer) { { showAlbumComposer = true } } else null
                            )
                        } else {
                            groupedAlbums.forEach { (album, photos) ->
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = album,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    photos.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            pair.forEach { photo ->
                                                Surface(
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                                    border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Box {
                                                        Column {
                                                            Base64Photo(
                                                                base64 = photo.photoB64,
                                                                contentDescription = photo.caption.ifBlank { album },
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(132.dp)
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
                                onValueChange = { bio = it.take(150) },
                                label = "About me (${bio.length}/150)",
                                placeholder = "A short note friends see on your profile",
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

                item(key = "edit_music_genres") {
                    KithSurfaceCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Favorite genres", style = MaterialTheme.typography.titleSmall)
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
                        }
                    }
                }

                item(key = "edit_music_bands") {
                    KithSurfaceCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Favorite bands & artists", style = MaterialTheme.typography.titleSmall)
                            if (selectedArtists.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    selectedArtists.forEach { artist ->
                                        KithTonalPill(
                                            text = artist,
                                            selected = true,
                                            icon = Icons.Rounded.Close,
                                            onClick = {
                                                selectedArtists.removeAll { it.equals(artist, ignoreCase = true) }
                                            }
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KithTextField(
                                    value = customArtistInput,
                                    onValueChange = { customArtistInput = it.take(40) },
                                    label = "Add band or artist (${selectedArtists.size}/8)",
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("favorite_band_input")
                                )
                                KithSecondaryButton(
                                    text = "Add",
                                    icon = Icons.Rounded.Add,
                                    enabled = customArtistInput.trim().isNotBlank() && selectedArtists.size < 8,
                                    onClick = {
                                        val clean = customArtistInput.trim().take(40)
                                        if (clean.isNotBlank() && selectedArtists.none { it.equals(clean, ignoreCase = true) } && selectedArtists.size < 8) {
                                            selectedArtists.add(clean)
                                            customArtistInput = ""
                                        }
                                    },
                                    modifier = Modifier.testTag("add_favorite_band_button")
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            KithTextField(
                                value = spotifyProfileInput,
                                onValueChange = { spotifyProfileInput = it },
                                label = "Spotify profile link (optional)",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                item(key = "edit_music_spinning") {
                    KithSurfaceCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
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
                                    Text("Spinning Songs", style = MaterialTheme.typography.titleSmall)
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (spinningTracks.size >= 8) MaterialTheme.colorScheme.errorContainer
                                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = "${spinningTracks.size}/8",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (spinningTracks.size >= 8) MaterialTheme.colorScheme.onErrorContainer
                                        else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            com.example.ui.components.DeezerMusicSearchPicker(
                                selectedTrackTitle = "",
                                label = if (spinningTracks.size >= 8) "Limit reached (8/8)" else "Search a song to add",
                                onTrackSelected = { track ->
                                    val item = SpinningTrackItem(
                                        title = track.title,
                                        artist = track.artist,
                                        url = track.externalUrl,
                                        artUrl = track.coverUrl.orEmpty()
                                    )
                                    val alreadyAdded = spinningTracks.any {
                                        it.title.equals(item.title, true) && it.artist.equals(item.artist, true)
                                    }
                                    when {
                                        alreadyAdded -> spinningLimitError = "\"${item.title}\" is already in your spinning songs."
                                        spinningTracks.size >= 8 -> spinningLimitError = "You can save up to 8 spinning songs. Remove one first to add another."
                                        else -> {
                                            spinningLimitError = null
                                            spinningTracks.add(item)
                                            nowSpinningTitle = spinningTracks.firstOrNull()?.title ?: track.title
                                            nowSpinningArtist = spinningTracks.firstOrNull()?.artist ?: track.artist
                                            nowSpinningArtUrl = (spinningTracks.firstOrNull()?.artUrl ?: track.coverUrl).orEmpty()
                                            spotifyLinkInput = spinningTracks.firstOrNull()?.url ?: track.externalUrl
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (spinningLimitError != null) {
                                com.example.ui.components.KithErrorBanner(message = spinningLimitError.orEmpty())
                            }
                            if (spinningTracks.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                                spinningLimitError = null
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
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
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

                item(key = "edit_socials") {
                    val context = LocalContext.current
                    SocialLinksEditorCard(
                        values = socialLinksMap,
                        starred = starredSocialPlatforms,
                        onValueChange = { platform, value ->
                            val next = socialLinksMap.toMutableMap()
                            if (value.isBlank()) {
                                next.remove(platform)
                                starredSocialPlatforms = starredSocialPlatforms.filterNot { it == platform }
                            } else {
                                next[platform] = value
                                // Auto-star newly filled link if fewer than 3 are starred
                                if (platform !in starredSocialPlatforms && starredSocialPlatforms.size < MAX_TOP_SOCIAL_LINKS) {
                                    starredSocialPlatforms = starredSocialPlatforms + platform
                                }
                            }
                            socialLinksMap = next
                        },
                        onToggleStar = { platform ->
                            val valText = socialLinksMap[platform]?.trim().orEmpty()
                            if (valText.isBlank()) return@SocialLinksEditorCard
                            val current = starredSocialPlatforms.toMutableList()
                            if (platform in current) {
                                current.remove(platform)
                            } else {
                                if (current.size >= MAX_TOP_SOCIAL_LINKS) {
                                    KithNoticeBus.error("Unstar one link first to pin ${platform.label} (max $MAX_TOP_SOCIAL_LINKS).")
                                    return@SocialLinksEditorCard
                                }
                                current.add(platform)
                            }
                            starredSocialPlatforms = current
                        }
                    )
                }

                item(key = "edit_save") {
                    val triggerSave: () -> Unit = {
                        val primary = spinningTracks.firstOrNull()
                        onSaveProfile(
                            displayName,
                            handle,
                            bio.take(150),
                            iconKey,
                            avatarPhotoB64,
                            selectedInterests.toList(),
                            selectedGenres.toList(),
                            selectedArtists.toList().take(8),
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
                            encodeSocialLinksWithStars(socialLinksMap, starredSocialPlatforms),
                            false
                        )
                    }
                    if (autoSaveProfile) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = ext.sageBg,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = ext.sageInk,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = autoSavedLabel ?: "Saved",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Syncs across all circles",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = triggerSave,
                                    enabled = !isBusy && displayName.isNotBlank()
                                ) {
                                    Text(if (isBusy) "Saving..." else "Save", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    } else {
                        KithPrimaryButton(
                            text = "Save profile",
                            onClick = triggerSave,
                            enabled = !isBusy && displayName.isNotBlank(),
                            isLoading = isBusy,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
        KithInAppNoticeOverlay(modifier = Modifier.align(Alignment.TopCenter))
        }
    }
}

@Composable
private fun ProfileStatChip(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun PinnedPostViewerDialog(
    post: FeedPost,
    author: CircleMember?,
    playingClipId: String? = null,
    onTogglePlayAudio: (String, String) -> Unit = { _, _ -> },
    onPlayVideo: (FeedPost) -> Unit,
    onZoomPhoto: (FeedPost) -> Unit,
    onDismiss: () -> Unit
) {
    val likesCount = remember(post.reactionEntries, post.likedByUids) {
        (post.reactionsByKey()["heart"].orEmpty() + post.likedByUids).distinct().size
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            KithSurfaceCard(
                shape = RoundedCornerShape(26.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pinned_post_viewer_dialog")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FriendAvatarBubble(
                            iconKey = author?.avatarEmoji ?: post.authorEmoji,
                            photoB64 = author?.avatarPhotoB64,
                            size = 40.dp,
                            isFreeNow = author?.isFreeNow() == true
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = post.authorName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(formatRelativeTime(post.createdAt))
                                    if (!post.locationLabel.isNullOrBlank()) {
                                        append(" · ")
                                        append(post.locationLabel)
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close post")
                        }
                    }

                    if (post.mediaTypeEnum() == PostMediaType.VIDEO && !post.mediaPreviewB64.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onPlayVideo(post) }
                        ) {
                            Base64Photo(
                                base64 = post.mediaPreviewB64,
                                contentDescription = post.caption,
                                modifier = Modifier.fillMaxWidth().height(240.dp)
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.62f),
                                modifier = Modifier.size(54.dp).align(Alignment.Center)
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
                        }
                    } else if (!post.mediaPreviewB64.isNullOrBlank()) {
                        Base64Photo(
                            base64 = post.mediaPreviewB64,
                            contentDescription = post.caption,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onZoomPhoto(post) }
                        )
                    }

                    if (post.mediaTypeEnum() == PostMediaType.VOICE && !post.audioB64.isNullOrBlank()) {
                        val clipId = "pinned_post_${post.id}"
                        VoiceClipPill(
                            clipId = clipId,
                            audioB64 = post.audioB64,
                            durationMs = post.audioDurationMs ?: 0L,
                            isPlaying = playingClipId == clipId,
                            onTogglePlay = onTogglePlayAudio,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (!post.trackTitle.isNullOrBlank()) {
                        SpotifyTrackCard(
                            title = post.trackTitle,
                            artist = post.trackArtist.orEmpty(),
                            spotifyUrl = post.spotifyUrl,
                            artUrl = post.trackArtUrl,
                            trackId = post.trackId
                        )
                    }

                    if (post.caption.isNotBlank()) {
                        Text(
                            text = post.caption,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$likesCount",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${post.viewedByUids.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

