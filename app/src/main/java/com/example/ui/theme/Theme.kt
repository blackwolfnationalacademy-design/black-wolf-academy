package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.LocalWolfBranding
import com.example.core.WolfBrandingContext
import com.example.core.WolfDynamicPalette
import com.example.core.computeDynamicPalette
import com.example.model.AcademySettings

private fun buildColorScheme(palette: WolfDynamicPalette) =
  if (palette.isLightTheme) {
    lightColorScheme(
      primary = palette.accent,
      onPrimary = palette.onAccent,
      primaryContainer = palette.accentContainer,
      onPrimaryContainer = palette.primaryText,
      secondary = palette.cardElevated,
      onSecondary = palette.primaryText,
      secondaryContainer = palette.cardSurface,
      onSecondaryContainer = palette.secondaryText,
      tertiary = palette.accentBright,
      onTertiary = palette.onAccent,
      background = palette.mainBg,
      onBackground = palette.primaryText,
      surface = palette.secondarySurface,
      onSurface = palette.primaryText,
      surfaceVariant = palette.cardSurface,
      onSurfaceVariant = palette.secondaryText,
      outline = palette.border,
      outlineVariant = palette.accentMuted,
      error = Color(0xFFB3261E),
      onError = Color.White,
      errorContainer = Color(0xFFFDE7E9),
      onErrorContainer = Color(0xFF7A1510),
    )
  } else {
    darkColorScheme(
      primary = palette.accent,
      onPrimary = palette.onAccent,
      primaryContainer = palette.accentContainer,
      onPrimaryContainer = palette.accentBright,
      secondary = palette.cardElevated,
      onSecondary = palette.primaryText,
      secondaryContainer = palette.cardSurface,
      onSecondaryContainer = palette.secondaryText,
      tertiary = palette.accentBright,
      onTertiary = palette.onAccent,
      background = palette.mainBg,
      onBackground = palette.primaryText,
      surface = palette.secondarySurface,
      onSurface = palette.primaryText,
      surfaceVariant = palette.cardSurface,
      onSurfaceVariant = palette.secondaryText,
      outline = palette.border,
      outlineVariant = palette.accentMuted,
      error = WolfCrimson,
      onError = palette.primaryText,
      errorContainer = WolfCrimsonBg,
      onErrorContainer = WolfCrimson,
    )
  }

private val BlackWolfShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun BlackWolfTheme(
  brandingSettings: AcademySettings = AcademySettings(),
  content: @Composable () -> Unit,
) {
  val palette = remember(brandingSettings) { computeDynamicPalette(brandingSettings) }
  val colorScheme = remember(palette) { buildColorScheme(palette) }
  val brandingContext = remember(brandingSettings, palette) { WolfBrandingContext(brandingSettings, palette) }

  CompositionLocalProvider(LocalWolfBranding provides brandingContext) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AcademyTypography,
      shapes = BlackWolfShapes,
      content = content,
    )
  }
}
