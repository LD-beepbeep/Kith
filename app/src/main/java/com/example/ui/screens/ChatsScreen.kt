package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.LocationHelper
import com.example.data.RecordedVoiceClip
import com.example.data.SpotifyClient
import com.example.data.model.ChatMessage
import com.example.data.model.ChatMessageType
import com.example.data.model.ChatThread
import com.example.data.model.ChatThreadType
import com.example.data.model.CircleMember
import com.example.ui.CircleSpaceData
import com.example.ui.UiState
import com.example.ui.components.Base64Photo
import com.example.ui.components.FriendAvatarBubble
import com.example.ui.components.KithEmptyState
import com.example.ui.components.KithErrorBanner
import com.example.ui.components.KithLoadingState
import com.example.ui.components.KithPillTabBar
import com.example.ui.components.KithPrimaryButton
import com.example.ui.components.KithSecondaryButton
import com.example.ui.components.KithSurfaceCard
import com.example.ui.components.KithTabOption
import com.example.ui.components.KithTextField
import com.example.ui.components.KithTonalPill
import com.example.ui.components.VoiceClipPill
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.KithIcons

private enum class ChatThreadFilter(val label: String) {
    ALL("All"),
    DM("Direct"),
    GROUP("Groups"),
    CLUB("Clubs")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatsScreen(
    space: CircleSpaceData,
    currentUserId: String,
    activeThreadId: String?,
    messagesState: UiState<List<ChatMessage>>,
    isRecordingVoice: Boolean,
    playingClipId: String?,
    isBusy: Boolean,
    onSelectThread: (ChatThread) -> Unit,
    onCloseThread: () -> Unit,
    onStartDm: (CircleMember) -> Unit,
    onCreateGroupChat: (title: String, iconKey: String, memberUids: List<String>) -> Unit,
    onStartVoiceRecord: () -> Unit,
    onStopVoiceRecord: ((RecordedVoiceClip) -> Unit) -> Unit,
    onTogglePlayAudio: (String, String) -> Unit,
    onSendPhotoMessage: (thread: ChatThread, uri: Uri, caption: String, replyTo: ChatMessage?) -> Unit,
    onToggleMessageReaction: (thread: ChatThread, message: ChatMessage, reactionKey: String) -> Unit,
    onSendMessage: (
        thread: ChatThread,
        text: String,
        type: ChatMessageType,
        attachmentTitle: String?,
        attachmentSubtitle: String?,
        attachmentUrl: String?,
        audioB64: String?,
        audioDurationMs: Long?,
        replyTo: ChatMessage?
    ) -> Unit
) {
    val membersById = remember(space.members) { space.members.associateBy { it.userId } }
    val activeThread = remember(space.threads, activeThreadId) {
        space.threads.firstOrNull { it.id == activeThreadId }
    }

    var filter by remember { mutableStateOf(ChatThreadFilter.ALL) }
    var showNewDmPicker by remember { mutableStateOf(false) }
    var showNewGroupSheet by remember { mutableStateOf(false) }

    if (activeThread != null) {
        BackHandler(onBack = onCloseThread)
        val peer = remember(activeThread, membersById, currentUserId) {
            if (activeThread.typeEnum() == ChatThreadType.DM) {
                activeThread.memberUids.firstOrNull { it != currentUserId }?.let { membersById[it] }
            } else null
        }
        ChatRoomView(
            thread = activeThread,
            peerMember = peer,
            membersById = membersById,
            me = space.currentMember,
            currentUserId = currentUserId,
            messagesState = messagesState,
            isRecordingVoice = isRecordingVoice,
            playingClipId = playingClipId,
            isBusy = isBusy,
            onBack = onCloseThread,
            onStartVoiceRecord = onStartVoiceRecord,
            onStopVoiceRecord = onStopVoiceRecord,
            onTogglePlayAudio = onTogglePlayAudio,
            onSendPhoto = { uri, caption, replyTo ->
                onSendPhotoMessage(activeThread, uri, caption, replyTo)
            },
            onToggleReaction = { msg, key ->
                onToggleMessageReaction(activeThread, msg, key)
            },
            onSendMessage = { text, type, title, sub, url, audioB64, audioMs, replyTo ->
                onSendMessage(activeThread, text, type, title, sub, url, audioB64, audioMs, replyTo)
            }
        )
        return
    }

    val otherFriends = remember(space.members, currentUserId) {
        space.members.filter { it.userId != currentUserId }
    }

    val filteredThreads = remember(space.threads, filter) {
        when (filter) {
            ChatThreadFilter.ALL -> space.threads
            ChatThreadFilter.DM -> space.threads.filter { it.typeEnum() == ChatThreadType.DM }
            ChatThreadFilter.GROUP -> space.threads.filter { it.typeEnum() == ChatThreadType.GROUP }
            ChatThreadFilter.CLUB -> space.threads.filter { it.typeEnum() == ChatThreadType.CLUB }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "chats_action_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KithSecondaryButton(
                    text = "Direct",
                    icon = Icons.Rounded.AddComment,
                    enabled = otherFriends.isNotEmpty(),
                    onClick = { showNewDmPicker = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("new_dm_button")
                )
                KithPrimaryButton(
                    text = "Group Chat",
                    icon = Icons.Rounded.GroupAdd,
                    enabled = otherFriends.isNotEmpty(),
                    onClick = { showNewGroupSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("new_group_chat_button")
                )
            }
        }

        item(key = "chat_filters") {
            KithPillTabBar(
                options = ChatThreadFilter.entries.map { KithTabOption(it, it.label) },
                selected = filter,
                onSelect = { filter = it }
            )
        }

        if (filteredThreads.isEmpty()) {
            item(key = "empty_threads") {
                KithEmptyState(
                    icon = Icons.Rounded.Forum,
                    title = "No Conversations Yet",
                    subtitle = if (otherFriends.isEmpty()) {
                        "Invite friends from your Profile to start direct messages and group chats."
                    } else {
                        "Start a direct message, group chat, or club room."
                    }
                )
            }
        } else {
            items(filteredThreads, key = { it.id }) { thread ->
                val peer = if (thread.typeEnum() == ChatThreadType.DM) {
                    thread.memberUids.firstOrNull { it != currentUserId }?.let { membersById[it] }
                } else null

                ThreadRowCard(
                    thread = thread,
                    peerMember = peer,
                    onClick = { onSelectThread(thread) }
                )
            }
        }
    }

    if (showNewDmPicker) {
        ModalBottomSheet(
            onDismissRequest = { showNewDmPicker = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Start Direct Message", style = MaterialTheme.typography.headlineSmall)
                otherFriends.forEach { friend ->
                    KithSurfaceCard(
                        onClick = {
                            showNewDmPicker = false
                            onStartDm(friend)
                        },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FriendAvatarBubble(
                                iconKey = friend.avatarEmoji,
                                photoB64 = friend.avatarPhotoB64,
                                size = 44.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(friend.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = friend.handle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewGroupSheet) {
        var groupTitle by remember { mutableStateOf("") }
        var selectedIconKey by remember { mutableStateOf("music") }
        val selectedMembers = remember {
            mutableStateListOf<String>().apply { addAll(otherFriends.take(3).map { it.userId }) }
        }

        ModalBottomSheet(
            onDismissRequest = { showNewGroupSheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("New Group Chat", style = MaterialTheme.typography.headlineSmall)
                KithTextField(
                    value = groupTitle,
                    onValueChange = { groupTitle = it },
                    label = "Group Name (e.g. Road Trip Crew)",
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Icon", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KithIcons.clubOptions.forEach { opt ->
                        val selected = selectedIconKey == opt.key
                        Surface(
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                            else BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { selectedIconKey = opt.key }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(opt.icon, contentDescription = opt.label, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                Text("Friends in Group", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    otherFriends.forEach { friend ->
                        val checked = friend.userId in selectedMembers
                        KithTonalPill(
                            text = friend.displayName,
                            selected = checked,
                            icon = if (checked) Icons.Rounded.Check else null,
                            onClick = {
                                if (checked) selectedMembers.remove(friend.userId)
                                else selectedMembers.add(friend.userId)
                            }
                        )
                    }
                }

                KithPrimaryButton(
                    text = "Create Group Chat",
                    isLoading = isBusy,
                    enabled = !isBusy && groupTitle.trim().length >= 2,
                    onClick = {
                        onCreateGroupChat(groupTitle.trim(), selectedIconKey, selectedMembers.toList())
                        showNewGroupSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ThreadRowCard(
    thread: ChatThread,
    peerMember: CircleMember?,
    onClick: () -> Unit
) {
    val type = thread.typeEnum()
    val displayTitle = peerMember?.displayName ?: thread.title
    val iconKey = peerMember?.avatarEmoji ?: thread.emoji
    val photoB64 = peerMember?.avatarPhotoB64
    val typeLabel = when (type) {
        ChatThreadType.DM -> "Direct"
        ChatThreadType.GROUP -> "${thread.memberUids.size}"
        ChatThreadType.CLUB -> "Club"
    }

    KithSurfaceCard(
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FriendAvatarBubble(
                iconKey = iconKey,
                photoB64 = photoB64,
                size = 50.dp,
                containerColor = when (type) {
                    ChatThreadType.CLUB -> MaterialTheme.colorScheme.secondaryContainer
                    ChatThreadType.GROUP -> MaterialTheme.colorScheme.tertiaryContainer
                    ChatThreadType.DM -> MaterialTheme.colorScheme.primaryContainer
                }
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Text(
                                text = typeLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatRelativeTime(thread.lastMessageAt ?: thread.updatedAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = if (thread.lastMessageText.isNotBlank()) {
                        "${thread.lastSenderName}: ${thread.lastMessageText}"
                    } else "Tap to say hello",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChatRoomView(
    thread: ChatThread,
    peerMember: CircleMember?,
    membersById: Map<String, CircleMember>,
    me: CircleMember?,
    currentUserId: String,
    messagesState: UiState<List<ChatMessage>>,
    isRecordingVoice: Boolean,
    playingClipId: String?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onStartVoiceRecord: () -> Unit,
    onStopVoiceRecord: ((RecordedVoiceClip) -> Unit) -> Unit,
    onTogglePlayAudio: (String, String) -> Unit,
    onSendPhoto: (Uri, String, ChatMessage?) -> Unit,
    onToggleReaction: (ChatMessage, String) -> Unit,
    onSendMessage: (
        text: String,
        type: ChatMessageType,
        attachmentTitle: String?,
        attachmentSubtitle: String?,
        attachmentUrl: String?,
        audioB64: String?,
        audioDurationMs: Long?,
        replyTo: ChatMessage?
    ) -> Unit
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedMessageForActions by remember { mutableStateOf<ChatMessage?>(null) }
    var showAttachTray by remember { mutableStateOf(false) }
    var showTrackForm by remember { mutableStateOf(false) }
    var trackTitle by remember { mutableStateOf(me?.nowSpinningTitle.orEmpty()) }
    var trackArtist by remember { mutableStateOf(me?.nowSpinningArtist.orEmpty()) }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onSendPhoto(uri, draft, replyingTo)
            draft = ""
            replyingTo = null
            showAttachTray = false
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartVoiceRecord()
    }

    val messageCount = (messagesState as? UiState.Success)?.data?.size ?: 0
    LaunchedEffect(messageCount) {
        if (messageCount > 0) {
            listState.animateScrollToItem(messageCount - 1)
        }
    }

    val roomTitle = peerMember?.displayName ?: thread.title
    val roomSubtitle = when (thread.typeEnum()) {
        ChatThreadType.DM -> peerMember?.handle ?: "Direct message"
        ChatThreadType.GROUP -> "${thread.memberUids.size} friends in group"
        ChatThreadType.CLUB -> "${thread.memberUids.size} in club"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Header
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to chats")
                }
                FriendAvatarBubble(
                    iconKey = peerMember?.avatarEmoji ?: thread.emoji,
                    photoB64 = peerMember?.avatarPhotoB64,
                    size = 40.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = roomTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = roomSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        HorizontalDivider(
            thickness = 0.6.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )

        // Messages List
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (messagesState) {
                is UiState.Loading -> KithLoadingState(
                    message = "Loading conversation…",
                    modifier = Modifier.align(Alignment.Center)
                )
                is UiState.Error -> Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp)
                ) {
                    KithErrorBanner(message = messagesState.message)
                }

                is UiState.Success -> {
                    val msgs = messagesState.data
                    if (msgs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp)
                        ) {
                            KithEmptyState(
                                icon = Icons.Rounded.Forum,
                                title = "Start the conversation",
                                subtitle = "Send a message, photo, track, or voice note."
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(msgs, key = { it.id }) { msg ->
                                val isMine = msg.senderId == currentUserId
                                val sender = membersById[msg.senderId]
                                val showActions = selectedMessageForActions?.id == msg.id
                                val reactionsMap = msg.reactionsByKey()

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.Bottom,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (!isMine) {
                                            FriendAvatarBubble(
                                                iconKey = sender?.avatarEmoji ?: msg.senderEmoji,
                                                photoB64 = sender?.avatarPhotoB64,
                                                size = 30.dp
                                            )
                                        }

                                        Column(
                                            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                                        ) {
                                            if (!isMine && thread.typeEnum() != ChatThreadType.DM) {
                                                Text(
                                                    text = msg.senderName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(start = 4.dp, bottom = 3.dp)
                                                )
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(
                                                    topStart = 20.dp,
                                                    topEnd = 20.dp,
                                                    bottomStart = if (isMine) 20.dp else 6.dp,
                                                    bottomEnd = if (isMine) 6.dp else 20.dp
                                                ),
                                                color = if (isMine) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surfaceContainerLowest,
                                                border = if (isMine) null else BorderStroke(
                                                    0.8.dp,
                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                                ),
                                                modifier = Modifier
                                                    .widthIn(max = 300.dp)
                                                    .clickable {
                                                        selectedMessageForActions = if (showActions) null else msg
                                                    }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    if (!msg.replyToSenderName.isNullOrBlank() && !msg.replyToSnippet.isNullOrBlank()) {
                                                        Surface(
                                                            shape = MaterialTheme.shapes.small,
                                                            color = if (isMine) {
                                                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
                                                            } else {
                                                                MaterialTheme.colorScheme.surfaceContainer
                                                            }
                                                        ) {
                                                            Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
                                                                Text(
                                                                    text = "Replying to ${msg.replyToSenderName}",
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    color = if (isMine) MaterialTheme.colorScheme.onPrimary
                                                                    else MaterialTheme.colorScheme.primary
                                                                )
                                                                Text(
                                                                    text = msg.replyToSnippet,
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                        }
                                                    }

                                                    when (msg.typeEnum()) {
                                                        ChatMessageType.PHOTO -> {
                                                            msg.mediaPreviewB64?.let { b64 ->
                                                                Base64Photo(
                                                                    base64 = b64,
                                                                    contentDescription = "Photo in chat",
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .height(180.dp)
                                                                        .clip(MaterialTheme.shapes.medium)
                                                                )
                                                            }
                                                        }

                                                        ChatMessageType.VOICE -> {
                                                            msg.audioB64?.let { b64 ->
                                                                VoiceClipPill(
                                                                    clipId = msg.id,
                                                                    audioB64 = b64,
                                                                    durationMs = msg.audioDurationMs ?: 0L,
                                                                    isPlaying = playingClipId == msg.id,
                                                                    onTogglePlay = onTogglePlayAudio
                                                                )
                                                            }
                                                        }

                                                        ChatMessageType.MUSIC -> {
                                                            if (!msg.attachmentTitle.isNullOrBlank()) {
                                                                ChatAttachmentCard(
                                                                    icon = Icons.Rounded.Album,
                                                                    title = msg.attachmentTitle,
                                                                    subtitle = msg.attachmentSubtitle,
                                                                    onClick = {
                                                                        SpotifyClient.openInSpotify(
                                                                            context,
                                                                            msg.attachmentUrl
                                                                                ?: "${msg.attachmentTitle} ${msg.attachmentSubtitle.orEmpty()}"
                                                                        )
                                                                    }
                                                                )
                                                            }
                                                        }

                                                        ChatMessageType.LOCATION -> {
                                                            if (!msg.attachmentTitle.isNullOrBlank()) {
                                                                ChatAttachmentCard(
                                                                    icon = Icons.Rounded.Place,
                                                                    title = msg.attachmentTitle,
                                                                    subtitle = "Tap to open directions",
                                                                    onClick = {
                                                                        LocationHelper.openInMapsApp(
                                                                            context = context,
                                                                            latitude = null,
                                                                            longitude = null,
                                                                            label = msg.attachmentTitle
                                                                        )
                                                                    }
                                                                )
                                                            }
                                                        }

                                                        ChatMessageType.EVENT -> {
                                                            if (!msg.attachmentTitle.isNullOrBlank()) {
                                                                ChatAttachmentCard(
                                                                    icon = Icons.Rounded.CalendarMonth,
                                                                    title = msg.attachmentTitle,
                                                                    subtitle = msg.attachmentSubtitle
                                                                )
                                                            }
                                                        }

                                                        ChatMessageType.POLL -> {
                                                            if (!msg.attachmentTitle.isNullOrBlank()) {
                                                                ChatAttachmentCard(
                                                                    icon = Icons.Rounded.Poll,
                                                                    title = msg.attachmentTitle,
                                                                    subtitle = msg.attachmentSubtitle
                                                                )
                                                            }
                                                        }

                                                        ChatMessageType.PLACE -> {
                                                            if (!msg.attachmentTitle.isNullOrBlank()) {
                                                                ChatAttachmentCard(
                                                                    icon = Icons.Rounded.Place,
                                                                    title = msg.attachmentTitle,
                                                                    subtitle = msg.attachmentSubtitle
                                                                )
                                                            }
                                                        }

                                                        ChatMessageType.POST_REPLY -> {
                                                            if (!msg.attachmentTitle.isNullOrBlank()) {
                                                                ChatAttachmentCard(
                                                                    icon = Icons.Rounded.FormatQuote,
                                                                    title = msg.attachmentTitle,
                                                                    subtitle = msg.attachmentSubtitle
                                                                )
                                                            }
                                                        }

                                                        ChatMessageType.TEXT -> Unit
                                                    }

                                                    val hideDefaultLabel = (msg.typeEnum() == ChatMessageType.VOICE && msg.text == "Voice message") ||
                                                        (msg.typeEnum() == ChatMessageType.PHOTO && msg.text == "Photo")
                                                    if (!hideDefaultLabel && msg.text.isNotBlank()) {
                                                        Text(
                                                            text = msg.text,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = if (isMine) MaterialTheme.colorScheme.onPrimary
                                                            else MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }

                                            if (reactionsMap.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    reactionsMap.forEach { (key, uids) ->
                                                        val opt = KithIcons.resolveReaction(key)
                                                        val reactedByMe = currentUserId in uids
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = if (reactedByMe) MaterialTheme.colorScheme.primaryContainer
                                                            else MaterialTheme.colorScheme.surfaceContainer,
                                                            border = BorderStroke(
                                                                0.8.dp,
                                                                if (reactedByMe) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                                            ),
                                                            modifier = Modifier
                                                                .minimumInteractiveComponentSize()
                                                                .clickable { onToggleReaction(msg, key) }
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = opt.icon,
                                                                    contentDescription = opt.label,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(14.dp)
                                                                )
                                                                Text(
                                                                    text = "${uids.size}",
                                                                    style = MaterialTheme.typography.labelMedium
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            AnimatedVisibility(visible = showActions) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                                                    modifier = Modifier.padding(top = 6.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 4.dp)
                                                    ) {
                                                        IconButton(
                                                            onClick = {
                                                                replyingTo = msg
                                                                selectedMessageForActions = null
                                                            }
                                                        ) {
                                                            Icon(
                                                                Icons.AutoMirrored.Rounded.Reply,
                                                                contentDescription = "Reply to message",
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                        KithIcons.reactionOptions.forEach { reaction ->
                                                            IconButton(
                                                                onClick = {
                                                                    onToggleReaction(msg, reaction.key)
                                                                    selectedMessageForActions = null
                                                                }
                                                            ) {
                                                                Icon(
                                                                    imageVector = reaction.icon,
                                                                    contentDescription = reaction.label,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(18.dp)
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
        }

        // Reply Preview Strip
        AnimatedVisibility(visible = replyingTo != null) {
            replyingTo?.let { target ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Reply,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Replying to ${target.senderName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = target.text.ifBlank { target.attachmentTitle ?: target.messageType },
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { replyingTo = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel reply")
                        }
                    }
                }
            }
        }

        // Expandable Attachment Tray
        AnimatedVisibility(visible = showAttachTray) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KithSecondaryButton(
                            text = "Photo",
                            icon = Icons.Rounded.PhotoCamera,
                            enabled = !isBusy,
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.weight(1f)
                        )
                        KithSecondaryButton(
                            text = "Track",
                            icon = Icons.Rounded.Album,
                            onClick = { showTrackForm = !showTrackForm },
                            modifier = Modifier.weight(1f)
                        )
                        if (me?.locationSharing == true && !me.locationLabel.isNullOrBlank()) {
                            KithSecondaryButton(
                                text = "Pin",
                                icon = Icons.Rounded.Place,
                                onClick = {
                                    onSendMessage(
                                        me.locationNote?.takeIf { it.isNotBlank() } ?: "Around here right now",
                                        ChatMessageType.LOCATION,
                                        me.locationLabel,
                                        null,
                                        null,
                                        null,
                                        null,
                                        replyingTo
                                    )
                                    replyingTo = null
                                    showAttachTray = false
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    AnimatedVisibility(visible = showTrackForm) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                KithTextField(
                                    value = trackTitle,
                                    onValueChange = { trackTitle = it },
                                    label = "Track",
                                    modifier = Modifier.weight(1f)
                                )
                                KithTextField(
                                    value = trackArtist,
                                    onValueChange = { trackArtist = it },
                                    label = "Artist",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                KithPrimaryButton(
                                    text = "Send Track",
                                    enabled = trackTitle.isNotBlank(),
                                    onClick = {
                                        if (trackTitle.isNotBlank()) {
                                            onSendMessage(
                                                draft.ifBlank { "Put this on" },
                                                ChatMessageType.MUSIC,
                                                trackTitle,
                                                trackArtist.ifBlank { "Spotify" },
                                                SpotifyClient.buildSpotifySearchUrl(trackTitle, trackArtist),
                                                null,
                                                null,
                                                replyingTo
                                            )
                                            draft = ""
                                            replyingTo = null
                                            showTrackForm = false
                                            showAttachTray = false
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Composer Bar
        HorizontalDivider(
            thickness = 0.6.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { showAttachTray = !showAttachTray }) {
                    Icon(
                        imageVector = if (showAttachTray) Icons.Rounded.Close else Icons.Rounded.Add,
                        contentDescription = "Attach photo, track, or location",
                        tint = if (showAttachTray) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = {
                        Text(if (isRecordingVoice) "Recording voice message…" else "Message…")
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )

                Spacer(modifier = Modifier.width(4.dp))

                IconButton(
                    onClick = {
                        if (isRecordingVoice) {
                            onStopVoiceRecord { clip ->
                                onSendMessage(
                                    "Voice message",
                                    ChatMessageType.VOICE,
                                    null,
                                    null,
                                    null,
                                    clip.base64,
                                    clip.durationMs,
                                    replyingTo
                                )
                                replyingTo = null
                            }
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onStartVoiceRecord()
                            else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (isRecordingVoice) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isRecordingVoice) "Stop and send voice note" else "Record voice note",
                        tint = if (isRecordingVoice) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (draft.isNotBlank() && !isRecordingVoice) MaterialTheme.colorScheme.primary
                    else Color.Transparent
                ) {
                    IconButton(
                        onClick = {
                            if (draft.isNotBlank()) {
                                onSendMessage(draft, ChatMessageType.TEXT, null, null, null, null, null, replyingTo)
                                draft = ""
                                replyingTo = null
                            }
                        },
                        enabled = draft.isNotBlank() && !isRecordingVoice,
                        modifier = Modifier.testTag("chat_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send message",
                            tint = if (draft.isNotBlank() && !isRecordingVoice) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatAttachmentCard(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
