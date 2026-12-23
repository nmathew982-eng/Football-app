package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun HubDashboardScreen(
  role: UserRole,
  profile: UserProfile?,
  event: ScreeningEvent?,
  teams: List<Team>,
  rsvps: List<Rsvp>,
  players: List<Player>,
  predictions: List<Prediction>,
  votes: List<PotmVote>,
  ratings: List<ScreeningRating>,
  photos: List<MatchPhoto>,
  badges: List<LoyaltyBadge>,
  currentUserId: String,
  onExportCsv: (ScreeningEvent, List<Rsvp>) -> Unit,
  onSubmitPrediction: (String, Int, Int) -> Unit,
  onVotePotm: (String, Player) -> Unit,
  onAddPlayer: () -> Unit,
  onOpenRatings: () -> Unit,
  onTogglePotm: (ScreeningEvent) -> Unit,
  onSubmitRating: (String, Int, Int, Int, Int, String) -> Unit,
  onUploadPhoto: (ScreeningEvent, String, String, String) -> Unit,
  onReportPhoto: (MatchPhoto) -> Unit,
  onModeratePhoto: (String, String, Boolean) -> Unit,
) {
  var hubTab by remember { mutableStateOf("Predict") }
  var predHome by remember { mutableIntStateOf(2) }
  var predAway by remember { mutableIntStateOf(1) }

  var venueStars by remember { mutableIntStateOf(5) }
  var screenStars by remember { mutableIntStateOf(5) }
  var soundStars by remember { mutableIntStateOf(4) }
  var crowdStars by remember { mutableIntStateOf(5) }
  var ratingNote by remember { mutableStateOf("") }

  var photoCaption by remember { mutableStateOf("") }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null && event != null) {
      val colors = listOf("#854DFF", "#1A96FF", "#00B15A", "#F97316")
      onUploadPhoto(
        event,
        photoCaption.ifBlank { "Matchday snap at ${event.venueName}" },
        uri.toString(),
        colors[photos.size % colors.size],
      )
      photoCaption = ""
    }
  }

  val paidGateway = rsvps.filter { it.paymentStatus == "PAID" && it.paymentMethod == "GATEWAY" }.sumOf { it.amountPaid }
  val paidDoor = rsvps.filter { it.paymentStatus == "PAID" && (it.paymentMethod == "DOOR_CASH" || it.paymentMethod == "DOOR_UPI") }.sumOf { it.amountPaid }
  val paidUpi = rsvps.filter { it.paymentStatus == "PAID" && it.paymentMethod == "UPI_MANUAL" }.sumOf { it.amountPaid }
  val pendingAmt = rsvps.filter { it.paymentStatus == "PENDING" }.sumOf { it.amountPaid }
  val totalCollected = (paidGateway + paidDoor + paidUpi).coerceAtLeast(event?.totalCollected ?: 0)
  val checkedInCount = rsvps.sumOf { it.checkedInCount }.coerceAtLeast(event?.totalCheckedIn ?: 0)
  val totalSeats = rsvps.filter { it.paymentStatus == "PAID" || it.paymentStatus == "PENDING" }.sumOf { it.seatCount }.coerceAtLeast(event?.seatsTaken ?: 0)
  val noShows = (totalSeats - checkedInCount).coerceAtLeast(0)

  val myVote = votes.firstOrNull { it.userId == currentUserId }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(PureWhite),
    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Top Header matching Spend Analysis reference screen
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .statusBarsPadding(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Fanzone hub", style = MaterialTheme.typography.headlineMedium, color = PitchBlack)
          Text(
            text = event?.matchTitle ?: "Analysis & engagement",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        if (event != null) {
          CircleIconButton(
            icon = Icons.Outlined.FileDownload,
            contentDescription = "Export CSV summary",
            testTag = "export_csv_button",
            onClick = { onExportCsv(event, rsvps) },
          )
        }
      }
    }

    // Total Collected Hero + Segmented Multi-Color Bar (straight from Reference Screen 3!)
    item {
      Column(modifier = Modifier.fillMaxWidth()) {
        Text("Total collected", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Spacer(Modifier.height(2.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "₹%,d".format(totalCollected),
            style = MaterialTheme.typography.displayLarge,
            color = PitchBlack,
          )
          CircleIconButton(
            icon = Icons.Outlined.PieChart,
            contentDescription = "Collection breakdown",
            onClick = { event?.let { onExportCsv(it, rsvps) } },
          )
        }
        Spacer(Modifier.height(14.dp))
        SegmentedAllocationBar(
          segments = listOf(
            paidGateway.toFloat().coerceAtLeast(1f) to VioletPrimary,
            paidDoor.toFloat().coerceAtLeast(0.5f) to AzurePrimary,
            paidUpi.toFloat().coerceAtLeast(1f) to EmeraldPrimary,
            pendingAmt.toFloat().coerceAtLeast(0.6f) to TangerinePrimary,
          ),
        )
      }
    }

    // 2x2 White Bordered Stat Cards (exact visual match to reference!)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          AnalysisMiniCard(
            label = "Gateway",
            value = "₹%,d".format(paidGateway),
            icon = Icons.Outlined.CreditCard,
            tint = VioletPrimary,
            modifier = Modifier.weight(1f),
          )
          AnalysisMiniCard(
            label = "Door Cash/UPI",
            value = "₹%,d".format(paidDoor),
            icon = Icons.Outlined.QrCode2,
            tint = AzurePrimary,
            modifier = Modifier.weight(1f),
          )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          AnalysisMiniCard(
            label = "Manual UPI",
            value = "₹%,d".format(paidUpi),
            icon = Icons.Outlined.AccountBalanceWallet,
            tint = EmeraldPrimary,
            modifier = Modifier.weight(1f),
          )
          AnalysisMiniCard(
            label = "No-shows / Pending",
            value = "$noShows seats",
            icon = Icons.Outlined.Schedule,
            tint = TangerinePrimary,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // Soft Warm Cream Insight Banner (matches "Smart category" card in reference!)
    item {
      val checkRate = if (totalSeats > 0) (checkedInCount * 100 / totalSeats) else 0
      InsightBanner(
        title = "Rate players & crown MOTM",
        body = "$checkRate% check-in rate · ${profile?.streakCount ?: 4}-match streak. Tap to rate the squad 1–10 with live crowd averages.",
        icon = Icons.Outlined.AutoAwesome,
        onClick = onOpenRatings,
      )
    }

    // Loyalty Badges strip
    if (badges.isNotEmpty()) {
      item {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          badges.forEach { b ->
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = if (b.earnedFlag) parseHexColor(b.accentHex).copy(alpha = 0.12f) else SurfacePill,
              border = BorderStroke(1.dp, if (b.earnedFlag) parseHexColor(b.accentHex).copy(alpha = 0.35f) else CardBorder),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = if (b.earnedFlag) Icons.Outlined.Verified else Icons.Outlined.Lock,
                  contentDescription = null,
                  tint = if (b.earnedFlag) parseHexColor(b.accentHex) else TextMuted,
                  modifier = Modifier.size(16.dp),
                )
                Text(b.title, style = MaterialTheme.typography.labelMedium, color = PitchBlack)
              }
            }
          }
        }
      }
    }

    // Engagement Sub-tabs
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf("Predict", "POTM", "Rate", "Photos").forEach { tab ->
          val active = hubTab == tab
          Surface(
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(22.dp))
              .clickable { hubTab = tab },
            shape = RoundedCornerShape(22.dp),
            color = if (active) PitchBlack else SurfacePill,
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

    if (event != null) {
      when (hubTab) {
        "Predict" -> {
          item {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(22.dp),
              color = PureWhite,
              border = BorderStroke(1.dp, CardBorder),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = if (event.kickoffLocked) "Predictions locked at kickoff" else "Predict full-time score",
                  style = MaterialTheme.typography.titleSmall,
                  color = PitchBlack,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceEvenly,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  ScoreStepper(
                    team = event.homeTeam,
                    teamId = event.homeTeamId,
                    teams = teams,
                    score = predHome,
                    enabled = !event.kickoffLocked,
                    onDec = { predHome = (predHome - 1).coerceAtLeast(0) },
                    onInc = { predHome = (predHome + 1).coerceAtMost(20) },
                  )
                  Text("—", style = MaterialTheme.typography.headlineMedium, color = TextMuted)
                  ScoreStepper(
                    team = event.awayTeam,
                    teamId = event.awayTeamId,
                    teams = teams,
                    score = predAway,
                    enabled = !event.kickoffLocked,
                    onDec = { predAway = (predAway - 1).coerceAtLeast(0) },
                    onInc = { predAway = (predAway + 1).coerceAtMost(20) },
                  )
                }
                Spacer(Modifier.height(16.dp))
                Button(
                  onClick = { onSubmitPrediction(event.id, predHome, predAway) },
                  enabled = !event.kickoffLocked,
                  colors = ButtonDefaults.buttonColors(containerColor = PitchBlack, contentColor = PureWhite),
                  shape = RoundedCornerShape(24.dp),
                  modifier = Modifier.fillMaxWidth().testTag("submit_prediction_button"),
                ) {
                  Text(if (event.kickoffLocked) "Locked" else "Save prediction")
                }
              }
            }
          }
          if (predictions.isNotEmpty()) {
            item { Text("Club leaderboard", style = MaterialTheme.typography.titleMedium, color = PitchBlack) }
            items(predictions, key = { it.id }) { p ->
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(p.userName, style = MaterialTheme.typography.bodyLarge, color = PitchBlack)
                StatusPill("${p.homeScore} - ${p.awayScore}", VioletSoft, VioletDeep)
              }
            }
          }
        }

        "POTM" -> {
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = if (event.potmOpen) "Vote Player of the Match" else "Vote opens at full-time",
                style = MaterialTheme.typography.titleSmall,
                color = PitchBlack,
              )
              if (role == UserRole.ORGANISER) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  TextButton(onClick = { onTogglePotm(event) }) {
                    Text(if (event.potmOpen) "Close" else "Open", color = EmeraldDeep)
                  }
                  TextButton(onClick = onAddPlayer) {
                    Text("+ Player", color = VioletDeep)
                  }
                }
              }
            }
          }
          val maxVotes = (players.maxOfOrNull { it.potmVotes } ?: 1).coerceAtLeast(1)
          items(players, key = { it.id }) { player ->
            val accent = parseHexColor(player.accentHex)
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(18.dp),
              color = PureWhite,
              border = BorderStroke(1.dp, if (myVote?.playerId == player.id) accent else CardBorder),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  PlayerAvatar(
                    player = player,
                    teams = teams,
                    size = FanzoneTokens.AvatarListSize,
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(player.name, style = MaterialTheme.typography.titleSmall, color = PitchBlack)
                    Text("${player.position} · #${player.shirtNumber} · ${player.team}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                  }
                  Button(
                    onClick = { onVotePotm(event.id, player) },
                    enabled = event.potmOpen && myVote == null,
                    colors = ButtonDefaults.buttonColors(
                      containerColor = if (myVote?.playerId == player.id) EmeraldPrimary else PitchBlack,
                      contentColor = PureWhite,
                    ),
                    shape = RoundedCornerShape(20.dp),
                  ) {
                    Text(
                      text = if (myVote?.playerId == player.id) "Voted" else "${player.potmVotes}",
                      fontSize = 12.sp,
                    )
                  }
                }
                Spacer(Modifier.height(8.dp))
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(SurfacePill, RoundedCornerShape(3.dp)),
                ) {
                  Box(
                    modifier = Modifier
                      .fillMaxHeight()
                      .fillMaxWidth((player.potmVotes.toFloat() / maxVotes).coerceIn(0.05f, 1f))
                      .background(accent, RoundedCornerShape(3.dp)),
                  )
                }
              }
            }
          }
        }

        "Rate" -> {
          item {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(22.dp),
              color = PureWhite,
              border = BorderStroke(1.dp, CardBorder),
            ) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Rate tonight's screening", style = MaterialTheme.typography.titleMedium, color = PitchBlack)
                StarRow("Venue", venueStars) { venueStars = it }
                StarRow("Screen", screenStars) { screenStars = it }
                StarRow("Sound", soundStars) { soundStars = it }
                StarRow("Crowd", crowdStars) { crowdStars = it }
                OutlinedTextField(
                  value = ratingNote,
                  onValueChange = { ratingNote = it },
                  placeholder = { Text("Quick feedback for organisers", color = TextMuted) },
                  shape = RoundedCornerShape(16.dp),
                  modifier = Modifier.fillMaxWidth(),
                )
                Button(
                  onClick = {
                    onSubmitRating(event.id, venueStars, screenStars, soundStars, crowdStars, ratingNote)
                    ratingNote = ""
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = PitchBlack, contentColor = PureWhite),
                  shape = RoundedCornerShape(24.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("Submit rating (${ratings.size} reviews)")
                }
              }
            }
          }
        }

        "Photos" -> {
          item {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(20.dp),
              color = SurfaceSubtle,
              border = BorderStroke(1.dp, CardBorder),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                  value = photoCaption,
                  onValueChange = { photoCaption = it },
                  placeholder = { Text("Caption your matchday photo", color = TextMuted) },
                  singleLine = true,
                  shape = RoundedCornerShape(16.dp),
                  colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = PureWhite, focusedContainerColor = PureWhite),
                  modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(
                    onClick = {
                      photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                      )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PitchBlack, contentColor = PureWhite),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pick photo")
                  }
                  OutlinedButton(
                    onClick = {
                      if (photoCaption.isNotBlank()) {
                        onUploadPhoto(event, photoCaption, "", "#854DFF")
                        photoCaption = ""
                      }
                    },
                    shape = RoundedCornerShape(22.dp),
                  ) {
                    Text("Post card", color = PitchBlack)
                  }
                }
              }
            }
          }
          items(photos.filter { !it.removedFlag || role == UserRole.ORGANISER }, key = { it.id }) { photo ->
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(20.dp),
              color = PureWhite,
              border = BorderStroke(1.dp, CardBorder),
            ) {
              Column {
                if (photo.imageUri.isNotBlank()) {
                  AsyncImage(
                    model = photo.imageUri,
                    contentDescription = photo.caption,
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(170.dp),
                    contentScale = ContentScale.Crop,
                  )
                } else {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(120.dp)
                      .background(parseHexColor(photo.colorHex)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Outlined.SportsSoccer,
                      contentDescription = null,
                      tint = PureWhite.copy(alpha = 0.4f),
                      modifier = Modifier.size(54.dp),
                    )
                  }
                }
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(photo.caption, style = MaterialTheme.typography.titleSmall, color = PitchBlack)
                    Text(
                      text = "by ${photo.uploaderName}${if (photo.reportedFlag) " · Reported" else ""}${if (photo.removedFlag) " · Removed" else ""}",
                      style = MaterialTheme.typography.labelSmall,
                      color = if (photo.reportedFlag || photo.removedFlag) DangerRed else TextSecondary,
                    )
                  }
                  if (role == UserRole.ORGANISER && photo.reportedFlag) {
                    Row {
                      TextButton(onClick = { onModeratePhoto(event.id, photo.id, false) }) { Text("Keep", color = EmeraldDeep) }
                      TextButton(onClick = { onModeratePhoto(event.id, photo.id, true) }) { Text("Remove", color = DangerRed) }
                    }
                  } else if (!photo.removedFlag) {
                    IconButton(onClick = { onReportPhoto(photo) }) {
                      Icon(Icons.Outlined.Flag, contentDescription = "Report photo", tint = TextMuted)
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
}

@Composable
private fun AnalysisMiniCard(
  label: String,
  value: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  tint: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp),
    color = PureWhite,
    border = BorderStroke(1.dp, CardBorder),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(
          modifier = Modifier
            .size(24.dp)
            .background(tint.copy(alpha = 0.14f), RoundedCornerShape(7.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        }
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = tint,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.height(8.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Medium),
        color = PitchBlack,
      )
    }
  }
}

@Composable
private fun ScoreStepper(
  team: String,
  teamId: String,
  teams: List<Team>,
  score: Int,
  enabled: Boolean,
  onDec: () -> Unit,
  onInc: () -> Unit,
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(team, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      CircleIconButton(Icons.Outlined.Remove, "Decrease $team score", onClick = { if (enabled) onDec() })
      Text("$score", style = MaterialTheme.typography.displaySmall, color = PitchBlack)
      CircleIconButton(Icons.Outlined.Add, "Increase $team score", onClick = { if (enabled) onInc() })
    }
  }
}

@Composable
private fun StarRow(label: String, value: Int, onSelect: (Int) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.labelLarge, color = PitchBlack)
    Row {
      (1..5).forEach { star ->
        IconButton(onClick = { onSelect(star) }) {
          Icon(
            imageVector = if (star <= value) Icons.Outlined.Star else Icons.Outlined.StarOutline,
            contentDescription = "$star stars for $label",
            tint = if (star <= value) TangerinePrimary else TextMuted,
          )
        }
      }
    }
  }
}
