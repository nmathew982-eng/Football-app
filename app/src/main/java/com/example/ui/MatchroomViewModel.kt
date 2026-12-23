package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class MatchroomFeedback(
  val message: String,
  val isError: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MatchroomViewModel(
  private val repository: MatchroomRepository?,
  private val demoStore: MatchroomDemoStore?,
  val currentUserId: String,
  private val initialDisplayName: String,
  private val initialEmail: String,
) : ViewModel() {

  val isDemoMode: Boolean = demoStore != null

  private val _selectedEventId = MutableStateFlow<String?>(null)
  val selectedEventId: StateFlow<String?> = _selectedEventId.asStateFlow()

  private val _offlineCheckInMode = MutableStateFlow(false)
  val offlineCheckInMode: StateFlow<Boolean> = _offlineCheckInMode.asStateFlow()

  private val _hideAmounts = MutableStateFlow(false)
  val hideAmounts: StateFlow<Boolean> = _hideAmounts.asStateFlow()

  private val _feedback = MutableStateFlow<MatchroomFeedback?>(null)
  val feedback: StateFlow<MatchroomFeedback?> = _feedback.asStateFlow()

  private val _isBootstrapping = MutableStateFlow(repository != null)
  val isBootstrapping: StateFlow<Boolean> = _isBootstrapping.asStateFlow()

  init {
    if (repository != null) {
      viewModelScope.launch {
        repository.ensureUserProfile(currentUserId, initialDisplayName, initialEmail)
        repository.seedStarterWorkspaceIfEmpty(currentUserId, initialDisplayName.ifBlank { "Aarav Nair" })
        _isBootstrapping.value = false
      }
    }
  }

  private fun <T> Flow<T>.asSafeState(initial: T, label: String): StateFlow<T> =
    catch { error ->
      val fsError = generateSequence(error) { it.cause }
        .firstOrNull { it !is CancellationException }
      if (fsError == null && error is CancellationException) throw error
      _feedback.value = MatchroomFeedback(
        friendlyFirestoreMessage(fsError ?: error, "Couldn't load $label"),
        isError = true,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000L),
      initialValue = initial,
    )

  val profile: StateFlow<UserProfile?> =
    (demoStore?.profile ?: repository!!.observeUserProfile(currentUserId))
      .asSafeState(demoStore?.profile?.value, "profile")

  val currentRole: StateFlow<UserRole> =
    profile.map { safeEnum(it?.role, UserRole.ORGANISER) }
      .stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        safeEnum(demoStore?.profile?.value?.role, UserRole.ORGANISER),
      )

  val clubs: StateFlow<List<Club>> =
    (demoStore?.clubs ?: combine(
      repository!!.observeApprovedClubs().onStart { emit(emptyList()) },
      repository.observeMyClubs(currentUserId).onStart { emit(emptyList()) },
    ) { approved, mine -> (approved + mine).distinctBy { it.id } })
      .asSafeState(demoStore?.clubs?.value.orEmpty(), "clubs")

  val events: StateFlow<List<ScreeningEvent>> =
    (demoStore?.events ?: combine(
      repository!!.observePublicEvents().onStart { emit(emptyList()) },
      repository.observeMyEvents(currentUserId).onStart { emit(emptyList()) },
    ) { pub, mine ->
      (pub + mine).distinctBy { it.id }.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }).asSafeState(demoStore?.events?.value.orEmpty(), "screenings")

  val activeEvent: StateFlow<ScreeningEvent?> =
    combine(events, _selectedEventId) { list, selectedId ->
      list.firstOrNull { it.id == selectedId } ?: list.firstOrNull()
    }.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000L),
      demoStore?.events?.value?.firstOrNull(),
    )

  val notifications: StateFlow<List<NotificationItem>> =
    (demoStore?.notifications ?: repository!!.observeNotifications(currentUserId))
      .asSafeState(demoStore?.notifications?.value.orEmpty(), "notifications")

  val badges: StateFlow<List<LoyaltyBadge>> =
    (demoStore?.badges ?: repository!!.observeBadges(currentUserId))
      .asSafeState(demoStore?.badges?.value.orEmpty(), "badges")

  val venues: StateFlow<List<Venue>> =
    (demoStore?.venues ?: repository!!.observeApprovedVenues())
      .asSafeState(demoStore?.venues?.value.orEmpty(), "venues")

  val bookingRequests: StateFlow<List<BookingRequest>> =
    (demoStore?.bookingRequests ?: repository!!.observeBookingRequests(currentUserId))
      .asSafeState(demoStore?.bookingRequests?.value.orEmpty(), "booking requests")

  val teams: StateFlow<List<Team>> =
    (demoStore?.teams ?: MutableStateFlow(defaultFanzoneTeams()))
      .asSafeState(defaultFanzoneTeams(), "teams")

  val fixtures: StateFlow<List<Fixture>> =
    (demoStore?.fixtures ?: MutableStateFlow(defaultFanzoneFixtures()))
      .asSafeState(defaultFanzoneFixtures(), "fixtures")

  private val _localRatings = MutableStateFlow<Map<String, Int>>(emptyMap())
  val localRatings: StateFlow<Map<String, Int>> = _localRatings.asStateFlow()

  val activeRsvps: StateFlow<List<Rsvp>> =
    activeEvent
      .flatMapLatest { ev ->
        when {
          ev == null -> flowOf(emptyList())
          demoStore != null -> demoStore.rsvpsFlow(ev.id)
          else -> repository!!.observeEventRsvps(ev.id, ev.ownerId)
        }
      }
      .asSafeState(emptyList(), "RSVPs")

  val activeCheckIns: StateFlow<List<CheckInLog>> =
    activeEvent
      .flatMapLatest { ev ->
        when {
          ev == null -> flowOf(emptyList())
          demoStore != null -> demoStore.checkInsFlow(ev.id)
          ev.ownerId != currentUserId -> flowOf(emptyList())
          else -> repository!!.observeCheckIns(ev.id, ev.ownerId)
        }
      }
      .asSafeState(emptyList(), "check-ins")

  val activePlayers: StateFlow<List<Player>> =
    activeEvent
      .flatMapLatest { ev ->
        when {
          ev == null -> flowOf(emptyList())
          demoStore != null -> demoStore.playersFlow(ev.id)
          else -> repository!!.observePlayers(ev.id)
        }
      }
      .asSafeState(emptyList(), "players")

  val activePredictions: StateFlow<List<Prediction>> =
    activeEvent
      .flatMapLatest { ev ->
        when {
          ev == null -> flowOf(emptyList())
          demoStore != null -> demoStore.predictionsFlow(ev.id)
          else -> repository!!.observePredictions(ev.id)
        }
      }
      .asSafeState(emptyList(), "predictions")

  val activeVotes: StateFlow<List<PotmVote>> =
    activeEvent
      .flatMapLatest { ev ->
        when {
          ev == null -> flowOf(emptyList())
          demoStore != null -> demoStore.votesFlow(ev.id)
          else -> repository!!.observeVotes(ev.id)
        }
      }
      .asSafeState(emptyList(), "POTM votes")

  val activeRatings: StateFlow<List<ScreeningRating>> =
    activeEvent
      .flatMapLatest { ev ->
        when {
          ev == null -> flowOf(emptyList())
          demoStore != null -> demoStore.ratingsFlow(ev.id)
          else -> repository!!.observeRatings(ev.id)
        }
      }
      .asSafeState(emptyList(), "ratings")

  val activePhotos: StateFlow<List<MatchPhoto>> =
    activeEvent
      .flatMapLatest { ev ->
        when {
          ev == null -> flowOf(emptyList())
          demoStore != null -> demoStore.photosFlow(ev.id)
          else -> repository!!.observePhotos(ev.id)
        }
      }
      .asSafeState(emptyList(), "photos")

  // --- ACTIONS ---
  fun selectEvent(eventId: String) {
    _selectedEventId.value = eventId
  }

  fun toggleOfflineCheckInMode() {
    _offlineCheckInMode.value = !_offlineCheckInMode.value
    showInfo(
      if (_offlineCheckInMode.value) "Offline cache active · scans sync later"
      else "Live check-in sync active"
    )
  }

  fun toggleHideAmounts() {
    _hideAmounts.value = !_hideAmounts.value
  }

  fun clearFeedback() {
    _feedback.value = null
  }

  private fun showInfo(msg: String) {
    _feedback.value = MatchroomFeedback(msg, isError = false)
  }

  private fun showError(error: Throwable, fallback: String = "Action failed") {
    _feedback.value = MatchroomFeedback(friendlyFirestoreMessage(error, fallback), isError = true)
  }

  fun switchRole(role: UserRole) {
    if (demoStore != null) {
      demoStore.switchRole(role)
      showInfo("Switched to ${role.label} mode")
      return
    }
    viewModelScope.launch {
      repository!!.updateUserProfile(currentUserId, role = role.name)
        .onSuccess { showInfo("Switched view to ${role.label}") }
        .onFailure { showError(it) }
    }
  }

  fun saveProfile(name: String, phone: String, city: String, team: String, consent: Boolean) {
    if (demoStore != null) {
      demoStore.saveProfile(name, phone, city, team, consent)
      showInfo("Profile saved")
      return
    }
    viewModelScope.launch {
      repository!!.updateUserProfile(
        userId = currentUserId,
        displayName = name,
        phone = phone,
        city = city,
        supportedTeam = team,
        consentAccepted = consent,
      ).onSuccess { showInfo("Profile & privacy preferences saved") }
        .onFailure { showError(it) }
    }
  }

  fun deletePersonalData(onDeleted: () -> Unit) {
    if (demoStore != null) {
      demoStore.saveProfile("Deleted fan", "", "Mumbai", "Arsenal", false)
      showInfo("Demo personal details cleared. Totals preserved.")
      onDeleted()
      return
    }
    viewModelScope.launch {
      repository!!.deletePersonalDataAndProfile(currentUserId, events.value.map { it.id })
        .onSuccess {
          showInfo("Personal data deleted. Anonymous totals preserved.")
          onDeleted()
        }
        .onFailure { showError(it) }
    }
  }

  fun markNotificationRead(notifId: String) {
    if (demoStore != null) {
      demoStore.markNotificationRead(notifId)
      return
    }
    viewModelScope.launch {
      repository!!.markNotificationRead(currentUserId, notifId)
    }
  }

  fun createEvent(
    homeTeam: String,
    awayTeam: String,
    kickoffLabel: String,
    doorsOpenLabel: String,
    venueName: String,
    mapLink: String,
    capacity: Int,
    minHeadcount: Int,
    feeInr: Int,
    inclusions: String,
    isDraft: Boolean,
  ) {
    if (demoStore != null) {
      val id = demoStore.createEvent(homeTeam, awayTeam, kickoffLabel, doorsOpenLabel, venueName, mapLink, capacity, minHeadcount, feeInr, inclusions, isDraft)
      _selectedEventId.value = id
      showInfo(if (isDraft) "Draft screening saved" else "Screening published!")
      return
    }
    val club = clubs.value.firstOrNull()
    viewModelScope.launch {
      repository!!.createEvent(
        clubId = club?.id ?: "club_default",
        clubName = club?.name ?: "Bandra Gooners",
        city = club?.city ?: profile.value?.city ?: "Mumbai",
        supportedTeam = club?.supportedTeam ?: homeTeam,
        homeTeam = homeTeam.trim().ifBlank { "Home" },
        awayTeam = awayTeam.trim().ifBlank { "Away" },
        kickoffLabel = kickoffLabel.trim().ifBlank { "Sun, 3 Jan · 19:30" },
        doorsOpenLabel = doorsOpenLabel.trim().ifBlank { "Sun, 3 Jan · 18:30" },
        rsvpDeadlineLabel = "2h before kickoff",
        venueName = venueName.trim().ifBlank { "Pitchside Taproom" },
        mapLink = mapLink.trim(),
        capacity = capacity,
        minHeadcount = minHeadcount,
        feeInr = feeInr,
        inclusions = inclusions.trim().ifBlank { "1 beverage token + reserved seat" },
        state = if (isDraft) EventState.DRAFT.name else EventState.OPEN.name,
      ).onSuccess { newId ->
        _selectedEventId.value = newId
        showInfo(if (isDraft) "Draft screening saved" else "Screening published & ready to share!")
      }.onFailure { showError(it) }
    }
  }

  fun duplicateEvent(event: ScreeningEvent) {
    createEvent(
      homeTeam = event.homeTeam,
      awayTeam = event.awayTeam,
      kickoffLabel = "Next week · ${event.kickoffLabel.substringAfter("· ", "19:30")}",
      doorsOpenLabel = "Next week · ${event.doorsOpenLabel.substringAfter("· ", "18:30")}",
      venueName = event.venueName,
      mapLink = event.mapLink,
      capacity = event.capacity,
      minHeadcount = event.minHeadcount,
      feeInr = event.feeInr,
      inclusions = event.inclusions,
      isDraft = true,
    )
  }

  fun setEventState(event: ScreeningEvent, state: EventState, openPotm: Boolean? = null, lockKickoff: Boolean? = null) {
    if (demoStore != null) {
      demoStore.setEventState(event.id, state, openPotm, lockKickoff)
      showInfo(
        when {
          openPotm == true -> "Match ended · POTM vote is now open!"
          state == EventState.CANCELLED -> "Screening cancelled"
          else -> "Updated to ${state.label}"
        }
      )
      return
    }
    viewModelScope.launch {
      repository!!.updateEventState(event.id, state.name, potmOpen = openPotm, kickoffLocked = lockKickoff)
        .onSuccess {
          val msg = when {
            openPotm == true -> "Match ended · POTM vote is now open!"
            state == EventState.CANCELLED -> "Screening cancelled · Refunds queued"
            state == EventState.CONFIRMED -> "Screening confirmed!"
            else -> "Updated status to ${state.label}"
          }
          showInfo(msg)
        }
        .onFailure { showError(it) }
    }
  }

  fun createRsvp(
    event: ScreeningEvent,
    name: String,
    phone: String,
    seats: Int,
    method: PaymentMethod,
    walkIn: Boolean = false,
  ) {
    if (demoStore != null) {
      showInfo(demoStore.createRsvp(event, name, phone, seats, method, walkIn))
      return
    }
    viewModelScope.launch {
      repository!!.createRsvp(event, name, phone, seats, method, walkIn)
        .onSuccess {
          showInfo(
            when {
              walkIn -> "Walk-in admitted ($seats seat${if (seats > 1) "s" else ""}) · ${method.label}"
              seats > (event.capacity - event.seatsTaken) -> "Added to waitlist with auto-promotion"
              method == PaymentMethod.GATEWAY -> "Seat confirmed & QR pass issued!"
              else -> "Seat held (15m) · Pending UPI verification"
            }
          )
        }
        .onFailure { showError(it) }
    }
  }

  fun markRsvpPayment(event: ScreeningEvent, rsvp: Rsvp, status: PaymentStatus) {
    if (demoStore != null) {
      demoStore.markPayment(event.id, rsvp.id, status)
      showInfo("${rsvp.userName} marked ${status.label}")
      return
    }
    viewModelScope.launch {
      repository!!.updateRsvpPaymentStatus(event, rsvp, status)
        .onSuccess { showInfo("${rsvp.userName} marked ${status.label}") }
        .onFailure { showError(it) }
    }
  }

  fun cancelRsvp(event: ScreeningEvent, rsvp: Rsvp) {
    if (demoStore != null) {
      showInfo(demoStore.cancelRsvp(event, rsvp))
      return
    }
    viewModelScope.launch {
      repository!!.cancelRsvpAndPromoteWaitlist(event, rsvp, activeRsvps.value)
        .onSuccess { showInfo(it) }
        .onFailure { showError(it) }
    }
  }

  fun checkInRsvp(event: ScreeningEvent, rsvp: Rsvp, seatsToAdmit: Int, method: String = "SCAN") {
    if (demoStore != null) {
      val (msg, isErr) = demoStore.checkIn(event, rsvp, seatsToAdmit, method, _offlineCheckInMode.value)
      _feedback.value = MatchroomFeedback(msg, isError = isErr)
      return
    }
    viewModelScope.launch {
      repository!!.checkInGuests(event, rsvp, seatsToAdmit, method, _offlineCheckInMode.value)
        .onSuccess { msg ->
          _feedback.value = MatchroomFeedback(msg, isError = msg.startsWith("DUPLICATE"))
        }
        .onFailure { showError(it) }
    }
  }

  fun scanPassCode(event: ScreeningEvent, rawCode: String) {
    val clean = rawCode.trim().uppercase()
    val match = activeRsvps.value.firstOrNull {
      it.passCode.equals(clean, ignoreCase = true) || it.receiptCode.equals(clean, ignoreCase = true)
    }
    if (match == null) {
      _feedback.value = MatchroomFeedback("Pass '$clean' not found in event cache", isError = true)
      return
    }
    checkInRsvp(event, match, 1, method = "SCAN")
  }

  fun addPlayer(event: ScreeningEvent, name: String, number: Int, position: String, team: String) {
    if (demoStore != null) {
      demoStore.addPlayer(event.id, name, number, position, team)
      showInfo("Added $name to squad")
      return
    }
    viewModelScope.launch {
      repository!!.addPlayer(event, name, number, position, team)
        .onSuccess { showInfo("Added $name to POTM ballot") }
        .onFailure { showError(it) }
    }
  }

  fun ratePlayer(eventId: String, playerId: String, score: Int) {
    val clamped = score.coerceIn(1, 10)
    if (demoStore != null) {
      demoStore.ratePlayer(eventId, playerId, clamped)
      showInfo("Saved rating: $clamped / 10")
      return
    }
    _localRatings.update { it + (playerId to clamped) }
    showInfo("Saved rating: $clamped / 10")
  }

  fun submitPrediction(eventId: String, homeScore: Int, awayScore: Int) {
    if (demoStore != null) {
      demoStore.submitPrediction(eventId, homeScore, awayScore)
      showInfo("Prediction saved: $homeScore - $awayScore")
      return
    }
    val name = profile.value?.displayName ?: initialDisplayName.ifBlank { "Fan" }
    viewModelScope.launch {
      repository!!.submitPrediction(eventId, name, homeScore, awayScore)
        .onSuccess { showInfo("Prediction locked: $homeScore - $awayScore") }
        .onFailure { showError(it) }
    }
  }

  fun votePotm(eventId: String, player: Player) {
    if (demoStore != null) {
      demoStore.votePotm(eventId, player)
      showInfo("Voted ${player.name} as POTM!")
      return
    }
    val name = profile.value?.displayName ?: initialDisplayName.ifBlank { "Fan" }
    viewModelScope.launch {
      repository!!.votePotm(eventId, player, name)
        .onSuccess { showInfo("Voted ${player.name} as Player of the Match!") }
        .onFailure { showError(it) }
    }
  }

  fun submitRating(eventId: String, venue: Int, screen: Int, sound: Int, crowd: Int, note: String) {
    if (demoStore != null) {
      demoStore.submitRating(eventId, venue, screen, sound, crowd, note)
      showInfo("Thanks for rating!")
      return
    }
    val name = profile.value?.displayName ?: initialDisplayName.ifBlank { "Fan" }
    viewModelScope.launch {
      repository!!.submitRating(eventId, name, venue, screen, sound, crowd, note)
        .onSuccess { showInfo("Thanks for rating the screening!") }
        .onFailure { showError(it) }
    }
  }

  fun uploadPhoto(event: ScreeningEvent, caption: String, imageUri: String, colorHex: String) {
    if (demoStore != null) {
      demoStore.uploadPhoto(event.id, caption, imageUri, colorHex)
      showInfo("Added to photo wall")
      return
    }
    val name = profile.value?.displayName ?: initialDisplayName.ifBlank { "Fan" }
    viewModelScope.launch {
      repository!!.uploadPhoto(event, name, caption, imageUri, colorHex)
        .onSuccess { showInfo("Photo added to matchday wall") }
        .onFailure { showError(it) }
    }
  }

  fun reportPhoto(eventId: String, photoId: String, reason: String) {
    if (demoStore != null) {
      demoStore.reportPhoto(eventId, photoId, reason)
      showInfo("Flagged for moderation")
      return
    }
    viewModelScope.launch {
      repository!!.reportPhoto(eventId, photoId, reason)
        .onSuccess { showInfo("Report submitted for moderation") }
        .onFailure { showError(it) }
    }
  }

  fun moderatePhoto(eventId: String, photoId: String, remove: Boolean) {
    if (demoStore != null) {
      demoStore.moderatePhoto(eventId, photoId, remove)
      showInfo(if (remove) "Photo removed" else "Photo kept")
      return
    }
    viewModelScope.launch {
      repository!!.moderatePhoto(eventId, photoId, remove)
        .onSuccess { showInfo(if (remove) "Photo removed from wall" else "Photo approved") }
        .onFailure { showError(it) }
    }
  }

  fun saveClub(club: Club, name: String, city: String, team: String, desc: String, crestUri: String, vols: Int) {
    if (demoStore != null) {
      demoStore.updateClub(club.id, name, city, team, desc, crestUri, vols)
      showInfo("Club updated")
      return
    }
    viewModelScope.launch {
      repository!!.updateClub(club.id, name, city, team, desc, crestUri, vols)
        .onSuccess { showInfo("Club profile updated") }
        .onFailure { showError(it) }
    }
  }

  fun sendBookingRequest(venue: Venue, dateLabel: String, headcount: Int, note: String) {
    if (demoStore != null) {
      demoStore.sendBooking(venue, dateLabel, headcount, note)
      showInfo("Booking request sent to ${venue.name}")
      return
    }
    val club = clubs.value.firstOrNull() ?: return
    viewModelScope.launch {
      repository!!.sendBookingRequest(club, venue, dateLabel, headcount, note)
        .onSuccess { showInfo("Booking request sent to ${venue.name}") }
        .onFailure { showError(it) }
    }
  }

  fun respondBookingRequest(requestId: String, status: BookingStatus) {
    if (demoStore != null) {
      demoStore.respondBooking(requestId, status)
      showInfo("Request ${status.label.lowercase()}")
      return
    }
    viewModelScope.launch {
      repository!!.updateBookingStatus(requestId, status)
        .onSuccess { showInfo("Booking request ${status.label.lowercase()}") }
        .onFailure { showError(it) }
    }
  }

  fun buildWhatsAppShareText(event: ScreeningEvent): String {
    val needed = (event.minHeadcount - event.seatsTaken).coerceAtLeast(0)
    return buildString {
      appendLine("⚽ ${event.matchTitle} — ${event.clubName}")
      appendLine("📅 Kickoff: ${event.kickoffLabel}")
      appendLine("🚪 Doors: ${event.doorsOpenLabel}")
      appendLine("📍 ${event.venueName}, ${event.city}")
      appendLine("🎟️ Seats: ${event.seatsTaken}/${event.capacity} (${if (needed == 0) "Confirmed!" else "$needed more needed"})")
      appendLine("💰 Entry: ₹${event.feeInr} · Includes: ${event.inclusions}")
      if (event.mapLink.isNotBlank()) appendLine("🗺️ ${event.mapLink}")
      append("RSVP & get your QR pass on Fanzone: https://fanzone.app/e/${event.id}")
    }
  }

  fun buildCsvExport(event: ScreeningEvent, rsvps: List<Rsvp>): String {
    val header = "Name,Phone,Seats,CheckedIn,PaymentMethod,PaymentStatus,AmountINR,Receipt,PassCode,WalkIn"
    val rows = rsvps.map {
      listOf(
        it.userName.replace(",", " "),
        it.userPhone,
        it.seatCount,
        it.checkedInCount,
        it.paymentMethod,
        it.paymentStatus,
        it.amountPaid,
        it.receiptCode,
        it.passCode,
        it.walkInFlag,
      ).joinToString(",")
    }
    return (listOf("# ${event.matchTitle} (${event.clubName})", header) + rows).joinToString("\n")
  }
}
