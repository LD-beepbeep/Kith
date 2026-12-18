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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GroupWork
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ActivityNotification
import com.example.data.AppearanceMode
import com.example.data.CardDensity
import com.example.data.CompressionPreset
import com.example.data.CornerStyle
import com.example.data.KithThemePreset
import com.example.data.KithUserSettings
import com.example.data.NotificationCategory
import com.example.data.model.Circle
import com.example.ui.theme.BurntTerracotta
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.DeepSage
import com.example.ui.theme.RosewoodPrimary
import com.example.ui.theme.SlateBlueAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun themeSwatchColor(preset: KithThemePreset): Color = when (preset) {
    KithThemePreset.TERRACOTTA -> BurntTerracotta
    KithThemePreset.SAGE -> DeepSage
    KithThemePreset.MIDNIGHT -> SlateBlueAccent
    KithThemePreset.COBALT -> CobaltPrimary
    KithThemePreset.ROSEWOOD -> RosewoodPrimary
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    settings: KithUserSettings,
    onSetThemePreset: (KithThemePreset) -> Unit,
    onSetAppearanceMode: (AppearanceMode) -> Unit,
    onSetCornerStyle: (CornerStyle) -> Unit,
    onSetCardDensity: (CardDensity) -> Unit,
    onSetMediaQuality: (CompressionPreset) -> Unit,
    onSetStartOnOverview: (Boolean) -> Unit,
    onSetDefaultGhostLocation: (Boolean) -> Unit,
    onSetNotificationToggle: (String, Boolean) -> Unit,
    onOpenCircleManager: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    fun ensureNotificationPermissionIfNeeded(enabled: Boolean) {
        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(text = "Settings & Customization", style = MaterialTheme.typography.headlineSmall)
            }

            // Theme Presets
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(text = "Color Theme", style = MaterialTheme.typography.titleSmall)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                KithThemePreset.entries.forEach { preset ->
                    val selected = settings.themePreset == preset
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSetThemePreset(preset) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = themeSwatchColor(preset),
                                modifier = Modifier.size(28.dp)
                            ) {}
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = preset.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = preset.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // Appearance (System / Light / Dark)
            Text(text = "Appearance", style = MaterialTheme.typography.titleSmall)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                AppearanceMode.entries.forEachIndexed { idx, mode ->
                    SegmentedButton(
                        selected = settings.appearanceMode == mode,
                        onClick = { onSetAppearanceMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(idx, AppearanceMode.entries.size)
                    ) {
                        Text(mode.label)
                    }
                }
            }

            // Shape & Density
            Text(text = "Corner Style", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CornerStyle.entries.forEach { style ->
                    FilterChip(
                        selected = settings.cornerStyle == style,
                        onClick = { onSetCornerStyle(style) },
                        label = { Text(style.label) }
                    )
                }
            }

            Text(text = "Layout Density", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CardDensity.entries.forEach { density ->
                    FilterChip(
                        selected = settings.cardDensity == density,
                        onClick = { onSetCardDensity(density) },
                        label = { Text(density.label) }
                    )
                }
            }

            // Media upload mode (NO technical sizes or codec labels!)
            Text(text = "Media Upload Preference", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.compressionPreset == CompressionPreset.BALANCED,
                    onClick = { onSetMediaQuality(CompressionPreset.BALANCED) },
                    label = { Text("Standard") }
                )
                FilterChip(
                    selected = settings.compressionPreset == CompressionPreset.COMPACT,
                    onClick = { onSetMediaQuality(CompressionPreset.COMPACT) },
                    label = { Text("Data Saver") }
                )
            }

            HorizontalDivider()

            // Experience Toggles
            SettingsSwitchRow(
                title = "Show overview strip on home",
                subtitle = "Keep polls & countdowns visible at the top of Feed",
                checked = settings.startOnOverview,
                onCheckedChange = onSetStartOnOverview
            )
            SettingsSwitchRow(
                title = "Start map check-ins private",
                subtitle = "Hide your live pin by default until you share",
                checked = settings.defaultGhostLocation,
                onCheckedChange = onSetDefaultGhostLocation
            )

            HorizontalDivider()

            // Notification Preferences
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(text = "Notifications", style = MaterialTheme.typography.titleSmall)
            }
            SettingsSwitchRow(
                title = "Messages & replies",
                subtitle = "Alerts for DMs, group chats, and voice notes",
                checked = settings.notifyMessages,
                onCheckedChange = {
                    ensureNotificationPermissionIfNeeded(it)
                    onSetNotificationToggle("messages", it)
                }
            )
            SettingsSwitchRow(
                title = "Moments & stories",
                subtitle = "Know when friends drop a new 24h moment",
                checked = settings.notifyMoments,
                onCheckedChange = {
                    ensureNotificationPermissionIfNeeded(it)
                    onSetNotificationToggle("moments", it)
                }
            )
            SettingsSwitchRow(
                title = "Group polls & results",
                subtitle = "New group votes and final decisions",
                checked = settings.notifyPolls,
                onCheckedChange = {
                    ensureNotificationPermissionIfNeeded(it)
                    onSetNotificationToggle("polls", it)
                }
            )
            SettingsSwitchRow(
                title = "Calendar plans & countdowns",
                subtitle = "Upcoming dates and milestone countdowns",
                checked = settings.notifyEventsCountdowns,
                onCheckedChange = {
                    ensureNotificationPermissionIfNeeded(it)
                    onSetNotificationToggle("events", it)
                }
            )
            SettingsSwitchRow(
                title = "Bucket list activity",
                subtitle = "New ideas, votes, and completed memories",
                checked = settings.notifyBucketList,
                onCheckedChange = {
                    ensureNotificationPermissionIfNeeded(it)
                    onSetNotificationToggle("bucket", it)
                }
            )

            HorizontalDivider()

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenCircleManager()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.GroupWork, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Switch or Add Friend Circles")
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }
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
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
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
    onDismiss: () -> Unit
) {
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
            Text(text = "Your Friend Circles", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Jump between your private circles or join another one.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            circles.forEach { circle ->
                val isSelected = circle.id == activeCircleId
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelectCircle(circle)
                            onDismiss()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = circle.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${circle.memberUids.size} friends • ${circle.description.ifBlank { "Private circle" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Active circle",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onAddAnotherCircle()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Join or Start Another Circle")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    items: List<ActivityNotification>,
    onSelectCategory: (NotificationCategory) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Circle Activity", style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = {
                    onDismiss()
                    onOpenSettings()
                }) {
                    Text("Alert Settings")
                }
            }

            if (items.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "All quiet right now. New moments, polls, countdowns, messages, and bucket list updates show up here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                items.forEach { item ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectCategory(item.category)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Notifications,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = item.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
