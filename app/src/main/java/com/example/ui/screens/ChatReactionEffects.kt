package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.KithIconOption
import com.example.ui.theme.KithIcons
import com.example.ui.theme.LocalKithReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun reactionTintColor(key: String): Color {
    return when (KithIcons.normalizeReactionKey(key)) {
        "heart" -> MaterialTheme.colorScheme.error
        "fire" -> Color(0xFFD9643A)
        "spark" -> Color(0xFFC7922B)
        "laugh" -> MaterialTheme.colorScheme.tertiary
        "thumbs" -> MaterialTheme.colorScheme.primary
        "cheers" -> MaterialTheme.colorScheme.secondary
        "celebrate" -> Color(0xFFB66A8E)
        "music" -> MaterialTheme.colorScheme.primary
        "coffee" -> Color(0xFF8C6239)
        "night" -> Color(0xFF5D6BA8)
        else -> MaterialTheme.colorScheme.primary
    }
}

data class FloatingReactionBurst(
    val id: Long,
    val reactionKey: String,
    val originX: Float,
    val originY: Float,
    val seed: Long = id
)

private data class ParticleSpec(
    val dx: Float,
    val rise: Float,
    val swayAmp: Float,
    val swayFreq: Float,
    val maxScale: Float,
    val spinDeg: Float,
    val delayFraction: Float,
    val isSpark: Boolean,
    val sparkAngle: Float,
    val sparkDist: Float
)

/**
 * Full-viewport overlay rendering floating Material icon and spark particles
 * whenever a user reacts to a chat message.
 */
@Composable
fun ReactionParticlesOverlay(
    bursts: List<FloatingReactionBurst>,
    onBurstComplete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalKithReducedMotion.current
    Box(modifier = modifier.fillMaxSize()) {
        bursts.forEach { burst ->
            androidx.compose.runtime.key(burst.id) {
                SingleReactionBurst(
                    burst = burst,
                    reducedMotion = reducedMotion,
                    onComplete = { onBurstComplete(burst.id) }
                )
            }
        }
    }
}

@Composable
private fun SingleReactionBurst(
    burst: FloatingReactionBurst,
    reducedMotion: Boolean,
    onComplete: () -> Unit
) {
    val density = LocalDensity.current
    val progress = remember(burst.id) { Animatable(0f) }
    val option = remember(burst.reactionKey) { KithIcons.resolveReaction(burst.reactionKey) }
    val iconTint = reactionTintColor(burst.reactionKey)
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    val particles = remember(burst.seed, reducedMotion) {
        val rng = Random(burst.seed)
        val iconCount = if (reducedMotion) 2 else 7
        val sparkCount = if (reducedMotion) 0 else 6
        buildList {
            repeat(iconCount) { idx ->
                val spread = if (iconCount == 1) 0f else (idx / (iconCount - 1f)) * 2f - 1f
                add(
                    ParticleSpec(
                        dx = spread * (44f + rng.nextFloat() * 44f) + (rng.nextFloat() - 0.5f) * 18f,
                        rise = 130f + rng.nextFloat() * 110f,
                        swayAmp = 10f + rng.nextFloat() * 15f,
                        swayFreq = 1.6f + rng.nextFloat() * 1.8f,
                        maxScale = 0.78f + rng.nextFloat() * 0.54f,
                        spinDeg = (rng.nextFloat() - 0.5f) * 40f,
                        delayFraction = idx * 0.045f,
                        isSpark = false,
                        sparkAngle = 0f,
                        sparkDist = 0f
                    )
                )
            }
            repeat(sparkCount) { idx ->
                val angle = (idx.toFloat() / sparkCount) * (2f * PI.toFloat()) + rng.nextFloat() * 0.45f
                add(
                    ParticleSpec(
                        dx = 0f,
                        rise = 0f,
                        swayAmp = 0f,
                        swayFreq = 0f,
                        maxScale = 1f,
                        spinDeg = 0f,
                        delayFraction = rng.nextFloat() * 0.06f,
                        isSpark = true,
                        sparkAngle = angle,
                        sparkDist = 42f + rng.nextFloat() * 42f
                    )
                )
            }
        }
    }

    LaunchedEffect(burst.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (reducedMotion) 450 else 1040,
                easing = LinearEasing
            )
        )
        onComplete()
    }

    val t = progress.value
    val sparkUnitPx = with(density) { 1.dp.toPx() }
    val halfIconPx = with(density) { 13.dp.toPx() }

    particles.forEachIndexed { idx, p ->
        val localT = ((t - p.delayFraction) / (1f - p.delayFraction).coerceAtLeast(0.25f)).coerceIn(0f, 1f)
        if (localT <= 0f || localT >= 1f) return@forEachIndexed

        if (p.isSpark) {
            val eased = FastOutSlowInEasing.transform(localT)
            val dist = p.sparkDist * eased * sparkUnitPx
            val x = burst.originX + cos(p.sparkAngle) * dist
            val y = burst.originY + sin(p.sparkAngle) * dist - 14f * eased * sparkUnitPx
            val alpha = (1f - localT).coerceIn(0f, 1f) * 0.9f
            val dotSizeDp = (7f * (1f - localT * 0.65f)).dp
            Box(
                modifier = Modifier
                    .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                    .size(dotSizeDp)
                    .graphicsLayer { this.alpha = alpha }
                    .clip(CircleShape)
                    .background(if (idx % 2 == 0) iconTint else tertiaryColor)
            )
        } else {
            val easedRise = FastOutSlowInEasing.transform(localT)
            val xOffsetDp = p.dx * easedRise + sin(localT * PI.toFloat() * p.swayFreq) * p.swayAmp * (1f - localT * 0.35f)
            val yOffsetDp = -p.rise * easedRise
            val x = burst.originX + with(density) { xOffsetDp.dp.toPx() } - halfIconPx
            val y = burst.originY + with(density) { yOffsetDp.dp.toPx() } - halfIconPx

            val popScale = when {
                localT < 0.16f -> (localT / 0.16f) * 1.24f
                localT < 0.34f -> 1.24f - ((localT - 0.16f) / 0.18f) * 0.24f
                else -> 1f - ((localT - 0.34f) / 0.66f) * 0.22f
            } * p.maxScale
            val alpha = when {
                localT < 0.1f -> localT / 0.1f
                localT > 0.62f -> 1f - (localT - 0.62f) / 0.38f
                else -> 1f
            }.coerceIn(0f, 1f)

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                    .size(28.dp)
                    .graphicsLayer {
                        this.alpha = alpha
                        scaleX = popScale
                        scaleY = popScale
                        rotationZ = p.spinDeg * easedRise
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = option.icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Floating quick icon reaction pill shown when double-tapping a chat message.
 * Uses only Material Symbols icons from KithIcons (zero emojis).
 */
@Composable
fun QuickIconReactionPickerOverlay(
    visible: Boolean,
    anchorY: Float,
    alignEnd: Boolean,
    containerHeightPx: Int,
    activeReactionKeys: Set<String>,
    onPickReaction: (String) -> Unit,
    onQuickReply: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    var showMore by remember(visible, anchorY) { mutableStateOf(false) }

    val pickerHeightPx = with(density) { (if (showMore) 118.dp else 62.dp).toPx() }
    val safeTopPx = with(density) { 10.dp.toPx() }
    val maxTopPx = (containerHeightPx - pickerHeightPx - safeTopPx).coerceAtLeast(safeTopPx)
    val preferredTopPx = (anchorY - with(density) { 64.dp.toPx() }).coerceIn(safeTopPx, maxTopPx)

    if (visible) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            Box(
                modifier = Modifier
                    .align(if (alignEnd) Alignment.TopEnd else Alignment.TopStart)
                    .padding(horizontal = 12.dp)
                    .offset { IntOffset(0, preferredTopPx.roundToInt()) }
            ) {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(tween(120)) + scaleIn(
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                        initialScale = 0.72f
                    ),
                    exit = fadeOut(tween(100)) + scaleOut(tween(100), targetScale = 0.85f)
                ) {
                    Column(
                        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 10.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                KithIcons.reactionOptions.forEach { option ->
                                    val isSelected = option.key in activeReactionKeys
                                    QuickReactionIconChip(
                                        option = option,
                                        selected = isSelected,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPickReaction(option.key)
                                        }
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(22.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showMore = !showMore
                                        }
                                ) {
                                    Icon(
                                        imageVector = if (showMore) Icons.Rounded.Close else Icons.Rounded.Add,
                                        contentDescription = if (showMore) "Hide extra reactions" else "More reactions",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onQuickReply()
                                        }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Reply,
                                        contentDescription = "Reply to message",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = showMore,
                            enter = fadeIn(tween(140)) + expandHorizontally(),
                            exit = fadeOut(tween(100)) + shrinkHorizontally()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant),
                                shadowElevation = 8.dp,
                                modifier = Modifier.widthIn(max = 310.dp)
                            ) {
                                LazyRow(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    items(KithIcons.extraReactionOptions, key = { it.key }) { option ->
                                        val isSelected = option.key in activeReactionKeys
                                        QuickReactionIconChip(
                                            option = option,
                                            selected = isSelected,
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onPickReaction(option.key)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickReactionIconChip(
    option: KithIconOption,
    selected: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.14f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "quick_reaction_icon_scale"
    )
    val tint = if (selected) reactionTintColor(option.key) else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(38.dp)
            .clip(CircleShape)
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                else Color.Transparent
            )
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = option.icon,
            contentDescription = option.label,
            tint = tint,
            modifier = Modifier
                .size(21.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        )
    }
}
