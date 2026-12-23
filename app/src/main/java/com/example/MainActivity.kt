package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.*
import com.example.ui.MatchroomViewModel
import com.example.ui.components.FloatingBottomDock
import com.example.ui.components.MatchroomTab
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      FanzoneTheme {
        MatchroomApp()
      }
    }
  }
}

private data class DemoSession(
  val name: String,
  val phone: String,
  val city: String,
  val role: UserRole,
  val walkthroughDone: Boolean = false,
)

@Composable
private fun MatchroomApp() {
  val auth = Firebase.auth
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
  val user = currentUser

  var demoSession by remember { mutableStateOf<DemoSession?>(null) }
  val demoTeams = remember { defaultFanzoneTeams() }

  AnimatedContent(
    targetState = Triple(user?.uid, demoSession?.walkthroughDone == true, demoSession),
    transitionSpec = {
      (fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 18 }) togetherWith
        (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 24 })
    },
    label = "root_transition",
  ) { (uid, walkthroughDone, session) ->
    when {
      uid != null -> {
        key(uid) {
          MatchroomWorkspace(
            sessionKey = uid,
            demoSession = null,
            firebaseUid = uid,
            displayName = user?.displayName ?: "Aarav Nair",
            email = user?.email ?: "",
            onExitToOnboarding = {},
          )
        }
      }
      session != null && !walkthroughDone -> {
        WalkthroughScreen(
          role = session.role,
          teams = demoTeams,
          onFinish = {
            demoSession = session.copy(walkthroughDone = true)
          },
          onBackToOnboarding = {
            demoSession = null
          },
        )
      }
      session != null -> {
        key("demo_${session.name}_${session.role}") {
          MatchroomWorkspace(
            sessionKey = "demo_${session.name}_${session.role}",
            demoSession = session,
            firebaseUid = null,
            displayName = session.name,
            email = "demo@fanzone.app",
            onExitToOnboarding = { demoSession = null },
          )
        }
      }
      else -> {
        AuthScreen(
          onContinueDemo = { name, phone, city, role ->
            demoSession = DemoSession(name, phone, city, role, walkthroughDone = false)
          },
          onAuthSuccess = {},
        )
      }
    }
  }
}

@Composable
private fun MatchroomWorkspace(
  sessionKey: String,
  demoSession: DemoSession?,
  firebaseUid: String?,
  displayName: String,
  email: String,
  onExitToOnboarding: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val haptics = LocalHapticFeedback.current
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val vm: MatchroomViewModel = viewModel(
    key = sessionKey,
    factory = viewModelFactory {
      initializer {
        if (demoSession != null) {
          MatchroomViewModel(
            repository = null,
            demoStore = MatchroomDemoStore(
              initialName = demoSession.name,
              initialPhone = demoSession.phone,
              initialCity = demoSession.city,
              initialRole = demoSession.role,
            ),
            currentUserId = "demo_fan_01",
            initialDisplayName = demoSession.name,
            initialEmail = email,
          )
        } else {
          val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
          val databaseId = app.getString(R.string.firestore_database_id)
          val db = FirebaseFirestore.getInstance(databaseId)
          MatchroomViewModel(
            repository = MatchroomRepository(db, Firebase.auth),
            demoStore = null,
            currentUserId = firebaseUid!!,
            initialDisplayName = displayName,
            initialEmail = email,
          )
        }
      }
    },
  )

  val profile by vm.profile.collectAsStateWithLifecycle()
  val role by vm.currentRole.collectAsStateWithLifecycle()
  val clubs by vm.clubs.collectAsStateWithLifecycle()
  val events by vm.events.collectAsStateWithLifecycle()
  val activeEvent by vm.activeEvent.collectAsStateWithLifecycle()
  val rsvps by vm.activeRsvps.collectAsStateWithLifecycle()
  val checkIns by vm.activeCheckIns.collectAsStateWithLifecycle()
  val players by vm.activePlayers.collectAsStateWithLifecycle()
  val predictions by vm.activePredictions.collectAsStateWithLifecycle()
  val votes by vm.activeVotes.collectAsStateWithLifecycle()
  val ratings by vm.activeRatings.collectAsStateWithLifecycle()
  val photos by vm.activePhotos.collectAsStateWithLifecycle()
  val notifications by vm.notifications.collectAsStateWithLifecycle()
  val badges by vm.badges.collectAsStateWithLifecycle()
  val venues by vm.venues.collectAsStateWithLifecycle()
  val bookingRequests by vm.bookingRequests.collectAsStateWithLifecycle()
  val teams by vm.teams.collectAsStateWithLifecycle()
  val fixtures by vm.fixtures.collectAsStateWithLifecycle()
  val localRatings by vm.localRatings.collectAsStateWithLifecycle()
  val offlineMode by vm.offlineCheckInMode.collectAsStateWithLifecycle()
  val hideAmounts by vm.hideAmounts.collectAsStateWithLifecycle()
  val feedback by vm.feedback.collectAsStateWithLifecycle()
  val isBootstrapping by vm.isBootstrapping.collectAsStateWithLifecycle()

  var selectedTab by remember { mutableStateOf(MatchroomTab.HOME) }
  var secondaryScreen by remember { mutableStateOf<String?>(null) } // "fixtures" or "ratings"
  var showCreateEvent by remember { mutableStateOf(false) }
  var rsvpTargetEvent by remember { mutableStateOf<ScreeningEvent?>(null) }
  var showWalkIn by remember { mutableStateOf(false) }
  var showRoleSheet by remember { mutableStateOf(false) }
  var showNotifications by remember { mutableStateOf(false) }
  var showAddPlayer by remember { mutableStateOf(false) }
  var editClubTarget by remember { mutableStateOf<Club?>(null) }
  var bookingVenueTarget by remember { mutableStateOf<Venue?>(null) }
  var reportPhotoTarget by remember { mutableStateOf<MatchPhoto?>(null) }

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(feedback) {
    val fb = feedback ?: return@LaunchedEffect
    if (fb.isError) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    snackbarHostState.showSnackbar(fb.message, duration = SnackbarDuration.Short)
    vm.clearFeedback()
  }

  BackHandler(enabled = secondaryScreen != null || selectedTab != MatchroomTab.HOME) {
    if (secondaryScreen != null) secondaryScreen = null
    else selectedTab = MatchroomTab.HOME
  }

  fun shareText(title: String, text: String) {
    val sendIntent = Intent().apply {
      action = Intent.ACTION_SEND
      putExtra(Intent.EXTRA_TEXT, text)
      type = "text/plain"
    }
    runCatching { context.startActivity(Intent.createChooser(sendIntent, title)) }
  }

  fun handleSignOut() {
    if (vm.isDemoMode) {
      onExitToOnboarding()
    } else {
      signOutUser(credentialManager, scope)
    }
  }

  Box(modifier = Modifier.fillMaxSize().background(PureWhite)) {
    if (isBootstrapping && events.isEmpty()) {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
          CircularProgressIndicator(color = PitchBlack)
          Text("Setting up your club workspace…", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
      }
    } else {
      AnimatedContent(
        targetState = secondaryScreen to selectedTab,
        transitionSpec = {
          (fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 28 }) togetherWith
            fadeOut(tween(140))
        },
        label = "tab_transition",
      ) { (overlay, tab) ->
        when {
          overlay == "fixtures" -> FixturesScreen(
            fixtures = fixtures,
            teams = teams,
            events = events,
            onBack = { secondaryScreen = null },
            onRsvpEvent = {
              vm.selectEvent(it.id)
              rsvpTargetEvent = it
            },
            onRateFixtureEvent = {
              vm.selectEvent(it.id)
              secondaryScreen = "ratings"
            },
          )
          overlay == "ratings" -> PlayerRatingsScreen(
            role = role,
            events = events,
            activeEvent = activeEvent,
            players = players,
            teams = teams,
            localRatings = localRatings,
            onBack = { secondaryScreen = null },
            onSelectEvent = vm::selectEvent,
            onRatePlayer = vm::ratePlayer,
            onAddPlayer = { showAddPlayer = true },
          )
          tab == MatchroomTab.HOME -> HomeScreen(
            profile = profile,
            role = role,
            events = events,
            fixtures = fixtures,
            teams = teams,
            activeEvent = activeEvent,
            rsvps = rsvps,
            unreadNotifications = notifications.count { !it.readFlag },
            hideAmounts = hideAmounts,
            onToggleHideAmounts = vm::toggleHideAmounts,
            onOpenRoleSheet = { showRoleSheet = true },
            onOpenNotifications = { showNotifications = true },
            onQuickCreate = { showCreateEvent = true },
            onQuickRsvp = { rsvpTargetEvent = it },
            onOpenCheckIn = { selectedTab = MatchroomTab.PASSES },
            onOpenHub = { selectedTab = MatchroomTab.HUB },
            onOpenDiscover = { selectedTab = MatchroomTab.DISCOVER },
            onOpenFixtures = { secondaryScreen = "fixtures" },
            onOpenRatings = { secondaryScreen = "ratings" },
            onShareEvent = { shareText("Share screening on WhatsApp", vm.buildWhatsAppShareText(it)) },
            onSelectEvent = vm::selectEvent,
          )
          tab == MatchroomTab.DISCOVER -> DiscoverEventsScreen(
            role = role,
            events = events,
            teams = teams,
            clubs = clubs,
            venues = venues,
            bookingRequests = bookingRequests,
            onCreateEvent = { showCreateEvent = true },
            onRsvpEvent = {
              vm.selectEvent(it.id)
              rsvpTargetEvent = it
            },
            onShareEvent = { shareText("Share screening on WhatsApp", vm.buildWhatsAppShareText(it)) },
            onDuplicateEvent = vm::duplicateEvent,
            onChangeState = vm::setEventState,
            onEditClub = { editClubTarget = it },
            onRequestBooking = { bookingVenueTarget = it },
            onRespondBooking = vm::respondBookingRequest,
            onOpenPasses = {
              vm.selectEvent(it.id)
              selectedTab = MatchroomTab.PASSES
            },
            onOpenFixtures = { secondaryScreen = "fixtures" },
            onOpenRatings = {
              vm.selectEvent(it.id)
              secondaryScreen = "ratings"
            },
          )
          tab == MatchroomTab.PASSES || tab == MatchroomTab.ACTION -> PassesCheckInScreen(
            role = role,
            event = activeEvent,
            teams = teams,
            rsvps = rsvps,
            checkIns = checkIns,
            offlineMode = offlineMode,
            onToggleOffline = vm::toggleOfflineCheckInMode,
            onOpenWalkIn = { showWalkIn = true },
            onScanPassCode = vm::scanPassCode,
            onCheckInSeats = vm::checkInRsvp,
            onMarkPayment = vm::markRsvpPayment,
            onCancelRsvp = vm::cancelRsvp,
            onShareEvent = { shareText("Share screening on WhatsApp", vm.buildWhatsAppShareText(it)) },
          )
          else -> HubDashboardScreen(
            role = role,
            profile = profile,
            event = activeEvent,
            teams = teams,
            rsvps = rsvps,
            players = players,
            predictions = predictions,
            votes = votes,
            ratings = ratings,
            photos = photos,
            badges = badges,
            currentUserId = vm.currentUserId,
            onExportCsv = { ev, list ->
              shareText("Export ${ev.matchTitle} CSV", vm.buildCsvExport(ev, list))
            },
            onSubmitPrediction = vm::submitPrediction,
            onVotePotm = vm::votePotm,
            onAddPlayer = { showAddPlayer = true },
            onOpenRatings = { secondaryScreen = "ratings" },
            onTogglePotm = { ev ->
              vm.setEventState(ev, safeEnum(ev.state, EventState.CONFIRMED), openPotm = !ev.potmOpen)
            },
            onSubmitRating = vm::submitRating,
            onUploadPhoto = vm::uploadPhoto,
            onReportPhoto = { reportPhotoTarget = it },
            onModeratePhoto = vm::moderatePhoto,
          )
        }
      }
    }

    SnackbarHost(
      hostState = snackbarHostState,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(bottom = 86.dp, start = 20.dp, end = 20.dp),
    ) { data ->
      Snackbar(
        shape = RoundedCornerShape(16.dp),
        containerColor = PitchBlack,
        contentColor = PureWhite,
      ) {
        Text(data.visuals.message, style = MaterialTheme.typography.bodySmall)
      }
    }

    FloatingBottomDock(
      selectedTab = selectedTab,
      onSelectTab = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        secondaryScreen = null
        selectedTab = it
      },
      onCenterAction = {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        when (role) {
          UserRole.FAN -> activeEvent?.let { rsvpTargetEvent = it } ?: run { showCreateEvent = true }
          UserRole.VOLUNTEER -> {
            selectedTab = MatchroomTab.PASSES
            showWalkIn = true
          }
          else -> showCreateEvent = true
        }
      },
      modifier = Modifier.align(Alignment.BottomCenter),
    )

    if (showCreateEvent) {
      CreateEventSheet(onDismiss = { showCreateEvent = false }, onCreate = vm::createEvent)
    }

    rsvpTargetEvent?.let { ev ->
      RsvpSheet(
        event = ev,
        teams = teams,
        defaultName = profile?.displayName ?: displayName,
        defaultPhone = profile?.phone.orEmpty(),
        onDismiss = { rsvpTargetEvent = null },
        onSubmit = { name, phone, seats, method -> vm.createRsvp(ev, name, phone, seats, method, walkIn = false) },
      )
    }

    if (showWalkIn && activeEvent != null) {
      WalkInSheet(
        event = activeEvent!!,
        onDismiss = { showWalkIn = false },
        onSubmit = { name, phone, seats, method -> vm.createRsvp(activeEvent!!, name, phone, seats, method, walkIn = true) },
      )
    }

    if (showRoleSheet) {
      RoleProfileSheet(
        profile = profile,
        currentRole = role,
        hideAmounts = hideAmounts,
        onToggleHideAmounts = vm::toggleHideAmounts,
        onSwitchRole = vm::switchRole,
        onSaveProfile = vm::saveProfile,
        onDeleteAccount = { vm.deletePersonalData { handleSignOut() } },
        onSignOut = { handleSignOut() },
        onDismiss = { showRoleSheet = false },
      )
    }

    if (showNotifications) {
      NotificationsSheet(
        notifications = notifications,
        onMarkRead = vm::markNotificationRead,
        onDismiss = { showNotifications = false },
      )
    }

    if (showAddPlayer && activeEvent != null) {
      AddPlayerSheet(
        onDismiss = { showAddPlayer = false },
        onAdd = { name, num, pos, team -> vm.addPlayer(activeEvent!!, name, num, pos, team) },
      )
    }

    editClubTarget?.let { club ->
      EditClubSheet(
        club = club,
        onDismiss = { editClubTarget = null },
        onSave = { n, c, t, d, uri, vols -> vm.saveClub(club, n, c, t, d, uri, vols) },
      )
    }

    bookingVenueTarget?.let { venue ->
      BookingRequestSheet(
        venue = venue,
        onDismiss = { bookingVenueTarget = null },
        onSend = { date, count, note -> vm.sendBookingRequest(venue, date, count, note) },
      )
    }

    reportPhotoTarget?.let { photo ->
      ReportPhotoSheet(
        photo = photo,
        onDismiss = { reportPhotoTarget = null },
        onReport = { reason -> vm.reportPhoto(photo.eventId, photo.id, reason) },
      )
    }
  }
}
