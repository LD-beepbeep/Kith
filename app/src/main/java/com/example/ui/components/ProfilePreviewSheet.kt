package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CircleMember
import com.example.ui.theme.LocalKithExtendedColors

/**
 * Compact profile preview opened on avatar tap or @mention tap.
 * Swiping up deliberately (or tapping "Full profile") opens the full profile sheet.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfilePreviewSheet(
    member: CircleMember,
    isSelf: Boolean,
    onExpandFullProfile: () -> Unit,
    onStartDm: (() -> Unit)? = null,
    onZoomAvatar: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val ext = LocalKithExtendedColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var cumulativeUpDrag by remember(member.userId) { mutableFloatStateOf(0f) }
    var expandFired by remember(member.userId) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(member.userId) {
                    detectVerticalDragGestures(
                        onDragStart = { cumulativeUpDrag = 0f },
                        onDragEnd = { cumulativeUpDrag = 0f },
                        onDragCancel = { cumulativeUpDrag = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            if (dragAmount < 0f && !expandFired) {
                                cumulativeUpDrag += -dragAmount
                                if (cumulativeUpDrag > 72f) {
                                    expandFired = true
                                    onExpandFullProfile()
                                }
                            }
                        }
                    )
                }
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.clickable(enabled = !member.avatarPhotoB64.isNullOrBlank() && onZoomAvatar != null) {
                        member.avatarPhotoB64?.let { onZoomAvatar?.invoke(it) }
                    }
                ) {
                    FriendAvatarBubble(
                        iconKey = member.avatarEmoji,
                        photoB64 = member.avatarPhotoB64,
                        size = 64.dp,
                        isFreeNow = member.isFreeNow(),
                        highlightRing = !member.nowSpinningTitle.isNullOrBlank()
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isSelf) "${member.displayName} (You)" else member.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@${member.handle.removePrefix("@")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (member.isFreeNow()) {
                        FreeStatusPill(
                            label = member.freeStatusNote?.ifBlank { "Free now" } ?: "Free now"
                        )
                    } else if (!member.locationLabel.isNullOrBlank() && member.locationSharing) {
                        Text(
                            text = member.locationLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (member.bio.isNotBlank()) {
                Text(
                    text = member.bio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!member.nowSpinningTitle.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = listOfNotNull(member.nowSpinningTitle, member.nowSpinningArtist).joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (member.topArtists.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    member.topArtists.take(4).forEach { band ->
                        Surface(
                            shape = CircleShape,
                            color = ext.amberBg
                        ) {
                            Text(
                                text = band,
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.amberInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isSelf && onStartDm != null) {
                    KithSecondaryButton(
                        text = "Message",
                        icon = Icons.AutoMirrored.Rounded.Chat,
                        onClick = {
                            onDismiss()
                            onStartDm()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                KithPrimaryButton(
                    text = "Full profile",
                    icon = Icons.Rounded.OpenInFull,
                    onClick = onExpandFullProfile,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onExpandFullProfile() }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Swipe up for full profile",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
