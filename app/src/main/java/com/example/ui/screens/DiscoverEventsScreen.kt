package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun DiscoverEventsScreen(
  role: UserRole,
  events: List<ScreeningEvent>,
  clubs: List<Club>,
  venues: List<Venue>,
  bookingRequests: List<BookingRequest>,
  onCreateEvent: () -> Unit,
  onRsvpEvent: (ScreeningEvent) -> Unit,
  onShareEvent: (ScreeningEvent) -> Unit,
  onDuplicateEvent: (ScreeningEvent) -> Unit,
  onChangeState: (ScreeningEvent, EventState, Boolean?, Boolean?) -> Unit,
  onEditClub: (Club) -> Unit,
  onRequestBooking: (Venue) -> Unit,
  onRespondBooking: (String, BookingStatus) -> Unit,
  onOpenPasses: (ScreeningEvent) -> Unit,
) {
  val context = LocalContext.current
  var query by remember { mutableStateOf("") }
  var section by remember { mutableStateOf("Screenings") }
  val sections = listOf("Screenings", "Clubs", "Venues")

  val filteredEvents = remember(events, query) {
    val q = query.trim().lowercase()
    if (q.isEmpty()) events
    else events.filter {
      it.matchTitle.lowercase().contains(q) ||
        it.city.lowercase().contains(q) ||
        it.venueName.lowercase().contains(q) ||
        it.supportedTeam.lowercase().contains(q)
    }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(PureWhite),
    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .statusBarsPadding(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("Screenings", style = MaterialTheme.typography.headlineMedium, color = PitchBlack)
          Text("Discover, RSVP, clubs & venues", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        CircleIconButton(
          icon = Icons.Outlined.Add,
          contentDescription = "Create new screening",
          testTag = "discover_create_button",
          onClick = onCreateEvent,
        )
      }
    }

    // Search pill matching reference screen
    item {
      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("Search team, city, or venue", color = TextMuted) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = TextMuted) },
        singleLine = true,
        shape = RoundedCornerShape(26.dp),
        colors = OutlinedTextFieldDefaults.colors(
          unfocusedContainerColor = SurfacePill,
          focusedContainerColor = SurfacePill,
          unfocusedBorderColor = SurfacePill,
          focusedBorderColor = PitchBlack,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("discover_search_input"),
      )
    }

    // Segmented pills
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        sections.forEach { tab ->
          val active = section == tab
          Surface(
            shape = RoundedCornerShape(22.dp),
            color = if (active) PitchBlack else SurfacePill,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(22.dp))
              .clickable { section = tab },
          ) {
            Text(
              text = tab,
              color = if (active) PureWhite else PitchBlack,
              style = MaterialTheme.typography.labelLarge,
              modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            )
          }
        }
      }
    }

    when (section) {
      "Screenings" -> {
        if (filteredEvents.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Outlined.Stadium,
              title = "No matching screenings",
              subtitle = "Try another team or city, or host a new night.",
              actionLabel = "Host screening",
              onAction = onCreateEvent,
            )
          }
        } else {
          items(filteredEvents, key = { it.id }) { event ->
            ScreeningDetailCard(
              event = event,
              role = role,
              onRsvp = { onRsvpEvent(event) },
              onShare = { onShareEvent(event) },
              onOpenMap = {
                if (event.mapLink.isNotBlank()) {
                  val intent = Intent(Intent.ACTION_VIEW, Uri.parse(event.mapLink))
                  runCatching { context.startActivity(intent) }
                }
              },
              onDuplicate = { onDuplicateEvent(event) },
              onConfirm = { onChangeState(event, EventState.CONFIRMED, null, null) },
              onCancel = { onChangeState(event, EventState.CANCELLED, null, null) },
              onEndMatchOpenPotm = { onChangeState(event, EventState.COMPLETED, true, true) },
              onOpenPasses = { onOpenPasses(event) },
            )
          }
        }
      }

      "Clubs" -> {
        items(clubs, key = { it.id }) { club ->
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, CardBorder),
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(parseHexColor(club.crestColorHex)),
                  contentAlignment = Alignment.Center,
                ) {
                  if (club.crestUri.isNotBlank()) {
                    AsyncImage(
                      model = club.crestUri,
                      contentDescription = "${club.name} crest",
                      modifier = Modifier.fillMaxSize(),
                      contentScale = ContentScale.Crop,
                    )
                  } else {
                    Text(
                      club.name.take(2).uppercase(),
                      style = MaterialTheme.typography.titleMedium,
                      color = PureWhite,
                    )
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(club.name, style = MaterialTheme.typography.titleMedium, color = PitchBlack)
                  Text("${club.supportedTeam} · ${club.city}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                StatusPill(club.status, EmeraldSoft, EmeraldDeep)
              }
              Spacer(Modifier.height(10.dp))
              Text(club.description, style = MaterialTheme.typography.bodyMedium, color = PitchCharcoal)
              Spacer(Modifier.height(10.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  "Organisers: ${club.organiserLabel.ifBlank { "Lead" }} · ${club.volunteerCount} volunteers",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
                )
                TextButton(onClick = { onEditClub(club) }) {
                  Text("Edit club", color = VioletDeep)
                }
              }
            }
          }
        }
      }

      "Venues" -> {
        item {
          InsightBanner(
            title = "Broadcast licence check",
            body = "Confirm commercial screening licences with venues before charging entry fees.",
            icon = Icons.Outlined.Gavel,
          )
        }
        items(venues, key = { it.id }) { venue ->
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, CardBorder),
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(venue.name, style = MaterialTheme.typography.titleMedium, color = PitchBlack)
                  Text("${venue.city} · Cap ${venue.capacity}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                StatusPill("★ ${"%.1f".format(venue.avgRating)}", CreamHighlight, AmberAccent)
              }
              Spacer(Modifier.height(8.dp))
              Text(venue.amenities, style = MaterialTheme.typography.bodySmall, color = PitchCharcoal)
              Spacer(Modifier.height(12.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = { onRequestBooking(venue) },
                  colors = ButtonDefaults.buttonColors(containerColor = PitchBlack, contentColor = PureWhite),
                  shape = RoundedCornerShape(22.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Text("Request booking")
                }
                OutlinedButton(
                  onClick = {
                    if (venue.mapLink.isNotBlank()) {
                      runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(venue.mapLink))) }
                    }
                  },
                  shape = RoundedCornerShape(22.dp),
                  border = BorderStroke(1.dp, CardBorder),
                ) {
                  Icon(Icons.Outlined.LocationOn, contentDescription = "Open map", tint = PitchBlack, modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }
        if (bookingRequests.isNotEmpty()) {
          item {
            Text("Booking requests", style = MaterialTheme.typography.titleMedium, color = PitchBlack)
          }
          items(bookingRequests, key = { it.id }) { req ->
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              color = SurfaceSubtle,
              border = BorderStroke(1.dp, CardBorder),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text("${req.clubName} → ${req.venueName}", style = MaterialTheme.typography.titleSmall, color = PitchBlack, modifier = Modifier.weight(1f))
                  StatusPill(
                    req.status,
                    when (req.status) {
                      "ACCEPTED" -> EmeraldSoft
                      "DECLINED" -> DangerSoft
                      else -> CreamHighlight
                    },
                    when (req.status) {
                      "ACCEPTED" -> EmeraldDeep
                      "DECLINED" -> DangerRed
                      else -> AmberAccent
                    },
                  )
                }
                Spacer(Modifier.height(4.dp))
                Text("${req.eventDateLabel} · ${req.expectedHeadcount} guests", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                if (req.note.isNotBlank()) Text(req.note, style = MaterialTheme.typography.bodySmall, color = PitchCharcoal)
                if (req.status == "PENDING" && (role == UserRole.VENUE || role == UserRole.ORGANISER)) {
                  Spacer(Modifier.height(8.dp))
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                      onClick = { onRespondBooking(req.id, BookingStatus.ACCEPTED) },
                      colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                      shape = RoundedCornerShape(20.dp),
                      modifier = Modifier.weight(1f),
                    ) { Text("Accept") }
                    OutlinedButton(
                      onClick = { onRespondBooking(req.id, BookingStatus.DECLINED) },
                      shape = RoundedCornerShape(20.dp),
                      modifier = Modifier.weight(1f),
                    ) { Text("Decline", color = DangerRed) }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ScreeningDetailCard(
  event: ScreeningEvent,
  role: UserRole,
  onRsvp: () -> Unit,
  onShare: () -> Unit,
  onOpenMap: () -> Unit,
  onDuplicate: () -> Unit,
  onConfirm: () -> Unit,
  onCancel: () -> Unit,
  onEndMatchOpenPotm: () -> Unit,
  onOpenPasses: () -> Unit,
) {
  val st = safeEnum(event.state, EventState.OPEN)
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    color = PureWhite,
    border = BorderStroke(1.dp, CardBorder),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = event.clubName,
          style = MaterialTheme.typography.labelMedium,
          color = VioletDeep,
        )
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
      Spacer(Modifier.height(6.dp))
      Text(event.matchTitle, style = MaterialTheme.typography.titleLarge, color = PitchBlack)
      Spacer(Modifier.height(6.dp))
      Text("Kickoff: ${event.kickoffLabel}", style = MaterialTheme.typography.bodySmall, color = PitchBlack)
      Text("Doors: ${event.doorsOpenLabel}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      Spacer(Modifier.height(4.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.clickable(onClick = onOpenMap),
      ) {
        Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = AzureDeep, modifier = Modifier.size(16.dp))
        Text(
          text = "${event.venueName}, ${event.city}",
          style = MaterialTheme.typography.bodySmall,
          color = AzureDeep,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.height(10.dp))
      Text("Includes: ${event.inclusions} · Entry ₹${event.feeInr}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
      Spacer(Modifier.height(12.dp))
      FillMeter(
        seatsTaken = event.seatsTaken,
        minHeadcount = event.minHeadcount,
        capacity = event.capacity,
        barColor = if (event.seatsTaken >= event.minHeadcount) EmeraldPrimary else VioletPrimary,
      )
      Spacer(Modifier.height(14.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onRsvp,
          enabled = st != EventState.CANCELLED,
          colors = ButtonDefaults.buttonColors(containerColor = PitchBlack, contentColor = PureWhite),
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.weight(1f).testTag("rsvp_btn_${event.id}"),
        ) {
          Text(if (event.seatsTaken >= event.capacity) "Join waitlist" else "RSVP · ₹${event.feeInr}")
        }
        OutlinedButton(
          onClick = onOpenPasses,
          shape = RoundedCornerShape(24.dp),
          border = BorderStroke(1.dp, CardBorder),
        ) {
          Icon(Icons.Outlined.QrCode2, contentDescription = "Passes", tint = PitchBlack, modifier = Modifier.size(18.dp))
        }
        OutlinedButton(
          onClick = onShare,
          shape = RoundedCornerShape(24.dp),
          border = BorderStroke(1.dp, CardBorder),
        ) {
          Icon(Icons.Outlined.Share, contentDescription = "Share on WhatsApp", tint = EmeraldDeep, modifier = Modifier.size(18.dp))
        }
      }
      if (role == UserRole.ORGANISER && st != EventState.CANCELLED) {
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (st == EventState.OPEN) {
            AssistChip(onClick = onConfirm, label = { Text("Go ahead") })
          }
          if (!event.potmOpen) {
            AssistChip(onClick = onEndMatchOpenPotm, label = { Text("End & open POTM") })
          }
          AssistChip(onClick = onDuplicate, label = { Text("Duplicate") })
          AssistChip(onClick = onCancel, label = { Text("Cancel", color = DangerRed) })
        }
      }
    }
  }
}
