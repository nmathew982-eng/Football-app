package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun PlayerRatingsScreen(
  role: UserRole,
  events: List<ScreeningEvent>,
  activeEvent: ScreeningEvent?,
  players: List<Player>,
  teams: List<Team>,
  localRatings: Map<String, Int>,
  onBack: () -> Unit,
  onSelectEvent: (String) -> Unit,
  onRatePlayer: (eventId: String, playerId: String, score: Int) -> Unit,
  onAddPlayer: () -> Unit,
) {
  BackHandler(onBack = onBack)

  // Merge optional local ratings override when running with live Firestore players
  val enrichedPlayers = remember(players, localRatings) {
    players.map { p ->
      val override = localRatings[p.id]
      if (override != null && p.myRating == 0) {
        p.copy(ratingSum = p.ratingSum + override, ratingCount = p.ratingCount + 1, myRating = override)
      } else p
    }.sortedByDescending { it.averageRating }
  }

  val motmPlayer = remember(enrichedPlayers) {
    enrichedPlayers.maxByOrNull { it.averageRating }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(PureWhite),
    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Header
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .statusBarsPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        CircleIconButton(
          icon = Icons.AutoMirrored.Outlined.ArrowBack,
          contentDescription = "Back",
          testTag = "ratings_back_button",
          onClick = onBack,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Player ratings",
            style = MaterialTheme.typography.headlineMedium,
            color = PitchBlack,
          )
          Text(
            text = activeEvent?.matchTitle ?: "Rate every player from 1 to 10",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (role == UserRole.ORGANISER && activeEvent != null) {
          CircleIconButton(
            icon = Icons.Outlined.PersonAddAlt,
            contentDescription = "Add player",
            testTag = "ratings_add_player_button",
            onClick = onAddPlayer,
          )
        }
      }
    }

    // Match selector pills
    if (events.isNotEmpty()) {
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          events.forEach { ev ->
            val selected = ev.id == activeEvent?.id
            Surface(
              shape = RoundedCornerShape(22.dp),
              color = if (selected) PitchBlack else SurfacePill,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(22.dp))
                .clickable { onSelectEvent(ev.id) },
            ) {
              Text(
                text = ev.matchTitle,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) PureWhite else PitchBlack,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              )
            }
          }
        }
      }
    }

    // Man of the Match Spotlight Card (uses 72.dp PlayerAvatar)
    if (motmPlayer != null) {
      item {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("motm_spotlight_card"),
          shape = RoundedCornerShape(24.dp),
          color = CreamHighlight,
          border = BorderStroke(1.5.dp, CreamBorder),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            PlayerAvatar(
              player = motmPlayer,
              teams = teams,
              size = FanzoneTokens.AvatarCardSize,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              StatusPill(
                text = "Man of the match",
                backgroundColor = PitchBlack,
                contentColor = PureWhite,
              )
              Text(
                text = motmPlayer.name,
                style = MaterialTheme.typography.titleLarge,
                color = PitchBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${motmPlayer.position} · #${motmPlayer.shirtNumber} · ${motmPlayer.team}",
                style = MaterialTheme.typography.bodySmall,
                color = PitchCharcoal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = if (motmPlayer.ratingCount > 0) "%.1f".format(motmPlayer.averageRating) else "—",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Medium),
                color = PitchBlack,
              )
              Text(
                text = "${motmPlayer.ratingCount} votes",
                style = MaterialTheme.typography.labelSmall,
                color = AmberAccent,
              )
            }
          }
        }
      }
    }

    if (enrichedPlayers.isEmpty()) {
      item {
        EmptyStateCard(
          icon = Icons.Outlined.Groups,
          title = "No squad ratings yet",
          subtitle = "Add players from the screening match to start crowd ratings.",
          actionLabel = if (role == UserRole.ORGANISER) "Add player" else null,
          onAction = if (role == UserRole.ORGANISER) onAddPlayer else null,
        )
      }
    } else {
      items(enrichedPlayers, key = { it.id }) { player ->
        val isMotm = motmPlayer?.id == player.id && player.ratingCount > 0
        PlayerRatingRow(
          player = player,
          teams = teams,
          isMotm = isMotm,
          onRate = { newScore ->
            activeEvent?.let { ev -> onRatePlayer(ev.id, player.id, newScore) }
          },
        )
      }
    }
  }
}

@Composable
private fun PlayerRatingRow(
  player: Player,
  teams: List<Team>,
  isMotm: Boolean,
  onRate: (Int) -> Unit,
) {
  val initialScore = if (player.myRating > 0) player.myRating else {
    player.averageRating.roundToInt().coerceIn(1, 10)
  }
  var draftScore by remember(player.id, player.myRating) { mutableIntStateOf(initialScore) }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("player_rating_row_${player.id}"),
    shape = RoundedCornerShape(20.dp),
    color = PureWhite,
    border = BorderStroke(if (isMotm) 1.5.dp else 1.dp, if (isMotm) PitchBlack else CardBorder),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        PlayerAvatar(
          player = player,
          teams = teams,
          size = FanzoneTokens.AvatarListSize,
        )
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = player.name,
              style = MaterialTheme.typography.titleSmall,
              color = PitchBlack,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (isMotm) {
              StatusPill("MOTM", CreamHighlight, AmberAccent)
            }
          }
          Text(
            text = "${player.position} · #${player.shirtNumber} · ${player.team}",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        // Crowd average badge on the right
        Column(horizontalAlignment = Alignment.End) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isMotm) PitchBlack else SurfacePill,
          ) {
            Text(
              text = if (player.ratingCount > 0) "%.1f".format(player.averageRating) else "—",
              style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
              ),
              color = if (isMotm) PureWhite else PitchBlack,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
          Text(
            text = "avg (${player.ratingCount})",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
          )
        }
      }

      // Interactive 1 to 10 rating slider + stepper
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        CircleIconButton(
          icon = Icons.Outlined.Remove,
          contentDescription = "Decrease ${player.name} rating",
          testTag = "rate_dec_${player.id}",
          onClick = {
            val next = (draftScore - 1).coerceAtLeast(1)
            draftScore = next
            onRate(next)
          },
        )
        Slider(
          value = draftScore.toFloat(),
          onValueChange = { draftScore = it.roundToInt().coerceIn(1, 10) },
          onValueChangeFinished = { onRate(draftScore) },
          valueRange = 1f..10f,
          steps = 8,
          colors = SliderDefaults.colors(
            thumbColor = PitchBlack,
            activeTrackColor = if (draftScore >= 8) EmeraldPrimary else VioletPrimary,
            inactiveTrackColor = SurfacePill,
          ),
          modifier = Modifier.weight(1f),
        )
        CircleIconButton(
          icon = Icons.Outlined.Add,
          contentDescription = "Increase ${player.name} rating",
          testTag = "rate_inc_${player.id}",
          onClick = {
            val next = (draftScore + 1).coerceAtMost(10)
            draftScore = next
            onRate(next)
          },
        )
        Text(
          text = "$draftScore/10",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
          color = PitchBlack,
          modifier = Modifier.widthIn(min = 38.dp),
        )
      }
    }
  }
}
