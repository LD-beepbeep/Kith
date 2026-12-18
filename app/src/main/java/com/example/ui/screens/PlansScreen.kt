package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.LocationHelper
import com.example.data.ResolvedLocation
import com.example.data.model.BucketListItem
import com.example.data.model.BucketPhoto
import com.example.data.model.ChatThread
import com.example.data.model.CircleCountdown
import com.example.data.model.CircleEvent
import com.example.data.model.CircleMember
import com.example.data.model.Club
import com.example.data.model.CountdownCategory
import com.example.data.model.EventCategory
import com.example.data.model.EventStatus
import com.example.data.model.GroupPoll
import com.example.data.model.RsvpStatus
import com.example.ui.CircleSpaceData
import com.example.ui.UiState
import com.example.ui.components.FriendAvatarBubble
import com.example.ui.components.formatEventDateTime
import com.example.ui.theme.KithIcons
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class PlansSection(val label: String) {
    CALENDAR("Calendar"),
    COUNTDOWNS("Countdowns"),
    POLLS("Polls"),
    BUCKET("Bucket List")
}

private enum class PlansFilter(val label: String) {
    ALL("All"),
    VOTING("Date Polls"),
    CONFIRMED("Confirmed")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlansScreen(
    space: CircleSpaceData,
    currentUserId: String,
    isBusy: Boolean,
    initialSection: PlansSection = PlansSection.CALENDAR,
    bucketPhotosState: UiState<List<BucketPhoto>>,
    syncedProposalLocation: ResolvedLocation?,
    onResolveProposalGps: () -> Unit,
    onClearProposalLocation: () -> Unit,
    onCreateEvent: (
        club: Club?,
        title: String,
        description: String,
        category: EventCategory,
        status: EventStatus,
        eventDateEpochMs: Long,
        proposedDateEpochs: List<Long>,
        locationName: String,
        latitude: Double?,
        longitude: Double?,
        checklistItems: List<String>
    ) -> Unit,
    onToggleDateVote: (CircleEvent, Long) -> Unit,
    onAddProposedDate: (CircleEvent, Long) -> Unit,
    onConfirmWinningDate: (CircleEvent, Long) -> Unit,
    onSyncEventGps: (CircleEvent) -> Unit,
    onSyncMyPinToEvent: (CircleEvent) -> Unit,
    onOpenOnCircleMap: () -> Unit,
    onShareEventToThread: (ChatThread, CircleEvent, String) -> Unit,
    onRsvp: (CircleEvent, RsvpStatus) -> Unit,
    onUpdateChecklist: (CircleEvent, List<String>) -> Unit,
    onCreatePoll: (question: String, category: String, options: List<String>, allowMultiple: Boolean, deadlineEpochMs: Long) -> Unit,
    onTogglePollVote: (GroupPoll, Int) -> Unit,
    onSharePollToThread: (ChatThread, GroupPoll) -> Unit,
    onCreateBucketItem: (title: String, description: String, categoryKey: String) -> Unit,
    onToggleBucketVote: (BucketListItem) -> Unit,
    onCompleteBucketItem: (BucketListItem, String, Uri?) -> Unit,
    onOpenBucketPhotos: (BucketListItem) -> Unit,
    onCloseBucketPhotos: () -> Unit,
    onAddBucketPhoto: (BucketListItem, String, Uri) -> Unit,
    onCreateCountdown: (title: String, category: CountdownCategory, targetDateEpochMs: Long, note: String) -> Unit,
    onDeleteCountdown: (CircleCountdown) -> Unit
) {
    val context = LocalContext.current
    var section by remember(initialSection) { mutableStateOf(initialSection) }

    var monthOffset by remember { mutableIntStateOf(0) }
    var selectedDayOfMonth by remember { mutableStateOf<Int?>(null) }
    var activeFilter by remember { mutableStateOf(PlansFilter.ALL) }

    var showCreateEvent by remember { mutableStateOf(false) }
    var showCreatePoll by remember { mutableStateOf(false) }
    var showCreateCountdown by remember { mutableStateOf(false) }
    var showCreateBucketItem by remember { mutableStateOf(false) }

    var checklistEvent by remember { mutableStateOf<CircleEvent?>(null) }
    var shareEvent by remember { mutableStateOf<CircleEvent?>(null) }
    var sharePoll by remember { mutableStateOf<GroupPoll?>(null) }
    var completeBucketTarget by remember { mutableStateOf<BucketListItem?>(null) }
    var memoriesBucketTarget by remember { mutableStateOf<BucketListItem?>(null) }

    var pendingGpsAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) pendingGpsAction?.invoke()
        pendingGpsAction = null
    }

    fun runWithCoarseLocation(action: () -> Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) action()
        else {
            pendingGpsAction = action
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                PlansSection.entries.forEachIndexed { idx, item ->
                    SegmentedButton(
                        selected = section == item,
                        onClick = { section = item },
                        shape = SegmentedButtonDefaults.itemShape(idx, PlansSection.entries.size)
                    ) {
                        Text(
                            text = item.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (section) {
                    PlansSection.CALENDAR -> {
                        CalendarSectionContent(
                            space = space,
                            currentUserId = currentUserId,
                            monthOffset = monthOffset,
                            selectedDayOfMonth = selectedDayOfMonth,
                            activeFilter = activeFilter,
                            onChangeMonth = { delta ->
                                monthOffset += delta
                                selectedDayOfMonth = null
                            },
                            onSelectDay = { selectedDayOfMonth = it },
                            onSelectFilter = { activeFilter = it },
                            onOpenCreateEvent = { showCreateEvent = true },
                            onToggleDateVote = onToggleDateVote,
                            onSuggestDate = { event ->
                                pickDateTime(context, event.eventDateEpochMs) { picked ->
                                    onAddProposedDate(event, picked)
                                }
                            },
                            onConfirmDate = onConfirmWinningDate,
                            onSyncEventGps = { event -> runWithCoarseLocation { onSyncEventGps(event) } },
                            onSyncMyPinHere = onSyncMyPinToEvent,
                            onOpenOnCircleMap = onOpenOnCircleMap,
                            onShareToChat = { shareEvent = it },
                            onRsvp = onRsvp,
                            onOpenChecklist = { checklistEvent = it }
                        )
                    }

                    PlansSection.COUNTDOWNS -> {
                        CountdownsTab(
                            space = space,
                            currentUserId = currentUserId,
                            onDeleteCountdown = onDeleteCountdown,
                            onOpenCreateCountdown = { showCreateCountdown = true }
                        )
                    }

                    PlansSection.POLLS -> {
                        PollsTab(
                            space = space,
                            currentUserId = currentUserId,
                            onToggleVote = onTogglePollVote,
                            onSharePollToChat = { sharePoll = it },
                            onOpenCreatePoll = { showCreatePoll = true }
                        )
                    }

                    PlansSection.BUCKET -> {
                        BucketListTab(
                            space = space,
                            currentUserId = currentUserId,
                            onToggleVote = onToggleBucketVote,
                            onOpenCompleteItem = { completeBucketTarget = it },
                            onOpenItemMemories = { item ->
                                memoriesBucketTarget = item
                                onOpenBucketPhotos(item)
                            },
                            onOpenCreateBucketItem = { showCreateBucketItem = true }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                when (section) {
                    PlansSection.CALENDAR -> showCreateEvent = true
                    PlansSection.COUNTDOWNS -> showCreateCountdown = true
                    PlansSection.POLLS -> showCreatePoll = true
                    PlansSection.BUCKET -> showCreateBucketItem = true
                }
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 16.dp)
                .testTag("create_event_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create in ${section.label}")
        }
    }

    if (showCreateEvent) {
        CreateEventSheet(
            clubs = space.clubs,
            members = space.members,
            isBusy = isBusy,
            syncedProposalLocation = syncedProposalLocation,
            onRequestGpsLocation = { runWithCoarseLocation { onResolveProposalGps() } },
            onCreate = { club, title, desc, cat, status, dateMs, proposedDates, loc, lat, lng, checklist ->
                onCreateEvent(club, title, desc, cat, status, dateMs, proposedDates, loc, lat, lng, checklist)
                showCreateEvent = false
            },
            onDismiss = {
                onClearProposalLocation()
                showCreateEvent = false
            }
        )
    }

    if (showCreateCountdown) {
        CreateCountdownSheet(
            isBusy = isBusy,
            onCreate = { title, cat, targetMs, note ->
                onCreateCountdown(title, cat, targetMs, note)
                showCreateCountdown = false
            },
            onDismiss = { showCreateCountdown = false }
        )
    }

    if (showCreatePoll) {
        CreatePollSheet(
            isBusy = isBusy,
            onCreate = { q, cat, opts, multi, deadline ->
                onCreatePoll(q, cat, opts, multi, deadline)
                showCreatePoll = false
            },
            onDismiss = { showCreatePoll = false }
        )
    }

    if (showCreateBucketItem) {
        CreateBucketItemSheet(
            isBusy = isBusy,
            onCreate = { title, desc, key ->
                onCreateBucketItem(title, desc, key)
                showCreateBucketItem = false
            },
            onDismiss = { showCreateBucketItem = false }
        )
    }

    completeBucketTarget?.let { target ->
        CompleteBucketItemSheet(
            item = target,
            isBusy = isBusy,
            onComplete = { note, uri ->
                onCompleteBucketItem(target, note, uri)
                completeBucketTarget = null
            },
            onDismiss = { completeBucketTarget = null }
        )
    }

    memoriesBucketTarget?.let { target ->
        val freshItem = space.bucketList.firstOrNull { it.id == target.id } ?: target
        BucketMemoriesSheet(
            item = freshItem,
            photosState = bucketPhotosState,
            isBusy = isBusy,
            onAddPhoto = { caption, uri -> onAddBucketPhoto(freshItem, caption, uri) },
            onDismiss = {
                memoriesBucketTarget = null
                onCloseBucketPhotos()
            }
        )
    }

    checklistEvent?.let { ev ->
        val latest = space.events.firstOrNull { it.id == ev.id } ?: ev
        ChecklistSheet(
            event = latest,
            myName = space.currentMember?.displayName ?: "Friend",
            onUpdateChecklist = { newList -> onUpdateChecklist(latest, newList) },
            onDismiss = { checklistEvent = null }
        )
    }

    shareEvent?.let { ev ->
        ShareToChatSheet(
            header = "Share \"${ev.title}\" to Chat",
            threads = space.threads,
            onSelectThread = { thread ->
                val dateSummary = if (ev.statusEnum() == EventStatus.PROPOSED) {
                    "${ev.proposedDateEpochs.size.coerceAtLeast(1)} date options"
                } else {
                    formatEventDateTime(ev.eventDateEpochMs)
                }
                onShareEventToThread(thread, ev, dateSummary)
                shareEvent = null
            },
            onDismiss = { shareEvent = null }
        )
    }

    sharePoll?.let { poll ->
        ShareToChatSheet(
            header = "Share Poll to Chat",
            threads = space.threads,
            onSelectThread = { thread ->
                onSharePollToThread(thread, poll)
                sharePoll = null
            },
            onDismiss = { sharePoll = null }
        )
    }
}

@Composable
private fun CalendarSectionContent(
    space: CircleSpaceData,
    currentUserId: String,
    monthOffset: Int,
    selectedDayOfMonth: Int?,
    activeFilter: PlansFilter,
    onChangeMonth: (Int) -> Unit,
    onSelectDay: (Int?) -> Unit,
    onSelectFilter: (PlansFilter) -> Unit,
    onOpenCreateEvent: () -> Unit,
    onToggleDateVote: (CircleEvent, Long) -> Unit,
    onSuggestDate: (CircleEvent) -> Unit,
    onConfirmDate: (CircleEvent, Long) -> Unit,
    onSyncEventGps: (CircleEvent) -> Unit,
    onSyncMyPinHere: (CircleEvent) -> Unit,
    onOpenOnCircleMap: () -> Unit,
    onShareToChat: (CircleEvent) -> Unit,
    onRsvp: (CircleEvent, RsvpStatus) -> Unit,
    onOpenChecklist: (CircleEvent) -> Unit
) {
    val displayCal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val monthTitle = remember(displayCal) {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(displayCal.time)
    }

    val confirmedDaysInMonth = remember(space.events, displayCal) {
        val targetYear = displayCal.get(Calendar.YEAR)
        val targetMonth = displayCal.get(Calendar.MONTH)
        space.events
            .filter { it.statusEnum() == EventStatus.CONFIRMED }
            .mapNotNull { ev ->
                val c = Calendar.getInstance().apply { timeInMillis = ev.eventDateEpochMs }
                if (c.get(Calendar.YEAR) == targetYear && c.get(Calendar.MONTH) == targetMonth) {
                    c.get(Calendar.DAY_OF_MONTH)
                } else null
            }.toSet()
    }

    val proposedDaysInMonth = remember(space.events, displayCal) {
        val targetYear = displayCal.get(Calendar.YEAR)
        val targetMonth = displayCal.get(Calendar.MONTH)
        space.events
            .filter { it.statusEnum() == EventStatus.PROPOSED }
            .flatMap { ev ->
                if (ev.proposedDateEpochs.isNotEmpty()) ev.proposedDateEpochs else listOf(ev.eventDateEpochMs)
            }
            .mapNotNull { epoch ->
                val c = Calendar.getInstance().apply { timeInMillis = epoch }
                if (c.get(Calendar.YEAR) == targetYear && c.get(Calendar.MONTH) == targetMonth) {
                    c.get(Calendar.DAY_OF_MONTH)
                } else null
            }.toSet()
    }

    val visibleEvents = remember(space.events, selectedDayOfMonth, activeFilter, displayCal) {
        val filteredByStatus = when (activeFilter) {
            PlansFilter.ALL -> space.events
            PlansFilter.VOTING -> space.events.filter { it.statusEnum() == EventStatus.PROPOSED }
            PlansFilter.CONFIRMED -> space.events.filter { it.statusEnum() == EventStatus.CONFIRMED }
        }
        if (selectedDayOfMonth == null) {
            filteredByStatus
        } else {
            val targetYear = displayCal.get(Calendar.YEAR)
            val targetMonth = displayCal.get(Calendar.MONTH)
            filteredByStatus.filter { ev ->
                val datesToCheck = if (ev.statusEnum() == EventStatus.PROPOSED && ev.proposedDateEpochs.isNotEmpty()) {
                    ev.proposedDateEpochs
                } else {
                    listOf(ev.eventDateEpochMs)
                }
                datesToCheck.any { epoch ->
                    val c = Calendar.getInstance().apply { timeInMillis = epoch }
                    c.get(Calendar.YEAR) == targetYear &&
                        c.get(Calendar.MONTH) == targetMonth &&
                        c.get(Calendar.DAY_OF_MONTH) == selectedDayOfMonth
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "calendar_card") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { onChangeMonth(-1) }) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month")
                        }
                        Text(text = monthTitle, style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { onChangeMonth(1) }) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month")
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    val firstDow = displayCal.get(Calendar.DAY_OF_WEEK) - 1
                    val daysInMonth = displayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
                    val rows = (firstDow + daysInMonth + 6) / 7

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (r in 0 until rows) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                for (c in 0 until 7) {
                                    val day = (r * 7 + c) - firstDow + 1
                                    if (day in 1..daysInMonth) {
                                        val hasConfirmed = day in confirmedDaysInMonth
                                        val hasProposed = day in proposedDaysInMonth
                                        val isSelected = selectedDayOfMonth == day
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clickable { onSelectDay(if (isSelected) null else day) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    hasConfirmed -> MaterialTheme.colorScheme.primaryContainer
                                                    hasProposed -> MaterialTheme.colorScheme.tertiaryContainer
                                                    else -> MaterialTheme.colorScheme.surface
                                                },
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Text(
                                                        text = "$day",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                        else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if ((hasConfirmed || hasProposed) && !isSelected) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(4.dp)
                                                                .background(
                                                                    if (hasConfirmed) MaterialTheme.colorScheme.primary
                                                                    else MaterialTheme.colorScheme.tertiary,
                                                                    CircleShape
                                                                )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Confirmed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).background(MaterialTheme.colorScheme.tertiary, CircleShape))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Voting Open", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item(key = "plans_filters") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlansFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { onSelectFilter(filter) },
                        label = { Text(filter.label) }
                    )
                }
            }
        }

        if (visibleEvents.isEmpty()) {
            item(key = "empty_events") {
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
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                        Text("Nothing on the Calendar Yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Propose an activity with multiple date options for friends to vote on, sync locations, and coordinate bring-lists.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = onOpenCreateEvent) {
                            Text("Propose an Activity")
                        }
                    }
                }
            }
        } else {
            items(visibleEvents, key = { it.id }) { event ->
                EventCard(
                    event = event,
                    currentUserId = currentUserId,
                    onToggleDateVote = { epoch -> onToggleDateVote(event, epoch) },
                    onSuggestDate = { onSuggestDate(event) },
                    onConfirmDate = { winningEpoch -> onConfirmDate(event, winningEpoch) },
                    onSyncEventGps = { onSyncEventGps(event) },
                    onSyncMyPinHere = { onSyncMyPinHere(event) },
                    onOpenOnCircleMap = onOpenOnCircleMap,
                    onShareToChat = { onShareToChat(event) },
                    onRsvp = { status -> onRsvp(event, status) },
                    onOpenChecklist = { onOpenChecklist(event) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventCard(
    event: CircleEvent,
    currentUserId: String,
    onToggleDateVote: (Long) -> Unit,
    onSuggestDate: () -> Unit,
    onConfirmDate: (Long) -> Unit,
    onSyncEventGps: () -> Unit,
    onSyncMyPinHere: () -> Unit,
    onOpenOnCircleMap: () -> Unit,
    onShareToChat: () -> Unit,
    onRsvp: (RsvpStatus) -> Unit,
    onOpenChecklist: () -> Unit
) {
    val context = LocalContext.current
    val cat = event.categoryEnum()
    val status = event.statusEnum()
    val isCreator = event.creatorId == currentUserId
    val myStatus = when (currentUserId) {
        in event.goingUids -> RsvpStatus.GOING
        in event.maybeUids -> RsvpStatus.MAYBE
        in event.declinedUids -> RsvpStatus.DECLINED
        else -> null
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.tertiaryContainer) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = KithIcons.resolveIcon(cat.iconKey),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (status == EventStatus.PROPOSED) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (status == EventStatus.PROPOSED) Icons.Rounded.HowToVote else Icons.Rounded.EventAvailable,
                                contentDescription = null,
                                tint = if (status == EventStatus.PROPOSED) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = status.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (status == EventStatus.PROPOSED) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
                if (!event.clubName.isNullOrBlank()) {
                    Text(
                        text = event.clubName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(text = event.title, style = MaterialTheme.typography.headlineSmall)

            if (status == EventStatus.CONFIRMED || event.proposedDateEpochs.isEmpty()) {
                Text(
                    text = formatEventDateTime(event.eventDateEpochMs),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (status == EventStatus.PROPOSED && event.proposedDateEpochs.isNotEmpty()) {
                val maxVotes = event.proposedDateEpochs.maxOfOrNull { event.votesForDate(it).size }?.coerceAtLeast(1) ?: 1
                val leadingEpoch = event.leadingProposedDateEpochMs() ?: event.eventDateEpochMs

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("VOTE ON BEST DATE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Tap dates you can make", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }

                        event.proposedDateEpochs.forEach { optionEpoch ->
                            val voters = event.votesForDate(optionEpoch)
                            val votedByMe = event.hasVotedForDate(optionEpoch, currentUserId)
                            val fraction = (voters.size.toFloat() / maxVotes.toFloat()).coerceIn(0f, 1f)

                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (votedByMe) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (votedByMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleDateVote(optionEpoch) }
                                    .testTag("date_vote_option_${optionEpoch}")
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
                                                Icon(Icons.Rounded.Check, contentDescription = "Voted", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                            }
                                            Text(text = formatEventDateTime(optionEpoch), style = MaterialTheme.typography.labelLarge)
                                        }
                                        Text(
                                            text = "${voters.size} ${if (voters.size == 1) "vote" else "votes"}",
                                            style = MaterialTheme.typography.labelMedium,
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

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = onSuggestDate, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Suggest Date")
                            }
                            if (isCreator) {
                                Button(
                                    onClick = { onConfirmDate(leadingEpoch) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("lock_winning_date_button")
                                ) {
                                    Text("Lock Top Date")
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        LocationHelper.openInMapsApp(context, event.latitude, event.longitude, event.locationName)
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Place, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = event.locationName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (event.latitude != null && event.longitude != null) "Coordinates synced • Tap for directions"
                                else "Tap to search in Maps",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (isCreator && event.latitude == null) {
                        TextButton(onClick = onSyncEventGps) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pin GPS")
                        }
                    }
                }
            }

            if (event.description.isNotBlank()) {
                Text(text = event.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = myStatus == RsvpStatus.GOING,
                    onClick = { onRsvp(RsvpStatus.GOING) },
                    label = { Text("Going (${event.goingUids.size})") },
                    leadingIcon = if (myStatus == RsvpStatus.GOING) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null
                )
                FilterChip(
                    selected = myStatus == RsvpStatus.MAYBE,
                    onClick = { onRsvp(RsvpStatus.MAYBE) },
                    label = { Text("Maybe (${event.maybeUids.size})") }
                )
                FilterChip(
                    selected = myStatus == RsvpStatus.DECLINED,
                    onClick = { onRsvp(RsvpStatus.DECLINED) },
                    label = { Text("Can't") }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onOpenChecklist) {
                    Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bring List (${event.checklistItems.size})")
                }
                OutlinedButton(onClick = onSyncMyPinHere) {
                    Icon(Icons.Rounded.PinDrop, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sync My Pin")
                }
                OutlinedButton(onClick = onOpenOnCircleMap) {
                    Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Map")
                }
                OutlinedButton(onClick = onShareToChat) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CreateEventSheet(
    clubs: List<Club>,
    members: List<CircleMember>,
    isBusy: Boolean,
    syncedProposalLocation: ResolvedLocation?,
    onRequestGpsLocation: () -> Unit,
    onCreate: (
        club: Club?,
        title: String,
        description: String,
        category: EventCategory,
        status: EventStatus,
        eventDateEpochMs: Long,
        proposedDateEpochs: List<Long>,
        locationName: String,
        latitude: Double?,
        longitude: Double?,
        checklistItems: List<String>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var locationName by remember { mutableStateOf("") }
    var syncedLat by remember { mutableStateOf<Double?>(null) }
    var syncedLng by remember { mutableStateOf<Double?>(null) }
    var selectedCategory by remember { mutableStateOf(EventCategory.DINNER) }
    var selectedClub by remember { mutableStateOf<Club?>(null) }
    var isPollMode by remember { mutableStateOf(true) }
    var checklistRaw by remember { mutableStateOf("Drinks, Snacks, Playlist") }

    val initialOpt1 = remember {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 2)
            set(Calendar.HOUR_OF_DAY, 19)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val initialOpt2 = remember {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 4)
            set(Calendar.HOUR_OF_DAY, 19)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    var fixedDateEpochMs by remember { mutableLongStateOf(initialOpt1) }
    val pollDates = remember { mutableStateListOf(initialOpt1, initialOpt2) }

    LaunchedEffect(syncedProposalLocation) {
        if (syncedProposalLocation != null) {
            locationName = syncedProposalLocation.label
            syncedLat = syncedProposalLocation.latitude
            syncedLng = syncedProposalLocation.longitude
        }
    }

    val friendSpots = remember(members) {
        members.filter { it.locationSharing && !it.locationLabel.isNullOrBlank() }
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
            Text("Propose an Activity", style = MaterialTheme.typography.headlineSmall)

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = isPollMode,
                    onClick = { isPollMode = true },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text("Vote on Dates") }
                SegmentedButton(
                    selected = !isPollMode,
                    onClick = { isPollMode = false },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text("Set Exact Date") }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Activity Title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_title_input")
            )

            OutlinedTextField(
                value = locationName,
                onValueChange = {
                    locationName = it
                    syncedLat = null
                    syncedLng = null
                },
                label = { Text("Spot / Neighborhood") },
                trailingIcon = {
                    IconButton(onClick = onRequestGpsLocation, enabled = !isBusy) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = "Sync GPS location")
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_location_input")
            )

            if (friendSpots.isNotEmpty()) {
                Text("Or pick a friend's live pin:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(friendSpots, key = { it.userId }) { friend ->
                        FilterChip(
                            selected = locationName == friend.locationLabel,
                            onClick = {
                                locationName = friend.locationLabel.orEmpty()
                                syncedLat = friend.latitude
                                syncedLng = friend.longitude
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = KithIcons.resolveIcon(friend.avatarEmoji),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(friend.locationLabel.orEmpty()) }
                        )
                    }
                }
            }

            Text("Category", style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                EventCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        leadingIcon = {
                            Icon(
                                imageVector = KithIcons.resolveIcon(cat.iconKey),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(cat.label) }
                    )
                }
            }

            if (isPollMode) {
                Text("Candidate Dates (${pollDates.size}/6)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    pollDates.forEach { epoch ->
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatEventDateTime(epoch),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if (pollDates.size > 1) {
                                    IconButton(onClick = { pollDates.remove(epoch) }, modifier = Modifier.size(48.dp)) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove date", modifier = Modifier.size(16.dp))
                                    }
                                } else {
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                            }
                        }
                    }
                }
                if (pollDates.size < 6) {
                    OutlinedButton(
                        onClick = {
                            pickDateTime(context, pollDates.lastOrNull() ?: initialOpt1) { picked ->
                                if (picked !in pollDates) {
                                    pollDates.add(picked)
                                    pollDates.sort()
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Candidate Date & Time")
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("When", style = MaterialTheme.typography.labelMedium)
                        Text(formatEventDateTime(fixedDateEpochMs), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    OutlinedButton(onClick = { pickDateTime(context, fixedDateEpochMs) { fixedDateEpochMs = it } }) {
                        Text("Pick Date & Time")
                    }
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Details or vibe note (optional)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = checklistRaw,
                onValueChange = { checklistRaw = it },
                label = { Text("Bring List items (comma-separated)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (clubs.isNotEmpty()) {
                Text("For Club (optional)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = selectedClub == null, onClick = { selectedClub = null }, label = { Text("All Friends") })
                    clubs.forEach { club ->
                        FilterChip(
                            selected = selectedClub?.id == club.id,
                            onClick = { selectedClub = club },
                            leadingIcon = {
                                Icon(KithIcons.resolveIcon(club.emoji), contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(club.name) }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val items = checklistRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(30)
                    val status = if (isPollMode) EventStatus.PROPOSED else EventStatus.CONFIRMED
                    val proposedList = if (isPollMode) pollDates.toList() else emptyList()
                    val primaryDate = if (isPollMode) (pollDates.firstOrNull() ?: initialOpt1) else fixedDateEpochMs
                    onCreate(selectedClub, title, description, selectedCategory, status, primaryDate, proposedList, locationName, syncedLat, syncedLng, items)
                },
                enabled = !isBusy && title.trim().length >= 2 && locationName.trim().isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("create_event_submit_button")
            ) {
                Text(if (isPollMode) "Launch Date Poll" else "Add to Shared Calendar")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShareToChatSheet(
    header: String,
    threads: List<ChatThread>,
    onSelectThread: (ChatThread) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(header, style = MaterialTheme.typography.headlineSmall)
            if (threads.isEmpty()) {
                Text(
                    text = "Open a DM, Group, or Club chat first.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                threads.forEach { thread ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectThread(thread) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FriendAvatarBubble(iconKey = thread.emoji, size = 38.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(thread.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${thread.memberUids.size} members",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send to ${thread.title}")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChecklistSheet(
    event: CircleEvent,
    myName: String,
    onUpdateChecklist: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var newItemText by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Bring List • ${event.title}", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Tap an item to claim it with your name, or add something needed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (event.checklistItems.isEmpty()) {
                Text("Nothing on the bring list yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                event.checklistItems.forEachIndexed { idx, item ->
                    val claimedByMe = item.endsWith("• $myName")
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (item.contains("•")) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val updated = event.checklistItems.toMutableList()
                                val baseName = item.substringBefore("•").trim()
                                updated[idx] = if (claimedByMe) baseName else "$baseName • $myName"
                                onUpdateChecklist(updated)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = if (claimedByMe) "Claimed" else if (item.contains("•")) "Taken" else "Tap to claim",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newItemText,
                    onValueChange = { newItemText = it },
                    placeholder = { Text("Add item (e.g. Film camera)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (newItemText.isNotBlank()) {
                            onUpdateChecklist(event.checklistItems + newItemText.trim())
                            newItemText = ""
                        }
                    },
                    enabled = newItemText.isNotBlank()
                ) { Text("Add") }
            }
        }
    }
}

private fun pickDateTime(
    context: android.content.Context,
    initialEpochMs: Long,
    onPicked: (Long) -> Unit
) {
    val initialCal = Calendar.getInstance().apply {
        if (initialEpochMs > 0L) timeInMillis = initialEpochMs
    }
    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            TimePickerDialog(
                context,
                { _, hourOfDay, minute ->
                    val picked = Calendar.getInstance().apply {
                        set(Calendar.YEAR, year)
                        set(Calendar.MONTH, month)
                        set(Calendar.DAY_OF_MONTH, dayOfMonth)
                        set(Calendar.HOUR_OF_DAY, hourOfDay)
                        set(Calendar.MINUTE, minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    onPicked(picked)
                },
                initialCal.get(Calendar.HOUR_OF_DAY),
                initialCal.get(Calendar.MINUTE),
                false
            ).show()
        },
        initialCal.get(Calendar.YEAR),
        initialCal.get(Calendar.MONTH),
        initialCal.get(Calendar.DAY_OF_MONTH)
    ).show()
}
