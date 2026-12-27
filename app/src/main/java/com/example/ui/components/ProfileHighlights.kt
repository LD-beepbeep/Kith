package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.pointerInput
import com.example.data.model.MomentItem
import com.example.data.model.StoryHighlight
import com.example.data.model.StoryHighlightItem

@Composable
fun ProfileHighlightsRow(
    highlights: List<StoryHighlight>,
    canCreate: Boolean,
    onOpenHighlight: (StoryHighlight) -> Unit,
    onCreateHighlight: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberKithHaptics()
    if (highlights.isEmpty() && !canCreate) return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        KithSectionHeader(
            title = "Highlights",
            countBadge = highlights.takeIf { it.isNotEmpty() }?.size?.toString()
        )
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
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .width(68.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            haptics.tap()
                            onOpenHighlight(highlight)
                        }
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
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HighlightEditorSheet(
    existingHighlight: StoryHighlight?,
    availableMoments: List<MomentItem>,
    existingItems: List<StoryHighlightItem>,
    isBusy: Boolean,
    onSave: (name: String, keptExistingItemIds: List<String>, addedMoments: List<MomentItem>) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var name by remember(existingHighlight?.id) { mutableStateOf(existingHighlight?.name.orEmpty()) }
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingHighlight == null) "New highlight" else "Edit highlight",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (existingHighlight != null && onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete highlight",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            KithTextField(
                value = name,
                onValueChange = { if (it.length <= 36) name = it },
                label = "Highlight name",
                placeholder = "e.g. Summer trip, Concerts…",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("highlight_name_input")
            )

            if (existingItems.isNotEmpty()) {
                Text(
                    text = "Saved in this highlight (${selectedExistingIds.size}/${existingItems.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(existingItems, key = { "ex_${it.id}" }) { item ->
                        val checked = item.id in selectedExistingIds
                        SelectableHighlightTile(
                            photoB64 = item.mediaPreviewB64,
                            fallbackText = item.caption.ifBlank { item.overlayText ?: item.trackTitle ?: item.mediaTypeEnum().label },
                            selected = checked,
                            onClick = {
                                if (checked) selectedExistingIds.remove(item.id)
                                else selectedExistingIds.add(item.id)
                            }
                        )
                    }
                }
            }

            Text(
                text = if (candidateMoments.isEmpty()) "No stories or photo posts available yet."
                else "Add stories or photo posts (${selectedNewMomentIds.size} selected)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (candidateMoments.isNotEmpty()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                ) {
                    items(candidateMoments, key = { "cand_${it.id}" }) { m ->
                        val checked = m.id in selectedNewMomentIds
                        SelectableHighlightTile(
                            photoB64 = m.mediaPreviewB64,
                            fallbackText = m.caption.ifBlank { m.overlayText ?: m.trackTitle ?: m.mediaTypeEnum().label },
                            selected = checked,
                            onClick = {
                                if (checked) selectedNewMomentIds.remove(m.id)
                                else if (selectedExistingIds.size + selectedNewMomentIds.size < 30) {
                                    selectedNewMomentIds.add(m.id)
                                } else {
                                    KithNoticeBus.error("Maximum 30 stories per highlight.")
                                }
                            },
                            fillCell = true
                        )
                    }
                }
            }

            val totalSelected = selectedExistingIds.size + selectedNewMomentIds.size
            KithPrimaryButton(
                text = when {
                    isBusy -> "Saving…"
                    existingHighlight == null -> "Create highlight ($totalSelected)"
                    else -> "Save changes ($totalSelected)"
                },
                enabled = !isBusy && name.trim().isNotEmpty() && totalSelected > 0,
                onClick = {
                    val added = candidateMoments.filter { it.id in selectedNewMomentIds }
                    onSave(name.trim(), selectedExistingIds.toList(), added)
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
    var index by remember(highlight.id, items.size) { mutableIntStateOf(0) }
    var dragAccumX by remember(highlight.id) { mutableFloatStateOf(0f) }
    val current = items.getOrNull(index)

    LaunchedEffect(items.size) {
        if (index >= items.size && items.isNotEmpty()) index = items.lastIndex
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF141715))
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
                // Full-bleed tap zones to step backward / forward
                Box(modifier = Modifier.fillMaxSize()) {
                    if (!current.mediaPreviewB64.isNullOrBlank()) {
                        Base64Photo(
                            base64 = current.mediaPreviewB64,
                            contentDescription = current.caption,
                            modifier = Modifier.fillMaxSize()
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
                            Text(
                                text = current.overlayText ?: current.caption.ifBlank { current.trackTitle ?: highlight.name },
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Full-bleed swipe & tap navigation zones
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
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
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clickable {
                                    if (index > 0) {
                                        haptics.tap()
                                        index -= 1
                                    }
                                }
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clickable {
                                    haptics.tap()
                                    if (index < items.lastIndex) index += 1 else onDismiss()
                                }
                        )
                    }

                    // Top scrim + progress bars + header
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent)
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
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
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (canEdit) {
                                    IconButton(onClick = onEdit) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Edit highlight",
                                            tint = Color.White
                                        )
                                    }
                                }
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

                    // Bottom caption / location / music metadata
                    val hasFooter = current.caption.isNotBlank() ||
                        !current.locationLabel.isNullOrBlank() ||
                        !current.trackTitle.isNullOrBlank()
                    if (hasFooter) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                                    )
                                )
                                .padding(horizontal = 20.dp, vertical = 22.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            current.locationLabel?.takeIf { it.isNotBlank() }?.let { loc ->
                                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.18f)) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        Text(loc, style = MaterialTheme.typography.labelMedium, color = Color.White)
                                    }
                                }
                            }
                            current.trackTitle?.takeIf { it.isNotBlank() }?.let { track ->
                                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.18f)) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = listOfNotNull(track, current.trackArtist?.takeIf { it.isNotBlank() }).joinToString(" · "),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (current.caption.isNotBlank()) {
                                Text(
                                    text = current.caption,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White
                                )
                            }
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

