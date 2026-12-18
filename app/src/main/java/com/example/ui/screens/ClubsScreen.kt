package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CircleMember
import com.example.data.model.Club
import com.example.ui.CircleSpaceData
import com.example.ui.components.Base64Photo
import com.example.ui.components.FriendAvatarBubble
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "friends_roster") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FRIENDS (${space.members.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Tap a friend to view profile",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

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
                Text(
                    text = "PRIVATE CLUBS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (space.clubs.isEmpty()) {
                item(key = "empty_clubs") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text("No Private Clubs Yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Spin up a club for dinner nights, album swaps, or film rolls with selected friends.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = { showCreateClub = true }) {
                                Text("Create a Club")
                            }
                        }
                    }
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                FriendAvatarBubble(
                    iconKey = friend.avatarEmoji,
                    photoB64 = friend.avatarPhotoB64,
                    size = 62.dp,
                    highlightRing = !friend.nowSpinningTitle.isNullOrBlank()
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(friend.displayName, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        friend.handle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (friend.bio.isNotBlank()) {
                Text(friend.bio, style = MaterialTheme.typography.bodyLarge)
            }

            if (friend.interests.isNotEmpty()) {
                Text("Interests", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    friend.interests.forEach { tag ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            if (friend.musicGenres.isNotEmpty() || friend.topArtists.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Favorite Music", style = MaterialTheme.typography.titleSmall)
                        }
                        if (friend.musicGenres.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                friend.musicGenres.forEach { genre ->
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface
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
                                text = "Top rotation: ${friend.topArtists.joinToString(", ")}",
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
                Text("Pinned Posts", style = MaterialTheme.typography.titleSmall)
                pinned.forEach { post ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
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

            if (recentMoments.isNotEmpty()) {
                Text("Recent Moments", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(recentMoments, key = { it.id }) { m ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.width(130.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                if (!m.mediaPreviewB64.isNullOrBlank()) {
                                    Base64Photo(
                                        base64 = m.mediaPreviewB64,
                                        contentDescription = m.caption,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(84.dp)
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
                Text("Photo Collections", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(photos, key = { it.id }) { photo ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.width(130.dp)
                        ) {
                            Column {
                                Base64Photo(
                                    base64 = photo.photoB64,
                                    contentDescription = photo.caption,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(100.dp)
                                )
                                Text(
                                    text = photo.albumTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(8.dp)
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
                Button(
                    onClick = onStartDm,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Message ${friend.displayName}")
                }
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
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .width(120.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FriendAvatarBubble(
                iconKey = member.avatarEmoji,
                photoB64 = member.avatarPhotoB64,
                size = 48.dp,
                highlightRing = !member.nowSpinningTitle.isNullOrBlank()
            )
            Text(
                text = if (isMe) "${member.displayName} (You)" else member.displayName,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = member.interests.firstOrNull() ?: member.musicGenres.firstOrNull() ?: member.handle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            if (coverRes != null) {
                Image(
                    painter = painterResource(id = coverRes),
                    contentDescription = "${club.name} cover illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                )
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = KithIcons.resolveIcon(club.emoji),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = club.name,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "${club.memberUids.size} members",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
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
                    OutlinedButton(
                        onClick = onOpenFeed,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Feed ($postCount)")
                    }
                    Button(
                        onClick = onOpenChat,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Club Chat")
                    }
                }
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
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Start a Private Club", style = MaterialTheme.typography.headlineSmall)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Club Name (e.g. Film Roll)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("club_name_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("What's this club about?") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Club Icon", style = MaterialTheme.typography.labelMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KithIcons.clubOptions.forEach { opt ->
                    FilterChip(
                        selected = selectedIconKey == opt.key,
                        onClick = { selectedIconKey = opt.key },
                        leadingIcon = { Icon(opt.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(opt.label) }
                    )
                }
            }

            Text("Artwork Style", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CLUB_COVERS.forEach { (key, label) ->
                    FilterChip(
                        selected = selectedCover == key,
                        onClick = { selectedCover = key },
                        label = { Text(label) }
                    )
                }
            }

            if (members.size > 1) {
                Text("Friends in This Club", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    members.forEach { member ->
                        val isMe = member.userId == currentUserId
                        val checked = isMe || member.userId in selectedUids
                        FilterChip(
                            selected = checked,
                            onClick = {
                                if (!isMe) {
                                    if (checked) selectedUids.remove(member.userId)
                                    else selectedUids.add(member.userId)
                                }
                            },
                            label = { Text(member.displayName) },
                            leadingIcon = if (checked) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onCreate(
                        name,
                        description,
                        selectedIconKey,
                        selectedCover,
                        selectedUids.toList()
                    )
                },
                enabled = !isBusy && name.trim().length >= 2,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("create_club_submit_button")
            ) {
                Text("Create Private Club")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
