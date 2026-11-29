package com.ugocalc.app.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.ugocalc.app.data.local.prefs.AppTheme

val NunitoFamily = FontFamily.SansSerif
val EditorialSerifFamily = FontFamily.Serif

val LocalUseEditorialSerif = staticCompositionLocalOf { false }

/**
 * Restituisce lo stile tipografico display pulito stile Apple Health (sans-serif bold con
 * tracking compatto), rispettando eventuali preferenze di accessibilità.
 */
@Composable
@ReadOnlyComposable
fun editorialDisplayTextStyle(
    base: TextStyle = MaterialTheme.typography.headlineMedium,
): TextStyle = if (LocalUseEditorialSerif.current) {
    base.copy(fontFamily = EditorialSerifFamily)
} else {
    base.copy(fontWeight = FontWeight.Bold)
}

/**
 * Famiglie di carattere configurabili in Accessibilità.
 */
enum class AppFontFamily(val label: String) {
    DEFAULT("Predefinito"),
    SANS_SERIF("Sans serif"),
    SERIF("Serif"),
    MONOSPACE("Monospace"),
    CURSIVE("Corsivo");

    val fontFamily: FontFamily? get() = when (this) {
        DEFAULT -> NunitoFamily
        SANS_SERIF -> FontFamily.SansSerif
        SERIF -> FontFamily.Serif
        MONOSPACE -> FontFamily.Monospace
        CURSIVE -> FontFamily.Cursive
    }

    /** Su alcuni dispositivi Monospace risulta simile a Sans serif: un peso marcato lo rende riconoscibile. */
    val fontWeight: FontWeight? get() = if (this == MONOSPACE) FontWeight.Bold else null
}

// Token storici mantenuti per compatibilità con i call-site esistenti
val UgoGreen = Color(0xFF248A3D)
val UgoRed = Color(0xFFFF3B30)
val UgoGrey = Color(0xFF8E8E93)

// Palette Apple Health di base (Casa & Ristorante)
val WarmCream = Color(0xFFF2F2F7)
val WarmWhite = Color(0xFFFFFFFF)
val WarmSand = Color(0xFFE5E5EA)
val WarmTerracotta = Color(0xFFFF9500)
val WarmAmber = Color(0xFFFF9F0A)

val DarkCharcoal = Color(0xFF000000)
val DarkSurface = Color(0xFF1C1C1E)
val DarkSurfaceVariant = Color(0xFF2C2C2E)
val DarkSecondaryVibrant = Color(0xFFFF9F0A)

val RistoranteGold = Color(0xFFFF9500)
val RistoranteWine = Color(0xFFFF2D55)
val RistoranteCream = Color(0xFFF5F2F4)

// Spacing tokens
val SpaceXS = 4.dp
val SpaceS = 8.dp
val SpaceM = 16.dp
val SpaceL = 24.dp
val SpaceXL = 32.dp

private val LightColors = lightColorScheme(
    primary = Color(0xFF007AFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE5F1FF),
    onPrimaryContainer = Color(0xFF003A7A),
    secondary = Color(0xFFFF9500),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFF3E0),
    onSecondaryContainer = Color(0xFF663800),
    tertiary = Color(0xFFFF2D55),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFE5EA),
    onTertiaryContainer = Color(0xFF7A0019),
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1C1E),
    surfaceVariant = Color(0xFFE5E5EA),
    onSurfaceVariant = Color(0xFF636366),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF2F2F7),
    surfaceContainerHigh = Color(0xFFE5E5EA),
    surfaceContainerHighest = Color(0xFFD1D1D6),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE5E5EA),
    surfaceTint = Color(0xFF007AFF),
    outline = Color(0xFF8E8E93),
    outlineVariant = Color(0xFFD1D1D6),
    error = Color(0xFFFF3B30),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE5E4),
    onErrorContainer = Color(0xFF7F1D1D),
    inverseSurface = Color(0xFF1C1C1E),
    inverseOnSurface = Color(0xFFF2F2F7),
    inversePrimary = Color(0xFF0A84FF),
    scrim = Color(0xFF000000),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF0A84FF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF0B2E59),
    onPrimaryContainer = Color(0xFFCCE4FF),
    secondary = Color(0xFFFF9F0A),
    onSecondary = Color(0xFF3A2000),
    secondaryContainer = Color(0xFF472D00),
    onSecondaryContainer = Color(0xFFFFE5B4),
    tertiary = Color(0xFFFF375F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF5A0B1E),
    onTertiaryContainer = Color(0xFFFFD6DF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFF98989F),
    surfaceContainerLowest = Color(0xFF1C1C1E),
    surfaceContainerLow = Color(0xFF1C1C1E),
    surfaceContainer = Color(0xFF2C2C2E),
    surfaceContainerHigh = Color(0xFF3A3A3C),
    surfaceContainerHighest = Color(0xFF48484A),
    surfaceBright = Color(0xFF3A3A3C),
    surfaceDim = Color(0xFF000000),
    surfaceTint = Color(0xFF0A84FF),
    outline = Color(0xFF636366),
    outlineVariant = Color(0xFF38383A),
    error = Color(0xFFFF453A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF5C1512),
    onErrorContainer = Color(0xFFFFD4D1),
    inverseSurface = Color(0xFFF2F2F7),
    inverseOnSurface = Color(0xFF1C1C1E),
    inversePrimary = Color(0xFF007AFF),
    scrim = Color(0xFF000000),
)

private val RistoranteLightColors = lightColorScheme(
    primary = Color(0xFFE0245E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE4EC),
    onPrimaryContainer = Color(0xFF6B0B2A),
    secondary = Color(0xFFFF9500),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFF3E0),
    onSecondaryContainer = Color(0xFF663800),
    tertiary = Color(0xFF5856D6),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEEEEFC),
    onTertiaryContainer = Color(0xFF24226E),
    background = Color(0xFFF5F2F4),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1C1E),
    surfaceVariant = Color(0xFFEAE5E8),
    onSurfaceVariant = Color(0xFF636366),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF5F2F4),
    surfaceContainerHigh = Color(0xFFEAE5E8),
    surfaceContainerHighest = Color(0xFFDAD3D7),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFEAE5E8),
    surfaceTint = Color(0xFFE0245E),
    outline = Color(0xFF8E8E93),
    outlineVariant = Color(0xFFD8D0D5),
    error = Color(0xFFFF3B30),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE5E4),
    onErrorContainer = Color(0xFF7F1D1D),
    inverseSurface = Color(0xFF1C1C1E),
    inverseOnSurface = Color(0xFFF5F2F4),
    inversePrimary = Color(0xFFFF375F),
    scrim = Color(0xFF000000),
)

private val RistoranteDarkColors = darkColorScheme(
    primary = Color(0xFFFF375F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF5E0F24),
    onPrimaryContainer = Color(0xFFFFD6E0),
    secondary = Color(0xFFFF9F0A),
    onSecondary = Color(0xFF3A2000),
    secondaryContainer = Color(0xFF472D00),
    onSecondaryContainer = Color(0xFFFFE5B4),
    tertiary = Color(0xFF5E5CE6),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF25245C),
    onTertiaryContainer = Color(0xFFE0DFFF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFF98989F),
    surfaceContainerLowest = Color(0xFF1C1C1E),
    surfaceContainerLow = Color(0xFF1C1C1E),
    surfaceContainer = Color(0xFF2C2C2E),
    surfaceContainerHigh = Color(0xFF3A3A3C),
    surfaceContainerHighest = Color(0xFF48484A),
    surfaceBright = Color(0xFF3A3A3C),
    surfaceDim = Color(0xFF000000),
    surfaceTint = Color(0xFFFF375F),
    outline = Color(0xFF636366),
    outlineVariant = Color(0xFF38383A),
    error = Color(0xFFFF453A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF5C1512),
    onErrorContainer = Color(0xFFFFD4D1),
    inverseSurface = Color(0xFFF5F2F4),
    inverseOnSurface = Color(0xFF1C1C1E),
    inversePrimary = Color(0xFFE0245E),
    scrim = Color(0xFF000000),
)

@Immutable
data class UgoSemanticPalette(
    val cho: Color,
    val onCho: Color,
    val choContainer: Color,
    val onChoContainer: Color,
    val fat: Color,
    val onFat: Color,
    val fatContainer: Color,
    val onFatContainer: Color,
    val protein: Color,
    val onProtein: Color,
    val proteinContainer: Color,
    val onProteinContainer: Color,
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
)

private val DefaultLightSemanticColors = UgoSemanticPalette(
    cho = Color(0xFF248A3D),
    onCho = Color(0xFFFFFFFF),
    choContainer = Color(0xFFE6F7EB),
    onChoContainer = Color(0xFF0E4D1F),
    fat = Color(0xFFD97700),
    onFat = Color(0xFFFFFFFF),
    fatContainer = Color(0xFFFFF3E0),
    onFatContainer = Color(0xFF663800),
    protein = Color(0xFF007AFF),
    onProtein = Color(0xFFFFFFFF),
    proteinContainer = Color(0xFFE5F1FF),
    onProteinContainer = Color(0xFF003A7A),
    success = Color(0xFF248A3D),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFE6F7EB),
    onSuccessContainer = Color(0xFF0E4D1F),
    warning = Color(0xFFD97700),
    onWarning = Color(0xFFFFFFFF),
    warningContainer = Color(0xFFFFF3E0),
    onWarningContainer = Color(0xFF663800),
)

private val DefaultDarkSemanticColors = UgoSemanticPalette(
    cho = Color(0xFF30D158),
    onCho = Color(0xFF003914),
    choContainer = Color(0xFF0D3319),
    onChoContainer = Color(0xFFA7F3BC),
    fat = Color(0xFFFF9F0A),
    onFat = Color(0xFF3A2000),
    fatContainer = Color(0xFF3D2400),
    onFatContainer = Color(0xFFFFE5B4),
    protein = Color(0xFF0A84FF),
    onProtein = Color(0xFFFFFFFF),
    proteinContainer = Color(0xFF0A294B),
    onProteinContainer = Color(0xFFCCE4FF),
    success = Color(0xFF30D158),
    onSuccess = Color(0xFF003914),
    successContainer = Color(0xFF0D3319),
    onSuccessContainer = Color(0xFFA7F3BC),
    warning = Color(0xFFFF9F0A),
    onWarning = Color(0xFF3A2000),
    warningContainer = Color(0xFF3D2400),
    onWarningContainer = Color(0xFFFFE5B4),
)

val LocalUgoSemanticColors = staticCompositionLocalOf { DefaultLightSemanticColors }

/**
 * Palette semantica dedicata ai macronutrienti e agli stati di feedback (stile Apple Health).
 */
object UgoSemanticColors {
    val current: UgoSemanticPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalUgoSemanticColors.current

    val cho: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.cho
    val onCho: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.onCho
    val choContainer: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.choContainer
    val onChoContainer: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.onChoContainer

    val fat: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.fat
    val onFat: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.onFat
    val fatContainer: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.fatContainer
    val onFatContainer: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.onFatContainer

    val protein: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.protein
    val onProtein: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.onProtein
    val proteinContainer: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.proteinContainer
    val onProteinContainer: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.onProteinContainer

    val success: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.success
    val onSuccess: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.onSuccess
    val successContainer: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.successContainer
    val onSuccessContainer: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.onSuccessContainer

    val warning: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.warning
    val onWarning: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.onWarning
    val warningContainer: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.warningContainer
    val onWarningContainer: Color @Composable @ReadOnlyComposable get() = LocalUgoSemanticColors.current.onWarningContainer
}

val UgoTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 40.sp,
        lineHeight = 46.sp,
        letterSpacing = (-0.8).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.6).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.25).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleSmall = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.1).sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.15.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = NunitoFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp,
    ),
)

val UgoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

/** Colori del tema *senza* personalizzazione, per seminare i cursori e per il reset. */
fun defaultThemeColors(useDark: Boolean, isRistorante: Boolean = false): ColorScheme = when {
    isRistorante && useDark -> RistoranteDarkColors
    isRistorante -> RistoranteLightColors
    useDark -> DarkColors
    else -> LightColors
}

/** Testo/icona leggibile sopra [color]. */
private fun contrastingOn(color: Color): Color =
    if (color.luminance() > 0.45f) Color(0xFF18181B) else Color(0xFFFAF9F6)

private fun containerColors(base: Color, useDark: Boolean): Pair<Color, Color> {
    val container = if (useDark) lerp(base, Color(0xFF090B0C), 0.55f) else lerp(base, Color.White, 0.72f)
    val onContainer = if (container.luminance() > 0.45f) {
        lerp(base, Color(0xFF050505), 0.65f)
    } else {
        lerp(base, Color.White, 0.82f)
    }
    return container to onContainer
}

/**
 * Applica personalizzazione colori ricalcolando tutti i ruoli derivati inclusi
 * surfaceContainerLowest..Highest, surfaceVariant, onSurfaceVariant e outlineVariant,
 * così da non far mai trapelare toni M3 predefiniti (lilla/viola).
 */
private fun ColorScheme.withCustomColors(
    useDark: Boolean,
    primaryColor: Color?,
    secondaryColor: Color?,
    tertiaryColor: Color?,
    backgroundColor: Color?,
    errorColor: Color?,
): ColorScheme {
    val primary = primaryColor ?: this.primary
    val onPrimary = if (primaryColor != null) contrastingOn(primary) else this.onPrimary
    val (primaryContainer, onPrimaryContainer) = if (primaryColor != null) {
        containerColors(primary, useDark)
    } else {
        this.primaryContainer to this.onPrimaryContainer
    }

    val secondary = secondaryColor ?: this.secondary
    val onSecondary = if (secondaryColor != null) contrastingOn(secondary) else this.onSecondary
    val (secondaryContainer, onSecondaryContainer) = if (secondaryColor != null) {
        containerColors(secondary, useDark)
    } else {
        this.secondaryContainer to this.onSecondaryContainer
    }

    val tertiary = tertiaryColor ?: this.tertiary
    val onTertiary = if (tertiaryColor != null) contrastingOn(tertiary) else this.onTertiary
    val (tertiaryContainer, onTertiaryContainer) = if (tertiaryColor != null) {
        containerColors(tertiary, useDark)
    } else {
        this.tertiaryContainer to this.onTertiaryContainer
    }

    val error = errorColor ?: this.error
    val onError = if (errorColor != null) contrastingOn(error) else this.onError
    val (errorContainer, onErrorContainer) = if (errorColor != null) {
        containerColors(error, useDark)
    } else {
        this.errorContainer to this.onErrorContainer
    }

    val background = backgroundColor ?: this.background
    val surface = backgroundColor ?: this.surface
    val bgIsDark = if (backgroundColor != null) background.luminance() < 0.45f else useDark

    val onBg = if (backgroundColor != null) contrastingOn(background) else this.onBackground
    val onSurf = if (backgroundColor != null) contrastingOn(surface) else this.onSurface

    val surfaceContainerLowest = if (backgroundColor != null) {
        if (bgIsDark) lerp(background, Color.Black, 0.35f) else lerp(background, Color.White, 0.72f)
    } else {
        this.surfaceContainerLowest
    }
    val surfaceContainerLow = if (backgroundColor != null) {
        if (bgIsDark) lerp(background, Color.White, 0.04f) else lerp(background, Color.Black, 0.03f)
    } else {
        this.surfaceContainerLow
    }
    val surfaceContainer = if (backgroundColor != null) {
        if (bgIsDark) lerp(background, Color.White, 0.08f) else lerp(background, Color.Black, 0.06f)
    } else {
        this.surfaceContainer
    }
    val surfaceContainerHigh = if (backgroundColor != null) {
        if (bgIsDark) lerp(background, Color.White, 0.12f) else lerp(background, Color.Black, 0.10f)
    } else {
        this.surfaceContainerHigh
    }
    val surfaceContainerHighest = if (backgroundColor != null) {
        if (bgIsDark) lerp(background, Color.White, 0.17f) else lerp(background, Color.Black, 0.14f)
    } else {
        this.surfaceContainerHighest
    }
    val surfaceVariant = if (backgroundColor != null) surfaceContainer else this.surfaceVariant
    val onSurfaceVariant = if (backgroundColor != null) lerp(onBg, background, 0.32f) else this.onSurfaceVariant
    val outline = if (backgroundColor != null) lerp(onBg, background, 0.52f) else this.outline
    val outlineVariant = if (backgroundColor != null) lerp(background, onBg, 0.18f) else this.outlineVariant
    val surfaceBright = if (backgroundColor != null) {
        if (bgIsDark) surfaceContainerHighest else surfaceContainerLowest
    } else {
        this.surfaceBright
    }
    val surfaceDim = if (backgroundColor != null) {
        if (bgIsDark) surfaceContainerLowest else surfaceContainerHigh
    } else {
        this.surfaceDim
    }
    val inversePrimary = if (primaryColor != null) {
        if (useDark) lerp(primary, Color.Black, 0.25f) else lerp(primary, Color.White, 0.35f)
    } else {
        this.inversePrimary
    }

    return copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
        background = background,
        onBackground = onBg,
        surface = surface,
        onSurface = onSurf,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        surfaceBright = surfaceBright,
        surfaceDim = surfaceDim,
        surfaceTint = primary,
        outline = outline,
        outlineVariant = outlineVariant,
        inversePrimary = inversePrimary,
    )
}

private fun buildSemanticPalette(
    colors: ColorScheme,
    useDark: Boolean,
    isRistorante: Boolean,
): UgoSemanticPalette {
    // Mantiene la triade Apple Health sempre distinta (CHO verde, Proteine blu, Grassi arancio)
    // sia in modalità Casa che in modalità Ristorante.
    return if (useDark) DefaultDarkSemanticColors else DefaultLightSemanticColors
}

@Composable
fun UgoCalcTheme(
    appTheme: AppTheme = AppTheme.SYSTEM,
    isRistorante: Boolean = false,
    textScale: Float = 1.0f,
    primaryColor: Color? = null,
    secondaryColor: Color? = null,
    tertiaryColor: Color? = null,
    backgroundColor: Color? = null,
    errorColor: Color? = null,
    fontFamily: FontFamily? = null,
    fontWeight: FontWeight? = null,
    fontColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val useDark = when (appTheme) {
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
        AppTheme.SYSTEM -> isSystemInDarkTheme()
    }

    val targetColors = remember(
        useDark,
        isRistorante,
        primaryColor,
        secondaryColor,
        tertiaryColor,
        backgroundColor,
        errorColor,
    ) {
        defaultThemeColors(useDark, isRistorante).withCustomColors(
            useDark = useDark,
            primaryColor = primaryColor,
            secondaryColor = secondaryColor,
            tertiaryColor = tertiaryColor,
            backgroundColor = backgroundColor,
            errorColor = errorColor,
        )
    }

    // Transizione cromatica fluida (es. cambio Casa ↔ Ristorante o Chiaro ↔ Scuro)
    val themeAnimSpec = tween<Color>(durationMillis = 280)
    val animatedPrimary by animateColorAsState(targetColors.primary, themeAnimSpec, label = "theme_primary")
    val animatedOnPrimary by animateColorAsState(targetColors.onPrimary, themeAnimSpec, label = "theme_on_primary")
    val animatedPrimaryContainer by animateColorAsState(targetColors.primaryContainer, themeAnimSpec, label = "theme_primary_container")
    val animatedOnPrimaryContainer by animateColorAsState(targetColors.onPrimaryContainer, themeAnimSpec, label = "theme_on_primary_container")
    val animatedSecondary by animateColorAsState(targetColors.secondary, themeAnimSpec, label = "theme_secondary")
    val animatedBackground by animateColorAsState(targetColors.background, themeAnimSpec, label = "theme_bg")
    val animatedSurface by animateColorAsState(targetColors.surface, themeAnimSpec, label = "theme_surface")
    val animatedSurfaceLow by animateColorAsState(targetColors.surfaceContainerLow, themeAnimSpec, label = "theme_surface_low")
    val animatedSurfaceContainer by animateColorAsState(targetColors.surfaceContainer, themeAnimSpec, label = "theme_surface_container")
    val animatedSurfaceHigh by animateColorAsState(targetColors.surfaceContainerHigh, themeAnimSpec, label = "theme_surface_high")
    val animatedOutlineVariant by animateColorAsState(targetColors.outlineVariant, themeAnimSpec, label = "theme_outline_variant")

    val colors = targetColors.copy(
        primary = animatedPrimary,
        onPrimary = animatedOnPrimary,
        primaryContainer = animatedPrimaryContainer,
        onPrimaryContainer = animatedOnPrimaryContainer,
        secondary = animatedSecondary,
        background = animatedBackground,
        surface = animatedSurface,
        surfaceContainerLow = animatedSurfaceLow,
        surfaceContainer = animatedSurfaceContainer,
        surfaceContainerHigh = animatedSurfaceHigh,
        outlineVariant = animatedOutlineVariant,
    )

    val semanticColors = remember(colors, useDark, isRistorante) {
        buildSemanticPalette(colors, useDark, isRistorante)
    }

    val scaledTypography = remember(textScale, fontFamily, fontWeight, fontColor) {
        fun scaled(unit: TextUnit): TextUnit =
            if (unit.isSpecified) (unit.value * textScale).sp else unit

        fun style(base: TextStyle): TextStyle = base.copy(
            fontSize = scaled(base.fontSize),
            lineHeight = scaled(base.lineHeight),
            fontFamily = fontFamily ?: base.fontFamily,
            fontWeight = fontWeight ?: base.fontWeight,
            color = fontColor ?: base.color,
        )

        UgoTypography.copy(
            displayLarge = style(UgoTypography.displayLarge),
            displayMedium = style(UgoTypography.displayMedium),
            displaySmall = style(UgoTypography.displaySmall),
            headlineLarge = style(UgoTypography.headlineLarge),
            headlineMedium = style(UgoTypography.headlineMedium),
            headlineSmall = style(UgoTypography.headlineSmall),
            titleLarge = style(UgoTypography.titleLarge),
            titleMedium = style(UgoTypography.titleMedium),
            titleSmall = style(UgoTypography.titleSmall),
            bodyLarge = style(UgoTypography.bodyLarge),
            bodyMedium = style(UgoTypography.bodyMedium),
            bodySmall = style(UgoTypography.bodySmall),
            labelLarge = style(UgoTypography.labelLarge),
            labelMedium = style(UgoTypography.labelMedium),
            labelSmall = style(UgoTypography.labelSmall),
        )
    }

    val useEditorialSerif = fontFamily == FontFamily.Serif
    CompositionLocalProvider(
        LocalUgoSemanticColors provides semanticColors,
        LocalUseEditorialSerif provides useEditorialSerif,
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = scaledTypography,
            shapes = UgoShapes,
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
                contentColor = fontColor ?: contentColorFor(MaterialTheme.colorScheme.background),
            ) {
                content()
            }
        }
    }
}
