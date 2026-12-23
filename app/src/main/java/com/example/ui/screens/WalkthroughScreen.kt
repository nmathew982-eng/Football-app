package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Player
import com.example.data.Team
import com.example.data.UserRole
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch

private data class WalkthroughPage(
  val badge: String,
  val title: String,
  val body: String,
)

@Composable
fun WalkthroughScreen(
  role: UserRole,
  teams: List<Team>,
  onFinish: () -> Unit,
  onBackToOnboarding: () -> Unit,
) {
  val scope = rememberCoroutineScope()
  val haptics = LocalHapticFeedback.current
  val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })

  BackHandler {
    if (pagerState.currentPage > 0) {
      scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
    } else {
      onBackToOnboarding()
    }
  }

  val pages = when (role) {
    UserRole.FAN -> listOf(
      WalkthroughPage(
        badge = "Fixtures & RSVPs",
        title = "Pick your matchday night",
        body = "Browse upcoming screenings with real club crests, live seat counts, and instant multi-guest RSVP.",
      ),
      WalkthroughPage(
        badge = "QR Passes",
        title = "One pass for your whole crew",
        body = "Show your QR code at the venue door—friends can arrive and check in separately without losing their spot.",
      ),
      WalkthroughPage(
        badge = "Post-match Ratings",
        title = "Rate the XI & crown MOTM",
        body = "Score every player from 1 to 10 after full time, predict match scores, and track your club streak.",
      ),
    )
    UserRole.ORGANISER -> listOf(
      WalkthroughPage(
        badge = "Screening Setup",
        title = "Host & share in under 2 minutes",
        body = "Publish screenings with venue, doors time, capacity, and minimum headcount—then share straight to WhatsApp.",
      ),
      WalkthroughPage(
        badge = "Door & Payments",
        title = "Zero screenshots at the door",
        body = "Track UPI payments, scan multi-seat QR passes offline, register walk-ins, and block duplicate entries.",
      ),
      WalkthroughPage(
        badge = "Club Engagement",
        title = "Keep regulars coming back",
        body = "Run score predictions, open player ratings and Man of the Match voting, moderate photos, and export CSVs.",
      ),
    )
    UserRole.VOLUNTEER -> listOf(
      WalkthroughPage(
        badge = "Assigned Night",
        title = "Clear headcounts at a glance",
        body = "See seats reserved, confirmed guests, and live door progress before kickoff begins.",
      ),
      WalkthroughPage(
        badge = "Fast Door Desk",
        title = "Scan passes even offline",
        body = "Check guests in one by one from the cached attendee list. Duplicate scans are flagged immediately.",
      ),
      WalkthroughPage(
        badge = "Walk-in Entry",
        title = "Log door cash or UPI cleanly",
        body = "Add last-minute walk-ins with instant payment recording so the organiser totals stay accurate.",
      ),
    )
    UserRole.VENUE -> listOf(
      WalkthroughPage(
        badge = "Club Discovery",
        title = "Fill screens on big matchnights",
        body = "Showcase your projector, sound, and seating capacity to supporter clubs planning verified nights.",
      ),
      WalkthroughPage(
        badge = "Booking Requests",
        title = "Accept with reliable headcounts",
        body = "Review expected seats, match dates, and AV notes from clubs before accepting or declining requests.",
      ),
      WalkthroughPage(
        badge = "Post-match Quality",
        title = "Build ratings with regulars",
        body = "Earn high scores across screen, sound, and crowd atmosphere to attract repeat weekend bookings.",
      ),
    )
  }

  Surface(modifier = Modifier.fillMaxSize(), color = PureWhite) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 22.dp, vertical = 16.dp),
    ) {
      // Top bar: Role pill + Skip
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(shape = RoundedCornerShape(20.dp), color = SurfacePill) {
          Text(
            text = "${role.label} · ${pagerState.currentPage + 1} of 3",
            style = MaterialTheme.typography.labelMedium,
            color = PitchCharcoal,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
          )
        }
        TextButton(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onFinish()
          },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("walkthrough_skip_button"),
        ) {
          Text(
            text = "Skip",
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary,
          )
        }
      }

      // Main 3-step pager
      HorizontalPager(
        state = pagerState,
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
      ) { pageIndex ->
        val page = pages[pageIndex]
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          when (pageIndex) {
            0 -> WalkthroughFixturesPreview(teams = teams)
            1 -> WalkthroughPassPreview()
            else -> WalkthroughRatingsPreview(teams = teams)
          }

          Spacer(Modifier.height(32.dp))

          StatusPill(
            text = page.badge,
            backgroundColor = VioletSoft,
            contentColor = VioletDeep,
          )
          Spacer(Modifier.height(14.dp))
          Text(
            text = page.title,
            style = MaterialTheme.typography.displaySmall.copy(
              fontWeight = FontWeight.Medium,
              fontSize = 26.sp,
              lineHeight = 32.sp,
            ),
            color = PitchBlack,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(10.dp))
          Text(
            text = page.body,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal),
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
          )
        }
      }

      // Indicator dots
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        repeat(3) { index ->
          val active = pagerState.currentPage == index
          val width by animateDpAsState(
            targetValue = if (active) 24.dp else 8.dp,
            animationSpec = spring(stiffness = 400f),
            label = "dot_w",
          )
          val color by animateColorAsState(
            targetValue = if (active) PitchBlack else CardBorder,
            label = "dot_c",
          )
          Box(
            modifier = Modifier
              .padding(horizontal = 4.dp)
              .height(8.dp)
              .width(width)
              .background(color, CircleShape),
          )
        }
      }

      // Footer navigation buttons
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CircleIconButton(
          icon = Icons.AutoMirrored.Outlined.ArrowBack,
          contentDescription = "Previous step",
          testTag = "walkthrough_prev_button",
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (pagerState.currentPage > 0) {
              scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
            } else {
              onBackToOnboarding()
            }
          },
        )
        Button(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            if (pagerState.currentPage < 2) {
              scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
            } else {
              onFinish()
            }
          },
          shape = RoundedCornerShape(28.dp),
          colors = ButtonDefaults.buttonColors(containerColor = PitchBlack, contentColor = PureWhite),
          modifier = Modifier
            .weight(1f)
            .height(54.dp)
            .testTag("walkthrough_next_button"),
        ) {
          Text(
            text = if (pagerState.currentPage < 2) "Next" else "Enter Fanzone",
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
          )
          Spacer(Modifier.width(8.dp))
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun WalkthroughFixturesPreview(teams: List<Team>) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp),
    shape = RoundedCornerShape(24.dp),
    color = PureWhite,
    border = BorderStroke(1.dp, CardBorder),
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Bandra Gooners · Premier League", style = MaterialTheme.typography.labelMedium, color = VioletDeep)
        StatusPill("Confirmed", EmeraldSoft, EmeraldDeep)
      }
      HorizontalDivider(color = CardBorder)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
          TeamCrest("arsenal", teams, size = 44.dp, fallbackName = "Arsenal")
          Text("Arsenal", style = MaterialTheme.typography.titleSmall, color = PitchBlack)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text("19:30", style = MaterialTheme.typography.headlineMedium, color = PitchBlack)
          Text("Sun, 27 Dec", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
          TeamCrest("spurs", teams, size = 44.dp, fallbackName = "Spurs")
          Text("Spurs", style = MaterialTheme.typography.titleSmall, color = PitchBlack)
        }
      }
      HorizontalDivider(color = CardBorder)
      Box(modifier = Modifier.padding(16.dp)) {
        FillMeter(seatsTaken = 42, minHeadcount = 30, capacity = 60, barColor = EmeraldPrimary)
      }
    }
  }
}

@Composable
private fun WalkthroughPassPreview() {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp),
    shape = RoundedCornerShape(24.dp),
    color = PureWhite,
    border = BorderStroke(1.dp, CardBorder),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("Matchday pass", style = MaterialTheme.typography.titleMedium, color = PitchBlack)
          Text("FZ-DRB101 · 3 seats", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        StatusPill("Offline ready", AzureSoft, AzureDeep)
      }
      QrPassCanvas(passCode = "FZ-DRB101", size = 128.dp)
      Text(
        text = "1 of 3 guests checked in",
        style = MaterialTheme.typography.labelMedium,
        color = PitchCharcoal,
      )
    }
  }
}

@Composable
private fun WalkthroughRatingsPreview(teams: List<Team>) {
  val samplePlayer = Player(
    id = "preview_saka",
    name = "Bukayo Saka",
    shirtNumber = 7,
    position = "RW",
    team = "Arsenal",
    teamId = "arsenal",
    photoUrl = "",
    accentHex = "#EF0107",
    ratingSum = 184.8,
    ratingCount = 21,
  )
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp),
    shape = RoundedCornerShape(24.dp),
    color = CreamHighlight,
    border = BorderStroke(1.dp, CreamBorder),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        PlayerAvatar(player = samplePlayer, teams = teams, size = FanzoneTokens.AvatarCardSize)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          StatusPill("Man of the match", PitchBlack, PureWhite)
          Text(samplePlayer.name, style = MaterialTheme.typography.titleLarge, color = PitchBlack)
          Text("RW · #7 · Arsenal", style = MaterialTheme.typography.bodySmall, color = PitchCharcoal)
        }
        Column(horizontalAlignment = Alignment.End) {
          Text("8.8", style = MaterialTheme.typography.displaySmall, color = PitchBlack)
          Text("21 votes", style = MaterialTheme.typography.labelSmall, color = AmberAccent)
        }
      }
      HorizontalDivider(color = CreamBorder)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Rate players 1 to 10 after full time", style = MaterialTheme.typography.bodySmall, color = PitchCharcoal)
        StatusPill("Live avg", PureWhite, PitchBlack)
      }
    }
  }
}
