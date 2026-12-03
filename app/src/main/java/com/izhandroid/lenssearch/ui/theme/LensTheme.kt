package com.izhandroid.lenssearch.ui.theme

import android.content.Context
import androidx.annotation.AttrRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import com.google.android.material.color.MaterialColors
import com.google.android.material.R as M
import androidx.appcompat.R as A

/**
 * Material 3 Expressive for the Compose screens. Colors are read from the activity's View
 * theme, which DynamicColors has already themed (wallpaper colors on Android 12+, the
 * blue/red/yellow fallback elsewhere). That keeps Compose, the capture overlay and the
 * ?attr-colored illustrations on exactly the same palette.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LensTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val configuration = LocalConfiguration.current
    val colors = remember(context, dark, configuration) { themeColors(context, dark) }
    MaterialExpressiveTheme(
        colorScheme = colors,
        motionScheme = MotionScheme.expressive(),
        typography = flexTypography(FlexFonts.text, FlexFonts.display),
        content = content,
    )
}

private fun themeColors(context: Context, dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    fun c(@AttrRes attr: Int, fallback: Color) = Color(MaterialColors.getColor(context, attr, fallback.toArgb()))
    return base.copy(
        primary = c(A.attr.colorPrimary, base.primary),
        onPrimary = c(M.attr.colorOnPrimary, base.onPrimary),
        primaryContainer = c(M.attr.colorPrimaryContainer, base.primaryContainer),
        onPrimaryContainer = c(M.attr.colorOnPrimaryContainer, base.onPrimaryContainer),
        inversePrimary = c(M.attr.colorPrimaryInverse, base.inversePrimary),
        secondary = c(M.attr.colorSecondary, base.secondary),
        onSecondary = c(M.attr.colorOnSecondary, base.onSecondary),
        secondaryContainer = c(M.attr.colorSecondaryContainer, base.secondaryContainer),
        onSecondaryContainer = c(M.attr.colorOnSecondaryContainer, base.onSecondaryContainer),
        tertiary = c(M.attr.colorTertiary, base.tertiary),
        onTertiary = c(M.attr.colorOnTertiary, base.onTertiary),
        tertiaryContainer = c(M.attr.colorTertiaryContainer, base.tertiaryContainer),
        onTertiaryContainer = c(M.attr.colorOnTertiaryContainer, base.onTertiaryContainer),
        background = c(android.R.attr.colorBackground, base.background),
        onBackground = c(M.attr.colorOnBackground, base.onBackground),
        surface = c(M.attr.colorSurface, base.surface),
        onSurface = c(M.attr.colorOnSurface, base.onSurface),
        surfaceVariant = c(M.attr.colorSurfaceVariant, base.surfaceVariant),
        onSurfaceVariant = c(M.attr.colorOnSurfaceVariant, base.onSurfaceVariant),
        inverseSurface = c(M.attr.colorSurfaceInverse, base.inverseSurface),
        inverseOnSurface = c(M.attr.colorOnSurfaceInverse, base.inverseOnSurface),
        error = c(A.attr.colorError, base.error),
        onError = c(M.attr.colorOnError, base.onError),
        errorContainer = c(M.attr.colorErrorContainer, base.errorContainer),
        onErrorContainer = c(M.attr.colorOnErrorContainer, base.onErrorContainer),
        outline = c(M.attr.colorOutline, base.outline),
        outlineVariant = c(M.attr.colorOutlineVariant, base.outlineVariant),
        surfaceBright = c(M.attr.colorSurfaceBright, base.surfaceBright),
        surfaceDim = c(M.attr.colorSurfaceDim, base.surfaceDim),
        surfaceContainerLowest = c(M.attr.colorSurfaceContainerLowest, base.surfaceContainerLowest),
        surfaceContainerLow = c(M.attr.colorSurfaceContainerLow, base.surfaceContainerLow),
        surfaceContainer = c(M.attr.colorSurfaceContainer, base.surfaceContainer),
        surfaceContainerHigh = c(M.attr.colorSurfaceContainerHigh, base.surfaceContainerHigh),
        surfaceContainerHighest = c(M.attr.colorSurfaceContainerHighest, base.surfaceContainerHighest),
    )
}

/** Material's type scale in Roboto Flex: display sizes use the display optical size. */
private fun flexTypography(text: FontFamily?, display: FontFamily?): Typography {
    val base = Typography()
    if (text == null || display == null) return base
    fun TextStyle.t() = copy(fontFamily = text)
    fun TextStyle.d() = copy(fontFamily = display)
    return base.copy(
        displayLarge = base.displayLarge.d(), displayMedium = base.displayMedium.d(), displaySmall = base.displaySmall.d(),
        headlineLarge = base.headlineLarge.d(), headlineMedium = base.headlineMedium.d(), headlineSmall = base.headlineSmall.d(),
        titleLarge = base.titleLarge.t(), titleMedium = base.titleMedium.t(), titleSmall = base.titleSmall.t(),
        bodyLarge = base.bodyLarge.t(), bodyMedium = base.bodyMedium.t(), bodySmall = base.bodySmall.t(),
        labelLarge = base.labelLarge.t(), labelMedium = base.labelMedium.t(), labelSmall = base.labelSmall.t(),
        displayLargeEmphasized = base.displayLargeEmphasized.d(),
        displayMediumEmphasized = base.displayMediumEmphasized.d(),
        displaySmallEmphasized = base.displaySmallEmphasized.d(),
        headlineLargeEmphasized = base.headlineLargeEmphasized.d(),
        headlineMediumEmphasized = base.headlineMediumEmphasized.d(),
        headlineSmallEmphasized = base.headlineSmallEmphasized.d(),
        titleLargeEmphasized = base.titleLargeEmphasized.t(),
        titleMediumEmphasized = base.titleMediumEmphasized.t(),
        titleSmallEmphasized = base.titleSmallEmphasized.t(),
        bodyLargeEmphasized = base.bodyLargeEmphasized.t(),
        bodyMediumEmphasized = base.bodyMediumEmphasized.t(),
        bodySmallEmphasized = base.bodySmallEmphasized.t(),
        labelLargeEmphasized = base.labelLargeEmphasized.t(),
        labelMediumEmphasized = base.labelMediumEmphasized.t(),
        labelSmallEmphasized = base.labelSmallEmphasized.t(),
    )
}
