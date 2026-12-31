package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.LocalKithExtendedColors
import com.example.ui.theme.LocalKithReducedMotion
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Computes the target wheel rotation so [winnerIndex] lands cleanly beneath the top pointer (270°).
 */
internal fun computeTargetWheelRotation(
    currentRotation: Float,
    sliceCount: Int,
    winnerIndex: Int,
    extraTurns: Int = 5
): Float {
    val count = sliceCount.coerceAtLeast(1)
    val sweep = 360f / count
    val sliceCenter = (winnerIndex.coerceIn(0, count - 1) + 0.5f) * sweep
    val desiredMod = ((270f - sliceCenter) % 360f + 360f) % 360f
    val currentMod = ((currentRotation % 360f) + 360f) % 360f
    val delta = ((desiredMod - currentMod) + 360f) % 360f
    return currentRotation + extraTurns * 360f + delta
}

@Composable
fun TieBreakerWheelDialog(
    question: String,
    options: List<String>,
    onDismiss: () -> Unit,
    randomIndexPicker: (Int) -> Int = { size -> Random.nextInt(size) }
) {
    val safeOptions = remember(options) { options.filter { it.isNotBlank() }.ifEmpty { listOf("Option A", "Option B") } }
    val extColors = LocalKithExtendedColors.current
    val reducedMotion = LocalKithReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val rotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var winnerIndex by remember { mutableStateOf<Int?>(null) }

    val sliceColors = listOf(
        MaterialTheme.colorScheme.primaryContainer,
        extColors.sageBg,
        extColors.amberBg,
        MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.colorScheme.tertiaryContainer
    )
    val sliceDotColors = listOf(
        MaterialTheme.colorScheme.primary,
        extColors.sageInk,
        extColors.amberInk,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary
    )
    val pointerColor = MaterialTheme.colorScheme.onSurface
    val dividerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    val centerColor = MaterialTheme.colorScheme.surfaceContainerLowest

    fun spin() {
        if (isSpinning) return
        val picked = randomIndexPicker(safeOptions.size).coerceIn(0, safeOptions.lastIndex)
        winnerIndex = null
        isSpinning = true
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            val target = computeTargetWheelRotation(
                currentRotation = rotation.value,
                sliceCount = safeOptions.size,
                winnerIndex = picked,
                extraTurns = if (reducedMotion) 0 else 5
            )
            if (reducedMotion) {
                rotation.snapTo(target)
            } else {
                rotation.animateTo(
                    targetValue = target,
                    animationSpec = tween(
                        durationMillis = 1900,
                        easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
                    )
                )
            }
            winnerIndex = picked
            isSpinning = false
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tie_breaker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tie-breaker wheel",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = question,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close tie-breaker")
                    }
                }

                // Wheel with top indicator
                Box(
                    modifier = Modifier.size(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 14.dp, start = 8.dp, end = 8.dp, bottom = 2.dp)
                    ) {
                        val diameter = minOf(size.width, size.height)
                        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                        val arcSize = Size(diameter, diameter)
                        val sweep = 360f / safeOptions.size

                        rotate(degrees = rotation.value, pivot = Offset(size.width / 2f, size.height / 2f)) {
                            safeOptions.indices.forEach { idx ->
                                val start = idx * sweep
                                drawArc(
                                    color = sliceColors[idx % sliceColors.size],
                                    startAngle = start,
                                    sweepAngle = sweep,
                                    useCenter = true,
                                    topLeft = topLeft,
                                    size = arcSize
                                )
                                drawArc(
                                    color = dividerColor,
                                    startAngle = start,
                                    sweepAngle = sweep,
                                    useCenter = true,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f)
                                )
                                // Inner accent dot representing each slice color
                                val angleRad = Math.toRadians((start + sweep / 2f).toDouble())
                                val dotDist = diameter * 0.31f
                                val dotCenter = Offset(
                                    x = size.width / 2f + (kotlin.math.cos(angleRad) * dotDist).toFloat(),
                                    y = size.height / 2f + (kotlin.math.sin(angleRad) * dotDist).toFloat()
                                )
                                drawCircle(
                                    color = sliceDotColors[idx % sliceDotColors.size],
                                    radius = diameter * 0.055f,
                                    center = dotCenter
                                )
                            }
                        }

                        // Center hub
                        drawCircle(
                            color = centerColor,
                            radius = diameter * 0.14f,
                            center = Offset(size.width / 2f, size.height / 2f)
                        )
                        drawCircle(
                            color = pointerColor.copy(alpha = 0.14f),
                            radius = diameter * 0.14f,
                            center = Offset(size.width / 2f, size.height / 2f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
                        )

                        // Top pointer triangle
                        val cx = size.width / 2f
                        val pointerPath = Path().apply {
                            moveTo(cx - 14f, 0f)
                            lineTo(cx + 14f, 0f)
                            lineTo(cx, 24f)
                            close()
                        }
                        drawPath(pointerPath, color = pointerColor)
                    }
                    Icon(
                        imageVector = Icons.Rounded.Casino,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = 12.dp)
                            .size(20.dp)
                    )
                }

                // Legend mapping dots to tied option labels
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    safeOptions.forEachIndexed { idx, label ->
                        val isPicked = winnerIndex == idx
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isPicked) extColors.sageBg else Color.Transparent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = sliceDotColors[idx % sliceDotColors.size],
                                    modifier = Modifier.size(10.dp)
                                ) {}
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isPicked) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isPicked) extColors.sageInk else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isPicked) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = "Winner",
                                        tint = extColors.sageInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                winnerIndex?.let { idx ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = extColors.sageBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tie_breaker_winner_text")
                    ) {
                        Text(
                            text = "Winner: ${safeOptions[idx]}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = extColors.sageInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (winnerIndex != null) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Done")
                        }
                    }
                    KithPrimaryButton(
                        text = when {
                            isSpinning -> "Spinning…"
                            winnerIndex != null -> "Spin again"
                            else -> "Spin wheel"
                        },
                        icon = Icons.Rounded.Casino,
                        enabled = !isSpinning,
                        onClick = ::spin,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tie_breaker_spin_button")
                    )
                }
            }
        }
    }
}
