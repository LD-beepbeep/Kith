package com.example.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.KithErrorBanner
import com.example.ui.components.KithPillTabBar
import com.example.ui.components.KithPrimaryButton
import com.example.ui.components.KithSecondaryButton
import com.example.ui.components.MAX_CIRCLE_NAME_LENGTH
import com.example.ui.components.QrScannerDialog
import com.example.ui.components.KithSurfaceCard
import com.example.ui.components.KithTabOption
import com.example.ui.components.KithTextField
import com.example.ui.components.KithTonalPill
import com.example.ui.theme.KithIcons
import com.example.ui.theme.LocalKithReducedMotion
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

private val MUSIC_GENRES = listOf(
    "Indie Folk", "Neo-Soul", "House", "Jazz", "Alt-Rock", "Lo-Fi", "Synth Pop", "R&B", "Ambient"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CircleGateScreen(
    isBusy: Boolean,
    errorMessage: String?,
    isAddingAdditionalCircle: Boolean = false,
    initialDisplayName: String = "",
    initialHandle: String = "",
    initialIconKey: String = "leaf",
    initialGenres: List<String> = emptyList(),
    initialArtists: List<String> = emptyList(),
    initialInviteCode: String = "",
    onJoinWithInvite: (
        code: String,
        displayName: String,
        handle: String,
        iconKey: String,
        genres: List<String>,
        artists: List<String>
    ) -> Unit,
    onCreateCircle: (
        circleName: String,
        circleDesc: String,
        displayName: String,
        handle: String,
        iconKey: String,
        genres: List<String>,
        artists: List<String>,
        seedStarterGroup: Boolean,
        circleType: String
    ) -> Unit,
    onBackOrSignOut: () -> Unit
) {
    val defaultName = remember(initialDisplayName) {
        initialDisplayName.ifBlank { Firebase.auth.currentUser?.displayName?.take(40).orEmpty() }
    }
    val reducedMotion = LocalKithReducedMotion.current

    var selectedMode by remember { mutableIntStateOf(0) } // 0 = Join with Invite, 1 = Create Circle
    var inviteCode by remember(initialInviteCode) { mutableStateOf(initialInviteCode.trim().uppercase()) }
    var showQrScanner by remember { mutableStateOf(false) }
    var circleName by remember { mutableStateOf("") }
    var circleDescription by remember { mutableStateOf("Just our close circle.") }
    var circleType by remember { mutableStateOf("FRIENDS") }
    var seedStarterGroup by remember { mutableStateOf(true) }

    var displayName by remember(defaultName) { mutableStateOf(defaultName) }
    var handle by remember(initialHandle, defaultName) {
        mutableStateOf(
            initialHandle.ifBlank { defaultName.lowercase().replace(Regex("[^a-z0-9]"), "").take(16) }
        )
    }
    var selectedIconKey by remember(initialIconKey) { mutableStateOf(initialIconKey.ifBlank { "leaf" }) }
    val selectedGenres = remember(initialGenres) {
        mutableStateListOf<String>().apply { addAll(initialGenres.distinct()) }
    }
    var artistsInput by remember(initialArtists) {
        mutableStateOf(initialArtists.joinToString(", "))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isAddingAdditionalCircle) "Add a Circle" else "Enter Your Circle",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (isAddingAdditionalCircle) {
                            "Switch seamlessly between friend groups."
                        } else {
                            "Private spaces by invite only."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                ) {
                    IconButton(
                        onClick = onBackOrSignOut,
                        modifier = Modifier.testTag("gate_sign_out_button")
                    ) {
                        Icon(
                            imageVector = if (isAddingAdditionalCircle) {
                                Icons.AutoMirrored.Rounded.ArrowBack
                            } else {
                                Icons.AutoMirrored.Rounded.Logout
                            },
                            contentDescription = if (isAddingAdditionalCircle) "Back" else "Sign out"
                        )
                    }
                }
            }

            KithPillTabBar(
                options = listOf(
                    KithTabOption(0, "Redeem Invite", Icons.Rounded.Key, testTag = "tab_redeem_invite"),
                    KithTabOption(1, "Start a Circle", Icons.Rounded.GroupAdd, testTag = "tab_create_circle")
                ),
                selected = selectedMode,
                onSelect = { selectedMode = it }
            )

            AnimatedVisibility(visible = errorMessage != null) {
                errorMessage?.let { msg ->
                    KithErrorBanner(message = msg)
                }
            }

            KithSurfaceCard(
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = selectedMode,
                    transitionSpec = {
                        val dur = if (reducedMotion) 0 else 180
                        fadeIn(tween(dur)) togetherWith fadeOut(tween(dur))
                    },
                    label = "circle_gate_mode"
                ) { mode ->
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (mode == 0) {
                            Text(
                                text = "Friend's Invite Code",
                                style = MaterialTheme.typography.titleMedium
                            )
                            KithTextField(
                                value = inviteCode,
                                onValueChange = { inviteCode = it.uppercase() },
                                label = "Invite Code (e.g. KITH-7F3A)",
                                leadingIcon = Icons.Rounded.Key,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invite_code_input")
                            )
                            KithSecondaryButton(
                                text = "Scan QR code",
                                icon = Icons.Rounded.QrCodeScanner,
                                onClick = { showQrScanner = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("scan_invite_qr_button")
                            )
                        } else {
                            Text(
                                text = "Your Private Circle",
                                style = MaterialTheme.typography.titleMedium
                            )
                            KithTextField(
                                value = circleName,
                                onValueChange = { circleName = it.take(MAX_CIRCLE_NAME_LENGTH) },
                                label = "Circle Name (${circleName.length}/$MAX_CIRCLE_NAME_LENGTH)",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("circle_name_input")
                            )
                            KithTextField(
                                value = circleDescription,
                                onValueChange = { circleDescription = it },
                                label = "Vibe or description",
                                singleLine = false,
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Circle type",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KithTonalPill(
                                    text = "Friends",
                                    selected = circleType == "FRIENDS",
                                    onClick = { circleType = "FRIENDS" },
                                    modifier = Modifier.weight(1f)
                                )
                                KithTonalPill(
                                    text = "Family",
                                    selected = circleType == "FAMILY",
                                    onClick = { circleType = "FAMILY" },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                text = if (circleType == "FAMILY") {
                                    "Tailored for shared calendars, trips, and household lists."
                                } else {
                                    "Tailored for hangouts, bill splits, moments, and group chats."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { seedStarterGroup = !seedStarterGroup }
                            ) {
                                Checkbox(
                                    checked = seedStarterGroup,
                                    onCheckedChange = { seedStarterGroup = it }
                                )
                                Text(
                                    text = "Start with a starter group chat",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }

            if (!isAddingAdditionalCircle) {
                KithSurfaceCard(
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "Your Profile Card",
                            style = MaterialTheme.typography.titleMedium
                        )
                        KithTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = "Display Name",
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
                            text = "Avatar Emblem",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

                        Text(
                            text = "Music Tastes",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MUSIC_GENRES.forEach { genre ->
                                val checked = genre in selectedGenres
                                KithTonalPill(
                                    text = genre,
                                    selected = checked,
                                    icon = if (checked) Icons.Rounded.Check else null,
                                    onClick = {
                                        if (checked) selectedGenres.remove(genre)
                                        else if (selectedGenres.size < 8) selectedGenres.add(genre)
                                    }
                                )
                            }
                        }

                        KithTextField(
                            value = artistsInput,
                            onValueChange = { artistsInput = it },
                            label = "Top Artists (comma-separated)",
                            singleLine = false,
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            KithPrimaryButton(
                text = if (selectedMode == 0) "Join Friend Circle" else "Create Private Circle",
                isLoading = isBusy,
                enabled = !isBusy &&
                    (isAddingAdditionalCircle || displayName.isNotBlank()) &&
                    (if (selectedMode == 0) inviteCode.trim().length >= 6 else circleName.trim().length >= 2),
                onClick = {
                    val artists = artistsInput.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(8)
                    if (selectedMode == 0) {
                        onJoinWithInvite(
                            inviteCode,
                            displayName,
                            handle,
                            selectedIconKey,
                            selectedGenres.toList(),
                            artists
                        )
                    } else {
                        onCreateCircle(
                            circleName,
                            circleDescription,
                            displayName,
                            handle,
                            selectedIconKey,
                            selectedGenres.toList(),
                            artists,
                            seedStarterGroup,
                            circleType
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("circle_gate_submit_button")
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showQrScanner) {
        QrScannerDialog(
            onCodeScanned = { code ->
                inviteCode = code
                showQrScanner = false
            },
            onDismiss = { showQrScanner = false }
        )
    }
}
