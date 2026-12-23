package com.example.data

import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * In-memory reactive store backing Demo/Guest onboarding mode so every screening,
 * RSVP, waitlist promotion, QR pass, door check-in, payment, prediction, POTM vote,
 * rating, photo, club, and venue flow works instantaneously with zero login required.
 */
class MatchroomDemoStore(
  val demoUserId: String = "demo_fan_01",
  initialName: String = "Aarav Nair",
  initialPhone: String = "+91 98201 12233",
  initialCity: String = "Mumbai",
  initialRole: UserRole = UserRole.ORGANISER,
) {
  private fun code(prefix: String): String =
    "$prefix-${UUID.randomUUID().toString().replace("-", "").take(5).uppercase()}"

  private val nowTs = Timestamp.now()

  val profile = MutableStateFlow(
    UserProfile(
      id = demoUserId,
      userId = demoUserId,
      displayName = initialName.ifBlank { "Aarav Nair" },
      email = "demo@fanzone.app",
      phone = initialPhone,
      city = initialCity.ifBlank { "Mumbai" },
      supportedTeam = "Arsenal",
      role = initialRole.name,
      consentAccepted = true,
      matchesAttended = 11,
      clubsJoined = 2,
      streakCount = 5,
      createdAt = nowTs,
      updatedAt = nowTs,
    )
  )

  /**
   * Single teams table with id, name, shortName, primaryColorHex, and crestUrl.
   * crestUrl stays empty in demo mode so TeamCrest renders crisp fallback monograms
   * until a real storage bucket or licensed sports data API URL is configured.
   */
  val teams = MutableStateFlow(
    defaultFanzoneTeams()
  )

  val fixtures = MutableStateFlow(
    defaultFanzoneFixtures()
  )

  val clubs = MutableStateFlow(
    listOf(
      Club(
        id = "club_bandra",
        ownerId = demoUserId,
        name = "Bandra Gooners",
        city = "Mumbai",
        supportedTeam = "Arsenal",
        description = "Official-style supporter screenings with 4K projection, pre-match quizzes, and chant nights in Bandra West.",
        crestColorHex = "#854DFF",
        organiserLabel = "Aarav Nair · Mira Kulkarni",
        volunteerCount = 4,
        status = ApprovalStatus.APPROVED.name,
        createdAt = nowTs,
        updatedAt = nowTs,
      ),
      Club(
        id = "club_indiranagar",
        ownerId = "other_org",
        name = "Bengaluru Kopites",
        city = "Bengaluru",
        supportedTeam = "Liverpool",
        description = "Weekend Premier League and UCL screenings on a 200-inch wall with stadium audio.",
        crestColorHex = "#00B15A",
        organiserLabel = "Vikram Rao",
        volunteerCount = 3,
        status = ApprovalStatus.APPROVED.name,
        createdAt = nowTs,
        updatedAt = nowTs,
      ),
    )
  )

  val venues = MutableStateFlow(
    listOf(
      Venue(
        id = "venue_pitchside",
        ownerId = demoUserId,
        name = "Pitchside Taproom",
        city = "Mumbai",
        address = "Linking Road, Bandra West, Mumbai",
        mapLink = "https://maps.google.com/?q=Bandra+West+Mumbai",
        capacity = 70,
        amenities = "4K 180\" Screen · Surround Audio · Commentary Feed · F&B",
        avgRating = 4.8,
        status = ApprovalStatus.APPROVED.name,
      ),
      Venue(
        id = "venue_dribble",
        ownerId = demoUserId,
        name = "Dribble Lounge Indiranagar",
        city = "Bengaluru",
        address = "100 Feet Road, Indiranagar, Bengaluru",
        mapLink = "https://maps.google.com/?q=Indiranagar+Bengaluru",
        capacity = 90,
        amenities = "Dual OLED Walls · Stadium Acoustics · Rooftop Tier",
        avgRating = 4.6,
        status = ApprovalStatus.APPROVED.name,
      ),
      Venue(
        id = "venue_box",
        ownerId = "venue_owner_3",
        name = "Extra Time Courtyard",
        city = "Pune",
        address = "Koregaon Park, Lane 7, Pune",
        mapLink = "https://maps.google.com/?q=Koregaon+Park+Pune",
        capacity = 110,
        amenities = "Open-air Laser Projector · Covered Seating · Live DJ",
        avgRating = 4.7,
        status = ApprovalStatus.APPROVED.name,
      ),
    )
  )

  val events = MutableStateFlow(
    listOf(
      ScreeningEvent(
        id = "ev_derby",
        ownerId = demoUserId,
        clubId = "club_bandra",
        clubName = "Bandra Gooners",
        city = "Mumbai",
        supportedTeam = "Arsenal",
        matchTitle = "Arsenal vs Spurs",
        homeTeam = "Arsenal",
        awayTeam = "Spurs",
        homeTeamId = "arsenal",
        awayTeamId = "spurs",
        competition = "Premier League",
        distanceLabel = "1.8 km",
        homeScore = 2,
        awayScore = 1,
        kickoffLabel = "Sun, 27 Dec · 19:30",
        doorsOpenLabel = "Sun, 27 Dec · 18:30",
        rsvpDeadlineLabel = "Sun, 27 Dec · 17:00",
        venueName = "Pitchside Taproom",
        mapLink = "https://maps.google.com/?q=Bandra+West+Mumbai",
        capacity = 60,
        minHeadcount = 30,
        feeInr = 450,
        inclusions = "1 beverage token + reserved seat + quiz",
        refundPolicy = "Full refund before doors open. Gateway fees borne by club on postponement.",
        state = EventState.CONFIRMED.name,
        visibility = "PUBLIC",
        potmOpen = true,
        kickoffLocked = false,
        seatsTaken = 42,
        totalCollected = 15750,
        totalCheckedIn = 26,
        staffUids = listOf(demoUserId),
        createdAt = nowTs,
        updatedAt = nowTs,
      ),
      ScreeningEvent(
        id = "ev_ucl",
        ownerId = demoUserId,
        clubId = "club_bandra",
        clubName = "Bandra Gooners",
        city = "Mumbai",
        supportedTeam = "Arsenal",
        matchTitle = "Arsenal vs Bayern",
        homeTeam = "Arsenal",
        awayTeam = "Bayern",
        homeTeamId = "arsenal",
        awayTeamId = "bayern",
        competition = "Champions League",
        distanceLabel = "1.8 km",
        homeScore = 0,
        awayScore = 0,
        kickoffLabel = "Wed, 30 Dec · 01:30",
        doorsOpenLabel = "Wed, 30 Dec · 00:45",
        rsvpDeadlineLabel = "Tue, 29 Dec · 22:00",
        venueName = "Pitchside Taproom",
        mapLink = "https://maps.google.com/?q=Bandra+West+Mumbai",
        capacity = 45,
        minHeadcount = 25,
        feeInr = 350,
        inclusions = "Midnight coffee bar + snacks voucher",
        refundPolicy = "Full refund if minimum headcount isn't met.",
        state = EventState.OPEN.name,
        visibility = "PUBLIC",
        potmOpen = false,
        kickoffLocked = false,
        seatsTaken = 19,
        totalCollected = 5600,
        totalCheckedIn = 0,
        staffUids = listOf(demoUserId),
        createdAt = nowTs,
        updatedAt = nowTs,
      ),
      ScreeningEvent(
        id = "ev_elclasico",
        ownerId = "other_org",
        clubId = "club_indiranagar",
        clubName = "Bengaluru Kopites",
        city = "Bengaluru",
        supportedTeam = "Liverpool",
        matchTitle = "Liverpool vs Man City",
        homeTeam = "Liverpool",
        awayTeam = "Man City",
        homeTeamId = "liverpool",
        awayTeamId = "mancity",
        competition = "Premier League",
        distanceLabel = "3.2 km",
        homeScore = 3,
        awayScore = 2,
        kickoffLabel = "Sat, 19 Dec · 22:30",
        doorsOpenLabel = "Sat, 19 Dec · 21:30",
        rsvpDeadlineLabel = "Sat, 19 Dec · 20:00",
        venueName = "Dribble Lounge Indiranagar",
        mapLink = "https://maps.google.com/?q=Indiranagar+Bengaluru",
        capacity = 80,
        minHeadcount = 40,
        feeInr = 500,
        inclusions = "Reserved table + pint voucher",
        state = EventState.COMPLETED.name,
        visibility = "PUBLIC",
        potmOpen = true,
        kickoffLocked = true,
        seatsTaken = 78,
        totalCollected = 39000,
        totalCheckedIn = 71,
        staffUids = listOf(demoUserId),
        createdAt = nowTs,
        updatedAt = nowTs,
      ),
    )
  )

  val rsvpsByEvent = MutableStateFlow<Map<String, List<Rsvp>>>(
    mapOf(
      "ev_derby" to listOf(
        Rsvp("r1", demoUserId, "ev_derby", demoUserId, listOf(demoUserId), "Aarav Nair", "+91 98201 12233", 3, 1, "GATEWAY", "PAID", 1350, "RCP-101", "FZ-DRB101", false, 0L, nowTs, nowTs),
        Rsvp("r2", "u2", "ev_derby", demoUserId, listOf(demoUserId), "Rohan Mehta", "+91 98112 23344", 2, 2, "UPI_MANUAL", "PAID", 900, "RCP-102", "FZ-DRB102", false, 0L, nowTs, nowTs),
        Rsvp("r3", "u3", "ev_derby", demoUserId, listOf(demoUserId), "Kavya Rao", "+91 99304 45566", 2, 0, "UPI_MANUAL", "PENDING", 900, "RCP-103", "FZ-DRB103", false, System.currentTimeMillis() + 900000L, nowTs, nowTs),
        Rsvp("r4", "u4", "ev_derby", demoUserId, listOf(demoUserId), "Dev Sharma", "+91 98457 78899", 2, 2, "GATEWAY", "PAID", 900, "RCP-104", "FZ-DRB104", false, 0L, nowTs, nowTs),
        Rsvp("r5", "u5", "ev_derby", demoUserId, listOf(demoUserId), "Mira Kulkarni", "+91 98209 33112", 1, 1, "DOOR_UPI", "PAID", 450, "RCP-105", "FZ-DRB105", true, 0L, nowTs, nowTs),
        Rsvp("r6", "u6", "ev_derby", demoUserId, listOf(demoUserId), "Zoya Khan", "+91 97651 12299", 1, 0, "UPI_MANUAL", "WAITLISTED", 0, "RCP-106", "FZ-DRB106", false, 0L, nowTs, nowTs),
      ),
      "ev_ucl" to listOf(
        Rsvp("r7", demoUserId, "ev_ucl", demoUserId, listOf(demoUserId), "Aarav Nair", "+91 98201 12233", 2, 0, "GATEWAY", "PAID", 700, "RCP-201", "FZ-UCL201", false, 0L, nowTs, nowTs),
        Rsvp("r8", "u7", "ev_ucl", demoUserId, listOf(demoUserId), "Neil Verma", "+91 99110 88221", 2, 0, "UPI_MANUAL", "PENDING", 700, "RCP-202", "FZ-UCL202", false, System.currentTimeMillis() + 900000L, nowTs, nowTs),
      ),
    )
  )

  val checkInsByEvent = MutableStateFlow<Map<String, List<CheckInLog>>>(
    mapOf(
      "ev_derby" to listOf(
        CheckInLog("c1", "ev_derby", demoUserId, listOf(demoUserId), "r2", "Rohan Mehta", "FZ-DRB102", 2, "SCAN", "SUCCESS", false, demoUserId, nowTs),
        CheckInLog("c2", "ev_derby", demoUserId, listOf(demoUserId), "r1", "Aarav Nair", "FZ-DRB101", 1, "SCAN", "SUCCESS", true, demoUserId, nowTs),
        CheckInLog("c3", "ev_derby", demoUserId, listOf(demoUserId), "r5", "Mira Kulkarni", "FZ-DRB105", 1, "WALK_IN", "SUCCESS", false, demoUserId, nowTs),
      )
    )
  )

  val playersByEvent = MutableStateFlow<Map<String, List<Player>>>(
    mapOf(
      "ev_derby" to listOf(
        Player("p1", "ev_derby", demoUserId, "Bukayo Saka", 7, "RW", "Arsenal", "arsenal", "", "#EF0107", 24, 184.8, 21, 9),
        Player("p2", "ev_derby", demoUserId, "Martin Odegaard", 8, "CM", "Arsenal", "arsenal", "", "#EF0107", 17, 162.0, 20, 8),
        Player("p3", "ev_derby", demoUserId, "Declan Rice", 41, "DM", "Arsenal", "arsenal", "", "#EF0107", 13, 151.2, 19, 8),
        Player("p4", "ev_derby", demoUserId, "William Saliba", 2, "CB", "Arsenal", "arsenal", "", "#EF0107", 9, 140.4, 18, 8),
        Player("p5", "ev_derby", demoUserId, "David Raya", 22, "GK", "Arsenal", "arsenal", "", "#EF0107", 5, 127.8, 18, 7),
        Player("p6", "ev_derby", demoUserId, "Son Heung-min", 7, "FW", "Spurs", "spurs", "", "#132257", 6, 136.8, 19, 7),
        Player("p7", "ev_derby", demoUserId, "James Maddison", 10, "AM", "Spurs", "spurs", "", "#132257", 3, 117.0, 18, 6),
      ),
      "ev_ucl" to listOf(
        Player("p8", "ev_ucl", demoUserId, "Gabriel Martinelli", 11, "LW", "Arsenal", "arsenal", "", "#EF0107", 9, 102.4, 13, 8),
        Player("p9", "ev_ucl", demoUserId, "Kai Havertz", 29, "ST", "Arsenal", "arsenal", "", "#EF0107", 6, 89.7, 12, 7),
        Player("p10", "ev_ucl", demoUserId, "Harry Kane", 9, "ST", "Bayern", "bayern", "", "#DC052D", 8, 99.6, 12, 8),
        Player("p11", "ev_ucl", demoUserId, "Jamal Musiala", 42, "AM", "Bayern", "bayern", "", "#DC052D", 7, 103.2, 12, 9),
      ),
      "ev_elclasico" to listOf(
        Player("p12", "ev_elclasico", "other_org", "Mohamed Salah", 11, "RW", "Liverpool", "liverpool", "", "#C8102E", 31, 211.2, 24, 9),
        Player("p13", "ev_elclasico", "other_org", "Virgil van Dijk", 4, "CB", "Liverpool", "liverpool", "", "#C8102E", 19, 184.8, 22, 8),
        Player("p14", "ev_elclasico", "other_org", "Erling Haaland", 9, "ST", "Man City", "mancity", "", "#6CABDD", 14, 171.6, 22, 8),
        Player("p15", "ev_elclasico", "other_org", "Kevin De Bruyne", 17, "CM", "Man City", "mancity", "", "#6CABDD", 11, 165.9, 21, 8),
      ),
    )
  )

  val predictionsByEvent = MutableStateFlow<Map<String, List<Prediction>>>(
    mapOf(
      "ev_derby" to listOf(
        Prediction("pr1", "u2", "ev_derby", "Rohan Mehta", 2, 1, 10),
        Prediction("pr2", "u3", "ev_derby", "Kavya Rao", 3, 1, 5),
        Prediction("pr3", "u4", "ev_derby", "Dev Sharma", 1, 1, 2),
      )
    )
  )

  val votesByEvent = MutableStateFlow<Map<String, List<PotmVote>>>(emptyMap())

  val ratingsByEvent = MutableStateFlow<Map<String, List<ScreeningRating>>>(
    mapOf(
      "ev_derby" to listOf(
        ScreeningRating("rt1", "u2", "ev_derby", "Rohan Mehta", 5, 5, 4, 5, "Electric crowd for the winner!"),
        ScreeningRating("rt2", "u4", "ev_derby", "Dev Sharma", 4, 5, 5, 5, "Crisp 4K feed & commentary audio."),
      )
    )
  )

  val photosByEvent = MutableStateFlow<Map<String, List<MatchPhoto>>>(
    mapOf(
      "ev_derby" to listOf(
        MatchPhoto("ph1", "u2", "ev_derby", demoUserId, "Rohan Mehta", "Full house kickoff roar at Bandra!", "", "#854DFF", false, "", false),
        MatchPhoto("ph2", "u3", "ev_derby", demoUserId, "Kavya Rao", "North London scarf wall before kickoff", "", "#00B15A", false, "", false),
        MatchPhoto("ph3", demoUserId, "ev_derby", demoUserId, "Aarav Nair", "Halftime quiz champions table", "", "#F97316", true, "Testing moderation queue", false),
      )
    )
  )

  val notifications = MutableStateFlow(
    listOf(
      NotificationItem("n1", demoUserId, "Screening confirmed!", "Arsenal vs Spurs crossed 30-seat minimum headcount. Doors open Sun, 27 Dec · 18:30.", "RSVP", "ev_derby", false, nowTs),
      NotificationItem("n2", demoUserId, "UPI pending verification", "Kavya Rao (2 seats · ₹900) uploaded manual UPI reference.", "PAYMENT", "ev_derby", false, nowTs),
      NotificationItem("n3", demoUserId, "Waitlist ready", "1 fan waiting for Arsenal vs Spurs — auto-promotes on cancellation.", "WAITLIST", "ev_derby", true, nowTs),
    )
  )

  val badges = MutableStateFlow(
    listOf(
      LoyaltyBadge("b1", demoUserId, "Derby Regular", "5+ screenings in a row", "#854DFF", true),
      LoyaltyBadge("b2", demoUserId, "Priority RSVP", "Early access on big fixtures", "#00B15A", true),
      LoyaltyBadge("b3", demoUserId, "Oracle", "Exact score prediction winner", "#F97316", false),
    )
  )

  val bookingRequests = MutableStateFlow(
    listOf(
      BookingRequest(
        id = "bk1",
        clubOwnerId = demoUserId,
        venueOwnerId = demoUserId,
        clubId = "club_bandra",
        clubName = "Bandra Gooners",
        venueId = "venue_dribble",
        venueName = "Dribble Lounge Indiranagar",
        eventDateLabel = "Sat, 9 Jan · 21:00",
        expectedHeadcount = 65,
        note = "Away-day meetup screening with stadium sound feed",
        status = BookingStatus.PENDING.name,
      )
    )
  )

  fun rsvpsFlow(eventId: String): Flow<List<Rsvp>> =
    rsvpsByEvent.map { it[eventId].orEmpty() }

  fun checkInsFlow(eventId: String): Flow<List<CheckInLog>> =
    checkInsByEvent.map { it[eventId].orEmpty() }

  fun playersFlow(eventId: String): Flow<List<Player>> =
    playersByEvent.map { it[eventId].orEmpty().sortedByDescending { p -> p.potmVotes } }

  fun predictionsFlow(eventId: String): Flow<List<Prediction>> =
    predictionsByEvent.map { it[eventId].orEmpty().sortedByDescending { p -> p.pointsAwarded } }

  fun votesFlow(eventId: String): Flow<List<PotmVote>> =
    votesByEvent.map { it[eventId].orEmpty() }

  fun ratingsFlow(eventId: String): Flow<List<ScreeningRating>> =
    ratingsByEvent.map { it[eventId].orEmpty() }

  fun photosFlow(eventId: String): Flow<List<MatchPhoto>> =
    photosByEvent.map { it[eventId].orEmpty() }

  // --- MUTATIONS ---
  fun switchRole(role: UserRole) = profile.update { it.copy(role = role.name) }

  fun saveProfile(name: String, phone: String, city: String, team: String, consent: Boolean) =
    profile.update {
      it.copy(
        displayName = name.ifBlank { it.displayName },
        phone = phone,
        city = city.ifBlank { it.city },
        supportedTeam = team.ifBlank { it.supportedTeam },
        consentAccepted = consent,
      )
    }

  fun markNotificationRead(notifId: String) =
    notifications.update { list -> list.map { if (it.id == notifId) it.copy(readFlag = true) else it } }

  fun createEvent(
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
  ): String {
    val id = "ev_${UUID.randomUUID().toString().take(6)}"
    val club = clubs.value.firstOrNull()
    val ev = ScreeningEvent(
      id = id,
      ownerId = demoUserId,
      clubId = club?.id ?: "club_bandra",
      clubName = club?.name ?: "Bandra Gooners",
      city = club?.city ?: profile.value.city,
      supportedTeam = home,
      matchTitle = "$home vs $away",
      homeTeam = home,
      awayTeam = away,
      kickoffLabel = kickoff,
      doorsOpenLabel = doors,
      rsvpDeadlineLabel = "2h before kickoff",
      venueName = venue,
      mapLink = mapLink,
      capacity = capacity.coerceIn(1, 5000),
      minHeadcount = minHeadcount.coerceIn(1, capacity.coerceAtLeast(1)),
      feeInr = feeInr.coerceAtLeast(0),
      inclusions = inclusions,
      state = if (isDraft) EventState.DRAFT.name else EventState.OPEN.name,
      visibility = if (isDraft) "DRAFT" else "PUBLIC",
      staffUids = listOf(demoUserId),
      createdAt = Timestamp.now(),
      updatedAt = Timestamp.now(),
    )
    events.update { listOf(ev) + it }
    notifications.update {
      listOf(
        NotificationItem(code("NTF"), demoUserId, "Screening created", "${ev.matchTitle} is ready to share.", "RSVP", id, false, Timestamp.now())
      ) + it
    }
    return id
  }

  fun setEventState(eventId: String, state: EventState, openPotm: Boolean?, lockKickoff: Boolean?) {
    events.update { list ->
      list.map {
        if (it.id == eventId) it.copy(
          state = state.name,
          potmOpen = openPotm ?: it.potmOpen,
          kickoffLocked = lockKickoff ?: it.kickoffLocked,
        ) else it
      }
    }
  }

  fun createRsvp(event: ScreeningEvent, name: String, phone: String, seats: Int, method: PaymentMethod, walkIn: Boolean): String {
    val safeSeats = seats.coerceIn(1, 20)
    val available = (event.capacity - event.seatsTaken).coerceAtLeast(0)
    val waitlisted = !walkIn && safeSeats > available
    val status = when {
      waitlisted -> PaymentStatus.WAITLISTED
      method == PaymentMethod.UPI_MANUAL -> PaymentStatus.PENDING
      else -> PaymentStatus.PAID
    }
    val amount = if (waitlisted) 0 else safeSeats * event.feeInr
    val passCode = code("FZ")
    val rsvp = Rsvp(
      id = code("RSV"),
      userId = demoUserId,
      eventId = event.id,
      eventOwnerId = event.ownerId,
      staffUids = listOf(demoUserId),
      userName = name.ifBlank { "Fan" },
      userPhone = phone,
      seatCount = safeSeats,
      checkedInCount = if (walkIn) safeSeats else 0,
      paymentMethod = method.name,
      paymentStatus = status.name,
      amountPaid = amount,
      receiptCode = code("RCP"),
      passCode = passCode,
      walkInFlag = walkIn,
      holdExpiresAtMs = if (status == PaymentStatus.PENDING) System.currentTimeMillis() + 900_000L else 0L,
      createdAt = Timestamp.now(),
      updatedAt = Timestamp.now(),
    )
    rsvpsByEvent.update { map ->
      map + (event.id to (listOf(rsvp) + map[event.id].orEmpty()))
    }
    if (!waitlisted) {
      events.update { list ->
        list.map {
          if (it.id == event.id) {
            val newSeats = it.seatsTaken + safeSeats
            it.copy(
              seatsTaken = newSeats,
              totalCollected = it.totalCollected + if (status == PaymentStatus.PAID) amount else 0,
              totalCheckedIn = it.totalCheckedIn + if (walkIn) safeSeats else 0,
              state = when {
                newSeats >= it.capacity -> EventState.FULL.name
                newSeats >= it.minHeadcount && it.state == EventState.OPEN.name -> EventState.CONFIRMED.name
                else -> it.state
              },
            )
          } else it
        }
      }
    }
    if (walkIn) {
      checkInsByEvent.update { map ->
        map + (event.id to (listOf(
          CheckInLog(code("CHK"), event.id, event.ownerId, listOf(demoUserId), rsvp.id, rsvp.userName, passCode, safeSeats, "WALK_IN", "SUCCESS", false, demoUserId, Timestamp.now())
        ) + map[event.id].orEmpty()))
      }
    }
    notifications.update {
      listOf(
        NotificationItem(code("NTF"), demoUserId, if (waitlisted) "Added to waitlist" else "Pass issued · $passCode", "${rsvp.userName} · $safeSeats seat(s) for ${event.matchTitle}", if (waitlisted) "WAITLIST" else "RSVP", event.id, false, Timestamp.now())
      ) + it
    }
    return if (waitlisted) "Waitlisted ($safeSeats seat)" else if (walkIn) "Walk-in admitted · ${method.label}" else "RSVP confirmed · $passCode"
  }

  fun markPayment(eventId: String, rsvpId: String, status: PaymentStatus) {
    val cur = rsvpsByEvent.value[eventId].orEmpty().firstOrNull { it.id == rsvpId } ?: return
    val delta = when {
      cur.paymentStatus != "PAID" && status == PaymentStatus.PAID -> cur.amountPaid
      cur.paymentStatus == "PAID" && status != PaymentStatus.PAID -> -cur.amountPaid
      else -> 0
    }
    rsvpsByEvent.update { map ->
      map + (eventId to map[eventId].orEmpty().map { if (it.id == rsvpId) it.copy(paymentStatus = status.name) else it })
    }
    if (delta != 0) {
      events.update { list -> list.map { if (it.id == eventId) it.copy(totalCollected = (it.totalCollected + delta).coerceAtLeast(0)) else it } }
    }
  }

  fun cancelRsvp(event: ScreeningEvent, rsvp: Rsvp): String {
    val newStatus = if (rsvp.paymentStatus == "PAID") PaymentStatus.REFUNDED else PaymentStatus.CANCELLED
    val list = rsvpsByEvent.value[event.id].orEmpty()
    val promoted = list.firstOrNull { it.id != rsvp.id && it.paymentStatus == "WAITLISTED" && it.seatCount <= rsvp.seatCount }
    val updated = list.map {
      when {
        it.id == rsvp.id -> it.copy(paymentStatus = newStatus.name)
        promoted != null && it.id == promoted.id -> it.copy(paymentStatus = PaymentStatus.PENDING.name, amountPaid = it.seatCount * event.feeInr)
        else -> it
      }
    }
    rsvpsByEvent.update { it + (event.id to updated) }
    events.update { evs ->
      evs.map {
        if (it.id == event.id) {
          val seatDiff = (if (rsvp.paymentStatus != "WAITLISTED") -rsvp.seatCount else 0) + (promoted?.seatCount ?: 0)
          val amtDiff = if (rsvp.paymentStatus == "PAID") -rsvp.amountPaid else 0
          it.copy(
            seatsTaken = (it.seatsTaken + seatDiff).coerceAtLeast(0),
            totalCollected = (it.totalCollected + amtDiff).coerceAtLeast(0),
          )
        } else it
      }
    }
    return if (promoted != null) "Cancelled · Auto-promoted ${promoted.userName}!" else "RSVP ${newStatus.label.lowercase()}"
  }

  fun checkIn(event: ScreeningEvent, rsvp: Rsvp, seats: Int, method: String, offline: Boolean): Pair<String, Boolean> {
    val rem = rsvp.seatCount - rsvp.checkedInCount
    if (rem <= 0) {
      checkInsByEvent.update { map ->
        map + (event.id to (listOf(
          CheckInLog(code("CHK"), event.id, event.ownerId, listOf(demoUserId), rsvp.id, rsvp.userName, rsvp.passCode, 0, method, "DUPLICATE_REJECTED", offline, demoUserId, Timestamp.now())
        ) + map[event.id].orEmpty()))
      }
      return "DUPLICATE: ${rsvp.passCode} already fully checked in (${rsvp.checkedInCount}/${rsvp.seatCount})." to true
    }
    val admit = seats.coerceIn(1, rem)
    val newIn = rsvp.checkedInCount + admit
    rsvpsByEvent.update { map ->
      map + (event.id to map[event.id].orEmpty().map { if (it.id == rsvp.id) it.copy(checkedInCount = newIn) else it })
    }
    events.update { list -> list.map { if (it.id == event.id) it.copy(totalCheckedIn = it.totalCheckedIn + admit) else it } }
    checkInsByEvent.update { map ->
      map + (event.id to (listOf(
        CheckInLog(code("CHK"), event.id, event.ownerId, listOf(demoUserId), rsvp.id, rsvp.userName, rsvp.passCode, admit, method, "SUCCESS", offline, demoUserId, Timestamp.now())
      ) + map[event.id].orEmpty()))
    }
    return "Checked in $admit · ${rsvp.userName} ($newIn of ${rsvp.seatCount})" to false
  }

  fun addPlayer(eventId: String, name: String, number: Int, pos: String, team: String) {
    val resolved = teams.value.firstOrNull {
      it.name.equals(team.trim(), ignoreCase = true) || it.shortName.equals(team.trim(), ignoreCase = true)
    }
    playersByEvent.update { map ->
      val p = Player(
        id = code("PL"),
        eventId = eventId,
        eventOwnerId = demoUserId,
        name = name,
        shirtNumber = number,
        position = pos,
        team = resolved?.name ?: team,
        teamId = resolved?.id ?: team.lowercase().replace(" ", ""),
        photoUrl = "",
        accentHex = resolved?.primaryColorHex ?: "#1A96FF",
        potmVotes = 0,
        ratingSum = 7.0,
        ratingCount = 1,
        myRating = 0,
      )
      map + (eventId to (map[eventId].orEmpty() + p))
    }
  }

  fun ratePlayer(eventId: String, playerId: String, score: Int) {
    val clamped = score.coerceIn(1, 10)
    playersByEvent.update { map ->
      val updated = map[eventId].orEmpty().map { player ->
        if (player.id == playerId) {
          val hadRating = player.myRating > 0
          val newSum = if (hadRating) {
            (player.ratingSum - player.myRating + clamped).coerceAtLeast(0.0)
          } else {
            player.ratingSum + clamped
          }
          val newCount = if (hadRating) player.ratingCount else player.ratingCount + 1
          player.copy(
            ratingSum = newSum,
            ratingCount = newCount,
            myRating = clamped,
          )
        } else player
      }
      map + (eventId to updated)
    }
  }

  fun submitPrediction(eventId: String, home: Int, away: Int) {
    val name = profile.value.displayName
    predictionsByEvent.update { map ->
      val others = map[eventId].orEmpty().filter { it.userId != demoUserId }
      map + (eventId to (listOf(Prediction(demoUserId, demoUserId, eventId, name, home, away, 0)) + others))
    }
  }

  fun votePotm(eventId: String, player: Player) {
    val cur = votesByEvent.value[eventId].orEmpty()
    if (cur.any { it.userId == demoUserId }) return
    votesByEvent.update { it + (eventId to (cur + PotmVote(demoUserId, demoUserId, eventId, player.id, player.name, profile.value.displayName))) }
    playersByEvent.update { map ->
      map + (eventId to map[eventId].orEmpty().map { if (it.id == player.id) it.copy(potmVotes = it.potmVotes + 1) else it })
    }
  }

  fun submitRating(eventId: String, v: Int, sc: Int, so: Int, c: Int, note: String) {
    ratingsByEvent.update { map ->
      val others = map[eventId].orEmpty().filter { it.userId != demoUserId }
      map + (eventId to (listOf(ScreeningRating(demoUserId, demoUserId, eventId, profile.value.displayName, v, sc, so, c, note)) + others))
    }
  }

  fun uploadPhoto(eventId: String, caption: String, imageUri: String, colorHex: String) {
    photosByEvent.update { map ->
      val p = MatchPhoto(code("PH"), demoUserId, eventId, demoUserId, profile.value.displayName, caption, imageUri, colorHex, false, "", false)
      map + (eventId to (listOf(p) + map[eventId].orEmpty()))
    }
  }

  fun reportPhoto(eventId: String, photoId: String, reason: String) {
    photosByEvent.update { map ->
      map + (eventId to map[eventId].orEmpty().map { if (it.id == photoId) it.copy(reportedFlag = true, reportReason = reason) else it })
    }
  }

  fun moderatePhoto(eventId: String, photoId: String, remove: Boolean) {
    photosByEvent.update { map ->
      map + (eventId to map[eventId].orEmpty().map { if (it.id == photoId) it.copy(removedFlag = remove, reportedFlag = false) else it })
    }
  }

  fun updateClub(clubId: String, name: String, city: String, team: String, desc: String, crestUri: String, vols: Int) {
    clubs.update { list ->
      list.map { if (it.id == clubId) it.copy(name = name, city = city, supportedTeam = team, description = desc, crestUri = crestUri, volunteerCount = vols) else it }
    }
  }

  fun sendBooking(venue: Venue, dateLabel: String, headcount: Int, note: String) {
    val club = clubs.value.firstOrNull() ?: return
    bookingRequests.update {
      listOf(
        BookingRequest(code("BK"), demoUserId, venue.ownerId, club.id, club.name, venue.id, venue.name, dateLabel, headcount, note, BookingStatus.PENDING.name)
      ) + it
    }
  }

  fun respondBooking(requestId: String, status: BookingStatus) {
    bookingRequests.update { list -> list.map { if (it.id == requestId) it.copy(status = status.name) else it } }
  }
}
