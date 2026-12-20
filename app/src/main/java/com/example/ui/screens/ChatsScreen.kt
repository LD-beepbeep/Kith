package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.RecordedVoiceClip
import com.example.data.WeatherForecast
import com.example.data.model.ChatMessage
import com.example.data.model.ChatMessageType
import com.example.data.model.ChatThread
import com.example.data.model.CircleMember
import com.example.ui.CircleSpaceData
import com.example.ui.UiState
import com.example.ui.components.Base64Photo
import com.example.ui.components.FreeStatusPill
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
import com.example.ui.components.UnifiedReactRespondSheet
import com.example.ui.components.VoiceClipPill
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.KithIcons
import com.example.ui.theme.LocalKithBottomNavPadding
import com.example.ui.theme.LocalKithExtendedColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class ThreadFilter(val label: String) {
    ALL("All"),
    DMS("DMs"),
    GROUPS("Groups")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatsScreen(
    space: CircleSpaceData,
    currentUserId: String,
    activeThreadId: String?,
    messagesState: UiState<List<ChatMessage>>,
    weatherByKey: Map<String, WeatherForecast>,
    isRecordingVoice: Boolean,
    playingClipId: String?,
    isBusy: Boolean,
    onSelectThread: (ChatThread) -> Unit,
    onCloseThread: () -> Unit,
    onStartDm: (CircleMember) -> Unit,
    onCreateGroupChat: (title: String, desc: String, iconKey: String, coverB64: String?, memberUids: List<String>) -> Unit,
    onUpdateGroup: (threadId: String, title: String, desc: String, iconKey: String, coverB64: String?, memberUids: List<String>) -> Unit,
    onDeleteGroup: (threadId: String) -> Unit,
    onPrepareCoverPhoto: (Uri, (String) -> Unit) -> Unit,
    onStartVoiceRecord: () -> Unit,
    onStopVoiceRecord: ((RecordedVoiceClip) -> Unit) -> Unit,
    onTogglePlayAudio: (String, String) -> Unit,
    onSendPhotoMessage: (ChatThread, Uri, String, ChatMessage?) -> Unit,
    onToggleMessageReaction: (ChatThread, ChatMessage, String) -> Unit,
    onTogglePinMessage: (ChatThread, String) -> Unit,
    onEditMessage: (ChatThread, String, String) -> Unit,
    onDeleteMessage: (ChatThread, String) -> Unit,
    onOpenFriendProfile: (CircleMember) -> Unit,
    onOpenPlansTab: () -> Unit,
    onOpenMapTab: () -> Unit,
    onSendMessage: (
        thread: ChatThread,
        text: String,
        messageType: ChatMessageType,
        attachmentTitle: String?,
        attachmentSubtitle: String?,
        attachmentUrl: String?,
        audioB64: String?,
        audioDurationMs: Long?,
        replyTo: ChatMessage?
    ) -> Unit
) {
    val activeThread = activeThreadId?.let { id -> space.threads.firstOrNull { it.id == id } }
    if (activeThread != null) {
        BackHandler { onCloseThread() }
        ChatRoomView(
            space = space,
            thread = activeThread,
            currentUserId = currentUserId,
            messagesState = messagesState,
            weatherByKey = weatherByKey,
            isRecordingVoice = isRecordingVoice,
            playingClipId = playingClipId,
            isBusy = isBusy,
            onBack = onCloseThread,
            onPrepareCoverPhoto = onPrepareCoverPhoto,
            onUpdateGroup = { title, desc, icon, cover, uids ->
                onUpdateGroup(activeThread.id, title, desc, icon, cover, uids)
            },
            onDeleteGroup = { onDeleteGroup(activeThread.id) },
            onStartVoiceRecord = onStartVoiceRecord,
            onStopVoiceRecord = onStopVoiceRecord,
            onTogglePlayAudio = onTogglePlayAudio,
            onSendPhotoMessage = { uri, cap, reply -> onSendPhotoMessage(activeThread, uri, cap, reply) },
            onToggleMessageReaction = { msg, key -> onToggleMessageReaction(activeThread, msg, key) },
            onTogglePinMessage = { msgId -> onTogglePinMessage(activeThread, msgId) },
            onEditMessage = { msgId, newText -> onEditMessage(activeThread, msgId, newText) },
            onDeleteMessage = { msgId -> onDeleteMessage(activeThread, msgId) },
            onOpenFriendProfile = onOpenFriendProfile,
            onOpenPlansTab = onOpenPlansTab,
            onOpenMapTab = onOpenMapTab,
            onSendMessage = { text, type, title, sub, url, audioB64, audioMs, reply ->
                onSendMessage(activeThread, text, type, title, sub, url, audioB64, audioMs, reply)
            }
        )
        return
    }

    var filter by remember { mutableStateOf(ThreadFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showNewDmSheet by remember { mutableStateOf(false) }
    var showNewGroupSheet by remember { mutableStateOf(false) }

    val otherMembers = remember(space.members, currentUserId) {
        space.members.filter { it.userId != currentUserId }
    }
    val membersById = remember(space.members) { space.members.associateBy { it.userId } }

    val filteredThreads = remember(space.threads, filter, searchQuery) {
        val byFilter = when (filter) {
            ThreadFilter.ALL -> space.threads
            ThreadFilter.DMS -> space.threads.filter { !it.isGroup() }
            ThreadFilter.GROUPS -> space.threads.filter { it.isGroup() }
        }
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) byFilter
        else byFilter.filter {
            it.title.lowercase(Locale.getDefault()).contains(q) ||
                it.lastMessageText.lowercase(Locale.getDefault()).contains(q)
        }
    }

    val bottomNavPadding = LocalKithBottomNavPadding.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp + bottomNavPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "chats_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KithSecondaryButton(
                    text = "New DM",
                    icon = Icons.Rounded.PersonAdd,
                    onClick = { showNewDmSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("new_dm_button")
                )
                KithPrimaryButton(
                    text = "New Group",
                    icon = Icons.Rounded.GroupAdd,
                    onClick = { showNewGroupSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("new_group_chat_button")
                )
            }
        }

        item(key = "chats_search") {
            KithTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "Search chats",
                leadingIcon = Icons.Rounded.Search,
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item(key = "chats_filter") {
            KithPillTabBar(
                options = listOf(
                    KithTabOption(ThreadFilter.ALL, "All"),
                    KithTabOption(ThreadFilter.DMS, "DMs"),
                    KithTabOption(ThreadFilter.GROUPS, "Groups")
                ),
                selected = filter,
                onSelect = { filter = it }
            )
        }

        if (filteredThreads.isEmpty()) {
            item(key = "empty_chats") {
                KithEmptyState(
                    icon = Icons.AutoMirrored.Rounded.Chat,
                    title = "No conversations yet",
                    subtitle = "Start a private DM or create a group space with linked plans, spots, and photos.",
                    actionLabel = "New Group",
                    onAction = { showNewGroupSheet = true }
                )
            }
        } else {
            items(
                items = filteredThreads,
                key = { it.id },
                contentType = { "chat_thread" }
            ) { thread ->
                val isDm = !thread.isGroup()
                val peer = if (isDm) {
                    val peerId = thread.memberUids.firstOrNull { it != currentUserId }
                    membersById[peerId]
                } else null
                val title = if (isDm && peer != null) peer.displayName else thread.title
                val linkedCount = remember(space, thread.id) {
                    space.events.count { it.threadId == thread.id } +
                        space.places.count { it.threadId == thread.id } +
                        space.polls.count { it.threadId == thread.id } +
                        space.bucketList.count { it.threadId == thread.id }
                }

                KithSurfaceCard(
                    onClick = { onSelectThread(thread) },
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FriendAvatarBubble(
                            iconKey = peer?.avatarEmoji ?: thread.emoji,
                            photoB64 = peer?.avatarPhotoB64 ?: thread.coverPhotoB64,
                            size = 48.dp,
                            isFreeNow = peer?.isFreeNow() == true,
                            containerColor = if (thread.isGroup()) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.primaryContainer,
                            contentTint = if (thread.isGroup()) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = formatRelativeTime(thread.lastMessageAt ?: thread.updatedAt ?: thread.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = thread.lastMessageText.ifBlank {
                                    thread.description.ifBlank { "Tap to start chatting" }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (peer?.isFreeNow() == true || linkedCount > 0) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (peer?.isFreeNow() == true) {
                                        FreeStatusPill(label = "Free now")
                                    }
                                    if (linkedCount > 0) {
                                        val extColors = LocalKithExtendedColors.current
                                        Surface(
                                            shape = CircleShape,
                                            color = extColors.sageBg
                                        ) {
                                            Text(
                                                text = "$linkedCount linked",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = extColors.sageInk,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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

    if (showNewDmSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNewDmSheet = false },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Start a direct message", style = MaterialTheme.typography.titleLarge)
                if (otherMembers.isEmpty()) {
                    Text(
                        "Invite friends from Settings to start private chats.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    otherMembers.forEach { friend ->
                        KithSurfaceCard(
                            onClick = {
                                showNewDmSheet = false
                                onStartDm(friend)
                            },
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                FriendAvatarBubble(
                                    iconKey = friend.avatarEmoji,
                                    photoB64 = friend.avatarPhotoB64,
                                    size = 42.dp,
                                    isFreeNow = friend.isFreeNow()
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(friend.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (friend.isFreeNow()) friend.freeStatusNote.orEmpty().ifBlank { "Free right now" }
                                        else "@${friend.handle}",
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
    }

    if (showNewGroupSheet) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var iconKey by remember { mutableStateOf("hangout") }
        var coverB64 by remember { mutableStateOf<String?>(null) }
        var selectedUids by remember { mutableStateOf(otherMembers.map { it.userId }.toSet()) }

        val coverPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri -> if (uri != null) onPrepareCoverPhoto(uri) { b64 -> coverB64 = b64 } }

        ModalBottomSheet(
            onDismissRequest = { showNewGroupSheet = false },
            containerColor = MaterialTheme.colorScheme.background,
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
                Text("New group space", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Keep plans, saved spots, polls, and photos together inside one chat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                KithTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Group name",
                    placeholder = "Weekend trip, Supper crew",
                    modifier = Modifier.fillMaxWidth()
                )
                KithTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = "Description (optional)",
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(KithIcons.groupOptions, key = { it.key }) { opt ->
                        KithTonalPill(
                            text = opt.label,
                            selected = iconKey == opt.key,
                            icon = opt.icon,
                            onClick = { iconKey = opt.key }
                        )
                    }
                }
                KithSecondaryButton(
                    text = if (coverB64 == null) "Add cover photo" else "Change cover photo",
                    icon = Icons.Rounded.AddPhotoAlternate,
                    onClick = {
                        coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (otherMembers.isNotEmpty()) {
                    Text("Friends", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        otherMembers.forEach { friend ->
                            val selected = friend.userId in selectedUids
                            KithTonalPill(
                                text = friend.displayName,
                                selected = selected,
                                onClick = {
                                    selectedUids = if (selected) selectedUids - friend.userId else selectedUids + friend.userId
                                }
                            )
                        }
                    }
                }
                KithPrimaryButton(
                    text = "Create group",
                    isLoading = isBusy,
                    enabled = title.isNotBlank() && !isBusy,
                    onClick = {
                        onCreateGroupChat(
                            title.trim(),
                            desc.trim(),
                            iconKey,
                            coverB64,
                            (selectedUids + currentUserId).toList()
                        )
                        showNewGroupSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ChatRoomView(
    space: CircleSpaceData,
    thread: ChatThread,
    currentUserId: String,
    messagesState: UiState<List<ChatMessage>>,
    weatherByKey: Map<String, WeatherForecast>,
    isRecordingVoice: Boolean,
    playingClipId: String?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onPrepareCoverPhoto: (Uri, (String) -> Unit) -> Unit,
    onUpdateGroup: (String, String, String, String?, List<String>) -> Unit,
    onDeleteGroup: () -> Unit,
    onStartVoiceRecord: () -> Unit,
    onStopVoiceRecord: ((RecordedVoiceClip) -> Unit) -> Unit,
    onTogglePlayAudio: (String, String) -> Unit,
    onSendPhotoMessage: (Uri, String, ChatMessage?) -> Unit,
    onToggleMessageReaction: (ChatMessage, String) -> Unit,
    onTogglePinMessage: (String) -> Unit,
    onEditMessage: (String, String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onOpenFriendProfile: (CircleMember) -> Unit,
    onOpenPlansTab: () -> Unit,
    onOpenMapTab: () -> Unit,
    onSendMessage: (
        text: String,
        messageType: ChatMessageType,
        attachmentTitle: String?,
        attachmentSubtitle: String?,
        attachmentUrl: String?,
        audioB64: String?,
        audioDurationMs: Long?,
        replyTo: ChatMessage?
    ) -> Unit
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val membersById = remember(space.members) { space.members.associateBy { it.userId } }
    val isDm = !thread.isGroup()
    val peer = if (isDm) {
        val pid = thread.memberUids.firstOrNull { it != currentUserId }
        membersById[pid]
    } else null
    val headerTitle = if (isDm && peer != null) peer.displayName else thread.title

    var messageText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedMenuMsg by remember { mutableStateOf<ChatMessage?>(null) }
    var editingMsg by remember { mutableStateOf<ChatMessage?>(null) }
    var showSearch by remember { mutableStateOf(false) }
    var inChatQuery by remember { mutableStateOf("") }
    var showSpaceDrawer by remember { mutableStateOf(false) }
    var showSharePicker by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSendPhotoMessage(uri, messageText.trim(), replyTarget)
            messageText = ""
            replyTarget = null
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) onStartVoiceRecord() }

    val allMessages = (messagesState as? UiState.Success)?.data.orEmpty()
    val visibleMessages = remember(allMessages, inChatQuery) {
        val q = inChatQuery.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) allMessages
        else allMessages.filter {
            it.text.lowercase(Locale.getDefault()).contains(q) ||
                it.senderName.lowercase(Locale.getDefault()).contains(q)
        }
    }
    val pinnedMessage = remember(allMessages, thread.pinnedMessageIds) {
        thread.pinnedMessageIds.lastOrNull()?.let { pid -> allMessages.firstOrNull { it.id == pid } }
    }

    LaunchedEffect(visibleMessages.size) {
        if (visibleMessages.isNotEmpty() && inChatQuery.isBlank()) {
            listState.animateScrollToItem(visibleMessages.lastIndex)
        }
    }

    // Full-screen keyboard-safe layout: statusBarsPadding at top, imePadding + navigationBarsPadding at bottom
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 0.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to chats")
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                if (isDm && peer != null) onOpenFriendProfile(peer)
                                else showSpaceDrawer = true
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FriendAvatarBubble(
                            iconKey = peer?.avatarEmoji ?: thread.emoji,
                            photoB64 = peer?.avatarPhotoB64 ?: thread.coverPhotoB64,
                            size = 38.dp,
                            isFreeNow = peer?.isFreeNow() == true
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isDm) {
                                    if (peer?.isFreeNow() == true) "Free right now" else "Direct message"
                                } else {
                                    "${thread.memberUids.size} members · Tap for linked space"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = { showSearch = !showSearch }) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search in chat")
                    }
                    if (!isDm) {
                        IconButton(onClick = { showSpaceDrawer = true }) {
                            Icon(Icons.Rounded.Dashboard, contentDescription = "Open linked space")
                        }
                    }
                }

                AnimatedVisibility(visible = showSearch) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        KithTextField(
                            value = inChatQuery,
                            onValueChange = { inChatQuery = it },
                            label = "Find in conversation",
                            leadingIcon = Icons.Rounded.Search,
                            trailingIcon = {
                                if (inChatQuery.isNotEmpty()) {
                                    IconButton(onClick = { inChatQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (pinnedMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${pinnedMessage.senderName}: ${pinnedMessage.text}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        // Messages list
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
        ) {
            when (messagesState) {
                is UiState.Loading -> KithLoadingState("Loading messages...")
                is UiState.Error -> Box(Modifier.padding(16.dp)) { KithErrorBanner(messagesState.message) }
                is UiState.Success -> {
                    if (visibleMessages.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (inChatQuery.isNotBlank()) "No matching messages." else "Say hello to start this chat.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            visibleMessages.forEachIndexed { idx, msg ->
                                val msgDay = formatDayDivider(msg.createdAt?.toDate()?.time ?: 0L)
                                val prevDay = if (idx > 0) formatDayDivider(visibleMessages[idx - 1].createdAt?.toDate()?.time ?: 0L) else null
                                if (msgDay != prevDay && msgDay.isNotBlank()) {
                                    item(key = "day_${msg.id}") {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                                            ) {
                                                Text(
                                                    text = msgDay,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                item(key = msg.id) {
                                    val isMine = msg.senderId == currentUserId
                                    MessageBubbleRow(
                                        message = msg,
                                        isMine = isMine,
                                        currentUserId = currentUserId,
                                        playingClipId = playingClipId,
                                        onTogglePlayAudio = onTogglePlayAudio,
                                        onLongPressOrTap = { selectedMenuMsg = msg },
                                        onTapSender = {
                                            membersById[msg.senderId]?.let(onOpenFriendProfile)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Reply banner
        AnimatedVisibility(visible = replyTarget != null) {
            replyTarget?.let { rt ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Reply,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Replying to ${rt.senderName}: ${rt.text}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { replyTarget = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel reply", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Bottom composer bar (spacious 3-slot layout: [+] | pill input | morphing Mic/Stop/Send)
        val haptics = LocalHapticFeedback.current
        val composerAction = when {
            isRecordingVoice -> "stop"
            messageText.isNotBlank() -> "send"
            else -> "mic"
        }
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 0.dp
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { showSharePicker = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_attach_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Attach photo, plan, poll, or spot",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        placeholder = {
                            Text(
                                text = if (isRecordingVoice) "Recording voice note..." else "Message...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        enabled = !isRecordingVoice,
                        shape = RoundedCornerShape(24.dp),
                        singleLine = false,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            disabledContainerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                            disabledBorderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input")
                    )

                    AnimatedContent(
                        targetState = composerAction,
                        transitionSpec = {
                            (fadeIn(tween(140)) + scaleIn(tween(140), initialScale = 0.85f)) togetherWith
                                (fadeOut(tween(110)) + scaleOut(tween(110), targetScale = 0.85f))
                        },
                        label = "chat_composer_action"
                    ) { action ->
                        val bgColor = when (action) {
                            "stop" -> MaterialTheme.colorScheme.error
                            "send" -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                        val fgColor = when (action) {
                            "stop" -> MaterialTheme.colorScheme.onError
                            "send" -> MaterialTheme.colorScheme.onPrimary
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        val icon = when (action) {
                            "stop" -> Icons.Rounded.Stop
                            "send" -> Icons.AutoMirrored.Rounded.Send
                            else -> Icons.Rounded.Mic
                        }
                        val desc = when (action) {
                            "stop" -> "Stop recording"
                            "send" -> "Send message"
                            else -> "Record voice note"
                        }
                        val tag = if (action == "send") "chat_send_button" else "chat_voice_button"
                        Surface(
                            onClick = {
                                when (action) {
                                    "send" -> {
                                        if (messageText.isNotBlank()) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSendMessage(messageText.trim(), ChatMessageType.TEXT, null, null, null, null, null, replyTarget)
                                            messageText = ""
                                            replyTarget = null
                                        }
                                    }
                                    "stop" -> {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onStopVoiceRecord { clip ->
                                            onSendMessage("Voice note", ChatMessageType.VOICE, null, null, null, clip.base64, clip.durationMs, replyTarget)
                                            replyTarget = null
                                        }
                                    }
                                    else -> {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val granted = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) onStartVoiceRecord()
                                        else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            shape = CircleShape,
                            color = bgColor,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag(tag)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = desc,
                                    tint = fgColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedMenuMsg?.let { msg ->
        val isMine = msg.senderId == currentUserId
        val isAdmin = space.circle.isAdmin(currentUserId)
        val isPinned = msg.id in thread.pinnedMessageIds
        val activeKeys = KithIcons.reactionOptions.filter { opt ->
            msg.reactionsByKey()[opt.key]?.contains(currentUserId) == true
        }.map { it.key }.toSet()
        UnifiedReactRespondSheet(
            title = "Message from ${msg.senderName}",
            activeReactions = activeKeys,
            onToggleReaction = { key -> onToggleMessageReaction(msg, key) },
            onReply = { replyTarget = msg },
            pinLabel = if (isPinned) "Unpin message" else "Pin message",
            onPin = { onTogglePinMessage(msg.id) },
            onEdit = if (isMine && msg.typeEnum() == ChatMessageType.TEXT) { { editingMsg = msg } } else null,
            onDelete = if (isMine || isAdmin) { { onDeleteMessage(msg.id) } } else null,
            onDismiss = { selectedMenuMsg = null }
        )
    }

    editingMsg?.let { msg ->
        var text by remember(msg.id) { mutableStateOf(msg.text) }
        AlertDialog(
            onDismissRequest = { editingMsg = null },
            title = { Text("Edit message") },
            text = {
                KithTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = "Message",
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (text.isNotBlank()) onEditMessage(msg.id, text.trim())
                        editingMsg = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingMsg = null }) { Text("Cancel") }
            }
        )
    }

    if (showSharePicker) {
        ModalBottomSheet(
            onDismissRequest = { showSharePicker = false },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Share to chat", style = MaterialTheme.typography.titleLarge)
                KithSurfaceCard(
                    onClick = {
                        showSharePicker = false
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Column {
                            Text("Send photo", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text("Pick from your gallery", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                        }
                    }
                }
                space.events.take(3).forEach { ev ->
                    KithSurfaceCard(
                        onClick = {
                            onSendMessage("Plan: ${ev.title}", ChatMessageType.EVENT, ev.title, ev.locationName, null, null, null, null)
                            showSharePicker = false
                        },
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(ev.title, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
                space.polls.take(3).forEach { p ->
                    KithSurfaceCard(
                        onClick = {
                            onSendMessage("Vote: ${p.question}", ChatMessageType.POLL, p.question, "${p.totalUniqueVoters()} voted", null, null, null, null)
                            showSharePicker = false
                        },
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Poll, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(p.question, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
                space.places.take(3).forEach { pl ->
                    KithSurfaceCard(
                        onClick = {
                            onSendMessage("Spot: ${pl.title}", ChatMessageType.PLACE, pl.title, pl.addressLabel, null, null, null, null)
                            showSharePicker = false
                        },
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.Place, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text(pl.title, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
    }

    if (showSpaceDrawer) {
        GroupSpaceDrawerSheet(
            space = space,
            thread = thread,
            messages = allMessages,
            weatherByKey = weatherByKey,
            currentUserId = currentUserId,
            isAdmin = space.circle.isAdmin(currentUserId),
            isBusy = isBusy,
            onPrepareCoverPhoto = onPrepareCoverPhoto,
            onUpdateGroup = onUpdateGroup,
            onDeleteGroup = onDeleteGroup,
            onOpenFriendProfile = onOpenFriendProfile,
            onOpenPlansTab = onOpenPlansTab,
            onOpenMapTab = onOpenMapTab,
            onDismiss = { showSpaceDrawer = false }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun MessageBubbleRow(
    message: ChatMessage,
    isMine: Boolean,
    currentUserId: String,
    playingClipId: String?,
    onTogglePlayAudio: (String, String) -> Unit,
    onLongPressOrTap: () -> Unit,
    onTapSender: () -> Unit
) {
    val bubbleColor = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest
    val textColor = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val reactionsMap = remember(message.reactionEntries) { message.reactionsByKey() }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        if (!isMine) {
            Text(
                text = message.senderName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = 6.dp, bottom = 2.dp)
                    .clickable(onClick = onTapSender)
            )
        }
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isMine) 20.dp else 6.dp,
                bottomEnd = if (isMine) 6.dp else 20.dp
            ),
            color = bubbleColor,
            border = if (isMine) null else BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .widthIn(max = 285.dp)
                .combinedClickable(
                    onClick = onLongPressOrTap,
                    onLongClick = onLongPressOrTap
                )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!message.replyToSnippet.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isMine) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)) {
                            Text(
                                text = message.replyToSenderName.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMine) Color(0xFFF7E3BE) else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = message.replyToSnippet,
                                style = MaterialTheme.typography.bodySmall,
                                color = textColor.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (!message.attachmentTitle.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isMine) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Column(modifier = Modifier.padding(9.dp)) {
                            Text(
                                text = message.attachmentTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = textColor
                            )
                            if (!message.attachmentSubtitle.isNullOrBlank()) {
                                Text(
                                    text = message.attachmentSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textColor.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                }

                if (!message.mediaPreviewB64.isNullOrBlank()) {
                    Base64Photo(
                        base64 = message.mediaPreviewB64,
                        contentDescription = "Shared photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }

                if (!message.audioB64.isNullOrBlank()) {
                    VoiceClipPill(
                        clipId = "m_${message.id}",
                        audioB64 = message.audioB64,
                        durationMs = message.audioDurationMs ?: 0L,
                        isPlaying = playingClipId == "m_${message.id}",
                        onTogglePlay = onTogglePlayAudio
                    )
                }

                if (message.text.isNotBlank() && message.typeEnum() != ChatMessageType.VOICE) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = textColor
                    )
                }

                val stamp = message.createdAt?.toDate()?.let {
                    SimpleDateFormat("h:mm a", Locale.getDefault()).format(it)
                }.orEmpty()
                Text(
                    text = if (message.edited) "$stamp · edited" else stamp,
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor.copy(alpha = 0.62f)
                )
            }
        }

        if (reactionsMap.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(top = 3.dp, start = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                KithIcons.reactionOptions.filter { reactionsMap[it.key]?.isNotEmpty() == true }.forEach { opt ->
                    val uids = reactionsMap[opt.key].orEmpty()
                    KithTonalPill(
                        text = "${uids.size}",
                        selected = currentUserId in uids,
                        icon = opt.icon,
                        onClick = { onLongPressOrTap() }
                    )
                }
            }
        }
    }
}

private fun formatDayDivider(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    val nowCal = Calendar.getInstance()
    val msgCal = Calendar.getInstance().apply { timeInMillis = epochMs }
    return when {
        nowCal.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
            nowCal.get(Calendar.DAY_OF_YEAR) == msgCal.get(Calendar.DAY_OF_YEAR) -> "Today"
        nowCal.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
            nowCal.get(Calendar.DAY_OF_YEAR) - msgCal.get(Calendar.DAY_OF_YEAR) == 1 -> "Yesterday"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(epochMs))
    }
}
