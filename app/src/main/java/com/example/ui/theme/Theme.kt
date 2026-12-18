package com.example.ui.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.AppearanceMode
import com.example.data.CornerStyle
import com.example.data.KithThemePreset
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

private fun buildLightColorScheme(preset: KithThemePreset): ColorScheme = when (preset) {
    KithThemePreset.TERRACOTTA -> lightColorScheme(
        primary = BurntTerracotta,
        onPrimary = Color.White,
        primaryContainer = SoftApricot,
        onPrimaryContainer = DeepTerracotta,
        secondary = DeepSage,
        onSecondary = Color.White,
        secondaryContainer = MistySage,
        onSecondaryContainer = ForestInk,
        tertiary = VinylOchre,
        onTertiary = Color.White,
        tertiaryContainer = WarmAmberWash,
        onTertiaryContainer = DeepOchre,
        background = AlabasterPaper,
        onBackground = EspressoInk,
        surface = SoftCream,
        onSurface = EspressoInk,
        surfaceVariant = WarmLinen,
        onSurfaceVariant = WarmTaupe,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = SoftCream,
        surfaceContainer = WarmLinen,
        surfaceContainerHigh = WarmSand,
        outline = SandBorder,
        outlineVariant = SubtleDivider,
        error = CrimsonBerry,
        onError = Color.White,
        errorContainer = SoftRose,
        onErrorContainer = CrimsonBerry
    )
    KithThemePreset.SAGE -> lightColorScheme(
        primary = DeepSage,
        onPrimary = Color.White,
        primaryContainer = MistySage,
        onPrimaryContainer = ForestInk,
        secondary = BurntTerracotta,
        onSecondary = Color.White,
        secondaryContainer = SoftApricot,
        onSecondaryContainer = DeepTerracotta,
        tertiary = VinylOchre,
        onTertiary = Color.White,
        tertiaryContainer = WarmAmberWash,
        onTertiaryContainer = DeepOchre,
        background = AlabasterPaper,
        onBackground = EspressoInk,
        surface = SoftCream,
        onSurface = EspressoInk,
        surfaceVariant = WarmLinen,
        onSurfaceVariant = WarmTaupe,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = SoftCream,
        surfaceContainer = WarmLinen,
        surfaceContainerHigh = WarmSand,
        outline = SandBorder,
        outlineVariant = SubtleDivider,
        error = CrimsonBerry,
        onError = Color.White,
        errorContainer = SoftRose,
        onErrorContainer = CrimsonBerry
    )
    KithThemePreset.MIDNIGHT -> lightColorScheme(
        primary = CobaltPrimary,
        onPrimary = Color.White,
        primaryContainer = SoftIceBlue,
        onPrimaryContainer = DeepNavy,
        secondary = SeafoamSecondary,
        onSecondary = Color.White,
        secondaryContainer = SeafoamContainer,
        onSecondaryContainer = ForestInk,
        tertiary = VinylOchre,
        onTertiary = Color.White,
        tertiaryContainer = WarmAmberWash,
        onTertiaryContainer = DeepOchre,
        background = CoolMist,
        onBackground = MidnightInk,
        surface = CrispSnow,
        onSurface = MidnightInk,
        surfaceVariant = SlateSurface,
        onSurfaceVariant = SlateSubtext,
        surfaceContainerLowest = CrispSnow,
        surfaceContainerLow = CoolMist,
        surfaceContainer = SlateSurface,
        surfaceContainerHigh = SlateHigh,
        outline = SlateOutline,
        outlineVariant = SlateHigh,
        error = CrimsonBerry,
        onError = Color.White,
        errorContainer = SoftRose,
        onErrorContainer = CrimsonBerry
    )
    KithThemePreset.COBALT -> lightColorScheme(
        primary = CobaltPrimary,
        onPrimary = Color.White,
        primaryContainer = CobaltContainer,
        onPrimaryContainer = CobaltOnContainer,
        secondary = SeafoamSecondary,
        onSecondary = Color.White,
        secondaryContainer = SeafoamContainer,
        onSecondaryContainer = ForestInk,
        tertiary = BurntTerracotta,
        onTertiary = Color.White,
        tertiaryContainer = SoftApricot,
        onTertiaryContainer = DeepTerracotta,
        background = CoolMist,
        onBackground = MidnightInk,
        surface = CrispSnow,
        onSurface = MidnightInk,
        surfaceVariant = SlateSurface,
        onSurfaceVariant = SlateSubtext,
        surfaceContainerLowest = CrispSnow,
        surfaceContainerLow = CoolMist,
        surfaceContainer = SlateSurface,
        surfaceContainerHigh = SlateHigh,
        outline = SlateOutline,
        outlineVariant = SlateHigh,
        error = CrimsonBerry,
        onError = Color.White,
        errorContainer = SoftRose,
        onErrorContainer = CrimsonBerry
    )
    KithThemePreset.ROSEWOOD -> lightColorScheme(
        primary = RosewoodPrimary,
        onPrimary = Color.White,
        primaryContainer = RosewoodContainer,
        onPrimaryContainer = RosewoodOnContainer,
        secondary = ClaySecondary,
        onSecondary = Color.White,
        secondaryContainer = ClayContainer,
        onSecondaryContainer = EspressoInk,
        tertiary = DeepSage,
        onTertiary = Color.White,
        tertiaryContainer = MistySage,
        onTertiaryContainer = ForestInk,
        background = AlabasterPaper,
        onBackground = EspressoInk,
        surface = SoftCream,
        onSurface = EspressoInk,
        surfaceVariant = WarmLinen,
        onSurfaceVariant = WarmTaupe,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = SoftCream,
        surfaceContainer = WarmLinen,
        surfaceContainerHigh = WarmSand,
        outline = SandBorder,
        outlineVariant = SubtleDivider,
        error = CrimsonBerry,
        onError = Color.White,
        errorContainer = SoftRose,
        onErrorContainer = CrimsonBerry
    )
}

private fun buildDarkColorScheme(preset: KithThemePreset): ColorScheme = when (preset) {
    KithThemePreset.TERRACOTTA -> darkColorScheme(
        primary = GlowingTerracotta,
        onPrimary = DeepTerracotta,
        primaryContainer = DarkApricot,
        onPrimaryContainer = SoftPeachText,
        secondary = SoftSage,
        onSecondary = ForestInk,
        secondaryContainer = DarkSage,
        onSecondaryContainer = MintInk,
        tertiary = WarmGold,
        onTertiary = DeepOchre,
        tertiaryContainer = DarkOchre,
        onTertiaryContainer = CreamGoldText,
        background = CharcoalEspresso,
        onBackground = WarmIvory,
        surface = WarmObsidian,
        onSurface = WarmIvory,
        surfaceVariant = DarkUmber,
        onSurfaceVariant = MutedStone,
        surfaceContainerLowest = CharcoalEspresso,
        surfaceContainerLow = WarmObsidian,
        surfaceContainer = DarkUmber,
        surfaceContainerHigh = DeepBark,
        outline = UmberOutline,
        outlineVariant = DeepBark,
        error = SoftRose,
        onError = CrimsonBerry,
        errorContainer = CrimsonBerry,
        onErrorContainer = SoftRose
    )
    KithThemePreset.SAGE -> darkColorScheme(
        primary = SoftSage,
        onPrimary = ForestInk,
        primaryContainer = DarkSage,
        onPrimaryContainer = MintInk,
        secondary = GlowingTerracotta,
        onSecondary = DeepTerracotta,
        secondaryContainer = DarkApricot,
        onSecondaryContainer = SoftPeachText,
        tertiary = WarmGold,
        onTertiary = DeepOchre,
        tertiaryContainer = DarkOchre,
        onTertiaryContainer = CreamGoldText,
        background = CharcoalEspresso,
        onBackground = WarmIvory,
        surface = WarmObsidian,
        onSurface = WarmIvory,
        surfaceVariant = DarkUmber,
        onSurfaceVariant = MutedStone,
        surfaceContainerLowest = CharcoalEspresso,
        surfaceContainerLow = WarmObsidian,
        surfaceContainer = DarkUmber,
        surfaceContainerHigh = DeepBark,
        outline = UmberOutline,
        outlineVariant = DeepBark,
        error = SoftRose,
        onError = CrimsonBerry,
        errorContainer = CrimsonBerry,
        onErrorContainer = SoftRose
    )
    KithThemePreset.MIDNIGHT, KithThemePreset.COBALT -> darkColorScheme(
        primary = SlateBlueAccent,
        onPrimary = DeepNavy,
        primaryContainer = DeepNavy,
        onPrimaryContainer = SoftIceBlue,
        secondary = SoftSage,
        onSecondary = ForestInk,
        secondaryContainer = DarkSage,
        onSecondaryContainer = MintInk,
        tertiary = WarmGold,
        onTertiary = DeepOchre,
        tertiaryContainer = DarkOchre,
        onTertiaryContainer = CreamGoldText,
        background = MidnightBg,
        onBackground = WarmIvory,
        surface = MidnightCard,
        onSurface = WarmIvory,
        surfaceVariant = MidnightCardHigh,
        onSurfaceVariant = MutedStone,
        surfaceContainerLowest = MidnightBg,
        surfaceContainerLow = MidnightCard,
        surfaceContainer = MidnightCardHigh,
        surfaceContainerHigh = MidnightCardHigh,
        outline = SlateSubtext,
        outlineVariant = MidnightCardHigh,
        error = SoftRose,
        onError = CrimsonBerry,
        errorContainer = CrimsonBerry,
        onErrorContainer = SoftRose
    )
    KithThemePreset.ROSEWOOD -> darkColorScheme(
        primary = RosewoodGlow,
        onPrimary = RosewoodOnContainer,
        primaryContainer = RosewoodDarkContainer,
        onPrimaryContainer = RosewoodContainer,
        secondary = SoftSage,
        onSecondary = ForestInk,
        secondaryContainer = DarkSage,
        onSecondaryContainer = MintInk,
        tertiary = WarmGold,
        onTertiary = DeepOchre,
        tertiaryContainer = DarkOchre,
        onTertiaryContainer = CreamGoldText,
        background = CharcoalEspresso,
        onBackground = WarmIvory,
        surface = WarmObsidian,
        onSurface = WarmIvory,
        surfaceVariant = DarkUmber,
        onSurfaceVariant = MutedStone,
        surfaceContainerLowest = CharcoalEspresso,
        surfaceContainerLow = WarmObsidian,
        surfaceContainer = DarkUmber,
        surfaceContainerHigh = DeepBark,
        outline = UmberOutline,
        outlineVariant = DeepBark,
        error = SoftRose,
        onError = CrimsonBerry,
        errorContainer = CrimsonBerry,
        onErrorContainer = SoftRose
    )
}

fun buildKithShapes(cornerStyle: CornerStyle): Shapes = when (cornerStyle) {
    CornerStyle.ROUNDED -> Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(26.dp),
        extraLarge = RoundedCornerShape(32.dp)
    )
    CornerStyle.SOFT -> Shapes(
        extraSmall = RoundedCornerShape(6.dp),
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(14.dp),
        large = RoundedCornerShape(18.dp),
        extraLarge = RoundedCornerShape(24.dp)
    )
    CornerStyle.CRISP -> Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(10.dp),
        large = RoundedCornerShape(14.dp),
        extraLarge = RoundedCornerShape(18.dp)
    )
}

@Composable
fun KithTheme(
    settings: KithUserSettings = KithUserSettings(),
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (settings.appearanceMode) {
        AppearanceMode.SYSTEM -> systemDark
        AppearanceMode.LIGHT -> false
        AppearanceMode.DARK -> true
    }

    val colorScheme = if (useDark) {
        buildDarkColorScheme(settings.themePreset)
    } else {
        buildLightColorScheme(settings.themePreset)
    }

    val reducedMotion = rememberIsReducedMotion()

    CompositionLocalProvider(LocalKithReducedMotion provides reducedMotion) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KithTypography,
            shapes = buildKithShapes(settings.cornerStyle),
            content = content
        )
    }
}
