package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.ui.draw.clipToBounds

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PinDrop
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.CalendarBusyBlock
import com.example.data.ChecklistTemplate
import com.example.data.DeviceCalendarEvent
import com.example.data.DeviceContextHelper
import com.example.data.EventRecurrence
import com.example.data.PlanDraft
import com.example.data.PlanTemplates
import com.example.data.RecurrenceHelper
import com.example.data.ResolvedLocation
import com.example.data.TravelTimeHelper
import java.util.UUID
import com.example.data.WeatherForecast
import com.example.data.model.BucketListItem
import com.example.data.model.BucketPhoto
import com.example.data.model.ChatThread
import com.example.data.model.CircleCountdown
import com.example.data.model.CircleEvent
import com.example.data.model.CircleMember
import com.example.data.model.CountdownCategory
import com.example.data.model.DebtBalance
import com.example.data.model.EventCategory
import com.example.data.model.EventStatus
import com.example.data.model.GroupPoll
import com.example.data.model.PlanExpense
import com.example.data.model.RsvpStatus
import com.example.ui.CircleSpaceData
import com.example.ui.UiState
import com.example.ui.components.Base64Photo
import com.example.ui.components.DebtSummaryBanner
import com.example.ui.components.DebtsTabContent
import com.example.ui.components.EventCameraRollSheet
import com.example.ui.components.FriendAvatarBubble
import com.example.ui.components.KithEmptyState
import com.example.ui.components.KithPillTabBar
import com.example.ui.components.KithPrimaryButton
import com.example.ui.components.KithSecondaryButton
import com.example.ui.components.KithSurfaceCard
import com.example.ui.components.KithTabOption
import com.example.ui.components.KithTextField
import com.example.ui.components.KithTonalPill
import com.example.ui.components.LocationSearchField
import com.example.ui.components.MemoryBridgeSheet
import com.example.ui.components.SplitTheBillSection
import com.example.ui.components.WeatherBadgePill
import com.example.ui.components.computeDebtBalances
import com.example.ui.components.formatCents
import com.example.ui.components.formatEventDateTime
import com.example.ui.theme.KithIcons
import com.example.ui.theme.LocalKithBottomNavPadding
import com.example.ui.theme.LocalKithExtendedColors
import com.example.ui.theme.LocalKithReducedMotion
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class PlansSection(val label: String) {
    CALENDAR("Calendar"),
    DEBTS("Debts"),
    COUNTDOWNS("Countdowns"),
    POLLS("Polls"),
    BUCKET("Bucket list")
}

private enum class PlansFilter(val label: String) {
    ALL("All"),
    VOTING("Voting"),
    CONFIRMED("Confirmed")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlansScreen(
    space: CircleSpaceData,
    currentUserId: String,
    weatherByKey: Map<String, WeatherForecast>,
    busyBlocks: List<CalendarBusyBlock>,
    personalCalendarEvents: List<DeviceCalendarEvent> = emptyList(),
    showPersonalCalendar: Boolean = false,
    onSetShowPersonalCalendar: (Boolean) -> Unit = {},
    isBusy: Boolean,
    initialSection: PlansSection = PlansSection.CALENDAR,
    bucketPhotosState: UiState<List<BucketPhoto>>,
    syncedProposalLocation: ResolvedLocation?,
    onResolveProposalGps: () -> Unit,
    onClearProposalLocation: () -> Unit,
    onCreateEvent: (
        linkedThread: ChatThread?,
        title: String,
        description: String,
        category: EventCategory,
        status: EventStatus,
        eventDateEpochMs: Long,
        proposedDateEpochs: List<Long>,
        locationName: String,
        latitude: Double?,
        longitude: Double?,
        checklistItems: List<String>,
        recurrenceRule: String,
        invitedUids: List<String>
    ) -> Unit,
    onEditEvent: (eventId: String, title: String, description: String, category: EventCategory, locationName: String, recurrenceRule: String) -> Unit,
    onDeleteEvent: (eventId: String) -> Unit,
    onWrapUpEventMemory: (event: CircleEvent, note: String, photoUri: Uri?, shareToFeed: Boolean) -> Unit,
    onToggleDateVote: (CircleEvent, Long) -> Unit,
    onAddProposedDate: (CircleEvent, Long) -> Unit,
    onConfirmWinningDate: (CircleEvent, Long) -> Unit,
    onSyncEventGps: (CircleEvent) -> Unit,
    onSyncMyPinToEvent: (CircleEvent) -> Unit,
    onOpenOnCircleMap: () -> Unit,
    onShareEventToThread: (ChatThread, CircleEvent, String) -> Unit,
    onRsvp: (CircleEvent, RsvpStatus) -> Unit,
    onUpdateChecklist: (CircleEvent, List<String>) -> Unit,
    onCreatePoll: (question: String, category: String, options: List<String>, allowMultiple: Boolean, deadlineEpochMs: Long, linkedThread: ChatThread?) -> Unit,
    onEditPoll: (pollId: String, question: String, category: String) -> Unit,
    onDeletePoll: (pollId: String) -> Unit,
    onTogglePollVote: (GroupPoll, Int) -> Unit,
    onSharePollToThread: (ChatThread, GroupPoll) -> Unit,
    onCreateBucketItem: (title: String, description: String, categoryKey: String, locationName: String?, linkedThread: ChatThread?) -> Unit,
    onEditBucketItem: (itemId: String, title: String, description: String, categoryKey: String) -> Unit,
    onDeleteBucketItem: (itemId: String) -> Unit,
    onToggleBucketVote: (BucketListItem) -> Unit,
    onCompleteBucketItemWithMemory: (BucketListItem, String, Uri?, Boolean) -> Unit,
    onOpenBucketPhotos: (BucketListItem) -> Unit,
    onCloseBucketPhotos: () -> Unit,
    onAddBucketPhoto: (BucketListItem, String, Uri) -> Unit,
    onCreateCountdown: (title: String, category: CountdownCategory, targetDateEpochMs: Long, note: String, linkedThread: ChatThread?) -> Unit,
    onEditCountdown: (countdownId: String, title: String, category: CountdownCategory, note: String) -> Unit,
    onDeleteCountdown: (CircleCountdown) -> Unit,
    defaultTravelMode: String = "WALK",
    onUpdateEventExpenses: (CircleEvent, List<PlanExpense>, String?) -> Unit = { _, _, _ -> },
    onSettleDebt: (DebtBalance) -> Unit = {},
    onSendDebtReminder: (DebtBalance) -> Unit = {},
    onSendExpenseReminder: (event: CircleEvent, recipientUid: String, recipientName: String, amountCents: Long, expenseTitle: String) -> Unit = { _, _, _, _, _ -> },
    planDraft: PlanDraft? = null,
    onSavePlanDraft: (PlanDraft) -> Unit = {},
    onClearPlanDraft: () -> Unit = {},
    customTemplates: List<ChecklistTemplate> = emptyList(),
    onSaveCustomTemplate: (ChecklistTemplate) -> Unit = {},
    onDeleteCustomTemplate: (String) -> Unit = {},
    onStartDm: (CircleMember) -> Unit = {},
    prefillEventDraft: PlanDraft? = null,
    onConsumePrefillEventDraft: () -> Unit = {},
    onAddEventCameraRollShot: (CircleEvent, String, Uri) -> Unit = { _, _, _ -> },
    onDeleteEventCameraRollShot: (String) -> Unit = {},
    onUpdateEventItinerary: (CircleEvent, List<com.example.data.model.TripItineraryStop>) -> Unit = { _, _ -> },
    onSendOnMyWayPing: (CircleEvent, String?) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val reducedMotion = LocalKithReducedMotion.current
    val isAdmin = space.circle.isAdmin(currentUserId)
    val isFamily = space.circle.isFamily()
    var section by remember(initialSection) { mutableStateOf(initialSection) }

    var showMonthGrid by remember { mutableStateOf(true) }
    var calendarExpanded by remember { mutableStateOf(true) }
    var monthOffset by remember { mutableIntStateOf(0) }
    var weekOffset by remember { mutableIntStateOf(0) }
    var selectedDayKey by remember { mutableStateOf<String?>(null) }
    var activeFilter by remember { mutableStateOf(PlansFilter.ALL) }
    var planSearchQuery by remember { mutableStateOf("") }
    var duplicateDraftOverride by remember { mutableStateOf<PlanDraft?>(null) }

    var showCreateEvent by remember { mutableStateOf(false) }

    LaunchedEffect(prefillEventDraft) {
        if (prefillEventDraft != null) {
            section = PlansSection.CALENDAR
            duplicateDraftOverride = prefillEventDraft
            showCreateEvent = true
            onConsumePrefillEventDraft()
        }
    }
    var showCreatePoll by remember { mutableStateOf(false) }
    var showCreateCountdown by remember { mutableStateOf(false) }
    var showCreateBucketItem by remember { mutableStateOf(false) }
    var cameraRollEvent by remember { mutableStateOf<CircleEvent?>(null) }
    var itineraryEvent by remember { mutableStateOf<CircleEvent?>(null) }

    var editingEvent by remember { mutableStateOf<CircleEvent?>(null) }
    var deletingEvent by remember { mutableStateOf<CircleEvent?>(null) }
    var wrapUpEvent by remember { mutableStateOf<CircleEvent?>(null) }

    var checklistEvent by remember { mutableStateOf<CircleEvent?>(null) }
    var shareEvent by remember { mutableStateOf<CircleEvent?>(null) }
    var sharePoll by remember { mutableStateOf<GroupPoll?>(null) }
    var completeBucketTarget by remember { mutableStateOf<BucketListItem?>(null) }
    var memoriesBucketTarget by remember { mutableStateOf<BucketListItem?>(null) }

    var pendingGpsAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) pendingGpsAction?.invoke()
        pendingGpsAction = null
    }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onSetShowPersonalCalendar(granted)
    }

    fun runWithCoarseLocation(action: () -> Unit) {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (fineGranted || coarseGranted) action()
        else {
            pendingGpsAction = action
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                KithPillTabBar(
                    options = PlansSection.entries.map { sec ->
                        val label = when {
                            isFamily && sec == PlansSection.CALENDAR -> "Family"
                            else -> sec.label
                        }
                        KithTabOption(sec, label)
                    },
                    selected = section,
                    onSelect = { section = it },
                    scrollable = true,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
            HorizontalDivider(
                thickness = 0.6.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )

            AnimatedContent(
                targetState = section,
                transitionSpec = {
                    val dur = if (reducedMotion) 0 else 115
                    fadeIn(tween(dur)) togetherWith fadeOut(tween(dur))
                },
                label = "plans_section_transition",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
            ) { activeSection ->
                when (activeSection) {
                    PlansSection.CALENDAR -> {
                        CalendarSectionContent(
                            space = space,
                            currentUserId = currentUserId,
                            isAdmin = isAdmin,
                            weatherByKey = weatherByKey,
                            busyBlocks = busyBlocks,
                            personalCalendarEvents = personalCalendarEvents,
                            showPersonalCalendar = showPersonalCalendar,
                            onEnablePersonalCalendar = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.READ_CALENDAR
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) onSetShowPersonalCalendar(true)
                                else calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                            },
                            showMonthGrid = showMonthGrid,
                            calendarExpanded = calendarExpanded,
                            onToggleCalendarExpanded = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                calendarExpanded = !calendarExpanded
                            },
                            onToggleCalendarMode = {
                                showMonthGrid = !showMonthGrid
                                calendarExpanded = true
                            },
                            onJumpToToday = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                monthOffset = 0
                                weekOffset = 0
                                selectedDayKey = DeviceContextHelper.dayKeyForEpoch(System.currentTimeMillis())
                                calendarExpanded = true
                            },
                            monthOffset = monthOffset,
                            weekOffset = weekOffset,
                            selectedDayKey = selectedDayKey,
                            activeFilter = activeFilter,
                            searchQuery = planSearchQuery,
                            onSearchQueryChange = { planSearchQuery = it },
                            onChangeMonth = { delta ->
                                monthOffset += delta
                                selectedDayKey = null
                            },
                            onChangeWeek = { delta ->
                                weekOffset += delta
                                selectedDayKey = null
                            },
                            onSelectDayKey = { selectedDayKey = it },
                            onSelectFilter = { activeFilter = it },
                            onOpenCreateEvent = {
                                duplicateDraftOverride = null
                                showCreateEvent = true
                            },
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
                            onOpenChecklist = { checklistEvent = it },
                            onEditEvent = { editingEvent = it },
                            onDeleteEvent = { deletingEvent = it },
                            onWrapUpMemory = { wrapUpEvent = it },
                            onSaveEventAsTemplate = { ev ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val tpl = ChecklistTemplate(
                                    id = "custom_${UUID.randomUUID().toString().take(8)}",
                                    label = ev.title.take(32),
                                    iconKey = ev.categoryEnum().iconKey,
                                    items = ev.checklistItems,
                                    defaultTitle = ev.title,
                                    defaultCategory = ev.category,
                                    isCustom = true
                                )
                                onSaveCustomTemplate(tpl)
                            },
                            onDuplicateEvent = { ev ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                duplicateDraftOverride = PlanDraft(
                                    title = ev.title,
                                    description = ev.description,
                                    locationName = ev.locationName,
                                    latitude = ev.latitude,
                                    longitude = ev.longitude,
                                    categoryName = ev.category,
                                    isPollMode = ev.statusEnum() == EventStatus.PROPOSED,
                                    fixedDateMs = ev.eventDateEpochMs,
                                    checklistRaw = ev.checklistItems.joinToString(", "),
                                    recurrenceRule = ev.recurrenceRule,
                                    linkedThreadId = ev.threadId
                                )
                                showCreateEvent = true
                            },
                            defaultTravelMode = defaultTravelMode,
                            onUpdateEventExpenses = onUpdateEventExpenses,
                            onSettleDebt = onSettleDebt,
                            onSendDebtReminder = onSendDebtReminder,
                            onSendExpenseReminder = onSendExpenseReminder,
                            onOpenDebtsHistory = { section = PlansSection.DEBTS },
                            onOpenCameraRoll = { cameraRollEvent = it },
                            onOpenItinerary = { itineraryEvent = it },
                            onSendOnMyWayPing = onSendOnMyWayPing,
                            onQuickAddShoppingItem = { itemText ->
                                onCreateBucketItem(itemText, "Family shopping list", "groceries", null, null)
                            },
                            onOpenShoppingList = { section = PlansSection.BUCKET }
                        )
                    }

                    PlansSection.DEBTS -> {
                        DebtsTabContent(
                            events = space.events,
                            members = space.members,
                            currentUserId = currentUserId,
                            bottomNavPadding = LocalKithBottomNavPadding.current,
                            onUpdateEventExpenses = onUpdateEventExpenses,
                            onSettleDebt = onSettleDebt,
                            onSendDebtReminder = onSendDebtReminder,
                            onSendExpenseReminder = onSendExpenseReminder
                        )
                    }

                    PlansSection.COUNTDOWNS -> {
                        CountdownsTab(
                            space = space,
                            currentUserId = currentUserId,
                            isAdmin = isAdmin,
                            onEditCountdown = onEditCountdown,
                            onDeleteCountdown = onDeleteCountdown,
                            onOpenCreateCountdown = { showCreateCountdown = true },
                            onMessageMember = onStartDm
                        )
                    }

                    PlansSection.POLLS -> {
                        PollsTab(
                            space = space,
                            currentUserId = currentUserId,
                            isAdmin = isAdmin,
                            onToggleVote = onTogglePollVote,
                            onEditPoll = onEditPoll,
                            onDeletePoll = onDeletePoll,
                            onSharePollToChat = { sharePoll = it },
                            onOpenCreatePoll = { showCreatePoll = true }
                        )
                    }

                    PlansSection.BUCKET -> {
                        BucketListTab(
                            space = space,
                            currentUserId = currentUserId,
                            isAdmin = isAdmin,
                            weatherByKey = weatherByKey,
                            onToggleVote = onToggleBucketVote,
                            onOpenCompleteItem = { completeBucketTarget = it },
                            onEditItem = onEditBucketItem,
                            onDeleteItem = onDeleteBucketItem,
                            onOpenItemMemories = { item ->
                                memoriesBucketTarget = item
                                onOpenBucketPhotos(item)
                            },
                            onOpenCreateBucketItem = { showCreateBucketItem = true },
                            onQuickAddShoppingItem = { itemText ->
                                onCreateBucketItem(itemText, "Shopping list", "groceries", null, null)
                            },
                            isFamily = isFamily
                        )
                    }
                }
            }
        }

        val fabBottomPad = LocalKithBottomNavPadding.current + 14.dp
        if (section != PlansSection.DEBTS) {
            FloatingActionButton(
                onClick = {
                    when (section) {
                        PlansSection.CALENDAR -> showCreateEvent = true
                        PlansSection.COUNTDOWNS -> showCreateCountdown = true
                        PlansSection.POLLS -> showCreatePoll = true
                        PlansSection.BUCKET -> showCreateBucketItem = true
                        PlansSection.DEBTS -> Unit
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = fabBottomPad)
                    .testTag("create_event_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create in ${section.label}")
            }
        }
    }

    if (showCreateEvent) {
        CreateEventSheet(
            groupThreads = space.groupThreads,
            members = space.members,
            currentUserId = currentUserId,
            isBusy = isBusy,
            initialDraft = duplicateDraftOverride ?: planDraft,
            isDuplicate = duplicateDraftOverride != null,
            customTemplates = customTemplates,
            onSaveCustomTemplate = onSaveCustomTemplate,
            onDeleteCustomTemplate = onDeleteCustomTemplate,
            syncedProposalLocation = syncedProposalLocation,
            onRequestGpsLocation = { runWithCoarseLocation { onResolveProposalGps() } },
            onSaveDraft = onSavePlanDraft,
            onDiscardDraft = {
                duplicateDraftOverride = null
                onClearPlanDraft()
            },
            onCreate = { group, title, desc, cat, status, dateMs, proposedDates, loc, lat, lng, checklist, recurrence, invited ->
                onCreateEvent(group, title, desc, cat, status, dateMs, proposedDates, loc, lat, lng, checklist, recurrence, invited)
                duplicateDraftOverride = null
                showCreateEvent = false
            },
            onDismiss = {
                onClearProposalLocation()
                duplicateDraftOverride = null
                showCreateEvent = false
            }
        )
    }

    editingEvent?.let { target ->
        EditEventSheet(
            event = target,
            onSave = { title, desc, cat, loc, recurrence ->
                onEditEvent(target.id, title, desc, cat, loc, recurrence)
                editingEvent = null
            },
            onDismiss = { editingEvent = null }
        )
    }

    deletingEvent?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingEvent = null },
            title = { Text("Delete plan?") },
            text = { Text("Remove \"${target.title}\" from the shared calendar.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteEvent(target.id)
                    deletingEvent = null
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingEvent = null }) { Text("Cancel") }
            }
        )
    }

    wrapUpEvent?.let { target ->
        MemoryBridgeSheet(
            headline = "Wrap up \"${target.title}\"",
            subtitle = "Save a photo and note to remember this hangout.",
            linkedGroupTitle = target.threadTitle,
            isBusy = isBusy,
            onSaveMemory = { note, uri, shareToFeed ->
                onWrapUpEventMemory(target, note, uri, shareToFeed)
            },
            onDismiss = { wrapUpEvent = null }
        )
    }

    if (showCreateCountdown) {
        CreateCountdownSheet(
            groupThreads = space.groupThreads,
            isBusy = isBusy,
            onCreate = { title, cat, targetMs, note, group ->
                onCreateCountdown(title, cat, targetMs, note, group)
                showCreateCountdown = false
            },
            onDismiss = { showCreateCountdown = false }
        )
    }

    if (showCreatePoll) {
        CreatePollSheet(
            groupThreads = space.groupThreads,
            isBusy = isBusy,
            onCreate = { q, cat, opts, multi, deadline, group ->
                onCreatePoll(q, cat, opts, multi, deadline, group)
                showCreatePoll = false
            },
            onDismiss = { showCreatePoll = false }
        )
    }

    if (showCreateBucketItem) {
        CreateBucketItemSheet(
            groupThreads = space.groupThreads,
            isBusy = isBusy,
            onCreate = { title, desc, key, location, group ->
                onCreateBucketItem(title, desc, key, location, group)
                showCreateBucketItem = false
            },
            onDismiss = { showCreateBucketItem = false }
        )
    }

    completeBucketTarget?.let { target ->
        MemoryBridgeSheet(
            headline = "Complete \"${target.title}\"",
            subtitle = "Add a photo and memory note to mark this done.",
            linkedGroupTitle = target.threadTitle,
            isBusy = isBusy,
            onSaveMemory = { note, uri, shareToFeed ->
                onCompleteBucketItemWithMemory(target, note, uri, shareToFeed)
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

    cameraRollEvent?.let { ev ->
        val latest = space.events.firstOrNull { it.id == ev.id } ?: ev
        val rollPhotos = remember(space.collectionPhotos, latest.id, currentUserId) {
            if (!latest.canView(currentUserId)) emptyList()
            else space.collectionPhotos.filter { it.linkedEventId == latest.id }
        }
        val membersById = remember(space.members) { space.members.associateBy { it.userId } }
        EventCameraRollSheet(
            event = latest,
            photos = rollPhotos,
            membersById = membersById,
            currentUserId = currentUserId,
            isBusy = isBusy,
            onAddShot = { caption, uri -> onAddEventCameraRollShot(latest, caption, uri) },
            onDeleteShot = onDeleteEventCameraRollShot,
            onDismiss = { cameraRollEvent = null }
        )
    }

    itineraryEvent?.let { ev ->
        val latest = space.events.firstOrNull { it.id == ev.id } ?: ev
        com.example.ui.components.TripItinerarySheet(
            event = latest,
            currentUserId = currentUserId,
            onSaveStops = { stops -> onUpdateEventItinerary(latest, stops) },
            onDismiss = { itineraryEvent = null }
        )
    }

    shareEvent?.let { ev ->
        ShareToChatSheet(
            header = "Share \"${ev.title}\"",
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
            header = "Share poll",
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
    isAdmin: Boolean,
    weatherByKey: Map<String, WeatherForecast>,
    busyBlocks: List<CalendarBusyBlock>,
    personalCalendarEvents: List<DeviceCalendarEvent>,
    showPersonalCalendar: Boolean,
    onEnablePersonalCalendar: () -> Unit,
    showMonthGrid: Boolean,
    calendarExpanded: Boolean,
    onToggleCalendarExpanded: () -> Unit,
    onToggleCalendarMode: () -> Unit,
    onJumpToToday: () -> Unit,
    monthOffset: Int,
    weekOffset: Int,
    selectedDayKey: String?,
    activeFilter: PlansFilter,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onChangeMonth: (Int) -> Unit,
    onChangeWeek: (Int) -> Unit,
    onSelectDayKey: (String?) -> Unit,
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
    onOpenChecklist: (CircleEvent) -> Unit,
    onEditEvent: (CircleEvent) -> Unit,
    onDeleteEvent: (CircleEvent) -> Unit,
    onWrapUpMemory: (CircleEvent) -> Unit,
    onSaveEventAsTemplate: (CircleEvent) -> Unit,
    onDuplicateEvent: (CircleEvent) -> Unit,
    defaultTravelMode: String,
    onUpdateEventExpenses: (CircleEvent, List<PlanExpense>, String?) -> Unit,
    onSettleDebt: (DebtBalance) -> Unit,
    onSendDebtReminder: (DebtBalance) -> Unit,
    onSendExpenseReminder: (CircleEvent, String, String, Long, String) -> Unit,
    onOpenDebtsHistory: () -> Unit = {},
    onOpenCameraRoll: (CircleEvent) -> Unit = {},
    onOpenItinerary: (CircleEvent) -> Unit = {},
    onSendOnMyWayPing: (CircleEvent, String?) -> Unit = { _, _ -> },
    onQuickAddShoppingItem: (String) -> Unit = {},
    onOpenShoppingList: () -> Unit = {}
) {
    val extColors = LocalKithExtendedColors.current
    val membersById = remember(space.members) { space.members.associateBy { it.userId } }
    val debtBalances = remember(space.events, currentUserId, membersById) {
        computeDebtBalances(space.events, currentUserId, membersById)
    }
    val myCoords = remember(space.currentMember) {
        val m = space.currentMember
        val lat = m?.latitude ?: m?.homeLat
        val lng = m?.longitude ?: m?.homeLng
        if (lat != null && lng != null) lat to lng else null
    }
    val isFamily = space.circle.isFamily()
    val confirmedCount = remember(space.events) {
        space.events.count { it.statusEnum() == EventStatus.CONFIRMED && !it.wrappedUp }
    }
    val votingCount = remember(space.events) {
        space.events.count { it.statusEnum() == EventStatus.PROPOSED && !it.wrappedUp }
    }
    val busyDayKeys = remember(busyBlocks, personalCalendarEvents) {
        (busyBlocks.map { it.dayKey } + personalCalendarEvents.map { it.dayKey }).toSet()
    }
    val visiblePersonalEvents = remember(personalCalendarEvents, selectedDayKey) {
        if (selectedDayKey != null) {
            personalCalendarEvents.filter { it.dayKey == selectedDayKey }.take(12)
        } else {
            val now = System.currentTimeMillis()
            val nextWeek = now + 7L * 86_400_000L
            personalCalendarEvents.filter { it.endMs >= now && it.startMs <= nextWeek }.take(6)
        }
    }
    val confirmedDayKeys = remember(space.events, monthOffset) {
        val baseCal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
        val keys = mutableSetOf<String>()
        for (ev in space.events) {
            if (ev.statusEnum() != EventStatus.CONFIRMED || ev.eventDateEpochMs <= 0L) continue
            keys.add(DeviceContextHelper.dayKeyForEpoch(ev.eventDateEpochMs))
            for (offset in -1..1) {
                val c = (baseCal.clone() as Calendar).apply { add(Calendar.MONTH, offset) }
                val y = c.get(Calendar.YEAR)
                val m = c.get(Calendar.MONTH)
                RecurrenceHelper.occursInMonth(ev, y, m).forEach { dom ->
                    val dc = Calendar.getInstance().apply {
                        clear()
                        set(y, m, dom, 12, 0, 0)
                    }
                    keys.add(DeviceContextHelper.dayKeyForEpoch(dc.timeInMillis))
                }
            }
        }
        keys
    }
    val proposedDayKeys = remember(space.events) {
        space.events
            .filter { it.statusEnum() == EventStatus.PROPOSED }
            .flatMap { ev ->
                if (ev.proposedDateEpochs.isNotEmpty()) ev.proposedDateEpochs else listOf(ev.eventDateEpochMs)
            }
            .filter { it > 0L }
            .map { DeviceContextHelper.dayKeyForEpoch(it) }
            .toSet()
    }

    val visibleEvents = remember(space.events, selectedDayKey, activeFilter, searchQuery) {
        val filteredByStatus = when (activeFilter) {
            PlansFilter.ALL -> space.events
            PlansFilter.VOTING -> space.events.filter { it.statusEnum() == EventStatus.PROPOSED }
            PlansFilter.CONFIRMED -> space.events.filter { it.statusEnum() == EventStatus.CONFIRMED }
        }
        val dayKey = selectedDayKey
        val byDay = if (dayKey == null) {
            filteredByStatus
        } else {
            val parts = dayKey.split("-")
            val targetY = parts.getOrNull(0)?.toIntOrNull()
            val targetM = parts.getOrNull(1)?.toIntOrNull()?.minus(1)
            val targetD = parts.getOrNull(2)?.toIntOrNull()
            filteredByStatus.filter { ev ->
                if (targetY != null && targetM != null && targetD != null) {
                    RecurrenceHelper.isEventOnDay(ev, targetY, targetM, targetD)
                } else {
                    val datesToCheck = if (ev.statusEnum() == EventStatus.PROPOSED && ev.proposedDateEpochs.isNotEmpty()) {
                        ev.proposedDateEpochs
                    } else listOf(ev.eventDateEpochMs)
                    datesToCheck.any { epoch -> epoch > 0L && DeviceContextHelper.dayKeyForEpoch(epoch) == dayKey }
                }
            }
        }
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) byDay else byDay.filter { ev ->
            ev.title.lowercase(Locale.getDefault()).contains(q) ||
                ev.locationName.lowercase(Locale.getDefault()).contains(q) ||
                ev.description.lowercase(Locale.getDefault()).contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp + LocalKithBottomNavPadding.current),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "plans_overview_strip") {
            val netBalanceCents = debtBalances.sumOf { it.netCents }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extColors.sageBg.copy(alpha = 0.65f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = "$confirmedCount",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = extColors.sageInk
                        )
                        Text(
                            text = if (isFamily) "Family plans" else "Confirmed",
                            style = MaterialTheme.typography.labelSmall,
                            color = extColors.sageInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extColors.amberBg.copy(alpha = 0.65f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = "$votingCount",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = extColors.amberInk
                        )
                        Text(
                            text = "Date votes",
                            style = MaterialTheme.typography.labelSmall,
                            color = extColors.amberInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = if (netBalanceCents == 0L) "Even" else formatCents(netBalanceCents),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (netBalanceCents > 0L) extColors.sageInk
                            else if (netBalanceCents < 0L) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = if (netBalanceCents > 0L) "Owed to you"
                            else if (netBalanceCents < 0L) "You owe"
                            else "Balances",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (debtBalances.isNotEmpty()) {
            item(key = "debt_summary_banner") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    DebtSummaryBanner(
                        balances = debtBalances,
                        onMarkSettled = onSettleDebt,
                        onSendReminder = onSendDebtReminder
                    )
                    TextButton(
                        onClick = onOpenDebtsHistory,
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("open_debts_history_button")
                    ) {
                        Text(
                            text = "View transaction history",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        item(key = "calendar_card") {
            val displayMonthCal = remember(monthOffset) {
                Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    add(Calendar.MONTH, monthOffset)
                }
            }
            val displayWeekStart = remember(weekOffset) {
                Calendar.getInstance().apply {
                    add(Calendar.WEEK_OF_YEAR, weekOffset)
                    set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
                }
            }
            val headerTitle = remember(showMonthGrid, displayMonthCal, displayWeekStart) {
                val cal = if (showMonthGrid) displayMonthCal else displayWeekStart
                SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
            }
            val isAwayFromCurrent = if (showMonthGrid) monthOffset != 0 else weekOffset != 0

            KithSurfaceCard(
                contentPadding = PaddingValues(14.dp),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Collapsible calendar header with month/week switch, Today jump & chevron
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (calendarExpanded) {
                                IconButton(onClick = { if (showMonthGrid) onChangeMonth(-1) else onChangeWeek(-1) }) {
                                    Icon(
                                        Icons.Rounded.ChevronLeft,
                                        contentDescription = if (showMonthGrid) "Previous month" else "Previous week"
                                    )
                                }
                            } else {
                                Icon(
                                    Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(start = 4.dp, end = 8.dp).size(19.dp)
                                )
                            }
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onToggleCalendarExpanded() }
                                    .padding(vertical = 4.dp)
                            )
                            if (calendarExpanded) {
                                IconButton(onClick = { if (showMonthGrid) onChangeMonth(1) else onChangeWeek(1) }) {
                                    Icon(
                                        Icons.Rounded.ChevronRight,
                                        contentDescription = if (showMonthGrid) "Next month" else "Next week"
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isAwayFromCurrent) {
                                Surface(
                                    onClick = onJumpToToday,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Today,
                                            contentDescription = "Jump to today",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            "Today",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            if (calendarExpanded) {
                                Surface(
                                    onClick = onToggleCalendarMode,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (showMonthGrid) Icons.Rounded.ViewWeek else Icons.Rounded.CalendarMonth,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (showMonthGrid) "Week" else "Month",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = onToggleCalendarExpanded,
                                modifier = Modifier.testTag("calendar_collapse_toggle")
                            ) {
                                Icon(
                                    imageVector = if (calendarExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (calendarExpanded) "Collapse calendar" else "Expand calendar",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (!calendarExpanded && selectedDayKey != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Filtered by $selectedDayKey",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Show all",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { onSelectDayKey(null) }
                            )
                        }
                    }

                    AnimatedVisibility(visible = calendarExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!showMonthGrid) {
                                val weekDays = remember(displayWeekStart) {
                                    (0..6).map { offset ->
                                        (displayWeekStart.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
                                    }
                                }
                                val dowFmt = remember { SimpleDateFormat("EEE", Locale.getDefault()) }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val todayKey = remember { DeviceContextHelper.dayKeyForEpoch(System.currentTimeMillis()) }
                                    weekDays.forEach { cal ->
                                        val dKey = DeviceContextHelper.dayKeyForEpoch(cal.timeInMillis)
                                        val isSelected = selectedDayKey == dKey || (selectedDayKey == null && dKey == todayKey)
                                        val hasConfirmed = dKey in confirmedDayKeys
                                        val hasProposed = dKey in proposedDayKeys
                                        val isBusyDay = dKey in busyDayKeys

                                        Surface(
                                            onClick = { onSelectDayKey(if (selectedDayKey == dKey) null else dKey) },
                                            shape = RoundedCornerShape(18.dp),
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(68.dp)
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = dowFmt.format(cal.time).take(3),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = "${cal.get(Calendar.DAY_OF_MONTH)}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    if (hasConfirmed) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .background(
                                                                    if (isSelected) extColors.sageBg else extColors.sageInk,
                                                                    CircleShape
                                                                )
                                                        )
                                                    }
                                                    if (hasProposed) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .background(
                                                                    if (isSelected) extColors.amberBg else MaterialTheme.colorScheme.primary,
                                                                    CircleShape
                                                                )
                                                        )
                                                    }
                                                    if (isBusyDay) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .background(
                                                                    if (isSelected) extColors.mistBg else extColors.mistInk,
                                                                    CircleShape
                                                                )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                                        Text(
                                            text = d,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                val firstDow = displayMonthCal.get(Calendar.DAY_OF_WEEK) - 1
                                val daysInMonth = displayMonthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
                                val rows = (firstDow + daysInMonth + 6) / 7
                                val todayKey = remember { DeviceContextHelper.dayKeyForEpoch(System.currentTimeMillis()) }

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    for (r in 0 until rows) {
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            for (c in 0 until 7) {
                                                val day = (r * 7 + c) - firstDow + 1
                                                if (day in 1..daysInMonth) {
                                                    val cellCal = (displayMonthCal.clone() as Calendar).apply {
                                                        set(Calendar.DAY_OF_MONTH, day)
                                                    }
                                                    val dKey = DeviceContextHelper.dayKeyForEpoch(cellCal.timeInMillis)
                                                    val hasConfirmed = dKey in confirmedDayKeys
                                                    val hasProposed = dKey in proposedDayKeys
                                                    val isBusyDay = dKey in busyDayKeys
                                                    val isSelected = selectedDayKey == dKey
                                                    val isToday = dKey == todayKey
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(46.dp)
                                                            .clickable { onSelectDayKey(if (isSelected) null else dKey) },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = when {
                                                                isSelected -> MaterialTheme.colorScheme.primary
                                                                hasConfirmed -> extColors.sageBg
                                                                hasProposed -> extColors.amberBg
                                                                else -> Color.Transparent
                                                            },
                                                            border = if (isToday && !isSelected) {
                                                                BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary)
                                                            } else null,
                                                            modifier = Modifier.size(38.dp)
                                                        ) {
                                                            Column(
                                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                                verticalArrangement = Arrangement.Center
                                                            ) {
                                                                Text(
                                                                    text = "$day",
                                                                    style = MaterialTheme.typography.labelMedium,
                                                                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                                    else MaterialTheme.colorScheme.onSurface
                                                                )
                                                                if ((hasConfirmed || hasProposed || isBusyDay) && !isSelected) {
                                                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                                        if (hasConfirmed) {
                                                                            Box(Modifier.size(4.dp).background(extColors.sageInk, CircleShape))
                                                                        }
                                                                        if (hasProposed) {
                                                                            Box(Modifier.size(4.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                                                                        }
                                                                        if (isBusyDay) {
                                                                            Box(Modifier.size(4.dp).background(extColors.mistInk, CircleShape))
                                                                        }
                                                                    }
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
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LegendDot(color = extColors.sageInk, label = "Confirmed")
                                LegendDot(color = MaterialTheme.colorScheme.primary, label = "Voting")
                                if (busyDayKeys.isNotEmpty()) {
                                    LegendDot(color = extColors.mistInk, label = "You")
                                }
                                if (selectedDayKey != null) {
                                    Spacer(modifier = Modifier.weight(1f))
                                    Text(
                                        text = "Show all",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.clickable { onSelectDayKey(null) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Private on-device personal calendar view (never uploaded to Firestore)
        item(key = "personal_calendar_section") {
            var expanded by remember { mutableStateOf(false) }
            if (showPersonalCalendar && visiblePersonalEvents.isNotEmpty()) {
                val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                val dayFmt = remember { SimpleDateFormat("EEE d", Locale.getDefault()) }
                KithSurfaceCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    borderColor = extColors.mistInk.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { expanded = !expanded }
                                .padding(horizontal = 2.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = extColors.mistBg,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarMonth,
                                            contentDescription = null,
                                            tint = extColors.mistInk,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = if (selectedDayKey != null) "My day" else "My calendar",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = if (selectedDayKey != null) {
                                                "${visiblePersonalEvents.size} private"
                                            } else {
                                                "${visiblePersonalEvents.size} in next 7 days · Private"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Icon(
                                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (expanded) "Collapse calendar" else "Expand calendar",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        AnimatedVisibility(visible = expanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                visiblePersonalEvents.forEachIndexed { idx, ev ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                                            modifier = Modifier.padding(start = 68.dp)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 7.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.width(54.dp),
                                            horizontalAlignment = Alignment.End
                                        ) {
                                            Text(
                                                text = if (ev.allDay) "All day" else timeFmt.format(ev.startMs),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = extColors.mistInk,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            if (selectedDayKey == null) {
                                                Text(
                                                    text = dayFmt.format(ev.startMs),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .height(28.dp)
                                                .clip(CircleShape)
                                                .background(extColors.mistInk.copy(alpha = 0.55f))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = ev.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (!ev.location.isNullOrBlank()) {
                                                Text(
                                                    text = ev.location,
                                                    style = MaterialTheme.typography.bodySmall,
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
                    }
                }
            } else if (!showPersonalCalendar) {
                KithSurfaceCard(
                    onClick = onEnablePersonalCalendar,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = extColors.mistBg,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = extColors.mistInk,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "My calendar",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Private on this phone",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Connect",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        item(key = "plans_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (space.events.size >= 3 || searchQuery.isNotEmpty()) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("plans_search_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search plans",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search plans or places",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurface),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlansFilter.entries.forEach { filter ->
                        KithTonalPill(
                            text = filter.label,
                            selected = activeFilter == filter,
                            onClick = { onSelectFilter(filter) }
                        )
                    }
                }
            }
        }

        if (visibleEvents.isEmpty()) {
            item(key = "empty_events") {
                KithEmptyState(
                    icon = Icons.Rounded.CalendarMonth,
                    title = if (searchQuery.isNotBlank()) "No matching plans" else "Nothing planned here yet",
                    subtitle = if (searchQuery.isNotBlank()) "Try a different keyword or clear the search." else "Propose an activity with date options for friends to vote on.",
                    actionLabel = if (searchQuery.isNotBlank()) "Clear search" else "Propose plan",
                    onAction = if (searchQuery.isNotBlank()) ({ onSearchQueryChange("") }) else onOpenCreateEvent
                )
            }
        } else {
            items(
                items = visibleEvents,
                key = { it.id },
                contentType = { "plan_event" }
            ) { event ->
                Box(modifier = Modifier.animateItem()) {
                    EventCard(
                        event = event,
                        members = space.members,
                        currentUserId = currentUserId,
                        canManage = event.creatorId == currentUserId,
                        forecast = weatherByKey["ev_${event.id}"],
                        myCoords = myCoords,
                        defaultTravelMode = defaultTravelMode,
                        onToggleDateVote = { epoch -> onToggleDateVote(event, epoch) },
                        onSuggestDate = { onSuggestDate(event) },
                        onConfirmDate = { winningEpoch -> onConfirmDate(event, winningEpoch) },
                        onSyncEventGps = { onSyncEventGps(event) },
                        onSyncMyPinHere = { onSyncMyPinHere(event) },
                        onOpenOnCircleMap = onOpenOnCircleMap,
                        onShareToChat = { onShareToChat(event) },
                        onRsvp = { status -> onRsvp(event, status) },
                        onOpenChecklist = { onOpenChecklist(event) },
                        onEdit = { onEditEvent(event) },
                        onDelete = { onDeleteEvent(event) },
                        onWrapUpMemory = { onWrapUpMemory(event) },
                        onSaveAsTemplate = { onSaveEventAsTemplate(event) },
                        onDuplicate = { onDuplicateEvent(event) },
                        onUpdateExpenses = { next, msg -> onUpdateEventExpenses(event, next, msg) },
                        onSendExpenseReminder = { recUid, recName, cents, title ->
                            onSendExpenseReminder(event, recUid, recName, cents, title)
                        },
                        cameraRollCount = if (event.canView(currentUserId)) {
                            space.collectionPhotos.count { it.linkedEventId == event.id }
                        } else 0,
                        onOpenCameraRoll = { onOpenCameraRoll(event) },
                        onOpenItinerary = { onOpenItinerary(event) },
                        onSendOnMyWayPing = { eta -> onSendOnMyWayPing(event, eta) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(7.dp).background(color, CircleShape))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun EventCard(
    event: CircleEvent,
    members: List<CircleMember>,
    currentUserId: String,
    canManage: Boolean,
    forecast: WeatherForecast?,
    myCoords: Pair<Double, Double>?,
    defaultTravelMode: String,
    onToggleDateVote: (Long) -> Unit,
    onSuggestDate: () -> Unit,
    onConfirmDate: (Long) -> Unit,
    onSyncEventGps: () -> Unit,
    onSyncMyPinHere: () -> Unit,
    onOpenOnCircleMap: () -> Unit,
    onShareToChat: () -> Unit,
    onRsvp: (RsvpStatus) -> Unit,
    onOpenChecklist: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onWrapUpMemory: () -> Unit,
    onSaveAsTemplate: () -> Unit,
    onDuplicate: () -> Unit,
    onUpdateExpenses: (List<PlanExpense>, String?) -> Unit,
    onSendExpenseReminder: (recipientUid: String, recipientName: String, amountCents: Long, expenseTitle: String) -> Unit,
    cameraRollCount: Int = 0,
    onOpenCameraRoll: () -> Unit = {},
    onOpenItinerary: () -> Unit = {},
    onSendOnMyWayPing: (String?) -> Unit = {}
) {
    val context = LocalContext.current
    val extColors = LocalKithExtendedColors.current
    val reducedMotion = LocalKithReducedMotion.current
    val cat = event.categoryEnum()
    val status = event.statusEnum()
    val isCreator = event.creatorId == currentUserId
    val myStatus = when (currentUserId) {
        in event.goingUids -> RsvpStatus.GOING
        in event.maybeUids -> RsvpStatus.MAYBE
        in event.declinedUids -> RsvpStatus.DECLINED
        else -> null
    }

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
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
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
                            imageVector = KithIcons.resolveIcon(cat.iconKey),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (status == EventStatus.PROPOSED) extColors.amberBg else extColors.sageBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (status == EventStatus.PROPOSED) Icons.Rounded.HowToVote else Icons.Rounded.EventAvailable,
                                contentDescription = null,
                                tint = if (status == EventStatus.PROPOSED) extColors.amberInk else extColors.sageInk,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (event.wrappedUp) "Memory" else status.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (status == EventStatus.PROPOSED) extColors.amberInk else extColors.sageInk,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    val rec = EventRecurrence.fromRaw(event.recurrenceRule)
                    if (rec != EventRecurrence.NONE) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Repeat,
                                    contentDescription = rec.label,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = rec.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    if (event.invitedUids.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Group,
                                    contentDescription = "Selected friends only",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "${event.invitedUids.size} invited",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
                if (canManage) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit plan", modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete plan",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!event.threadTitle.isNullOrBlank()) {
                    Text(
                        text = event.threadTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (status == EventStatus.CONFIRMED || event.proposedDateEpochs.isEmpty()) {
                    val dateMs = event.eventDateEpochMs.takeIf { it > 0L } ?: event.leadingProposedDateEpochMs() ?: 0L
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatEventDateTime(dateMs),
                            style = MaterialTheme.typography.labelLarge,
                            color = extColors.sageInk
                        )
                        if (forecast != null) {
                            WeatherBadgePill(forecast = forecast)
                        }
                    }
                } else if (forecast != null) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        WeatherBadgePill(forecast = forecast)
                        Text(
                            text = forecast.outdoorHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (event.wrappedUp && (!event.memoryNote.isNullOrBlank() || !event.memoryPhotoB64.isNullOrBlank())) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!event.memoryPhotoB64.isNullOrBlank()) {
                            Base64Photo(
                                base64 = event.memoryPhotoB64,
                                contentDescription = event.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                        if (!event.memoryNote.isNullOrBlank()) {
                            Text(event.memoryNote, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            if (status == EventStatus.PROPOSED && event.proposedDateEpochs.isNotEmpty() && !event.wrappedUp) {
                val maxVotes = event.proposedDateEpochs.maxOfOrNull { event.votesForDate(it).size }?.coerceAtLeast(1) ?: 1
                val leadingEpoch = event.leadingProposedDateEpochMs() ?: event.eventDateEpochMs

                KithSurfaceCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    borderColor = Color.Transparent,
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Vote on best date", style = MaterialTheme.typography.labelLarge)
                            Text("Tap to pick", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }

                        event.proposedDateEpochs.forEach { optionEpoch ->
                            val voters = event.votesForDate(optionEpoch)
                            val votedByMe = event.hasVotedForDate(optionEpoch, currentUserId)
                            val rawFraction = (voters.size.toFloat() / maxVotes.toFloat()).coerceIn(0f, 1f)
                            val fraction by animateFloatAsState(
                                targetValue = rawFraction,
                                animationSpec = if (reducedMotion) tween(0) else spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "date_vote_progress"
                            )

                            Surface(
                                onClick = { onToggleDateVote(optionEpoch) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = if (votedByMe) BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("date_vote_option_${optionEpoch}")
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (fraction > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .matchParentSize()
                                                .padding(0.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(fraction)
                                                    .matchParentSize()
                                                    .background(
                                                        if (votedByMe) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                                    )
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            if (votedByMe) {
                                                Icon(Icons.Rounded.Check, contentDescription = "Voted", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                            }
                                            Text(
                                                text = formatEventDateTime(optionEpoch),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = if (votedByMe) FontWeight.SemiBold else FontWeight.Medium
                                            )
                                        }
                                        Text(
                                            text = "${voters.size}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (votedByMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KithSecondaryButton(
                                text = "Suggest date",
                                icon = Icons.Rounded.Add,
                                onClick = onSuggestDate,
                                modifier = Modifier.testTag("suggest_date_button")
                            )
                            if (canManage) {
                                KithPrimaryButton(
                                    text = "Lock top date",
                                    onClick = { onConfirmDate(leadingEpoch) },
                                    modifier = Modifier.testTag("lock_winning_date_button")
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                onClick = {
                    DeviceContextHelper.openNavigation(
                        context,
                        event.latitude ?: 0.0,
                        event.longitude ?: 0.0,
                        event.locationName
                    )
                },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Place, contentDescription = null, tint = extColors.sageInk, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = event.locationName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val etaText = if (myCoords != null && event.latitude != null && event.longitude != null) {
                                TravelTimeHelper.formatEta(
                                    myCoords.first,
                                    myCoords.second,
                                    event.latitude,
                                    event.longitude,
                                    defaultTravelMode
                                )
                            } else null
                            Text(
                                text = when {
                                    etaText != null -> "$etaText · Tap to navigate"
                                    event.latitude != null && event.longitude != null -> "Tap to navigate"
                                    else -> "Tap to search in Maps"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (etaText != null) extColors.sageInk else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (isCreator && event.latitude == null) {
                        TextButton(onClick = onSyncEventGps) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pin GPS")
                        }
                    }
                }
            }

            if (event.description.isNotBlank()) {
                Text(text = event.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            if (!event.wrappedUp) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KithTonalPill(
                        text = "Going (${event.goingUids.size})",
                        selected = myStatus == RsvpStatus.GOING,
                        icon = if (myStatus == RsvpStatus.GOING) Icons.Rounded.Check else null,
                        onClick = { onRsvp(RsvpStatus.GOING) },
                        modifier = Modifier.testTag("event_rsvp_going_${event.id}")
                    )
                    KithTonalPill(
                        text = "Maybe (${event.maybeUids.size})",
                        selected = myStatus == RsvpStatus.MAYBE,
                        onClick = { onRsvp(RsvpStatus.MAYBE) },
                        modifier = Modifier.testTag("event_rsvp_maybe_${event.id}")
                    )
                    KithTonalPill(
                        text = "Can't",
                        selected = myStatus == RsvpStatus.DECLINED,
                        onClick = { onRsvp(RsvpStatus.DECLINED) },
                        modifier = Modifier.testTag("event_rsvp_declined_${event.id}")
                    )
                }
            }

            if (status == EventStatus.CONFIRMED || event.wrappedUp) {
                SplitTheBillSection(
                    event = event,
                    members = members,
                    currentUserId = currentUserId,
                    onUpdateExpenses = onUpdateExpenses,
                    onSendExpenseReminder = onSendExpenseReminder
                )
            }

            var showMoreTools by remember(event.id) { mutableStateOf(false) }
            HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)

            val showOnMyWay = status == EventStatus.CONFIRMED && !event.wrappedUp
            val liveEta = remember(myCoords, event.latitude, event.longitude, defaultTravelMode) {
                val elat = event.latitude
                val elng = event.longitude
                if (myCoords != null && elat != null && elng != null) {
                    TravelTimeHelper.formatEta(myCoords.first, myCoords.second, elat, elng, defaultTravelMode)
                } else null
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showOnMyWay) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { onSendOnMyWayPing(liveEta) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("event_on_my_way_button_${event.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Directions,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (liveEta != null) "On my way · $liveEta" else "On my way",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = { showMoreTools = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("plan_more_actions_${event.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More plan actions",
                                tint = if (showMoreTools) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        KithTonalPill(
                            text = "List (${event.checklistItems.size})",
                            icon = Icons.Rounded.Checklist,
                            onClick = onOpenChecklist
                        )
                        KithTonalPill(
                            text = "Album ($cameraRollCount/12)",
                            icon = Icons.Rounded.PhotoCamera,
                            onClick = onOpenCameraRoll,
                            modifier = Modifier.testTag("event_camera_roll_button_${event.id}")
                        )
                        if (cat == EventCategory.TRIP) {
                            val stopCount = event.itineraryEntries.size
                            KithTonalPill(
                                text = if (stopCount > 0) "Itinerary ($stopCount)" else "Itinerary",
                                icon = Icons.Rounded.Map,
                                onClick = onOpenItinerary,
                                modifier = Modifier.testTag("event_itinerary_button_${event.id}")
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlowRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            KithTonalPill(
                                text = "List (${event.checklistItems.size})",
                                icon = Icons.Rounded.Checklist,
                                onClick = onOpenChecklist
                            )
                            if (event.wrappedUp) {
                                KithTonalPill(
                                    text = "Album ($cameraRollCount/12)",
                                    icon = Icons.Rounded.PhotoCamera,
                                    onClick = onOpenCameraRoll,
                                    modifier = Modifier.testTag("event_camera_roll_button_${event.id}")
                                )
                            } else {
                                KithTonalPill(
                                    text = "Share",
                                    icon = Icons.AutoMirrored.Rounded.Send,
                                    onClick = onShareToChat
                                )
                            }
                        }
                        IconButton(
                            onClick = { showMoreTools = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("plan_more_actions_${event.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More plan actions",
                                tint = if (showMoreTools) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (showMoreTools) {
                val sheetState = androidx.compose.material3.rememberModalBottomSheetState(
                    skipPartiallyExpanded = true
                )
                androidx.compose.material3.ModalBottomSheet(
                    onDismissRequest = { showMoreTools = false },
                    sheetState = sheetState,
                    dragHandle = {
                        com.example.ui.components.KithSheetDragHandle(
                            onDismiss = { showMoreTools = false }
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.background
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = event.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Plan actions",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { showMoreTools = false },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close plan actions")
                            }
                        }

                        data class PlanActionItem(
                            val icon: androidx.compose.ui.graphics.vector.ImageVector,
                            val title: String,
                            val subtitle: String,
                            val onClick: () -> Unit
                        )
                        val items = buildList {
                            if (status == EventStatus.CONFIRMED || event.wrappedUp) {
                                add(
                                    PlanActionItem(
                                        icon = Icons.Rounded.PhotoCamera,
                                        title = "Event Album ($cameraRollCount/12)",
                                        subtitle = "Shared photos for this hangout"
                                    ) {
                                        showMoreTools = false
                                        onOpenCameraRoll()
                                    }
                                )
                                add(
                                    PlanActionItem(
                                        icon = Icons.AutoMirrored.Rounded.Send,
                                        title = "Share to chat",
                                        subtitle = "Drop this plan card in a chat"
                                    ) {
                                        showMoreTools = false
                                        onShareToChat()
                                    }
                                )
                            }
                            if (!event.wrappedUp) {
                                add(
                                    PlanActionItem(
                                        icon = Icons.Rounded.AutoAwesome,
                                        title = "Finish & wrap up",
                                        subtitle = "Save highlights as a keepsake memory"
                                    ) {
                                        showMoreTools = false
                                        onWrapUpMemory()
                                    }
                                )
                                add(
                                    PlanActionItem(
                                        icon = Icons.Rounded.EventAvailable,
                                        title = "Add to phone calendar",
                                        subtitle = "Save date & time on this device"
                                    ) {
                                        showMoreTools = false
                                        DeviceContextHelper.addEventToDeviceCalendar(context, event)
                                    }
                                )
                            }
                            add(
                                PlanActionItem(
                                    icon = Icons.Rounded.Map,
                                    title = "View on circle map",
                                    subtitle = "Jump to the pin & directions"
                                ) {
                                    showMoreTools = false
                                    onOpenOnCircleMap()
                                }
                            )
                            add(
                                PlanActionItem(
                                    icon = Icons.Rounded.PinDrop,
                                    title = "Update pin to my GPS",
                                    subtitle = "Move the pin to where you are now"
                                ) {
                                    showMoreTools = false
                                    onSyncMyPinHere()
                                }
                            )
                            add(
                                PlanActionItem(
                                    icon = Icons.Rounded.BookmarkAdd,
                                    title = "Save as template",
                                    subtitle = "Reuse this checklist next time"
                                ) {
                                    showMoreTools = false
                                    onSaveAsTemplate()
                                }
                            )
                            add(
                                PlanActionItem(
                                    icon = Icons.Rounded.ContentCopy,
                                    title = "Duplicate plan",
                                    subtitle = "Copy this plan to schedule it again"
                                ) {
                                    showMoreTools = false
                                    onDuplicate()
                                }
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                items.forEachIndexed { idx, item ->
                                    PlanActionRow(
                                        icon = item.icon,
                                        title = item.title,
                                        subtitle = item.subtitle,
                                        onClick = item.onClick
                                    )
                                    if (idx < items.lastIndex) {
                                        HorizontalDivider(
                                            thickness = 0.6.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                            modifier = Modifier.padding(start = 60.dp, end = 14.dp)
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

@Composable
private fun PlanActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CreateEventSheet(
    groupThreads: List<ChatThread>,
    members: List<CircleMember>,
    currentUserId: String,
    isBusy: Boolean,
    initialDraft: PlanDraft?,
    isDuplicate: Boolean = false,
    customTemplates: List<ChecklistTemplate> = emptyList(),
    onSaveCustomTemplate: (ChecklistTemplate) -> Unit = {},
    onDeleteCustomTemplate: (String) -> Unit = {},
    syncedProposalLocation: ResolvedLocation?,
    onRequestGpsLocation: () -> Unit,
    onSaveDraft: (PlanDraft) -> Unit,
    onDiscardDraft: () -> Unit,
    onCreate: (
        linkedThread: ChatThread?,
        title: String,
        description: String,
        category: EventCategory,
        status: EventStatus,
        eventDateEpochMs: Long,
        proposedDateEpochs: List<Long>,
        locationName: String,
        latitude: Double?,
        longitude: Double?,
        checklistItems: List<String>,
        recurrenceRule: String,
        invitedUids: List<String>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val restoredDraft = remember { initialDraft?.takeIf { it.hasMeaningfulContent() } }
    var showDraftBanner by remember { mutableStateOf(restoredDraft != null && !isDuplicate) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }

    var title by remember { mutableStateOf(restoredDraft?.title.orEmpty()) }
    var description by remember { mutableStateOf(restoredDraft?.description.orEmpty()) }
    var locationName by remember { mutableStateOf(restoredDraft?.locationName.orEmpty()) }
    var syncedLat by remember { mutableStateOf(restoredDraft?.latitude) }
    var syncedLng by remember { mutableStateOf(restoredDraft?.longitude) }
    var selectedCategory by remember {
        mutableStateOf(restoredDraft?.categoryName?.let { EventCategory.fromRaw(it) } ?: EventCategory.DINNER)
    }
    var selectedGroup by remember {
        mutableStateOf(restoredDraft?.linkedThreadId?.let { tid -> groupThreads.firstOrNull { it.id == tid } })
    }
    var selectedInvitedUids by remember { mutableStateOf<Set<String>>(emptySet()) }
    val invitableFriends = remember(members, currentUserId) {
        members.filter { it.userId != currentUserId }
    }
    var isPollMode by remember { mutableStateOf(restoredDraft?.isPollMode ?: true) }
    var checklistRaw by remember { mutableStateOf(restoredDraft?.checklistRaw.orEmpty()) }
    var recurrence by remember { mutableStateOf(EventRecurrence.fromRaw(restoredDraft?.recurrenceRule)) }
    var showMoreDetails by remember {
        mutableStateOf(
            restoredDraft != null && (
                restoredDraft.description.isNotBlank() ||
                    restoredDraft.checklistRaw.isNotBlank() ||
                    restoredDraft.linkedThreadId != null
                )
        )
    }
    var showTemplates by remember { mutableStateOf(false) }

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

    var fixedDateEpochMs by remember {
        mutableLongStateOf(restoredDraft?.fixedDateMs?.takeIf { it > 0L } ?: initialOpt1)
    }
    val pollDates = remember {
        mutableStateListOf<Long>().apply {
            val saved = restoredDraft?.pollDates.orEmpty().filter { it > 0L }
            if (saved.isNotEmpty()) addAll(saved) else {
                add(initialOpt1)
                add(initialOpt2)
            }
        }
    }

    LaunchedEffect(
        title, description, locationName, syncedLat, syncedLng,
        selectedCategory, isPollMode, fixedDateEpochMs, pollDates.toList(),
        checklistRaw, recurrence, selectedGroup?.id
    ) {
        kotlinx.coroutines.delay(350L)
        onSaveDraft(
            PlanDraft(
                title = title,
                description = description,
                locationName = locationName,
                latitude = syncedLat,
                longitude = syncedLng,
                categoryName = selectedCategory.name,
                isPollMode = isPollMode,
                fixedDateMs = fixedDateEpochMs,
                pollDates = pollDates.toList(),
                checklistRaw = checklistRaw,
                recurrenceRule = recurrence.name,
                linkedThreadId = selectedGroup?.id
            )
        )
    }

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
        containerColor = MaterialTheme.colorScheme.background,
        sheetState = com.example.ui.components.rememberKithLockedSheetState(),
        dragHandle = { com.example.ui.components.KithSheetDragHandle(onDismiss = onDismiss) }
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
                Text("New plan", style = MaterialTheme.typography.headlineSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    KithTonalPill(
                        text = "Templates",
                        icon = Icons.Rounded.Checklist,
                        selected = showTemplates,
                        onClick = { showTemplates = !showTemplates }
                    )
                    if (selectedGroup != null) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(
                                text = selectedGroup?.title.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showDraftBanner) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Draft restored",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        TextButton(onClick = {
                            title = ""
                            description = ""
                            locationName = ""
                            syncedLat = null
                            syncedLng = null
                            checklistRaw = ""
                            recurrence = EventRecurrence.NONE
                            selectedGroup = null
                            showDraftBanner = false
                            onDiscardDraft()
                        }) {
                            Text("Discard")
                        }
                    }
                }
            }

            AnimatedVisibility(visible = showTemplates) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (customTemplates.isNotEmpty()) {
                        Text(
                            text = "Your saved templates",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(customTemplates, key = { it.id }) { tpl ->
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (title.isBlank()) title = tpl.defaultTitle
                                        selectedCategory = EventCategory.fromRaw(tpl.defaultCategory)
                                        val existing = checklistRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                        checklistRaw = (existing + tpl.items).distinct().joinToString(", ")
                                        showMoreDetails = checklistRaw.isNotBlank()
                                        showTemplates = false
                                    },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 11.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bookmark,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = tpl.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1
                                        )
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .clickable { onDeleteCustomTemplate(tpl.id) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Delete template ${tpl.label}",
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f),
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PlanTemplates.eventChecklists, key = { it.id }) { tpl ->
                            KithTonalPill(
                                text = tpl.label,
                                icon = KithIcons.resolveIcon(tpl.iconKey),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (title.isBlank()) title = tpl.defaultTitle
                                    selectedCategory = EventCategory.fromRaw(tpl.defaultCategory)
                                    val existing = checklistRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                    checklistRaw = (existing + tpl.items).distinct().joinToString(", ")
                                    showMoreDetails = true
                                    showTemplates = false
                                }
                            )
                        }
                    }
                }
            }

            KithPillTabBar(
                options = listOf(
                    KithTabOption(true, "Vote on dates", Icons.Rounded.HowToVote),
                    KithTabOption(false, "Exact date", Icons.Rounded.EventAvailable)
                ),
                selected = isPollMode,
                onSelect = { isPollMode = it }
            )

            // 1. Basics card
            KithSurfaceCard(
                contentPadding = PaddingValues(14.dp),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    KithTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = "What's the plan?",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("event_title_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(EventCategory.entries, key = { it.name }) { cat ->
                            KithTonalPill(
                                text = cat.label,
                                selected = selectedCategory == cat,
                                icon = KithIcons.resolveIcon(cat.iconKey),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedCategory = cat
                                }
                            )
                        }
                    }
                }
            }

            // 2. When card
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isPollMode) "Date options (${pollDates.size}/6)" else "When",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        if (isPollMode && pollDates.size < 6) {
                            KithTonalPill(
                                text = "Add date",
                                icon = Icons.Rounded.Add,
                                onClick = {
                                    pickDateTime(context, pollDates.lastOrNull() ?: initialOpt1) { picked ->
                                        if (picked !in pollDates) {
                                            pollDates.add(picked)
                                            pollDates.sort()
                                        }
                                    }
                                }
                            )
                        }
                    }

                    if (isPollMode) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pollDates.forEach { epoch ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 12.dp, end = if (pollDates.size > 1) 2.dp else 12.dp, top = 2.dp, bottom = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = formatEventDateTime(epoch),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        if (pollDates.size > 1) {
                                            IconButton(
                                                onClick = { pollDates.remove(epoch) },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = "Remove date",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            onClick = { pickDateTime(context, fixedDateEpochMs) { fixedDateEpochMs = it } },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatEventDateTime(fixedDateEpochMs),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Change",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Repeat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text("Repeat", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(EventRecurrence.entries, key = { it.name }) { opt ->
                            KithTonalPill(
                                text = opt.label,
                                selected = recurrence == opt,
                                onClick = { recurrence = opt }
                            )
                        }
                    }
                }
            }

            // 3. Where card
            KithSurfaceCard(
                contentPadding = PaddingValues(14.dp),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LocationSearchField(
                        value = locationName,
                        onValueChange = {
                            locationName = it
                            syncedLat = null
                            syncedLng = null
                        },
                        onLocationSelected = { resolved ->
                            locationName = resolved.label
                            syncedLat = resolved.latitude
                            syncedLng = resolved.longitude
                        },
                        label = "Where are you going?",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("event_location_input")
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "use_gps") {
                            KithTonalPill(
                                text = "My location",
                                icon = Icons.Rounded.MyLocation,
                                onClick = onRequestGpsLocation
                            )
                        }
                        items(friendSpots, key = { it.userId }) { friend ->
                            KithTonalPill(
                                text = friend.locationLabel.orEmpty(),
                                selected = locationName == friend.locationLabel,
                                icon = KithIcons.resolveIcon(friend.avatarEmoji),
                                onClick = {
                                    locationName = friend.locationLabel.orEmpty()
                                    syncedLat = friend.latitude
                                    syncedLng = friend.longitude
                                }
                            )
                        }
                    }
                }
            }

            // 4. Collapsible optional details
            KithSurfaceCard(
                contentPadding = PaddingValues(14.dp),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showMoreDetails = !showMoreDetails }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("More details", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "Notes, bring list, or group link",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (showMoreDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (showMoreDetails) "Hide details" else "Show details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    AnimatedVisibility(visible = showMoreDetails) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            KithTextField(
                                value = description,
                                onValueChange = { description = it },
                                label = "Notes (optional)",
                                singleLine = false,
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            KithTextField(
                                value = checklistRaw,
                                onValueChange = { checklistRaw = it },
                                label = "Bring list (comma-separated)",
                                placeholder = "Drinks, Snacks, Playlist",
                                singleLine = false,
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (groupThreads.isNotEmpty() || invitableFriends.isNotEmpty()) {
                                Text(
                                    text = "Who is invited?",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item(key = "everyone") {
                                        KithTonalPill(
                                            text = "Everyone",
                                            selected = selectedGroup == null && selectedInvitedUids.isEmpty(),
                                            onClick = {
                                                selectedGroup = null
                                                selectedInvitedUids = emptySet()
                                            }
                                        )
                                    }
                                    items(groupThreads, key = { it.id }) { group ->
                                        KithTonalPill(
                                            text = group.title,
                                            selected = selectedGroup?.id == group.id,
                                            icon = KithIcons.resolveIcon(group.emoji),
                                            onClick = {
                                                selectedGroup = group
                                                selectedInvitedUids = emptySet()
                                            }
                                        )
                                    }
                                }
                            }
                            if (selectedGroup == null && invitableFriends.isNotEmpty()) {
                                Text(
                                    text = "Or pick specific friends (private to them & you)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    invitableFriends.forEach { friend ->
                                        val isPicked = friend.userId in selectedInvitedUids
                                        KithTonalPill(
                                            text = friend.displayName.substringBefore(" ").ifBlank { friend.displayName },
                                            selected = isPicked,
                                            onClick = {
                                                selectedInvitedUids = if (isPicked) {
                                                    selectedInvitedUids - friend.userId
                                                } else {
                                                    selectedInvitedUids + friend.userId
                                                }
                                            },
                                            modifier = Modifier.testTag("invite_friend_${friend.userId}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KithSecondaryButton(
                    text = "Template",
                    icon = Icons.Rounded.BookmarkAdd,
                    enabled = title.trim().length >= 2 || checklistRaw.isNotBlank(),
                    onClick = { showSaveTemplateDialog = true },
                    modifier = Modifier.weight(0.46f)
                )
                KithPrimaryButton(
                    text = if (isPollMode) "Launch poll" else "Add plan",
                    isLoading = isBusy,
                    enabled = !isBusy && title.trim().length >= 2 && locationName.trim().isNotEmpty(),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val items = checklistRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(30)
                        val status = if (isPollMode) EventStatus.PROPOSED else EventStatus.CONFIRMED
                        val proposedList = if (isPollMode) pollDates.toList() else emptyList()
                        val primaryDate = if (isPollMode) (pollDates.firstOrNull() ?: initialOpt1) else fixedDateEpochMs
                        onCreate(
                            selectedGroup,
                            title,
                            description,
                            selectedCategory,
                            status,
                            primaryDate,
                            proposedList,
                            locationName,
                            syncedLat,
                            syncedLng,
                            items,
                            recurrence.name,
                            if (selectedGroup == null) selectedInvitedUids.toList() else emptyList()
                        )
                    },
                    modifier = Modifier
                        .weight(0.55f)
                        .testTag("create_event_submit_button")
                )
            }
        }
    }

    if (showSaveTemplateDialog) {
        var tplName by remember(title) { mutableStateOf(title.trim().take(32)) }
        AlertDialog(
            onDismissRequest = { showSaveTemplateDialog = false },
            title = { Text("Save as template") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Reuse this plan's title, category, and checklist anytime in one tap.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    KithTextField(
                        value = tplName,
                        onValueChange = { tplName = it.take(32) },
                        label = "Template name",
                        placeholder = "e.g., Sunday brunch",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = tplName.trim().length >= 2,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val items = checklistRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(30)
                        onSaveCustomTemplate(
                            ChecklistTemplate(
                                id = "custom_${UUID.randomUUID().toString().take(8)}",
                                label = tplName.trim(),
                                iconKey = selectedCategory.iconKey,
                                items = items,
                                defaultTitle = title.trim().ifBlank { tplName.trim() },
                                defaultCategory = selectedCategory.name,
                                isCustom = true
                            )
                        )
                        showSaveTemplateDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveTemplateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditEventSheet(
    event: CircleEvent,
    onSave: (title: String, desc: String, cat: EventCategory, locationName: String, recurrenceRule: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(event.id) { mutableStateOf(event.title) }
    var description by remember(event.id) { mutableStateOf(event.description) }
    var locationName by remember(event.id) { mutableStateOf(event.locationName) }
    var category by remember(event.id) { mutableStateOf(event.categoryEnum()) }
    var recurrence by remember(event.id) { mutableStateOf(EventRecurrence.fromRaw(event.recurrenceRule)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        sheetState = com.example.ui.components.rememberKithLockedSheetState(),
        dragHandle = { com.example.ui.components.KithSheetDragHandle(onDismiss = onDismiss) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Edit plan", style = MaterialTheme.typography.headlineSmall)
            KithTextField(value = title, onValueChange = { title = it }, label = "Title", modifier = Modifier.fillMaxWidth())
            LocationSearchField(
                value = locationName,
                onValueChange = { locationName = it },
                onLocationSelected = { resolved -> locationName = resolved.label },
                label = "Search location",
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EventCategory.entries.forEach { cat ->
                    KithTonalPill(
                        text = cat.label,
                        selected = category == cat,
                        icon = KithIcons.resolveIcon(cat.iconKey),
                        onClick = { category = cat }
                    )
                }
            }
            Text("Repeat", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(EventRecurrence.entries, key = { it.name }) { opt ->
                    KithTonalPill(
                        text = opt.label,
                        selected = recurrence == opt,
                        onClick = { recurrence = opt }
                    )
                }
            }
            KithTextField(value = description, onValueChange = { description = it }, label = "Details", singleLine = false, maxLines = 3, modifier = Modifier.fillMaxWidth())
            KithPrimaryButton(
                text = "Save changes",
                enabled = title.trim().length >= 2 && locationName.trim().isNotBlank(),
                onClick = { onSave(title.trim(), description.trim(), category, locationName.trim(), recurrence.name) },
                modifier = Modifier.fillMaxWidth()
            )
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
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background
    ) {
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
                    text = "Start a DM or Group Space first.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                threads.forEach { thread ->
                    KithSurfaceCard(
                        onClick = { onSelectThread(thread) },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FriendAvatarBubble(iconKey = thread.emoji, photoB64 = thread.coverPhotoB64, size = 38.dp)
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

    val extColors = LocalKithExtendedColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Bring list · ${event.title}", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Tap an item to claim it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (event.checklistItems.isEmpty()) {
                Text("Nothing on the list yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                event.checklistItems.forEachIndexed { idx, item ->
                    val claimedByMe = item.endsWith("· $myName") || item.endsWith("• $myName")
                    KithSurfaceCard(
                        onClick = {
                            val updated = event.checklistItems.toMutableList()
                            val baseName = item.substringBefore("·").substringBefore("•").trim()
                            updated[idx] = if (claimedByMe) baseName else "$baseName · $myName"
                            onUpdateChecklist(updated)
                        },
                        containerColor = if (item.contains("·") || item.contains("•")) extColors.sageBg else MaterialTheme.colorScheme.surfaceContainer,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(item, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(
                                text = if (claimedByMe) "Claimed" else if (item.contains("·") || item.contains("•")) "Taken" else "Claim",
                                style = MaterialTheme.typography.labelMedium,
                                color = extColors.sageInk
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KithTextField(
                    value = newItemText,
                    onValueChange = { newItemText = it },
                    label = "Add item",
                    modifier = Modifier.weight(1f)
                )
                KithPrimaryButton(
                    text = "Add",
                    enabled = newItemText.isNotBlank(),
                    onClick = {
                        if (newItemText.isNotBlank()) {
                            onUpdateChecklist(event.checklistItems + newItemText.trim())
                            newItemText = ""
                        }
                    }
                )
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
