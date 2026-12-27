package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.KithUserSettings

data class KithExtendedColors(
    val isDark: Boolean,
    val amberBg: Color,
    val amberInk: Color,
    val sageBg: Color,
    val sageInk: Color,
    val mistBg: Color,
    val mistInk: Color,
    val freeBg: Color,
    val freeInk: Color,
    val navBarContainer: Color,
    val navBarActiveBg: Color,
    val navBarActiveContent: Color,
    val navBarInactiveContent: Color,
    val navBarBorder: Color
)

data class KithThemePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val isDark: Boolean,
    val previewCanvas: Color,
    val previewCard: Color,
    val previewAccent: Color,
    val colorScheme: ColorScheme,
    val extended: KithExtendedColors
)

object KithThemeCatalog {
    val lightPresets: List<KithThemePreset> = listOf(
        KithThemePreset(
            id = "warm_sand",
            name = "Warm Sand",
            subtitle = "Cream canvas & terracotta",
            isDark = false,
            previewCanvas = WarmCanvas,
            previewCard = WarmSurface,
            previewAccent = SunsetTerracotta,
            colorScheme = lightColorScheme(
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
            ),
            extended = KithExtendedColors(
                isDark = false,
                amberBg = AmberBento,
                amberInk = AmberInk,
                sageBg = MistySage,
                sageInk = SageConfirmed,
                mistBg = MistBlueBento,
                mistInk = MistBlueInk,
                freeBg = FreePingContainer,
                freeInk = FreePingGreen,
                navBarContainer = Color(0xFFFDFCF9).copy(alpha = 0.90f),
                navBarActiveBg = CharcoalInk,
                navBarActiveContent = Color.White,
                navBarInactiveContent = CharcoalInk.copy(alpha = 0.62f),
                navBarBorder = CharcoalInk.copy(alpha = 0.08f)
            )
        ),
        KithThemePreset(
            id = "coastal_mist",
            name = "Coastal Mist",
            subtitle = "Cool paper & deep teal",
            isDark = false,
            previewCanvas = Color(0xFFF3F7F9),
            previewCard = Color(0xFFFFFFFF),
            previewAccent = Color(0xFF0E5E73),
            colorScheme = lightColorScheme(
                primary = Color(0xFF0E5E73),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFD4EAF0),
                onPrimaryContainer = Color(0xFF08323E),
                secondary = Color(0xFF2B6F63),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFD9EEEA),
                onSecondaryContainer = Color(0xFF0F352E),
                tertiary = Color(0xFF4A6FA5),
                onTertiary = Color.White,
                tertiaryContainer = Color(0xFFDCE7F7),
                onTertiaryContainer = Color(0xFF162E52),
                background = Color(0xFFF3F7F9),
                onBackground = Color(0xFF13222B),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF13222B),
                surfaceVariant = Color(0xFFE7EFF3),
                onSurfaceVariant = Color(0xFF546875),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFF8FBFC),
                surfaceContainer = Color(0xFFE8F0F4),
                surfaceContainerHigh = Color(0xFFDAE6EC),
                surfaceContainerHighest = Color(0xFFCEDCE4),
                outline = Color(0xFFC5D5DE),
                outlineVariant = Color(0xFFDCE6EC),
                error = CrimsonBerry,
                onError = Color.White,
                errorContainer = SoftRose,
                onErrorContainer = CrimsonBerry
            ),
            extended = KithExtendedColors(
                isDark = false,
                amberBg = Color(0xFFFBECD2),
                amberInk = Color(0xFF634109),
                sageBg = Color(0xFFD9EEEA),
                sageInk = Color(0xFF1E594F),
                mistBg = Color(0xFFD8E9F8),
                mistInk = Color(0xFF153A5B),
                freeBg = Color(0xFFD3F1E5),
                freeInk = Color(0xFF1B7752),
                navBarContainer = Color(0xFFFAFDFF).copy(alpha = 0.90f),
                navBarActiveBg = Color(0xFF0E5E73),
                navBarActiveContent = Color.White,
                navBarInactiveContent = Color(0xFF13222B).copy(alpha = 0.60f),
                navBarBorder = Color(0xFF13222B).copy(alpha = 0.08f)
            )
        ),
        KithThemePreset(
            id = "sage_linen",
            name = "Sage Linen",
            subtitle = "Soft linen & botanical green",
            isDark = false,
            previewCanvas = Color(0xFFF4F6F1),
            previewCard = Color(0xFFFFFFFF),
            previewAccent = Color(0xFF36694E),
            colorScheme = lightColorScheme(
                primary = Color(0xFF36694E),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFD9EBDF),
                onPrimaryContainer = Color(0xFF133022),
                secondary = Color(0xFF7B6342),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFF0E6D6),
                onSecondaryContainer = Color(0xFF3C2D18),
                tertiary = Color(0xFF4C7A68),
                onTertiary = Color.White,
                tertiaryContainer = Color(0xFFE0ECE5),
                onTertiaryContainer = Color(0xFF17352A),
                background = Color(0xFFF4F6F1),
                onBackground = Color(0xFF1A221D),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF1A221D),
                surfaceVariant = Color(0xFFE9EEE4),
                onSurfaceVariant = Color(0xFF5A655C),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFF9FAF7),
                surfaceContainer = Color(0xFFE9EFE5),
                surfaceContainerHigh = Color(0xFFDEE6D8),
                surfaceContainerHighest = Color(0xFFD2DDCB),
                outline = Color(0xFFCBD4C5),
                outlineVariant = Color(0xFFDEE5D9),
                error = CrimsonBerry,
                onError = Color.White,
                errorContainer = SoftRose,
                onErrorContainer = CrimsonBerry
            ),
            extended = KithExtendedColors(
                isDark = false,
                amberBg = Color(0xFFF5E6C9),
                amberInk = Color(0xFF593D0A),
                sageBg = Color(0xFFD9EBDF),
                sageInk = Color(0xFF23523A),
                mistBg = Color(0xFFDEE9F2),
                mistInk = Color(0xFF1E3C56),
                freeBg = Color(0xFFD5F0E1),
                freeInk = Color(0xFF1F744A),
                navBarContainer = Color(0xFFFBFCF9).copy(alpha = 0.90f),
                navBarActiveBg = Color(0xFF36694E),
                navBarActiveContent = Color.White,
                navBarInactiveContent = Color(0xFF1A221D).copy(alpha = 0.60f),
                navBarBorder = Color(0xFF1A221D).copy(alpha = 0.08f)
            )
        ),
        KithThemePreset(
            id = "rose_clay",
            name = "Rose Clay",
            subtitle = "Blush stone & clay berry",
            isDark = false,
            previewCanvas = Color(0xFFFAF4F3),
            previewCard = Color(0xFFFFFFFF),
            previewAccent = Color(0xFFB54A59),
            colorScheme = lightColorScheme(
                primary = Color(0xFFB54A59),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFF8DEE1),
                onPrimaryContainer = Color(0xFF4D151F),
                secondary = Color(0xFF7D5A52),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFF1E4E0),
                onSecondaryContainer = Color(0xFF39231E),
                tertiary = Color(0xFFB87451),
                onTertiary = Color.White,
                tertiaryContainer = Color(0xFFF8E5D9),
                onTertiaryContainer = Color(0xFF4A2714),
                background = Color(0xFFFAF4F3),
                onBackground = Color(0xFF231819),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF231819),
                surfaceVariant = Color(0xFFF2E8E7),
                onSurfaceVariant = Color(0xFF6E5C5E),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFFCF8F8),
                surfaceContainer = Color(0xFFF2E8E7),
                surfaceContainerHigh = Color(0xFFE9DCDA),
                surfaceContainerHighest = Color(0xFFE0D0CD),
                outline = Color(0xFFDBC8C6),
                outlineVariant = Color(0xFFEADEDD),
                error = Color(0xFFB3261E),
                onError = Color.White,
                errorContainer = Color(0xFFF9DEDC),
                onErrorContainer = Color(0xFF410E0B)
            ),
            extended = KithExtendedColors(
                isDark = false,
                amberBg = Color(0xFFF8E5D1),
                amberInk = Color(0xFF5D3714),
                sageBg = Color(0xFFDFECE3),
                sageInk = Color(0xFF275C45),
                mistBg = Color(0xFFE4E5F5),
                mistInk = Color(0xFF2B2D5F),
                freeBg = Color(0xFFD7F2E4),
                freeInk = Color(0xFF1F7B53),
                navBarContainer = Color(0xFFFFFBFA).copy(alpha = 0.90f),
                navBarActiveBg = Color(0xFFB54A59),
                navBarActiveContent = Color.White,
                navBarInactiveContent = Color(0xFF231819).copy(alpha = 0.60f),
                navBarBorder = Color(0xFF231819).copy(alpha = 0.08f)
            )
        ),
        KithThemePreset(
            id = "crisp_daylight",
            name = "Crisp Daylight",
            subtitle = "Pure white & ink black",
            isDark = false,
            previewCanvas = Color(0xFFF4F4F6),
            previewCard = Color(0xFFFFFFFF),
            previewAccent = Color(0xFF1F2329),
            colorScheme = lightColorScheme(
                primary = Color(0xFF1F2329),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFE5E7EB),
                onPrimaryContainer = Color(0xFF111317),
                secondary = Color(0xFF2563EB),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFFDBEAFE),
                onSecondaryContainer = Color(0xFF1E3A8A),
                tertiary = Color(0xFF4F46E5),
                onTertiary = Color.White,
                tertiaryContainer = Color(0xFFE0E7FF),
                onTertiaryContainer = Color(0xFF312E81),
                background = Color(0xFFF4F4F6),
                onBackground = Color(0xFF111317),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF111317),
                surfaceVariant = Color(0xFFEBEDF0),
                onSurfaceVariant = Color(0xFF5D636E),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFFAFAFB),
                surfaceContainer = Color(0xFFECEEF2),
                surfaceContainerHigh = Color(0xFFE2E5EB),
                surfaceContainerHighest = Color(0xFFD8DCE3),
                outline = Color(0xFFCFD4DC),
                outlineVariant = Color(0xFFE5E8EE),
                error = Color(0xFFDC2626),
                onError = Color.White,
                errorContainer = Color(0xFFFEE2E2),
                onErrorContainer = Color(0xFF7F1D1D)
            ),
            extended = KithExtendedColors(
                isDark = false,
                amberBg = Color(0xFFFEF3C7),
                amberInk = Color(0xFF78350F),
                sageBg = Color(0xFFDCFCE7),
                sageInk = Color(0xFF166534),
                mistBg = Color(0xFFDBEAFE),
                mistInk = Color(0xFF1E40AF),
                freeBg = Color(0xFFDCFCE7),
                freeInk = Color(0xFF15803D),
                navBarContainer = Color(0xFFFFFFFF).copy(alpha = 0.90f),
                navBarActiveBg = Color(0xFF111317),
                navBarActiveContent = Color.White,
                navBarInactiveContent = Color(0xFF111317).copy(alpha = 0.60f),
                navBarBorder = Color(0xFF111317).copy(alpha = 0.09f)
            )
        )
    )

    val darkPresets: List<KithThemePreset> = listOf(
        KithThemePreset(
            id = "obsidian_warm",
            name = "Obsidian Warm",
            subtitle = "Deep charcoal & amber glow",
            isDark = true,
            previewCanvas = Color(0xFF141416),
            previewCard = Color(0xFF1F1F23),
            previewAccent = Color(0xFFEA8B4B),
            colorScheme = darkColorScheme(
                primary = Color(0xFFEA8B4B),
                onPrimary = Color(0xFF2B1203),
                primaryContainer = Color(0xFF472512),
                onPrimaryContainer = Color(0xFFFFDCC4),
                secondary = Color(0xFF6FC49F),
                onSecondary = Color(0xFF0A2A1D),
                secondaryContainer = Color(0xFF1B3A2E),
                onSecondaryContainer = Color(0xFFC9F2DE),
                tertiary = Color(0xFFE7B866),
                onTertiary = Color(0xFF332204),
                tertiaryContainer = Color(0xFF3F2E12),
                onTertiaryContainer = Color(0xFFFDE3B4),
                background = Color(0xFF141416),
                onBackground = Color(0xFFF4F1EC),
                surface = Color(0xFF1C1C1F),
                onSurface = Color(0xFFF4F1EC),
                surfaceVariant = Color(0xFF26262B),
                onSurfaceVariant = Color(0xFFAFA9A1),
                surfaceContainerLowest = Color(0xFF1F1F23),
                surfaceContainerLow = Color(0xFF1A1A1D),
                surfaceContainer = Color(0xFF26262B),
                surfaceContainerHigh = Color(0xFF303036),
                surfaceContainerHighest = Color(0xFF3B3B42),
                outline = Color(0xFF4C4A47),
                outlineVariant = Color(0xFF313034),
                error = Color(0xFFF28B82),
                onError = Color(0xFF3C0A06),
                errorContainer = Color(0xFF52201C),
                onErrorContainer = Color(0xFFFCD8D4)
            ),
            extended = KithExtendedColors(
                isDark = true,
                amberBg = Color(0xFF3B2D15),
                amberInk = Color(0xFFF6D59B),
                sageBg = Color(0xFF1B3429),
                sageInk = Color(0xFF8FD8B5),
                mistBg = Color(0xFF1E2F42),
                mistInk = Color(0xFFA6CBF5),
                freeBg = Color(0xFF18382B),
                freeInk = Color(0xFF7BE0AE),
                navBarContainer = Color(0xFF1C1C20).copy(alpha = 0.90f),
                navBarActiveBg = Color(0xFFEA8B4B),
                navBarActiveContent = Color(0xFF1B0C02),
                navBarInactiveContent = Color(0xFFF4F1EC).copy(alpha = 0.66f),
                navBarBorder = Color(0xFFFFFFFF).copy(alpha = 0.16f)
            )
        ),
        KithThemePreset(
            id = "midnight_slate",
            name = "Midnight Slate",
            subtitle = "Navy slate & sky accent",
            isDark = true,
            previewCanvas = Color(0xFF0E141E),
            previewCard = Color(0xFF172130),
            previewAccent = Color(0xFF74B9FF),
            colorScheme = darkColorScheme(
                primary = Color(0xFF74B9FF),
                onPrimary = Color(0xFF062544),
                primaryContainer = Color(0xFF183857),
                onPrimaryContainer = Color(0xFFD6EAFF),
                secondary = Color(0xFF6DD3C1),
                onSecondary = Color(0xFF082E28),
                secondaryContainer = Color(0xFF173A36),
                onSecondaryContainer = Color(0xFFC8F3EA),
                tertiary = Color(0xFFA5B4FC),
                onTertiary = Color(0xFF1E2356),
                tertiaryContainer = Color(0xFF282F5E),
                onTertiaryContainer = Color(0xFFE0E7FF),
                background = Color(0xFF0E141E),
                onBackground = Color(0xFFECF2F8),
                surface = Color(0xFF131B28),
                onSurface = Color(0xFFECF2F8),
                surfaceVariant = Color(0xFF1D293B),
                onSurfaceVariant = Color(0xFF9FB0C4),
                surfaceContainerLowest = Color(0xFF172130),
                surfaceContainerLow = Color(0xFF121A26),
                surfaceContainer = Color(0xFF1E2A3C),
                surfaceContainerHigh = Color(0xFF27364B),
                surfaceContainerHighest = Color(0xFF31425A),
                outline = Color(0xFF42556E),
                outlineVariant = Color(0xFF263448),
                error = Color(0xFFF28B82),
                onError = Color(0xFF3C0A06),
                errorContainer = Color(0xFF52201C),
                onErrorContainer = Color(0xFFFCD8D4)
            ),
            extended = KithExtendedColors(
                isDark = true,
                amberBg = Color(0xFF362E18),
                amberInk = Color(0xFFF3D79B),
                sageBg = Color(0xFF163532),
                sageInk = Color(0xFF8CE0CE),
                mistBg = Color(0xFF1B334E),
                mistInk = Color(0xFFA8D3FF),
                freeBg = Color(0xFF14352B),
                freeInk = Color(0xFF7BE0B2),
                navBarContainer = Color(0xFF151E2B).copy(alpha = 0.90f),
                navBarActiveBg = Color(0xFF74B9FF),
                navBarActiveContent = Color(0xFF06203B),
                navBarInactiveContent = Color(0xFFECF2F8).copy(alpha = 0.66f),
                navBarBorder = Color(0xFFFFFFFF).copy(alpha = 0.16f)
            )
        ),
        KithThemePreset(
            id = "deep_forest",
            name = "Deep Forest",
            subtitle = "Pine shadow & soft moss",
            isDark = true,
            previewCanvas = Color(0xFF0F1612),
            previewCard = Color(0xFF18221D),
            previewAccent = Color(0xFF7AC79C),
            colorScheme = darkColorScheme(
                primary = Color(0xFF7AC79C),
                onPrimary = Color(0xFF0A2C19),
                primaryContainer = Color(0xFF1D3F2D),
                onPrimaryContainer = Color(0xFFCDEFD9),
                secondary = Color(0xFFD7BA88),
                onSecondary = Color(0xFF30230D),
                secondaryContainer = Color(0xFF3B2F1B),
                onSecondaryContainer = Color(0xFFF4E2C1),
                tertiary = Color(0xFF88C0C8),
                onTertiary = Color(0xFF0E2C30),
                tertiaryContainer = Color(0xFF1C3A3F),
                onTertiaryContainer = Color(0xFFCEEBF0),
                background = Color(0xFF0F1612),
                onBackground = Color(0xFFECF2EE),
                surface = Color(0xFF141D18),
                onSurface = Color(0xFFECF2EE),
                surfaceVariant = Color(0xFF1F2B24),
                onSurfaceVariant = Color(0xFF9EB0A5),
                surfaceContainerLowest = Color(0xFF18221D),
                surfaceContainerLow = Color(0xFF131B17),
                surfaceContainer = Color(0xFF202D26),
                surfaceContainerHigh = Color(0xFF293830),
                surfaceContainerHighest = Color(0xFF33443B),
                outline = Color(0xFF42544A),
                outlineVariant = Color(0xFF27362E),
                error = Color(0xFFF28B82),
                onError = Color(0xFF3C0A06),
                errorContainer = Color(0xFF52201C),
                onErrorContainer = Color(0xFFFCD8D4)
            ),
            extended = KithExtendedColors(
                isDark = true,
                amberBg = Color(0xFF352C17),
                amberInk = Color(0xFFF2D69A),
                sageBg = Color(0xFF1D3A2A),
                sageInk = Color(0xFF96E0B4),
                mistBg = Color(0xFF1C323B),
                mistInk = Color(0xFF9ED5E6),
                freeBg = Color(0xFF173A26),
                freeInk = Color(0xFF80E5A9),
                navBarContainer = Color(0xFF16201B).copy(alpha = 0.90f),
                navBarActiveBg = Color(0xFF7AC79C),
                navBarActiveContent = Color(0xFF082414),
                navBarInactiveContent = Color(0xFFECF2EE).copy(alpha = 0.66f),
                navBarBorder = Color(0xFFFFFFFF).copy(alpha = 0.16f)
            )
        ),
        KithThemePreset(
            id = "espresso_dark",
            name = "Espresso",
            subtitle = "Roasted cocoa & warm cream",
            isDark = true,
            previewCanvas = Color(0xFF171210),
            previewCard = Color(0xFF231B18),
            previewAccent = Color(0xFFE3A17B),
            colorScheme = darkColorScheme(
                primary = Color(0xFFE3A17B),
                onPrimary = Color(0xFF33180A),
                primaryContainer = Color(0xFF4C2B1B),
                onPrimaryContainer = Color(0xFFFCE0D0),
                secondary = Color(0xFF9AC5A8),
                onSecondary = Color(0xFF122C1C),
                secondaryContainer = Color(0xFF243B2C),
                onSecondaryContainer = Color(0xFFD5EEDD),
                tertiary = Color(0xFFE7C282),
                onTertiary = Color(0xFF332309),
                tertiaryContainer = Color(0xFF423117),
                onTertiaryContainer = Color(0xFFFBE5BD),
                background = Color(0xFF171210),
                onBackground = Color(0xFFF5EFEA),
                surface = Color(0xFF1D1614),
                onSurface = Color(0xFFF5EFEA),
                surfaceVariant = Color(0xFF2A211D),
                onSurfaceVariant = Color(0xFFB5A49B),
                surfaceContainerLowest = Color(0xFF231B18),
                surfaceContainerLow = Color(0xFF1C1614),
                surfaceContainer = Color(0xFF2B221E),
                surfaceContainerHigh = Color(0xFF362B26),
                surfaceContainerHighest = Color(0xFF42352F),
                outline = Color(0xFF56463F),
                outlineVariant = Color(0xFF362A25),
                error = Color(0xFFF28B82),
                onError = Color(0xFF3C0A06),
                errorContainer = Color(0xFF52201C),
                onErrorContainer = Color(0xFFFCD8D4)
            ),
            extended = KithExtendedColors(
                isDark = true,
                amberBg = Color(0xFF3D2E18),
                amberInk = Color(0xFFF6D7A1),
                sageBg = Color(0xFF22372A),
                sageInk = Color(0xFF9CD9B2),
                mistBg = Color(0xFF242F3D),
                mistInk = Color(0xFFB1CBEB),
                freeBg = Color(0xFF1B3827),
                freeInk = Color(0xFF83DFAC),
                navBarContainer = Color(0xFF211A17).copy(alpha = 0.90f),
                navBarActiveBg = Color(0xFFE3A17B),
                navBarActiveContent = Color(0xFF261207),
                navBarInactiveContent = Color(0xFFF5EFEA).copy(alpha = 0.66f),
                navBarBorder = Color(0xFFFFFFFF).copy(alpha = 0.16f)
            )
        ),
        KithThemePreset(
            id = "plum_dusk",
            name = "Plum Dusk",
            subtitle = "Velvet dusk & soft rose",
            isDark = true,
            previewCanvas = Color(0xFF161118),
            previewCard = Color(0xFF221A26),
            previewAccent = Color(0xFFDDA0DD),
            colorScheme = darkColorScheme(
                primary = Color(0xFFE09FB5),
                onPrimary = Color(0xFF361221),
                primaryContainer = Color(0xFF4D2333),
                onPrimaryContainer = Color(0xFFFBDCE6),
                secondary = Color(0xFFB8A9E3),
                onSecondary = Color(0xFF221840),
                secondaryContainer = Color(0xFF31284F),
                onSecondaryContainer = Color(0xFFE5DDFC),
                tertiary = Color(0xFF86CBB7),
                onTertiary = Color(0xFF0D2E25),
                tertiaryContainer = Color(0xFF1B3D34),
                onTertiaryContainer = Color(0xFFCCEFE4),
                background = Color(0xFF161118),
                onBackground = Color(0xFFF4EFF6),
                surface = Color(0xFF1C161F),
                onSurface = Color(0xFFF4EFF6),
                surfaceVariant = Color(0xFF29202D),
                onSurfaceVariant = Color(0xFFB3A3BA),
                surfaceContainerLowest = Color(0xFF221A26),
                surfaceContainerLow = Color(0xFF1B151E),
                surfaceContainer = Color(0xFF2A212E),
                surfaceContainerHigh = Color(0xFF352A3A),
                surfaceContainerHighest = Color(0xFF413447),
                outline = Color(0xFF55455C),
                outlineVariant = Color(0xFF352A3A),
                error = Color(0xFFF28B82),
                onError = Color(0xFF3C0A06),
                errorContainer = Color(0xFF52201C),
                onErrorContainer = Color(0xFFFCD8D4)
            ),
            extended = KithExtendedColors(
                isDark = true,
                amberBg = Color(0xFF3A2D1E),
                amberInk = Color(0xFFF5D8B1),
                sageBg = Color(0xFF1C3831),
                sageInk = Color(0xFF93DEC8),
                mistBg = Color(0xFF292845),
                mistInk = Color(0xFFC3C0F5),
                freeBg = Color(0xFF19382C),
                freeInk = Color(0xFF80E2B5),
                navBarContainer = Color(0xFF201824).copy(alpha = 0.90f),
                navBarActiveBg = Color(0xFFE09FB5),
                navBarActiveContent = Color(0xFF2B0E1A),
                navBarInactiveContent = Color(0xFFF4EFF6).copy(alpha = 0.66f),
                navBarBorder = Color(0xFFFFFFFF).copy(alpha = 0.16f)
            )
        )
    )

    val allPresets: List<KithThemePreset> = lightPresets + darkPresets

    fun presetFor(id: String): KithThemePreset =
        allPresets.firstOrNull { it.id == id } ?: lightPresets.first()
}

val LocalKithReducedMotion = staticCompositionLocalOf { false }
val LocalKithHapticsEnabled = staticCompositionLocalOf { true }
val LocalKithExtendedColors = staticCompositionLocalOf { KithThemeCatalog.lightPresets.first().extended }
val LocalKithBottomNavPadding = staticCompositionLocalOf { 0.dp }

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

private val KithBentoShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KithTheme(
    settings: KithUserSettings = KithUserSettings(),
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberIsReducedMotion()
    val preset = remember(settings.themeId) { KithThemeCatalog.presetFor(settings.themeId) }

    val resolvedExtended = remember(preset, settings.navBarStyle) {
        when (settings.navBarStyle) {
            "dark" -> preset.extended.copy(
                navBarContainer = Color(0xFF18181C).copy(alpha = 0.90f),
                navBarActiveBg = Color.White,
                navBarActiveContent = Color(0xFF18181B),
                navBarInactiveContent = Color.White.copy(alpha = 0.70f),
                navBarBorder = Color.White.copy(alpha = 0.16f)
            )
            "light" -> preset.extended.copy(
                navBarContainer = Color(0xFFFFFFFF).copy(alpha = 0.90f),
                navBarActiveBg = Color(0xFF18181B),
                navBarActiveContent = Color.White,
                navBarInactiveContent = Color(0xFF18181B).copy(alpha = 0.62f),
                navBarBorder = Color(0xFF18181B).copy(alpha = 0.10f)
            )
            else -> preset.extended
        }
    }

    val dur = if (reducedMotion) 0 else 260
    val animPrimary by animateColorAsState(preset.colorScheme.primary, tween(dur), label = "t_primary")
    val animBg by animateColorAsState(preset.colorScheme.background, tween(dur), label = "t_bg")
    val animSurface by animateColorAsState(preset.colorScheme.surface, tween(dur), label = "t_surface")
    val animOnBg by animateColorAsState(preset.colorScheme.onBackground, tween(dur), label = "t_on_bg")
    val animOnSurface by animateColorAsState(preset.colorScheme.onSurface, tween(dur), label = "t_on_surface")
    val animContainerLowest by animateColorAsState(preset.colorScheme.surfaceContainerLowest, tween(dur), label = "t_scl")
    val animContainer by animateColorAsState(preset.colorScheme.surfaceContainer, tween(dur), label = "t_sc")

    val animatedScheme = preset.colorScheme.copy(
        primary = animPrimary,
        background = animBg,
        surface = animSurface,
        onBackground = animOnBg,
        onSurface = animOnSurface,
        surfaceContainerLowest = animContainerLowest,
        surfaceContainer = animContainer
    )

    CompositionLocalProvider(
        LocalKithReducedMotion provides reducedMotion,
        LocalKithHapticsEnabled provides settings.hapticsEnabled,
        LocalKithExtendedColors provides resolvedExtended
    ) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = KithTypography,
            shapes = KithBentoShapes,
            content = content
        )
    }
}
