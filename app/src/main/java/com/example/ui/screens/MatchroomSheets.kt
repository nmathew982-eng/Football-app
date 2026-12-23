package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.StatusPill
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEventSheet(
  onDismiss: () -> Unit,
  onCreate: (
    home: String,
    away: String,
    kickoff: String,
    doors: String,
    venue: String,
    mapLink: String,
    capacity: Int,
    minHeadcount: Int,
    feeInr: Int,
    inclusions: String,
    isDraft: Boolean,
  ) -> Unit,
) {
  var home by remember { mutableStateOf("Arsenal") }
  var away by remember { mutableStateOf("Chelsea") }
  var kickoff by remember { mutableStateOf("Sat, 2 Jan · 22:30") }
  var doors by remember { mutableStateOf("Sat, 2 Jan · 21:30") }
  var venue by remember { mutableStateOf("Pitchside Taproom") }
  var mapLink by remember { mutableStateOf("https://maps.google.com/?q=Bandra+West") }
  var capText by remember { mutableStateOf("60") }
  var minText by remember { mutableStateOf("30") }
  var feeText by remember { mutableStateOf("450") }
  var inclusions by remember { mutableStateOf("1 craft beverage + reserved seat") }

  ModalBottomSheet(onDismissRequest = onDismiss, containerColor = PureWhite) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text("Create screening night", style = MaterialTheme.typography.headlineMedium, color = PitchBlack)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(home, { home = it }, label = { Text("Home team") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(away, { away = it }, label = { Text("Away team") }, singleLine = true, modifier = Modifier.weight(1f))
      }
      OutlinedTextField(kickoff, { kickoff = it }, label = { Text("Kickoff (day, date, time)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(doors, { doors = it }, label = { Text("Doors open") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(venue, { venue = it }, label = { Text("Venue name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(mapLink, { mapLink = it }, label = { Text("Google Maps link") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(capText, { capText = it }, label = { Text("Cap") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(minText, { minText = it }, label = { Text("Min") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(feeText, { feeText = it }, label = { Text("Fee ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
      }
      OutlinedTextField(inclusions, { inclusions = it }, label = { Text("Inclusions") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      Spacer(Modifier.height(6.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
          onClick = {
            onCreate(home, away, kickoff, doors, venue, mapLink, capText.toIntOrNull() ?: 50, minText.toIntOrNull() ?: 20, feeText.toIntOrNull() ?: 0, inclusions, true)
            onDismiss()
          },
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.weight(1f),
        ) { Text("Save draft", color = PitchBlack) }
        Button(
          onClick = {
            onCreate(home, away, kickoff, doors, venue, mapLink, capText.toIntOrNull() ?: 50, minText.toIntOrNull() ?: 20, feeText.toIntOrNull() ?: 0, inclusions, false)
            onDismiss()
          },
          colors = ButtonDefaults.buttonColors(containerColor = PitchBlack, contentColor = PureWhite),
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.weight(1f).testTag("publish_event_button"),
        ) { Text("Publish") }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RsvpSheet(
  event: ScreeningEvent,
  teams: List<Team>,
  defaultName: String,
  defaultPhone: String,
  onDismiss: () -> Unit,
  onSubmit: (name: String, phone: String, seats: Int, method: PaymentMethod) -> Unit,
) {
  var name by remember { mutableStateOf(defaultName) }
  var phone by remember { mutableStateOf(defaultPhone) }
  var seats by remember { mutableIntStateOf(1) }
  var method by remember { mutableStateOf(PaymentMethod.GATEWAY) }
  val available = (event.capacity - event.seatsTaken).coerceAtLeast(0)
  val willWaitlist = seats > available

  ModalBottomSheet(onDismissRequest = onDismiss, containerColor = PureWhite) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(event.matchTitle, style = MaterialTheme.typography.headlineMedium, color = PitchBlack)
      Text("${event.kickoffLabel} · ${event.venueName}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      OutlinedTextField(name, { name = it }, label = { Text("Full name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(phone, { phone = it }, label = { Text("Phone number (visible only to organiser)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Seats (self + guests)", style = MaterialTheme.typography.titleSmall, color = PitchBlack)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          FilledTonalIconButton(onClick = { seats = (seats - 1).coerceAtLeast(1) }) { Icon(Icons.Outlined.Remove, "Fewer seats") }
          Text("$seats", style = MaterialTheme.typography.titleLarge, color = PitchBlack)
          FilledTonalIconButton(onClick = { seats = (seats + 1).coerceAtMost(10) }) { Icon(Icons.Outlined.Add, "More seats") }
        }
      }
      if (!willWaitlist) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(PaymentMethod.GATEWAY, PaymentMethod.UPI_MANUAL).forEach { opt ->
            val selected = method == opt
            Surface(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .clickable { method = opt },
              shape = RoundedCornerShape(16.dp),
              color = if (selected) VioletSoft else SurfacePill,
              border = BorderStroke(1.dp, if (selected) VioletPrimary else CardBorder),
            ) {
              Text(
                text = if (opt == PaymentMethod.GATEWAY) "Pay online" else "Manual UPI",
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) VioletDeep else PitchBlack,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        }
      } else {
        Surface(shape = RoundedCornerShape(14.dp), color = TangerineSoft, modifier = Modifier.fillMaxWidth()) {
          Text(
            "Only $available seat(s) left — you'll be added to the waitlist with auto-promotion.",
            style = MaterialTheme.typography.bodySmall,
            color = TangerineDeep,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
      Text(event.refundPolicy, style = MaterialTheme.typography.labelSmall, color = TextMuted)
      Button(
        onClick = {
          onSubmit(name.ifBlank { "Fan" }, phone, seats, method)
          onDismiss()
        },
        colors = ButtonDefaults.buttonColors(containerColor = PitchBlack, contentColor = PureWhite),
        shape = RoundedCornerShape(26.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("confirm_rsvp_button"),
      ) {
        Text(if (willWaitlist) "Join waitlist ($seats seat)" else "Confirm RSVP · ₹${seats * event.feeInr}")
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalkInSheet(
  event: ScreeningEvent,
  onDismiss: () -> Unit,
  onSubmit: (name: String, phone: String, seats: Int, method: PaymentMethod) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var seats by remember { mutableIntStateOf(1) }
  var method by remember { mutableStateOf(PaymentMethod.DOOR_UPI) }

  ModalBottomSheet(onDismissRequest = onDismiss, containerColor = PureWhite) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("Walk-in door entry", style = MaterialTheme.typography.headlineMedium, color = PitchBlack)
      OutlinedTextField(name, { name = it }, label = { Text("Guest name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(phone, { phone = it }, label = { Text("Phone (optional)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Seats", style = MaterialTheme.typography.titleSmall, color = PitchBlack)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilledTonalIconButton(onClick = { seats = (seats - 1).coerceAtLeast(1) }) { Icon(Icons.Outlined.Remove, "Minus") }
          Text("$seats", style = MaterialTheme.typography.titleLarge)
          FilledTonalIconButton(onClick = { seats = (seats + 1).coerceAtMost(10) }) { Icon(Icons.Outlined.Add, "Plus") }
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(PaymentMethod.DOOR_UPI, PaymentMethod.DOOR_CASH).forEach { opt ->
          val active = method == opt
          Surface(
            modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { method = opt },
            shape = RoundedCornerShape(16.dp),
            color = if (active) EmeraldSoft else SurfacePill,
            border = BorderStroke(1.dp, if (active) EmeraldPrimary else CardBorder),
          ) {
            Text(opt.label, style = MaterialTheme.typography.labelLarge, color = if (active) EmeraldDeep else PitchBlack, modifier = Modifier.padding(12.dp))
          }
        }
      }
      Button(
        onClick = {
          onSubmit(name.ifBlank { "Walk-in guest" }, phone, seats, method)
          onDismiss()
        },
        colors = ButtonDefaults.buttonColors(containerColor = PitchBlack, contentColor = PureWhite),
        shape = RoundedCornerShape(26.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp),
      ) {
        Text("Admit & record ₹${seats * event.feeInr}")
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleProfileSheet(
  profile: UserProfile?,
  currentRole: UserRole,
  hideAmounts: Boolean,
  onToggleHideAmounts: () -> Unit,
  onSwitchRole: (UserRole) -> Unit,
  onSaveProfile: (name: String, phone: String, city: String, team: String, consent: Boolean) -> Unit,
  onDeleteAccount: () -> Unit,
  onSignOut: () -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember(profile) { mutableStateOf(profile?.displayName.orEmpty()) }
  var phone by remember(profile) { mutableStateOf(profile?.phone.orEmpty()) }
  var city by remember(profile) { mutableStateOf(profile?.city ?: "Mumbai") }
  var team by remember(profile) { mutableStateOf(profile?.supportedTeam ?: "Arsenal") }
  var consent by remember(profile) { mutableStateOf(profile?.consentAccepted ?: true) }
  var confirmDelete by remember { mutableStateOf(false) }

  ModalBottomSheet(onDismissRequest = onDismiss, containerColor = PureWhite) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text("Fanzone profile & settings", style = MaterialTheme.typography.headlineMedium, color = PitchBlack)
      Text("Switch active workspace view", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        UserRole.entries.forEach { r ->
          val active = currentRole == r
          Surface(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(14.dp))
              .clickable { onSwitchRole(r) },
            shape = RoundedCornerShape(14.dp),
            color = if (active) PitchBlack else SurfacePill,
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
              Text(r.label, style = MaterialTheme.typography.labelSmall, color = if (active) PureWhite else PitchBlack)
            }
          }
        }
      }
      HorizontalDivider(color = CardBorder)
      OutlinedTextField(name, { name = it }, label = { Text("Display name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(phone, { phone = it }, label = { Text("Contact phone") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(city, { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(team, { team = it }, label = { Text("Club supported") }, singleLine = true, modifier = Modifier.weight(1f))
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Hide collection amounts", style = MaterialTheme.typography.bodySmall, color = PitchCharcoal, modifier = Modifier.weight(1f))
        Switch(checked = hideAmounts, onCheckedChange = { onToggleHideAmounts() })
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Consent to store matchday profile", style = MaterialTheme.typography.bodySmall, color = PitchCharcoal, modifier = Modifier.weight(1f))
        Switch(checked = consent, onCheckedChange = { consent = it })
      }
      Button(
        onClick = {
          onSaveProfile(name, phone, city, team, consent)
          onDismiss()
        },
        colors = ButtonDefaults.buttonColors(containerColor = PitchBlack, contentColor = PureWhite),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
      ) { Text("Save profile") }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
          onClick = { confirmDelete = true },
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.weight(1f),
        ) { Text("Delete data", color = DangerRed) }
        OutlinedButton(
          onClick = {
            onSignOut()
            onDismiss()
          },
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.weight(1f),
        ) { Text("Sign out", color = PitchBlack) }
      }
      if (confirmDelete) {
        Surface(shape = RoundedCornerShape(14.dp), color = DangerSoft, modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              "Deleting your account removes personal name/phone details while preserving anonymous payment and check-in totals.",
              style = MaterialTheme.typography.bodySmall,
              color = DangerRed,
            )
            Button(
              onClick = {
                confirmDelete = false
                onDeleteAccount()
                onDismiss()
              },
              colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = PureWhite),
            ) { Text("Confirm delete") }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
  notifications: List<NotificationItem>,
  onMarkRead: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  ModalBottomSheet(onDismissRequest = onDismiss, containerColor = PureWhite) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text("Notifications", style = MaterialTheme.typography.headlineMedium, color = PitchBlack)
      if (notifications.isEmpty()) {
        Text("You're all caught up on matchday alerts.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
      } else {
        notifications.forEach { n ->
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable { onMarkRead(n.id) },
            shape = RoundedCornerShape(16.dp),
            color = if (n.readFlag) SurfaceSubtle else VioletSoft,
            border = BorderStroke(1.dp, CardBorder),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(n.title, style = MaterialTheme.typography.titleSmall, color = PitchBlack, modifier = Modifier.weight(1f))
                StatusPill(n.kind, PureWhite, VioletDeep)
              }
              Spacer(Modifier.height(4.dp))
              Text(n.message, style = MaterialTheme.typography.bodySmall, color = PitchCharcoal)
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPlayerSheet(
  onDismiss: () -> Unit,
  onAdd: (name: String, number: Int, position: String, team: String) -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var number by remember { mutableStateOf("10") }
  var position by remember { mutableStateOf("FW") }
  var team by remember { mutableStateOf("Arsenal") }
  ModalBottomSheet(onDismissRequest = onDismiss, containerColor = PureWhite) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text("Add player to ballot", style = MaterialTheme.typography.headlineMedium, color = PitchBlack)
      OutlinedTextField(name, { name = it }, label = { Text("Player name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(number, { number = it }, label = { Text("No.") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(position, { position = it }, label = { Text("Pos") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(team, { team = it }, label = { Text("Team") }, singleLine = true, modifier = Modifier.weight(1f))
      }
      Button(
        onClick = {
          if (name.isNotBlank()) onAdd(name, number.toIntOrNull() ?: 9, position, team)
          onDismiss()
        },
        colors = ButtonDefaults.buttonColors(containerColor = PitchBlack, contentColor = PureWhite),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
      ) { Text("Add player") }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditClubSheet(
  club: Club,
  onDismiss: () -> Unit,
  onSave: (name: String, city: String, team: String, desc: String, crestUri: String, vols: Int) -> Unit,
) {
  var name by remember { mutableStateOf(club.name) }
  var city by remember { mutableStateOf(club.city) }
  var team by remember { mutableStateOf(club.supportedTeam) }
  var desc by remember { mutableStateOf(club.description) }
  var crestUri by remember { mutableStateOf(club.crestUri) }
  var vols by remember { mutableStateOf(club.volunteerCount.toString()) }

  val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) crestUri = uri.toString()
  }

  ModalBottomSheet(onDismissRequest = onDismiss, containerColor = PureWhite) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text("Edit club profile", style = MaterialTheme.typography.headlineMedium, color = PitchBlack)
      OutlinedButton(
        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        shape = RoundedCornerShape(20.dp),
      ) {
        Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (crestUri.isBlank()) "Pick club crest" else "Crest selected · Change")
      }
      OutlinedTextField(name, { name = it }, label = { Text("Club name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(city, { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(team, { team = it }, label = { Text("Supported team") }, singleLine = true, modifier = Modifier.weight(1f))
      }
      OutlinedTextField(desc, { desc = it }, label = { Text("About") }, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(vols, { vols = it }, label = { Text("Volunteer count") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
      Button(
        onClick = {
          onSave(name, city, team, desc, crestUri, vols.toIntOrNull() ?: 1)
          onDismiss()
        },
        colors = ButtonDefaults.buttonColors(containerColor = PitchBlack, contentColor = PureWhite),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
      ) { Text("Save club") }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingRequestSheet(
  venue: Venue,
  onDismiss: () -> Unit,
  onSend: (dateLabel: String, headcount: Int, note: String) -> Unit,
) {
  var dateLabel by remember { mutableStateOf("Sun, 10 Jan · 20:00") }
  var headcount by remember { mutableStateOf("55") }
  var note by remember { mutableStateOf("Need 4K projector + stadium sound feed") }

  ModalBottomSheet(onDismissRequest = onDismiss, containerColor = PureWhite) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text("Book ${venue.name}", style = MaterialTheme.typography.headlineMedium, color = PitchBlack)
      OutlinedTextField(dateLabel, { dateLabel = it }, label = { Text("Match date & time") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(headcount, { headcount = it }, label = { Text("Expected headcount") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(note, { note = it }, label = { Text("AV / seating notes") }, modifier = Modifier.fillMaxWidth())
      Button(
        onClick = {
          onSend(dateLabel, headcount.toIntOrNull() ?: 40, note)
          onDismiss()
        },
        colors = ButtonDefaults.buttonColors(containerColor = PitchBlack, contentColor = PureWhite),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
      ) { Text("Send booking request") }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportPhotoSheet(
  photo: MatchPhoto,
  onDismiss: () -> Unit,
  onReport: (String) -> Unit,
) {
  var reason by remember { mutableStateOf("Off-topic or inappropriate content") }
  ModalBottomSheet(onDismissRequest = onDismiss, containerColor = PureWhite) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text("Report photo", style = MaterialTheme.typography.headlineMedium, color = PitchBlack)
      Text("\"${photo.caption}\" by ${photo.uploaderName}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
      OutlinedTextField(reason, { reason = it }, label = { Text("Reason") }, modifier = Modifier.fillMaxWidth())
      Button(
        onClick = {
          onReport(reason)
          onDismiss()
        },
        colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = PureWhite),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth(),
      ) { Text("Submit report") }
    }
  }
}
