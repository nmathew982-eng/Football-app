package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.data.FanzoneMediaConfig
import com.example.data.Fixture
import com.example.data.Player
import com.example.data.Team
import com.example.ui.theme.*

/**
 * Resolve a [Team] by id, falling back to case-insensitive name match so existing
 * Firestore events without explicit team IDs still display matching crests.
 */
fun resolveTeam(
  teamId: String,
  teams: List<Team>,
  fallbackName: String = "",
): Team? {
  if (teamId.isNotBlank()) {
    teams.firstOrNull { it.id == teamId }?.let { return it }
  }
  val needle = fallbackName.trim()
  if (needle.isNotEmpty()) {
    teams.firstOrNull {
      it.name.equals(needle, ignoreCase = true) ||
        it.shortName.equals(needle, ignoreCase = true) ||
        it.name.contains(needle, ignoreCase = true) ||
        needle.contains(it.name, ignoreCase = true)
    }?.let { return it }
  }
  return null
}

private fun initialsFrom(text: String, maxChars: Int = 3): String {
  val clean = text.trim()
  if (clean.isEmpty()) return "FC"
  val words = clean.split(" ", "-", "_").filter { it.isNotBlank() }
  return if (words.size >= 2) {
    words.take(maxChars).joinToString("") { it.first().uppercaseChar().toString() }
  } else {
    clean.take(maxChars).uppercase()
  }
}

/**
 * Reusable team crest badge. Loads official crest image from [FanzoneMediaConfig]
 * using the team's `crestUrl` field and gracefully falls back to a crisp circular
 * monogram in the team's primary colour if missing or failed to load.
 */
@Composable
fun TeamCrest(
  teamId: String,
  teams: List<Team>,
  size: Dp = FanzoneTokens.CrestMedium,
  modifier: Modifier = Modifier,
  fallbackName: String = "",
) {
  val team = resolveTeam(teamId, teams, fallbackName)
  val bgColor = parseHexColor(team?.primaryColorHex ?: "#111111", fallback = PitchBlack)
  val label = team?.shortName?.takeIf { it.isNotBlank() }
    ?: initialsFrom(team?.name ?: fallbackName, maxChars = if (size >= 36.dp) 3 else 2)
  val resolvedUrl = FanzoneMediaConfig.resolveCrestUrl(team)
  val contentDesc = "${team?.name ?: fallbackName.ifBlank { "Club" }} crest"

  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .border(1.dp, PureWhite, CircleShape)
      .background(bgColor),
    contentAlignment = Alignment.Center,
  ) {
    if (resolvedUrl != null) {
      SubcomposeAsyncImage(
        model = resolvedUrl,
        contentDescription = contentDesc,
        modifier = Modifier
          .fillMaxSize()
          .background(PureWhite)
          .padding((size.value * 0.08f).dp),
        contentScale = ContentScale.Fit,
        loading = { MonogramCrestContent(label, bgColor, size) },
        error = { MonogramCrestContent(label, bgColor, size) },
      )
    } else {
      MonogramCrestContent(label, bgColor, size)
    }
  }
}

@Composable
private fun MonogramCrestContent(
  label: String,
  bgColor: Color,
  size: Dp,
) {
  val fontSize = (size.value * if (label.length >= 3) 0.29f else 0.35f).coerceIn(8f, 17f).sp
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(bgColor),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label.take(3),
      color = PureWhite,
      fontSize = fontSize,
      fontWeight = FontWeight.Medium,
      fontFamily = FanzoneTokens.HeadingFont,
      maxLines = 1,
      letterSpacing = (-0.2).sp,
    )
  }
}

/**
 * Reusable circular player face avatar with thin team-coloured ring.
 * Loads from `player.photoUrl` via [FanzoneMediaConfig] and gracefully falls back
 * to player initials on a team-coloured circle.
 * Sizes: 40.dp in lists, 72.dp on player / MOTM spotlight cards.
 */
@Composable
fun PlayerAvatar(
  player: Player,
  teams: List<Team>,
  size: Dp = FanzoneTokens.AvatarListSize,
  modifier: Modifier = Modifier,
) {
  val team = resolveTeam(player.teamId, teams, player.team)
  val ringColor = parseHexColor(team?.primaryColorHex ?: player.accentHex, fallback = VioletPrimary)
  val initials = initialsFrom(player.name, maxChars = 2)
  val resolvedUrl = FanzoneMediaConfig.resolvePlayerPhotoUrl(player)
  val ringWidth = if (size >= 64.dp) 2.5.dp else 1.5.dp

  Box(
    modifier = modifier
      .size(size)
      .border(ringWidth, ringColor, CircleShape)
      .padding(ringWidth + 1.dp)
      .clip(CircleShape)
      .background(ringColor.copy(alpha = 0.14f)),
    contentAlignment = Alignment.Center,
  ) {
    if (resolvedUrl != null) {
      SubcomposeAsyncImage(
        model = resolvedUrl,
        contentDescription = "${player.name} portrait",
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
        loading = { AvatarInitialsFallback(initials, ringColor, size) },
        error = { AvatarInitialsFallback(initials, ringColor, size) },
      )
    } else {
      AvatarInitialsFallback(initials, ringColor, size)
    }
  }
}

@Composable
private fun AvatarInitialsFallback(
  initials: String,
  teamColor: Color,
  size: Dp,
) {
  val fontSize = (size.value * 0.34f).coerceIn(11f, 24f).sp
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(teamColor),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = initials,
      color = PureWhite,
      fontSize = fontSize,
      fontWeight = FontWeight.Medium,
      fontFamily = FanzoneTokens.HeadingFont,
      maxLines = 1,
    )
  }
}

/**
 * Structured 4-section fixture card with subtle dividers:
 * 1. Header: competition + date, status badge on the right
 * 2. Main: both team crests, team names, centered kickoff / score
 * 3. Secondary: venue hint
 * 4. Footer: one primary action button + overflow menu for secondary actions
 */
@Composable
fun FixtureRowCard(
  fixture: Fixture,
  teams: List<Team>,
  onRsvp: () -> Unit,
  onClick: () -> Unit,
  onRate: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val homeTeam = resolveTeam(fixture.homeTeamId, teams)
  val awayTeam = resolveTeam(fixture.awayTeamId, teams)
  val homeName = homeTeam?.name ?: fixture.homeTeamId
  val awayName = awayTeam?.name ?: fixture.awayTeamId
  var menuOpen by remember { mutableStateOf(false) }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .clickable(onClick = onClick)
      .testTag("fixture_row_${fixture.id}"),
    shape = RoundedCornerShape(22.dp),
    color = PureWhite,
    border = BorderStroke(1.dp, CardBorder),
  ) {
    Column {
      // Section 1: Header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = fixture.competition,
          style = MaterialTheme.typography.labelMedium,
          color = VioletDeep,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        StatusPill(
          text = if (fixture.isFinished) "Full time" else "Upcoming",
          backgroundColor = if (fixture.isFinished) SurfacePill else AzureSoft,
          contentColor = if (fixture.isFinished) TextSecondary else AzureDeep,
        )
      }

      HorizontalDivider(color = CardBorder)

      // Section 2: Main area (crests + names + kickoff / score)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Column(
          modifier = Modifier.weight(1f),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          TeamCrest(teamId = fixture.homeTeamId, teams = teams, size = 38.dp, fallbackName = homeName)
          Text(
            text = homeTeam?.shortName ?: homeName,
            style = MaterialTheme.typography.titleSmall,
            color = PitchBlack,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = if (fixture.isFinished && fixture.homeScore != null && fixture.awayScore != null) {
              "${fixture.homeScore} – ${fixture.awayScore}"
            } else {
              fixture.kickoffLabel.substringBefore(" ")
            },
            style = MaterialTheme.typography.titleLarge,
            color = PitchBlack,
          )
          Text(
            text = if (fixture.isFinished) "FT" else fixture.dateGroup,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
        }

        Column(
          modifier = Modifier.weight(1f),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          TeamCrest(teamId = fixture.awayTeamId, teams = teams, size = 38.dp, fallbackName = awayName)
          Text(
            text = awayTeam?.shortName ?: awayName,
            style = MaterialTheme.typography.titleSmall,
            color = PitchBlack,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      HorizontalDivider(color = CardBorder)

      // Section 3: Secondary venue metadata
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.LocationOn,
          contentDescription = null,
          tint = TextSecondary,
          modifier = Modifier.size(15.dp),
        )
        Text(
          text = fixture.venueHint.ifBlank { "Venue to be announced" },
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      HorizontalDivider(color = CardBorder)

      // Section 4: Footer (one primary action + overflow menu)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = onRsvp,
          colors = ButtonDefaults.buttonColors(
            containerColor = if (fixture.isFinished) SurfacePill else PitchBlack,
            contentColor = if (fixture.isFinished) PitchBlack else PureWhite,
          ),
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("fixture_rsvp_${fixture.id}"),
        ) {
          Text(
            text = if (fixture.isFinished) "Rate players" else "RSVP for screening",
            style = MaterialTheme.typography.labelLarge,
          )
        }
        Spacer(Modifier.width(6.dp))
        Box {
          IconButton(onClick = { menuOpen = true }) {
            Icon(
              imageVector = Icons.Outlined.MoreVert,
              contentDescription = "More fixture options",
              tint = PitchBlack,
            )
          }
          DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            containerColor = PureWhite,
          ) {
            DropdownMenuItem(
              text = { Text("Open screening details", style = MaterialTheme.typography.bodyMedium) },
              onClick = {
                menuOpen = false
                onClick()
              },
            )
            if (onRate != null) {
              DropdownMenuItem(
                text = { Text("Player ratings", style = MaterialTheme.typography.bodyMedium) },
                onClick = {
                  menuOpen = false
                  onRate()
                },
              )
            }
          }
        }
      }
    }
  }
}
