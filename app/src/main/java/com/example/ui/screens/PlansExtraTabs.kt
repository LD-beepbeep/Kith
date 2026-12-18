package com.example.ui.screens

import android.app.DatePickerDialog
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
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.BucketListItem
import com.example.data.model.BucketPhoto
import com.example.data.model.ChatThread
import com.example.data.model.CircleCountdown
import com.example.data.model.CountdownCategory
import com.example.data.model.GroupPoll
import com.example.ui.CircleSpaceData
import com.example.ui.UiState
import com.example.ui.components.Base64Photo
import com.example.ui.components.formatShortDate
import com.example.ui.theme.KithIcons
import java.util.Calendar

private val POLL_CATEGORIES = listOf("Anything", "Food", "Trip", "Music", "Hangout", "Movie")

@Composable
fun CountdownsTab(
    space: CircleSpaceData,
    currentUserId: String,
    onDeleteCountdown: (CircleCountdown) -> Unit,
    onOpenCreateCountdown: () -> Unit
) {
    val now = remember(space.countdowns) { System.currentTimeMillis() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (space.countdowns.isEmpty()) {
            item(key = "empty_countdowns") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                        Text("No Shared Countdowns", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Count down together to birthdays, holidays, festivals, concerts, or group trips.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = onOpenCreateCountdown) { Text("Add Countdown") }
                    }
                }
            }
        } else {
            items(space.countdowns, key = { it.id }) { cd ->
                val cat = cd.categoryEnum()
                val daysLeft = cd.daysRemaining(now)
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(58.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (daysLeft == 0L) "Today" else "${daysLeft}d",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = KithIcons.countdownIcon(cd.category),
                                    contentDescription = cat.label,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(text = cd.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = formatShortDate(cd.targetDateEpochMs) +
                                    if (cd.note.isNotBlank()) " • ${cd.note}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (cd.creatorId == currentUserId) {
                            IconButton(onClick = { onDeleteCountdown(cd) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete countdown")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PollsTab(
    space: CircleSpaceData,
    currentUserId: String,
    onToggleVote: (GroupPoll, Int) -> Unit,
    onSharePollToChat: (GroupPoll) -> Unit,
    onOpenCreatePoll: () -> Unit
) {
    val now = remember(space.polls) { System.currentTimeMillis() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (space.polls.isEmpty()) {
            item(key = "empty_polls") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Poll, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                        Text("No Group Polls Yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Settle literally anything with a voting deadline and automatic results.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = onOpenCreatePoll) { Text("Create Poll") }
                    }
                }
            }
        } else {
            items(space.polls, key = { it.id }) { poll ->
                val isClosed = poll.isClosed(now)
                val winningIndices = poll.winningOptionIndices()
                val totalVoters = poll.totalUniqueVoters()
                val maxOptionVotes = poll.options.indices.maxOfOrNull { poll.votesForOption(it).size }?.coerceAtLeast(1) ?: 1

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                                Text(
                                    text = poll.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = when {
                                    isClosed -> "Closed • Results Final"
                                    poll.deadlineEpochMs > 0L -> formatDeadlineRemaining(poll.deadlineEpochMs, now)
                                    else -> "Open"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isClosed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                            )
                        }

                        Text(text = poll.question, style = MaterialTheme.typography.titleLarge)

                        if (isClosed) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    val resultText = when {
                                        winningIndices.isEmpty() -> "No votes were submitted before the deadline."
                                        winningIndices.size == 1 -> "Result: ${poll.options[winningIndices.first()]}"
                                        else -> "Tied result: ${winningIndices.joinToString(", ") { poll.options[it] }}"
                                    }
                                    Text(
                                        text = resultText,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }

                        poll.options.forEachIndexed { idx, optionLabel ->
                            val votes = poll.votesForOption(idx)
                            val votedByMe = poll.hasVotedOption(idx, currentUserId)
                            val isWinner = isClosed && idx in winningIndices
                            val fraction = (votes.size.toFloat() / maxOptionVotes.toFloat()).coerceIn(0f, 1f)

                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = when {
                                    isWinner -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                                    votedByMe -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isWinner -> MaterialTheme.colorScheme.tertiary
                                        votedByMe -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (!isClosed) Modifier.clickable { onToggleVote(poll, idx) }
                                        else Modifier
                                    )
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
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = "Selected",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                            }
                                            Text(optionLabel, style = MaterialTheme.typography.bodyMedium)
                                        }
                                        Text(
                                            text = "${votes.size}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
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
                                text = "By ${poll.creatorName} • $totalVoters voted" +
                                    if (poll.allowMultiple) " • Multi-pick" else "",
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
}

@Composable
fun BucketListTab(
    space: CircleSpaceData,
    currentUserId: String,
    onToggleVote: (BucketListItem) -> Unit,
    onOpenCompleteItem: (BucketListItem) -> Unit,
    onOpenItemMemories: (BucketListItem) -> Unit,
    onOpenCreateBucketItem: () -> Unit
) {
    var showCompleted by remember { mutableStateOf<Boolean?>(null) }

    val filteredItems = remember(space.bucketList, showCompleted) {
        when (showCompleted) {
            null -> space.bucketList
            false -> space.bucketList.filter { !it.completed }
            true -> space.bucketList.filter { it.completed }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "bucket_filters") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = showCompleted == null, onClick = { showCompleted = null }, label = { Text("All") })
                FilterChip(selected = showCompleted == false, onClick = { showCompleted = false }, label = { Text("To Do") })
                FilterChip(selected = showCompleted == true, onClick = { showCompleted = true }, label = { Text("Completed") })
            }
        }

        if (filteredItems.isEmpty()) {
            item(key = "empty_bucket") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Checklist, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                        Text("Circle Bucket List", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Keep a permanent list of adventures to do together, vote on favorites, and add memory photos once completed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = onOpenCreateBucketItem) { Text("Suggest an Idea") }
                    }
                }
            }
        } else {
            items(filteredItems, key = { it.id }) { item ->
                val votedByMe = currentUserId in item.voteUids
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (item.completed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (item.completed) MaterialTheme.colorScheme.tertiaryContainer
                                else MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (item.completed) Icons.Rounded.CheckCircle
                                        else KithIcons.resolveIcon(item.categoryKey),
                                        contentDescription = null,
                                        tint = if (item.completed) MaterialTheme.colorScheme.onTertiaryContainer
                                        else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = item.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (item.completed) "Completed memory • By ${item.creatorName}"
                                    else "Suggested by ${item.creatorName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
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
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (!item.completionPhotoB64.isNullOrBlank()) {
                            Base64Photo(
                                base64 = item.completionPhotoB64,
                                contentDescription = item.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(175.dp)
                                    .clip(MaterialTheme.shapes.medium)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onToggleVote(item) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (votedByMe) "Voted (${item.voteUids.size})" else "Vote (${item.voteUids.size})")
                            }

                            if (!item.completed) {
                                Button(
                                    onClick = { onOpenCompleteItem(item) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Complete")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onOpenItemMemories(item) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Photos")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateCountdownSheet(
    isBusy: Boolean,
    onCreate: (title: String, category: CountdownCategory, targetDateMs: Long, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(CountdownCategory.CONCERT) }
    var targetEpochMs by remember {
        mutableLongStateOf(System.currentTimeMillis() + 14L * 86_400_000L)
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("New Shared Countdown", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("What are we counting down to?") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CountdownCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        leadingIcon = {
                            Icon(KithIcons.countdownIcon(cat.name), contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(cat.label) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Target Date", style = MaterialTheme.typography.labelMedium)
                    Text(formatShortDate(targetEpochMs), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
                OutlinedButton(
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
                ) {
                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick Date")
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Optional note") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { onCreate(title.trim(), category, targetEpochMs, note.trim()) },
                enabled = !isBusy && title.trim().length >= 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Add Countdown")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreatePollSheet(
    isBusy: Boolean,
    onCreate: (question: String, category: String, options: List<String>, allowMultiple: Boolean, deadlineEpochMs: Long) -> Unit,
    onDismiss: () -> Unit
) {
    var question by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Anything") }
    var allowMultiple by remember { mutableStateOf(false) }
    var deadlineHours by remember { mutableLongStateOf(24L) }
    val options = remember { mutableStateListOf("", "") }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Create Group Poll", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                label = { Text("Question (for literally anything)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                POLL_CATEGORIES.forEach { cat ->
                    FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                }
            }
            Text("Options", style = MaterialTheme.typography.titleSmall)
            options.forEachIndexed { idx, value ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { options[idx] = it },
                        label = { Text("Option ${idx + 1}") },
                        singleLine = true,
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
                OutlinedButton(onClick = { options.add("") }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Option")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Allow picking multiple options", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = allowMultiple, onCheckedChange = { allowMultiple = it })
            }

            Text("Voting Deadline", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1L to "1 hour", 24L to "24 hours", 72L to "3 days", 168L to "1 week", 0L to "No deadline").forEach { (hrs, label) ->
                    FilterChip(selected = deadlineHours == hrs, onClick = { deadlineHours = hrs }, label = { Text(label) })
                }
            }

            val cleanOptions = options.map { it.trim() }.filter { it.isNotBlank() }
            Button(
                onClick = {
                    val deadlineMs = if (deadlineHours <= 0L) 0L else System.currentTimeMillis() + deadlineHours * 3_600_000L
                    onCreate(question.trim(), category, cleanOptions, allowMultiple, deadlineMs)
                },
                enabled = !isBusy && question.trim().length >= 3 && cleanOptions.size >= 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Open Poll")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateBucketItemSheet(
    isBusy: Boolean,
    onCreate: (title: String, description: String, categoryKey: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var categoryKey by remember { mutableStateOf("spark") }
    val iconChoices = remember { KithIcons.clubOptions + KithIcons.avatarOptions.take(4) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Suggest Bucket List Idea", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Idea (e.g. Watch sunrise at the coast)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Details (optional)") },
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
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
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
            Button(
                onClick = { onCreate(title.trim(), description.trim(), categoryKey) },
                enabled = !isBusy && title.trim().length >= 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Add to Bucket List")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompleteBucketItemSheet(
    item: BucketListItem,
    isBusy: Boolean,
    onComplete: (note: String, photoUri: Uri?) -> Unit,
    onDismiss: () -> Unit
) {
    var note by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        photoUri = uri
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Complete \"${item.title}\"", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Memory note (how did it go?)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (photoUri != null) "Photo Selected (Change)" else "Attach Completion Photo")
            }
            Button(
                onClick = { onComplete(note.trim(), photoUri) },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Mark Completed")
            }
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
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("${item.title} • Photos", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it },
                label = { Text("Caption for new photo (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Memory Photo")
            }

            HorizontalDivider()

            when (photosState) {
                is UiState.Loading -> CircularProgressIndicator()
                is UiState.Error -> Text(photosState.message, color = MaterialTheme.colorScheme.error)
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
                                            .clip(MaterialTheme.shapes.medium)
                                    )
                                }
                            }
                            items(list, key = { it.id }) { p ->
                                Column(modifier = Modifier.width(150.dp)) {
                                    Base64Photo(
                                        base64 = p.photoB64,
                                        contentDescription = p.caption,
                                        modifier = Modifier
                                            .size(150.dp)
                                            .clip(MaterialTheme.shapes.medium)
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
