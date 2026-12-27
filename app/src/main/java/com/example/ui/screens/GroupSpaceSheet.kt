package com.example.ui.screens

import com.example.ui.components.KithSheetDragHandle
import com.example.ui.components.rememberKithLockedSheetState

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.WeatherForecast
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.CircleMember
import com.example.ui.CircleSpaceData
import com.example.ui.components.Base64Photo
import com.example.ui.components.FriendAvatarBubble
import com.example.ui.components.KithPillTabBar
import com.example.ui.components.KithPrimaryButton
import com.example.ui.components.KithSecondaryButton
import com.example.ui.components.KithSurfaceCard
import com.example.ui.components.KithTabOption
import com.example.ui.components.KithTextField
import com.example.ui.components.KithTonalPill
import com.example.ui.components.CropAspectPreset
import com.example.ui.components.PhotoCropDialog
import com.example.ui.components.ZoomablePhotoDialog
import com.example.ui.components.WeatherBadgePill
import com.example.ui.components.formatEventDateTime
import com.example.ui.theme.KithIcons

private enum class SpaceDrawerTab(val label: String) {
    OVERVIEW("Linked"),
    MEDIA("Gallery"),
    EDIT("Group")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GroupSpaceDrawerSheet(
    space: CircleSpaceData,
    thread: ChatThread,
    messages: List<ChatMessage>,
    weatherByKey: Map<String, WeatherForecast>,
    currentUserId: String,
    isAdmin: Boolean,
    isBusy: Boolean,
    onPrepareCoverPhoto: (Uri, (String) -> Unit) -> Unit,
    onUpdateGroup: (title: String, desc: String, iconKey: String, coverB64: String?, memberUids: List<String>, includeAllMembers: Boolean) -> Unit,
    onDeleteGroup: () -> Unit,
    onOpenFriendProfile: (CircleMember) -> Unit,
    onOpenPlansTab: () -> Unit,
    onOpenMapTab: () -> Unit,
    openToSettings: Boolean = false,
    onDismiss: () -> Unit
) {
    var tab by remember(thread.id, openToSettings) {
        mutableStateOf(if (openToSettings) SpaceDrawerTab.EDIT else SpaceDrawerTab.OVERVIEW)
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val linkedEvents = remember(space.events, thread.id) { space.events.filter { it.threadId == thread.id } }
    val linkedSpots = remember(space.places, thread.id) { space.places.filter { it.threadId == thread.id } }
    val linkedPolls = remember(space.polls, thread.id) { space.polls.filter { it.threadId == thread.id } }
    val linkedBucket = remember(space.bucketList, thread.id) { space.bucketList.filter { it.threadId == thread.id } }
    val mediaPhotos = remember(messages, space.posts, thread.id) {
        messages.mapNotNull { it.mediaPreviewB64 }.ifEmpty {
            space.posts.filter { it.threadId == thread.id }.mapNotNull { it.mediaPreviewB64 }
        }
    }

    val canEdit = thread.creatorId == currentUserId || isAdmin || thread.isGroup()

    var editTitle by remember(thread.id, thread.title) { mutableStateOf(thread.title) }
    var editDesc by remember(thread.id, thread.description) { mutableStateOf(thread.description) }
    var editIcon by remember(thread.id, thread.emoji) { mutableStateOf(thread.emoji) }
    var editCover by remember(thread.id, thread.coverPhotoB64) { mutableStateOf(thread.coverPhotoB64) }
    var editMembers by remember(thread.id, thread.memberUids) { mutableStateOf(thread.memberUids.toSet()) }
    var editIncludeAll by remember(thread.id, thread.includeAllMembers) { mutableStateOf(thread.includeAllMembers) }
    var pendingCoverCropUri by remember { mutableStateOf<Uri?>(null) }

    val coverPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pendingCoverCropUri = uri
    }

    pendingCoverCropUri?.let { uriToCrop ->
        PhotoCropDialog(
            sourceUri = uriToCrop,
            title = "Crop group picture",
            isCircularMask = false,
            allowAspectChange = true,
            initialAspect = CropAspectPreset.WIDE,
            availableAspects = listOf(CropAspectPreset.WIDE, CropAspectPreset.LANDSCAPE, CropAspectPreset.SQUARE),
            maxOutputDim = 720,
            onDismiss = { pendingCoverCropUri = null },
            onCropped = { result ->
                pendingCoverCropUri = null
                editCover = result.jpegBase64
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        sheetState = rememberKithLockedSheetState(),
        dragHandle = { KithSheetDragHandle(onDismiss = onDismiss) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            var zoomBannerPayload by remember { mutableStateOf<String?>(null) }
            zoomBannerPayload?.let { payload ->
                ZoomablePhotoDialog(
                    photoPayload = payload,
                    title = thread.title,
                    onDismiss = { zoomBannerPayload = null }
                )
            }
            if (!thread.coverPhotoB64.isNullOrBlank()) {
                Base64Photo(
                    base64 = thread.coverPhotoB64,
                    contentDescription = thread.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { zoomBannerPayload = thread.coverPhotoB64 }
                        .testTag("group_banner_zoom")
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(thread.title, style = MaterialTheme.typography.headlineSmall)
                if (thread.description.isNotBlank()) {
                    Text(
                        thread.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            KithPillTabBar(
                options = listOf(
                    KithTabOption(SpaceDrawerTab.OVERVIEW, "Linked"),
                    KithTabOption(SpaceDrawerTab.MEDIA, "Gallery"),
                    KithTabOption(SpaceDrawerTab.EDIT, "Group")
                ),
                selected = tab,
                onSelect = { tab = it }
            )

            when (tab) {
                SpaceDrawerTab.OVERVIEW -> {
                    if (linkedEvents.isEmpty() && linkedSpots.isEmpty() && linkedPolls.isEmpty() && linkedBucket.isEmpty()) {
                        KithSurfaceCard(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            contentPadding = PaddingValues(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Nothing linked to ${thread.title} yet. Link a plan, poll, saved spot, or bucket item to this group when creating it.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (linkedEvents.isNotEmpty()) {
                        Text("Upcoming plans", style = MaterialTheme.typography.titleSmall)
                        linkedEvents.forEach { ev ->
                            val fc = weatherByKey["ev_${ev.id}"]
                            KithSurfaceCard(
                                onClick = {
                                    onDismiss()
                                    onOpenPlansTab()
                                },
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ev.title, style = MaterialTheme.typography.titleSmall)
                                        val dateMs = ev.eventDateEpochMs.takeIf { it > 0L } ?: ev.leadingProposedDateEpochMs() ?: 0L
                                        Text(
                                            if (dateMs > 0L) formatEventDateTime(dateMs) else "Date voting open",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (fc != null) WeatherBadgePill(forecast = fc)
                                }
                            }
                        }
                    }

                    if (linkedSpots.isNotEmpty()) {
                        Text("Pinned spots", style = MaterialTheme.typography.titleSmall)
                        linkedSpots.forEach { sp ->
                            KithSurfaceCard(
                                onClick = {
                                    onDismiss()
                                    onOpenMapTab()
                                },
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Place, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sp.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            sp.recommendedDish.orEmpty().ifBlank { sp.addressLabel },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (linkedPolls.isNotEmpty()) {
                        Text("Linked polls", style = MaterialTheme.typography.titleSmall)
                        linkedPolls.forEach { p ->
                            KithSurfaceCard(
                                onClick = {
                                    onDismiss()
                                    onOpenPlansTab()
                                },
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Poll, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(p.question, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${p.totalUniqueVoters()} voted",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (linkedBucket.isNotEmpty()) {
                        Text("Shared list", style = MaterialTheme.typography.titleSmall)
                        linkedBucket.forEach { b ->
                            KithSurfaceCard(
                                onClick = {
                                    onDismiss()
                                    onOpenPlansTab()
                                },
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Checklist, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Text(b.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Text(
                                        if (b.completed) "Done" else "${b.voteUids.size} votes",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                SpaceDrawerTab.MEDIA -> {
                    if (mediaPhotos.isEmpty()) {
                        Text(
                            "Photos and hangout memories shared in this group appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            mediaPhotos.take(12).forEach { b64 ->
                                Base64Photo(
                                    base64 = b64,
                                    contentDescription = "Shared group photo",
                                    modifier = Modifier
                                        .size(100.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                        }
                    }
                }

                SpaceDrawerTab.EDIT -> {
                    Text("Members (${thread.memberUids.size})", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(space.members.filter { it.userId in thread.memberUids }, key = { it.userId }) { member ->
                            Surface(
                                onClick = {
                                    onDismiss()
                                    onOpenFriendProfile(member)
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 5.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FriendAvatarBubble(
                                        iconKey = member.avatarEmoji,
                                        photoB64 = member.avatarPhotoB64,
                                        size = 28.dp,
                                        isFreeNow = member.isFreeNow()
                                    )
                                    Text(member.displayName, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    if (canEdit) {
                        KithTextField(
                            value = editTitle,
                            onValueChange = { editTitle = it },
                            label = "Group name",
                            leadingIcon = Icons.Rounded.Groups,
                            modifier = Modifier.fillMaxWidth()
                        )
                        KithTextField(
                            value = editDesc,
                            onValueChange = { editDesc = it },
                            label = "Description",
                            singleLine = false,
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(KithIcons.groupOptions, key = { it.key }) { opt ->
                                KithTonalPill(
                                    text = opt.label,
                                    selected = editIcon == opt.key,
                                    icon = opt.icon,
                                    onClick = { editIcon = opt.key }
                                )
                            }
                        }
                        KithSecondaryButton(
                            text = if (editCover == null) "Add cover photo" else "Change cover photo",
                            icon = Icons.Rounded.AddPhotoAlternate,
                            onClick = {
                                coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Include all circle members", style = MaterialTheme.typography.labelLarge)
                                Text(
                                    "Auto-adds new members and shares linked plans",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            androidx.compose.material3.Switch(
                                checked = editIncludeAll,
                                onCheckedChange = { checked ->
                                    editIncludeAll = checked
                                    if (checked) {
                                        editMembers = space.members.map { it.userId }.toSet()
                                    }
                                },
                                modifier = Modifier.testTag("edit_group_include_all_switch")
                            )
                        }
                        if (!editIncludeAll) {
                            Text("Included friends", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                space.members.forEach { member ->
                                    val selected = member.userId in editMembers
                                    KithTonalPill(
                                        text = if (member.userId == currentUserId) "You" else member.displayName,
                                        selected = selected,
                                        onClick = {
                                            if (member.userId != currentUserId) {
                                                editMembers = if (selected) editMembers - member.userId else editMembers + member.userId
                                            }
                                        }
                                    )
                                }
                            }
                        }
                        KithPrimaryButton(
                            text = "Save group",
                            isLoading = isBusy,
                            enabled = editTitle.isNotBlank() && !isBusy,
                            onClick = {
                                val finalUids = if (editIncludeAll) {
                                    (space.members.map { it.userId } + currentUserId).distinct()
                                } else {
                                    (editMembers + currentUserId).toList()
                                }
                                onUpdateGroup(
                                    editTitle.trim(),
                                    editDesc.trim(),
                                    editIcon,
                                    editCover,
                                    finalUids,
                                    editIncludeAll
                                )
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (thread.creatorId == currentUserId || isAdmin) {
                            KithSecondaryButton(
                                text = "Delete group space",
                                icon = Icons.Rounded.DeleteOutline,
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete ${thread.title}?") },
            text = { Text("This removes the group chat for everyone in the circle.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDismiss()
                        onDeleteGroup()
                    }
                ) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
