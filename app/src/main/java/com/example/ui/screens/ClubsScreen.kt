package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CircleMember
import com.example.data.model.Club
import com.example.ui.CircleSpaceData
import com.example.ui.components.Base64Photo
import com.example.ui.components.FriendAvatarBubble
import com.example.ui.components.KithEmptyState
import com.example.ui.components.KithPrimaryButton
import com.example.ui.components.KithSecondaryButton
import com.example.ui.components.KithSectionHeader
import com.example.ui.components.KithSurfaceCard
import com.example.ui.components.KithTextField
import com.example.ui.components.KithTonalPill
import com.example.ui.components.SpotifyTrackCard
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.KithIcons

private val CLUB_COVERS = listOf(
    "vinyl" to "Vinyl & Music",
    "supper" to "Supper Club",
    "film" to "Film Roll",
    "custom" to "Minimal Crest"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ClubsScreen(
    space: CircleSpaceData,
    currentUserId: String,
    isBusy: Boolean,
    onCreateClub: (
        name: String,
        description: String,
        iconKey: String,
        coverKey: String,
        selectedMemberUids: List<String>
    ) -> Unit,
    onOpenClubFeed: (Club) -> Unit,
    onOpenClubChat: (Club) -> Unit,
    onStartDm: (CircleMember) -> Unit
) {
    var showCreateClub by remember { mutableStateOf(false) }
    var inspectedFriend by remember { mutableStateOf<CircleMember?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "friends_roster") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    KithSectionHeader(
                        title = "Friends",
                        countBadge = "${space.members.size}"
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(space.members, key = { it.userId }) { member ->
                            FriendRosterCard(
                                member = member,
                                isMe = member.userId == currentUserId,
                                onClick = { inspectedFriend = member }
                            )
                        }
                    }
                }
            }

            item(key = "clubs_heading") {
                KithSectionHeader(
                    title = "Private Clubs",
                    countBadge = "${space.clubs.size}"
                )
            }

            if (space.clubs.isEmpty()) {
                item(key = "empty_clubs") {
                    KithEmptyState(
                        icon = Icons.Rounded.Groups,
                        title = "No Private Clubs Yet",
                        subtitle = "Start a club for dinner nights, album swaps, or film rolls.",
                        actionLabel = "Create a Club",
                        onAction = { showCreateClub = true }
                    )
                }
            } else {
                items(space.clubs, key = { it.id }) { club ->
                    ClubCard(
                        club = club,
                        postCount = space.posts.count { it.clubId == club.id },
                        onOpenFeed = { onOpenClubFeed(club) },
                        onOpenChat = { onOpenClubChat(club) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateClub = true },
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 16.dp)
                .testTag("create_club_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "New private club")
        }
    }

    if (showCreateClub) {
        CreateClubSheet(
            members = space.members,
            currentUserId = currentUserId,
            isBusy = isBusy,
            onCreate = { name, desc, iconKey, coverKey, memberUids ->
                onCreateClub(name, desc, iconKey, coverKey, memberUids)
                showCreateClub = false
            },
            onDismiss = { showCreateClub = false }
        )
    }

    inspectedFriend?.let { friend ->
        FriendProfileSheet(
            friend = friend,
            space = space,
            currentUserId = currentUserId,
            onStartDm = {
                inspectedFriend = null
                onStartDm(friend)
            },
            onDismiss = { inspectedFriend = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FriendProfileSheet(
    friend: CircleMember,
    space: CircleSpaceData,
    currentUserId: String,
    onStartDm: () -> Unit,
    onDismiss: () -> Unit
) {
    val pinned = remember(space.posts, friend.pinnedPostIds) {
        friend.pinnedPostIds.mapNotNull { pid -> space.posts.firstOrNull { it.id == pid } }
    }
    val recentMoments = remember(space.moments, friend.userId) {
        space.moments.filter { it.authorId == friend.userId }.take(5)
    }
    val photos = remember(space.collectionPhotos, friend.userId) {
        space.collectionPhotos.filter { it.ownerId == friend.userId }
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FriendAvatarBubble(
                    iconKey = friend.avatarEmoji,
                    photoB64 = friend.avatarPhotoB64,
                    size = 64.dp,
                    highlightRing = !friend.nowSpinningTitle.isNullOrBlank()
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = friend.displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = friend.handle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (friend.bio.isNotBlank()) {
                Text(
                    text = friend.bio,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (friend.interests.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Interests", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        friend.interests.forEach { tag ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (friend.musicGenres.isNotEmpty() || friend.topArtists.isNotEmpty()) {
                KithSurfaceCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Music Taste", style = MaterialTheme.typography.titleSmall)
                        }
                        if (friend.musicGenres.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                friend.musicGenres.forEach { genre ->
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                                    ) {
                                        Text(
                                            text = genre,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (friend.topArtists.isNotEmpty()) {
                            Text(
                                text = friend.topArtists.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (!friend.nowSpinningTitle.isNullOrBlank()) {
                SpotifyTrackCard(
                    title = friend.nowSpinningTitle,
                    artist = friend.nowSpinningArtist.orEmpty(),
                    spotifyUrl = friend.nowSpinningUrl,
                    artUrl = friend.nowSpinningArtUrl
                )
            }

            if (pinned.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pinned Posts", style = MaterialTheme.typography.titleSmall)
                    pinned.forEach { post ->
                        KithSurfaceCard(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.PushPin,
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
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (recentMoments.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Recent Moments", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(recentMoments, key = { it.id }) { m ->
                            KithSurfaceCard(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                contentPadding = PaddingValues(10.dp),
                                modifier = Modifier.width(134.dp)
                            ) {
                                if (!m.mediaPreviewB64.isNullOrBlank()) {
                                    Base64Photo(
                                        base64 = m.mediaPreviewB64,
                                        contentDescription = m.caption,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(88.dp)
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
                            }
                        }
                    }
                }
            }

            if (photos.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Photo Collections", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(photos, key = { it.id }) { photo ->
                            KithSurfaceCard(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.width(136.dp)
                            ) {
                                Base64Photo(
                                    base64 = photo.photoB64,
                                    contentDescription = photo.caption,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(104.dp)
                                )
                                Text(
                                    text = photo.albumTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (friend.locationSharing && !friend.locationLabel.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Place,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${friend.locationLabel} • ${friend.locationNote.orEmpty()}".trimEnd(' ', '•'),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (friend.userId != currentUserId) {
                KithPrimaryButton(
                    text = "Message ${friend.displayName}",
                    icon = Icons.AutoMirrored.Rounded.Chat,
                    onClick = onStartDm,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun FriendRosterCard(
    member: CircleMember,
    isMe: Boolean,
    onClick: () -> Unit
) {
    KithSurfaceCard(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
        modifier = Modifier.width(116.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FriendAvatarBubble(
                iconKey = member.avatarEmoji,
                photoB64 = member.avatarPhotoB64,
                size = 52.dp,
                highlightRing = !member.nowSpinningTitle.isNullOrBlank()
            )
            Text(
                text = if (isMe) "You" else member.displayName,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = member.interests.firstOrNull() ?: member.musicGenres.firstOrNull() ?: member.handle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ClubCard(
    club: Club,
    postCount: Int,
    onOpenFeed: () -> Unit,
    onOpenChat: () -> Unit
) {
    val coverRes = when (club.coverKey) {
        "vinyl" -> R.drawable.img_club_vinyl
        "supper" -> R.drawable.img_club_supper
        "film" -> R.drawable.img_club_film
        else -> null
    }

    KithSurfaceCard(
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (coverRes != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
            ) {
                Image(
                    painter = painterResource(id = coverRes),
                    contentDescription = "${club.name} cover illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.68f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = KithIcons.resolveIcon(club.emoji),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = club.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.45f)
                    ) {
                        Text(
                            text = "${club.memberUids.size} members",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (coverRes == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = KithIcons.resolveIcon(club.emoji),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Text(
                            text = club.name,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Text(
                            text = "${club.memberUids.size} members",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (club.description.isNotBlank()) {
                Text(
                    text = club.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KithSecondaryButton(
                    text = "Feed ($postCount)",
                    icon = Icons.Rounded.PhotoLibrary,
                    onClick = onOpenFeed,
                    modifier = Modifier.weight(1f)
                )
                KithPrimaryButton(
                    text = "Club Chat",
                    icon = Icons.AutoMirrored.Rounded.Chat,
                    onClick = onOpenChat,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CreateClubSheet(
    members: List<CircleMember>,
    currentUserId: String,
    isBusy: Boolean,
    onCreate: (
        name: String,
        description: String,
        iconKey: String,
        coverKey: String,
        selectedMemberUids: List<String>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedIconKey by remember { mutableStateOf("vinyl") }
    var selectedCover by remember { mutableStateOf("vinyl") }
    val selectedUids = remember(members) {
        mutableStateListOf<String>().apply { addAll(members.map { it.userId }) }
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
            Text("Start a Private Club", style = MaterialTheme.typography.headlineSmall)

            KithTextField(
                value = name,
                onValueChange = { name = it },
                label = "Club Name (e.g. Film Roll)",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("club_name_input")
            )

            KithTextField(
                value = description,
                onValueChange = { description = it },
                label = "What's this club about?",
                singleLine = false,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Club Emblem", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KithIcons.clubOptions.forEach { opt ->
                    KithTonalPill(
                        text = opt.label,
                        selected = selectedIconKey == opt.key,
                        icon = opt.icon,
                        onClick = { selectedIconKey = opt.key }
                    )
                }
            }

            Text("Cover Style", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CLUB_COVERS.forEach { (key, label) ->
                    KithTonalPill(
                        text = label,
                        selected = selectedCover == key,
                        onClick = { selectedCover = key }
                    )
                }
            }

            if (members.size > 1) {
                Text("Friends in This Club", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    members.forEach { member ->
                        val isMe = member.userId == currentUserId
                        val checked = isMe || member.userId in selectedUids
                        KithTonalPill(
                            text = member.displayName,
                            selected = checked,
                            icon = if (checked) Icons.Rounded.Check else null,
                            onClick = {
                                if (!isMe) {
                                    if (checked) selectedUids.remove(member.userId)
                                    else selectedUids.add(member.userId)
                                }
                            }
                        )
                    }
                }
            }

            KithPrimaryButton(
                text = "Create Private Club",
                isLoading = isBusy,
                enabled = !isBusy && name.trim().length >= 2,
                onClick = {
                    onCreate(
                        name,
                        description,
                        selectedIconKey,
                        selectedCover,
                        selectedUids.toList()
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_club_submit_button")
            )
        }
    }
}
