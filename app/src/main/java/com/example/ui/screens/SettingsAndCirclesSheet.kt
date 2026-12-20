package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GroupWork
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActivityNotification
import com.example.data.KithUserSettings
import com.example.data.NotificationCategory
import com.example.data.model.Circle
import com.example.ui.components.Base64Photo
import com.example.ui.components.KithEmptyState
import com.example.ui.components.KithPrimaryButton
import com.example.ui.components.KithSecondaryButton
import com.example.ui.components.KithSectionHeader
import com.example.ui.components.KithSpacing
import com.example.ui.components.KithSurfaceCard
import com.example.ui.theme.FreePingContainer
import com.example.ui.theme.FreePingGreen
import com.example.ui.theme.MistySage
import com.example.ui.theme.SageConfirmed
import com.example.ui.theme.SunsetTerracotta
import com.example.ui.theme.WarmCanvas
import com.example.ui.theme.WarmSandContainer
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
    settings: KithUserSettings,
    onSetShareBattery: (Boolean) -> Unit,
    onSetDefaultGhostLocation: (Boolean) -> Unit,
    onSetShowCalendarBusy: (Boolean) -> Unit,
    onSetShareNowSpinning: (Boolean) -> Unit,
    onSetMediaDataSaver: (Boolean) -> Unit,
    onSetNotificationToggle: (String, Boolean) -> Unit,
    onOpenCircleManager: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onSetShowCalendarBusy(granted)
    }

    fun ensureNotificationPermissionIfNeeded(enabled: Boolean) {
        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = WarmCanvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KithSpacing.xl)
                .padding(bottom = KithSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(KithSpacing.lg)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = WarmSandContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = SunsetTerracotta,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(text = "Settings", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Changes save automatically",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Privacy & Sharing
            KithSectionHeader(title = "Privacy & Sharing")
            KithSurfaceCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
            ) {
                SettingsSwitchRow(
                    title = "Share battery percentage",
                    subtitle = "Opt-in level shown on map pins & your profile",
                    checked = settings.shareBattery,
                    onCheckedChange = onSetShareBattery
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Private check-ins by default",
                    subtitle = "Keep your map pin hidden until you check in",
                    checked = settings.defaultGhostLocation,
                    onCheckedChange = onSetDefaultGhostLocation
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Show busy days from calendar",
                    subtitle = "Read-only dots on Plans without sharing event titles",
                    checked = settings.showCalendarBusy,
                    onCheckedChange = { enabled ->
                        if (enabled) calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                        else onSetShowCalendarBusy(false)
                    }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Share Now Spinning",
                    subtitle = "Show the Spotify track you pick on your profile",
                    checked = settings.shareNowSpinning,
                    onCheckedChange = onSetShareNowSpinning
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Data saver for uploads",
                    subtitle = "Use lighter uploads on slower connections",
                    checked = settings.mediaDataSaver,
                    onCheckedChange = onSetMediaDataSaver
                )
            }

            // Notification Hygiene
            KithSectionHeader(title = "Notifications")
            KithSurfaceCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
            ) {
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
                    title = "Bucket list updates",
                    subtitle = "New ideas, votes, and completed memories",
                    checked = settings.notifyBucketList,
                    onCheckedChange = {
                        ensureNotificationPermissionIfNeeded(it)
                        onSetNotificationToggle("bucket", it)
                    }
                )
            }

            // Account & Circles
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        thickness = 0.6.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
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
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = WarmCanvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KithSpacing.xl)
                .padding(bottom = KithSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(KithSpacing.md)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = "Friend Circles", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Switch between your private spaces or start a new one.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            circles.forEach { circle ->
                val isSelected = circle.id == activeCircleId
                KithSurfaceCard(
                    onClick = {
                        onSelectCircle(circle)
                        onDismiss()
                    },
                    containerColor = if (isSelected) MistySage else MaterialTheme.colorScheme.surfaceContainerLowest,
                    borderColor = if (isSelected) SageConfirmed else MaterialTheme.colorScheme.outlineVariant,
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
                                color = if (isSelected) SageConfirmed else WarmSandContainer,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.GroupWork,
                                        contentDescription = null,
                                        tint = if (isSelected) androidx.compose.ui.graphics.Color.White
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(text = circle.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${circle.memberUids.size} friends · ${circle.description.ifBlank { "Private circle" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSelected) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "Active circle", tint = SageConfirmed)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    items: List<ActivityNotification>,
    onSelectNotification: (ActivityNotification) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = WarmCanvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = KithSpacing.xl)
                .padding(bottom = KithSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(KithSpacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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

            if (items.isEmpty()) {
                KithEmptyState(
                    icon = Icons.Rounded.NotificationsNone,
                    title = "All caught up",
                    subtitle = "Free pings, moments, polls, plans, and bucket list updates show up here."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.forEach { item ->
                        val isFree = item.category == NotificationCategory.FREE_PINGS
                        KithSurfaceCard(
                            onClick = {
                                onSelectNotification(item)
                                onDismiss()
                            },
                            containerColor = if (isFree) FreePingContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isFree) FreePingGreen else WarmSandContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = notificationCategoryIcon(item.category),
                                            contentDescription = item.category.label,
                                            tint = if (isFree) androidx.compose.ui.graphics.Color.White else SunsetTerracotta,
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
}
