package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GroupWork
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.NotificationsNone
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.components.KithEmptyState
import com.example.ui.components.KithPillTabBar
import com.example.ui.components.KithPrimaryButton
import com.example.ui.components.KithSecondaryButton
import com.example.ui.components.KithSectionHeader
import com.example.ui.components.KithSpacing
import com.example.ui.components.KithSurfaceCard
import com.example.ui.components.KithTabOption
import com.example.ui.theme.BurntTerracotta
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.DeepSage
import com.example.ui.theme.LocalKithReducedMotion
import com.example.ui.theme.MistySage
import com.example.ui.theme.RosewoodContainer
import com.example.ui.theme.RosewoodPrimary
import com.example.ui.theme.SlateBlueAccent
import com.example.ui.theme.SoftApricot
import com.example.ui.theme.SoftIceBlue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun themePrimarySwatch(preset: KithThemePreset): Color = when (preset) {
    KithThemePreset.TERRACOTTA -> BurntTerracotta
    KithThemePreset.SAGE -> DeepSage
    KithThemePreset.MIDNIGHT -> SlateBlueAccent
    KithThemePreset.COBALT -> CobaltPrimary
    KithThemePreset.ROSEWOOD -> RosewoodPrimary
}

private fun themeSecondarySwatch(preset: KithThemePreset): Color = when (preset) {
    KithThemePreset.TERRACOTTA -> SoftApricot
    KithThemePreset.SAGE -> MistySage
    KithThemePreset.MIDNIGHT -> SoftIceBlue
    KithThemePreset.COBALT -> CobaltContainer
    KithThemePreset.ROSEWOOD -> RosewoodContainer
}

private fun notificationCategoryIcon(category: NotificationCategory): ImageVector = when (category) {
    NotificationCategory.MESSAGES -> Icons.Rounded.Forum
    NotificationCategory.MOMENTS -> Icons.Rounded.AutoAwesome
    NotificationCategory.POLLS -> Icons.Rounded.HowToVote
    NotificationCategory.EVENTS_COUNTDOWNS -> Icons.Rounded.CalendarMonth
    NotificationCategory.BUCKET_LIST -> Icons.Rounded.Checklist
}

@OptIn(ExperimentalMaterial3Api::class)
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
    val reducedMotion = LocalKithReducedMotion.current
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
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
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
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tailor Kith's look, feel, and alerts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Appearance & Theme Swatch Carousel
            KithSectionHeader(title = "Appearance")
            KithSurfaceCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    KithPillTabBar(
                        options = AppearanceMode.entries.map { KithTabOption(value = it, label = it.label) },
                        selected = settings.appearanceMode,
                        onSelect = onSetAppearanceMode
                    )

                    Text(
                        text = "Theme Palette",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(KithThemePreset.entries, key = { it.name }) { preset ->
                            val selected = settings.themePreset == preset
                            val ringWidth by animateDpAsState(
                                targetValue = if (selected) 2.5.dp else 0.8.dp,
                                animationSpec = tween(if (reducedMotion) 0 else 180),
                                label = "swatch_ring"
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .width(74.dp)
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable { onSetThemePreset(preset) }
                                    .padding(vertical = 4.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = ringWidth,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape
                                        )
                                        .padding(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    colors = listOf(
                                                        themePrimarySwatch(preset),
                                                        themeSecondarySwatch(preset)
                                                    )
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = preset.label.substringBefore(" "),
                                    style = if (selected) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Text(
                        text = "${settings.themePreset.label} • ${settings.themePreset.subtitle}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Shape, Density & Media Preference
            KithSectionHeader(title = "Layout & Media")
            KithSurfaceCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Corner Style",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    KithPillTabBar(
                        options = CornerStyle.entries.map { KithTabOption(value = it, label = it.label) },
                        selected = settings.cornerStyle,
                        onSelect = onSetCornerStyle
                    )

                    Text(
                        text = "Card Spacing",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    KithPillTabBar(
                        options = CardDensity.entries.map { KithTabOption(value = it, label = it.label) },
                        selected = settings.cardDensity,
                        onSelect = onSetCardDensity
                    )

                    Text(
                        text = "Media Upload Mode",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    KithPillTabBar(
                        options = listOf(
                            KithTabOption(value = CompressionPreset.BALANCED, label = "Standard"),
                            KithTabOption(value = CompressionPreset.COMPACT, label = "Data Saver")
                        ),
                        selected = settings.compressionPreset,
                        onSelect = onSetMediaQuality
                    )
                }
            }

            // Experience & Privacy
            KithSectionHeader(title = "Experience & Privacy")
            KithSurfaceCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
            ) {
                SettingsSwitchRow(
                    title = "Show overview strip on Feed",
                    subtitle = "Surface active polls and upcoming countdowns",
                    checked = settings.startOnOverview,
                    onCheckedChange = onSetStartOnOverview
                )
                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                )
                SettingsSwitchRow(
                    title = "Private map check-ins by default",
                    subtitle = "Keep your live pin hidden until you choose to share",
                    checked = settings.defaultGhostLocation,
                    onCheckedChange = onSetDefaultGhostLocation
                )
            }

            // Notifications
            KithSectionHeader(title = "Notifications")
            KithSurfaceCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
            ) {
                SettingsSwitchRow(
                    title = "Messages & replies",
                    subtitle = "Direct chats, groups, and voice notes",
                    checked = settings.notifyMessages,
                    onCheckedChange = {
                        ensureNotificationPermissionIfNeeded(it)
                        onSetNotificationToggle("messages", it)
                    }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Moments & stories",
                    subtitle = "When friends drop a new 24h moment",
                    checked = settings.notifyMoments,
                    onCheckedChange = {
                        ensureNotificationPermissionIfNeeded(it)
                        onSetNotificationToggle("moments", it)
                    }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Group polls & results",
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
                    title = "Bucket list activity",
                    subtitle = "Ideas, votes, and completed memories",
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
                    text = "Switch or Add Friend Circles",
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
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sign Out",
                        style = MaterialTheme.typography.labelLarge
                    )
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
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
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
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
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
                Text(
                    text = "Friend Circles",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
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
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    borderColor = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                    borderWidth = if (isSelected) 1.5.dp else 0.8.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.GroupWork,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = circle.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${circle.memberUids.size} friends • ${circle.description.ifBlank { "Private circle" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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

            Spacer(modifier = Modifier.height(4.dp))
            KithPrimaryButton(
                text = "Join or Start Another Circle",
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
    onSelectCategory: (NotificationCategory) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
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
                Text(
                    text = "Circle Activity",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(onClick = {
                    onDismiss()
                    onOpenSettings()
                }) {
                    Text(
                        text = "Alert Settings",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (items.isEmpty()) {
                KithEmptyState(
                    icon = Icons.Rounded.NotificationsNone,
                    title = "All caught up",
                    subtitle = "New moments, polls, countdowns, messages, and bucket list updates will appear here."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.forEach { item ->
                        KithSurfaceCard(
                            onClick = {
                                onSelectCategory(item.category)
                                onDismiss()
                            },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = notificationCategoryIcon(item.category),
                                            contentDescription = item.category.label,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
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
