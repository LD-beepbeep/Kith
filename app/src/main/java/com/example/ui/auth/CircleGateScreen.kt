package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import com.example.ui.theme.KithIcons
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
        seedStarterClubs: Boolean
    ) -> Unit,
    onBackOrSignOut: () -> Unit
) {
    val defaultName = remember { Firebase.auth.currentUser?.displayName?.take(40).orEmpty() }

    var selectedMode by remember { mutableIntStateOf(0) } // 0 = Join with Invite, 1 = Create Circle
    var inviteCode by remember { mutableStateOf("") }
    var circleName by remember { mutableStateOf("") }
    var circleDescription by remember { mutableStateOf("Just our close circle.") }
    var seedClubs by remember { mutableStateOf(true) }

    var displayName by remember { mutableStateOf(defaultName) }
    var handle by remember {
        mutableStateOf(
            defaultName.lowercase().replace(Regex("[^a-z0-9]"), "").take(16)
        )
    }
    var selectedIconKey by remember { mutableStateOf("leaf") }
    val selectedGenres = remember { mutableStateListOf("Indie Folk", "Neo-Soul") }
    var artistsInput by remember { mutableStateOf("Khruangbin, Frank Ocean, Phoebe Bridgers") }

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
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAddingAdditionalCircle) "Add Another Circle" else "Enter Your Circle",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (isAddingAdditionalCircle) {
                            "Switch freely between all of your friend groups."
                        } else {
                            "Private spaces by invite only."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedMode == 0,
                    onClick = { selectedMode = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = { Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_redeem_invite")
                ) {
                    Text("Redeem Invite")
                }
                SegmentedButton(
                    selected = selectedMode == 1,
                    onClick = { selectedMode = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = { Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_create_circle")
                ) {
                    Text("Start a Circle")
                }
            }

            errorMessage?.let { msg ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (selectedMode == 0) {
                        Text(
                            text = "Friend's Invite Code",
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedTextField(
                            value = inviteCode,
                            onValueChange = { inviteCode = it.uppercase() },
                            label = { Text("Invite Code (e.g. KITH-7F3A)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("invite_code_input")
                        )
                    } else {
                        Text(
                            text = "Your Private Circle",
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedTextField(
                            value = circleName,
                            onValueChange = { circleName = it },
                            label = { Text("Circle Name (e.g. Sunday Porch)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("circle_name_input")
                        )
                        OutlinedTextField(
                            value = circleDescription,
                            onValueChange = { circleDescription = it },
                            label = { Text("Vibe / Description") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { seedClubs = !seedClubs }
                        ) {
                            Checkbox(
                                checked = seedClubs,
                                onCheckedChange = { seedClubs = it }
                            )
                            Text(
                                text = "Include starter clubs (Sunday Vinyl & Supper Club)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            if (!isAddingAdditionalCircle) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Your Friend Card & Music Tastes",
                            style = MaterialTheme.typography.titleMedium
                        )
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("display_name_input")
                        )
                        OutlinedTextField(
                            value = handle,
                            onValueChange = { handle = it },
                            label = { Text("Handle (e.g. @maya)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "Pick an Avatar Icon",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KithIcons.avatarOptions.forEach { option ->
                                val isSelected = selectedIconKey == option.key
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                    else null,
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
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MUSIC_GENRES.forEach { genre ->
                                val checked = genre in selectedGenres
                                FilterChip(
                                    selected = checked,
                                    onClick = {
                                        if (checked) selectedGenres.remove(genre)
                                        else if (selectedGenres.size < 8) selectedGenres.add(genre)
                                    },
                                    label = { Text(genre) },
                                    leadingIcon = if (checked) {
                                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null
                                )
                            }
                        }

                        OutlinedTextField(
                            value = artistsInput,
                            onValueChange = { artistsInput = it },
                            label = { Text("Top Artists (comma-separated)") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Button(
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
                            seedClubs
                        )
                    }
                },
                enabled = !isBusy &&
                    (isAddingAdditionalCircle || displayName.isNotBlank()) &&
                    (if (selectedMode == 0) inviteCode.trim().length >= 6 else circleName.trim().length >= 2),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("circle_gate_submit_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Text(
                    text = if (selectedMode == 0) "Join Friend Circle" else "Create Private Circle",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
