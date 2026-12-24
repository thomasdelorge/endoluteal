package fr.luteal.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

val Evergreen40 = Color(0xFF235B4E)
val Evergreen80 = Color(0xFF8FD4BE)
val WarmStone98 = Color(0xFFFCFAF5)

// Linen Ground sits a deliberate step below Porcelain Surface. The previous
// value differed from the surface by roughly two percent, so resting cards
// read as flat page rather than as objects. Luteal stays flat by default, so
// this tonal gap is the only thing doing that grouping work in light mode.
val WarmStone95 = Color(0xFFECE6D8)
val WarmStone90 = Color(0xFFE6E1D3)
val WarmStone80 = Color(0xFFB5AFA2)
val WarmInk10 = Color(0xFF171C19)
val WarmInk20 = Color(0xFF252B27)
val WarmInk50 = Color(0xFF646B66)

@Immutable
data class PhaseTone(
    val content: Color,
    val container: Color
)

@Immutable
data class PhaseColors(
    val menstrual: PhaseTone,
    val follicular: PhaseTone,
    val ovulatory: PhaseTone,
    val luteal: PhaseTone
)

val LightPhaseColors = PhaseColors(
    menstrual = PhaseTone(Color(0xFF934545), Color(0xFFF5DEDA)),
    follicular = PhaseTone(Color(0xFF486D55), Color(0xFFDCE9DC)),
    ovulatory = PhaseTone(Color(0xFF775F1D), Color(0xFFF1E7C7)),
    luteal = PhaseTone(Color(0xFF5D587E), Color(0xFFE7E2F1))
)

val DarkPhaseColors = PhaseColors(
    menstrual = PhaseTone(Color(0xFFFFB3AE), Color(0xFF542A2B)),
    follicular = PhaseTone(Color(0xFFA9D2B3), Color(0xFF293F30)),
    ovulatory = PhaseTone(Color(0xFFE1CA7C), Color(0xFF463B1E)),
    luteal = PhaseTone(Color(0xFFC9C1EA), Color(0xFF393650))
)

val LocalPhaseColors = staticCompositionLocalOf { LightPhaseColors }

val LightColorScheme = lightColorScheme(
    primary = Evergreen40,
    onPrimary = Color(0xFFF3FFF9),
    primaryContainer = Color(0xFFC6EBDD),
    onPrimaryContainer = Color(0xFF0B3B31),
    secondary = Color(0xFF50645D),
    onSecondary = Color(0xFFF5FFF9),
    secondaryContainer = Color(0xFFD7E8E0),
    onSecondaryContainer = Color(0xFF263B34),
    tertiary = Color(0xFF755B45),
    onTertiary = Color(0xFFFFF8F3),
    tertiaryContainer = Color(0xFFF0DFD2),
    onTertiaryContainer = Color(0xFF493220),
    background = WarmStone95,
    onBackground = WarmInk20,
    surface = WarmStone98,
    onSurface = WarmInk20,
    surfaceVariant = WarmStone90,
    onSurfaceVariant = Color(0xFF555D58),
    outline = Color(0xFF747B76),
    outlineVariant = WarmStone80,
    error = Color(0xFF9D3D40),
    onError = Color(0xFFFFF8F7),
    errorContainer = Color(0xFFFADAD9),
    onErrorContainer = Color(0xFF5C171A),
    scrim = Color(0xFF101512)
)

val DarkColorScheme = darkColorScheme(
    primary = Evergreen80,
    onPrimary = Color(0xFF09382E),
    primaryContainer = Color(0xFF174A3E),
    onPrimaryContainer = Color(0xFFB5F1DC),
    secondary = Color(0xFFB7CCC3),
    onSecondary = Color(0xFF22352E),
    secondaryContainer = Color(0xFF394D45),
    onSecondaryContainer = Color(0xFFD3E9DF),
    tertiary = Color(0xFFE0BFA5),
    onTertiary = Color(0xFF422D1D),
    // Desaturated toward warm grey. The previous clay container read as an
    // orange alert next to the evergreen surfaces around it, which is the
    // wrong signal for a mood observation and for an estimate.
    tertiaryContainer = Color(0xFF4F423A),
    onTertiaryContainer = Color(0xFFF0E0D2),
    background = Color(0xFF121714),
    onBackground = Color(0xFFE4EAE5),
    surface = Color(0xFF181E1B),
    onSurface = Color(0xFFE4EAE5),
    surfaceVariant = Color(0xFF252D29),
    onSurfaceVariant = Color(0xFFC2C9C4),
    outline = Color(0xFF8B938D),
    outlineVariant = Color(0xFF5A635E),
    error = Color(0xFFFFB3B2),
    onError = Color(0xFF5F1218),
    errorContainer = Color(0xFF7D292D),
    onErrorContainer = Color(0xFFFFDAD8),
    scrim = Color(0xFF0B0F0D)
)

private data class PaletteTones(
    val primary: Color,
    val onPrimary: Color,
    val container: Color,
    val onContainer: Color,
    val background: Color,
    val surface: Color
)

fun colorSchemeFor(palette: String, dark: Boolean): ColorScheme = baseSchemeFor(palette, dark).withContainers()

/** Menus, dialogs and switches use these roles: left unset, they fall back to Material's lavender. */
private fun ColorScheme.withContainers(): ColorScheme = copy(
    surfaceTint = primary,
    surfaceBright = surface,
    surfaceDim = background,
    surfaceContainerLowest = surface,
    surfaceContainerLow = surface,
    surfaceContainer = lerp(surface, surfaceVariant, 0.3f),
    surfaceContainerHigh = lerp(surface, surfaceVariant, 0.5f),
    surfaceContainerHighest = surfaceVariant
)

private fun baseSchemeFor(palette: String, dark: Boolean): ColorScheme {
    when (palette) {
        "SOLARIZED" -> return if (dark) SolarizedDark else SolarizedLight
        "CATPPUCCIN" -> return if (dark) CatppuccinMocha else CatppuccinLatte
        "DRACULA" -> return DraculaScheme
    }
    val base = if (dark) DarkColorScheme else LightColorScheme
    val tones = paletteTones(palette, dark) ?: return base
    return base.copy(
        primary = tones.primary,
        onPrimary = tones.onPrimary,
        primaryContainer = tones.container,
        onPrimaryContainer = tones.onContainer,
        background = tones.background,
        surface = tones.surface
    )
}

private fun paletteTones(palette: String, dark: Boolean): PaletteTones? = when (palette) {
    "BLUE" -> if (dark) {
        PaletteTones(
            primary = Color(0xFF9ECAFF),
            onPrimary = Color(0xFF082844),
            container = Color(0xFF1A3E62),
            onContainer = Color(0xFFD3E4F8),
            background = Color(0xFF101418),
            surface = Color(0xFF161C22)
        )
    } else {
        PaletteTones(
            primary = Color(0xFF1F4E79),
            onPrimary = Color(0xFFF4F8FF),
            container = Color(0xFFD3E4F8),
            onContainer = Color(0xFF0C2C4A),
            background = Color(0xFFE8EEF2),
            surface = Color(0xFFF7F9FB)
        )
    }
    "PLUM" -> if (dark) {
        PaletteTones(
            primary = Color(0xFFE0B4E8),
            onPrimary = Color(0xFF3A1848),
            container = Color(0xFF4A2C58),
            onContainer = Color(0xFFF3DDF6),
            background = Color(0xFF161218),
            surface = Color(0xFF1C1820)
        )
    } else {
        PaletteTones(
            primary = Color(0xFF5C3D6E),
            onPrimary = Color(0xFFFBF6FF),
            container = Color(0xFFE6D6F0),
            onContainer = Color(0xFF2E1840),
            background = Color(0xFFF0EAF3),
            surface = Color(0xFFFBF8FC)
        )
    }
    "SAND" -> if (dark) {
        PaletteTones(
            primary = Color(0xFFE6C48A),
            onPrimary = Color(0xFF3A280E),
            container = Color(0xFF5A4324),
            onContainer = Color(0xFFF6E6C8),
            background = Color(0xFF161410),
            surface = Color(0xFF1E1A16)
        )
    } else {
        PaletteTones(
            primary = Color(0xFF6B4F2A),
            onPrimary = Color(0xFFFFF8F0),
            container = Color(0xFFF0E0C8),
            onContainer = Color(0xFF3A280E),
            background = Color(0xFFF3EDE2),
            surface = Color(0xFFFBF7F1)
        )
    }
    else -> null
}

private val SolarizedLight = lightColorScheme(
    primary = Color(0xFF268BD2),
    onPrimary = Color(0xFFFDF6E3),
    primaryContainer = Color(0xFFEEE8D5),
    onPrimaryContainer = Color(0xFF073642),
    secondary = Color(0xFF2AA198),
    onSecondary = Color(0xFFFDF6E3),
    background = Color(0xFFFDF6E3),
    onBackground = Color(0xFF657B83),
    surface = Color(0xFFEEE8D5),
    onSurface = Color(0xFF586E75),
    surfaceVariant = Color(0xFFEEE8D5),
    onSurfaceVariant = Color(0xFF657B83),
    error = Color(0xFFDC322F),
    onError = Color(0xFFFDF6E3)
)

private val SolarizedDark = darkColorScheme(
    primary = Color(0xFF268BD2),
    onPrimary = Color(0xFF002B36),
    primaryContainer = Color(0xFF073642),
    onPrimaryContainer = Color(0xFF93A1A1),
    secondary = Color(0xFF2AA198),
    onSecondary = Color(0xFF002B36),
    background = Color(0xFF002B36),
    onBackground = Color(0xFF839496),
    surface = Color(0xFF073642),
    onSurface = Color(0xFF93A1A1),
    surfaceVariant = Color(0xFF073642),
    onSurfaceVariant = Color(0xFF839496),
    error = Color(0xFFDC322F),
    onError = Color(0xFF002B36)
)

private val CatppuccinLatte = lightColorScheme(
    primary = Color(0xFF1E66F5),
    onPrimary = Color(0xFFEFF1F5),
    primaryContainer = Color(0xFFDCE0E8),
    onPrimaryContainer = Color(0xFF4C4F69),
    secondary = Color(0xFF40A02B),
    onSecondary = Color(0xFFEFF1F5),
    background = Color(0xFFEFF1F5),
    onBackground = Color(0xFF4C4F69),
    surface = Color(0xFFE6E9EF),
    onSurface = Color(0xFF4C4F69),
    surfaceVariant = Color(0xFFCCD0DA),
    onSurfaceVariant = Color(0xFF6C6F85),
    error = Color(0xFFD20F69),
    onError = Color(0xFFEFF1F5)
)

private val CatppuccinMocha = darkColorScheme(
    primary = Color(0xFF89B4FA),
    onPrimary = Color(0xFF11111B),
    primaryContainer = Color(0xFF313244),
    onPrimaryContainer = Color(0xFFCDD6F4),
    secondary = Color(0xFFA6E3A1),
    onSecondary = Color(0xFF11111B),
    background = Color(0xFF1E1E2E),
    onBackground = Color(0xFFCDD6F4),
    surface = Color(0xFF181825),
    onSurface = Color(0xFFCDD6F4),
    surfaceVariant = Color(0xFF313244),
    onSurfaceVariant = Color(0xFFBAC2DE),
    error = Color(0xFFF38BA8),
    onError = Color(0xFF11111B)
)

private val DraculaScheme = darkColorScheme(
    primary = Color(0xFFBD93F9),
    onPrimary = Color(0xFF282A36),
    primaryContainer = Color(0xFF44475A),
    onPrimaryContainer = Color(0xFFF8F8F2),
    secondary = Color(0xFF8BE9FD),
    onSecondary = Color(0xFF282A36),
    background = Color(0xFF282A36),
    onBackground = Color(0xFFF8F8F2),
    surface = Color(0xFF21222C),
    onSurface = Color(0xFFF8F8F2),
    surfaceVariant = Color(0xFF44475A),
    onSurfaceVariant = Color(0xFFF8F8F2),
    error = Color(0xFFFF5555),
    onError = Color(0xFF282A36)
)
