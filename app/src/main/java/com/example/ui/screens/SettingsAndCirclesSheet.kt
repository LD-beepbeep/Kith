package com.example.ui.screens

import com.example.ui.components.KithSheetDragHandle
import com.example.ui.components.rememberKithLockedSheetState

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GroupWork
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import com.example.BuildConfig
import com.example.data.KithDataExporter
import com.example.data.KithDiagnostics
import com.example.ui.components.KithFaqSheet
import com.example.ui.components.SendFeedbackDialog
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.ui.components.CropAspectPreset
import com.example.ui.components.PhotoCropDialog
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActivityNotification
import com.example.data.KithUserSettings
import com.example.data.NotificationCategory
import com.example.data.model.Circle
import com.example.data.model.CircleMember
import com.example.ui.CircleSpaceData
import com.example.ui.components.Base64Photo
import com.example.ui.components.FriendAvatarBubble
import com.example.ui.components.InviteQrDialog
import com.example.ui.components.InviteQrPreview
import com.example.ui.components.KithEmptyState
import com.example.ui.components.KithPrimaryButton
import com.example.ui.components.KithSecondaryButton
import com.example.ui.components.MAX_CIRCLE_NAME_LENGTH
import com.example.ui.components.KithSpacing
import com.example.ui.components.KithSurfaceCard
import com.example.ui.components.KithTextField
import com.example.ui.components.KithTonalPill
import com.example.ui.components.LocationSearchField
import com.example.ui.theme.KithInviteCodeTextStyle
import com.example.ui.theme.KithThemeCatalog
import com.example.ui.theme.KithThemePreset
import com.example.ui.theme.LocalKithExtendedColors
import com.example.ui.theme.LocalKithReducedMotion
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun notificationCategoryIcon(category: NotificationCategory): ImageVector = when (category) {
    NotificationCategory.MESSAGES -> Icons.Rounded.Forum
    NotificationCategory.FREE_PINGS -> Icons.Rounded.RadioButtonChecked
    NotificationCategory.MOMENTS -> Icons.Rounded.AutoAwesome
    NotificationCategory.POLLS -> Icons.Rounded.HowToVote
    NotificationCategory.EVENTS_COUNTDOWNS -> Icons.Rounded.CalendarMonth
    NotificationCategory.BUCKET_LIST -> Icons.Rounded.Checklist
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    space: CircleSpaceData,
    currentUserId: String,
    settings: KithUserSettings,
    isBusy: Boolean,
    onSetThemeId: (String) -> Unit,
    onSetNavBarStyle: (String) -> Unit,
    onSetShareBattery: (Boolean) -> Unit,
    onSetAutoUpdateLocationOnOpen: (Boolean) -> Unit = {},
    onSetDefaultGhostLocation: (Boolean) -> Unit,
    onSetShowCalendarBusy: (Boolean) -> Unit,
    onSetShowPersonalCalendar: (Boolean) -> Unit,
    onSetShareNowSpinning: (Boolean) -> Unit,
    onSetMediaDataSaver: (Boolean) -> Unit,
    onSetNotificationToggle: (String, Boolean) -> Unit,
    onSaveHomeSettings: (label: String?, lat: Double?, lng: Double?, shareHome: Boolean) -> Unit,
    onPrepareCoverPhoto: (Uri, (String) -> Unit) -> Unit,
    onUpdateCircleIdentity: (name: String, desc: String, coverPhotoB64: String?) -> Unit,
    onToggleCircleAdmin: (targetUid: String, makeAdmin: Boolean) -> Unit,
    onRemoveCircleMember: (targetUid: String) -> Unit,
    onGenerateInviteCode: ((String) -> Unit) -> Unit,
    onSetShareExistingInfo: (Boolean) -> Unit = {},
    onSyncExistingInfoNow: () -> Unit = {},
    onDeleteCircle: () -> Unit,
    onOpenFriendProfile: (CircleMember) -> Unit,
    onOpenCircleManager: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
    initialExpandCircle: Boolean = false,
    onSetShowReadReceipts: (Boolean) -> Unit = {},
    onSetShowTypingIndicator: (Boolean) -> Unit = {},
    onSetDefaultPhotoFilter: (String) -> Unit = {},
    onSetDefaultTravelMode: (String) -> Unit = {},
    onSetHapticsEnabled: (Boolean) -> Unit = {},
    onSetAutoSaveProfile: (Boolean) -> Unit = {},
    onResyncPushNotifications: () -> Unit = {},
    onClearPlanDraft: () -> Unit = {},
    onSetShowDecemberRecap: (Boolean) -> Unit = {},
    onOpenAnnualRecap: () -> Unit = {},
    onRestartOnboarding: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    locationSyncStatus: com.example.ui.LocationSyncStatus = com.example.ui.LocationSyncStatus.Idle,
    onRefreshLocationNow: () -> Unit = {}
) {
    val context = LocalContext.current
    val ext = LocalKithExtendedColors.current
    val reducedMotion = LocalKithReducedMotion.current
    val isAdmin = space.circle.isAdmin(currentUserId)
    val isOwner = space.circle.isOwner(currentUserId)
    val me = space.currentMember

    var expandAppearance by remember { mutableStateOf(false) }
    var expandCircle by remember(initialExpandCircle) { mutableStateOf(initialExpandCircle) }
    var expandPrivacy by remember { mutableStateOf(false) }
    var expandCalendar by remember { mutableStateOf(false) }
    var expandMusic by remember { mutableStateOf(false) }
    var expandNotifications by remember { mutableStateOf(false) }
    var expandProfileFeedback by remember { mutableStateOf(false) }
    var expandAbout by remember { mutableStateOf(false) }

    var activeInviteCode by remember(space.circle.inviteCode) { mutableStateOf(space.circle.inviteCode) }
    var copiedNotice by remember { mutableStateOf(false) }
    var editCircleName by remember(space.circle.id, space.circle.name) { mutableStateOf(space.circle.name) }
    var editCircleDesc by remember(space.circle.id, space.circle.description) { mutableStateOf(space.circle.description) }
    var editCircleCover by remember(space.circle.id, space.circle.coverPhotoB64) { mutableStateOf(space.circle.coverPhotoB64) }

    var homeAddressLabel by remember(me) { mutableStateOf(me?.homeAddressLabel ?: space.userAccount.homeAddressLabel.orEmpty()) }
    var homeLat by remember(me) { mutableStateOf(me?.homeLat ?: space.userAccount.homeLat) }
    var homeLng by remember(me) { mutableStateOf(me?.homeLng ?: space.userAccount.homeLng) }
    var shareHomeAddress by remember(me) { mutableStateOf(me?.shareHomeAddress ?: space.userAccount.shareHomeAddress) }

    var memberToRemove by remember { mutableStateOf<CircleMember?>(null) }
    var confirmDeleteCircle by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var showInviteQr by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }
    var diagnosticsCopied by remember { mutableStateOf(false) }
    var showFaq by remember { mutableStateOf(false) }
    var locationPermGranted by remember {
        mutableStateOf(
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_FINE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner, context) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                locationPermGranted =
                    androidx.core.content.ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.ACCESS_FINE_LOCATION
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
                        androidx.core.content.ContextCompat.checkSelfPermission(
                            context,
                            android.Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val autoLocationPermLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[android.Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true
        locationPermGranted = granted
        if (granted) {
            onSetAutoUpdateLocationOnOpen(true)
        } else {
            onShowMessage("Location permission is needed to update your map pin on app open.")
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    var pendingCalendarAction by remember { mutableStateOf<String?>(null) }
    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        when (pendingCalendarAction) {
            "busy" -> onSetShowCalendarBusy(granted)
            "personal" -> onSetShowPersonalCalendar(granted)
        }
        pendingCalendarAction = null
    }

    var pendingCircleCropUri by remember { mutableStateOf<Uri?>(null) }
    val circleCoverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pendingCircleCropUri = uri
    }

    pendingCircleCropUri?.let { uriToCrop ->
        PhotoCropDialog(
            sourceUri = uriToCrop,
            title = "Crop circle cover",
            isCircularMask = false,
            allowAspectChange = true,
            initialAspect = CropAspectPreset.WIDE,
            availableAspects = listOf(CropAspectPreset.WIDE, CropAspectPreset.LANDSCAPE, CropAspectPreset.SQUARE),
            maxOutputDim = 720,
            onDismiss = { pendingCircleCropUri = null },
            onCropped = { result ->
                pendingCircleCropUri = null
                editCircleCover = result.jpegBase64
            }
        )
    }

    fun ensureNotificationPermissionIfNeeded(enabled: Boolean) {
        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val settingsListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val blockSheetDismissOnScroll = remember {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
            ): androidx.compose.ui.geometry.Offset {
                // Consume leftover vertical scroll so fast flings inside Settings never swipe-dismiss the sheet
                return androidx.compose.ui.geometry.Offset(x = 0f, y = available.y)
            }

            override suspend fun onPostFling(
                consumed: androidx.compose.ui.unit.Velocity,
                available: androidx.compose.ui.unit.Velocity
            ): androidx.compose.ui.unit.Velocity {
                return androidx.compose.ui.unit.Velocity(x = 0f, y = available.y)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberKithLockedSheetState(),
        dragHandle = { KithSheetDragHandle(onDismiss = onDismiss) },
        containerColor = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            state = settingsListState,
            modifier = Modifier
                .fillMaxWidth()
                .nestedScroll(blockSheetDismissOnScroll),
            contentPadding = PaddingValues(
                start = KithSpacing.xl,
                end = KithSpacing.xl,
                bottom = KithSpacing.xxl
            ),
            verticalArrangement = Arrangement.spacedBy(KithSpacing.md)
        ) {
            item(key = "settings_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column {
                        Text(text = "Settings", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "Themes, circle, privacy & alerts — saved automatically",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 1. Appearance (10 Themes + Nav Bar Style)
            item(key = "section_appearance") {
                SettingsCollapsibleCard(
                    title = "Appearance",
                    subtitle = "${KithThemeCatalog.presetFor(settings.themeId).name} · ${settings.navBarStyle.replaceFirstChar { it.uppercase() }} nav bar",
                    icon = Icons.Rounded.Palette,
                    expanded = expandAppearance,
                    onToggle = { expandAppearance = !expandAppearance },
                    reducedMotion = reducedMotion,
                    testTag = "settings_section_appearance"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Light themes",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(KithThemeCatalog.lightPresets, key = { it.id }) { preset ->
                                ThemeSwatchCard(
                                    preset = preset,
                                    selected = settings.themeId == preset.id,
                                    onClick = { onSetThemeId(preset.id) }
                                )
                            }
                        }

                        Text(
                            text = "Dark themes",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(KithThemeCatalog.darkPresets, key = { it.id }) { preset ->
                                ThemeSwatchCard(
                                    preset = preset,
                                    selected = settings.themeId == preset.id,
                                    onClick = { onSetThemeId(preset.id) }
                                )
                            }
                        }

                        SettingsDivider()
                        Text(
                            text = "Floating navigation bar",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("auto" to "Auto", "dark" to "Dark", "light" to "Light").forEach { (key, label) ->
                                KithTonalPill(
                                    text = label,
                                    selected = settings.navBarStyle == key,
                                    onClick = { onSetNavBarStyle(key) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 2. This Circle (Moved here so all settings live in one unified hub)
            item(key = "section_circle") {
                SettingsCollapsibleCard(
                    title = "This circle",
                    subtitle = "${space.circle.name} · ${space.members.size} friends",
                    icon = Icons.Rounded.GroupWork,
                    expanded = expandCircle,
                    onToggle = { expandCircle = !expandCircle },
                    reducedMotion = reducedMotion,
                    testTag = "settings_section_circle"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Invite code block
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ext.amberBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = ext.amberInk,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Invite code",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = ext.amberInk
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            copiedNotice = false
                                            onGenerateInviteCode { activeInviteCode = it }
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier.testTag("refresh_invite_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Generate new invite code",
                                            tint = ext.amberInk
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    InviteQrPreview(
                                        inviteCode = activeInviteCode,
                                        sizeDp = 88,
                                        modifier = Modifier
                                            .clickable { showInviteQr = true }
                                            .testTag("invite_qr_preview")
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = activeInviteCode,
                                                    style = KithInviteCodeTextStyle,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        KithSecondaryButton(
                                            text = "Show QR",
                                            icon = Icons.Rounded.QrCode2,
                                            onClick = { showInviteQr = true },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("show_invite_qr_button")
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    KithSecondaryButton(
                                        text = if (copiedNotice) "Copied" else "Copy",
                                        icon = if (copiedNotice) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Kith Invite Code", activeInviteCode))
                                            copiedNotice = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("copy_invite_code_button")
                                    )
                                    KithPrimaryButton(
                                        text = "Share",
                                        icon = Icons.Rounded.Share,
                                        onClick = {
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "Join my private circle \"${space.circle.name}\" on Kith using code: $activeInviteCode"
                                                )
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Share invite code"))
                                        },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("share_invite_code_button")
                                    )
                                }
                                HorizontalDivider(
                                    color = ext.amberInk.copy(alpha = 0.16f),
                                    thickness = 0.8.dp
                                )
                                if (isAdmin) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = !isBusy) {
                                                onSetShareExistingInfo(!space.circle.shareExistingInfoWithNewMembers)
                                            }
                                            .padding(vertical = 2.dp)
                                            .testTag("share_existing_info_row"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "Share existing circle info",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = ext.amberInk
                                            )
                                            Text(
                                                text = "New members get past polls, posts, stories, plans, and group chats",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ext.amberInk.copy(alpha = 0.82f)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Switch(
                                            checked = space.circle.shareExistingInfoWithNewMembers,
                                            onCheckedChange = { onSetShareExistingInfo(it) },
                                            enabled = !isBusy,
                                            modifier = Modifier.testTag("share_existing_info_switch")
                                        )
                                    }
                                    if (space.circle.shareExistingInfoWithNewMembers) {
                                        KithSecondaryButton(
                                            text = "Share all existing info now",
                                            icon = Icons.Rounded.Refresh,
                                            onClick = onSyncExistingInfoNow,
                                            enabled = !isBusy,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("sync_existing_info_button")
                                        )
                                    }
                                } else {
                                    Text(
                                        text = if (space.circle.shareExistingInfoWithNewMembers) {
                                            "Existing circle info is shared with new members."
                                        } else {
                                            "Only new items are shared with future members."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.amberInk.copy(alpha = 0.85f),
                                        modifier = Modifier.testTag("share_existing_info_status")
                                    )
                                }
                            }
                        }

                        if (isAdmin) {
                            SettingsDivider()
                            Text(
                                text = "Circle identity",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!editCircleCover.isNullOrBlank()) {
                                Box {
                                    Base64Photo(
                                        base64 = editCircleCover.orEmpty(),
                                        contentDescription = "Circle cover",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(112.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                    )
                                    IconButton(
                                        onClick = { editCircleCover = null },
                                        modifier = Modifier.align(Alignment.TopEnd)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.background.copy(alpha = 0.88f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove cover",
                                                modifier = Modifier.padding(6.dp).size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            KithSecondaryButton(
                                text = if (editCircleCover.isNullOrBlank()) "Add cover photo" else "Change cover photo",
                                icon = Icons.Rounded.PhotoCamera,
                                onClick = {
                                    circleCoverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            KithTextField(
                                value = editCircleName,
                                onValueChange = { editCircleName = it.take(MAX_CIRCLE_NAME_LENGTH) },
                                label = "Circle name (${editCircleName.length}/$MAX_CIRCLE_NAME_LENGTH)",
                                modifier = Modifier.fillMaxWidth()
                            )
                            KithTextField(
                                value = editCircleDesc,
                                onValueChange = { editCircleDesc = it },
                                label = "Description",
                                singleLine = false,
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            KithPrimaryButton(
                                text = "Save circle identity",
                                isLoading = isBusy,
                                enabled = !isBusy && editCircleName.trim().length >= 2,
                                onClick = {
                                    onUpdateCircleIdentity(editCircleName.trim(), editCircleDesc.trim(), editCircleCover)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        SettingsDivider()
                        Text(
                            text = "Members (${space.members.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            space.members.forEach { member ->
                                val memberIsOwner = space.circle.isOwner(member.userId)
                                val memberIsAdmin = space.circle.isAdmin(member.userId)
                                Surface(
                                    onClick = {
                                        if (member.userId != currentUserId) {
                                            onDismiss()
                                            onOpenFriendProfile(member)
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        FriendAvatarBubble(
                                            iconKey = member.avatarEmoji,
                                            photoB64 = member.avatarPhotoB64,
                                            size = 38.dp,
                                            isFreeNow = member.isFreeNow()
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = member.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (memberIsOwner || memberIsAdmin) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = if (memberIsOwner) ext.amberBg else ext.sageBg
                                                    ) {
                                                        Text(
                                                            text = if (memberIsOwner) "Owner" else "Admin",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (memberIsOwner) ext.amberInk else ext.sageInk,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = member.handle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isAdmin && !memberIsOwner && member.userId != currentUserId) {
                                            Row {
                                                IconButton(onClick = { onToggleCircleAdmin(member.userId, !memberIsAdmin) }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                                        contentDescription = if (memberIsAdmin) "Remove admin" else "Make admin",
                                                        tint = if (memberIsAdmin) ext.sageInk else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                IconButton(onClick = { memberToRemove = member }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PersonRemove,
                                                        contentDescription = "Remove member",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        } else if (member.userId == currentUserId) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceContainerLowest
                                            ) {
                                                Text(
                                                    text = "You",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (isOwner) {
                            SettingsDivider()
                            OutlinedButton(
                                onClick = { confirmDeleteCircle = true },
                                enabled = !isBusy,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("delete_circle_button")
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Delete circle permanently", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // 3. Privacy & Home
            item(key = "section_privacy") {
                SettingsCollapsibleCard(
                    title = "Privacy & Home",
                    subtitle = "Home pin, battery & check-in visibility",
                    icon = Icons.Rounded.Shield,
                    expanded = expandPrivacy,
                    onToggle = { expandPrivacy = !expandPrivacy },
                    reducedMotion = reducedMotion,
                    testTag = "settings_section_privacy"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LocationSearchField(
                            value = homeAddressLabel,
                            onValueChange = {
                                homeAddressLabel = it
                                homeLat = null
                                homeLng = null
                            },
                            onLocationSelected = { loc ->
                                homeAddressLabel = loc.label
                                homeLat = loc.latitude
                                homeLng = loc.longitude
                            },
                            label = "Your home address or neighborhood",
                            leadingIcon = Icons.Rounded.Home,
                            modifier = Modifier.fillMaxWidth()
                        )
                        SettingsSwitchRow(
                            title = "Show home on circle map",
                            subtitle = "Let friends see and navigate to your pinned home",
                            checked = shareHomeAddress,
                            onCheckedChange = { shareHomeAddress = it }
                        )
                        KithSecondaryButton(
                            text = "Save home pin",
                            icon = Icons.Rounded.Home,
                            enabled = !isBusy,
                            onClick = {
                                onSaveHomeSettings(
                                    homeAddressLabel.trim().ifBlank { null },
                                    homeLat,
                                    homeLng,
                                    shareHomeAddress
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Share battery percentage",
                            subtitle = "Opt-in level shown on map pins & your profile",
                            checked = settings.shareBattery,
                            onCheckedChange = onSetShareBattery
                        )
                        SettingsDivider()
                        val lastLocLabel = me?.locationLabel?.takeIf { it.isNotBlank() && me.locationSharing }
                        val lastLocFresh = if (lastLocLabel != null && me.locationUpdatedAt != null) {
                            "Last synced: $lastLocLabel · ${com.example.ui.components.formatRelativeTime(me.locationUpdatedAt)}"
                        } else null
                        val gpsEnabled = remember(locationPermGranted, locationSyncStatus) {
                            com.example.data.LocationHelper.isDeviceLocationEnabled(context)
                        }
                        SettingsSwitchRow(
                            title = "Update location when opening Kith",
                            subtitle = when (locationSyncStatus) {
                                is com.example.ui.LocationSyncStatus.Updating ->
                                    "Updating your pin across all circles…"
                                is com.example.ui.LocationSyncStatus.Updated ->
                                    "Synced ${locationSyncStatus.label} · ${com.example.ui.components.formatRelativeTime(com.google.firebase.Timestamp(java.util.Date(locationSyncStatus.atMs)))}"
                                is com.example.ui.LocationSyncStatus.Error ->
                                    locationSyncStatus.reason
                                com.example.ui.LocationSyncStatus.Idle -> when {
                                    settings.autoUpdateLocationOnOpen && !locationPermGranted ->
                                        "Tap to grant location permission so your pin can refresh on open"
                                    settings.autoUpdateLocationOnOpen && !gpsEnabled ->
                                        "Device GPS/Location is turned off"
                                    settings.autoUpdateLocationOnOpen && settings.defaultGhostLocation ->
                                        "Paused while Private check-ins is turned on"
                                    settings.autoUpdateLocationOnOpen && lastLocFresh != null ->
                                        lastLocFresh
                                    else ->
                                        "Silently refreshes your map pin across all circles and shows how long ago it updated"
                                }
                            },
                            checked = settings.autoUpdateLocationOnOpen && locationPermGranted,
                            onCheckedChange = { enabled ->
                                if (enabled && !locationPermGranted) {
                                    autoLocationPermLauncher.launch(
                                        arrayOf(
                                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                                            android.Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                } else {
                                    onSetAutoUpdateLocationOnOpen(enabled)
                                }
                            }
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KithSecondaryButton(
                                text = if (locationSyncStatus is com.example.ui.LocationSyncStatus.Updating) "Updating…" else "Update location now",
                                icon = Icons.Rounded.MyLocation,
                                enabled = locationSyncStatus !is com.example.ui.LocationSyncStatus.Updating,
                                onClick = {
                                    if (!locationPermGranted) {
                                        autoLocationPermLauncher.launch(
                                            arrayOf(
                                                android.Manifest.permission.ACCESS_FINE_LOCATION,
                                                android.Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    } else {
                                        onRefreshLocationNow()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_refresh_location_now")
                            )
                            val showGpsSettings = !gpsEnabled || (locationSyncStatus is com.example.ui.LocationSyncStatus.Error && locationSyncStatus.isGpsOff)
                            if (showGpsSettings) {
                                KithSecondaryButton(
                                    text = "GPS settings",
                                    icon = Icons.Rounded.Settings,
                                    onClick = { com.example.data.LocationHelper.openDeviceLocationSettings(context) },
                                    modifier = Modifier.testTag("settings_open_location_settings")
                                )
                            }
                        }
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Private check-ins by default",
                            subtitle = "Keep your map pin hidden until you check in",
                            checked = settings.defaultGhostLocation,
                            onCheckedChange = onSetDefaultGhostLocation
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Read receipts",
                            subtitle = "Share when you read messages (shown in Message info)",
                            checked = settings.showReadReceipts,
                            onCheckedChange = onSetShowReadReceipts
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Typing indicators",
                            subtitle = "Show when you're typing in direct & group chats",
                            checked = settings.showTypingIndicator,
                            onCheckedChange = onSetShowTypingIndicator
                        )
                    }
                }
            }

            // 4. Calendar
            item(key = "section_calendar") {
                SettingsCollapsibleCard(
                    title = "Calendar",
                    subtitle = "Private personal schedule inside Plans",
                    icon = Icons.Rounded.CalendarMonth,
                    expanded = expandCalendar,
                    onToggle = { expandCalendar = !expandCalendar },
                    reducedMotion = reducedMotion,
                    testTag = "settings_section_calendar"
                ) {
                    Column {
                        SettingsSwitchRow(
                            title = "Show my personal calendar",
                            subtitle = "View your own events inside Plans — stays private on this device",
                            checked = settings.showPersonalCalendar,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    pendingCalendarAction = "personal"
                                    calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                                } else {
                                    onSetShowPersonalCalendar(false)
                                }
                            }
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Show busy days from calendar",
                            subtitle = "Read-only dots on Plans without sharing event titles",
                            checked = settings.showCalendarBusy,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    pendingCalendarAction = "busy"
                                    calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                                } else {
                                    onSetShowCalendarBusy(false)
                                }
                            }
                        )
                    }
                }
            }

            // 5. Music, Photos & Travel
            item(key = "section_music") {
                SettingsCollapsibleCard(
                    title = "Photos, Travel & Music",
                    subtitle = "Default filter, ETA mode & upload quality",
                    icon = Icons.Rounded.MusicNote,
                    expanded = expandMusic,
                    onToggle = { expandMusic = !expandMusic },
                    reducedMotion = reducedMotion,
                    testTag = "settings_section_music"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Default photo filter",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("ORIGINAL" to "Original", "WARM" to "Warm", "FILM" to "Film", "NOIR" to "Noir", "FADE" to "Fade", "VIVID" to "Vivid"), key = { it.first }) { (key, label) ->
                                KithTonalPill(
                                    text = label,
                                    selected = settings.defaultPhotoFilter.equals(key, ignoreCase = true),
                                    onClick = { onSetDefaultPhotoFilter(key) }
                                )
                            }
                        }
                        SettingsDivider()
                        Text(
                            text = "Default travel mode for ETAs",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("WALK" to "Walk", "BIKE" to "Bike", "DRIVE" to "Drive").forEach { (key, label) ->
                                KithTonalPill(
                                    text = label,
                                    selected = settings.defaultTravelMode.equals(key, ignoreCase = true),
                                    onClick = { onSetDefaultTravelMode(key) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Share Now Spinning",
                            subtitle = "Show your spinning songs on your profile",
                            checked = settings.shareNowSpinning,
                            onCheckedChange = onSetShareNowSpinning
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Data saver for uploads",
                            subtitle = "Keeps shared photos and clips extra light for faster loading",
                            checked = settings.mediaDataSaver,
                            onCheckedChange = onSetMediaDataSaver
                        )
                    }
                }
            }

            // 5b. Profile & Feedback
            item(key = "section_profile_feedback") {
                SettingsCollapsibleCard(
                    title = "Profile & Feedback",
                    subtitle = "Auto-save & touch haptics",
                    icon = Icons.Rounded.AutoAwesome,
                    expanded = expandProfileFeedback,
                    onToggle = { expandProfileFeedback = !expandProfileFeedback },
                    reducedMotion = reducedMotion,
                    testTag = "settings_section_profile_feedback"
                ) {
                    Column {
                        SettingsSwitchRow(
                            title = "Auto-save profile edits",
                            subtitle = "Save changes quietly as you type",
                            checked = settings.autoSaveProfile,
                            onCheckedChange = onSetAutoSaveProfile
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Haptic feedback",
                            subtitle = "Subtle taps for reactions, toggles & voice notes",
                            checked = settings.hapticsEnabled,
                            onCheckedChange = onSetHapticsEnabled
                        )
                    }
                }
            }

            // 6. Notifications
            item(key = "section_notifications") {
                SettingsCollapsibleCard(
                    title = "Notifications",
                    subtitle = "Choose what pings you",
                    icon = Icons.Rounded.Notifications,
                    expanded = expandNotifications,
                    onToggle = { expandNotifications = !expandNotifications },
                    reducedMotion = reducedMotion,
                    testTag = "settings_section_notifications"
                ) {
                    Column {
                        SettingsSwitchRow(
                            title = "I'm free pings",
                            subtitle = "Tap alert to jump straight into a DM",
                            checked = settings.notifyFreePings,
                            onCheckedChange = {
                                ensureNotificationPermissionIfNeeded(it)
                                onSetNotificationToggle("free", it)
                            }
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Messages & replies",
                            subtitle = "Direct chats, group spaces, and voice notes",
                            checked = settings.notifyMessages,
                            onCheckedChange = {
                                ensureNotificationPermissionIfNeeded(it)
                                onSetNotificationToggle("messages", it)
                            }
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Moments & stories",
                            subtitle = "When friends share a 24h moment",
                            checked = settings.notifyMoments,
                            onCheckedChange = {
                                ensureNotificationPermissionIfNeeded(it)
                                onSetNotificationToggle("moments", it)
                            }
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Polls & results",
                            subtitle = "New group votes and final outcomes",
                            checked = settings.notifyPolls,
                            onCheckedChange = {
                                ensureNotificationPermissionIfNeeded(it)
                                onSetNotificationToggle("polls", it)
                            }
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Plans & countdowns",
                            subtitle = "Calendar dates and upcoming milestones",
                            checked = settings.notifyEventsCountdowns,
                            onCheckedChange = {
                                ensureNotificationPermissionIfNeeded(it)
                                onSetNotificationToggle("events", it)
                            }
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Shared list updates",
                            subtitle = "New ideas, votes, and completed memories",
                            checked = settings.notifyBucketList,
                            onCheckedChange = {
                                ensureNotificationPermissionIfNeeded(it)
                                onSetNotificationToggle("bucket", it)
                            }
                        )
                        SettingsDivider()
                        Text(
                            text = "Smart alerts",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                        )
                        SettingsSwitchRow(
                            title = "Group burst alerts",
                            subtitle = "Collapse rapid group messages into one calm alert per chat",
                            checked = settings.groupBurstAlerts,
                            onCheckedChange = { onSetNotificationToggle("burst", it) }
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            title = "Only @mentions in groups",
                            subtitle = "DMs, replies, @mentions, and free pings always come through",
                            checked = settings.onlyMentionsInGroups,
                            onCheckedChange = { onSetNotificationToggle("mentions_only", it) }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        KithSecondaryButton(
                            text = "Refresh push notifications",
                            icon = Icons.Rounded.Refresh,
                            onClick = {
                                ensureNotificationPermissionIfNeeded(true)
                                onResyncPushNotifications()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 7. About Kith
            item(key = "section_about") {
                val appVersion = remember {
                    runCatching {
                        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: BuildConfig.VERSION_NAME
                    }.getOrDefault(BuildConfig.VERSION_NAME)
                }
                SettingsCollapsibleCard(
                    title = "About Kith",
                    subtitle = "Version $appVersion · Creator, privacy & credits",
                    icon = Icons.Rounded.Info,
                    expanded = expandAbout,
                    onToggle = { expandAbout = !expandAbout },
                    reducedMotion = reducedMotion,
                    testTag = "settings_section_about"
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.GroupWork,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Kith",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "Private circles for friends & family",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "v$appVersion",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                SettingsDivider()
                                Text(
                                    text = "Made by Lars Dehairs · lars.dehairs@gmail.com",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Invite-only & ad-free. Phone calendars stay on-device and expired Moments are deleted automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("OpenStreetMap", "Deezer", "Firebase").forEach { credit ->
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                                        ) {
                                            Text(
                                                text = credit,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        SettingsDivider()

                        SettingsSwitchRow(
                            title = "December year recap",
                            subtitle = "Enable your circle's year-in-review summary",
                            checked = settings.showDecemberRecap,
                            onCheckedChange = onSetShowDecemberRecap
                        )

                        KithSecondaryButton(
                            text = "Year in Kith recap",
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = {
                                onDismiss()
                                onOpenAnnualRecap()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("preview_annual_recap_button")
                        )

                        SettingsDivider()

                        KithSecondaryButton(
                            text = "Export circle data (JSON)",
                            icon = Icons.Rounded.Download,
                            onClick = {
                                KithDataExporter.exportAndShare(context, space)
                                    .onSuccess { onShowMessage("Export ready to save or share") }
                                    .onFailure { onShowMessage("Could not export circle data") }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("export_circle_data_button")
                        )

                        KithSecondaryButton(
                            text = "FAQ & Help",
                            icon = Icons.Rounded.Info,
                            onClick = { showFaq = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_faq_button")
                        )

                        KithSecondaryButton(
                            text = "Open Kith Web",
                            icon = Icons.Rounded.OpenInBrowser,
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://ld-beepbeep.github.io/Kith-WEB/"))
                                    )
                                }.onFailure {
                                    onShowMessage("Could not open browser")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_kith_web_button")
                        )

                        KithSecondaryButton(
                            text = "Send feedback to Lars",
                            icon = Icons.Rounded.Email,
                            onClick = { showFeedbackDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_feedback_button")
                        )

                        SettingsDivider()

                        val errorCount = remember(showDiagnostics) { KithDiagnostics.totalErrorCount() }
                        val entries = remember(showDiagnostics) { KithDiagnostics.snapshot() }
                        Surface(
                            onClick = { showDiagnostics = !showDiagnostics },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("toggle_diagnostics_button")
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.HealthAndSafety,
                                            contentDescription = null,
                                            tint = if (errorCount == 0) ext.sageInk else MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Health & diagnostics",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = if (errorCount == 0) "No errors this session · Push ${if (settings.notifyMessages) "on" else "off"}"
                                                else "$errorCount error(s) logged this session",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ExpandMore,
                                        contentDescription = if (showDiagnostics) "Collapse diagnostics" else "Expand diagnostics",
                                        modifier = Modifier.rotate(if (showDiagnostics) 180f else 0f)
                                    )
                                }
                                if (showDiagnostics) {
                                    if (entries.isEmpty()) {
                                        Text(
                                            text = "Everything is running cleanly. Recent non-private errors and events appear here automatically.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Text(
                                            text = entries.take(5).joinToString("\n") { "${it.level} ${it.source}: ${it.message}" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    KithSecondaryButton(
                                        text = if (diagnosticsCopied) "Copied report" else "Copy diagnostics report",
                                        icon = if (diagnosticsCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            val report = KithDiagnostics.buildReport(context, pushEnabled = settings.notifyMessages)
                                            cm?.setPrimaryClip(ClipData.newPlainText("Kith Diagnostics", report))
                                            diagnosticsCopied = true
                                            onShowMessage("Diagnostics report copied")
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        if (settings.planDraftRaw.isNotBlank()) {
                            SettingsDivider()
                            KithSecondaryButton(
                                text = "Clear saved plan draft",
                                icon = Icons.Rounded.DeleteForever,
                                onClick = onClearPlanDraft,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Account Actions
            item(key = "section_account") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    KithSecondaryButton(
                        text = "Restart onboarding",
                        icon = Icons.Rounded.RestartAlt,
                        onClick = {
                            onDismiss()
                            onRestartOnboarding()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("restart_onboarding_button")
                    )

                    KithSecondaryButton(
                        text = "Switch or add friend circles",
                        icon = Icons.Rounded.GroupWork,
                        onClick = {
                            onDismiss()
                            onOpenCircleManager()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onSignOut()
                        },
                        shape = CircleShape,
                        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign out", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    memberToRemove?.let { target ->
        AlertDialog(
            onDismissRequest = { memberToRemove = null },
            title = { Text("Remove ${target.displayName}?") },
            text = { Text("They will no longer have access to ${space.circle.name}.") },
            confirmButton = {
                TextButton(onClick = {
                    onRemoveCircleMember(target.userId)
                    memberToRemove = null
                }) { Text("Remove", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { memberToRemove = null }) { Text("Cancel") }
            }
        )
    }

    if (showInviteQr) {
        InviteQrDialog(
            circleName = space.circle.name,
            inviteCode = activeInviteCode,
            copied = copiedNotice,
            onCopyCode = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("Kith Invite Code", activeInviteCode))
                copiedNotice = true
            },
            onShare = {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Join my private circle \"${space.circle.name}\" on Kith using code: $activeInviteCode"
                    )
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share invite code"))
            },
            onDismiss = { showInviteQr = false }
        )
    }

    if (showFaq) {
        KithFaqSheet(onDismiss = { showFaq = false })
    }

    if (showFeedbackDialog) {
        SendFeedbackDialog(
            recipientEmail = "lars.dehairs@gmail.com",
            onFeedbackSentToast = onShowMessage,
            onDismiss = { showFeedbackDialog = false }
        )
    }

    if (confirmDeleteCircle) {
        AlertDialog(
            onDismissRequest = { confirmDeleteCircle = false },
            title = { Text("Delete \"${space.circle.name}\"?") },
            text = {
                Text("This permanently deletes the circle, its posts, chats, plans, map pins, and shared list for every member. This cannot be undone.")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDeleteCircle = false
                    onDismiss()
                    onDeleteCircle()
                }) {
                    Text("Delete forever", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteCircle = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsCollapsibleCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    reducedMotion: Boolean,
    testTag: String,
    content: @Composable () -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(if (reducedMotion) 0 else 200),
        label = "chevron_$title"
    )
    KithSurfaceCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.rotate(chevronRotation)
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = if (reducedMotion) fadeIn(tween(0)) else fadeIn(tween(180)) + expandVertically(tween(220)),
            exit = if (reducedMotion) fadeOut(tween(0)) else fadeOut(tween(140)) + shrinkVertically(tween(180))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun ThemeSwatchCard(
    preset: KithThemePreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = preset.previewCard,
        border = BorderStroke(
            width = if (selected) 2.dp else 0.9.dp,
            color = if (selected) preset.previewAccent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .width(126.dp)
            .testTag("theme_preset_${preset.id}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(preset.previewCanvas)
                    .border(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(preset.previewAccent)
                    )
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(preset.extended.navBarContainer)
                    )
                }
                if (selected) {
                    Surface(
                        shape = CircleShape,
                        color = preset.previewAccent,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(18.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected theme",
                                tint = preset.colorScheme.onPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = preset.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = preset.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        thickness = 0.6.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CircleSwitcherSheet(
    circles: List<Circle>,
    activeCircleId: String,
    onSelectCircle: (Circle) -> Unit,
    onAddAnotherCircle: () -> Unit,
    onOpenCircleSettings: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val ext = LocalKithExtendedColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberKithLockedSheetState(),
        dragHandle = { KithSheetDragHandle(onDismiss = onDismiss) },
        containerColor = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                start = KithSpacing.xl,
                end = KithSpacing.xl,
                bottom = KithSpacing.xxl
            ),
            verticalArrangement = Arrangement.spacedBy(KithSpacing.md)
        ) {
            item(key = "switcher_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = "Friend Circles", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Switch between your private spaces or start a new one.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(circles, key = { it.id }) { circle ->
                val isSelected = circle.id == activeCircleId
                KithSurfaceCard(
                    onClick = {
                        onSelectCircle(circle)
                        onDismiss()
                    },
                    containerColor = if (isSelected) ext.sageBg else MaterialTheme.colorScheme.surfaceContainerLowest,
                    borderColor = if (isSelected) ext.sageInk else MaterialTheme.colorScheme.outlineVariant,
                    borderWidth = if (isSelected) 1.5.dp else 0.8.dp,
                    shape = RoundedCornerShape(22.dp),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!circle.coverPhotoB64.isNullOrBlank()) {
                            Base64Photo(
                                base64 = circle.coverPhotoB64,
                                contentDescription = circle.name,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) ext.sageInk else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.GroupWork,
                                        contentDescription = null,
                                        tint = if (isSelected) Color.White
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = circle.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = if (circle.isFamily()) ext.amberBg else MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = if (circle.isFamily()) "Family" else "Friends",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (circle.isFamily()) ext.amberInk else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${circle.memberUids.size} members · ${circle.description.ifBlank { "Private circle" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSelected) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Active circle", tint = ext.sageInk)
                        }
                    }
                }
            }

            item(key = "switcher_actions") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    KithSecondaryButton(
                        text = "Circle settings",
                        icon = Icons.Rounded.Tune,
                        onClick = {
                            onDismiss()
                            onOpenCircleSettings()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    KithPrimaryButton(
                        text = "Join or start another circle",
                        icon = Icons.Rounded.Add,
                        onClick = {
                            onDismiss()
                            onAddAnotherCircle()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    items: List<ActivityNotification>,
    onSelectNotification: (ActivityNotification) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalKithExtendedColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberKithLockedSheetState(),
        dragHandle = { KithSheetDragHandle(onDismiss = onDismiss) },
        containerColor = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                start = KithSpacing.xl,
                end = KithSpacing.xl,
                bottom = KithSpacing.xxl
            ),
            verticalArrangement = Arrangement.spacedBy(KithSpacing.sm)
        ) {
            item(key = "notif_header") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Activity", style = MaterialTheme.typography.headlineSmall)
                    TextButton(onClick = {
                        onDismiss()
                        onOpenSettings()
                    }) {
                        Text("Alerts", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (items.isEmpty()) {
                item(key = "notif_empty") {
                    KithEmptyState(
                        icon = Icons.Rounded.NotificationsNone,
                        title = "All caught up",
                        subtitle = "Free pings, moments, polls, plans, and shared list updates show up here."
                    )
                }
            } else {
                items(items, key = { it.id }) { item ->
                    val isFree = item.category == NotificationCategory.FREE_PINGS
                    KithSurfaceCard(
                        onClick = {
                            onSelectNotification(item)
                            onDismiss()
                        },
                        containerColor = if (isFree) ext.freeBg else MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(20.dp),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isFree) ext.freeInk else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = notificationCategoryIcon(item.category),
                                        contentDescription = item.category.label,
                                        tint = if (isFree) Color.White else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(item.timestampMs)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
