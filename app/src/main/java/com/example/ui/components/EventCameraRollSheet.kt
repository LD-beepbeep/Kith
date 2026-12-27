package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.model.CircleEvent
import com.example.data.model.CircleMember
import com.example.data.model.CollectionPhoto
import java.io.File
import java.io.FileOutputStream

private const val MAX_ROLL_SHOTS = 12
private const val ROLL_REVEAL_PREFS = "kith_disposable_rolls"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventCameraRollSheet(
    event: CircleEvent,
    photos: List<CollectionPhoto>,
    membersById: Map<String, CircleMember>,
    currentUserId: String,
    isBusy: Boolean,
    onAddShot: (caption: String, uri: Uri) -> Unit,
    onDeleteShot: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(ROLL_REVEAL_PREFS, Context.MODE_PRIVATE) }
    val autoDeveloped = event.wrappedUp || (event.eventDateEpochMs > 0L && System.currentTimeMillis() > event.eventDateEpochMs + 12 * 3_600_000L)
    var developed by remember(event.id, autoDeveloped) {
        mutableStateOf(autoDeveloped || prefs.getBoolean("roll_${event.id}", false))
    }
    var captionDraft by remember { mutableStateOf("") }
    var zoomingPhoto by remember { mutableStateOf<CollectionPhoto?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null && photos.size < MAX_ROLL_SHOTS) {
            onAddShot(captionDraft.trim(), uri)
            captionDraft = ""
        }
    }
    val cameraPreviewLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null && photos.size < MAX_ROLL_SHOTS) {
            saveTempBitmapUri(context, bitmap)?.let { uri ->
                onAddShot(captionDraft.trim(), uri)
                captionDraft = ""
            }
        }
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            cameraPreviewLauncher.launch(null)
        }
    }
    val launchCamera = {
        val granted = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (granted) {
            cameraPreviewLauncher.launch(null)
        } else {
            cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
        }
    }

    val remaining = (MAX_ROLL_SHOTS - photos.size).coerceAtLeast(0)
    val rollProgress = (photos.size.toFloat() / MAX_ROLL_SHOTS.toFloat()).coerceIn(0f, 1f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        sheetState = rememberKithLockedSheetState(),
        dragHandle = { KithSheetDragHandle(onDismiss = onDismiss) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 380.dp, max = 660.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${event.title} Roll",
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${photos.size} / $MAX_ROLL_SHOTS shots taken · ${if (developed) "Developed" else "Sealed until developed"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close camera roll")
                }
            }

            LinearProgressIndicator(
                progress = { rollProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
            )

            if (remaining > 0) {
                KithTextField(
                    value = captionDraft,
                    onValueChange = { captionDraft = it },
                    label = "Optional shot note",
                    placeholder = "Before the encore, late-night fries…",
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KithPrimaryButton(
                        text = "Snap shot",
                        icon = Icons.Rounded.CameraAlt,
                        isLoading = isBusy,
                        enabled = !isBusy,
                        onClick = launchCamera,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("camera_roll_snap_button")
                    )
                    KithSecondaryButton(
                        text = "Gallery",
                        icon = Icons.Rounded.PhotoLibrary,
                        enabled = !isBusy,
                        onClick = {
                            galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("camera_roll_gallery_button")
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "This roll is full (12/12 shots). Develop it below to see everyone's photos together.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (photos.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (developed) "Contact sheet" else "Undeveloped film",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(
                        onClick = {
                            val next = !developed
                            developed = next
                            prefs.edit().putBoolean("roll_${event.id}", next).apply()
                        },
                        modifier = Modifier.testTag("camera_roll_develop_toggle")
                    ) {
                        Icon(
                            imageVector = if (developed) Icons.Rounded.VisibilityOff else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (developed) "Seal again" else "Develop roll")
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    itemsIndexed(photos, key = { _, p -> p.id }) { idx, photo ->
                        val frameNo = String.format(java.util.Locale.US, "%02d", idx + 1)
                        val authorName = membersById[photo.ownerId]?.displayName?.substringBefore(" ") ?: "Friend"
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = developed) { zoomingPhoto = photo }
                                .testTag("camera_roll_frame_${photo.id}")
                        ) {
                            if (developed) {
                                Base64Photo(
                                    base64 = photo.photoB64,
                                    contentDescription = photo.caption.ifBlank { "Frame $frameNo by $authorName" },
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Black.copy(alpha = 0.56f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = frameNo,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                if (photo.ownerId == currentUserId) {
                                    IconButton(
                                        onClick = { onDeleteShot(photo.id) },
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete shot",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(8.dp),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Visibility,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "#$frameNo",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = authorName,
                                            style = MaterialTheme.typography.labelSmall,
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
            } else {
                KithEmptyState(
                    icon = Icons.Rounded.CameraAlt,
                    title = "No shots yet",
                    subtitle = "Everyone attending gets to drop candid photos into this shared 12-shot roll."
                )
            }
        }
    }

    zoomingPhoto?.let { photo ->
        val author = membersById[photo.ownerId]?.displayName ?: "Friend"
        ZoomablePhotoDialog(
            photoPayload = photo.photoB64,
            title = photo.caption.ifBlank { "Taken by $author" },
            onDismiss = { zoomingPhoto = null }
        )
    }
}

private fun saveTempBitmapUri(context: Context, bitmap: Bitmap): Uri? = runCatching {
    val file = File(context.cacheDir, "kith_roll_${System.currentTimeMillis()}.jpg")
    FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
    }
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}.getOrElse {
    runCatching {
        val file = File(context.cacheDir, "kith_roll_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        Uri.fromFile(file)
    }.getOrNull()
}
