package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String) {
  FAN("Fan"),
  ORGANISER("Organiser"),
  VOLUNTEER("Volunteer"),
  VENUE("Venue"),
}

enum class EventState(val label: String) {
  DRAFT("Draft"),
  OPEN("Open"),
  CONFIRMED("Confirmed"),
  FULL("Full"),
  COMPLETED("Completed"),
  CANCELLED("Cancelled"),
}

enum class PaymentMethod(val label: String) {
  GATEWAY("Online Gateway"),
  UPI_MANUAL("Manual UPI"),
  DOOR_CASH("Door Cash"),
  DOOR_UPI("Door UPI"),
}

enum class PaymentStatus(val label: String) {
  PAID("Paid"),
  PENDING("Pending"),
  REFUNDED("Refunded"),
  WAITLISTED("Waitlisted"),
  CANCELLED("Cancelled"),
}

enum class ApprovalStatus(val label: String) {
  PENDING("Pending"),
  APPROVED("Approved"),
  SUSPENDED("Suspended"),
}

enum class BookingStatus(val label: String) {
  PENDING("Pending"),
  ACCEPTED("Accepted"),
  DECLINED("Declined"),
}

inline fun <reified T : Enum<T>> safeEnum(raw: String?, default: T): T =
  enumValues<T>().firstOrNull { it.name == raw } ?: default

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "Fan",
  val email: String = "",
  val phone: String = "",
  val city: String = "Mumbai",
  val supportedTeam: String = "Arsenal",
  val role: String = "ORGANISER",
  val consentAccepted: Boolean = true,
  val matchesAttended: Int = 0,
  val clubsJoined: Int = 1,
  val streakCount: Int = 0,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val message: String = "",
  val kind: String = "REMINDER",
  val eventId: String = "",
  val readFlag: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LoyaltyBadge(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val subtitle: String = "",
  val accentHex: String = "#854DFF",
  val earnedFlag: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Club(
  @DocumentId val id: String = "",
  val ownerId: String = "",
  val name: String = "",
  val city: String = "",
  val supportedTeam: String = "",
  val description: String = "",
  val crestColorHex: String = "#854DFF",
  val crestUri: String = "",
  val organiserLabel: String = "",
  val volunteerCount: Int = 0,
  val status: String = "APPROVED",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Team(
  @DocumentId val id: String = "",
  val name: String = "",
  val shortName: String = "",
  val primaryColorHex: String = "#111111",
  val crestUrl: String = "",
)

@Keep
@IgnoreExtraProperties
data class Fixture(
  @DocumentId val id: String = "",
  val homeTeamId: String = "",
  val awayTeamId: String = "",
  val competition: String = "Premier League",
  val dateGroup: String = "",
  val kickoffLabel: String = "",
  val venueHint: String = "",
  val linkedEventId: String = "",
  val homeScore: Int? = null,
  val awayScore: Int? = null,
  val isFinished: Boolean = false,
)

@Keep
@IgnoreExtraProperties
data class PlayerRating(
  @DocumentId val id: String = "",
  val eventId: String = "",
  val playerId: String = "",
  val userId: String = "",
  val score: Int = 7,
)

@Keep
@IgnoreExtraProperties
data class ScreeningEvent(
  @DocumentId val id: String = "",
  val ownerId: String = "",
  val clubId: String = "",
  val clubName: String = "",
  val city: String = "",
  val supportedTeam: String = "",
  val matchTitle: String = "",
  val homeTeam: String = "",
  val awayTeam: String = "",
  val homeTeamId: String = "",
  val awayTeamId: String = "",
  val competition: String = "Premier League",
  val distanceLabel: String = "2.4 km",
  val homeScore: Int = 0,
  val awayScore: Int = 0,
  val kickoffLabel: String = "",
  val doorsOpenLabel: String = "",
  val rsvpDeadlineLabel: String = "",
  val venueName: String = "",
  val mapLink: String = "",
  val capacity: Int = 50,
  val minHeadcount: Int = 20,
  val feeInr: Int = 0,
  val inclusions: String = "",
  val refundPolicy: String = "Full refund if cancelled before doors open.",
  val state: String = "OPEN",
  val visibility: String = "PUBLIC",
  val potmOpen: Boolean = false,
  val kickoffLocked: Boolean = false,
  val seatsTaken: Int = 0,
  val totalCollected: Int = 0,
  val totalCheckedIn: Int = 0,
  val staffUids: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Rsvp(
  @DocumentId val id: String = "",
  val userId: String = "",
  val eventId: String = "",
  val eventOwnerId: String = "",
  val staffUids: List<String> = emptyList(),
  val userName: String = "",
  val userPhone: String = "",
  val seatCount: Int = 1,
  val checkedInCount: Int = 0,
  val paymentMethod: String = "UPI_MANUAL",
  val paymentStatus: String = "PENDING",
  val amountPaid: Int = 0,
  val receiptCode: String = "",
  val passCode: String = "",
  val walkInFlag: Boolean = false,
  val holdExpiresAtMs: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CheckInLog(
  @DocumentId val id: String = "",
  val eventId: String = "",
  val eventOwnerId: String = "",
  val staffUids: List<String> = emptyList(),
  val rsvpId: String = "",
  val guestName: String = "",
  val passCode: String = "",
  val seatsAdmitted: Int = 1,
  val method: String = "SCAN",
  val status: String = "SUCCESS",
  val offlineCached: Boolean = false,
  val recordedBy: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Player(
  @DocumentId val id: String = "",
  val eventId: String = "",
  val eventOwnerId: String = "",
  val name: String = "",
  val shirtNumber: Int = 0,
  val position: String = "",
  val team: String = "",
  val teamId: String = "",
  val photoUrl: String = "",
  val accentHex: String = "#1A96FF",
  val potmVotes: Int = 0,
  val ratingSum: Double = 0.0,
  val ratingCount: Int = 0,
  val myRating: Int = 0,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val averageRating: Double
    get() = if (ratingCount > 0) ratingSum / ratingCount else 0.0
}

@Keep
@IgnoreExtraProperties
data class Prediction(
  @DocumentId val id: String = "",
  val userId: String = "",
  val eventId: String = "",
  val userName: String = "",
  val homeScore: Int = 0,
  val awayScore: Int = 0,
  val pointsAwarded: Int = 0,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PotmVote(
  @DocumentId val id: String = "",
  val userId: String = "",
  val eventId: String = "",
  val playerId: String = "",
  val playerName: String = "",
  val voterName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ScreeningRating(
  @DocumentId val id: String = "",
  val userId: String = "",
  val eventId: String = "",
  val userName: String = "",
  val venueStars: Int = 5,
  val screenStars: Int = 5,
  val soundStars: Int = 5,
  val crowdStars: Int = 5,
  val note: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MatchPhoto(
  @DocumentId val id: String = "",
  val userId: String = "",
  val eventId: String = "",
  val eventOwnerId: String = "",
  val uploaderName: String = "",
  val caption: String = "",
  val imageUri: String = "",
  val colorHex: String = "#854DFF",
  val reportedFlag: Boolean = false,
  val reportReason: String = "",
  val removedFlag: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Venue(
  @DocumentId val id: String = "",
  val ownerId: String = "",
  val name: String = "",
  val city: String = "",
  val address: String = "",
  val mapLink: String = "",
  val capacity: Int = 60,
  val amenities: String = "",
  val avgRating: Double = 0.0,
  val status: String = "APPROVED",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BookingRequest(
  @DocumentId val id: String = "",
  val clubOwnerId: String = "",
  val venueOwnerId: String = "",
  val clubId: String = "",
  val clubName: String = "",
  val venueId: String = "",
  val venueName: String = "",
  val eventDateLabel: String = "",
  val expectedHeadcount: Int = 40,
  val note: String = "",
  val status: String = "PENDING",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
  @DocumentId val id: String = "",
  val reporterUid: String = "",
  val targetType: String = "PHOTO",
  val targetId: String = "",
  val eventId: String = "",
  val reason: String = "",
  val status: String = "OPEN",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}
