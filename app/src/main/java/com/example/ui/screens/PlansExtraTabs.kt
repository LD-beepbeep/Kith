package com.example.ui.screens

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.unit.dp
import com.example.data.WeatherForecast
import com.example.data.model.BucketListItem
import com.example.data.model.BucketPhoto
import com.example.data.model.ChatThread
import com.example.data.model.CircleCountdown
import com.example.data.model.CountdownCategory
import com.example.data.model.GroupPoll
import com.example.ui.CircleSpaceData
import com.example.ui.UiState
import com.example.ui.components.Base64Photo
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
import com.example.ui.components.LocationSearchField
import com.example.ui.components.WeatherBadgePill
import com.example.ui.components.formatShortDate
import com.example.ui.theme.KithIcons
import com.example.ui.theme.LocalKithBottomNavPadding
import com.example.ui.theme.LocalKithExtendedColors
import com.example.ui.theme.LocalKithReducedMotion
import java.util.Calendar

private val POLL_CATEGORIES = listOf("Anything", "Food", "Trip", "Music", "Hangout", "Movie")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CountdownsTab(
    space: CircleSpaceData,
    currentUserId: String,
    isAdmin: Boolean,
    onEditCountdown: (countdownId: String, title: String, category: CountdownCategory, note: String) -> Unit,
    onDeleteCountdown: (CircleCountdown) -> Unit,
    onOpenCreateCountdown: () -> Unit,
    onMessageMember: (com.example.data.model.CircleMember) -> Unit = {}
) {
    val extColors = LocalKithExtendedColors.current
    val now = remember(space.countdowns, space.members) { System.currentTimeMillis() }
    val birthdays = remember(space.members, now) {
        com.example.data.BirthdayHelper.computeUpcomingBirthdays(space.members, now)
    }
    var editingTarget by remember { mutableStateOf<CircleCountdown?>(null) }
    var deletingTarget by remember { mutableStateOf<CircleCountdown?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp + LocalKithBottomNavPadding.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (birthdays.isNotEmpty()) {
            item(key = "birthdays_header") {
                Text(
                    text = "Birthdays",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                )
            }
            items(birthdays, key = { "bday_${it.userId}" }) { bday ->
                val member = space.members.firstOrNull { it.userId == bday.userId }
                KithSurfaceCard(
                    contentPadding = PaddingValues(14.dp),
                    shape = RoundedCornerShape(22.dp),
                    containerColor = if (bday.isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (bday.isToday) MaterialTheme.colorScheme.primary else extColors.sageBg,
                            modifier = Modifier.size(58.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (bday.isToday) "Today" else "${bday.daysRemaining}",
                                    style = if (bday.isToday) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (bday.isToday) MaterialTheme.colorScheme.onPrimary else extColors.sageInk
                                )
                                if (!bday.isToday) {
                                    Text(
                                        text = if (bday.daysRemaining == 1L) "day" else "days",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extColors.sageInk.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = KithIcons.countdownIcon("BIRTHDAY"),
                                    contentDescription = "Birthday",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (bday.userId == currentUserId) "Your birthday" else "${bday.displayName}'s birthday",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = bday.dateLabel(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (bday.userId != currentUserId && member != null) {
                            KithTonalPill(
                                text = if (bday.isToday) "Wish" else "Chat",
                                onClick = { onMessageMember(member) }
                            )
                        }
                    }
                }
            }
        }
        if (space.countdowns.isEmpty() && birthdays.isEmpty()) {
            item(key = "empty_countdowns") {
                KithEmptyState(
                    icon = Icons.Rounded.Timer,
                    title = "No shared countdowns",
                    subtitle = "Count down together to birthdays, holidays, festivals, concerts, or group trips.",
                    actionLabel = "Add countdown",
                    onAction = onOpenCreateCountdown
                )
            }
        } else if (space.countdowns.isNotEmpty()) {
            if (birthdays.isNotEmpty()) {
                item(key = "countdowns_header") {
                    Text(
                        text = "Circle countdowns",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                    )
                }
            }
            items(space.countdowns, key = { it.id }) { cd ->
                val cat = cd.categoryEnum()
                val daysLeft = cd.daysRemaining(now)
                val canManage = cd.creatorId == currentUserId || isAdmin

                KithSurfaceCard(
                    contentPadding = PaddingValues(16.dp),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = extColors.amberBg,
                            modifier = Modifier.size(66.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (daysLeft == 0L) "Now" else "$daysLeft",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = extColors.amberInk
                                )
                                if (daysLeft > 0L) {
                                    Text(
                                        text = if (daysLeft == 1L) "day" else "days",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = extColors.amberInk.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = KithIcons.countdownIcon(cd.category),
                                    contentDescription = cat.label,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = buildString {
                                        append(cat.label)
                                        if (!cd.threadTitle.isNullOrBlank()) {
                                            append(" · ")
                                            append(cd.threadTitle)
                                        }
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(text = cd.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = formatShortDate(cd.targetDateEpochMs) +
                                    if (cd.note.isNotBlank()) " · ${cd.note}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (canManage) {
                            Row {
                                IconButton(onClick = { editingTarget = cd }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit countdown", modifier = Modifier.size(19.dp))
                                }
                                IconButton(onClick = { deletingTarget = cd }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete countdown",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingTarget?.let { target ->
        var title by remember(target.id) { mutableStateOf(target.title) }
        var note by remember(target.id) { mutableStateOf(target.note) }
        var cat by remember(target.id) { mutableStateOf(target.categoryEnum()) }

        ModalBottomSheet(
            onDismissRequest = { editingTarget = null },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Edit countdown", style = MaterialTheme.typography.headlineSmall)
                KithTextField(value = title, onValueChange = { title = it }, label = "Title", modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CountdownCategory.entries.forEach { option ->
                        KithTonalPill(
                            text = option.label,
                            selected = cat == option,
                            icon = KithIcons.countdownIcon(option.name),
                            onClick = { cat = option }
                        )
                    }
                }
                KithTextField(value = note, onValueChange = { note = it }, label = "Note", modifier = Modifier.fillMaxWidth())
                KithPrimaryButton(
                    text = "Save changes",
                    enabled = title.trim().length >= 2,
                    onClick = {
                        onEditCountdown(target.id, title.trim(), cat, note.trim())
                        editingTarget = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    deletingTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingTarget = null },
            title = { Text("Delete countdown?") },
            text = { Text("Remove \"${target.title}\"?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteCountdown(target)
                    deletingTarget = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PollsTab(
    space: CircleSpaceData,
    currentUserId: String,
    isAdmin: Boolean,
    onToggleVote: (GroupPoll, Int) -> Unit,
    onEditPoll: (pollId: String, question: String, category: String) -> Unit,
    onDeletePoll: (pollId: String) -> Unit,
    onSharePollToChat: (GroupPoll) -> Unit,
    onOpenCreatePoll: () -> Unit
) {
    val extColors = LocalKithExtendedColors.current
    val now = remember(space.polls) { System.currentTimeMillis() }
    val reducedMotion = LocalKithReducedMotion.current
    var editingPoll by remember { mutableStateOf<GroupPoll?>(null) }
    var deletingPoll by remember { mutableStateOf<GroupPoll?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp + LocalKithBottomNavPadding.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (space.polls.isEmpty()) {
            item(key = "empty_polls") {
                KithEmptyState(
                    icon = Icons.Rounded.Poll,
                    title = "No polls yet",
                    subtitle = "Settle anything quickly with a deadline and automatic results.",
                    actionLabel = "Create poll",
                    onAction = onOpenCreatePoll
                )
            }
        } else {
            items(space.polls, key = { it.id }) { poll ->
                val isClosed = poll.isClosed(now)
                val winningIndices = poll.winningOptionIndices()
                val totalVoters = poll.totalUniqueVoters()
                val maxOptionVotes = poll.options.indices.maxOfOrNull { poll.votesForOption(it).size }?.coerceAtLeast(1) ?: 1
                val canManage = poll.creatorId == currentUserId || isAdmin

                KithSurfaceCard(
                    contentPadding = PaddingValues(18.dp),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer) {
                                    Text(
                                        text = poll.category,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = when {
                                        isClosed -> "Closed"
                                        poll.deadlineEpochMs > 0L -> formatDeadlineRemaining(poll.deadlineEpochMs, now)
                                        else -> "Open"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isClosed) extColors.sageInk else MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            if (canManage) {
                                Row {
                                    IconButton(onClick = { editingPoll = poll }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit poll", modifier = Modifier.size(19.dp))
                                    }
                                    IconButton(onClick = { deletingPoll = poll }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete poll",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(text = poll.question, style = MaterialTheme.typography.titleLarge)
                            if (!poll.threadTitle.isNullOrBlank()) {
                                Text(poll.threadTitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        if (isClosed) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = extColors.sageBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = extColors.sageInk, modifier = Modifier.size(18.dp))
                                    val resultText = when {
                                        winningIndices.isEmpty() -> "No votes submitted before deadline."
                                        winningIndices.size == 1 -> "Result: ${poll.options[winningIndices.first()]}"
                                        else -> "Tie: ${winningIndices.joinToString(", ") { poll.options[it] }}"
                                    }
                                    Text(resultText, style = MaterialTheme.typography.labelLarge, color = extColors.sageInk)
                                }
                            }
                        }

                        poll.options.forEachIndexed { idx, optionLabel ->
                            val votes = poll.votesForOption(idx)
                            val votedByMe = poll.hasVotedOption(idx, currentUserId)
                            val isWinner = isClosed && idx in winningIndices
                            val rawFraction = (votes.size.toFloat() / maxOptionVotes.toFloat()).coerceIn(0f, 1f)
                            val fraction by animateFloatAsState(
                                targetValue = rawFraction,
                                animationSpec = tween(if (reducedMotion) 0 else 280),
                                label = "poll_progress"
                            )

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    isWinner -> extColors.sageBg
                                    votedByMe -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    else -> MaterialTheme.colorScheme.surfaceContainer
                                },
                                border = BorderStroke(
                                    0.8.dp,
                                    when {
                                        isWinner -> extColors.sageInk
                                        votedByMe -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (!isClosed) Modifier.clickable { onToggleVote(poll, idx) } else Modifier)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            if (votedByMe) {
                                                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                            }
                                            Text(optionLabel, style = MaterialTheme.typography.bodyMedium)
                                        }
                                        Text(
                                            text = "${votes.size}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isWinner) extColors.sageInk else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { fraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(CircleShape)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "By ${poll.creatorName} · $totalVoters voted" +
                                    if (poll.allowMultiple) " · Multi-pick" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = { onSharePollToChat(poll) }) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share")
                            }
                        }
                    }
                }
            }
        }
    }

    editingPoll?.let { target ->
        var question by remember(target.id) { mutableStateOf(target.question) }
        var category by remember(target.id) { mutableStateOf(target.category) }
        ModalBottomSheet(
            onDismissRequest = { editingPoll = null },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Edit poll", style = MaterialTheme.typography.headlineSmall)
                KithTextField(value = question, onValueChange = { question = it }, label = "Question", modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    POLL_CATEGORIES.forEach { cat ->
                        KithTonalPill(text = cat, selected = category == cat, onClick = { category = cat })
                    }
                }
                KithPrimaryButton(
                    text = "Save changes",
                    enabled = question.trim().length >= 3,
                    onClick = {
                        onEditPoll(target.id, question.trim(), category)
                        editingPoll = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    deletingPoll?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingPoll = null },
            title = { Text("Delete poll?") },
            text = { Text("Remove \"${target.question}\"?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeletePoll(target.id)
                    deletingPoll = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingPoll = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BucketListTab(
    space: CircleSpaceData,
    currentUserId: String,
    isAdmin: Boolean,
    weatherByKey: Map<String, WeatherForecast>,
    onToggleVote: (BucketListItem) -> Unit,
    onOpenCompleteItem: (BucketListItem) -> Unit,
    onEditItem: (itemId: String, title: String, description: String, categoryKey: String) -> Unit,
    onDeleteItem: (itemId: String) -> Unit,
    onOpenItemMemories: (BucketListItem) -> Unit,
    onOpenCreateBucketItem: () -> Unit,
    onQuickAddShoppingItem: (String) -> Unit = {},
    isFamily: Boolean = false
) {
    val extColors = LocalKithExtendedColors.current
    var showCompleted by remember { mutableStateOf<Boolean?>(null) }
    var onlyShopping by remember { mutableStateOf(false) }
    var quickGrocery by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<BucketListItem?>(null) }
    var deletingItem by remember { mutableStateOf<BucketListItem?>(null) }

    val shoppingCount = remember(space.bucketList) {
        space.bucketList.count { !it.completed && it.categoryKey.equals("groceries", ignoreCase = true) }
    }

    val filteredItems = remember(space.bucketList, showCompleted, onlyShopping, isFamily) {
        val byStatus = when (showCompleted) {
            null -> space.bucketList
            false -> space.bucketList.filter { !it.completed }
            true -> space.bucketList.filter { it.completed }
        }
        val scoped = if (isFamily) byStatus else byStatus.filterNot { it.categoryKey.equals("groceries", ignoreCase = true) }
        if (isFamily && onlyShopping) scoped.filter { it.categoryKey.equals("groceries", ignoreCase = true) }
        else scoped
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp + LocalKithBottomNavPadding.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (isFamily) {
        item(key = "shopping_list_quick_add") {
            KithSurfaceCard(
                containerColor = extColors.amberBg.copy(alpha = 0.35f),
                contentPadding = PaddingValues(14.dp),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shopping_list_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Shopping list",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = extColors.amberInk
                            )
                            Text(
                                text = "$shoppingCount item${if (shoppingCount == 1) "" else "s"} to pick up",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        KithTonalPill(
                            text = if (onlyShopping) "Showing list" else "Filter",
                            selected = onlyShopping,
                            onClick = { onlyShopping = !onlyShopping }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KithTextField(
                            value = quickGrocery,
                            onValueChange = { quickGrocery = it },
                            label = "Add item (e.g. Milk, bread)",
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_grocery_input")
                        )
                        KithPrimaryButton(
                            text = "Add",
                            enabled = quickGrocery.isNotBlank(),
                            onClick = {
                                val clean = quickGrocery.trim()
                                if (clean.isNotEmpty()) {
                                    onQuickAddShoppingItem(clean)
                                    quickGrocery = ""
                                }
                            },
                            modifier = Modifier.testTag("quick_grocery_add_button")
                        )
                    }
                }
            }
        }
        }

        item(key = "bucket_filters") {
            KithPillTabBar(
                options = listOf(
                    KithTabOption(null, "All"),
                    KithTabOption(false, "Open"),
                    KithTabOption(true, "Done")
                ),
                selected = showCompleted,
                onSelect = { showCompleted = it }
            )
        }

        if (filteredItems.isEmpty()) {
            item(key = "empty_bucket") {
                KithEmptyState(
                    icon = Icons.Rounded.Checklist,
                    title = "Shared list",
                    subtitle = "Keep ideas everyone wants to do together, vote on favorites, and save memory photos.",
                    actionLabel = "Add idea",
                    onAction = onOpenCreateBucketItem
                )
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                val votedByMe = currentUserId in item.voteUids
                val canManage = item.creatorId == currentUserId || isAdmin
                val forecast = if (!item.completed) weatherByKey["bk_${item.id}"] else null

                KithSurfaceCard(
                    borderColor = if (item.completed) extColors.sageInk.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (item.completed) extColors.sageBg else MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (item.completed) Icons.Rounded.CheckCircle
                                        else KithIcons.resolveIcon(item.categoryKey),
                                        contentDescription = null,
                                        tint = if (item.completed) extColors.sageInk
                                        else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = item.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = buildString {
                                        append(if (item.completed) "Done" else "By ${item.creatorName}")
                                        if (!item.threadTitle.isNullOrBlank()) {
                                            append(" · ")
                                            append(item.threadTitle)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (canManage) {
                                Row {
                                    IconButton(onClick = { editingItem = item }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit idea", modifier = Modifier.size(19.dp))
                                    }
                                    IconButton(onClick = { deletingItem = item }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete idea",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (forecast != null) {
                            WeatherBadgePill(forecast = forecast)
                        }

                        if (item.description.isNotBlank()) {
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (item.completed && !item.completionNote.isNullOrBlank()) {
                            Text(
                                text = item.completionNote,
                                style = MaterialTheme.typography.bodyMedium,
                                color = extColors.sageInk
                            )
                        }

                        if (!item.completionPhotoB64.isNullOrBlank()) {
                            Base64Photo(
                                base64 = item.completionPhotoB64,
                                contentDescription = item.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(18.dp))
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KithSecondaryButton(
                                text = if (votedByMe) "Voted (${item.voteUids.size})" else "Vote (${item.voteUids.size})",
                                icon = Icons.Rounded.ThumbUp,
                                onClick = { onToggleVote(item) },
                                modifier = Modifier.weight(1f)
                            )

                            if (!item.completed) {
                                KithPrimaryButton(
                                    text = "Complete",
                                    icon = Icons.Rounded.Check,
                                    onClick = { onOpenCompleteItem(item) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                KithSecondaryButton(
                                    text = "Photos",
                                    icon = Icons.Rounded.AddPhotoAlternate,
                                    onClick = { onOpenItemMemories(item) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingItem?.let { target ->
        var title by remember(target.id) { mutableStateOf(target.title) }
        var desc by remember(target.id) { mutableStateOf(target.description) }
        var key by remember(target.id) { mutableStateOf(target.categoryKey) }
        val iconChoices = remember { KithIcons.groupOptions + KithIcons.avatarOptions.take(4) }

        ModalBottomSheet(
            onDismissRequest = { editingItem = null },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Edit list idea", style = MaterialTheme.typography.headlineSmall)
                KithTextField(value = title, onValueChange = { title = it }, label = "Idea", modifier = Modifier.fillMaxWidth())
                KithTextField(value = desc, onValueChange = { desc = it }, label = "Details", singleLine = false, maxLines = 3, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    iconChoices.forEach { opt ->
                        val selected = key == opt.key
                        Surface(
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                            border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { key = opt.key }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(opt.icon, contentDescription = opt.label, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
                KithPrimaryButton(
                    text = "Save changes",
                    enabled = title.trim().length >= 2,
                    onClick = {
                        onEditItem(target.id, title.trim(), desc.trim(), key)
                        editingItem = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    deletingItem?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingItem = null },
            title = { Text("Delete idea?") },
            text = { Text("Remove \"${target.title}\" from the shared list?") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteItem(target.id)
                    deletingItem = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingItem = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateCountdownSheet(
    groupThreads: List<ChatThread>,
    isBusy: Boolean,
    onCreate: (title: String, category: CountdownCategory, targetDateMs: Long, note: String, linkedThread: ChatThread?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(CountdownCategory.CONCERT) }
    var selectedGroup by remember { mutableStateOf<ChatThread?>(null) }
    var targetEpochMs by remember {
        mutableLongStateOf(System.currentTimeMillis() + 14L * 86_400_000L)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Text("New countdown", style = MaterialTheme.typography.headlineSmall)
            KithTextField(
                value = title,
                onValueChange = { title = it },
                label = "What are we counting down to?",
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CountdownCategory.entries.forEach { cat ->
                    KithTonalPill(
                        text = cat.label,
                        selected = category == cat,
                        icon = KithIcons.countdownIcon(cat.name),
                        onClick = { category = cat }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Target date", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatShortDate(targetEpochMs), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
                KithSecondaryButton(
                    text = "Pick date",
                    icon = Icons.Rounded.CalendarToday,
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = targetEpochMs }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val picked = Calendar.getInstance().apply {
                                    set(Calendar.YEAR, y)
                                    set(Calendar.MONTH, m)
                                    set(Calendar.DAY_OF_MONTH, d)
                                    set(Calendar.HOUR_OF_DAY, 12)
                                }.timeInMillis
                                targetEpochMs = picked
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    }
                )
            }
            KithTextField(value = note, onValueChange = { note = it }, label = "Optional note", modifier = Modifier.fillMaxWidth())

            if (groupThreads.isNotEmpty()) {
                Text("Link to group space (optional)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KithTonalPill(text = "Everyone", selected = selectedGroup == null, onClick = { selectedGroup = null })
                    groupThreads.forEach { g ->
                        KithTonalPill(
                            text = g.title,
                            selected = selectedGroup?.id == g.id,
                            icon = KithIcons.resolveIcon(g.emoji),
                            onClick = { selectedGroup = g }
                        )
                    }
                }
            }

            KithPrimaryButton(
                text = "Add countdown",
                isLoading = isBusy,
                enabled = !isBusy && title.trim().length >= 2,
                onClick = { onCreate(title.trim(), category, targetEpochMs, note.trim(), selectedGroup) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreatePollSheet(
    groupThreads: List<ChatThread>,
    isBusy: Boolean,
    onCreate: (question: String, category: String, options: List<String>, allowMultiple: Boolean, deadlineEpochMs: Long, linkedThread: ChatThread?) -> Unit,
    onDismiss: () -> Unit
) {
    var question by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Anything") }
    var allowMultiple by remember { mutableStateOf(false) }
    var deadlineHours by remember { mutableLongStateOf(24L) }
    var selectedGroup by remember { mutableStateOf<ChatThread?>(null) }
    val options = remember { mutableStateListOf("", "") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Text("Create poll", style = MaterialTheme.typography.headlineSmall)
            KithTextField(
                value = question,
                onValueChange = { question = it },
                label = "Question",
                singleLine = false,
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                POLL_CATEGORIES.forEach { cat ->
                    KithTonalPill(
                        text = cat,
                        selected = category == cat,
                        onClick = { category = cat }
                    )
                }
            }
            Text("Options", style = MaterialTheme.typography.titleSmall)
            options.forEachIndexed { idx, value ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    KithTextField(
                        value = value,
                        onValueChange = { options[idx] = it },
                        label = "Option ${idx + 1}",
                        modifier = Modifier.weight(1f)
                    )
                    if (options.size > 2) {
                        IconButton(onClick = { options.removeAt(idx) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove option")
                        }
                    }
                }
            }
            if (options.size < 6) {
                KithSecondaryButton(
                    text = "Add option",
                    icon = Icons.Rounded.Add,
                    onClick = { options.add("") }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Allow multiple picks", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = allowMultiple, onCheckedChange = { allowMultiple = it })
            }

            Text("Voting deadline", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1L to "1h", 24L to "24h", 72L to "3 days", 168L to "1 week", 0L to "No deadline").forEach { (hrs, label) ->
                    KithTonalPill(
                        text = label,
                        selected = deadlineHours == hrs,
                        onClick = { deadlineHours = hrs }
                    )
                }
            }

            if (groupThreads.isNotEmpty()) {
                Text("Link to group space (optional)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KithTonalPill(text = "Everyone", selected = selectedGroup == null, onClick = { selectedGroup = null })
                    groupThreads.forEach { g ->
                        KithTonalPill(
                            text = g.title,
                            selected = selectedGroup?.id == g.id,
                            icon = KithIcons.resolveIcon(g.emoji),
                            onClick = { selectedGroup = g }
                        )
                    }
                }
            }

            val cleanOptions = options.map { it.trim() }.filter { it.isNotBlank() }
            KithPrimaryButton(
                text = "Open poll",
                isLoading = isBusy,
                enabled = !isBusy && question.trim().length >= 3 && cleanOptions.size >= 2,
                onClick = {
                    val deadlineMs = if (deadlineHours <= 0L) 0L else System.currentTimeMillis() + deadlineHours * 3_600_000L
                    onCreate(question.trim(), category, cleanOptions, allowMultiple, deadlineMs, selectedGroup)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateBucketItemSheet(
    groupThreads: List<ChatThread>,
    isBusy: Boolean,
    onCreate: (title: String, description: String, categoryKey: String, locationName: String?, linkedThread: ChatThread?) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var locationName by remember { mutableStateOf("") }
    var categoryKey by remember { mutableStateOf("spark") }
    var selectedGroup by remember { mutableStateOf<ChatThread?>(null) }
    var showTemplates by remember { mutableStateOf(false) }
    val iconChoices = remember { KithIcons.groupOptions + KithIcons.avatarOptions.take(4) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Add list idea", style = MaterialTheme.typography.headlineSmall)
                KithTonalPill(
                    text = "Templates",
                    selected = showTemplates,
                    onClick = { showTemplates = !showTemplates }
                )
            }
            if (showTemplates) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.example.data.PlanTemplates.listIdeas.forEach { tpl ->
                        KithTonalPill(
                            text = tpl.label,
                            icon = KithIcons.resolveIcon(tpl.iconKey),
                            onClick = {
                                title = tpl.defaultTitle
                                description = tpl.items.firstOrNull().orEmpty()
                                categoryKey = tpl.iconKey
                                showTemplates = false
                            }
                        )
                    }
                }
            }
            KithTextField(
                value = title,
                onValueChange = { title = it },
                label = "Idea (e.g. Watch sunrise at the coast)",
                modifier = Modifier.fillMaxWidth()
            )
            LocationSearchField(
                value = locationName,
                onValueChange = { locationName = it },
                onLocationSelected = { resolved -> locationName = resolved.label },
                label = "Where (optional)",
                modifier = Modifier.fillMaxWidth()
            )
            KithTextField(
                value = description,
                onValueChange = { description = it },
                label = "Details (optional)",
                singleLine = false,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                iconChoices.forEach { opt ->
                    val selected = categoryKey == opt.key
                    Surface(
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                        else BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(48.dp)
                            .clickable { categoryKey = opt.key }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(opt.icon, contentDescription = opt.label, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
            if (groupThreads.isNotEmpty()) {
                Text("Link to group space (optional)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    KithTonalPill(text = "Everyone", selected = selectedGroup == null, onClick = { selectedGroup = null })
                    groupThreads.forEach { g ->
                        KithTonalPill(
                            text = g.title,
                            selected = selectedGroup?.id == g.id,
                            icon = KithIcons.resolveIcon(g.emoji),
                            onClick = { selectedGroup = g }
                        )
                    }
                }
            }
            KithPrimaryButton(
                text = "Add to list",
                isLoading = isBusy,
                enabled = !isBusy && title.trim().length >= 2,
                onClick = {
                    onCreate(title.trim(), description.trim(), categoryKey, locationName.trim().ifBlank { null }, selectedGroup)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BucketMemoriesSheet(
    item: BucketListItem,
    photosState: UiState<List<BucketPhoto>>,
    isBusy: Boolean,
    onAddPhoto: (caption: String, uri: Uri) -> Unit,
    onDismiss: () -> Unit
) {
    var caption by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onAddPhoto(caption.trim(), uri)
            caption = ""
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("${item.title} · Photos", style = MaterialTheme.typography.headlineSmall)
            KithTextField(
                value = caption,
                onValueChange = { caption = it },
                label = "Caption for new photo (optional)",
                modifier = Modifier.fillMaxWidth()
            )
            KithPrimaryButton(
                text = "Add memory photo",
                icon = Icons.Rounded.AddPhotoAlternate,
                isLoading = isBusy,
                enabled = !isBusy,
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)

            when (photosState) {
                is UiState.Loading -> KithLoadingState(message = "Loading memories…")
                is UiState.Error -> KithErrorBanner(message = photosState.message)
                is UiState.Success -> {
                    val list = photosState.data
                    if (list.isEmpty() && item.completionPhotoB64.isNullOrBlank()) {
                        Text(
                            text = "No extra photos added yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            item.completionPhotoB64?.let { cover ->
                                item(key = "cover") {
                                    Base64Photo(
                                        base64 = cover,
                                        contentDescription = item.title,
                                        modifier = Modifier
                                            .size(150.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                    )
                                }
                            }
                            items(list, key = { it.id }) { p ->
                                Column(modifier = Modifier.width(150.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Base64Photo(
                                        base64 = p.photoB64,
                                        contentDescription = p.caption,
                                        modifier = Modifier
                                            .size(150.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                    )
                                    if (p.caption.isNotBlank()) {
                                        Text(p.caption, style = MaterialTheme.typography.bodySmall)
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

private fun formatDeadlineRemaining(deadlineEpochMs: Long, nowMs: Long): String {
    val diff = (deadlineEpochMs - nowMs).coerceAtLeast(0L)
    val hrs = diff / 3_600_000L
    return when {
        hrs < 1L -> "Closes under 1h"
        hrs < 24L -> "${hrs}h left"
        else -> "${hrs / 24L}d left"
    }
}
