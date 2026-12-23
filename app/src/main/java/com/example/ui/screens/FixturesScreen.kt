package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Fixture
import com.example.data.ScreeningEvent
import com.example.data.Team
import com.example.ui.components.CircleIconButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FixtureRowCard
import com.example.ui.theme.*

@Composable
fun FixturesScreen(
  fixtures: List<Fixture>,
  teams: List<Team>,
  events: List<ScreeningEvent>,
  onBack: () -> Unit,
  onRsvpEvent: (ScreeningEvent) -> Unit,
  onRateFixtureEvent: (ScreeningEvent) -> Unit,
) {
  BackHandler(onBack = onBack)

  var selectedCompetition by remember { mutableStateOf("All") }
  val competitions = remember(fixtures) {
    listOf("All") + fixtures.map { it.competition }.distinct()
  }

  val filteredFixtures = remember(fixtures, selectedCompetition) {
    if (selectedCompetition == "All") fixtures
    else fixtures.filter { it.competition == selectedCompetition }
  }

  val grouped = remember(filteredFixtures) {
    filteredFixtures.groupBy { it.dateGroup.ifBlank { "Upcoming" } }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(PureWhite),
    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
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
          testTag = "fixtures_back_button",
          onClick = onBack,
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Fixtures",
            style = MaterialTheme.typography.headlineMedium,
            color = PitchBlack,
          )
          Text(
            text = "Upcoming & recent matches by date",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
        }
      }
    }

    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        competitions.forEach { comp ->
          val active = selectedCompetition == comp
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (active) PitchBlack else SurfacePill,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(22.dp))
              .clickable { selectedCompetition = comp }
              .testTag("fixture_filter_$comp"),
          ) {
            Text(
              text = comp,
              color = if (active) PureWhite else PitchBlack,
              style = MaterialTheme.typography.labelLarge,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
          }
        }
      }
    }

    if (grouped.isEmpty()) {
      item {
        EmptyStateCard(
          icon = Icons.Outlined.SportsSoccer,
          title = "No fixtures found",
          subtitle = "Switch competitions to see more scheduled matchdays.",
        )
      }
    } else {
      grouped.forEach { (dateLabel, dateFixtures) ->
        item(key = "header_$dateLabel") {
          Text(
            text = dateLabel,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
            color = TextSecondary,
            modifier = Modifier.padding(top = 6.dp),
          )
        }
        items(dateFixtures, key = { it.id }) { fixture ->
          val linkedEvent = events.firstOrNull { it.id == fixture.linkedEventId } ?: events.firstOrNull()
          FixtureRowCard(
            fixture = fixture,
            teams = teams,
            onRsvp = {
              if (fixture.isFinished && linkedEvent != null) {
                onRateFixtureEvent(linkedEvent)
              } else if (linkedEvent != null) {
                onRsvpEvent(linkedEvent)
              }
            },
            onRate = if (linkedEvent != null) {
              { onRateFixtureEvent(linkedEvent) }
            } else null,
            onClick = {
              if (fixture.isFinished && linkedEvent != null) {
                onRateFixtureEvent(linkedEvent)
              } else if (linkedEvent != null) {
                onRsvpEvent(linkedEvent)
              }
            },
          )
        }
      }
    }
  }
}
