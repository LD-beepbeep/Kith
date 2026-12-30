package com.example.ui.screens

import android.app.DatePickerDialog
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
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
import com.example.ui.components.TieBreakerWheelDialog
import com.example.ui.components.WeatherBadgePill
import com.example.ui.components.formatShortDate
import com.example.ui.theme.KithIcons
import com.example.ui.theme.LocalKithBottomNavPadding
import com.example.ui.theme.LocalKithExtendedColors
import com.example.ui.theme.LocalKithReducedMotion
import java.util.Calendar

private val POLL_CATEGORY_OPTIONS = listOf(
    "Food" to "dinner",
    "Music" to "music",
    "Outdoors" to "outdoors",
    "Movie" to "movie",
    "Trip" to "trip",
    "Hangout" to "hangout",
    "Other" to "other"
)
private val POLL_CATEGORIES = POLL_CATEGORY_OPTIONS.map { it.first }
private fun pollCategoryIconKey(category: String): String =
    POLL_CATEGORY_OPTIONS.firstOrNull { it.first.equals(category, ignoreCase = true) }?.second ?: "other"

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
                val canManage = cd.creatorId == currentUserId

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
    var tieBreakerPoll by remember { mutableStateOf<GroupPoll?>(null) }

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
                val canManage = poll.creatorId == currentUserId

                KithSurfaceCard(
                    contentPadding = PaddingValues(18.dp),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        imageVector = KithIcons.resolveIcon(pollCategoryIconKey(poll.category)),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = poll.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Text(
                                    text = "·",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                Text(
                                    text = when {
                                        isClosed -> "Closed"
                                        poll.deadlineEpochMs > 0L -> formatDeadlineRemaining(poll.deadlineEpochMs, now)
                                        else -> "Open"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isClosed) extColors.sageInk else MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            if (canManage) {
                                Row {
                                    IconButton(onClick = { editingPoll = poll }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit poll", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { deletingPoll = poll }, modifier = Modifier.size(48.dp)) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete poll",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = poll.question,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!poll.threadTitle.isNullOrBlank()) {
                                Text(
                                    text = poll.threadTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        val isTied = winningIndices.size >= 2 && totalVoters > 0
                        if (isClosed && winningIndices.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        color = if (isTied) extColors.amberBg else extColors.sageBg,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (isTied) Icons.Rounded.Casino else Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = if (isTied) extColors.amberInk else extColors.sageInk,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = if (winningIndices.size == 1) "Winner: ${poll.options[winningIndices.first()]}"
                                    else "Tie between ${winningIndices.size} options",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isTied) extColors.amberInk else extColors.sageInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isTied) {
                                    KithTonalPill(
                                        text = "Break tie",
                                        icon = Icons.Rounded.Casino,
                                        onClick = { tieBreakerPoll = poll },
                                        modifier = Modifier.testTag("poll_break_tie_${poll.id}")
                                    )
                                }
                            }
                        } else if (isTied) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(extColors.amberBg.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                                    .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Currently tied",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = extColors.amberInk
                                )
                                KithTonalPill(
                                    text = "Spin wheel",
                                    icon = Icons.Rounded.Casino,
                                    onClick = { tieBreakerPoll = poll },
                                    modifier = Modifier.testTag("poll_break_tie_${poll.id}")
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val totalOptionVotes = poll.options.indices.sumOf { poll.votesForOption(it).size }.coerceAtLeast(1)
                            poll.options.forEachIndexed { idx, optionLabel ->
                                val votes = poll.votesForOption(idx)
                                val votedByMe = poll.hasVotedOption(idx, currentUserId)
                                val isWinner = isClosed && idx in winningIndices && !isTied
                                val isTiedOption = idx in winningIndices && isTied
                                val showBars = totalVoters > 0 || isClosed
                                val pct = if (showBars && totalVoters > 0) kotlin.math.round((votes.size * 100f) / totalOptionVotes).toInt() else 0
                                val rawFraction = if (showBars && totalVoters > 0) (votes.size.toFloat() / maxOptionVotes.toFloat()).coerceIn(0f, 1f) else 0f
                                val fraction by animateFloatAsState(
                                    targetValue = rawFraction,
                                    animationSpec = if (reducedMotion) tween(0) else spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    ),
                                    label = "poll_bar_fill_$idx"
                                )

                                val accentColor = when {
                                    isWinner -> extColors.sageInk
                                    isTiedOption && isClosed -> extColors.amberInk
                                    votedByMe -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                val barFillColor = when {
                                    isWinner -> extColors.sageBg
                                    isTiedOption && isClosed -> extColors.amberBg
                                    votedByMe -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f)
                                }
                                val ringBorder = when {
                                    isWinner -> BorderStroke(1.2.dp, extColors.sageInk.copy(alpha = 0.55f))
                                    votedByMe -> BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                                    else -> null
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = ringBorder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = !isClosed) { onToggleVote(poll, idx) }
                                        .testTag("poll_option_${poll.id}_$idx")
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        if (showBars && fraction > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .matchParentSize()
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxHeight()
                                                        .fillMaxWidth(fraction)
                                                        .background(barFillColor)
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = when {
                                                    isWinner -> Icons.Rounded.EmojiEvents
                                                    votedByMe -> Icons.Rounded.CheckCircle
                                                    else -> Icons.Rounded.RadioButtonUnchecked
                                                },
                                                contentDescription = if (votedByMe) "Selected" else null,
                                                tint = if (votedByMe || isWinner) accentColor
                                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                                modifier = Modifier.size(19.dp)
                                            )
                                            Text(
                                                text = optionLabel,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (votedByMe || isWinner) FontWeight.SemiBold else FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (showBars) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text(
                                                        text = "$pct%",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = accentColor,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = "(${votes.size})",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$totalVoters vote${if (totalVoters == 1) "" else "s"} · By ${poll.creatorName}" +
                                    if (poll.allowMultiple) " · Multi" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { onSharePollToChat(poll) }) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(15.dp))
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

    tieBreakerPoll?.let { poll ->
        val tiedOptions = poll.winningOptionIndices().mapNotNull { poll.options.getOrNull(it) }
        if (tiedOptions.size >= 2) {
            TieBreakerWheelDialog(
                question = poll.question,
                options = tiedOptions,
                onDismiss = { tieBreakerPoll = null }
            )
        } else {
            tieBreakerPoll = null
        }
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
    var editingItem by remember { mutableStateOf<BucketListItem?>(null) }
    var deletingItem by remember { mutableStateOf<BucketListItem?>(null) }

    val filteredItems = remember(space.bucketList, showCompleted) {
        val byStatus = when (showCompleted) {
            null -> space.bucketList
            false -> space.bucketList.filter { !it.completed }
            true -> space.bucketList.filter { it.completed }
        }
        byStatus.filterNot { it.categoryKey.equals("groceries", ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp + LocalKithBottomNavPadding.current),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                    title = "Bucket list",
                    subtitle = "Save places to visit, things to try together, vote on favorites, and collect memory photos.",
                    actionLabel = "Add idea",
                    onAction = onOpenCreateBucketItem
                )
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                val votedByMe = currentUserId in item.voteUids
                val canManage = item.creatorId == currentUserId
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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("create_countdown_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("New countdown", style = MaterialTheme.typography.headlineSmall)

            // 1. Title & category card (single-row icon pills matching Plans & Polls)
            KithSurfaceCard(
                contentPadding = PaddingValues(14.dp),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    KithTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = "What are we counting down to?",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("countdown_title_input")
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("countdown_category_row")
                    ) {
                        items(CountdownCategory.entries, key = { it.name }) { cat ->
                            KithTonalPill(
                                text = cat.label,
                                selected = category == cat,
                                icon = KithIcons.countdownIcon(cat.name),
                                onClick = { category = cat }
                            )
                        }
                    }
                }
            }

            // 2. Date & note card
            KithSurfaceCard(
                contentPadding = PaddingValues(14.dp),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Target date",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatShortDate(targetEpochMs),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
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
                            },
                            modifier = Modifier.testTag("countdown_date_button")
                        )
                    }
                    HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    KithTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = "Note (optional)",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (groupThreads.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Share with",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "cd_group_all") {
                            KithTonalPill(
                                text = "Everyone",
                                selected = selectedGroup == null,
                                onClick = { selectedGroup = null }
                            )
                        }
                        items(groupThreads, key = { it.id }) { g ->
                            KithTonalPill(
                                text = g.title,
                                selected = selectedGroup?.id == g.id,
                                icon = KithIcons.resolveIcon(g.emoji),
                                onClick = { selectedGroup = g }
                            )
                        }
                    }
                }
            }

            KithPrimaryButton(
                text = "Add countdown",
                isLoading = isBusy,
                enabled = !isBusy && title.trim().length >= 2,
                onClick = { onCreate(title.trim(), category, targetEpochMs, note.trim(), selectedGroup) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_countdown_button")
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
    var category by remember { mutableStateOf("Other") }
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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("create_poll_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Create poll", style = MaterialTheme.typography.headlineSmall)

            // 1. Question & category card (single-row icon pills matching Create Plan)
            KithSurfaceCard(
                contentPadding = PaddingValues(14.dp),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    KithTextField(
                        value = question,
                        onValueChange = { question = it },
                        label = "What should we vote on?",
                        singleLine = false,
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("poll_question_input")
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("poll_category_row")
                    ) {
                        items(POLL_CATEGORY_OPTIONS, key = { it.first }) { (cat, iconKey) ->
                            KithTonalPill(
                                text = cat,
                                selected = category == cat,
                                icon = KithIcons.resolveIcon(iconKey),
                                onClick = { category = cat }
                            )
                        }
                    }
                }
            }

            // 2. Options card
            KithSurfaceCard(
                contentPadding = PaddingValues(14.dp),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Options", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${options.size} / 6",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    options.forEachIndexed { idx, value ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            KithTextField(
                                value = value,
                                onValueChange = { options[idx] = it },
                                label = "Option ${idx + 1}",
                                modifier = Modifier.weight(1f)
                            )
                            if (options.size > 2) {
                                IconButton(onClick = { options.removeAt(idx) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove option", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    if (options.size < 6) {
                        TextButton(
                            onClick = { options.add("") },
                            modifier = Modifier.align(Alignment.Start)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add option")
                        }
                    }
                }
            }

            // 3. Rules & deadline card (single-row deadline pills, no orphan wrap)
            KithSurfaceCard(
                contentPadding = PaddingValues(14.dp),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Multiple picks", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                text = "Let friends vote for more than one option",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = allowMultiple, onCheckedChange = { allowMultiple = it })
                    }
                    HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Voting deadline", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("poll_deadline_row")
                    ) {
                        items(
                            items = listOf(1L to "1h", 24L to "24h", 72L to "3 days", 168L to "1 week", 0L to "None"),
                            key = { it.first }
                        ) { (hrs, label) ->
                            KithTonalPill(
                                text = label,
                                selected = deadlineHours == hrs,
                                onClick = { deadlineHours = hrs }
                            )
                        }
                    }
                }
            }

            if (groupThreads.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Share with", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "group_all") {
                            KithTonalPill(text = "Everyone", selected = selectedGroup == null, onClick = { selectedGroup = null })
                        }
                        items(groupThreads, key = { it.id }) { g ->
                            KithTonalPill(
                                text = g.title,
                                selected = selectedGroup?.id == g.id,
                                icon = KithIcons.resolveIcon(g.emoji),
                                onClick = { selectedGroup = g }
                            )
                        }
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
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_poll_button")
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
    val iconChoices = remember {
        (KithIcons.groupOptions + KithIcons.avatarOptions.filter { it.key in setOf("camera", "leaf", "night", "compass") })
            .distinctBy { it.key }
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
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("create_bucket_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Add bucket idea", style = MaterialTheme.typography.headlineSmall)
                KithTonalPill(
                    text = "Templates",
                    selected = showTemplates,
                    onClick = { showTemplates = !showTemplates }
                )
            }
            if (showTemplates) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(com.example.data.PlanTemplates.listIdeas, key = { it.id }) { tpl ->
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

            // 1. Idea, place & details card
            KithSurfaceCard(
                contentPadding = PaddingValues(14.dp),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    KithTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = "What should we do?",
                        singleLine = false,
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bucket_title_input")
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
                }
            }

            // 2. Single-row icon picker card (no duplicate icons or orphan wrap rows)
            KithSurfaceCard(
                contentPadding = PaddingValues(14.dp),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pick an icon",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("bucket_icon_row")
                    ) {
                        items(iconChoices, key = { it.key }) { opt ->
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
                                    Icon(
                                        opt.icon,
                                        contentDescription = opt.label,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (groupThreads.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Share with",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "bk_group_all") {
                            KithTonalPill(
                                text = "Everyone",
                                selected = selectedGroup == null,
                                onClick = { selectedGroup = null }
                            )
                        }
                        items(groupThreads, key = { it.id }) { g ->
                            KithTonalPill(
                                text = g.title,
                                selected = selectedGroup?.id == g.id,
                                icon = KithIcons.resolveIcon(g.emoji),
                                onClick = { selectedGroup = g }
                            )
                        }
                    }
                }
            }

            KithPrimaryButton(
                text = "Add to bucket list",
                isLoading = isBusy,
                enabled = !isBusy && title.trim().length >= 2,
                onClick = {
                    onCreate(title.trim(), description.trim(), categoryKey, locationName.trim().ifBlank { null }, selectedGroup)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_bucket_button")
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
