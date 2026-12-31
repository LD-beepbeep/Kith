package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.example.ui.screens.StoryPollStickerCard
import com.example.ui.screens.StoryRatingStickerCard
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MusicPreviewPlayer
import com.example.data.model.MomentItem
import com.example.data.model.StoryHighlight
import com.example.data.model.StoryHighlightItem
import com.example.ui.screens.StoryLocationStickerPill
import com.example.ui.screens.StoryMusicStickerPill
import com.example.ui.screens.StoryTextStickerPill
import com.example.ui.theme.LocalKithReducedMotion
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProfileHighlightsRow(
    highlights: List<StoryHighlight>,
    canCreate: Boolean,
    onOpenHighlight: (StoryHighlight) -> Unit,
    onCreateHighlight: () -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
    onEditHighlight: ((StoryHighlight) -> Unit)? = null,
    onChangeHighlightCover: ((StoryHighlight) -> Unit)? = null,
    onDeleteHighlight: ((StoryHighlight) -> Unit)? = null
) {
    val haptics = rememberKithHaptics()
    var menuHighlightId by remember { mutableStateOf<String?>(null) }
    val hasQuickActions = canCreate && (onEditHighlight != null || onChangeHighlightCover != null || onDeleteHighlight != null)
    if (highlights.isEmpty() && !canCreate) return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (showHeader) {
            KithSectionHeader(
                title = "Highlights",
                countBadge = highlights.takeIf { it.isNotEmpty() }?.size?.toString()
            )
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            if (canCreate) {
                item(key = "highlight_new") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .width(68.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                haptics.tap()
                                onCreateHighlight()
                            }
                            .padding(vertical = 2.dp)
                            .testTag("add_highlight_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(
                                    width = 1.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "New highlight",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = "New",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            items(highlights, key = { it.id }) { highlight ->
                val ringInteraction = remember { MutableInteractionSource() }
                Box {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .width(68.dp)
                            .kithPressScale(ringInteraction, pressedScale = 0.92f)
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                interactionSource = ringInteraction,
                                indication = null,
                                onClick = {
                                    haptics.tap()
                                    onOpenHighlight(highlight)
                                },
                                onLongClick = if (hasQuickActions) {
                                    {
                                        haptics.confirm()
                                        menuHighlightId = highlight.id
                                    }
                                } else null
                            )
                            .padding(vertical = 2.dp)
                            .testTag("highlight_ring_${highlight.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f),
                                    shape = CircleShape
                                )
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!highlight.coverPhotoB64.isNullOrBlank()) {
                                Base64Photo(
                                    base64 = highlight.coverPhotoB64,
                                    contentDescription = highlight.name,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Text(
                            text = highlight.name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                    if (hasQuickActions) {
                        DropdownMenu(
                            expanded = menuHighlightId == highlight.id,
                            onDismissRequest = { menuHighlightId = null }
                        ) {
                            if (onEditHighlight != null) {
                                DropdownMenuItem(
                                    text = { Text("Edit name & stories") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Edit, contentDescription = null)
                                    },
                                    onClick = {
                                        menuHighlightId = null
                                        haptics.tap()
                                        onEditHighlight(highlight)
                                    },
                                    modifier = Modifier.testTag("highlight_menu_edit")
                                )
                            }
                            if (onChangeHighlightCover != null) {
                                DropdownMenuItem(
                                    text = { Text("Change cover photo") },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                                    },
                                    onClick = {
                                        menuHighlightId = null
                                        haptics.tap()
                                        onChangeHighlightCover(highlight)
                                    },
                                    modifier = Modifier.testTag("highlight_menu_cover")
                                )
                            }
                            if (onDeleteHighlight != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Delete highlight",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        menuHighlightId = null
                                        haptics.confirm()
                                        onDeleteHighlight(highlight)
                                    },
                                    modifier = Modifier.testTag("highlight_menu_delete")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HighlightEditorSheet(
    existingHighlight: StoryHighlight?,
    availableMoments: List<MomentItem>,
    existingItems: List<StoryHighlightItem>,
    isBusy: Boolean,
    autoLaunchCoverPicker: Boolean = false,
    onSave: (
        name: String,
        keptExistingItemIds: List<String>,
        addedMoments: List<MomentItem>,
        customCoverPhotoB64: String?,
        autoSave: Boolean
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val haptics = rememberKithHaptics()
    val isEditing = existingHighlight != null
    var name by remember(existingHighlight?.id) { mutableStateOf(existingHighlight?.name.orEmpty()) }
    var selectedCoverB64 by remember(existingHighlight?.id) { mutableStateOf(existingHighlight?.coverPhotoB64) }
    var pendingCoverCropUri by remember { mutableStateOf<Uri?>(null) }

    val selectedExistingIds = remember(existingHighlight?.id, existingItems) {
        mutableStateListOf<String>().apply { addAll(existingItems.map { it.id }) }
    }
    val selectedNewMomentIds = remember(existingHighlight?.id) {
        mutableStateListOf<String>()
    }
    val alreadySavedIds = remember(existingItems) { existingItems.map { it.id }.toSet() }
    val candidateMoments = remember(availableMoments, alreadySavedIds) {
        availableMoments.filter { it.id !in alreadySavedIds }
    }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pendingCoverCropUri = uri
    }

    var launchedInitialCoverPicker by remember(existingHighlight?.id) { mutableStateOf(false) }
    LaunchedEffect(existingHighlight?.id, autoLaunchCoverPicker) {
        if (autoLaunchCoverPicker && !launchedInitialCoverPicker) {
            launchedInitialCoverPicker = true
            coverPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    }

    pendingCoverCropUri?.let { uriToCrop ->
        PhotoCropDialog(
            sourceUri = uriToCrop,
            title = "Crop highlight cover",
            isCircularMask = true,
            allowAspectChange = false,
            maxOutputDim = 512,
            onDismiss = { pendingCoverCropUri = null },
            onCropped = { result ->
                pendingCoverCropUri = null
                selectedCoverB64 = result.jpegBase64
                haptics.confirm()
            }
        )
    }

    val selectableCoverPhotos = remember(
        existingItems,
        selectedExistingIds.toList(),
        candidateMoments,
        selectedNewMomentIds.toList(),
        selectedCoverB64
    ) {
        val fromExisting = existingItems
            .filter { it.id in selectedExistingIds }
            .mapNotNull { it.mediaPreviewB64?.takeIf(String::isNotBlank) }
        val fromAdded = candidateMoments
            .filter { it.id in selectedNewMomentIds }
            .mapNotNull { it.mediaPreviewB64?.takeIf(String::isNotBlank) }
        (listOfNotNull(selectedCoverB64?.takeIf { it.isNotBlank() }) + fromExisting + fromAdded).distinct()
    }
    val effectiveCover = selectedCoverB64?.takeIf { it.isNotBlank() }
        ?: selectableCoverPhotos.firstOrNull()

    val currentExistingKey = selectedExistingIds.toList()
    val currentAddedKey = selectedNewMomentIds.toList()
    val totalSelected = currentExistingKey.size + currentAddedKey.size
    val initialSignature = remember(existingHighlight?.id, existingItems) {
        listOf(
            existingHighlight?.name.orEmpty().trim(),
            existingItems.map { it.id }.sorted().joinToString(","),
            "",
            existingHighlight?.coverPhotoB64.orEmpty()
        ).joinToString("|")
    }
    val currentSignature = listOf(
        name.trim(),
        currentExistingKey.sorted().joinToString(","),
        currentAddedKey.sorted().joinToString(","),
        effectiveCover.orEmpty()
    ).joinToString("|")
    var lastSavedSignature by remember(existingHighlight?.id, existingItems) { mutableStateOf(initialSignature) }
    var autoSaveState by remember(existingHighlight?.id) { mutableStateOf("idle") }

    // Debounced auto-save when editing an existing highlight
    LaunchedEffect(currentSignature, isEditing) {
        if (!isEditing) return@LaunchedEffect
        val trimmed = name.trim()
        if (trimmed.isEmpty() || totalSelected == 0) {
            autoSaveState = "idle"
            return@LaunchedEffect
        }
        if (currentSignature == lastSavedSignature) return@LaunchedEffect
        autoSaveState = "saving"
        delay(750L)
        val added = candidateMoments.filter { it.id in currentAddedKey }
        onSave(trimmed, currentExistingKey, added, effectiveCover, true)
        lastSavedSignature = currentSignature
        autoSaveState = "saved"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberKithLockedSheetState(),
        dragHandle = { KithSheetDragHandle(onDismiss = onDismiss) },
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact header with live auto-save status when editing
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (!isEditing) "New highlight" else "Edit highlight",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (isEditing && autoSaveState != "idle") {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.testTag("highlight_autosave_status")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (autoSaveState == "saved") {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDone,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = if (autoSaveState == "saving") "Saving…" else "Saved",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                if (isEditing && onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete highlight",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Compact identity card: circular cover (tap to upload) + name + optional cover picker strip
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .combinedClickable(
                                    onClick = {
                                        haptics.tap()
                                        coverPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onLongClick = {
                                        haptics.confirm()
                                        coverPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                )
                                .testTag("highlight_cover_preview"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f), CircleShape)
                                    .padding(2.5.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!effectiveCover.isNullOrBlank()) {
                                    Base64Photo(
                                        base64 = effectiveCover,
                                        contentDescription = "Highlight cover",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surfaceContainerLowest),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.CameraAlt,
                                        contentDescription = "Change cover photo",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            KithTextField(
                                value = name,
                                onValueChange = { if (it.length <= 36) name = it },
                                label = "Highlight name",
                                placeholder = "e.g. Trips, Concerts…",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("highlight_name_input")
                            )
                        }
                    }

                    if (selectableCoverPhotos.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(selectableCoverPhotos.take(12), key = { "cov_${it.hashCode()}" }) { b64 ->
                                val isChosen = b64 == effectiveCover
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (isChosen) 2.5.dp else 1.dp,
                                            color = if (isChosen) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape
                                        )
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            haptics.tap()
                                            selectedCoverB64 = b64
                                        }
                                        .testTag("highlight_cover_option_${b64.hashCode()}")
                                ) {
                                    Base64Photo(
                                        base64 = b64,
                                        contentDescription = "Choose cover",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (isChosen) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = "Selected cover",
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (existingItems.isNotEmpty()) {
                Text(
                    text = "Saved (${selectedExistingIds.size}/${existingItems.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(existingItems, key = { "ex_${it.id}" }) { item ->
                        val checked = item.id in selectedExistingIds
                        SelectableHighlightTile(
                            photoB64 = item.mediaPreviewB64,
                            fallbackText = item.caption.ifBlank { item.overlayText ?: item.trackTitle ?: item.mediaTypeEnum().label },
                            selected = checked,
                            onClick = {
                                haptics.tap()
                                if (checked) selectedExistingIds.remove(item.id)
                                else selectedExistingIds.add(item.id)
                            }
                        )
                    }
                }
            }

            Text(
                text = if (candidateMoments.isEmpty()) "No other stories or photo posts yet."
                else "Add stories or photos (${selectedNewMomentIds.size} selected)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Non-nested 3-column grid so there is zero dead vertical whitespace below sparse items
            if (candidateMoments.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    candidateMoments.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { m ->
                                val checked = m.id in selectedNewMomentIds
                                Box(modifier = Modifier.weight(1f)) {
                                    SelectableHighlightTile(
                                        photoB64 = m.mediaPreviewB64,
                                        fallbackText = m.caption.ifBlank { m.overlayText ?: m.trackTitle ?: m.mediaTypeEnum().label },
                                        selected = checked,
                                        onClick = {
                                            haptics.tap()
                                            if (checked) selectedNewMomentIds.remove(m.id)
                                            else if (selectedExistingIds.size + selectedNewMomentIds.size < 30) {
                                                selectedNewMomentIds.add(m.id)
                                                if (selectedCoverB64.isNullOrBlank() && !m.mediaPreviewB64.isNullOrBlank()) {
                                                    selectedCoverB64 = m.mediaPreviewB64
                                                }
                                            } else {
                                                KithNoticeBus.error("Maximum 30 stories per highlight.")
                                            }
                                        },
                                        fillCell = true
                                    )
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            KithPrimaryButton(
                text = when {
                    isBusy && !isEditing -> "Creating…"
                    !isEditing -> "Create highlight ($totalSelected)"
                    else -> "Done"
                },
                enabled = !isBusy && name.trim().isNotEmpty() && totalSelected > 0,
                onClick = {
                    val added = candidateMoments.filter { it.id in selectedNewMomentIds }
                    if (!isEditing || currentSignature != lastSavedSignature) {
                        onSave(name.trim(), selectedExistingIds.toList(), added, effectiveCover, false)
                    } else {
                        onDismiss()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_highlight_button")
            )
        }
    }
}

@Composable
private fun SelectableHighlightTile(
    photoB64: String?,
    fallbackText: String,
    selected: Boolean,
    onClick: () -> Unit,
    fillCell: Boolean = false
) {
    val sizeMod = if (fillCell) Modifier.fillMaxWidth().aspectRatio(0.8f) else Modifier.size(width = 96.dp, height = 120.dp)
    Box(
        modifier = sizeMod
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(
                width = if (selected) 2.5.dp else 0.8.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
    ) {
        if (!photoB64.isNullOrBlank()) {
            Base64Photo(
                base64 = photoB64,
                contentDescription = fallbackText,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = fallbackText,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Surface(
            shape = CircleShape,
            color = if (selected) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.45f),
            border = BorderStroke(1.5.dp, Color.White),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(22.dp)
        ) {
            if (selected) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun HighlightViewerDialog(
    highlight: StoryHighlight,
    items: List<StoryHighlightItem>,
    isLoading: Boolean,
    canEdit: Boolean,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = rememberKithHaptics()
    val previewState by MusicPreviewPlayer.state.collectAsStateWithLifecycle()
    var index by remember(highlight.id, items.size) { mutableIntStateOf(0) }
    var dragAccumX by remember(highlight.id) { mutableFloatStateOf(0f) }
    var dragAccumY by remember(highlight.id) { mutableFloatStateOf(0f) }
    var hideChrome by remember { mutableStateOf(false) }
    val current = items.getOrNull(index)
    val trackKey = remember(current?.id) { "highlight_track_${current?.id.orEmpty()}" }
    val reducedMotion = LocalKithReducedMotion.current
    val expandScale = remember(highlight.id) { Animatable(if (reducedMotion) 1f else 0.92f) }
    val expandAlpha = remember(highlight.id) { Animatable(if (reducedMotion) 1f else 0f) }
    val animatedDragY by animateFloatAsState(
        targetValue = dragAccumY.coerceAtLeast(0f) * 0.65f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "highlight_drag_y"
    )

    LaunchedEffect(highlight.id) {
        if (reducedMotion) {
            expandScale.snapTo(1f)
        } else {
            expandScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.80f,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }
    LaunchedEffect(highlight.id) {
        if (reducedMotion) {
            expandAlpha.snapTo(1f)
        } else {
            expandAlpha.animateTo(targetValue = 1f, animationSpec = tween(120))
        }
    }

    LaunchedEffect(items.size) {
        if (index >= items.size && items.isNotEmpty()) index = items.lastIndex
    }

    LaunchedEffect(current?.id) {
        if (!current?.trackTitle.isNullOrBlank()) {
            MusicPreviewPlayer.toggleTrackPreview(
                trackKey = trackKey,
                title = current!!.trackTitle!!,
                artist = current.trackArtist.orEmpty(),
                trackId = current.trackId
            )
        } else if (MusicPreviewPlayer.state.value.activeKey?.startsWith("highlight_track_") == true) {
            MusicPreviewPlayer.stop()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (MusicPreviewPlayer.state.value.activeKey?.startsWith("highlight_track_") == true) {
                MusicPreviewPlayer.stop()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF141715).copy(alpha = expandAlpha.value))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White)
                }
            } else if (current == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No saved stories in this highlight.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            } else {
                val density = LocalDensity.current
                val dismissScale = (1f - (animatedDragY / 1800f)).coerceIn(0.88f, 1f)
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                        .graphicsLayer {
                            alpha = expandAlpha.value
                            scaleX = expandScale.value * dismissScale
                            scaleY = expandScale.value * dismissScale
                            translationY = animatedDragY
                        }
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF1F2421))
                        .pointerInput(items.size, index) {
                            detectHorizontalDragGestures(
                                onDragStart = { dragAccumX = 0f },
                                onHorizontalDrag = { _, dragAmount -> dragAccumX += dragAmount },
                                onDragEnd = {
                                    if (dragAccumX < -72f) {
                                        haptics.tap()
                                        if (index < items.lastIndex) index += 1 else onDismiss()
                                    } else if (dragAccumX > 72f && index > 0) {
                                        haptics.tap()
                                        index -= 1
                                    }
                                    dragAccumX = 0f
                                },
                                onDragCancel = { dragAccumX = 0f }
                            )
                        }
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { dragAccumY = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    if (dragAmount > 0 || dragAccumY > 0f) dragAccumY += dragAmount
                                },
                                onDragEnd = {
                                    if (dragAccumY > 180f) {
                                        haptics.tap()
                                        onDismiss()
                                    }
                                    dragAccumY = 0f
                                },
                                onDragCancel = { dragAccumY = 0f }
                            )
                        }
                ) {
                    val canvasW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                    val canvasH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                    val safeZoom = current.mediaZoom.coerceIn(1f, 3f)
                    val mediaFrameModifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = safeZoom
                            scaleY = safeZoom
                            translationX = current.mediaPanX.coerceIn(-1f, 1f) * canvasW * 0.35f
                            translationY = current.mediaPanY.coerceIn(-1f, 1f) * canvasH * 0.35f
                        }

                    AnimatedContent(
                        targetState = index,
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                val dir = if (targetState >= initialState) 1 else -1
                                (fadeIn(tween(130)) + slideInHorizontally(
                                    animationSpec = spring(
                                        dampingRatio = 0.86f,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    initialOffsetX = { (it * 0.10f * dir).toInt() }
                                )) togetherWith (fadeOut(tween(90)) + slideOutHorizontally(
                                    animationSpec = spring(
                                        dampingRatio = 0.92f,
                                        stiffness = 2200f
                                    ),
                                    targetOffsetX = { (-it * 0.08f * dir).toInt() }
                                ))
                            }
                        },
                        label = "highlight_slide_transition"
                    ) { slideIdx ->
                        val slideItem = items.getOrNull(slideIdx) ?: current
                        val slideZoom = slideItem.mediaZoom.coerceIn(1f, 3f)
                        val slideMediaModifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = slideZoom
                                scaleY = slideZoom
                                translationX = slideItem.mediaPanX.coerceIn(-1f, 1f) * canvasW * 0.35f
                                translationY = slideItem.mediaPanY.coerceIn(-1f, 1f) * canvasH * 0.35f
                            }
                        if (!slideItem.mediaPreviewB64.isNullOrBlank()) {
                            Base64Photo(
                                base64 = slideItem.mediaPreviewB64,
                                contentDescription = slideItem.caption,
                                contentScale = ContentScale.Crop,
                                modifier = slideMediaModifier
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF2E5C49), Color(0xFF18241F))
                                        )
                                    )
                                    .padding(horizontal = 28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (slideItem.overlayText.isNullOrBlank()) {
                                    Text(
                                        text = slideItem.caption.ifBlank { slideItem.trackTitle ?: highlight.name },
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    // Tap zones behind stickers (hold anywhere to peek at the clean photo)
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .pointerInput(index) {
                                    detectTapGestures(
                                        onTap = {
                                            if (index > 0) {
                                                haptics.tap()
                                                index -= 1
                                            }
                                        },
                                        onLongPress = {
                                            haptics.tap()
                                            hideChrome = !hideChrome
                                        }
                                    )
                                }
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .pointerInput(index, items.size) {
                                    detectTapGestures(
                                        onTap = {
                                            haptics.tap()
                                            if (index < items.lastIndex) index += 1 else onDismiss()
                                        },
                                        onLongPress = {
                                            haptics.tap()
                                            hideChrome = !hideChrome
                                        }
                                    )
                                }
                        )
                    }

                    // Soft scrims for legibility
                    if (!hideChrome) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(112.dp)
                                .align(Alignment.TopCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
                                    )
                                )
                        )
                        if (current.caption.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                                        )
                                    )
                            )
                        }
                    }

                    // Positioned text sticker matching MomentViewerDialog
                    if (!current.overlayText.isNullOrBlank()) {
                        var stickerSize by remember(current.id) { mutableStateOf(IntSize.Zero) }
                        val xPx = (current.overlayX.coerceIn(0.08f, 0.92f) * canvasW - stickerSize.width / 2f)
                            .coerceIn(16f, (canvasW - stickerSize.width - 16f).coerceAtLeast(16f))
                        val yPx = (current.overlayY.coerceIn(0.14f, 0.86f) * canvasH - stickerSize.height / 2f)
                            .coerceIn(92f, (canvasH - stickerSize.height - 80f).coerceAtLeast(92f))
                        val safeScale = current.overlayScale.coerceIn(0.55f, 2.2f)
                        StoryTextStickerPill(
                            text = current.overlayText,
                            modifier = Modifier
                                .onSizeChanged { stickerSize = it }
                                .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                                .graphicsLayer {
                                    scaleX = safeScale
                                    scaleY = safeScale
                                }
                                .testTag("highlight_overlay_text")
                        )
                    }

                    // Positioned location sticker matching MomentViewerDialog
                    if (!current.locationLabel.isNullOrBlank()) {
                        var locSize by remember(current.id) { mutableStateOf(IntSize.Zero) }
                        val lxPx = (current.locationX.coerceIn(0.1f, 0.9f) * canvasW - locSize.width / 2f)
                            .coerceIn(16f, (canvasW - locSize.width - 16f).coerceAtLeast(16f))
                        val lyPx = (current.locationY.coerceIn(0.14f, 0.88f) * canvasH - locSize.height / 2f)
                            .coerceIn(90f, (canvasH - locSize.height - 64f).coerceAtLeast(90f))
                        val safeLocScale = current.locationScale.coerceIn(0.55f, 2.2f)
                        StoryLocationStickerPill(
                            label = current.locationLabel,
                            modifier = Modifier
                                .onSizeChanged { locSize = it }
                                .offset { IntOffset(lxPx.roundToInt(), lyPx.roundToInt()) }
                                .graphicsLayer {
                                    scaleX = safeLocScale
                                    scaleY = safeLocScale
                                }
                                .testTag("highlight_overlay_location")
                        )
                    }

                    // Positioned music sticker with live preview playback matching MomentViewerDialog
                    if (!current.trackTitle.isNullOrBlank()) {
                        var musicSize by remember(current.id) { mutableStateOf(IntSize.Zero) }
                        val mxPx = (current.musicX.coerceIn(0.1f, 0.9f) * canvasW - musicSize.width / 2f)
                            .coerceIn(16f, (canvasW - musicSize.width - 16f).coerceAtLeast(16f))
                        val myPx = (current.musicY.coerceIn(0.16f, 0.90f) * canvasH - musicSize.height / 2f)
                            .coerceIn(96f, (canvasH - musicSize.height - 64f).coerceAtLeast(96f))
                        val safeMusicScale = current.musicScale.coerceIn(0.55f, 2.2f)
                        val isPlaying = previewState.activeKey == trackKey && previewState.isPlaying
                        val isBuffering = previewState.activeKey == trackKey && previewState.isBuffering
                        StoryMusicStickerPill(
                            title = current.trackTitle,
                            artist = current.trackArtist.orEmpty(),
                            artUrl = current.trackArtUrl,
                            isPlaying = isPlaying,
                            isBuffering = isBuffering,
                            onTogglePlay = {
                                haptics.tap()
                                MusicPreviewPlayer.toggleTrackPreview(
                                    trackKey = trackKey,
                                    title = current.trackTitle,
                                    artist = current.trackArtist.orEmpty(),
                                    trackId = current.trackId
                                )
                            },
                            modifier = Modifier
                                .onSizeChanged { musicSize = it }
                                .offset { IntOffset(mxPx.roundToInt(), myPx.roundToInt()) }
                                .graphicsLayer {
                                    scaleX = safeMusicScale
                                    scaleY = safeMusicScale
                                }
                                .testTag("highlight_overlay_music")
                        )
                    }

                    // Saved poll sticker (read-only snapshot in highlight)
                    if (!current.pollQuestion.isNullOrBlank() && current.pollOptions.size >= 2) {
                        var pollSize by remember(current.id) { mutableStateOf(IntSize.Zero) }
                        val snapshot = remember(current.id, current.pollVoteEntries, current.pollOptions) {
                            MomentItem(
                                pollQuestion = current.pollQuestion,
                                pollOptions = current.pollOptions,
                                pollVoteEntries = current.pollVoteEntries
                            )
                        }
                        val pxPx = (current.pollX.coerceIn(0.14f, 0.86f) * canvasW - pollSize.width / 2f)
                            .coerceIn(14f, (canvasW - pollSize.width - 14f).coerceAtLeast(14f))
                        val pyPx = (current.pollY.coerceIn(0.18f, 0.86f) * canvasH - pollSize.height / 2f)
                            .coerceIn(92f, (canvasH - pollSize.height - 64f).coerceAtLeast(92f))
                        val safePollScale = current.pollScale.coerceIn(0.55f, 2.2f)
                        StoryPollStickerCard(
                            question = current.pollQuestion,
                            options = current.pollOptions,
                            votersByOption = snapshot.pollVotersByOption(),
                            selectedOptionIndex = null,
                            showResults = true,
                            onSelectOption = {},
                            modifier = Modifier
                                .onSizeChanged { pollSize = it }
                                .offset { IntOffset(pxPx.roundToInt(), pyPx.roundToInt()) }
                                .graphicsLayer {
                                    scaleX = safePollScale
                                    scaleY = safePollScale
                                }
                                .testTag("highlight_overlay_poll")
                        )
                    }

                    // Saved 5-star rating sticker (read-only snapshot using vector stars)
                    if (!current.ratingPrompt.isNullOrBlank()) {
                        var ratingSize by remember(current.id) { mutableStateOf(IntSize.Zero) }
                        val snapshot = remember(current.id, current.ratingEntries) {
                            MomentItem(
                                ratingPrompt = current.ratingPrompt,
                                ratingEntries = current.ratingEntries
                            )
                        }
                        val ratingsMap = snapshot.ratingsByUid()
                        val rxPx = (current.ratingX.coerceIn(0.14f, 0.86f) * canvasW - ratingSize.width / 2f)
                            .coerceIn(14f, (canvasW - ratingSize.width - 14f).coerceAtLeast(14f))
                        val ryPx = (current.ratingY.coerceIn(0.18f, 0.88f) * canvasH - ratingSize.height / 2f)
                            .coerceIn(92f, (canvasH - ratingSize.height - 64f).coerceAtLeast(92f))
                        val safeRatingScale = current.ratingScale.coerceIn(0.55f, 2.2f)
                        StoryRatingStickerCard(
                            prompt = current.ratingPrompt,
                            userStars = null,
                            averageStars = snapshot.averageRating(),
                            ratingCount = ratingsMap.size,
                            showResults = true,
                            interactive = false,
                            onSelectStars = {},
                            modifier = Modifier
                                .onSizeChanged { ratingSize = it }
                                .offset { IntOffset(rxPx.roundToInt(), ryPx.roundToInt()) }
                                .graphicsLayer {
                                    scaleX = safeRatingScale
                                    scaleY = safeRatingScale
                                }
                                .testTag("highlight_overlay_rating")
                        )
                    }

                    if (!hideChrome) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items.indices.forEach { i ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(3.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (i <= index) Color.White else Color.White.copy(alpha = 0.35f)
                                            )
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = highlight.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${index + 1} of ${items.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = onDismiss) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Close",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        if (current.caption.isNotBlank()) {
                            Text(
                                text = current.caption,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickAddToHighlightDialog(
    moment: MomentItem,
    existingHighlights: List<StoryHighlight>,
    onAddToExisting: (StoryHighlight) -> Unit,
    onCreateNew: (name: String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = rememberKithHaptics()
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save to highlight") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (existingHighlights.isNotEmpty()) {
                    Text(
                        text = "Add to an existing highlight",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        existingHighlights.forEach { hl ->
                            val alreadyIn = moment.id in hl.momentIds
                            Surface(
                                onClick = {
                                    haptics.tap()
                                    if (!alreadyIn) onAddToExisting(hl) else onDismiss()
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (alreadyIn) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = hl.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (alreadyIn) "Added" else "${hl.itemCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                KithTextField(
                    value = newName,
                    onValueChange = { if (it.length <= 36) newName = it },
                    label = "Or create new highlight",
                    placeholder = "e.g. Weekend, Concerts…",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = newName.trim().isNotEmpty(),
                onClick = {
                    haptics.confirm()
                    onCreateNew(newName.trim())
                }
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

