package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = PixelSageDark,
    onPrimary = PixelOnSageDark,
    primaryContainer = PixelSageContainerDark,
    onPrimaryContainer = PixelOnSageContainerDark,
    secondary = PixelSkyDark,
    onSecondary = PixelOnSkyDark,
    secondaryContainer = PixelSkyContainerDark,
    onSecondaryContainer = PixelOnSkyContainerDark,
    tertiary = PixelCoralDark,
    onTertiary = PixelOnCoralDark,
    tertiaryContainer = PixelCoralContainerDark,
    onTertiaryContainer = PixelOnCoralContainerDark,
    background = PixelSurfaceDark,
    surface = PixelSurfaceDark,
    surfaceContainerLow = PixelSurfaceContainerDark,
    surfaceContainer = PixelSurfaceContainerDark,
    surfaceContainerHigh = PixelSurfaceContainerHighDark,
    onBackground = PixelOnSurfaceDark,
    onSurface = PixelOnSurfaceDark,
    onSurfaceVariant = PixelOnSurfaceVariantDark,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = PixelSageLight,
    onPrimary = PixelOnSageLight,
    primaryContainer = PixelSageContainerLight,
    onPrimaryContainer = PixelOnSageContainerLight,
    secondary = PixelSkyLight,
    onSecondary = PixelOnSkyLight,
    secondaryContainer = PixelSkyContainerLight,
    onSecondaryContainer = PixelOnSkyContainerLight,
    tertiary = PixelCoralLight,
    onTertiary = PixelOnCoralLight,
    tertiaryContainer = PixelCoralContainerLight,
    onTertiaryContainer = PixelOnCoralContainerLight,
    background = PixelSurfaceLight,
    surface = PixelSurfaceLight,
    surfaceVariant = PixelSurfaceVariantLight,
    onBackground = PixelOnSurfaceLight,
    onSurface = PixelOnSurfaceLight,
    onSurfaceVariant = PixelOnSurfaceVariantLight,
  )

@Composable
fun PixelWidgetsTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }
      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
