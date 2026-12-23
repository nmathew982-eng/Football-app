package com.example.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MatchroomRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth,
) {
  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Please sign in with Google to continue.")

  private fun shortCode(prefix: String): String =
    "$prefix-${UUID.randomUUID().toString().replace("-", "").take(6).uppercase()}"

  // --- SAFE MAP HELPER (strips nulls, never includes @DocumentId `id`) ---
  private fun Map<String, Any?>.clean(): Map<String, Any> {
    @Suppress("UNCHECKED_CAST")
    return filterValues { it != null } as Map<String, Any>
  }

  private fun <T> Flow<T>.guardStream(op: OperationType, path: String, uid: String): Flow<T> =
    catch { error ->
      val fsError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (fsError == null && error is CancellationException) throw error
      val ex = fsError ?: (error as? Exception)
      if (ex != null && auth.currentUser?.uid == uid) {
        handleFirestoreError(ex, op, path)
      }
      throw error
    }

  // --- USER PROFILE ---
  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    val uid = requireUserId()
    val path = "users/$userId"
    emitAll(
      db.collection("users").document(userId)
        .snapshots()
        .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .guardStream(OperationType.GET, path, uid)
    )
  }

  suspend fun ensureUserProfile(
    userId: String,
    displayName: String,
    email: String,
  ): Result<Unit> = runMutation(OperationType.WRITE, "users/$userId") {
    val docRef = db.collection("users").document(userId)
    val snap = docRef.get().await()
    if (!snap.exists()) {
      val payload = mapOf(
        "userId" to userId,
        "displayName" to displayName.ifBlank { "Matchday Fan" }.take(80),
        "email" to email.take(160),
        "phone" to "",
        "city" to "Mumbai",
        "supportedTeam" to "Arsenal",
        "role" to UserRole.ORGANISER.name,
        "consentAccepted" to true,
        "matchesAttended" to 8,
        "clubsJoined" to 2,
        "streakCount" to 4,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).clean()
      docRef.set(payload).await()
    }
  }

  suspend fun updateUserProfile(
    userId: String,
    displayName: String? = null,
    phone: String? = null,
    city: String? = null,
    supportedTeam: String? = null,
    role: String? = null,
    consentAccepted: Boolean? = null,
    matchesAttendedInc: Long? = null,
  ): Result<Unit> = runMutation(OperationType.UPDATE, "users/$userId") {
    val uid = requireUserId()
    check(uid == userId) { "Refusing cross-user profile edit." }
    val updates = mutableMapOf<String, Any>(
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (displayName != null) updates["displayName"] = displayName.trim().take(80).ifEmpty { "Fan" }
    if (phone != null) updates["phone"] = phone.trim().take(32)
    if (city != null) updates["city"] = city.trim().take(64)
    if (supportedTeam != null) updates["supportedTeam"] = supportedTeam.trim().take(64)
    if (role != null && role in setOf("FAN", "ORGANISER", "VOLUNTEER", "VENUE")) {
      updates["role"] = role
    }
    if (consentAccepted != null) updates["consentAccepted"] = consentAccepted
    if (matchesAttendedInc != null) updates["matchesAttended"] = FieldValue.increment(matchesAttendedInc)
    db.collection("users").document(userId).update(updates).await()
  }

  suspend fun deletePersonalDataAndProfile(userId: String, eventIds: List<String>): Result<Unit> =
    runMutation(OperationType.DELETE, "users/$userId") {
      val uid = requireUserId()
      check(uid == userId)
      // Anonymise RSVPs while keeping payment & check-in totals intact
      eventIds.forEach { evId ->
        val snaps = db.collection("events").document(evId).collection("rsvps")
          .whereEqualTo("userId", uid).get().await()
        snaps.documents.forEach { doc ->
          doc.reference.update(
            mapOf(
              "userName" to "Deleted fan",
              "userPhone" to "",
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        }
      }
      db.collection("users").document(userId).delete().await()
    }

  // --- NOTIFICATIONS & BADGES ---
  fun observeNotifications(userId: String): Flow<List<NotificationItem>> = flow {
    val uid = requireUserId()
    val path = "users/$userId/notifications"
    emitAll(
      db.collection("users").document(userId).collection("notifications")
        .snapshots()
        .map { snap ->
          snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .guardStream(OperationType.LIST, path, uid)
    )
  }

  suspend fun addNotification(
    userId: String,
    title: String,
    message: String,
    kind: String,
    eventId: String = "",
  ): Result<Unit> = runMutation(OperationType.CREATE, "users/$userId/notifications") {
    val docRef = db.collection("users").document(userId).collection("notifications").document()
    docRef.set(
      mapOf(
        "userId" to userId,
        "title" to title.take(120),
        "message" to message.take(400),
        "kind" to kind,
        "eventId" to eventId,
        "readFlag" to false,
        "createdAt" to FieldValue.serverTimestamp(),
      ).clean()
    ).await()
  }

  suspend fun markNotificationRead(userId: String, notifId: String): Result<Unit> =
    runMutation(OperationType.UPDATE, "users/$userId/notifications/$notifId") {
      db.collection("users").document(userId).collection("notifications").document(notifId)
        .update(mapOf("readFlag" to true)).await()
    }

  fun observeBadges(userId: String): Flow<List<LoyaltyBadge>> = flow {
    val uid = requireUserId()
    val path = "users/$userId/badges"
    emitAll(
      db.collection("users").document(userId).collection("badges")
        .snapshots()
        .map { it.toObjects(LoyaltyBadge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .guardStream(OperationType.LIST, path, uid)
    )
  }

  // --- CLUBS ---
  fun observeApprovedClubs(): Flow<List<Club>> = flow {
    val uid = requireUserId()
    emitAll(
      db.collection("clubs")
        .whereEqualTo("status", "APPROVED")
        .snapshots()
        .map { it.toObjects(Club::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .guardStream(OperationType.LIST, "clubs", uid)
    )
  }

  fun observeMyClubs(userId: String): Flow<List<Club>> = flow {
    val uid = requireUserId()
    emitAll(
      db.collection("clubs")
        .whereEqualTo("ownerId", userId)
        .snapshots()
        .map { it.toObjects(Club::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .guardStream(OperationType.LIST, "clubs", uid)
    )
  }

  suspend fun createClub(
    name: String,
    city: String,
    supportedTeam: String,
    description: String,
    crestColorHex: String,
    crestUri: String = "",
  ): Result<String> = runMutationValue(OperationType.CREATE, "clubs") {
    val uid = requireUserId()
    val docRef = db.collection("clubs").document()
    docRef.set(
      mapOf(
        "ownerId" to uid,
        "name" to name.trim().take(100),
        "city" to city.trim().take(64),
        "supportedTeam" to supportedTeam.trim().take(80),
        "description" to description.trim().take(500),
        "crestColorHex" to crestColorHex,
        "crestUri" to crestUri.take(500),
        "organiserLabel" to (auth.currentUser?.displayName ?: "Lead Organiser"),
        "volunteerCount" to 2,
        "status" to ApprovalStatus.APPROVED.name,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).clean()
    ).await()
    docRef.id
  }

  suspend fun updateClub(
    clubId: String,
    name: String,
    city: String,
    supportedTeam: String,
    description: String,
    crestUri: String,
    volunteerCount: Int,
  ): Result<Unit> = runMutation(OperationType.UPDATE, "clubs/$clubId") {
    db.collection("clubs").document(clubId).update(
      mapOf(
        "name" to name.trim().take(100),
        "city" to city.trim().take(64),
        "supportedTeam" to supportedTeam.trim().take(80),
        "description" to description.trim().take(500),
        "crestUri" to crestUri.take(500),
        "volunteerCount" to volunteerCount.coerceIn(0, 500),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    ).await()
  }

  suspend fun setClubStatus(clubId: String, status: String): Result<Unit> =
    runMutation(OperationType.UPDATE, "clubs/$clubId") {
      db.collection("clubs").document(clubId).update(
        mapOf(
          "status" to status,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    }

  // --- EVENTS ---
  fun observePublicEvents(): Flow<List<ScreeningEvent>> = flow {
    val uid = requireUserId()
    emitAll(
      db.collection("events")
        .whereEqualTo("visibility", "PUBLIC")
        .snapshots()
        .map { snap ->
          snap.toObjects(ScreeningEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .guardStream(OperationType.LIST, "events", uid)
    )
  }

  fun observeMyEvents(userId: String): Flow<List<ScreeningEvent>> = flow {
    val uid = requireUserId()
    emitAll(
      db.collection("events")
        .whereEqualTo("ownerId", userId)
        .snapshots()
        .map { snap ->
          snap.toObjects(ScreeningEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .guardStream(OperationType.LIST, "events", uid)
    )
  }

  suspend fun createEvent(
    clubId: String,
    clubName: String,
    city: String,
    supportedTeam: String,
    homeTeam: String,
    awayTeam: String,
    kickoffLabel: String,
    doorsOpenLabel: String,
    rsvpDeadlineLabel: String,
    venueName: String,
    mapLink: String,
    capacity: Int,
    minHeadcount: Int,
    feeInr: Int,
    inclusions: String,
    state: String = EventState.OPEN.name,
  ): Result<String> = runMutationValue(OperationType.CREATE, "events") {
    val uid = requireUserId()
    val docRef = db.collection("events").document()
    val matchTitle = "$homeTeam vs $awayTeam"
    val visibility = if (state == EventState.DRAFT.name) "DRAFT" else "PUBLIC"
    docRef.set(
      mapOf(
        "ownerId" to uid,
        "clubId" to clubId,
        "clubName" to clubName.take(100),
        "city" to city.take(64),
        "supportedTeam" to supportedTeam.take(80),
        "matchTitle" to matchTitle.take(120),
        "homeTeam" to homeTeam.take(60),
        "awayTeam" to awayTeam.take(60),
        "homeScore" to 0,
        "awayScore" to 0,
        "kickoffLabel" to kickoffLabel.take(80),
        "doorsOpenLabel" to doorsOpenLabel.take(80),
        "rsvpDeadlineLabel" to rsvpDeadlineLabel.take(80),
        "venueName" to venueName.take(120),
        "mapLink" to mapLink.take(400),
        "capacity" to capacity.coerceIn(1, 5000),
        "minHeadcount" to minHeadcount.coerceIn(1, capacity.coerceAtLeast(1)),
        "feeInr" to feeInr.coerceIn(0, 50000),
        "inclusions" to inclusions.take(300),
        "refundPolicy" to "Full refund if cancelled before doors open. Gateway fees borne by club on postponed matches.",
        "state" to state,
        "visibility" to visibility,
        "potmOpen" to false,
        "kickoffLocked" to false,
        "seatsTaken" to 0,
        "totalCollected" to 0,
        "totalCheckedIn" to 0,
        "staffUids" to listOf(uid),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).clean()
    ).await()
    docRef.id
  }

  suspend fun updateEventState(
    eventId: String,
    state: String,
    potmOpen: Boolean? = null,
    kickoffLocked: Boolean? = null,
    homeScore: Int? = null,
    awayScore: Int? = null,
  ): Result<Unit> = runMutation(OperationType.UPDATE, "events/$eventId") {
    val updates = mutableMapOf<String, Any>(
      "state" to state,
      "visibility" to if (state == EventState.DRAFT.name) "DRAFT" else "PUBLIC",
      "updatedAt" to FieldValue.serverTimestamp(),
    )
    if (potmOpen != null) updates["potmOpen"] = potmOpen
    if (kickoffLocked != null) updates["kickoffLocked"] = kickoffLocked
    if (homeScore != null) updates["homeScore"] = homeScore.coerceIn(0, 50)
    if (awayScore != null) updates["awayScore"] = awayScore.coerceIn(0, 50)
    db.collection("events").document(eventId).update(updates).await()
  }

  // --- RSVPS (PII isolated to attendee, eventOwnerId, staffUids) ---
  fun observeEventRsvps(eventId: String, ownerId: String): Flow<List<Rsvp>> = flow {
    val uid = requireUserId()
    val path = "events/$eventId/rsvps"
    val query =
      if (uid == ownerId) {
        db.collection("events").document(eventId).collection("rsvps")
          .whereEqualTo("eventOwnerId", ownerId)
      } else {
        db.collection("events").document(eventId).collection("rsvps")
          .whereEqualTo("userId", uid)
      }
    emitAll(
      query.snapshots()
        .map { snap ->
          snap.toObjects(Rsvp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .guardStream(OperationType.LIST, path, uid)
    )
  }

  suspend fun createRsvp(
    event: ScreeningEvent,
    userName: String,
    userPhone: String,
    seatCount: Int,
    paymentMethod: PaymentMethod,
    walkIn: Boolean = false,
  ): Result<String> = runMutationValue(OperationType.CREATE, "events/${event.id}/rsvps") {
    val uid = requireUserId()
    val safeSeats = seatCount.coerceIn(1, 20)
    val available = (event.capacity - event.seatsTaken).coerceAtLeast(0)
    val isWaitlisted = !walkIn && safeSeats > available
    val status = when {
      isWaitlisted -> PaymentStatus.WAITLISTED.name
      paymentMethod == PaymentMethod.GATEWAY -> PaymentStatus.PAID.name
      paymentMethod == PaymentMethod.DOOR_CASH || paymentMethod == PaymentMethod.DOOR_UPI -> PaymentStatus.PAID.name
      else -> PaymentStatus.PENDING.name
    }
    val amount = if (status == PaymentStatus.WAITLISTED.name) 0 else safeSeats * event.feeInr
    val rsvpRef = db.collection("events").document(event.id).collection("rsvps").document()
    val staff = (event.staffUids + event.ownerId).distinct().take(25)
    val passCode = shortCode("MR")
    val receiptCode = shortCode("RCP")
    val holdUntil = if (status == PaymentStatus.PENDING.name) {
      System.currentTimeMillis() + 15 * 60 * 1000L
    } else 0L

    rsvpRef.set(
      mapOf(
        "userId" to uid,
        "eventId" to event.id,
        "eventOwnerId" to event.ownerId,
        "staffUids" to staff,
        "userName" to userName.trim().take(80).ifEmpty { "Fan" },
        "userPhone" to userPhone.trim().take(32),
        "seatCount" to safeSeats,
        "checkedInCount" to if (walkIn) safeSeats else 0,
        "paymentMethod" to paymentMethod.name,
        "paymentStatus" to status,
        "amountPaid" to amount,
        "receiptCode" to receiptCode,
        "passCode" to passCode,
        "walkInFlag" to walkIn,
        "holdExpiresAtMs" to holdUntil,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).clean()
    ).await()

    if (!isWaitlisted) {
      val newSeats = event.seatsTaken + safeSeats
      val newState = when {
        newSeats >= event.capacity -> EventState.FULL.name
        newSeats >= event.minHeadcount && event.state == EventState.OPEN.name -> EventState.CONFIRMED.name
        else -> event.state
      }
      val eventUpdates = mutableMapOf<String, Any>(
        "seatsTaken" to FieldValue.increment(safeSeats.toLong()),
        "state" to newState,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (status == PaymentStatus.PAID.name) {
        eventUpdates["totalCollected"] = FieldValue.increment(amount.toLong())
      }
      if (walkIn) {
        eventUpdates["totalCheckedIn"] = FieldValue.increment(safeSeats.toLong())
      }
      db.collection("events").document(event.id).update(eventUpdates).await()
    }

    if (walkIn) {
      val logRef = db.collection("events").document(event.id).collection("checkins").document()
      logRef.set(
        mapOf(
          "eventId" to event.id,
          "eventOwnerId" to event.ownerId,
          "staffUids" to staff,
          "rsvpId" to rsvpRef.id,
          "guestName" to userName.trim().take(80),
          "passCode" to passCode,
          "seatsAdmitted" to safeSeats,
          "method" to "WALK_IN",
          "status" to "SUCCESS",
          "offlineCached" to false,
          "recordedBy" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
        ).clean()
      ).await()
    }

    addNotification(
      userId = uid,
      title = if (isWaitlisted) "Added to waitlist" else if (walkIn) "Walk-in recorded" else "RSVP confirmed · $passCode",
      message = if (isWaitlisted) {
        "You're waitlisted for ${event.matchTitle} ($safeSeats seats). Auto-promotion triggers if a seat opens."
      } else {
        "$safeSeats seat(s) held for ${event.matchTitle} · ${if (status == "PAID") "Paid ₹$amount" else "Pending UPI verification"}"
      },
      kind = if (isWaitlisted) "WAITLIST" else "RSVP",
      eventId = event.id,
    )
    rsvpRef.id
  }

  suspend fun updateRsvpPaymentStatus(
    event: ScreeningEvent,
    rsvp: Rsvp,
    newStatus: PaymentStatus,
  ): Result<Unit> = runMutation(OperationType.UPDATE, "events/${event.id}/rsvps/${rsvp.id}") {
    val ref = db.collection("events").document(event.id).collection("rsvps").document(rsvp.id)
    val deltaAmount = when {
      rsvp.paymentStatus != PaymentStatus.PAID.name && newStatus == PaymentStatus.PAID -> rsvp.amountPaid.toLong()
      rsvp.paymentStatus == PaymentStatus.PAID.name && newStatus != PaymentStatus.PAID -> -rsvp.amountPaid.toLong()
      else -> 0L
    }
    ref.update(
      mapOf(
        "paymentStatus" to newStatus.name,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    ).await()
    if (deltaAmount != 0L) {
      db.collection("events").document(event.id).update(
        mapOf(
          "totalCollected" to FieldValue.increment(deltaAmount),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    }
  }

  suspend fun cancelRsvpAndPromoteWaitlist(
    event: ScreeningEvent,
    rsvp: Rsvp,
    allRsvps: List<Rsvp>,
  ): Result<String> = runMutationValue(OperationType.UPDATE, "events/${event.id}/rsvps/${rsvp.id}") {
    val newStatus = if (rsvp.paymentStatus == PaymentStatus.PAID.name) PaymentStatus.REFUNDED else PaymentStatus.CANCELLED
    db.collection("events").document(event.id).collection("rsvps").document(rsvp.id).update(
      mapOf(
        "paymentStatus" to newStatus.name,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    ).await()

    val eventRef = db.collection("events").document(event.id)
    if (rsvp.paymentStatus != PaymentStatus.WAITLISTED.name) {
      val updates = mutableMapOf<String, Any>(
        "seatsTaken" to FieldValue.increment(-rsvp.seatCount.toLong()),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (rsvp.paymentStatus == PaymentStatus.PAID.name) {
        updates["totalCollected"] = FieldValue.increment(-rsvp.amountPaid.toLong())
      }
      eventRef.update(updates).await()
    }

    // Auto-promote first waitlisted RSVP that fits
    val promoted = allRsvps
      .filter { it.id != rsvp.id && it.paymentStatus == PaymentStatus.WAITLISTED.name && it.seatCount <= rsvp.seatCount }
      .minByOrNull { it.createdAt?.seconds ?: Long.MAX_VALUE }

    if (promoted != null) {
      db.collection("events").document(event.id).collection("rsvps").document(promoted.id).update(
        mapOf(
          "paymentStatus" to PaymentStatus.PENDING.name,
          "amountPaid" to (promoted.seatCount * event.feeInr),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      eventRef.update(
        mapOf(
          "seatsTaken" to FieldValue.increment(promoted.seatCount.toLong()),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      addNotification(
        userId = promoted.userId,
        title = "Waitlist seat promoted!",
        message = "${promoted.userName} moved into confirmed seats for ${event.matchTitle}.",
        kind = "WAITLIST",
        eventId = event.id,
      )
      "Cancelled (${newStatus.label}) · Promoted ${promoted.userName}"
    } else {
      "RSVP ${newStatus.label.lowercase()}"
    }
  }

  // --- CHECK-IN & DUPLICATE DETECTION ---
  fun observeCheckIns(eventId: String, ownerId: String): Flow<List<CheckInLog>> = flow {
    val uid = requireUserId()
    emitAll(
      db.collection("events").document(eventId).collection("checkins")
        .whereEqualTo("eventOwnerId", ownerId)
        .snapshots()
        .map { snap ->
          snap.toObjects(CheckInLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .guardStream(OperationType.LIST, "events/$eventId/checkins", uid)
    )
  }

  suspend fun checkInGuests(
    event: ScreeningEvent,
    rsvp: Rsvp,
    seatsToAdmit: Int,
    method: String,
    offlineMode: Boolean,
  ): Result<String> = runMutationValue(OperationType.UPDATE, "events/${event.id}/rsvps/${rsvp.id}") {
    val uid = requireUserId()
    val staff = (event.staffUids + event.ownerId).distinct().take(25)
    val logRef = db.collection("events").document(event.id).collection("checkins").document()
    val remaining = rsvp.seatCount - rsvp.checkedInCount
    if (remaining <= 0) {
      logRef.set(
        mapOf(
          "eventId" to event.id,
          "eventOwnerId" to event.ownerId,
          "staffUids" to staff,
          "rsvpId" to rsvp.id,
          "guestName" to rsvp.userName,
          "passCode" to rsvp.passCode,
          "seatsAdmitted" to 0,
          "method" to method,
          "status" to "DUPLICATE_REJECTED",
          "offlineCached" to offlineMode,
          "recordedBy" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
        ).clean()
      ).await()
      return@runMutationValue "DUPLICATE: ${rsvp.passCode} already fully checked in (${rsvp.checkedInCount}/${rsvp.seatCount})."
    }
    val admit = seatsToAdmit.coerceIn(1, remaining)
    val newCount = rsvp.checkedInCount + admit
    db.collection("events").document(event.id).collection("rsvps").document(rsvp.id).update(
      mapOf(
        "checkedInCount" to newCount,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    ).await()
    db.collection("events").document(event.id).update(
      mapOf(
        "totalCheckedIn" to FieldValue.increment(admit.toLong()),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    ).await()
    logRef.set(
      mapOf(
        "eventId" to event.id,
        "eventOwnerId" to event.ownerId,
        "staffUids" to staff,
        "rsvpId" to rsvp.id,
        "guestName" to rsvp.userName,
        "passCode" to rsvp.passCode,
        "seatsAdmitted" to admit,
        "method" to method,
        "status" to "SUCCESS",
        "offlineCached" to offlineMode,
        "recordedBy" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
      ).clean()
    ).await()
    "Checked in $admit · ${rsvp.userName} ($newCount of ${rsvp.seatCount})"
  }

  // --- PLAYERS, PREDICTIONS, POTM VOTES, RATINGS, PHOTOS ---
  fun observePlayers(eventId: String): Flow<List<Player>> = flow {
    val uid = requireUserId()
    emitAll(
      db.collection("events").document(eventId).collection("players")
        .whereEqualTo("eventId", eventId)
        .snapshots()
        .map { snap ->
          snap.toObjects(Player::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.potmVotes }
        }
        .guardStream(OperationType.LIST, "events/$eventId/players", uid)
    )
  }

  suspend fun addPlayer(
    event: ScreeningEvent,
    name: String,
    number: Int,
    position: String,
    team: String,
    accentHex: String = "#1A96FF",
  ): Result<Unit> = runMutation(OperationType.CREATE, "events/${event.id}/players") {
    val docRef = db.collection("events").document(event.id).collection("players").document()
    docRef.set(
      mapOf(
        "eventId" to event.id,
        "eventOwnerId" to event.ownerId,
        "name" to name.trim().take(80),
        "shirtNumber" to number.coerceIn(0, 99),
        "position" to position.trim().take(40),
        "team" to team.trim().take(60),
        "accentHex" to accentHex,
        "potmVotes" to 0,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).clean()
    ).await()
  }

  fun observePredictions(eventId: String): Flow<List<Prediction>> = flow {
    val uid = requireUserId()
    emitAll(
      db.collection("events").document(eventId).collection("predictions")
        .whereEqualTo("eventId", eventId)
        .snapshots()
        .map { snap ->
          snap.toObjects(Prediction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.pointsAwarded }
        }
        .guardStream(OperationType.LIST, "events/$eventId/predictions", uid)
    )
  }

  suspend fun submitPrediction(
    eventId: String,
    userName: String,
    homeScore: Int,
    awayScore: Int,
  ): Result<Unit> = runMutation(OperationType.WRITE, "events/$eventId/predictions") {
    val uid = requireUserId()
    val ref = db.collection("events").document(eventId).collection("predictions").document(uid)
    val snap = ref.get().await()
    if (snap.exists()) {
      ref.update(
        mapOf(
          "userName" to userName.take(80),
          "homeScore" to homeScore.coerceIn(0, 30),
          "awayScore" to awayScore.coerceIn(0, 30),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    } else {
      ref.set(
        mapOf(
          "userId" to uid,
          "eventId" to eventId,
          "userName" to userName.take(80),
          "homeScore" to homeScore.coerceIn(0, 30),
          "awayScore" to awayScore.coerceIn(0, 30),
          "pointsAwarded" to 0,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).clean()
      ).await()
    }
  }

  fun observeVotes(eventId: String): Flow<List<PotmVote>> = flow {
    val uid = requireUserId()
    emitAll(
      db.collection("events").document(eventId).collection("votes")
        .whereEqualTo("eventId", eventId)
        .snapshots()
        .map { it.toObjects(PotmVote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .guardStream(OperationType.LIST, "events/$eventId/votes", uid)
    )
  }

  suspend fun votePotm(eventId: String, player: Player, voterName: String): Result<Unit> =
    runMutation(OperationType.CREATE, "events/$eventId/votes") {
      val uid = requireUserId()
      val voteRef = db.collection("events").document(eventId).collection("votes").document(uid)
      if (voteRef.get().await().exists()) {
        error("You have already cast your Player-of-the-Match vote.")
      }
      voteRef.set(
        mapOf(
          "userId" to uid,
          "eventId" to eventId,
          "playerId" to player.id,
          "playerName" to player.name,
          "voterName" to voterName.take(80),
          "createdAt" to FieldValue.serverTimestamp(),
        ).clean()
      ).await()
      db.collection("events").document(eventId).collection("players").document(player.id).update(
        mapOf(
          "potmVotes" to FieldValue.increment(1L),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    }

  fun observeRatings(eventId: String): Flow<List<ScreeningRating>> = flow {
    val uid = requireUserId()
    emitAll(
      db.collection("events").document(eventId).collection("ratings")
        .whereEqualTo("eventId", eventId)
        .snapshots()
        .map { it.toObjects(ScreeningRating::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .guardStream(OperationType.LIST, "events/$eventId/ratings", uid)
    )
  }

  suspend fun submitRating(
    eventId: String,
    userName: String,
    venue: Int,
    screen: Int,
    sound: Int,
    crowd: Int,
    note: String,
  ): Result<Unit> = runMutation(OperationType.WRITE, "events/$eventId/ratings") {
    val uid = requireUserId()
    val ref = db.collection("events").document(eventId).collection("ratings").document(uid)
    val snap = ref.get().await()
    if (snap.exists()) {
      ref.update(
        mapOf(
          "venueStars" to venue.coerceIn(1, 5),
          "screenStars" to screen.coerceIn(1, 5),
          "soundStars" to sound.coerceIn(1, 5),
          "crowdStars" to crowd.coerceIn(1, 5),
          "note" to note.trim().take(300),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    } else {
      ref.set(
        mapOf(
          "userId" to uid,
          "eventId" to eventId,
          "userName" to userName.take(80),
          "venueStars" to venue.coerceIn(1, 5),
          "screenStars" to screen.coerceIn(1, 5),
          "soundStars" to sound.coerceIn(1, 5),
          "crowdStars" to crowd.coerceIn(1, 5),
          "note" to note.trim().take(300),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).clean()
      ).await()
    }
  }

  fun observePhotos(eventId: String): Flow<List<MatchPhoto>> = flow {
    val uid = requireUserId()
    emitAll(
      db.collection("events").document(eventId).collection("photos")
        .whereEqualTo("eventId", eventId)
        .snapshots()
        .map { snap ->
          snap.toObjects(MatchPhoto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .guardStream(OperationType.LIST, "events/$eventId/photos", uid)
    )
  }

  suspend fun uploadPhoto(
    event: ScreeningEvent,
    uploaderName: String,
    caption: String,
    imageUri: String,
    colorHex: String,
  ): Result<Unit> = runMutation(OperationType.CREATE, "events/${event.id}/photos") {
    val uid = requireUserId()
    val ref = db.collection("events").document(event.id).collection("photos").document()
    ref.set(
      mapOf(
        "userId" to uid,
        "eventId" to event.id,
        "eventOwnerId" to event.ownerId,
        "uploaderName" to uploaderName.take(80),
        "caption" to caption.trim().take(240).ifEmpty { "Matchday moments" },
        "imageUri" to imageUri.take(500),
        "colorHex" to colorHex,
        "reportedFlag" to false,
        "reportReason" to "",
        "removedFlag" to false,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).clean()
    ).await()
  }

  suspend fun reportPhoto(eventId: String, photoId: String, reason: String): Result<Unit> =
    runMutation(OperationType.UPDATE, "events/$eventId/photos/$photoId") {
      val uid = requireUserId()
      db.collection("events").document(eventId).collection("photos").document(photoId).update(
        mapOf(
          "reportedFlag" to true,
          "reportReason" to reason.trim().take(240),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      db.collection("reports").document().set(
        mapOf(
          "reporterUid" to uid,
          "targetType" to "PHOTO",
          "targetId" to photoId,
          "eventId" to eventId,
          "reason" to reason.trim().take(300),
          "status" to "OPEN",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).clean()
      ).await()
    }

  suspend fun moderatePhoto(eventId: String, photoId: String, remove: Boolean): Result<Unit> =
    runMutation(OperationType.UPDATE, "events/$eventId/photos/$photoId") {
      db.collection("events").document(eventId).collection("photos").document(photoId).update(
        mapOf(
          "removedFlag" to remove,
          "reportedFlag" to false,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    }

  // --- VENUES & BOOKINGS ---
  fun observeApprovedVenues(): Flow<List<Venue>> = flow {
    val uid = requireUserId()
    emitAll(
      db.collection("venues")
        .whereEqualTo("status", "APPROVED")
        .snapshots()
        .map { it.toObjects(Venue::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .guardStream(OperationType.LIST, "venues", uid)
    )
  }

  fun observeBookingRequests(userId: String): Flow<List<BookingRequest>> = flow {
    val uid = requireUserId()
    emitAll(
      db.collection("booking_requests")
        .whereEqualTo("clubOwnerId", userId)
        .snapshots()
        .map { it.toObjects(BookingRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .guardStream(OperationType.LIST, "booking_requests", uid)
    )
  }

  suspend fun sendBookingRequest(
    club: Club,
    venue: Venue,
    dateLabel: String,
    headcount: Int,
    note: String,
  ): Result<Unit> = runMutation(OperationType.CREATE, "booking_requests") {
    val uid = requireUserId()
    db.collection("booking_requests").document().set(
      mapOf(
        "clubOwnerId" to uid,
        "venueOwnerId" to venue.ownerId,
        "clubId" to club.id,
        "clubName" to club.name,
        "venueId" to venue.id,
        "venueName" to venue.name,
        "eventDateLabel" to dateLabel.trim().take(80),
        "expectedHeadcount" to headcount.coerceIn(1, 5000),
        "note" to note.trim().take(300),
        "status" to BookingStatus.PENDING.name,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).clean()
    ).await()
  }

  suspend fun updateBookingStatus(requestId: String, status: BookingStatus): Result<Unit> =
    runMutation(OperationType.UPDATE, "booking_requests/$requestId") {
      db.collection("booking_requests").document(requestId).update(
        mapOf(
          "status" to status.name,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
    }

  fun observeMyReports(userId: String): Flow<List<ModerationReport>> = flow {
    val uid = requireUserId()
    emitAll(
      db.collection("reports")
        .whereEqualTo("reporterUid", userId)
        .snapshots()
        .map { it.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .guardStream(OperationType.LIST, "reports", uid)
    )
  }

  // --- FIRST-TIME STARTER WORKSPACE SEEDING (REAL FIRESTORE DOCS UNDER AUTH UID) ---
  suspend fun seedStarterWorkspaceIfEmpty(userId: String, userName: String): Result<Unit> =
    runMutation(OperationType.WRITE, "seed/$userId") {
      val existingClubs = db.collection("clubs").whereEqualTo("ownerId", userId).get().await()
      if (!existingClubs.isEmpty) return@runMutation

      val clubId = "club_${userId.take(10)}_1"
      val clubRef = db.collection("clubs").document(clubId)
      clubRef.set(
        mapOf(
          "ownerId" to userId,
          "name" to "Bandra Gooners",
          "city" to "Mumbai",
          "supportedTeam" to "Arsenal",
          "description" to "Official-style supporter screenings with 4K projection, pre-match quizzes, and chant nights in Bandra West.",
          "crestColorHex" to "#854DFF",
          "organiserLabel" to userName,
          "volunteerCount" to 3,
          "status" to "APPROVED",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).clean()
      ).await()

      val venueId = "venue_${userId.take(10)}_1"
      db.collection("venues").document(venueId).set(
        mapOf(
          "ownerId" to userId,
          "name" to "Pitchside Taproom",
          "city" to "Mumbai",
          "address" to "Linking Road, Bandra West, Mumbai",
          "mapLink" to "https://maps.google.com/?q=Bandra+West+Mumbai",
          "capacity" to 70,
          "amenities" to "4K 180\" Screen · Surround Audio · Commentary Feed · Food & Beverage",
          "avgRating" to 4.8,
          "status" to "APPROVED",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).clean()
      ).await()

      val venue2Id = "venue_${userId.take(10)}_2"
      db.collection("venues").document(venue2Id).set(
        mapOf(
          "ownerId" to userId,
          "name" to "Dribble Lounge Indiranagar",
          "city" to "Bengaluru",
          "address" to "100 Feet Road, Indiranagar, Bengaluru",
          "mapLink" to "https://maps.google.com/?q=Indiranagar+Bengaluru",
          "capacity" to 90,
          "amenities" to "Dual OLED Walls · Stadium Acoustics · Rooftop Tier · Commercial Broadcast Ready",
          "avgRating" to 4.6,
          "status" to "APPROVED",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).clean()
      ).await()

      val ev1Id = "ev_${userId.take(10)}_derby"
      db.collection("events").document(ev1Id).set(
        mapOf(
          "ownerId" to userId,
          "clubId" to clubId,
          "clubName" to "Bandra Gooners",
          "city" to "Mumbai",
          "supportedTeam" to "Arsenal",
          "matchTitle" to "Arsenal vs Spurs",
          "homeTeam" to "Arsenal",
          "awayTeam" to "Spurs",
          "homeScore" to 2,
          "awayScore" to 1,
          "kickoffLabel" to "Sun, 27 Dec · 19:30",
          "doorsOpenLabel" to "Sun, 27 Dec · 18:30",
          "rsvpDeadlineLabel" to "Sun, 27 Dec · 17:00",
          "venueName" to "Pitchside Taproom",
          "mapLink" to "https://maps.google.com/?q=Bandra+West+Mumbai",
          "capacity" to 60,
          "minHeadcount" to 30,
          "feeInr" to 450,
          "inclusions" to "1 beverage token + reserved seat + matchday quiz",
          "refundPolicy" to "Full refund if cancelled before doors open. Gateway fees borne by club on postponement.",
          "state" to "CONFIRMED",
          "visibility" to "PUBLIC",
          "potmOpen" to true,
          "kickoffLocked" to false,
          "seatsTaken" to 9,
          "totalCollected" to 3150,
          "totalCheckedIn" to 3,
          "staffUids" to listOf(userId),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).clean()
      ).await()

      val ev2Id = "ev_${userId.take(10)}_ucl"
      db.collection("events").document(ev2Id).set(
        mapOf(
          "ownerId" to userId,
          "clubId" to clubId,
          "clubName" to "Bandra Gooners",
          "city" to "Mumbai",
          "supportedTeam" to "Arsenal",
          "matchTitle" to "Arsenal vs Bayern",
          "homeTeam" to "Arsenal",
          "awayTeam" to "Bayern",
          "homeScore" to 0,
          "awayScore" to 0,
          "kickoffLabel" to "Wed, 30 Dec · 01:30",
          "doorsOpenLabel" to "Wed, 30 Dec · 00:45",
          "rsvpDeadlineLabel" to "Tue, 29 Dec · 22:00",
          "venueName" to "Pitchside Taproom",
          "mapLink" to "https://maps.google.com/?q=Bandra+West+Mumbai",
          "capacity" to 45,
          "minHeadcount" to 25,
          "feeInr" to 350,
          "inclusions" to "Coffee bar + midnight snacks voucher",
          "refundPolicy" to "Refunds credited within 3 business days on club cancellation.",
          "state" to "OPEN",
          "visibility" to "PUBLIC",
          "potmOpen" to false,
          "kickoffLocked" to false,
          "seatsTaken" to 2,
          "totalCollected" to 700,
          "totalCheckedIn" to 0,
          "staffUids" to listOf(userId),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).clean()
      ).await()

      // Starter RSVPs for Derby
      val sampleRsvps = listOf(
        Triple(userName, "+919820112233", Triple(3, 1, "PAID" to "GATEWAY")),
        Triple("Rohan Mehta", "+919811223344", Triple(2, 2, "PAID" to "UPI_MANUAL")),
        Triple("Kavya Rao", "+919930445566", Triple(2, 0, "PENDING" to "UPI_MANUAL")),
        Triple("Dev Sharma", "+919845778899", Triple(2, 0, "PAID" to "GATEWAY")),
        Triple("Zoya Khan", "+919765112299", Triple(1, 0, "WAITLISTED" to "UPI_MANUAL")),
      )
      sampleRsvps.forEachIndexed { idx, (name, phone, meta) ->
        val (seats, checkedIn, pay) = meta
        val (status, method) = pay
        db.collection("events").document(ev1Id).collection("rsvps").document("rsvp_${idx + 1}").set(
          mapOf(
            "userId" to userId,
            "eventId" to ev1Id,
            "eventOwnerId" to userId,
            "staffUids" to listOf(userId),
            "userName" to name,
            "userPhone" to phone,
            "seatCount" to seats,
            "checkedInCount" to checkedIn,
            "paymentMethod" to method,
            "paymentStatus" to status,
            "amountPaid" to if (status == "WAITLISTED") 0 else seats * 450,
            "receiptCode" to "RCP-10${idx + 1}",
            "passCode" to "FZ-DRB${idx + 101}",
            "walkInFlag" to false,
            "holdExpiresAtMs" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).clean()
        ).await()
      }

      // Starter players for POTM voting
      listOf(
        Triple("Bukayo Saka", 7, "RW · Arsenal" to "#00B15A"),
        Triple("Martin Odegaard", 8, "CM · Arsenal" to "#854DFF"),
        Triple("Declan Rice", 41, "DM · Arsenal" to "#1A96FF"),
        Triple("Son Heung-min", 7, "FW · Spurs" to "#F97316"),
      ).forEachIndexed { i, (pName, num, posColor) ->
        val (posTeam, hex) = posColor
        val parts = posTeam.split(" · ")
        db.collection("events").document(ev1Id).collection("players").document("pl_${i + 1}").set(
          mapOf(
            "eventId" to ev1Id,
            "eventOwnerId" to userId,
            "name" to pName,
            "shirtNumber" to num,
            "position" to parts[0],
            "team" to parts[1],
            "accentHex" to hex,
            "potmVotes" to listOf(18, 12, 9, 4)[i],
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).clean()
        ).await()
      }

      // Starter photo wall cards
      listOf(
        Triple("Full house kickoff roar!", "#854DFF", "Rohan Mehta"),
        Triple("North London scarf wall at Bandra", "#00B15A", "Kavya Rao"),
        Triple("Halftime quiz winners table", "#F97316", userName),
      ).forEachIndexed { i, (cap, hex, by) ->
        db.collection("events").document(ev1Id).collection("photos").document("ph_${i + 1}").set(
          mapOf(
            "userId" to userId,
            "eventId" to ev1Id,
            "eventOwnerId" to userId,
            "uploaderName" to by,
            "caption" to cap,
            "imageUri" to "",
            "colorHex" to hex,
            "reportedFlag" to false,
            "reportReason" to "",
            "removedFlag" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).clean()
        ).await()
      }

      // Starter badges & notifications
      listOf(
        Triple("Derby Regular", "5+ screenings attended in a row", "#854DFF" to true),
        Triple("Priority RSVP", "Early access window on marquee fixtures", "#00B15A" to true),
        Triple("Oracle", "Exact scoreline prediction winner", "#F97316" to false),
      ).forEachIndexed { i, (t, s, meta) ->
        val (hex, earned) = meta
        db.collection("users").document(userId).collection("badges").document("bdg_${i + 1}").set(
          mapOf(
            "userId" to userId,
            "title" to t,
            "subtitle" to s,
            "accentHex" to hex,
            "earnedFlag" to earned,
            "createdAt" to FieldValue.serverTimestamp(),
          ).clean()
        ).await()
      }

      db.collection("users").document(userId).collection("notifications").document("notif_1").set(
        mapOf(
          "userId" to userId,
          "title" to "Screening confirmed!",
          "message" to "Arsenal vs Spurs crossed minimum headcount. Doors open Sun, 27 Dec at 18:30.",
          "kind" to "RSVP",
          "eventId" to ev1Id,
          "readFlag" to false,
          "createdAt" to FieldValue.serverTimestamp(),
        ).clean()
      ).await()

      db.collection("booking_requests").document("bk_${userId.take(8)}_1").set(
        mapOf(
          "clubOwnerId" to userId,
          "venueOwnerId" to userId,
          "clubId" to clubId,
          "clubName" to "Bandra Gooners",
          "venueId" to venue2Id,
          "venueName" to "Dribble Lounge Indiranagar",
          "eventDateLabel" to "Sat, 9 Jan · 21:00",
          "expectedHeadcount" to 65,
          "note" to "Away-day meetup screening with big screen audio feed",
          "status" to "PENDING",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).clean()
      ).await()
    }

  private suspend fun runMutation(
    op: OperationType,
    path: String,
    block: suspend () -> Unit,
  ): Result<Unit> = try {
    block()
    Result.success(Unit)
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, op, path)
    Result.failure(e)
  }

  private suspend fun <T> runMutationValue(
    op: OperationType,
    path: String,
    block: suspend () -> T,
  ): Result<T> = try {
    Result.success(block())
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    handleFirestoreError(e, op, path)
    Result.failure(e)
  }
}
