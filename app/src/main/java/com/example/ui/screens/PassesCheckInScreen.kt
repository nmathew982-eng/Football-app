package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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

@Composable
fun PassesCheckInScreen(
  role: UserRole,
  event: ScreeningEvent?,
  teams: List<Team>,
  rsvps: List<Rsvp>,
  checkIns: List<CheckInLog>,
  offlineMode: Boolean,
  onToggleOffline: () -> Unit,
  onOpenWalkIn: () -> Unit,
  onScanPassCode: (ScreeningEvent, String) -> Unit,
  onCheckInSeats: (ScreeningEvent, Rsvp, Int, String) -> Unit,
  onMarkPayment: (ScreeningEvent, Rsvp, PaymentStatus) -> Unit,
  onCancelRsvp: (ScreeningEvent, Rsvp) -> Unit,
  onShareEvent: (ScreeningEvent) -> Unit,
) {
  var activeMode by remember(role) {
    mutableStateOf(
      if (role == UserRole.VOLUNTEER || role == UserRole.ORGANISER) "Door" else "QR Pass"
    )
  }
  var scanInput by remember { mutableStateOf("") }
  var searchQuery by remember { mutableStateOf("") }

  if (event == null) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(PureWhite)
        .padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      EmptyStateCard(
        icon = Icons.Outlined.QrCode2,
        title = "No active screening",
        subtitle = "Select or create a screening night to view QR passes and check-in desk.",
      )
    }
    return
  }

  val totalSeats = rsvps.filter { it.paymentStatus != "WAITLISTED" && it.paymentStatus != "CANCELLED" && it.paymentStatus != "REFUNDED" }
    .sumOf { it.seatCount }.coerceAtLeast(event.seatsTaken)
  val totalCheckedIn = rsvps.sumOf { it.checkedInCount }.coerceAtLeast(event.totalCheckedIn)
  val pct = if (totalSeats > 0) (totalCheckedIn * 100 / totalSeats) else 0

  val filteredRsvps = remember(rsvps, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) rsvps
    else rsvps.filter {
      it.userName.lowercase().contains(q) ||
        it.passCode.lowercase().contains(q) ||
        it.receiptCode.lowercase().contains(q)
    }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(PureWhite),
    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Header matching reference middle panel
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .statusBarsPadding(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Passes & Door", style = MaterialTheme.typography.headlineMedium, color = PitchBlack)
          Text(
            text = event.matchTitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          CircleIconButton(
            icon = if (offlineMode) Icons.Outlined.CloudOff else Icons.Outlined.CloudDone,
            contentDescription = "Toggle offline check-in cache",
            testTag = "toggle_offline_button",
            onClick = onToggleOffline,
          )
          CircleIconButton(
            icon = Icons.Outlined.PersonAddAlt,
            contentDescription = "Add walk-in guest",
            testTag = "walkin_button",
            onClick = onOpenWalkIn,
          )
        }
      }
    }

    // Event Azure Summary Block (modeled on Groceries $1,245.30 header card)
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Surface(
          modifier = Modifier.size(60.dp),
          shape = RoundedCornerShape(16.dp),
          color = AzurePrimary,
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Outlined.QrCodeScanner,
              contentDescription = null,
              tint = PureWhite,
              modifier = Modifier.size(30.dp),
            )
          }
        }
        Column {
          Text(
            text = if (offlineMode) "Checked in · Offline cache" else "Checked in · Live sync",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
          Text(
            text = "$totalCheckedIn / $totalSeats",
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp, fontWeight = FontWeight.Medium),
            color = PitchBlack,
          )
        }
      }
    }

    // Sparkline Chart with Floating Black Tooltip Pill (matching reference middle panel!)
    item {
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
            Text(event.doorsOpenLabel, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            StatusPill(
              text = "$pct% In",
              backgroundColor = if (offlineMode) CreamHighlight else VioletSoft,
              contentColor = if (offlineMode) AmberAccent else VioletDeep,
            )
          }
          Spacer(Modifier.height(6.dp))
          AttendanceSparklineChart(
            values = listOf(1f, 3f, 2f, 5f, 4f, (totalCheckedIn + 2).toFloat(), 6f, 8f, (totalCheckedIn + 4).toFloat(), 7f),
            labels = listOf("18:30", "19:00", "Kickoff"),
            highlightIndex = 5,
            tooltipTitle = "$pct% Checked in",
            tooltipSubtitle = "${rsvps.size} RSVPs cached",
            accentColor = VioletPrimary,
          )
        }
      }
    }

    // Mode Toggle Pills
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf("QR Pass", "Door", "Payments").forEach { mode ->
          val active = activeMode == mode
          Surface(
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(22.dp))
              .clickable { activeMode = mode },
            shape = RoundedCornerShape(22.dp),
            color = if (active) PitchBlack else SurfacePill,
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
              Text(
                text = mode,
                color = if (active) PureWhite else PitchBlack,
                style = MaterialTheme.typography.labelLarge,
              )
            }
          }
        }
      }
    }

    when (activeMode) {
      "QR Pass" -> {
        val activePasses = filteredRsvps.filter { it.paymentStatus != "CANCELLED" && it.paymentStatus != "REFUNDED" }
        if (activePasses.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Outlined.ConfirmationNumber,
              title = "No QR passes yet",
              subtitle = "RSVP for this screening to issue a multi-seat QR pass.",
            )
          }
        } else {
          items(activePasses, key = { it.id }) { rsvp ->
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(24.dp),
              color = PureWhite,
              border = BorderStroke(1.dp, CardBorder),
            ) {
              Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column {
                    Text(rsvp.userName, style = MaterialTheme.typography.titleMedium, color = PitchBlack)
                    Text("${rsvp.passCode} · ${rsvp.receiptCode}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                  }
                  StatusPill(
                    text = safeEnum(rsvp.paymentStatus, PaymentStatus.PENDING).label,
                    backgroundColor = when (rsvp.paymentStatus) {
                      "PAID" -> EmeraldSoft
                      "WAITLISTED" -> TangerineSoft
                      else -> CreamHighlight
                    },
                    contentColor = when (rsvp.paymentStatus) {
                      "PAID" -> EmeraldDeep
                      "WAITLISTED" -> TangerineDeep
                      else -> AmberAccent
                    },
                  )
                }
                Spacer(Modifier.height(14.dp))
                QrPassCanvas(passCode = rsvp.passCode, size = 152.dp)
                Spacer(Modifier.height(12.dp))
                Text(
                  text = "${rsvp.checkedInCount} of ${rsvp.seatCount} guests checked in",
                  style = MaterialTheme.typography.titleSmall,
                  color = PitchBlack,
                )
                Text(
                  text = "Guests can enter separately using the same pass",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
                )
                if (rsvp.paymentStatus == "PENDING") {
                  Spacer(Modifier.height(8.dp))
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CreamHighlight,
                  ) {
                    Text(
                      text = "Manual UPI hold active · Verify with organiser to lock seats",
                      style = MaterialTheme.typography.labelSmall,
                      color = AmberAccent,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                  }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                  OutlinedButton(
                    onClick = { onShareEvent(event) },
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Text("Share", color = PitchBlack)
                  }
                  OutlinedButton(
                    onClick = { onCancelRsvp(event, rsvp) },
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Text("Cancel RSVP", color = DangerRed)
                  }
                }
              }
            }
          }
        }
      }

      "Door" -> {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = SurfaceSubtle,
            border = BorderStroke(1.dp, CardBorder),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text("Scan or enter pass code", style = MaterialTheme.typography.titleSmall, color = PitchBlack)
                StatusPill(
                  text = if (offlineMode) "Offline Queue" else "Live Cache",
                  backgroundColor = if (offlineMode) CreamHighlight else EmeraldSoft,
                  contentColor = if (offlineMode) AmberAccent else EmeraldDeep,
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                  value = scanInput,
                  onValueChange = { scanInput = it },
                  placeholder = { Text("e.g. FZ-DRB101", color = TextMuted) },
                  singleLine = true,
                  shape = RoundedCornerShape(16.dp),
                  colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = PureWhite,
                    focusedContainerColor = PureWhite,
                  ),
                  modifier = Modifier.weight(1f).testTag("scan_pass_input"),
                )
                Button(
                  onClick = {
                    if (scanInput.isNotBlank()) {
                      onScanPassCode(event, scanInput)
                      scanInput = ""
                    }
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = PitchBlack, contentColor = PureWhite),
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.height(52.dp).testTag("scan_submit_button"),
                ) {
                  Icon(Icons.Outlined.QrCodeScanner, contentDescription = "Validate pass", modifier = Modifier.size(20.dp))
                }
              }
            }
          }
        }

        // Quick search
        item {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search attendee name or code", color = TextMuted) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = TextMuted) },
            singleLine = true,
            shape = RoundedCornerShape(26.dp),
            colors = OutlinedTextFieldDefaults.colors(
              unfocusedContainerColor = SurfacePill,
              focusedContainerColor = SurfacePill,
              unfocusedBorderColor = SurfacePill,
              focusedBorderColor = PitchBlack,
            ),
            modifier = Modifier.fillMaxWidth(),
          )
        }

        items(filteredRsvps, key = { it.id }) { rsvp ->
          val full = rsvp.checkedInCount >= rsvp.seatCount
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, CardBorder),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(rsvp.userName, style = MaterialTheme.typography.titleSmall, color = PitchBlack, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                  text = "${rsvp.passCode} · ${rsvp.checkedInCount}/${rsvp.seatCount} in · ${safeEnum(rsvp.paymentStatus, PaymentStatus.PENDING).label}",
                  style = MaterialTheme.typography.bodySmall,
                  color = TextSecondary,
                )
              }
              if (full) {
                OutlinedButton(
                  onClick = { onCheckInSeats(event, rsvp, 1, "SCAN") },
                  shape = RoundedCornerShape(20.dp),
                  border = BorderStroke(1.dp, EmeraldPrimary),
                ) {
                  Text("Done · Test dup", color = EmeraldDeep, fontSize = 11.sp)
                }
              } else {
                Button(
                  onClick = { onCheckInSeats(event, rsvp, 1, "MANUAL") },
                  colors = ButtonDefaults.buttonColors(containerColor = AzurePrimary, contentColor = PureWhite),
                  shape = RoundedCornerShape(20.dp),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                ) {
                  Text("+1 In", fontSize = 12.sp)
                }
              }
            }
          }
        }

        if (checkIns.isNotEmpty()) {
          item {
            Text("Recent door log", style = MaterialTheme.typography.titleMedium, color = PitchBlack)
          }
          items(checkIns.take(8), key = { it.id }) { log ->
            val dup = log.status == "DUPLICATE_REJECTED"
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(log.guestName, style = MaterialTheme.typography.labelLarge, color = if (dup) DangerRed else PitchBlack)
                Text("${log.passCode} · ${log.method}${if (log.offlineCached) " · Offline" else ""}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
              }
              StatusPill(
                text = if (dup) "Duplicate!" else "+${log.seatsAdmitted} In",
                backgroundColor = if (dup) DangerSoft else EmeraldSoft,
                contentColor = if (dup) DangerRed else EmeraldDeep,
              )
            }
          }
        }
      }

      "Payments" -> {
        item {
          InsightBanner(
            title = "Server-side payment verification",
            body = "Manual UPI stays flagged as Pending until an organiser confirms receipt in the club bank app.",
            icon = Icons.Outlined.AccountBalanceWallet,
          )
        }
        items(filteredRsvps, key = { it.id }) { rsvp ->
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = PureWhite,
            border = BorderStroke(1.dp, CardBorder),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(rsvp.userName, style = MaterialTheme.typography.titleSmall, color = PitchBlack)
                  Text(
                    "${safeEnum(rsvp.paymentMethod, PaymentMethod.UPI_MANUAL).label} · ${rsvp.receiptCode}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                  )
                }
                Text("₹${rsvp.amountPaid}", style = MaterialTheme.typography.titleMedium, color = PitchBlack)
              }
              Spacer(Modifier.height(10.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (rsvp.paymentStatus != "PAID") {
                  Button(
                    onClick = { onMarkPayment(event, rsvp, PaymentStatus.PAID) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = PureWhite),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f),
                  ) { Text("Mark paid") }
                } else {
                  OutlinedButton(
                    onClick = { onMarkPayment(event, rsvp, PaymentStatus.REFUNDED) },
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f),
                  ) { Text("Refund", color = DangerRed) }
                }
                if (rsvp.paymentStatus == "PAID") {
                  OutlinedButton(
                    onClick = { onMarkPayment(event, rsvp, PaymentStatus.PENDING) },
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f),
                  ) { Text("Mark unpaid", color = PitchBlack) }
                }
              }
            }
          }
        }
      }
    }
  }
}
