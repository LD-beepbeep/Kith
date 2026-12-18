package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.VoiceClipPill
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "chats_action_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showNewDmPicker = true },
                    enabled = otherFriends.isNotEmpty(),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("new_dm_button")
                ) {
                    Icon(Icons.Rounded.AddComment, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Direct Message")
                }
                Button(
                    onClick = { showNewGroupSheet = true },
                    enabled = otherFriends.isNotEmpty(),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("new_group_chat_button")
                ) {
                    Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Group Chat")
                }
            }
        }

        item(key = "chat_filters") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ChatThreadFilter.entries, key = { it.name }) { itemFilter ->
                    FilterChip(
                        selected = filter == itemFilter,
                        onClick = { filter = itemFilter },
                        label = { Text(itemFilter.label) }
                    )
                }
            }
        }

        if (filteredThreads.isEmpty()) {
            item(key = "empty_threads") {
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
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "No Conversations Yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (otherFriends.isEmpty()) {
                                "Invite friends into your circle from your Profile to open 1-on-1 DMs and group chats."
                            } else {
                                "Start a 1-on-1 DM, create a side group chat, or jump into a club room."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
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
        ModalBottomSheet(onDismissRequest = { showNewDmPicker = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Start Direct Message", style = MaterialTheme.typography.headlineSmall)
                otherFriends.forEach { friend ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showNewDmPicker = false
                                onStartDm(friend)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FriendAvatarBubble(
                                iconKey = friend.avatarEmoji,
                                photoB64 = friend.avatarPhotoB64,
                                size = 42.dp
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
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("New Group Chat", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(
                    value = groupTitle,
                    onValueChange = { groupTitle = it },
                    label = { Text("Group Name (e.g. Road Trip Crew)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Icon", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KithIcons.clubOptions.forEach { opt ->
                        val selected = selectedIconKey == opt.key
                        Surface(
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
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

                Text("Friends in Group", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    otherFriends.forEach { friend ->
                        val checked = friend.userId in selectedMembers
                        FilterChip(
                            selected = checked,
                            onClick = {
                                if (checked) selectedMembers.remove(friend.userId)
                                else selectedMembers.add(friend.userId)
                            },
                            leadingIcon = if (checked) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            label = { Text(friend.displayName) }
                        )
                    }
                }

                Button(
                    onClick = {
                        onCreateGroupChat(groupTitle.trim(), selectedIconKey, selectedMembers.toList())
                        showNewGroupSheet = false
                    },
                    enabled = !isBusy && groupTitle.trim().length >= 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Create Group Chat")
                }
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
        ChatThreadType.GROUP -> "${thread.memberUids.size} members"
        ChatThreadType.CLUB -> "Club"
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FriendAvatarBubble(
                iconKey = iconKey,
                photoB64 = photoB64,
                size = 48.dp,
                containerColor = when (type) {
                    ChatThreadType.CLUB -> MaterialTheme.colorScheme.secondaryContainer
                    ChatThreadType.GROUP -> MaterialTheme.colorScheme.tertiaryContainer
                    ChatThreadType.DM -> MaterialTheme.colorScheme.primaryContainer
                }
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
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
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = typeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatRelativeTime(thread.lastMessageAt ?: thread.updatedAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (thread.lastMessageText.isNotBlank()) {
                        "${thread.lastSenderName}: ${thread.lastMessageText}"
                    } else "Start the conversation",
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
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to chats")
                }
                FriendAvatarBubble(
                    iconKey = peerMember?.avatarEmoji ?: thread.emoji,
                    photoB64 = peerMember?.avatarPhotoB64,
                    size = 38.dp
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
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Messages List
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (messagesState) {
                is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                is UiState.Error -> Text(
                    text = messagesState.message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp)
                )

                is UiState.Success -> {
                    val msgs = messagesState.data
                    if (msgs.isEmpty()) {
                        Text(
                            text = "Say hello, drop a photo, or record a voice note.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(14.dp),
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
                                                size = 28.dp
                                            )
                                        }

                                        Column(
                                            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                                        ) {
                                            if (!isMine && thread.typeEnum() != ChatThreadType.DM) {
                                                Text(
                                                    text = msg.senderName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                                                )
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(
                                                    topStart = 18.dp,
                                                    topEnd = 18.dp,
                                                    bottomStart = if (isMine) 18.dp else 4.dp,
                                                    bottomEnd = if (isMine) 4.dp else 18.dp
                                                ),
                                                color = if (isMine) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.surface,
                                                border = if (isMine) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                modifier = Modifier
                                                    .widthIn(max = 296.dp)
                                                    .clickable {
                                                        selectedMessageForActions = if (showActions) null else msg
                                                    }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    // Quoted Reply Preview
                                                    if (!msg.replyToSenderName.isNullOrBlank() && !msg.replyToSnippet.isNullOrBlank()) {
                                                        Surface(
                                                            shape = MaterialTheme.shapes.small,
                                                            color = if (isMine) {
                                                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
                                                            } else {
                                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                                            }
                                                        ) {
                                                            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                                                                Text(
                                                                    text = "Replying to ${msg.replyToSenderName}",
                                                                    style = MaterialTheme.typography.labelSmall,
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

                                                    // Rich Attachments
                                                    when (msg.typeEnum()) {
                                                        ChatMessageType.PHOTO -> {
                                                            msg.mediaPreviewB64?.let { b64 ->
                                                                Base64Photo(
                                                                    base64 = b64,
                                                                    contentDescription = "Photo in chat",
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .height(175.dp)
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

                                            // Existing reactions pills
                                            if (reactionsMap.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(3.dp))
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    reactionsMap.forEach { (key, uids) ->
                                                        val opt = KithIcons.resolveReaction(key)
                                                        val reactedByMe = currentUserId in uids
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = if (reactedByMe) MaterialTheme.colorScheme.primaryContainer
                                                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                                                            border = BorderStroke(
                                                                1.dp,
                                                                if (reactedByMe) MaterialTheme.colorScheme.primary
                                                                else MaterialTheme.colorScheme.outlineVariant
                                                            ),
                                                            modifier = Modifier.clickable {
                                                                onToggleReaction(msg, key)
                                                            }
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = opt.icon,
                                                                    contentDescription = opt.label,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(13.dp)
                                                                )
                                                                Text(
                                                                    text = "${uids.size}",
                                                                    style = MaterialTheme.typography.labelSmall
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            // Tap bubble to reveal Reply + Reactions
                                            if (showActions) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
        replyingTo?.let { target ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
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

        // Expandable Attachment Tray
        if (showAttachTray) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Photo")
                        }
                        OutlinedButton(
                            onClick = { showTrackForm = !showTrackForm },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Album, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Track")
                        }
                        if (me?.locationSharing == true && !me.locationLabel.isNullOrBlank()) {
                            OutlinedButton(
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
                            ) {
                                Icon(Icons.Rounded.Place, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pin")
                            }
                        }
                    }

                    if (showTrackForm) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = trackTitle,
                                onValueChange = { trackTitle = it },
                                label = { Text("Track") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = trackArtist,
                                onValueChange = { trackArtist = it },
                                label = { Text("Artist") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Button(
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
                                },
                                enabled = trackTitle.isNotBlank()
                            ) {
                                Text("Send Track")
                            }
                        }
                    }
                }
            }
        }

        // Clean Composer Bar
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
                shape = RoundedCornerShape(22.dp),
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
                    tint = if (draft.isNotBlank()) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                )
            }
        }
    }
}

@Composable
private fun ChatAttachmentCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String?,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(9.dp),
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
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
