package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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

@Composable
fun HomeScreen(
  profile: UserProfile?,
  role: UserRole,
  events: List<ScreeningEvent>,
  fixtures: List<Fixture>,
  teams: List<Team>,
  activeEvent: ScreeningEvent?,
  rsvps: List<Rsvp>,
  unreadNotifications: Int,
  hideAmounts: Boolean,
  onToggleHideAmounts: () -> Unit,
  onOpenRoleSheet: () -> Unit,
  onOpenNotifications: () -> Unit,
  onQuickCreate: () -> Unit,
  onQuickRsvp: (ScreeningEvent) -> Unit,
  onOpenCheckIn: () -> Unit,
  onOpenHub: () -> Unit,
  onOpenDiscover: () -> Unit,
  onOpenFixtures: () -> Unit,
  onOpenRatings: () -> Unit,
  onShareEvent: (ScreeningEvent) -> Unit,
  onSelectEvent: (String) -> Unit,
) {
  val totalCollected = events.sumOf { it.totalCollected }
  val totalSeats = events.sumOf { it.seatsTaken }
  val totalCheckedIn = events.sumOf { it.totalCheckedIn }
  val pendingUpi = rsvps.count { it.paymentStatus == PaymentStatus.PENDING.name }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(PureWhite),
    contentPadding = PaddingValues(
      start = 20.dp,
      end = 20.dp,
      top = 12.dp,
      bottom = 120.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    // 1. Clean Top Header matching reference image
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .statusBarsPadding(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CircleIconButton(
          icon = Icons.Outlined.Menu,
          contentDescription = "Open profile and role switcher",
          testTag = "home_menu_button",
          onClick = onOpenRoleSheet,
        )
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = SurfacePill,
          modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onOpenRoleSheet),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Box(
              modifier = Modifier
                .size(8.dp)
                .background(
                  when (role) {
                    UserRole.ORGANISER -> VioletPrimary
                    UserRole.VOLUNTEER -> AzurePrimary
                    UserRole.VENUE -> TangerinePrimary
                    UserRole.FAN -> EmeraldPrimary
                  },
                  CircleShape,
                ),
            )
            Text(
              text = "${role.label} mode",
              style = MaterialTheme.typography.labelMedium,
              color = PitchBlack,
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          CircleIconButton(
            icon = Icons.Outlined.PersonOutline,
            contentDescription = "Profile and consent settings",
            testTag = "home_profile_button",
            onClick = onOpenRoleSheet,
          )
          CircleIconButton(
            icon = Icons.Outlined.Notifications,
            contentDescription = "Notifications",
            badgeCount = unreadNotifications,
            testTag = "home_notifications_button",
            onClick = onOpenNotifications,
          )
        }
      }
    }

    // 2. Hero Metric block (modeled on reference Main Balance block)
    item {
      Column(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = when (role) {
            UserRole.FAN -> "Matchdays attended"
            UserRole.VOLUNTEER -> "Total door check-ins"
            UserRole.VENUE -> "Club booking seats"
            UserRole.ORGANISER -> "Total collected"
          },
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
        Spacer(Modifier.height(4.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          val displayMetric = when {
            hideAmounts -> "••••••"
            role == UserRole.FAN -> "${profile?.matchesAttended ?: 8} Nights"
            role == UserRole.VOLUNTEER -> "$totalCheckedIn / $totalSeats"
            role == UserRole.VENUE -> "$totalSeats Seats"
            else -> "₹%,d".format(totalCollected)
          }
          Text(
            text = displayMetric,
            style = MaterialTheme.typography.displayLarge,
            color = PitchBlack,
          )
          CircleIconButton(
            icon = if (hideAmounts) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
            contentDescription = if (hideAmounts) "Show figures" else "Hide figures",
            testTag = "home_toggle_visibility",
            onClick = onToggleHideAmounts,
          )
        }
      }
    }

    // 3. Quick Action Pills Row (matching Add / Move / Send / Details row)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        QuickActionPill(
          icon = Icons.Outlined.Add,
          label = if (role == UserRole.FAN) "RSVP" else "Create",
          testTag = "quick_action_create",
          onClick = {
            if (role == UserRole.FAN && activeEvent != null) onQuickRsvp(activeEvent)
            else onQuickCreate()
          },
          modifier = Modifier.weight(1f),
        )
        QuickActionPill(
          icon = Icons.Outlined.QrCodeScanner,
          label = "Check-in",
          testTag = "quick_action_checkin",
          onClick = onOpenCheckIn,
          modifier = Modifier.weight(1f),
        )
        QuickActionPill(
          icon = Icons.Outlined.CalendarMonth,
          label = "Fixtures",
          testTag = "quick_action_fixtures",
          onClick = onOpenFixtures,
          modifier = Modifier.weight(1f),
        )
        QuickActionPill(
          icon = Icons.Outlined.StarOutline,
          label = "Ratings",
          testTag = "quick_action_ratings",
          onClick = onOpenRatings,
          modifier = Modifier.weight(1f),
        )
      }
    }

    // 4. Signature 2x2 Folder Card Grid from Reference Image
    item {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Quick actions",
            style = MaterialTheme.typography.titleMedium,
            color = PitchBlack,
          )
          Text(
            text = "Switch role",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .clickable(onClick = onOpenRoleSheet)
              .padding(horizontal = 6.dp, vertical = 4.dp),
          )
        }
        Spacer(Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          FolderActionCard(
            title = "Screenings",
            value = "${events.size} Live",
            subtitle = activeEvent?.matchTitle ?: "Tap to browse",
            icon = Icons.Outlined.Stadium,
            primaryColor = VioletPrimary,
            deepColor = VioletDeep,
            testTag = "card_screenings",
            onClick = onOpenDiscover,
            modifier = Modifier.weight(1f),
          )
          FolderActionCard(
            title = "Check-in",
            value = "$totalCheckedIn In",
            subtitle = if (totalSeats > 0) "of $totalSeats seats" else "QR desk ready",
            icon = Icons.Outlined.QrCode2,
            primaryColor = AzurePrimary,
            deepColor = AzureDeep,
            testTag = "card_checkin",
            onClick = onOpenCheckIn,
            modifier = Modifier.weight(1f),
          )
        }
        Spacer(Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          FolderActionCard(
            title = "Collections",
            value = if (hideAmounts) "••••" else "₹%,d".format(totalCollected),
            subtitle = if (pendingUpi > 0) "$pendingUpi UPI pending" else "All settled",
            icon = Icons.Outlined.Payments,
            primaryColor = EmeraldPrimary,
            deepColor = EmeraldDeep,
            testTag = "card_collections",
            onClick = onOpenHub,
            modifier = Modifier.weight(1f),
          )
          FolderActionCard(
            title = "Ratings",
            value = "${profile?.streakCount ?: 4} Streak",
            subtitle = "Rate XI · MOTM",
            icon = Icons.Outlined.EmojiEvents,
            primaryColor = TangerinePrimary,
            deepColor = TangerineDeep,
            testTag = "card_matchday",
            onClick = onOpenRatings,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // 4b. Upcoming Fixtures horizontal strip with TeamCrest badges
    if (fixtures.isNotEmpty()) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Upcoming fixtures",
              style = MaterialTheme.typography.titleMedium,
              color = PitchBlack,
            )
            Text(
              text = "See all",
              style = MaterialTheme.typography.labelMedium,
              color = TextSecondary,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenFixtures)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            )
          }
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(fixtures.take(5), key = { it.id }) { fixture ->
              val home = resolveTeam(fixture.homeTeamId, teams)
              val away = resolveTeam(fixture.awayTeamId, teams)
              Surface(
                modifier = Modifier
                  .width(196.dp)
                  .clip(RoundedCornerShape(18.dp))
                  .clickable(onClick = onOpenFixtures),
                shape = RoundedCornerShape(18.dp),
                color = SurfaceSubtle,
                border = BorderStroke(1.dp, CardBorder),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = fixture.competition,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      TeamCrest(fixture.homeTeamId, teams, size = 28.dp, fallbackName = home?.name.orEmpty())
                      Text(home?.shortName ?: "HOM", style = MaterialTheme.typography.labelLarge, color = PitchBlack)
                    }
                    Text(
                      text = if (fixture.isFinished && fixture.homeScore != null && fixture.awayScore != null) {
                        "${fixture.homeScore}-${fixture.awayScore}"
                      } else "vs",
                      style = MaterialTheme.typography.labelSmall,
                      color = TextMuted,
                    )
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Text(away?.shortName ?: "AWY", style = MaterialTheme.typography.labelLarge, color = PitchBlack)
                      TeamCrest(fixture.awayTeamId, teams, size = 28.dp, fallbackName = away?.name.orEmpty())
                    }
                  }
                  Text(
                    text = "${fixture.dateGroup} · ${fixture.kickoffLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = PitchCharcoal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }
    }

    // 5. Smart Highlight Callout (if min headcount missed or active alert)
    if (activeEvent != null) {
      val needed = (activeEvent.minHeadcount - activeEvent.seatsTaken).coerceAtLeast(0)
      item {
        InsightBanner(
          title = if (needed == 0) "${activeEvent.matchTitle} is confirmed" else "Min headcount watch",
          body = if (needed == 0) {
            "Doors open ${activeEvent.doorsOpenLabel} at ${activeEvent.venueName}. Share your link to fill the final ${activeEvent.capacity - activeEvent.seatsTaken} seats."
          } else {
            "$needed more seats needed to confirm ${activeEvent.matchTitle}. Share on WhatsApp to hit the club target."
          },
          icon = Icons.Outlined.Campaign,
          onClick = { onShareEvent(activeEvent) },
        )
      }
    }

    // 6. Latest Activity / Upcoming Screenings List (matching "Latest transaction")
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Upcoming screenings",
          style = MaterialTheme.typography.titleMedium,
          color = PitchBlack,
        )
        Text(
          text = "See all",
          style = MaterialTheme.typography.labelMedium,
          color = TextSecondary,
          modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onOpenDiscover)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        )
      }
    }

    if (events.isEmpty()) {
      item {
        EmptyStateCard(
          icon = Icons.Outlined.EventAvailable,
          title = "No screenings yet",
          subtitle = "Create your first club screening night in under two minutes.",
          actionLabel = "Create screening",
          onAction = onQuickCreate,
        )
      }
    } else {
      items(events.take(4), key = { it.id }) { event ->
        HomeScreeningRow(
          event = event,
          teams = teams,
          onClick = {
            onSelectEvent(event.id)
            onOpenDiscover()
          },
        )
      }
    }

    // Recent RSVPs section
    if (rsvps.isNotEmpty()) {
      item {
        Text(
          text = "Latest RSVPs · ${activeEvent?.matchTitle.orEmpty()}",
          style = MaterialTheme.typography.titleMedium,
          color = PitchBlack,
        )
      }
      items(rsvps.take(4), key = { it.id }) { rsvp ->
        LatestRsvpRow(rsvp = rsvp, onClick = onOpenCheckIn)
      }
    }
  }
}

@Composable
private fun HomeScreeningRow(
  event: ScreeningEvent,
  teams: List<Team>,
  onClick: () -> Unit,
) {
  val st = safeEnum(event.state, EventState.OPEN)
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(20.dp),
    color = PureWhite,
    border = BorderStroke(1.dp, CardBorder),
  ) {
    Column {
      // Section 1: Header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${event.clubName} · ${event.competition}",
          style = MaterialTheme.typography.labelMedium,
          color = VioletDeep,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        StatusPill(
          text = st.label,
          backgroundColor = when (st) {
            EventState.CONFIRMED -> EmeraldSoft
            EventState.FULL -> VioletSoft
            EventState.CANCELLED -> DangerSoft
            EventState.COMPLETED -> SurfacePill
            else -> AzureSoft
          },
          contentColor = when (st) {
            EventState.CONFIRMED -> EmeraldDeep
            EventState.FULL -> VioletDeep
            EventState.CANCELLED -> DangerRed
            EventState.COMPLETED -> TextSecondary
            else -> AzureDeep
          },
        )
      }

      HorizontalDivider(color = CardBorder, thickness = 1.dp)

      // Section 2: Main (crests, team names, kickoff)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TeamCrest(event.homeTeamId, teams, size = 30.dp, fallbackName = event.homeTeam)
          Text(
            text = event.homeTeam,
            style = MaterialTheme.typography.titleSmall,
            color = PitchBlack,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
          text = event.kickoffLabel.substringAfter("·").trim().ifBlank { "vs" },
          style = MaterialTheme.typography.labelLarge,
          color = PitchBlack,
          maxLines = 1,
        )
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
          Text(
            text = event.awayTeam,
            style = MaterialTheme.typography.titleSmall,
            color = PitchBlack,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          TeamCrest(event.awayTeamId, teams, size = 30.dp, fallbackName = event.awayTeam)
        }
      }

      HorizontalDivider(color = CardBorder, thickness = 1.dp)

      // Section 3: Secondary (venue + distance + entry fee)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${event.venueName} · ${event.distanceLabel}",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = "₹${event.feeInr}",
          style = MaterialTheme.typography.titleSmall,
          color = PitchBlack,
        )
      }

      HorizontalDivider(color = CardBorder, thickness = 1.dp)

      // Section 4: Footer (seats filled progress)
      Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
        FillMeter(
          seatsTaken = event.seatsTaken,
          minHeadcount = event.minHeadcount,
          capacity = event.capacity,
          barColor = if (event.seatsTaken >= event.minHeadcount) EmeraldPrimary else VioletPrimary,
        )
      }
    }
  }
}

@Composable
private fun LatestRsvpRow(
  rsvp: Rsvp,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 8.dp, horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .size(42.dp)
        .background(
          when (rsvp.paymentStatus) {
            "PAID" -> EmeraldSoft
            "WAITLISTED" -> TangerineSoft
            "REFUNDED", "CANCELLED" -> DangerSoft
            else -> SurfacePill
          },
          CircleShape,
        ),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = rsvp.userName.take(2).uppercase(),
        style = MaterialTheme.typography.labelLarge,
        color = when (rsvp.paymentStatus) {
          "PAID" -> EmeraldDeep
          "WAITLISTED" -> TangerineDeep
          "REFUNDED", "CANCELLED" -> DangerRed
          else -> PitchBlack
        },
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = rsvp.userName,
        style = MaterialTheme.typography.titleSmall,
        color = PitchBlack,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "${rsvp.seatCount} seat(s) · ${rsvp.checkedInCount} checked in · ${rsvp.passCode}",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Column(horizontalAlignment = Alignment.End) {
      Text(
        text = if (rsvp.paymentStatus == "WAITLISTED") "Waitlist" else "₹${rsvp.amountPaid}",
        style = MaterialTheme.typography.titleSmall,
        color = PitchBlack,
      )
      Text(
        text = safeEnum(rsvp.paymentStatus, PaymentStatus.PENDING).label,
        style = MaterialTheme.typography.labelSmall,
        color = when (rsvp.paymentStatus) {
          "PAID" -> EmeraldDeep
          "PENDING" -> AmberAccent
          "WAITLISTED" -> TangerineDeep
          else -> DangerRed
        },
      )
    }
  }
}
