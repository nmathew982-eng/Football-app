package com.example.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Single typography and spacing tokens file for Fanzone.
 * Uses genuine static Google Fonts weights capped at Medium (500):
 * - Light (300) for muted captions, hints, and secondary meta
 * - Regular (400) for body copy and descriptions
 * - Medium (500) for match titles, team names, scores, key figures, tabs, labels, and buttons
 */
object FanzoneTokens {
  val HeadingFont = FontFamily(
    Font(R.font.plus_jakarta_sans_light, FontWeight.Light),
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
  )

  val BodyFont = FontFamily(
    Font(R.font.inter_light, FontWeight.Light),
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
  )

  // Spacing scale (8dp grid)
  val SpaceXs = 4.dp
  val SpaceSm = 8.dp
  val SpaceMd = 12.dp
  val SpaceLg = 16.dp
  val SpaceXl = 20.dp
  val Space2xl = 24.dp

  // Component sizing tokens
  val CrestSmall = 24.dp
  val CrestMedium = 32.dp
  val CrestLarge = 44.dp
  val AvatarListSize = 40.dp
  val AvatarCardSize = 72.dp
  val MinTouchTarget = 48.dp
}
