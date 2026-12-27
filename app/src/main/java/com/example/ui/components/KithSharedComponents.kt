package com.example.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BrokenImage
import android.widget.Toast
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.data.MediaDownloadHelper
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.data.VoicePlaybackState
import kotlin.math.abs
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.LocationHelper
import com.example.data.ResolvedLocation
import com.example.data.SpotifyClient
import com.example.data.WeatherForecast
import com.example.ui.theme.KithIcons
import com.example.ui.theme.LocalKithExtendedColors
import com.example.ui.theme.LocalKithReducedMotion
import com.google.firebase.Timestamp
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private object Base64BitmapCache {
    // 16 MB byte-weighted LRU cache: keeps small avatars abundant while bounding memory for large photos
    private const val MAX_CACHE_BYTES = 16 * 1024 * 1024
    private val cache = object : LruCache<Int, ImageBitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: Int, value: ImageBitmap): Int =
            (value.width * value.height * 4).coerceAtLeast(1024)
    }

    fun cacheKey(base64: String): Int =
        base64.hashCode() xor (base64.length * 31) xor (base64.getOrNull(base64.length / 2)?.code ?: 0)

    fun peek(base64: String): ImageBitmap? = cache.get(cacheKey(base64))

    fun getOrDecode(base64: String): ImageBitmap? {
        val key = cacheKey(base64)
        cache.get(key)?.let { return it }
        val decoded = runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull() ?: return null
        cache.put(key, decoded)
        return decoded
    }
}

@Composable
fun Base64Photo(
    base64: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val reducedMotion = LocalKithReducedMotion.current
    val trimmed = remember(base64) { base64.trim() }
    val isRemoteUrl = remember(trimmed) {
        trimmed.startsWith("https://", ignoreCase = true) || trimmed.startsWith("http://", ignoreCase = true)
    }

    if (isRemoteUrl) {
        coil.compose.AsyncImage(
            model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                .data(trimmed)
                .crossfade(!reducedMotion)
                .build(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainer)
        )
        return
    }

    val cached = remember(base64) { Base64BitmapCache.peek(base64) }
    val decodeState by androidx.compose.runtime.produceState<Pair<Boolean, ImageBitmap?>>(
        initialValue = (cached != null) to cached,
        key1 = base64
    ) {
        if (cached != null) {
            value = true to cached
        } else {
            val decoded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                Base64BitmapCache.getOrDecode(base64)
            }
            value = true to decoded
        }
    }

    val (loaded, imageBitmap) = decodeState
    when {
        imageBitmap != null -> {
            if (cached != null || reducedMotion) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = contentDescription,
                    modifier = modifier,
                    contentScale = contentScale
                )
            } else {
                val alpha by animateFloatAsState(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 160),
                    label = "photo_fade"
                )
                Image(
                    bitmap = imageBitmap,
                    contentDescription = contentDescription,
                    modifier = modifier.graphicsLayer { this.alpha = alpha },
                    contentScale = contentScale
                )
            }
        }
        !loaded -> {
            Box(
                modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainer)
            )
        }
        else -> {
            Box(
                modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.BrokenImage,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun FriendAvatarBubble(
    iconKey: String,
    photoB64: String? = null,
    size: Dp = 42.dp,
    highlightRing: Boolean = false,
    isFreeNow: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentTint: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    val ext = LocalKithExtendedColors.current
    val ringBrush = when {
        isFreeNow -> Brush.linearGradient(listOf(ext.freeInk, ext.sageInk))
        highlightRing -> Brush.linearGradient(
            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
        )
        else -> null
    }
    val outerModifier = if (ringBrush != null) {
        Modifier
            .size(size)
            .background(ringBrush, CircleShape)
            .padding(2.dp)
            .background(MaterialTheme.colorScheme.surface, CircleShape)
            .padding(1.5.dp)
    } else {
        Modifier.size(size)
    }

    Box(modifier = Modifier.size(size)) {
        Box(modifier = outerModifier) {
            Surface(
                shape = CircleShape,
                color = containerColor,
                border = if (ringBrush == null) {
                    BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.9f))
                } else null,
                modifier = Modifier.fillMaxSize()
            ) {
                if (!photoB64.isNullOrBlank()) {
                    Base64Photo(
                        base64 = photoB64,
                        contentDescription = "Profile photo",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = KithIcons.resolveIcon(iconKey),
                            contentDescription = null,
                            tint = contentTint,
                            modifier = Modifier.size(size * 0.48f)
                        )
                    }
                }
            }
        }
        if (isFreeNow) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size * 0.28f).coerceIn(10.dp, 14.dp))
                    .clip(CircleShape)
                    .background(ext.freeInk)
                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

@Composable
fun WeatherBadgePill(
    forecast: WeatherForecast,
    modifier: Modifier = Modifier
) {
    val ext = LocalKithExtendedColors.current
    val bg = if (forecast.isRainy) ext.mistBg else ext.sageBg
    val fg = if (forecast.isRainy) ext.mistInk else ext.sageInk
    Surface(
        shape = CircleShape,
        color = bg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = KithIcons.weatherIcon(forecast.isRainy, forecast.isCloudy),
                contentDescription = forecast.condition,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = forecast.badgeText,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun BatteryBadgePill(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.BatteryChargingFull,
                contentDescription = "Battery",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun FreeStatusPill(
    label: String = "Free now",
    modifier: Modifier = Modifier
) {
    val ext = LocalKithExtendedColors.current
    Surface(
        shape = CircleShape,
        color = ext.freeBg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(ext.freeInk)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = ext.freeInk,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VoiceClipPill(
    clipId: String,
    audioB64: String,
    durationMs: Long,
    isPlaying: Boolean,
    onTogglePlay: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        shape = CircleShape,
        color = if (isPlaying) MaterialTheme.colorScheme.primaryContainer else containerColor,
        border = BorderStroke(
            0.8.dp,
            if (isPlaying) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .clickable { onTogglePlay(clipId, audioB64) }
                .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Stop voice clip" else "Play voice clip",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = if (isPlaying) MaterialTheme.colorScheme.primary else contentColor.copy(alpha = 0.75f),
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = if (isPlaying) "Playing • ${formatDurationMs(durationMs)}" else formatDurationMs(durationMs),
                style = MaterialTheme.typography.labelLarge,
                color = if (isPlaying) MaterialTheme.colorScheme.onPrimaryContainer else contentColor
            )
        }
    }
}

fun waveformFromBase64(audioB64: String, barCount: Int = 28): List<Float> {
    if (audioB64.isEmpty() || barCount <= 0) return List(barCount) { 0.35f }
    val step = (audioB64.length / barCount).coerceAtLeast(1)
    return List(barCount) { idx ->
        val start = (idx * step).coerceAtMost(audioB64.lastIndex)
        val end = (start + step.coerceAtMost(24)).coerceAtMost(audioB64.length)
        var acc = 0
        for (i in start until end) {
            acc += abs(audioB64[i].code * 31 + idx * 17) % 100
        }
        val avg = acc.toFloat() / (end - start).coerceAtLeast(1)
        // Smooth organic speech envelope
        val env = 0.72f + 0.28f * kotlin.math.sin((idx.toFloat() / barCount) * Math.PI).toFloat()
        (((avg / 100f) * 0.78f + 0.22f) * env).coerceIn(0.18f, 1f)
    }
}

@Composable
fun WhatsAppVoiceBubble(
    clipId: String,
    audioB64: String,
    durationMs: Long,
    playbackState: VoicePlaybackState,
    isMine: Boolean,
    onTogglePlay: (String, String) -> Unit,
    onSeek: (String, String, Float) -> Unit,
    onCycleSpeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val isThisClip = playbackState.clipId == clipId
    val isPlaying = isThisClip && playbackState.isPlaying
    val effectiveDuration = (if (isThisClip && playbackState.durationMs > 0L) playbackState.durationMs else durationMs).coerceAtLeast(1L)
    val progress = if (isThisClip) (playbackState.positionMs.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f) else 0f
    val displayTimeMs = if (isThisClip && (playbackState.isPlaying || playbackState.positionMs > 0L)) {
        playbackState.positionMs
    } else {
        durationMs
    }

    val bars = remember(audioB64) { waveformFromBase64(audioB64, 28) }
    val buttonBg = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.primary
    val buttonFg = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimary
    val activeBarColor = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
    val idleBarColor = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.34f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
    val metaColor = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onTogglePlay(clipId, audioB64)
            },
            shape = CircleShape,
            color = buttonBg,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(42.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
                    tint = buttonFg,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .pointerInput(clipId, audioB64) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSeek(clipId, audioB64, frac)
                        }
                    }
                    .pointerInput(clipId, audioB64) {
                        detectHorizontalDragGestures { change, _ ->
                            val frac = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                            onSeek(clipId, audioB64, frac)
                        }
                    }
            ) {
                val count = bars.size
                val slotWidth = size.width / count.toFloat()
                val barWidth = (slotWidth * 0.56f).coerceAtLeast(2.2.dp.toPx())
                val centerY = size.height / 2f
                val maxBarH = size.height * 0.86f
                val progressX = size.width * progress

                bars.forEachIndexed { idx, amp ->
                    val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                    val barH = (maxBarH * amp).coerceAtLeast(4.dp.toPx())
                    val lit = if (isThisClip && progress > 0f) (x + barWidth / 2f) <= progressX else false
                    drawRoundRect(
                        color = if (lit) activeBarColor else idleBarColor,
                        topLeft = Offset(x, centerY - barH / 2f),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                    )
                }

                if (isThisClip) {
                    drawCircle(
                        color = activeBarColor,
                        radius = 5.dp.toPx(),
                        center = Offset(progressX.coerceIn(5.dp.toPx(), size.width - 5.dp.toPx()), centerY)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatDurationMs(displayTimeMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = metaColor
                )
                if (isThisClip) {
                    val speedLabel = when (playbackState.speed) {
                        1.5f -> "1.5×"
                        2f -> "2×"
                        else -> "1×"
                    }
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCycleSpeed()
                        },
                        shape = CircleShape,
                        color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = speedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SpotifyTrackCard(
    title: String,
    artist: String,
    spotifyUrl: String?,
    artUrl: String?,
    modifier: Modifier = Modifier,
    trackId: String? = null
) {
    val context = LocalContext.current
    val playerState by com.example.data.MusicPreviewPlayer.state.collectAsStateWithLifecycle()
    val resolvedTrackId = remember(trackId, spotifyUrl) {
        trackId?.takeIf { it.isNotBlank() }
            ?: com.example.data.MusicSearchClient.extractDeezerTrackId(spotifyUrl)
    }
    val trackKey = remember(resolvedTrackId, title, artist) {
        resolvedTrackId?.let { "card_id_$it" } ?: "card_${title.lowercase()}|${artist.lowercase()}"
    }
    var resolvedArtUrl by remember(artUrl, title, artist) { mutableStateOf(artUrl) }
    LaunchedEffect(artUrl, title, artist) {
        if (resolvedArtUrl.isNullOrBlank() && title.isNotBlank()) {
            val match = com.example.data.MusicSearchClient
                .searchTracks("$title $artist".trim(), limit = 1)
                .getOrNull()
                ?.firstOrNull()
            if (!match?.coverUrl.isNullOrBlank()) {
                resolvedArtUrl = match?.coverUrl
            }
        }
    }
    val isActive = playerState.activeKey == trackKey
    val isPlaying = isActive && playerState.isPlaying
    val isBuffering = isActive && playerState.isBuffering

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            if (isPlaying) 1.dp else 0.8.dp,
            if (isPlaying) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                com.example.data.MusicSearchClient.openMusicLink(
                    context = context,
                    urlOrQuery = spotifyUrl?.takeIf { it.isNotBlank() } ?: "$title $artist"
                )
            }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(50.dp)) {
                    if (!resolvedArtUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = resolvedArtUrl,
                            contentDescription = "$title album art",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Album,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = artist.ifBlank { "Track preview" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = {
                        com.example.data.MusicPreviewPlayer.toggleTrackPreview(
                            trackKey = trackKey,
                            title = title,
                            artist = artist,
                            trackId = resolvedTrackId
                        )
                    }
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            when {
                                isBuffering -> CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                isPlaying -> Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = "Stop preview",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                else -> Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Play 30-second preview",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = {
                        com.example.data.MusicSearchClient.openMusicLink(
                            context = context,
                            urlOrQuery = spotifyUrl?.takeIf { it.isNotBlank() } ?: "$title $artist"
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open full track",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (isPlaying) {
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { playerState.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                )
            }
        }
    }
}

/**
 * Sleek, low-profile inline audio bar used beneath photo, video, and note posts
 * so background music feels native and effortless instead of a bulky stacked card.
 */
@Composable
fun BackgroundMusicStrip(
    title: String,
    artist: String,
    spotifyUrl: String?,
    artUrl: String?,
    modifier: Modifier = Modifier,
    trackId: String? = null
) {
    val context = LocalContext.current
    val playerState by com.example.data.MusicPreviewPlayer.state.collectAsStateWithLifecycle()
    val resolvedTrackId = remember(trackId, spotifyUrl) {
        trackId?.takeIf { it.isNotBlank() }
            ?: com.example.data.MusicSearchClient.extractDeezerTrackId(spotifyUrl)
    }
    val trackKey = remember(resolvedTrackId, title, artist) {
        resolvedTrackId?.let { "bg_id_$it" } ?: "bg_${title.lowercase()}|${artist.lowercase()}"
    }
    val isActive = playerState.activeKey == trackKey
    val isPlaying = isActive && playerState.isPlaying
    val isBuffering = isActive && playerState.isBuffering

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                com.example.data.MusicPreviewPlayer.toggleTrackPreview(
                    trackKey = trackKey,
                    title = title,
                    artist = artist,
                    trackId = resolvedTrackId
                )
            }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!artUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = artUrl,
                            contentDescription = "$title cover",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Album,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (artist.isNotBlank()) {
                        Text(
                            text = artist,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = {
                        com.example.data.MusicPreviewPlayer.toggleTrackPreview(
                            trackKey = trackKey,
                            title = title,
                            artist = artist,
                            trackId = resolvedTrackId
                        )
                    },
                    shape = CircleShape,
                    color = if (isPlaying) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        when {
                            isBuffering -> CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 1.8.dp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            isPlaying -> Icon(
                                imageVector = Icons.Rounded.Pause,
                                contentDescription = "Pause preview",
                                tint = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.size(17.dp)
                            )
                            else -> Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play preview",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        com.example.data.MusicSearchClient.openMusicLink(
                            context = context,
                            urlOrQuery = spotifyUrl?.takeIf { it.isNotBlank() } ?: "$title $artist"
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open full track",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (isPlaying) {
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { playerState.progress },
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                    trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                )
            }
        }
    }
}

@Composable
fun ZoomablePhotoDialog(
    photoPayload: String,
    title: String,
    onDismiss: () -> Unit
) {
    val reducedMotion = LocalKithReducedMotion.current
    var entered by remember { mutableStateOf(false) }
    var targetScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(Unit) { entered = true }

    val enterAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(if (reducedMotion) 0 else 220),
        label = "zoom_photo_alpha"
    )
    val enterScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.92f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "zoom_photo_enter_scale"
    )
    val zoomScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "zoom_photo_pinch_scale"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            color = Color.Black.copy(alpha = enterAlpha),
            modifier = Modifier
                .fillMaxSize()
                .testTag("zoomable_photo_dialog")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (targetScale > 1.2f) {
                                    targetScale = 1f
                                    panOffset = Offset.Zero
                                } else {
                                    targetScale = 2.5f
                                }
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val nextScale = (targetScale * gestureZoom).coerceIn(1f, 5f)
                            targetScale = nextScale
                            panOffset = if (nextScale <= 1.01f) {
                                Offset.Zero
                            } else {
                                val maxX = (size.width * (nextScale - 1f)) / 2f
                                val maxY = (size.height * (nextScale - 1f)) / 2f
                                Offset(
                                    (panOffset.x + pan.x).coerceIn(-maxX, maxX),
                                    (panOffset.y + pan.y).coerceIn(-maxY, maxY)
                                )
                            }
                        }
                    }
            ) {
                Base64Photo(
                    base64 = photoPayload,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .align(Alignment.Center)
                        .graphicsLayer {
                            val combined = enterScale * zoomScale
                            scaleX = combined
                            scaleY = combined
                            translationX = panOffset.x
                            translationY = panOffset.y
                            alpha = enterAlpha
                        }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val dlContext = LocalContext.current
                        val dlScope = rememberCoroutineScope()
                        var isSavingPhoto by remember { mutableStateOf(false) }
                        IconButton(
                            onClick = {
                                if (!isSavingPhoto) {
                                    isSavingPhoto = true
                                    dlScope.launch {
                                        MediaDownloadHelper.savePhoto(dlContext, photoPayload)
                                            .onSuccess {
                                                KithNoticeBus.success("Saved to Pictures/Kith")
                                            }
                                            .onFailure { err ->
                                                KithNoticeBus.error(err.localizedMessage ?: "Could not save photo.")
                                            }
                                        isSavingPhoto = false
                                    }
                                }
                            },
                            enabled = !isSavingPhoto,
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                                .testTag("download_zoom_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "Save photo to device",
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                                .testTag("close_zoom_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close photo",
                                tint = Color.White
                            )
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.52f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 20.dp)
                ) {
                    Text(
                        text = if (targetScale > 1.05f) "Pinch or double-tap to reset" else "Pinch or double-tap to zoom",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.86f),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
                KithInAppNoticeOverlay(modifier = Modifier.align(Alignment.TopCenter))
            }
        }
    }
}

@Composable
fun VideoPlayerDialog(
    videoPath: String?,
    title: String,
    videoUrl: String? = null,
    videoUri: Uri? = null,
    initialZoom: Float = 1f,
    initialPanX: Float = 0f,
    initialPanY: Float = 0f,
    onDismiss: () -> Unit
) {
    val reducedMotion = LocalKithReducedMotion.current
    val localExists = remember(videoPath) { !videoPath.isNullOrBlank() && File(videoPath).exists() }
    val streamUri = remember(videoPath, videoUrl, videoUri, localExists) {
        when {
            videoUri != null -> videoUri
            localExists && !videoPath.isNullOrBlank() -> Uri.fromFile(File(videoPath))
            !videoUrl.isNullOrBlank() && videoUrl.startsWith("https://", ignoreCase = true) -> Uri.parse(videoUrl)
            else -> null
        }
    }

    var entered by remember { mutableStateOf(false) }
    var isBuffering by remember(streamUri) { mutableStateOf(streamUri != null && videoUri == null && !localExists) }
    var targetScale by remember(initialZoom) { mutableFloatStateOf(initialZoom.coerceIn(1f, 3f)) }
    var panOffset by remember(initialPanX, initialPanY) { mutableStateOf(Offset.Zero) }
    var hasAppliedInitialPan by remember(initialPanX, initialPanY) { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    val enterAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(if (reducedMotion) 0 else 220),
        label = "video_dialog_alpha"
    )
    val enterScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.93f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "video_dialog_enter_scale"
    )
    val zoomScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "video_dialog_zoom_scale"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Surface(
            color = Color.Black.copy(alpha = enterAlpha),
            modifier = Modifier
                .fillMaxSize()
                .testTag("video_player_dialog")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                hasAppliedInitialPan = true
                                if (targetScale > 1.2f) {
                                    targetScale = 1f
                                    panOffset = Offset.Zero
                                } else {
                                    targetScale = 2.2f
                                }
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            hasAppliedInitialPan = true
                            val nextScale = (targetScale * gestureZoom).coerceIn(1f, 4f)
                            targetScale = nextScale
                            panOffset = if (nextScale <= 1.01f) {
                                Offset.Zero
                            } else {
                                val maxX = (size.width * (nextScale - 1f)) / 2f
                                val maxY = (size.height * (nextScale - 1f)) / 2f
                                Offset(
                                    (panOffset.x + pan.x).coerceIn(-maxX, maxX),
                                    (panOffset.y + pan.y).coerceIn(-maxY, maxY)
                                )
                            }
                        }
                    }
            ) {
                if (streamUri != null) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                val controller = MediaController(ctx)
                                controller.setAnchorView(this)
                                setMediaController(controller)
                                setVideoURI(streamUri)
                                setOnPreparedListener { mp ->
                                    isBuffering = false
                                    mp.isLooping = true
                                    start()
                                }
                                setOnErrorListener { _, _, _ ->
                                    isBuffering = false
                                    true
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.Center)
                            .graphicsLayer {
                                val combined = enterScale * zoomScale
                                scaleX = combined
                                scaleY = combined
                                val baseTx = if (!hasAppliedInitialPan && initialPanX != 0f) initialPanX * size.width * 0.5f else 0f
                                val baseTy = if (!hasAppliedInitialPan && initialPanY != 0f) initialPanY * size.height * 0.5f else 0f
                                translationX = panOffset.x + baseTx
                                translationY = panOffset.y + baseTy
                                alpha = enterAlpha
                            }
                    )
                    if (isBuffering) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Saved on uploader's device",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "This video is only available on the device it was shared from.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.LightGray,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!videoUrl.isNullOrBlank() || localExists) {
                            val dlContext = LocalContext.current
                            val dlScope = rememberCoroutineScope()
                            var isSavingVideo by remember { mutableStateOf(false) }
                            IconButton(
                                onClick = {
                                    if (!isSavingVideo) {
                                        isSavingVideo = true
                                        KithNoticeBus.show("Saving video…")
                                        dlScope.launch {
                                            MediaDownloadHelper.saveVideo(dlContext, videoUrl, videoPath)
                                                .onSuccess {
                                                    KithNoticeBus.success("Saved to Movies/Kith")
                                                }
                                                .onFailure { err ->
                                                    KithNoticeBus.error(err.localizedMessage ?: "Could not save video.")
                                                }
                                            isSavingVideo = false
                                        }
                                    }
                                },
                                enabled = !isSavingVideo,
                                modifier = Modifier
                                    .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                                    .testTag("download_video_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Save video to device",
                                    tint = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.background(Color.Black.copy(alpha = 0.45f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close video",
                                tint = Color.White
                            )
                        }
                    }
                }
                KithInAppNoticeOverlay(modifier = Modifier.align(Alignment.TopCenter))
            }
        }
    }
}

private val relTimeFormatTl = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue() = SimpleDateFormat("MMM d", Locale.getDefault())
}
private val eventDateTimeFormatTl = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue() = SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault())
}
private val shortDateFormatTl = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue() = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
}

fun formatRelativeTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "Just now"
    val diffMs = (System.currentTimeMillis() - date.time).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    return when {
        mins < 1 -> "Just now"
        mins < 60 -> "${mins}m ago"
        mins < 1440 -> "${mins / 60}h ago"
        else -> relTimeFormatTl.get()?.format(date) ?: ""
    }
}

fun formatEventDateTime(epochMs: Long): String {
    if (epochMs <= 0L) return "TBD"
    return eventDateTimeFormatTl.get()?.format(Date(epochMs)) ?: "TBD"
}

fun formatShortDate(epochMs: Long): String {
    if (epochMs <= 0L) return "TBD"
    return shortDateFormatTl.get()?.format(Date(epochMs)) ?: "TBD"
}

fun formatDurationMs(durationMs: Long): String {
    val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

@Composable
fun LocationSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    onLocationSelected: (ResolvedLocation) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = "Search street, venue, or city",
    leadingIcon: ImageVector = Icons.Rounded.LocationOn
) {
    val context = LocalContext.current
    var suggestions by remember { mutableStateOf<List<ResolvedLocation>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var skipNextQuery by remember { mutableStateOf(false) }

    LaunchedEffect(value) {
        if (skipNextQuery) {
            skipNextQuery = false
            return@LaunchedEffect
        }
        val query = value.trim()
        if (query.length < 3) {
            suggestions = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        delay(350L)
        isSearching = true
        suggestions = LocationHelper.searchLocations(context, query, limit = 6)
        isSearching = false
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        KithTextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            placeholder = placeholder,
            leadingIcon = leadingIcon,
            trailingIcon = {
                when {
                    isSearching -> CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    value.isNotEmpty() -> IconButton(
                        onClick = {
                            onValueChange("")
                            suggestions = emptyList()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear location",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    else -> Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        AnimatedVisibility(
            visible = suggestions.isNotEmpty(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    suggestions.forEachIndexed { idx, result ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    skipNextQuery = true
                                    onValueChange(result.label)
                                    suggestions = emptyList()
                                    onLocationSelected(result)
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = result.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (result.shortLabel.isNotBlank() && result.shortLabel != result.label) {
                                    Text(
                                        text = result.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (idx < suggestions.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }
    }
}
