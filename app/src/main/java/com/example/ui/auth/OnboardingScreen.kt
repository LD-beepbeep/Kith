package com.example.ui.auth

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.CircleSpaceData
import com.example.ui.components.KithPrimaryButton
import com.example.ui.components.KithSecondaryButton
import com.example.ui.components.KithSurfaceCard
import com.example.ui.components.KithTextField
import com.example.ui.components.KithTonalPill
import com.example.ui.components.LocationSearchField
import com.example.ui.theme.KithIcons

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    space: CircleSpaceData,
    initialShareBattery: Boolean,
    initialAutoUpdateLocation: Boolean = false,
    initialShowCalendarBusy: Boolean,
    onSaveProfileBasics: (
        displayName: String,
        handle: String,
        avatarEmoji: String,
        bio: String,
        interests: List<String>,
        genres: List<String>,
        topArtists: List<String>,
        homeLabel: String?,
        homeLat: Double?,
        homeLng: Double?,
        shareHome: Boolean,
        shareBattery: Boolean
    ) -> Unit,
    onToggleAutoUpdateLocation: (Boolean) -> Unit = {},
    onToggleCalendarBusy: (Boolean) -> Unit,
    hasExistingCircle: Boolean = false,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val me = space.currentMember
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 6

    var displayName by remember { mutableStateOf(me?.displayName ?: space.userAccount.displayName) }
    var handle by remember { mutableStateOf(me?.handle ?: space.userAccount.handle) }
    var selectedIconKey by remember {
        mutableStateOf(KithIcons.normalizeKey(me?.avatarEmoji ?: space.userAccount.avatarEmoji))
    }
    var bio by remember { mutableStateOf(me?.bio ?: space.userAccount.bio) }
    var interests by remember { mutableStateOf((me?.interests ?: space.userAccount.interests).toList()) }
    var customInterest by remember { mutableStateOf("") }
    var genres by remember { mutableStateOf((me?.musicGenres ?: space.userAccount.musicGenres).toList()) }
    var customGenre by remember { mutableStateOf("") }
    var artistsInput by remember {
        mutableStateOf((me?.topArtists ?: space.userAccount.topArtists).joinToString(", "))
    }
    var homeLabel by remember { mutableStateOf((me?.homeAddressLabel ?: space.userAccount.homeAddressLabel).orEmpty()) }
    var homeLat by remember { mutableStateOf(me?.homeLat ?: space.userAccount.homeLat) }
    var homeLng by remember { mutableStateOf(me?.homeLng ?: space.userAccount.homeLng) }
    var shareHome by remember { mutableStateOf(me?.shareHomeAddress ?: space.userAccount.shareHomeAddress) }
    var shareBattery by remember { mutableStateOf(initialShareBattery) }
    var autoUpdateLocation by remember { mutableStateOf(initialAutoUpdateLocation) }
    var showCalendarBusy by remember { mutableStateOf(initialShowCalendarBusy) }
    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    var locationGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notifGranted = granted }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        locationGranted = granted
        if (granted && autoUpdateLocation) {
            onToggleAutoUpdateLocation(true)
        }
    }

    val calendarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        showCalendarBusy = granted
        onToggleCalendarBusy(granted)
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> micGranted = granted }

    val suggestedInterests = listOf("Coffee", "Photography", "Hiking", "Cinema", "Cooking", "Running", "Reading", "Gaming")
    val suggestedGenres = listOf("Indie", "Hip-Hop", "Electronic", "Jazz", "R&B", "Rock", "Ambient", "Pop")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Step ${step + 1} of $totalSteps",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = {
                            val parsedArtists = artistsInput.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(8)
                            onSaveProfileBasics(
                                displayName.trim().ifBlank { me?.displayName ?: space.userAccount.displayName },
                                handle.trim().ifBlank { me?.handle ?: space.userAccount.handle },
                                selectedIconKey,
                                bio.trim(),
                                interests,
                                genres,
                                parsedArtists,
                                homeLabel.ifBlank { null },
                                homeLat,
                                homeLng,
                                shareHome,
                                shareBattery
                            )
                            onFinish()
                        },
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text("Skip setup")
                    }
                }
                LinearProgressIndicator(
                    progress = { (step + 1).toFloat() / totalSteps.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = 18.dp, bottom = 28.dp)
                ) {
                    AnimatedContent(
                        targetState = step,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        label = "onboarding_step"
                    ) { currentStep ->
                    when (currentStep) {
                        0 -> OnboardingStepCard(
                            icon = Icons.Rounded.Groups,
                            title = "Welcome to ${space.circle.name}",
                            subtitle = "Your private circle has ${space.members.size} member${if (space.members.size == 1) "" else "s"}. You can already see shared moments, feed posts, polls, plans, saved spots, and the shared list."
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (space.circle.isFamily()) {
                                        "Tailored for your family calendar, trips, shared list, and quick check-ins."
                                    } else {
                                        "Everything stays inside this circle. No public followers, no ads, no clutter."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                            if (hasExistingCircle) {
                                KithSecondaryButton(
                                    text = "Keep existing info",
                                    icon = Icons.Rounded.Check,
                                    onClick = onFinish,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_keep_existing_button")
                                )
                            }
                        }

                        1 -> OnboardingStepCard(
                            icon = Icons.Rounded.Person,
                            title = "Make your profile yours",
                            subtitle = "Pick your name, emblem, short bio, interests, and music tastes."
                        ) {
                            KithTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = "Display name",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("display_name_input")
                            )
                            KithTextField(
                                value = handle,
                                onValueChange = { handle = it },
                                label = "Handle (e.g. @maya)",
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Avatar emblem",
                                style = MaterialTheme.typography.labelLarge
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                KithIcons.avatarOptions.forEach { option ->
                                    val isSelected = selectedIconKey == option.key
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainer,
                                        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                        else BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clickable { selectedIconKey = option.key }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = option.icon,
                                                contentDescription = option.label,
                                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            KithTextField(
                                value = bio,
                                onValueChange = { bio = it },
                                label = "Short bio",
                                placeholder = "Always down for coffee or a late drive",
                                singleLine = false,
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Interests", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                (suggestedInterests + interests).distinct().forEach { tag ->
                                    val selected = tag in interests
                                    KithTonalPill(
                                        text = tag,
                                        selected = selected,
                                        onClick = {
                                            interests = if (selected) interests - tag else interests + tag
                                        }
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KithTextField(
                                    value = customInterest,
                                    onValueChange = { customInterest = it },
                                    label = "Add custom interest",
                                    modifier = Modifier.weight(1f)
                                )
                                KithSecondaryButton(
                                    text = "Add",
                                    icon = Icons.Rounded.Add,
                                    enabled = customInterest.isNotBlank(),
                                    onClick = {
                                        val clean = customInterest.trim()
                                        if (clean.isNotEmpty() && clean !in interests) interests = interests + clean
                                        customInterest = ""
                                    }
                                )
                            }
                            Text("Music genres", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                (suggestedGenres + genres).distinct().forEach { g ->
                                    val selected = g in genres
                                    KithTonalPill(
                                        text = g,
                                        selected = selected,
                                        icon = Icons.Rounded.MusicNote,
                                        onClick = {
                                            genres = if (selected) genres - g else genres + g
                                        }
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KithTextField(
                                    value = customGenre,
                                    onValueChange = { customGenre = it },
                                    label = "Add custom genre",
                                    modifier = Modifier.weight(1f)
                                )
                                KithSecondaryButton(
                                    text = "Add",
                                    icon = Icons.Rounded.Add,
                                    enabled = customGenre.isNotBlank(),
                                    onClick = {
                                        val clean = customGenre.trim()
                                        if (clean.isNotEmpty() && clean !in genres) genres = genres + clean
                                        customGenre = ""
                                    }
                                )
                            }
                            KithTextField(
                                value = artistsInput,
                                onValueChange = { artistsInput = it },
                                label = "Top artists (comma-separated)",
                                singleLine = false,
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        2 -> OnboardingStepCard(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "Alerts & home base",
                            subtitle = "Get pinged when friends say they're free, and optionally save a home address so friends can navigate to you."
                        ) {
                            KithSecondaryButton(
                                text = if (notifGranted) "Notifications enabled" else "Enable notifications",
                                icon = if (notifGranted) Icons.Rounded.Check else Icons.Rounded.NotificationsActive,
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            LocationSearchField(
                                value = homeLabel,
                                onValueChange = {
                                    homeLabel = it
                                    homeLat = null
                                    homeLng = null
                                },
                                onLocationSelected = { resolved ->
                                    homeLabel = resolved.label
                                    homeLat = resolved.latitude
                                    homeLng = resolved.longitude
                                },
                                label = "Home address (optional)",
                                placeholder = "Search street or neighborhood",
                                leadingIcon = Icons.Rounded.Home,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OnboardingToggleRow(
                                title = "Show home address to circle",
                                subtitle = "Only members of this circle can see it.",
                                checked = shareHome,
                                onCheckedChange = { shareHome = it }
                            )
                        }

                        3 -> OnboardingStepCard(
                            icon = Icons.Rounded.LocationOn,
                            title = "Check-ins & battery",
                            subtitle = "Allow exact location so map pins and your home sit in the right spot. Battery sharing is completely optional and shows when it was last updated."
                        ) {
                            KithSecondaryButton(
                                text = if (locationGranted) "Location ready" else "Allow exact location",
                                icon = if (locationGranted) Icons.Rounded.Check else Icons.Rounded.LocationOn,
                                onClick = {
                                    locationLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            OnboardingToggleRow(
                                title = "Update location when opening Kith",
                                subtitle = "Refreshes your pin in all circles on open and shows how long ago it updated.",
                                checked = autoUpdateLocation,
                                onCheckedChange = { enabled ->
                                    autoUpdateLocation = enabled
                                    onToggleAutoUpdateLocation(enabled)
                                    if (enabled && !locationGranted) {
                                        locationLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                },
                                icon = Icons.Rounded.LocationOn
                            )
                            OnboardingToggleRow(
                                title = "Share phone battery %",
                                subtitle = "Updates when you open Kith (shown like \"74% · 12m ago\").",
                                checked = shareBattery,
                                onCheckedChange = { shareBattery = it },
                                icon = Icons.Rounded.BatteryChargingFull
                            )
                        }

                        4 -> OnboardingStepCard(
                            icon = Icons.Rounded.CalendarMonth,
                            title = "Plan without conflicts",
                            subtitle = "Optionally view your personal device calendar inside Plans and show private busy dots so picking hangout dates is effortless."
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                KithSecondaryButton(
                                    text = if (showCalendarBusy) "Calendar enabled" else "Allow calendar",
                                    icon = if (showCalendarBusy) Icons.Rounded.Check else Icons.Rounded.CalendarMonth,
                                    onClick = {
                                        calendarLauncher.launch(Manifest.permission.READ_CALENDAR)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("onboarding_calendar_button")
                                )
                                KithSecondaryButton(
                                    text = "Skip",
                                    onClick = { step += 1 },
                                    modifier = Modifier.testTag("onboarding_calendar_skip")
                                )
                            }
                            Text(
                                text = "Your personal calendar events stay only on your device and are never uploaded or shared with your circle.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        else -> OnboardingStepCard(
                            icon = Icons.Rounded.Mic,
                            title = "Voice notes & replies",
                            subtitle = "Optionally allow microphone access so you can send voice notes in chats, moments, and post replies."
                        ) {
                            KithSecondaryButton(
                                text = if (micGranted) "Microphone ready" else "Allow microphone",
                                icon = if (micGranted) Icons.Rounded.Check else Icons.Rounded.Mic,
                                onClick = {
                                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_mic_button")
                            )
                            Text(
                                text = "Audio is only recorded while you hold or tap record, and is compressed before sending to your circle. You can skip this and enable it later.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(28.dp)
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                colors = listOf(
                                    androidx.compose.ui.graphics.Color.Transparent,
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 0) {
                    KithSecondaryButton(
                        text = "Back",
                        onClick = { step -= 1 },
                        modifier = Modifier.weight(1f)
                    )
                }
                KithPrimaryButton(
                    text = when {
                        step == totalSteps - 1 -> "Enter ${space.circle.name}"
                        step == 0 && hasExistingCircle -> "Continue onboarding"
                        else -> "Continue"
                    },
                    onClick = {
                        if (step < totalSteps - 1) {
                            step += 1
                        } else {
                            val parsedArtists = artistsInput.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(8)
                            onSaveProfileBasics(
                                displayName.trim().ifBlank { me?.displayName ?: space.userAccount.displayName },
                                handle.trim().ifBlank { me?.handle ?: space.userAccount.handle },
                                selectedIconKey,
                                bio.trim(),
                                interests,
                                genres,
                                parsedArtists,
                                homeLabel.ifBlank { null },
                                homeLat,
                                homeLng,
                                shareHome,
                                shareBattery
                            )
                            onFinish()
                        }
                    },
                    modifier = Modifier
                        .weight(if (step > 0) 1.4f else 1f)
                        .testTag("onboarding_continue_button")
                )
            }
        }
    }
}

@Composable
private fun OnboardingStepCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    KithSurfaceCard(
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentPadding = PaddingValues(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            content()
        }
    }
}

@Composable
private fun OnboardingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector? = null
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
