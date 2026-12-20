package com.example.ui.theme

import android.provider.Settings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.KithUserSettings

val LocalKithReducedMotion = staticCompositionLocalOf { false }

@Composable
fun rememberIsReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        }.getOrDefault(false)
    }
}

private val KithWarmBentoColorScheme = lightColorScheme(
    primary = SunsetTerracotta,
    onPrimary = Color.White,
    primaryContainer = SoftApricot,
    onPrimaryContainer = DeepTerracotta,
    secondary = SageConfirmed,
    onSecondary = Color.White,
    secondaryContainer = MistySage,
    onSecondaryContainer = ForestInk,
    tertiary = OchreAccent,
    onTertiary = Color.White,
    tertiaryContainer = AmberBento,
    onTertiaryContainer = AmberInk,
    background = WarmCanvas,
    onBackground = CharcoalInk,
    surface = WarmSurface,
    onSurface = CharcoalInk,
    surfaceVariant = WarmSandCard,
    onSurfaceVariant = WarmMutedInk,
    surfaceContainerLowest = WarmSurface,
    surfaceContainerLow = Color(0xFFFAF9F6),
    surfaceContainer = WarmSandCard,
    surfaceContainerHigh = WarmSandHigh,
    surfaceContainerHighest = Color(0xFFDFD9CD),
    outline = WarmOutline,
    outlineVariant = WarmDivider,
    error = CrimsonBerry,
    onError = Color.White,
    errorContainer = SoftRose,
    onErrorContainer = CrimsonBerry
)

private val KithBentoShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KithTheme(
    @Suppress("UNUSED_PARAMETER") settings: KithUserSettings = KithUserSettings(),
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberIsReducedMotion()
    CompositionLocalProvider(LocalKithReducedMotion provides reducedMotion) {
        MaterialTheme(
            colorScheme = KithWarmBentoColorScheme,
            typography = KithTypography,
            shapes = KithBentoShapes,
            content = content
        )
    }
}
