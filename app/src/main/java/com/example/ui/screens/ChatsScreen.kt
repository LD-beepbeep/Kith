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
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.MusicTrack
import com.example.data.RecordedVoiceClip
import com.example.data.VoicePlaybackState
import com.example.data.WeatherForecast
import com.example.data.model.ChatMessage
import com.example.data.model.ChatMessageType
import com.example.data.model.ChatThread
import com.example.data.model.CircleMember
import com.example.ui.components.CropAspectPreset
import com.example.ui.components.PhotoCropDialog
import com.example.ui.CircleSpaceData
import com.example.ui.UiState
import com.example.ui.components.Base64Photo
import com.example.ui.components.DeezerMusicSearchPicker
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
import com.example.ui.components.SpotifyTrackCard
import com.example.ui.components.UnifiedReactRespondSheet
import com.example.ui.components.WhatsAppVoiceBubble
import com.example.ui.components.formatDurationMs
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.KithIcons
import com.example.ui.theme.LocalKithBottomNavPadding
import com.example.ui.theme.LocalKithExtendedColors
import com.example.ui.theme.LocalKithReducedMotion
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class ThreadFilter(val label: String) {
    ALL("All"),
    DMS("DMs"),
    GROUPS("Groups")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ChatsScreen(
    space: CircleSpaceData,
    currentUserId: String,
    activeThreadId: String?,
    messagesState: UiState<List<ChatMessage>>,
    weatherByKey: Map<String, WeatherForecast>,
    isRecordingVoice: Boolean,
    playingClipId: String?,
    voiceElapsedMs: Long = 0L,
    voiceAmplitudes: List<Float> = emptyList(),
    voicePlaybackState: VoicePlaybackState = VoicePlaybackState(),
    isBusy: Boolean,
    lockedThreadIds: Set<String> = emptySet(),
    onToggleThreadLock: (ChatThread) -> Unit = {},
    onSelectThread: (ChatThread) -> Unit,
    onCloseThread: () -> Unit,
    onStartDm: (CircleMember) -> Unit,
    onCreateGroupChat: (title: String, desc: String, iconKey: String, coverB64: String?, memberUids: List<String>, includeAllMembers: Boolean) -> Unit,
    onUpdateGroup: (threadId: String, title: String, desc: String, iconKey: String, coverB64: String?, memberUids: List<String>, includeAllMembers: Boolean) -> Unit,
    onDeleteGroup: (threadId: String) -> Unit,
    onPrepareCoverPhoto: (Uri, (String) -> Unit) -> Unit,
    onStartVoiceRecord: () -> Unit,
    onStopVoiceRecord: ((RecordedVoiceClip) -> Unit) -> Unit,
    onCancelVoiceRecord: () -> Unit = {},
    onTogglePlayAudio: (String, String) -> Unit,
    onSeekAudio: (String, String, Float) -> Unit = { _, _, _ -> },
    onCycleAudioSpeed: () -> Unit = {},
    onSendPhotoMessage: (ChatThread, Uri, String, ChatMessage?) -> Unit,
    onSendFileMessage: (ChatThread, Uri, ChatMessage?) -> Unit = { _, _, _ -> },
    onMarkThreadRead: (ChatThread, Long) -> Unit = { _, _ -> },
    onSetThreadTyping: (ChatThread, Boolean) -> Unit = { _, _ -> },
    showReadReceipts: Boolean = true,
    showTypingIndicator: Boolean = true,
    onToggleMessageReaction: (ChatThread, ChatMessage, String) -> Unit,
    onTogglePinMessage: (ChatThread, String) -> Unit,
    onEditMessage: (ChatThread, String, String) -> Unit,
    onDeleteMessage: (ChatThread, String) -> Unit,
    onOpenFriendProfile: (CircleMember) -> Unit,
    onOpenPlansTab: () -> Unit,
    onOpenMapTab: () -> Unit,
    onCreatePollInThread: (thread: ChatThread, question: String, options: List<String>, allowMultiple: Boolean) -> Unit = { _, _, _, _ -> },
    onCreateEventFromMessage: (thread: ChatThread, message: ChatMessage) -> Unit = { _, _ -> },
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
            voiceElapsedMs = voiceElapsedMs,
            voiceAmplitudes = voiceAmplitudes,
            voicePlaybackState = voicePlaybackState,
            isBusy = isBusy,
            isLocked = activeThread.id in lockedThreadIds,
            onToggleLock = { onToggleThreadLock(activeThread) },
            onBack = onCloseThread,
            onPrepareCoverPhoto = onPrepareCoverPhoto,
            onUpdateGroup = { title, desc, icon, cover, uids, includeAll ->
                onUpdateGroup(activeThread.id, title, desc, icon, cover, uids, includeAll)
            },
            onDeleteGroup = { onDeleteGroup(activeThread.id) },
            onStartVoiceRecord = onStartVoiceRecord,
            onStopVoiceRecord = onStopVoiceRecord,
            onCancelVoiceRecord = onCancelVoiceRecord,
            onTogglePlayAudio = onTogglePlayAudio,
            onSeekAudio = onSeekAudio,
            onCycleAudioSpeed = onCycleAudioSpeed,
            onSendPhotoMessage = { uri, cap, reply -> onSendPhotoMessage(activeThread, uri, cap, reply) },
            onSendFileMessage = { uri, reply -> onSendFileMessage(activeThread, uri, reply) },
            onMarkThreadRead = { ts -> onMarkThreadRead(activeThread, ts) },
            onSetThreadTyping = { isTyping -> onSetThreadTyping(activeThread, isTyping) },
            showReadReceipts = showReadReceipts,
            showTypingIndicator = showTypingIndicator,
            onToggleMessageReaction = { msg, key -> onToggleMessageReaction(activeThread, msg, key) },
            onTogglePinMessage = { msgId -> onTogglePinMessage(activeThread, msgId) },
            onEditMessage = { msgId, newText -> onEditMessage(activeThread, msgId, newText) },
            onDeleteMessage = { msgId -> onDeleteMessage(activeThread, msgId) },
            onOpenFriendProfile = onOpenFriendProfile,
            onOpenPlansTab = onOpenPlansTab,
            onOpenMapTab = onOpenMapTab,
            onCreatePollInThread = { q, opts, multi -> onCreatePollInThread(activeThread, q, opts, multi) },
            onCreateEventFromMessage = { msg -> onCreateEventFromMessage(activeThread, msg) },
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
    var longPressedGroup by remember { mutableStateOf<ChatThread?>(null) }
    var longPressedDm by remember { mutableStateOf<ChatThread?>(null) }
    var managingGroup by remember { mutableStateOf<Pair<ChatThread, Boolean>?>(null) }
    val haptics = LocalHapticFeedback.current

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

                val isThreadLocked = thread.id in lockedThreadIds
                val lastMsgMs = (thread.lastMessageAt ?: thread.updatedAt)?.toDate()?.time ?: 0L
                val myReadMs = thread.readTimestampByUid()[currentUserId] ?: 0L
                val myName = space.currentMember?.displayName.orEmpty()
                val isUnread = lastMsgMs > 0L &&
                    lastMsgMs > myReadMs &&
                    thread.lastMessageText.isNotBlank() &&
                    !thread.lastMessageText.equals("Group space created", ignoreCase = true) &&
                    (myName.isBlank() || !thread.lastSenderName.equals(myName, ignoreCase = true))

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(
                        if (isUnread) 1.2.dp else 0.8.dp,
                        if (isUnread) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .clip(MaterialTheme.shapes.large)
                        .combinedClickable(
                            onClick = { onSelectThread(thread) },
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (thread.isGroup()) longPressedGroup = thread
                                else longPressedDm = thread
                            }
                        )
                        .testTag("chat_thread_row_${thread.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isUnread) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isThreadLocked) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Locked chat",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .size(14.dp)
                                                .testTag("chat_thread_locked_badge_${thread.id}")
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = formatRelativeTime(thread.lastMessageAt ?: thread.updatedAt ?: thread.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isUnread) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                    if (isUnread) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                                .testTag("unread_chat_dot_${thread.id}")
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (isThreadLocked) {
                                    "Locked chat"
                                } else {
                                    thread.lastMessageText.ifBlank {
                                        thread.description.ifBlank { "Tap to start chatting" }
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isThreadLocked) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("chat_thread_preview_${thread.id}")
                            )
                            if (peer?.isFreeNow() == true || linkedCount > 0 || thread.includeAllMembers) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (peer?.isFreeNow() == true) {
                                        FreeStatusPill(label = "Free now")
                                    }
                                    if (thread.includeAllMembers) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "Everyone",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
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
                                                maxLines = 1,
                                                softWrap = false,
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
        var includeAllMembers by remember(space.circle.id, space.circle.shareExistingInfoWithNewMembers) {
            mutableStateOf(space.circle.shareExistingInfoWithNewMembers)
        }
        var selectedUids by remember { mutableStateOf(otherMembers.map { it.userId }.toSet()) }
        var pendingGroupCropUri by remember { mutableStateOf<Uri?>(null) }

        val coverPicker = rememberLauncherForActivityResult(
            ActivityResultContracts.PickVisualMedia()
        ) { uri -> if (uri != null) pendingGroupCropUri = uri }

        pendingGroupCropUri?.let { uriToCrop ->
            PhotoCropDialog(
                sourceUri = uriToCrop,
                title = "Crop group picture",
                isCircularMask = false,
                allowAspectChange = true,
                initialAspect = CropAspectPreset.WIDE,
                availableAspects = listOf(CropAspectPreset.WIDE, CropAspectPreset.LANDSCAPE, CropAspectPreset.SQUARE),
                maxOutputDim = 720,
                onDismiss = { pendingGroupCropUri = null },
                onCropped = { result ->
                    pendingGroupCropUri = null
                    coverB64 = result.jpegBase64
                }
            )
        }

        ModalBottomSheet(
            onDismissRequest = { showNewGroupSheet = false },
            containerColor = MaterialTheme.colorScheme.background,
            sheetState = com.example.ui.components.rememberKithLockedSheetState(),
            dragHandle = { com.example.ui.components.KithSheetDragHandle(onDismiss = { showNewGroupSheet = false }) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("New group", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "A shared space for chat, plans, spots & polls",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Visual cover + emblem preview banner
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .clickable {
                                    coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f)
                                        )
                                    )
                                )
                        ) {
                            val currentCover = coverB64
                            if (!currentCover.isNullOrBlank()) {
                                Base64Photo(
                                    base64 = currentCover,
                                    contentDescription = "Group cover preview",
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.2f))
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (coverB64 == null) "Add cover" else "Change cover",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(1.5.dp, Color.White),
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = KithIcons.resolveIcon(iconKey),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = title.ifBlank { "Untitled group" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (!coverB64.isNullOrBlank()) Color.White else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (includeAllMembers) "Everyone in ${space.circle.name}"
                                        else "${selectedUids.size + 1} member${if (selectedUids.size == 0) "" else "s"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (!coverB64.isNullOrBlank()) Color.White.copy(alpha = 0.88f)
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Grouped Details Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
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
                            placeholder = "What is this group for?",
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Style",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KithIcons.groupOptions.forEach { opt ->
                                KithTonalPill(
                                    text = opt.label,
                                    selected = iconKey == opt.key,
                                    icon = opt.icon,
                                    onClick = { iconKey = opt.key }
                                )
                            }
                        }
                    }
                }

                // Grouped Members Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Include all circle members", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Auto-adds newcomers and shares linked plans",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            androidx.compose.material3.Switch(
                                checked = includeAllMembers,
                                onCheckedChange = { checked ->
                                    includeAllMembers = checked
                                    if (checked) selectedUids = otherMembers.map { it.userId }.toSet()
                                }
                            )
                        }
                        if (otherMembers.isNotEmpty() && !includeAllMembers) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Pick members (${selectedUids.size + 1})",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                TextButton(
                                    onClick = {
                                        selectedUids = if (selectedUids.size == otherMembers.size) emptySet()
                                        else otherMembers.map { it.userId }.toSet()
                                    }
                                ) {
                                    Text(if (selectedUids.size == otherMembers.size) "Clear all" else "Select all")
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                otherMembers.forEach { friend ->
                                    val selected = friend.userId in selectedUids
                                    Surface(
                                        onClick = {
                                            selectedUids = if (selected) selectedUids - friend.userId else selectedUids + friend.userId
                                        },
                                        shape = CircleShape,
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(
                                            if (selected) 1.dp else 0.7.dp,
                                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                            else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            FriendAvatarBubble(
                                                iconKey = friend.avatarEmoji,
                                                photoB64 = friend.avatarPhotoB64,
                                                size = 24.dp,
                                                isFreeNow = friend.isFreeNow()
                                            )
                                            Text(
                                                text = friend.displayName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                KithPrimaryButton(
                    text = "Create group",
                    isLoading = isBusy,
                    enabled = title.isNotBlank() && !isBusy,
                    onClick = {
                        val finalUids = if (includeAllMembers) {
                            (otherMembers.map { it.userId } + currentUserId).distinct()
                        } else {
                            (selectedUids + currentUserId).toList()
                        }
                        onCreateGroupChat(
                            title.trim(),
                            desc.trim(),
                            iconKey,
                            coverB64,
                            finalUids,
                            includeAllMembers
                        )
                        showNewGroupSheet = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    longPressedGroup?.let { group ->
        val canDelete = group.creatorId == currentUserId || space.circle.isAdmin(currentUserId)
        GroupQuickActionsSheet(
            thread = group,
            canDelete = canDelete,
            isLocked = group.id in lockedThreadIds,
            onToggleLock = { onToggleThreadLock(group) },
            onOpenGroupSettings = { managingGroup = group to true },
            onOpenLinkedSpace = { managingGroup = group to false },
            onDeleteGroup = { onDeleteGroup(group.id) },
            onDismiss = { longPressedGroup = null }
        )
    }

    longPressedDm?.let { dm ->
        val isDmLocked = dm.id in lockedThreadIds
        val peerId = dm.memberUids.firstOrNull { it != currentUserId }
        val peerName = peerId?.let { membersById[it]?.displayName } ?: dm.title
        AlertDialog(
            onDismissRequest = { longPressedDm = null },
            icon = {
                Icon(
                    imageVector = if (isDmLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    contentDescription = null
                )
            },
            title = { Text(if (isDmLocked) "Unlock chat?" else "Lock chat?") },
            text = {
                Text(
                    if (isDmLocked) "Remove biometric lock from your chat with $peerName."
                    else "Require fingerprint, face unlock, or screen lock to open your chat with $peerName and hide its message preview."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        longPressedDm = null
                        onToggleThreadLock(dm)
                    }
                ) {
                    Text(if (isDmLocked) "Unlock" else "Lock chat")
                }
            },
            dismissButton = {
                TextButton(onClick = { longPressedDm = null }) { Text("Cancel") }
            }
        )
    }

    managingGroup?.let { (group, openToSettings) ->
        GroupSpaceDrawerSheet(
            space = space,
            thread = group,
            messages = emptyList(),
            weatherByKey = weatherByKey,
            currentUserId = currentUserId,
            isAdmin = space.circle.isAdmin(currentUserId),
            isBusy = isBusy,
            openToSettings = openToSettings,
            onPrepareCoverPhoto = onPrepareCoverPhoto,
            onUpdateGroup = { title, desc, icon, cover, uids, includeAll ->
                onUpdateGroup(group.id, title, desc, icon, cover, uids, includeAll)
            },
            onDeleteGroup = { onDeleteGroup(group.id) },
            onOpenFriendProfile = onOpenFriendProfile,
            onOpenPlansTab = onOpenPlansTab,
            onOpenMapTab = onOpenMapTab,
            onDismiss = { managingGroup = null }
        )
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
    voiceElapsedMs: Long,
    voiceAmplitudes: List<Float>,
    voicePlaybackState: VoicePlaybackState,
    isBusy: Boolean,
    isLocked: Boolean = false,
    onToggleLock: () -> Unit = {},
    onBack: () -> Unit,
    onPrepareCoverPhoto: (Uri, (String) -> Unit) -> Unit,
    onUpdateGroup: (String, String, String, String?, List<String>, Boolean) -> Unit,
    onDeleteGroup: () -> Unit,
    onStartVoiceRecord: () -> Unit,
    onStopVoiceRecord: ((RecordedVoiceClip) -> Unit) -> Unit,
    onCancelVoiceRecord: () -> Unit,
    onTogglePlayAudio: (String, String) -> Unit,
    onSeekAudio: (String, String, Float) -> Unit,
    onCycleAudioSpeed: () -> Unit,
    onSendPhotoMessage: (Uri, String, ChatMessage?) -> Unit,
    onSendFileMessage: (Uri, ChatMessage?) -> Unit,
    onMarkThreadRead: (Long) -> Unit,
    onSetThreadTyping: (Boolean) -> Unit,
    showReadReceipts: Boolean,
    showTypingIndicator: Boolean,
    onToggleMessageReaction: (ChatMessage, String) -> Unit,
    onTogglePinMessage: (String) -> Unit,
    onEditMessage: (String, String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onOpenFriendProfile: (CircleMember) -> Unit,
    onOpenPlansTab: () -> Unit,
    onOpenMapTab: () -> Unit,
    onCreatePollInThread: (question: String, options: List<String>, allowMultiple: Boolean) -> Unit,
    onCreateEventFromMessage: (ChatMessage) -> Unit,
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
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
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
    var infoMsg by remember { mutableStateOf<ChatMessage?>(null) }
    var editingMsg by remember { mutableStateOf<ChatMessage?>(null) }
    var showSearch by remember { mutableStateOf(false) }
    var inChatQuery by remember { mutableStateOf("") }
    var showPinnedArchive by remember { mutableStateOf(false) }
    var showSharedMediaSheet by remember { mutableStateOf(false) }
    var showCreatePollDialog by remember { mutableStateOf(false) }
    var showSpaceDrawer by remember { mutableStateOf(false) }
    var showSharePicker by remember { mutableStateOf(false) }
    var showMusicPicker by remember { mutableStateOf(false) }
    var typingClockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var lastTypingSentMs by remember { mutableLongStateOf(0L) }

    // Floating reaction bursts & double-tap quick emoji picker state
    var quickReactMsg by remember { mutableStateOf<ChatMessage?>(null) }
    var quickReactAnchorY by remember { mutableFloatStateOf(0f) }
    var quickReactOriginX by remember { mutableFloatStateOf(0f) }
    var quickReactOriginY by remember { mutableFloatStateOf(0f) }
    var chatBoxLeftInRoot by remember { mutableFloatStateOf(0f) }
    var chatBoxTopInRoot by remember { mutableFloatStateOf(0f) }
    var chatBoxWidthPx by remember { mutableIntStateOf(0) }
    var chatBoxHeightPx by remember { mutableIntStateOf(0) }
    var nextBurstId by remember { mutableLongStateOf(1L) }
    var reactionBursts by remember { mutableStateOf<List<FloatingReactionBurst>>(emptyList()) }

    fun triggerReactionWithBurst(msg: ChatMessage, key: String, rootX: Float?, rootY: Float?) {
        val canonicalKey = KithIcons.normalizeReactionKey(key)
        val alreadyActive = msg.reactionEntries.any { entry ->
            val sep = entry.indexOf('|')
            sep > 0 && sep < entry.lastIndex &&
                KithIcons.normalizeReactionKey(entry.substring(0, sep)) == canonicalKey &&
                entry.substring(sep + 1) == currentUserId
        }
        onToggleMessageReaction(msg, canonicalKey)
        if (!alreadyActive) {
            val localX = if (rootX != null && chatBoxWidthPx > 0) {
                (rootX - chatBoxLeftInRoot).coerceIn(48f, (chatBoxWidthPx - 48).coerceAtLeast(48).toFloat())
            } else {
                (chatBoxWidthPx * 0.5f).coerceAtLeast(80f)
            }
            val localY = if (rootY != null && chatBoxHeightPx > 0) {
                (rootY - chatBoxTopInRoot).coerceIn(60f, (chatBoxHeightPx - 40).coerceAtLeast(60).toFloat())
            } else {
                (chatBoxHeightPx * 0.55f).coerceAtLeast(100f)
            }
            val burst = FloatingReactionBurst(
                id = nextBurstId++,
                reactionKey = canonicalKey,
                originX = localX,
                originY = localY
            )
            reactionBursts = (reactionBursts + burst).takeLast(8)
        }
    }

    var isRecordingLocked by remember { mutableStateOf(false) }
    var isPressingMic by remember { mutableStateOf(false) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isRecordingVoice) {
        if (!isRecordingVoice) {
            isRecordingLocked = false
            isPressingMic = false
            dragOffsetX = 0f
            dragOffsetY = 0f
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSendPhotoMessage(uri, messageText.trim(), replyTarget)
            messageText = ""
            replyTarget = null
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onSendFileMessage(uri, replyTarget)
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
                it.senderName.lowercase(Locale.getDefault()).contains(q) ||
                it.attachmentTitle.orEmpty().lowercase(Locale.getDefault()).contains(q) ||
                it.attachmentSubtitle.orEmpty().lowercase(Locale.getDefault()).contains(q) ||
                it.attachmentUrl.orEmpty().lowercase(Locale.getDefault()).contains(q) ||
                it.messageType.lowercase(Locale.getDefault()).contains(q)
        }
    }
    val pinnedMessages = remember(allMessages, thread.pinnedMessageIds) {
        val idSet = thread.pinnedMessageIds.toSet()
        allMessages.filter { it.id in idSet }
    }
    val pinnedMessage = pinnedMessages.lastOrNull()

    // Mark thread as read when opened or when new messages arrive
    LaunchedEffect(thread.id, allMessages.size, showReadReceipts) {
        if (showReadReceipts && allMessages.isNotEmpty()) {
            val latestTs = allMessages.lastOrNull()?.createdAt?.toDate()?.time ?: System.currentTimeMillis()
            onMarkThreadRead(latestTs.coerceAtLeast(System.currentTimeMillis()))
        }
    }

    // Periodically refresh clock so stale typing indicators disappear automatically
    LaunchedEffect(thread.typingEntries) {
        if (thread.typingEntries.isNotEmpty()) {
            typingClockMs = System.currentTimeMillis()
            kotlinx.coroutines.delay(2_200L)
            typingClockMs = System.currentTimeMillis()
            kotlinx.coroutines.delay(5_200L)
            typingClockMs = System.currentTimeMillis()
        }
    }

    // Throttled live typing signal
    LaunchedEffect(messageText, showTypingIndicator) {
        if (!showTypingIndicator) return@LaunchedEffect
        val now = System.currentTimeMillis()
        if (messageText.isNotBlank()) {
            if (now - lastTypingSentMs > 2_500L) {
                lastTypingSentMs = now
                onSetThreadTyping(true)
            }
            kotlinx.coroutines.delay(3_600L)
            onSetThreadTyping(false)
            lastTypingSentMs = 0L
        } else if (lastTypingSentMs > 0L) {
            lastTypingSentMs = 0L
            onSetThreadTyping(false)
        }
    }

    val typingMemberNames = remember(thread.typingEntries, typingClockMs, membersById, currentUserId) {
        thread.activeTypingUids(excludeUid = currentUserId, nowMs = typingClockMs)
            .mapNotNull { uid -> membersById[uid]?.displayName?.substringBefore(" ") }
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
                                text = buildString {
                                    if (isLocked) append("Locked · ")
                                    if (isDm) {
                                        append(if (peer?.isFreeNow() == true) "Free right now" else "Direct message")
                                    } else {
                                        val count = thread.memberUids.size
                                        append("$count ${if (count == 1) "member" else "members"} · Linked space")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    var showHeaderMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(
                            onClick = { showHeaderMenu = true },
                            modifier = Modifier.testTag("chat_header_more_button")
                        ) {
                            Icon(
                                Icons.Rounded.MoreVert,
                                contentDescription = "Chat options"
                            )
                        }
                        DropdownMenu(
                            expanded = showHeaderMenu,
                            onDismissRequest = { showHeaderMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (showSearch) "Close search" else "Search in chat") },
                                leadingIcon = {
                                    Icon(
                                        if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    showHeaderMenu = false
                                    showSearch = !showSearch
                                    if (!showSearch) inChatQuery = ""
                                },
                                modifier = Modifier.testTag("chat_search_button")
                            )
                            DropdownMenuItem(
                                text = { Text("Shared media & files") },
                                leadingIcon = { Icon(Icons.Rounded.PermMedia, contentDescription = null) },
                                onClick = {
                                    showHeaderMenu = false
                                    showSharedMediaSheet = true
                                },
                                modifier = Modifier.testTag("chat_shared_media_button")
                            )
                            if (pinnedMessages.isNotEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Pinned messages (${pinnedMessages.size})") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.PushPin,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        showHeaderMenu = false
                                        showPinnedArchive = true
                                    },
                                    modifier = Modifier.testTag("chat_pinned_archive_button")
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(if (isLocked) "Unlock chat" else "Lock chat") },
                                leadingIcon = {
                                    Icon(
                                        if (isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                        contentDescription = null,
                                        tint = if (isLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                onClick = {
                                    showHeaderMenu = false
                                    onToggleLock()
                                },
                                modifier = Modifier.testTag("chat_lock_toggle_button")
                            )
                            if (!isDm) {
                                DropdownMenuItem(
                                    text = { Text("Linked space") },
                                    leadingIcon = { Icon(Icons.Rounded.Dashboard, contentDescription = null) },
                                    onClick = {
                                        showHeaderMenu = false
                                        showSpaceDrawer = true
                                    },
                                    modifier = Modifier.testTag("chat_space_button")
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = showSearch) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        KithTextField(
                            value = inChatQuery,
                            onValueChange = { inChatQuery = it },
                            label = "Search messages, links, files, plans…",
                            leadingIcon = Icons.Rounded.Search,
                            trailingIcon = {
                                if (inChatQuery.isNotEmpty()) {
                                    IconButton(onClick = { inChatQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_search_input")
                        )
                        if (inChatQuery.isNotBlank()) {
                            Text(
                                text = if (visibleMessages.isEmpty()) "No matching messages"
                                else "${visibleMessages.size} ${if (visibleMessages.size == 1) "match" else "matches"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                }

                if (pinnedMessage != null) {
                    Surface(
                        onClick = {
                            if (pinnedMessages.size > 1) {
                                showPinnedArchive = true
                            } else {
                                val idx = visibleMessages.indexOfFirst { it.id == pinnedMessage.id }
                                if (idx >= 0) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch { listState.animateScrollToItem(idx) }
                                }
                            }
                        },
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(14.dp)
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
                                text = "${pinnedMessage.senderName}: ${pinnedMessage.text.ifBlank { pinnedMessage.attachmentTitle.orEmpty() }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (pinnedMessages.size > 1) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "${pinnedMessages.size} pinned",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            }
        }

        // Messages list + floating jump-to-bottom pill
        val showJumpToBottom by remember {
            derivedStateOf {
                val layout = listState.layoutInfo
                val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
                val total = layout.totalItemsCount
                total > 0 && (total - 1 - lastVisible) > 2
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .onGloballyPositioned { coords ->
                    val b = coords.boundsInRoot()
                    chatBoxLeftInRoot = b.left
                    chatBoxTopInRoot = b.top
                    chatBoxWidthPx = coords.size.width
                    chatBoxHeightPx = coords.size.height
                }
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
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            visibleMessages.forEachIndexed { idx, msg ->
                                val msgTime = msg.createdAt?.toDate()?.time ?: 0L
                                val prevMsg = if (idx > 0) visibleMessages[idx - 1] else null
                                val nextMsg = if (idx < visibleMessages.lastIndex) visibleMessages[idx + 1] else null
                                val prevTime = prevMsg?.createdAt?.toDate()?.time ?: 0L
                                val nextTime = nextMsg?.createdAt?.toDate()?.time ?: 0L

                                val msgDay = formatDayDivider(msgTime)
                                val prevDay = if (prevMsg != null) formatDayDivider(prevTime) else null
                                val showDayDivider = msgDay != prevDay && msgDay.isNotBlank()

                                if (showDayDivider) {
                                    item(key = "day_${msg.id}", contentType = "day_divider") {
                                        Box(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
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

                                val groupedWithPrev = !showDayDivider && prevMsg != null &&
                                    prevMsg.senderId == msg.senderId &&
                                    abs(msgTime - prevTime) < 180_000L
                                val groupedWithNext = nextMsg != null &&
                                    nextMsg.senderId == msg.senderId &&
                                    formatDayDivider(nextTime) == msgDay &&
                                    abs(nextTime - msgTime) < 180_000L

                                val isMine = msg.senderId == currentUserId
                                item(
                                    key = msg.id,
                                    contentType = if (isMine) "msg_mine" else "msg_other"
                                ) {
                                    Box(
                                        modifier = Modifier.padding(
                                            top = if (groupedWithPrev) 1.dp else 7.dp
                                        )
                                    ) {
                                        MessageBubbleRow(
                                            message = msg,
                                            isMine = isMine,
                                            isGroupChat = !isDm,
                                            showSenderName = !isMine && !isDm && !groupedWithPrev,
                                            groupedWithPrev = groupedWithPrev,
                                            groupedWithNext = groupedWithNext,
                                            currentUserId = currentUserId,
                                            voicePlaybackState = voicePlaybackState,
                                            onTogglePlayAudio = onTogglePlayAudio,
                                            onSeekAudio = onSeekAudio,
                                            onCycleAudioSpeed = onCycleAudioSpeed,
                                            onSwipeReply = {
                                                replyTarget = msg
                                            },
                                            onDoubleTap = { rootX, rootY ->
                                                quickReactMsg = msg
                                                quickReactOriginX = rootX
                                                quickReactOriginY = rootY
                                                quickReactAnchorY = (rootY - chatBoxTopInRoot)
                                            },
                                            onQuickReactPillTap = { key, rootX, rootY ->
                                                triggerReactionWithBurst(msg, key, rootX, rootY)
                                            },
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

            // Floating jump-to-bottom pill
            androidx.compose.animation.AnimatedVisibility(
                visible = showJumpToBottom,
                enter = fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.85f),
                exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.85f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 12.dp)
            ) {
                Surface(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val target = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                        scope.launch { listState.animateScrollToItem(target) }
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowDownward,
                            contentDescription = "Jump to latest message",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Floating WhatsApp-style lock hint above mic while holding
            androidx.compose.animation.AnimatedVisibility(
                visible = isRecordingVoice && !isRecordingLocked && isPressingMic,
                enter = fadeIn(tween(140)) + scaleIn(tween(140), initialScale = 0.8f),
                exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.8f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 10.dp)
            ) {
                val lockProgress = ((-dragOffsetY) / 140f).coerceIn(0f, 1f)
                Surface(
                    shape = CircleShape,
                    color = if (lockProgress > 0.7f) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 6.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Slide up to lock recording",
                            tint = if (lockProgress > 0.7f) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Double-tap floating quick icon reaction picker
            quickReactMsg?.let { targetMsg ->
                val activeKeys = targetMsg.reactionEntries.mapNotNull { entry ->
                    val sep = entry.indexOf('|')
                    if (sep > 0 && sep < entry.lastIndex && entry.substring(sep + 1) == currentUserId) {
                        KithIcons.normalizeReactionKey(entry.substring(0, sep))
                    } else null
                }.toSet()
                QuickIconReactionPickerOverlay(
                    visible = true,
                    anchorY = quickReactAnchorY,
                    alignEnd = targetMsg.senderId == currentUserId,
                    containerHeightPx = chatBoxHeightPx,
                    activeReactionKeys = activeKeys,
                    onPickReaction = { key ->
                        triggerReactionWithBurst(targetMsg, key, quickReactOriginX, quickReactOriginY)
                        quickReactMsg = null
                    },
                    onQuickReply = {
                        replyTarget = targetMsg
                        quickReactMsg = null
                    },
                    onDismiss = { quickReactMsg = null }
                )
            }

            // Floating particle bursts for message reactions
            ReactionParticlesOverlay(
                bursts = reactionBursts,
                onBurstComplete = { finishedId ->
                    reactionBursts = reactionBursts.filterNot { it.id == finishedId }
                }
            )
        }

        // Animated live typing indicator pill (shows who is typing in group chats)
        androidx.compose.animation.AnimatedVisibility(
            visible = typingMemberNames.isNotEmpty(),
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                TypingIndicatorPill(typingNames = typingMemberNames)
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
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(30.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rt.senderName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (rt.typeEnum() == ChatMessageType.VOICE) "Voice note" else rt.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { replyTarget = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel reply", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Bottom composer bar with WhatsApp-style hold/slide/lock voice note recording
        val density = LocalDensity.current
        val hasAudioPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val cancelThresholdPx = with(density) { 100.dp.toPx() }
        val lockThresholdPx = with(density) { 62.dp.toPx() }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 0.dp
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                if (isRecordingVoice && isRecordingLocked) {
                    // Hands-free locked WhatsApp-style recording bar
                    LockedVoiceRecorderBar(
                        elapsedMs = voiceElapsedMs,
                        amplitudes = voiceAmplitudes,
                        onCancel = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCancelVoiceRecord()
                            isRecordingLocked = false
                        },
                        onSend = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStopVoiceRecord { clip ->
                                onSendMessage("Voice note", ChatMessageType.VOICE, null, null, null, clip.base64, clip.durationMs, replyTarget)
                                replyTarget = null
                            }
                            isRecordingLocked = false
                        }
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isRecordingVoice) {
                            // Active hold-to-record live bar with slide-to-cancel cue
                            HoldVoiceRecordingStrip(
                                elapsedMs = voiceElapsedMs,
                                amplitudes = voiceAmplitudes,
                                dragOffsetX = dragOffsetX,
                                cancelThresholdPx = cancelThresholdPx,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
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
                                        text = "Message...",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                shape = RoundedCornerShape(24.dp),
                                singleLine = false,
                                maxLines = 4,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_message_input")
                            )
                        }

                        if (messageText.isNotBlank() && !isRecordingVoice) {
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSendMessage(messageText.trim(), ChatMessageType.TEXT, null, null, null, null, null, replyTarget)
                                    messageText = ""
                                    replyTarget = null
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("chat_send_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Send message",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        } else {
                            // WhatsApp-style Mic: Hold to record (slide left cancel / up lock), or quick tap for hands-free
                            val micScale by animateFloatAsState(
                                targetValue = if (isRecordingVoice) 1.18f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "mic_hold_scale"
                            )
                            Surface(
                                shape = CircleShape,
                                color = if (isRecordingVoice) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceContainerHigh,
                                shadowElevation = if (isRecordingVoice) 6.dp else 0.dp,
                                modifier = Modifier
                                    .size(48.dp)
                                    .graphicsLayer {
                                        scaleX = micScale
                                        scaleY = micScale
                                    }
                                    .pointerInput(hasAudioPermission, replyTarget) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            if (!hasAudioPermission) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                waitForUpOrCancellation()
                                                return@awaitEachGesture
                                            }
                                            val pressStart = System.currentTimeMillis()
                                            var cancelled = false
                                            var locked = false
                                            dragOffsetX = 0f
                                            dragOffsetY = 0f
                                            isPressingMic = true
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onStartVoiceRecord()

                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                if (change == null || !change.pressed) break
                                                val dx = change.position.x - down.position.x
                                                val dy = change.position.y - down.position.y
                                                dragOffsetX = dx.coerceAtMost(0f)
                                                dragOffsetY = dy.coerceAtMost(0f)
                                                change.consume()

                                                if (dx < -cancelThresholdPx) {
                                                    cancelled = true
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onCancelVoiceRecord()
                                                    break
                                                }
                                                if (dy < -lockThresholdPx) {
                                                    locked = true
                                                    isRecordingLocked = true
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    break
                                                }
                                            }

                                            isPressingMic = false
                                            dragOffsetX = 0f
                                            dragOffsetY = 0f

                                            if (!cancelled && !locked) {
                                                val heldMs = System.currentTimeMillis() - pressStart
                                                if (heldMs < 280L) {
                                                    // Quick tap smoothly enters hands-free locked mode
                                                    isRecordingLocked = true
                                                } else {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onStopVoiceRecord { clip ->
                                                        onSendMessage("Voice note", ChatMessageType.VOICE, null, null, null, clip.base64, clip.durationMs, replyTarget)
                                                        replyTarget = null
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    .testTag("chat_voice_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Hold or tap to record voice note",
                                        tint = if (isRecordingVoice) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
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
        val activeKeys = msg.reactionEntries.mapNotNull { entry ->
            val sep = entry.indexOf('|')
            if (sep > 0 && sep < entry.lastIndex && entry.substring(sep + 1) == currentUserId) {
                KithIcons.normalizeReactionKey(entry.substring(0, sep))
            } else null
        }.toSet()
        UnifiedReactRespondSheet(
            title = "Message from ${msg.senderName}",
            activeReactions = activeKeys,
            onToggleReaction = { key -> triggerReactionWithBurst(msg, key, null, null) },
            onReply = { replyTarget = msg },
            onCreateEvent = if (msg.text.isNotBlank() || !msg.attachmentTitle.isNullOrBlank()) {
                { onCreateEventFromMessage(msg) }
            } else null,
            pinLabel = if (isPinned) "Unpin message" else "Pin message",
            onPin = { onTogglePinMessage(msg.id) },
            infoLabel = "Message info",
            onInfo = { infoMsg = msg },
            onEdit = if (isMine && msg.typeEnum() == ChatMessageType.TEXT) { { editingMsg = msg } } else null,
            onDelete = if (isMine) { { onDeleteMessage(msg.id) } } else null,
            onDismiss = { selectedMenuMsg = null }
        )
    }

    infoMsg?.let { msg ->
        MessageInfoDialog(
            message = msg,
            thread = thread,
            members = space.members,
            currentUserId = currentUserId,
            onDismiss = { infoMsg = null }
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

    if (showPinnedArchive) {
        ModalBottomSheet(
            onDismissRequest = { showPinnedArchive = false },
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pinned messages (${pinnedMessages.size})",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    IconButton(onClick = { showPinnedArchive = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close pinned messages")
                    }
                }
                if (pinnedMessages.isEmpty()) {
                    Text(
                        text = "No pinned messages in this chat yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    pinnedMessages.forEach { pm ->
                        KithSurfaceCard(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentPadding = PaddingValues(12.dp),
                            onClick = {
                                showPinnedArchive = false
                                showSearch = false
                                inChatQuery = ""
                                val idx = allMessages.indexOfFirst { it.id == pm.id }
                                if (idx >= 0) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch { listState.animateScrollToItem(idx) }
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.PushPin,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 2.dp).size(18.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = pm.senderName,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = pm.text.ifBlank { pm.attachmentTitle ?: pm.messageType },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!pm.attachmentSubtitle.isNullOrBlank()) {
                                        Text(
                                            text = pm.attachmentSubtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (pm.createdAt != null) {
                                        Text(
                                            text = formatRelativeTime(pm.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onTogglePinMessage(pm.id) }
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Unpin message",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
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
                KithSurfaceCard(
                    onClick = {
                        showSharePicker = false
                        showMusicPicker = true
                    },
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_music_chat_option")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                        Column {
                            Text("Send music", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                            Text("Search songs with 30s preview", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.82f))
                        }
                    }
                }
                KithSurfaceCard(
                    onClick = {
                        showSharePicker = false
                        filePicker.launch(arrayOf("*/*"))
                    },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_file_chat_option")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Column {
                            Text("Send small file", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            Text("PDF, doc, or note up to 200 KB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f))
                        }
                    }
                }
                KithSurfaceCard(
                    onClick = {
                        showSharePicker = false
                        showCreatePollDialog = true
                    },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_poll_chat_option")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.Poll, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Create poll", style = MaterialTheme.typography.titleSmall)
                            Text("Ask the group and vote together", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

    if (showMusicPicker) {
        var selectedTrack by remember { mutableStateOf<MusicTrack?>(null) }
        var trackNote by remember { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { showMusicPicker = false },
            containerColor = MaterialTheme.colorScheme.background,
            sheetState = com.example.ui.components.rememberKithLockedSheetState(),
            dragHandle = { com.example.ui.components.KithSheetDragHandle(onDismiss = { showMusicPicker = false }) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Share a song", style = MaterialTheme.typography.titleLarge)
                DeezerMusicSearchPicker(
                    onTrackSelected = { track -> selectedTrack = track },
                    selectedTrackTitle = selectedTrack?.title,
                    label = "Search song or artist"
                )
                selectedTrack?.let { track ->
                    KithSurfaceCard(
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (!track.coverUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = track.coverUrl,
                                    contentDescription = "${track.title} album art",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { selectedTrack = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove selected track", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    KithTextField(
                        value = trackNote,
                        onValueChange = { trackNote = it },
                        label = "Add a note (optional)",
                        placeholder = "Thought of you when this came on",
                        modifier = Modifier.fillMaxWidth()
                    )
                    KithPrimaryButton(
                        text = "Send song",
                        icon = Icons.AutoMirrored.Rounded.Send,
                        onClick = {
                            val note = trackNote.trim().ifBlank { "${track.title} — ${track.artist}" }
                            onSendMessage(
                                note,
                                ChatMessageType.MUSIC,
                                track.title,
                                track.artist,
                                track.externalUrl,
                                null,
                                null,
                                replyTarget
                            )
                            replyTarget = null
                            showMusicPicker = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("send_music_message_button")
                    )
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

    if (showCreatePollDialog) {
        var pollQuestion by remember { mutableStateOf("") }
        var opt1 by remember { mutableStateOf("") }
        var opt2 by remember { mutableStateOf("") }
        var opt3 by remember { mutableStateOf("") }
        var allowMultiple by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreatePollDialog = false },
            icon = { Icon(Icons.Rounded.Poll, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Create poll in chat") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KithTextField(
                        value = pollQuestion,
                        onValueChange = { pollQuestion = it },
                        label = "Question",
                        placeholder = "Where should we meet Friday?",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_poll_question_input")
                    )
                    KithTextField(
                        value = opt1,
                        onValueChange = { opt1 = it },
                        label = "Option 1",
                        modifier = Modifier.fillMaxWidth()
                    )
                    KithTextField(
                        value = opt2,
                        onValueChange = { opt2 = it },
                        label = "Option 2",
                        modifier = Modifier.fillMaxWidth()
                    )
                    KithTextField(
                        value = opt3,
                        onValueChange = { opt3 = it },
                        label = "Option 3 (optional)",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Allow multiple choices", style = MaterialTheme.typography.bodyMedium)
                        androidx.compose.material3.Switch(
                            checked = allowMultiple,
                            onCheckedChange = { allowMultiple = it }
                        )
                    }
                }
            },
            confirmButton = {
                val options = listOf(opt1, opt2, opt3).map { it.trim() }.filter { it.isNotBlank() }
                TextButton(
                    enabled = pollQuestion.trim().isNotEmpty() && options.size >= 2,
                    onClick = {
                        onCreatePollInThread(pollQuestion.trim(), options, allowMultiple)
                        onSendMessage(
                            "Poll: ${pollQuestion.trim()}",
                            ChatMessageType.POLL,
                            pollQuestion.trim(),
                            "${options.size} options · Open Plans → Polls to vote",
                            null,
                            null,
                            null,
                            replyTarget
                        )
                        replyTarget = null
                        showCreatePollDialog = false
                    },
                    modifier = Modifier.testTag("chat_poll_create_button")
                ) {
                    Text("Post poll")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePollDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showSharedMediaSheet) {
        val photos = remember(allMessages) {
            allMessages.filter { it.typeEnum() == ChatMessageType.PHOTO && !it.mediaPreviewB64.isNullOrBlank() }.asReversed()
        }
        val files = remember(allMessages) {
            allMessages.filter { it.typeEnum() == ChatMessageType.FILE }.asReversed()
        }
        val voices = remember(allMessages) {
            allMessages.filter { it.typeEnum() == ChatMessageType.VOICE && !it.audioB64.isNullOrBlank() }.asReversed()
        }
        var mediaTab by remember { mutableStateOf("Photos") }

        ModalBottomSheet(
            onDismissRequest = { showSharedMediaSheet = false },
            containerColor = MaterialTheme.colorScheme.background,
            sheetState = com.example.ui.components.rememberKithLockedSheetState(),
            dragHandle = { com.example.ui.components.KithSheetDragHandle(onDismiss = { showSharedMediaSheet = false }) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Shared media & files", style = MaterialTheme.typography.headlineSmall)
                    IconButton(onClick = { showSharedMediaSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close shared media")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Photos" to photos.size,
                        "Files" to files.size,
                        "Voice" to voices.size
                    ).forEach { (label, count) ->
                        KithTonalPill(
                            text = "$label ($count)",
                            selected = mediaTab == label,
                            onClick = { mediaTab = label },
                            modifier = Modifier.testTag("shared_media_tab_${label.lowercase(Locale.US)}")
                        )
                    }
                }
                when (mediaTab) {
                    "Photos" -> {
                        if (photos.isEmpty()) {
                            Text(
                                "No photographs shared in this chat yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            FlowRow(
                                maxItemsInEachRow = 3,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                photos.forEach { pm ->
                                    Column(
                                        modifier = Modifier.width(102.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Base64Photo(
                                            base64 = pm.mediaPreviewB64.orEmpty(),
                                            contentDescription = pm.text.ifBlank { "Shared photo from ${pm.senderName}" },
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(102.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                        Text(
                                            text = pm.senderName.substringBefore(" "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    "Files" -> {
                        if (files.isEmpty()) {
                            Text(
                                "No files shared in this chat yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            files.forEach { fm ->
                                KithSurfaceCard(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    contentPadding = PaddingValues(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = fm.attachmentTitle ?: "Attachment",
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${fm.senderName}${if (!fm.attachmentSubtitle.isNullOrBlank()) " · ${fm.attachmentSubtitle}" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        if (voices.isEmpty()) {
                            Text(
                                "No voice notes shared in this chat yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            voices.forEach { vm ->
                                KithSurfaceCard(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    contentPadding = PaddingValues(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(vm.senderName, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                text = formatDurationMs(vm.audioDurationMs ?: 0L),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        TextButton(
                                            onClick = { onTogglePlayAudio(vm.id, vm.audioB64.orEmpty()) }
                                        ) {
                                            Text(if (playingClipId == vm.id) "Pause" else "Play")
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

@Composable
private fun HoldVoiceRecordingStrip(
    elapsedMs: Long,
    amplitudes: List<Float>,
    dragOffsetX: Float,
    cancelThresholdPx: Float,
    modifier: Modifier = Modifier
) {
    val pulse = rememberInfiniteTransition(label = "voice_hold_pulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "rec_dot_alpha"
    )
    val cancelProgress = ((-dragOffsetX) / cancelThresholdPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val warnColor = if (cancelProgress > 0.65f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .graphicsLayer { alpha = dotAlpha }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.error)
            )
            Text(
                text = formatDurationMs(elapsedMs),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            LiveAmplitudeBars(
                amplitudes = amplitudes,
                barColor = MaterialTheme.colorScheme.error.copy(alpha = 0.72f),
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.graphicsLayer {
                    translationX = dragOffsetX * 0.28f
                    alpha = (1f - cancelProgress * 0.35f).coerceIn(0.45f, 1f)
                }
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowLeft,
                    contentDescription = null,
                    tint = warnColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (cancelProgress > 0.65f) "Cancel" else "Slide",
                    style = MaterialTheme.typography.labelSmall,
                    color = warnColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun LockedVoiceRecorderBar(
    elapsedMs: Long,
    amplitudes: List<Float>,
    onCancel: () -> Unit,
    onSend: () -> Unit
) {
    val pulse = rememberInfiniteTransition(label = "voice_lock_pulse")
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "lock_dot_alpha"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            onClick = onCancel,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Discard voice note",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .graphicsLayer { alpha = dotAlpha }
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error)
                )
                Text(
                    text = formatDurationMs(elapsedMs),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LiveAmplitudeBars(
                    amplitudes = amplitudes,
                    barColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .height(24.dp)
                )
            }
        }
        Surface(
            onClick = onSend,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(48.dp)
                .testTag("chat_voice_send_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send voice note",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveAmplitudeBars(
    amplitudes: List<Float>,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val maxBars = 20
        val samples = if (amplitudes.size >= maxBars) amplitudes.takeLast(maxBars)
        else List(maxBars - amplitudes.size) { 0.14f } + amplitudes
        val slot = size.width / maxBars.toFloat()
        val barW = (slot * 0.56f).coerceAtLeast(2.dp.toPx())
        val centerY = size.height / 2f
        samples.forEachIndexed { idx, amp ->
            val x = idx * slot + (slot - barW) / 2f
            val h = (size.height * amp.coerceIn(0.14f, 1f)).coerceAtLeast(3.dp.toPx())
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, centerY - h / 2f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}

private fun senderAccentColor(senderId: String, isDark: Boolean): Color {
    val lightPalette = listOf(
        Color(0xFFB54A59),
        Color(0xFF0E5E73),
        Color(0xFF36694E),
        Color(0xFF8B5E2A),
        Color(0xFF5D4E8A),
        Color(0xFF2D6A7B)
    )
    val darkPalette = listOf(
        Color(0xFFF09AA8),
        Color(0xFF74C7E0),
        Color(0xFF86D4A7),
        Color(0xFFF0C078),
        Color(0xFFC2B2F5),
        Color(0xFF88D4E8)
    )
    val palette = if (isDark) darkPalette else lightPalette
    val idx = (senderId.hashCode() and 0x7fffffff) % palette.size
    return palette[idx]
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun MessageBubbleRow(
    message: ChatMessage,
    isMine: Boolean,
    isGroupChat: Boolean,
    showSenderName: Boolean,
    groupedWithPrev: Boolean,
    groupedWithNext: Boolean,
    currentUserId: String,
    voicePlaybackState: VoicePlaybackState,
    onTogglePlayAudio: (String, String) -> Unit,
    onSeekAudio: (String, String, Float) -> Unit,
    onCycleAudioSpeed: () -> Unit,
    onSwipeReply: () -> Unit,
    onDoubleTap: (Float, Float) -> Unit,
    onQuickReactPillTap: (String, Float, Float) -> Unit,
    onLongPressOrTap: () -> Unit,
    onTapSender: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val isDark = LocalKithExtendedColors.current.isDark
    val reducedMotion = LocalKithReducedMotion.current
    var bubbleCenterRootX by remember { mutableFloatStateOf(0f) }
    var bubbleTopRootY by remember { mutableFloatStateOf(0f) }

    val bubbleColor = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest
    val textColor = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val reactionsMap = remember(message.reactionEntries) {
        message.reactionEntries.mapNotNull { entry ->
            val sep = entry.indexOf('|')
            if (sep > 0 && sep < entry.lastIndex) {
                KithIcons.normalizeReactionKey(entry.substring(0, sep)) to entry.substring(sep + 1)
            } else null
        }.groupBy({ it.first }, { it.second }).mapValues { it.value.distinct() }
    }

    val topStart = when {
        !isMine && groupedWithPrev -> 7.dp
        else -> 20.dp
    }
    val topEnd = when {
        isMine && groupedWithPrev -> 7.dp
        else -> 20.dp
    }
    val bottomStart = when {
        isMine -> 20.dp
        groupedWithNext -> 7.dp
        else -> 5.dp
    }
    val bottomEnd = when {
        !isMine -> 20.dp
        groupedWithNext -> 7.dp
        else -> 5.dp
    }

    val swipeThresholdPx = with(density) { 52.dp.toPx() }
    val maxSwipePx = with(density) { 74.dp.toPx() }
    var rawSwipePx by remember { mutableFloatStateOf(0f) }
    var firedSwipeHaptic by remember { mutableStateOf(false) }
    val animatedSwipePx by animateFloatAsState(
        targetValue = rawSwipePx,
        animationSpec = if (reducedMotion || rawSwipePx > 0f) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swipe_reply_offset"
    )
    val replyReveal = (animatedSwipePx / swipeThresholdPx).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(message.id) {
                detectHorizontalDragGestures(
                    onDragStart = { firedSwipeHaptic = false },
                    onHorizontalDrag = { _, dragAmount ->
                        val next = (rawSwipePx + dragAmount).coerceIn(0f, maxSwipePx)
                        rawSwipePx = next
                        if (next >= swipeThresholdPx && !firedSwipeHaptic) {
                            firedSwipeHaptic = true
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        if (rawSwipePx >= swipeThresholdPx) {
                            onSwipeReply()
                        }
                        rawSwipePx = 0f
                    },
                    onDragCancel = { rawSwipePx = 0f }
                )
            }
    ) {
        if (animatedSwipePx > 2f) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .size(34.dp)
                    .graphicsLayer {
                        alpha = replyReveal
                        scaleX = 0.6f + 0.4f * replyReveal
                        scaleY = 0.6f + 0.4f * replyReveal
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Reply,
                        contentDescription = "Reply",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animatedSwipePx.roundToInt(), 0) },
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
        ) {
            if (showSenderName) {
                Text(
                    text = message.senderName,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = senderAccentColor(message.senderId, isDark),
                    modifier = Modifier
                        .padding(start = 8.dp, bottom = 2.dp)
                        .clickable(onClick = onTapSender)
                )
            }
            Surface(
                shape = RoundedCornerShape(
                    topStart = topStart,
                    topEnd = topEnd,
                    bottomStart = bottomStart,
                    bottomEnd = bottomEnd
                ),
                color = bubbleColor,
                border = if (isMine) null else BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                shadowElevation = if (isMine) 0.dp else 0.5.dp,
                modifier = Modifier
                    .widthIn(
                        min = 84.dp,
                        max = when (message.typeEnum()) {
                            ChatMessageType.VOICE -> 276.dp
                            ChatMessageType.MUSIC -> 300.dp
                            else -> 292.dp
                        }
                    )
                    .onGloballyPositioned { coords ->
                        val b = coords.boundsInRoot()
                        bubbleCenterRootX = (b.left + b.right) * 0.5f
                        bubbleTopRootY = b.top
                    }
                    .combinedClickable(
                        onClick = onLongPressOrTap,
                        onDoubleClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDoubleTap(bubbleCenterRootX, bubbleTopRootY)
                        },
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongPressOrTap()
                        }
                    )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (!message.replyToSnippet.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isMine) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(26.dp)
                                        .clip(CircleShape)
                                        .background(if (isMine) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.primary)
                                )
                                Column {
                                    Text(
                                        text = message.replyToSenderName.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isMine) Color.White.copy(alpha = 0.92f) else MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
                    }

                    if (message.typeEnum() == ChatMessageType.FILE) {
                        val fileContext = LocalContext.current
                        FileAttachmentCard(
                            fileName = message.attachmentTitle ?: message.text,
                            subtitle = message.attachmentSubtitle,
                            base64Payload = message.mediaPreviewB64,
                            isMine = isMine,
                            textColor = textColor,
                            context = fileContext
                        )
                    } else if (message.typeEnum() == ChatMessageType.MUSIC && !message.attachmentTitle.isNullOrBlank()) {
                        SpotifyTrackCard(
                            title = message.attachmentTitle,
                            artist = message.attachmentSubtitle.orEmpty(),
                            spotifyUrl = message.attachmentUrl,
                            artUrl = null,
                            modifier = Modifier.fillMaxWidth(),
                            trackId = message.trackId
                        )
                    } else if (!message.attachmentTitle.isNullOrBlank()) {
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

                    if (!message.mediaPreviewB64.isNullOrBlank() && message.typeEnum() != ChatMessageType.FILE) {
                        Base64Photo(
                            base64 = message.mediaPreviewB64,
                            contentDescription = "Shared photo",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(185.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }

                    if (!message.audioB64.isNullOrBlank()) {
                        WhatsAppVoiceBubble(
                            clipId = "m_${message.id}",
                            audioB64 = message.audioB64,
                            durationMs = message.audioDurationMs ?: 0L,
                            playbackState = voicePlaybackState,
                            isMine = isMine,
                            onTogglePlay = onTogglePlayAudio,
                            onSeek = onSeekAudio,
                            onCycleSpeed = onCycleAudioSpeed
                        )
                    }

                    val defaultMusicLabel = if (message.typeEnum() == ChatMessageType.MUSIC) {
                        "${message.attachmentTitle.orEmpty()} — ${message.attachmentSubtitle.orEmpty()}".trim()
                    } else ""
                    val shouldShowText = message.text.isNotBlank() &&
                        message.typeEnum() != ChatMessageType.VOICE &&
                        !(message.typeEnum() == ChatMessageType.MUSIC &&
                            (message.text.trim() == defaultMusicLabel || message.text.trim() == message.attachmentTitle?.trim()))
                    if (shouldShowText) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = textColor
                        )
                    }

                    val stamp = remember(message.createdAt) {
                        message.createdAt?.toDate()?.let {
                            chatTimeFormatTl.get()?.format(it)
                        }.orEmpty()
                    }
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (message.edited) "edited · $stamp" else stamp,
                            style = MaterialTheme.typography.labelSmall,
                            color = textColor.copy(alpha = 0.65f)
                        )
                        if (isMine) {
                            Icon(
                                imageVector = Icons.Rounded.DoneAll,
                                contentDescription = "Sent",
                                tint = textColor.copy(alpha = 0.72f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            if (reactionsMap.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.padding(top = 2.dp, start = 6.dp, end = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    reactionsMap.entries
                        .filter { it.value.isNotEmpty() }
                        .forEach { (key, uids) ->
                            val isSelected = currentUserId in uids
                            val option = KithIcons.resolveReaction(key)
                            val iconTint = if (isSelected) reactionTintColor(option.key) else MaterialTheme.colorScheme.onSurfaceVariant
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onQuickReactPillTap(option.key, bubbleCenterRootX, bubbleTopRootY)
                                },
                                shape = CircleShape,
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(
                                    width = if (isSelected) 1.dp else 0.75.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = option.icon,
                                        contentDescription = option.label,
                                        tint = iconTint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${uids.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                }
            }
        }
    }
}

private val chatTimeFormatTl = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue() = SimpleDateFormat("h:mm a", Locale.getDefault())
}
private val chatDayFormatTl = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue() = SimpleDateFormat("MMM d", Locale.getDefault())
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
        else -> chatDayFormatTl.get()?.format(Date(epochMs)) ?: ""
    }
}
