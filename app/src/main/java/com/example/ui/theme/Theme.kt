package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MatchroomLightColors = lightColorScheme(
  primary = PitchBlack,
  onPrimary = PureWhite,
  primaryContainer = SurfacePill,
  onPrimaryContainer = PitchBlack,
  secondary = VioletPrimary,
  onSecondary = PureWhite,
  secondaryContainer = VioletSoft,
  onSecondaryContainer = VioletDeep,
  tertiary = EmeraldPrimary,
  onTertiary = PureWhite,
  tertiaryContainer = EmeraldSoft,
  onTertiaryContainer = EmeraldDeep,
  background = PureWhite,
  onBackground = PitchBlack,
  surface = PureWhite,
  onSurface = PitchBlack,
  surfaceVariant = SurfacePill,
  onSurfaceVariant = TextSecondary,
  outline = CardBorder,
  outlineVariant = SurfaceSubtle,
  error = DangerRed,
  onError = PureWhite,
  errorContainer = DangerSoft,
  onErrorContainer = DangerRed,
)

private val MatchroomDarkColors = darkColorScheme(
  primary = PureWhite,
  onPrimary = PitchBlack,
  primaryContainer = DarkSurfaceHigh,
  onPrimaryContainer = DarkTextPrimary,
  secondary = VioletPrimary,
  onSecondary = PureWhite,
  secondaryContainer = DarkSurfaceHigh,
  onSecondaryContainer = VioletPrimary,
  tertiary = EmeraldPrimary,
  onTertiary = PureWhite,
  tertiaryContainer = DarkSurfaceHigh,
  onTertiaryContainer = EmeraldPrimary,
  background = DarkCanvas,
  onBackground = DarkTextPrimary,
  surface = DarkSurface,
  onSurface = DarkTextPrimary,
  surfaceVariant = DarkSurfaceHigh,
  onSurfaceVariant = DarkTextSecondary,
  outline = DarkBorder,
  outlineVariant = DarkSurfaceHigh,
  error = DangerRed,
  onError = PureWhite,
  errorContainer = DarkSurfaceHigh,
  onErrorContainer = DangerRed,
)

val MatchroomShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun FanzoneTheme(
  darkTheme: Boolean = false, // Default to crisp white editorial canvas from design reference
  content: @Composable () -> Unit,
) {
  val colors = if (darkTheme) MatchroomDarkColors else MatchroomLightColors
  MaterialTheme(
    colorScheme = colors,
    typography = FanzoneTypography,
    shapes = MatchroomShapes,
    content = content,
  )
}

@Composable
fun MatchroomTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit,
) = FanzoneTheme(darkTheme = darkTheme, content = content)
