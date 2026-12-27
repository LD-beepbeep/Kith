package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.LocalKithReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class KithNoticeTone { INFO, SUCCESS, ERROR }

data class KithNotice(
    val message: String,
    val tone: KithNoticeTone = KithNoticeTone.INFO,
    val id: Long = System.nanoTime()
)

/**
 * Lightweight in-app notification bus that replaces Android system Toast bubbles
 * with a cohesive floating pill banner rendered inside Kith.
 */
object KithNoticeBus {
    private val _current = MutableStateFlow<KithNotice?>(null)
    val current: StateFlow<KithNotice?> = _current.asStateFlow()

    fun show(message: String, tone: KithNoticeTone = KithNoticeTone.INFO) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        _current.value = KithNotice(message = clean, tone = tone)
    }

    fun success(message: String) = show(message, KithNoticeTone.SUCCESS)

    fun error(message: String) = show(message, KithNoticeTone.ERROR)

    fun dismiss(id: Long? = null) {
        val cur = _current.value ?: return
        if (id == null || cur.id == id) {
            _current.value = null
        }
    }
}

@Composable
fun KithInAppNoticeOverlay(
    modifier: Modifier = Modifier,
    autoDismissMs: Long = 2800L
) {
    val notice by KithNoticeBus.current.collectAsStateWithLifecycle()
    val reducedMotion = LocalKithReducedMotion.current

    LaunchedEffect(notice?.id) {
        val active = notice ?: return@LaunchedEffect
        delay(autoDismissMs)
        KithNoticeBus.dismiss(active.id)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = notice != null,
            enter = if (reducedMotion) {
                fadeIn(tween(0))
            } else {
                slideInVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    initialOffsetY = { -it - 24 }
                ) + fadeIn(tween(180, easing = FastOutSlowInEasing))
            },
            exit = if (reducedMotion) {
                fadeOut(tween(0))
            } else {
                slideOutVertically(
                    animationSpec = tween(160, easing = FastOutSlowInEasing),
                    targetOffsetY = { -it - 24 }
                ) + fadeOut(tween(140))
            }
        ) {
            val active = notice ?: return@AnimatedVisibility
            val containerColor = when (active.tone) {
                KithNoticeTone.SUCCESS -> MaterialTheme.colorScheme.primaryContainer
                KithNoticeTone.ERROR -> MaterialTheme.colorScheme.errorContainer
                KithNoticeTone.INFO -> MaterialTheme.colorScheme.surfaceContainerHighest
            }
            val contentColor = when (active.tone) {
                KithNoticeTone.SUCCESS -> MaterialTheme.colorScheme.onPrimaryContainer
                KithNoticeTone.ERROR -> MaterialTheme.colorScheme.onErrorContainer
                KithNoticeTone.INFO -> MaterialTheme.colorScheme.onSurface
            }
            val borderColor = when (active.tone) {
                KithNoticeTone.SUCCESS -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                KithNoticeTone.ERROR -> MaterialTheme.colorScheme.error.copy(alpha = 0.34f)
                KithNoticeTone.INFO -> MaterialTheme.colorScheme.outlineVariant
            }
            val icon = when (active.tone) {
                KithNoticeTone.SUCCESS -> Icons.Rounded.CheckCircle
                KithNoticeTone.ERROR -> Icons.Rounded.ErrorOutline
                KithNoticeTone.INFO -> Icons.Rounded.Info
            }

            Surface(
                onClick = { KithNoticeBus.dismiss(active.id) },
                shape = RoundedCornerShape(999.dp),
                color = containerColor,
                border = BorderStroke(0.8.dp, borderColor),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .testTag("kith_in_app_notice")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = active.message,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = contentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
