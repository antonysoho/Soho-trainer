package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val NothingDarkColorScheme =
  darkColorScheme(
    primary = NothingChalk,
    onPrimary = NothingBlack,
    primaryContainer = NothingCardElevated,
    onPrimaryContainer = NothingChalk,
    secondary = NothingRed,
    onSecondary = NothingChalk,
    secondaryContainer = NothingRedContainer,
    onSecondaryContainer = NothingChalk,
    tertiary = NothingRedSoft,
    onTertiary = NothingBlack,
    background = NothingBlack,
    surface = NothingBlack,
    surfaceContainerLow = NothingCharcoal,
    surfaceContainer = NothingCharcoal,
    surfaceContainerHigh = NothingCard,
    surfaceContainerHighest = NothingCardElevated,
    onBackground = NothingChalk,
    onSurface = NothingChalk,
    onSurfaceVariant = NothingAsh,
    outline = NothingHairline,
    outlineVariant = NothingHairline,
  )

private val NothingLightColorScheme =
  lightColorScheme(
    primary = NothingInk,
    onPrimary = NothingPaper,
    primaryContainer = NothingPaperElevated,
    onPrimaryContainer = NothingInk,
    secondary = NothingRed,
    onSecondary = NothingPaper,
    secondaryContainer = NothingRed.copy(alpha = 0.14f),
    onSecondaryContainer = NothingRed,
    tertiary = NothingRed,
    onTertiary = NothingPaper,
    background = NothingPaper,
    surface = NothingPaper,
    surfaceContainerLow = NothingPaperCard,
    surfaceContainer = NothingPaperCard,
    surfaceContainerHigh = NothingPaperElevated,
    surfaceContainerHighest = NothingPaperElevated,
    onBackground = NothingInk,
    onSurface = NothingInk,
    onSurfaceVariant = NothingInkMuted,
    outline = NothingInk.copy(alpha = 0.15f),
    outlineVariant = NothingInk.copy(alpha = 0.12f),
  )

@Composable
fun PixelWidgetsTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) NothingDarkColorScheme else NothingLightColorScheme
  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
