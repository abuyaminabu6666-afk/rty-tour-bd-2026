package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.DeviceLock
import com.example.data.TournamentRepository
import com.example.data.UserProfile
import com.example.notifications.TournamentNotificationHelper
import com.example.ui.AccountOnboardingScreen
import com.example.ui.AdminPanelScreen
import com.example.ui.AppEvent
import com.example.ui.ArenaBackdrop
import com.example.ui.AuthScreen
import com.example.ui.MatchesScreen
import com.example.ui.RegistrationDraftStore
import com.example.ui.ScoreboardAndStandingsHubScreen
import com.example.ui.SupportScreen
import com.example.ui.TopUpScreen
import com.example.ui.TournamentViewModel
import com.example.ui.UiState
import com.example.ui.WalletScreen
import com.example.ui.attemptAutoSignIn
import com.example.ui.signOut
import com.example.ui.theme.BlazeAmber
import com.example.ui.theme.BlazeGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.TournamentHubTheme
import com.example.ui.theme.VictoryGreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class MainTab(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  MATCHES("ম্যাচ", Icons.Filled.SportsEsports, Icons.Outlined.SportsEsports, "nav_matches"),
  TOP_UP("টপ-আপ", Icons.Filled.Diamond, Icons.Outlined.Diamond, "nav_topup"),
  RANKING("র‍্যাঙ্কিং", Icons.Filled.Leaderboard, Icons.Outlined.Leaderboard, "nav_ranking"),
  WALLET("ওয়ালেট", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_wallet"),
  SUPPORT("সাপোর্ট", Icons.Filled.SupportAgent, Icons.Outlined.SupportAgent, "nav_support"),
  ADMIN("অ্যাডমিন", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin"),
}

class MainActivity : ComponentActivity() {
  private var launchMatchId by mutableStateOf<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    launchMatchId = intent?.getStringExtra(TournamentNotificationHelper.EXTRA_MATCH_ID)
    enableEdgeToEdge()
    setContent {
      TournamentHubTheme {
        AppContent(
          deepLinkMatchId = launchMatchId,
          onConsumedDeepLink = { launchMatchId = null },
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    val matchId = intent.getStringExtra(TournamentNotificationHelper.EXTRA_MATCH_ID)
    if (!matchId.isNullOrBlank()) {
      launchMatchId = matchId
    }
  }
}

@Composable
fun AppContent(
  deepLinkMatchId: String? = null,
  onConsumedDeepLink: () -> Unit = {},
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
  var pendingAdminEntry by rememberSaveable { mutableStateOf(false) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = { currentUser = Firebase.auth.currentUser },
      onUnauthenticated = {},
      scope = scope,
    )
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(
      onAuthSuccess = { isAdminLoginIntent ->
        pendingAdminEntry = isAdminLoginIntent
        currentUser = Firebase.auth.currentUser
      },
    )
  } else {
    val uid = user.uid
    key(uid) {
      val tournamentViewModel: TournamentViewModel =
        viewModel(
          key = uid,
          factory =
            viewModelFactory {
              initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val draft = RegistrationDraftStore.peekDraft(app)
                TournamentViewModel(
                  repository = TournamentRepository(db),
                  currentUserId = uid,
                  appContext = app.applicationContext,
                  pendingEmail = draft.email,
                  pendingPhone = draft.phone,
                  pendingPassHash = draft.passHash,
                )
              }
            },
        )
      AuthenticatedGate(
        viewModel = tournamentViewModel,
        deepLinkMatchId = deepLinkMatchId,
        pendingAdminEntry = pendingAdminEntry,
        onConsumedAdminEntry = { pendingAdminEntry = false },
        onConsumedDeepLink = onConsumedDeepLink,
        onSignOut = {
          pendingAdminEntry = false
          signOut(credentialManager = credentialManager, scope = scope)
        },
      )
    }
  }
}

@Composable
private fun AuthenticatedGate(
  viewModel: TournamentViewModel,
  deepLinkMatchId: String?,
  pendingAdminEntry: Boolean,
  onConsumedAdminEntry: () -> Unit,
  onConsumedDeepLink: () -> Unit,
  onSignOut: () -> Unit,
) {
  val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
  val isSuperAdmin by viewModel.isSuperAdmin.collectAsStateWithLifecycle()
  val isAdminPanelUser by viewModel.isAdminPanelUser.collectAsStateWithLifecycle()
  val staffRoleResolved by viewModel.staffRoleResolved.collectAsStateWithLifecycle()
  val deviceLockConflict by viewModel.deviceLockConflict.collectAsStateWithLifecycle()
  val deviceLockResolved by viewModel.deviceLockResolved.collectAsStateWithLifecycle()
  val deviceSecurity by viewModel.deviceSecurityState.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

  if (pendingAdminEntry && !staffRoleResolved) {
    ArenaBackdrop {
      Column(
        modifier = Modifier.align(Alignment.Center).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        CircularProgressIndicator(color = BlazeAmber)
        Text(
          text = "অ্যাডমিন অনুমতি যাচাই করা হচ্ছে...",
          style = MaterialTheme.typography.titleSmall,
          color = BlazeGold,
          fontWeight = FontWeight.Bold,
        )
      }
    }
    return
  }

  if (pendingAdminEntry && staffRoleResolved && !isAdminPanelUser) {
    BackHandler { onSignOut() }
    AdminUnauthorizedGateScreen(
      email = viewModel.currentUserEmail,
      onSignOut = onSignOut,
      onContinueAsPlayer = onConsumedAdminEntry,
    )
    return
  }

  // Enforce 1-Registration-Per-Device Lock (existing registered accounts from other devices can always log in)
  val lockConflict = deviceLockConflict
  if (lockConflict != null && staffRoleResolved && !isSuperAdmin) {
    val context = LocalContext.current
    BackHandler {
      RegistrationDraftStore.clearDraft(context)
      onSignOut()
    }
    DeviceLockedGateScreen(
      lock = lockConflict,
      currentDeviceHash = deviceSecurity.deviceHash,
      onSignOut = {
        RegistrationDraftStore.clearDraft(context)
        onSignOut()
      },
    )
    return
  }

  when (val state = profileState) {
    is UiState.Loading -> {
      ArenaBackdrop {
        CircularProgressIndicator(
          color = BlazeAmber,
          modifier = Modifier.align(Alignment.Center),
        )
      }
    }
    is UiState.Success -> {
      val profile = state.data
      if (profile != null && profile.banned && !isSuperAdmin) {
        BannedAccountGateScreen(profile = profile, onSignOut = onSignOut)
      } else if (profile != null && !profile.accountCompleted) {
        if (!deviceLockResolved && !isSuperAdmin) {
          ArenaBackdrop {
            CircularProgressIndicator(
              color = BlazeAmber,
              modifier = Modifier.align(Alignment.Center),
            )
          }
        } else {
          val context = LocalContext.current
          AccountOnboardingScreen(
            profile = profile,
            initialEmail = viewModel.pendingEmail,
            initialPhone = viewModel.pendingPhone,
            hasInitialPassHash = !viewModel.pendingPassHash.isNullOrBlank(),
            isBusy = isBusy,
            onSaveProfile = { name, email, ign, ffUid, phone, newPassword ->
              viewModel.saveAccountProfile(name, email, ign, ffUid, phone, newPassword) {
                RegistrationDraftStore.clearDraft(context)
              }
            },
            onSignOut = {
              RegistrationDraftStore.clearDraft(context)
              onSignOut()
            },
          )
        }
      } else {
        MainTournamentShell(
          viewModel = viewModel,
          deepLinkMatchId = deepLinkMatchId,
          pendingAdminEntry = pendingAdminEntry,
          onConsumedAdminEntry = onConsumedAdminEntry,
          onConsumedDeepLink = onConsumedDeepLink,
          onSignOut = onSignOut,
        )
      }
    }
    is UiState.Error -> {
      MainTournamentShell(
        viewModel = viewModel,
        deepLinkMatchId = deepLinkMatchId,
        pendingAdminEntry = pendingAdminEntry,
        onConsumedAdminEntry = onConsumedAdminEntry,
        onConsumedDeepLink = onConsumedDeepLink,
        onSignOut = onSignOut,
      )
    }
  }
}

@Composable
private fun BannedAccountGateScreen(
  profile: UserProfile,
  onSignOut: () -> Unit,
) {
  ArenaBackdrop {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(24.dp)
        .widthIn(max = 480.dp)
        .align(Alignment.Center),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface.copy(alpha = 0.86f)),
        border = BorderStroke(1.5.dp, LiveCrimson),
        shape = RoundedCornerShape(22.dp),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(Icons.Filled.GppBad, contentDescription = "অ্যাকাউন্ট স্থগিত", tint = LiveCrimson, modifier = Modifier.size(56.dp))
          Text("অ্যাকাউন্ট স্থগিত করা হয়েছে", style = MaterialTheme.typography.headlineSmall, color = LiveCrimson, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
          Text(
            text = "RTY Anti-Cheat Shield এর নিয়ম ভঙ্গ করার কারণে আপনার অ্যাকাউন্টটি ব্লক করা হয়েছে।",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
          )
          if (!profile.banReason.isNullOrBlank()) {
            Text(
              text = "কারণ: ${profile.banReason}",
              style = MaterialTheme.typography.bodySmall,
              color = BlazeGold,
              textAlign = TextAlign.Center,
            )
          }
          Text(
            text = "অ্যান্টি-চিট স্ট্রাইক: ${profile.cheatStrikes} | ডিভাইস: ${profile.deviceHash ?: "-"}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Button(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson, contentColor = Color.White),
          ) {
            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
            Text(" অন্য অ্যাকাউন্টে লগইন করুন", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun MainTournamentShell(
  viewModel: TournamentViewModel,
  deepLinkMatchId: String?,
  pendingAdminEntry: Boolean,
  onConsumedAdminEntry: () -> Unit,
  onConsumedDeepLink: () -> Unit,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  val isSuperAdmin by viewModel.isSuperAdmin.collectAsStateWithLifecycle()
  val isAdminPanelUser by viewModel.isAdminPanelUser.collectAsStateWithLifecycle()
  val staffRoleResolved by viewModel.staffRoleResolved.collectAsStateWithLifecycle()
  val appSettings by viewModel.appSettingsState.collectAsStateWithLifecycle()
  val deviceSecurity by viewModel.deviceSecurityState.collectAsStateWithLifecycle()
  val visibleTabs = remember(isAdminPanelUser) {
    if (isAdminPanelUser) MainTab.entries else MainTab.entries.filter { it != MainTab.ADMIN }
  }
  var currentTab by rememberSaveable { mutableStateOf(MainTab.MATCHES) }
  var showUnauthorizedAdminGate by rememberSaveable { mutableStateOf(false) }
  var telegramBannerDismissed by rememberSaveable { mutableStateOf(false) }
  var focusedScoreboardMatchId by rememberSaveable { mutableStateOf<String?>(null) }
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val joinedMatchAlerts by viewModel.joinedMatchAlerts.collectAsStateWithLifecycle()
  val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()

  LaunchedEffect(isAdminPanelUser, pendingAdminEntry, staffRoleResolved) {
    if (!isAdminPanelUser && currentTab == MainTab.ADMIN) {
      currentTab = MainTab.MATCHES
    }
    if (pendingAdminEntry && staffRoleResolved) {
      if (isAdminPanelUser) {
        showUnauthorizedAdminGate = false
        currentTab = MainTab.ADMIN
        onConsumedAdminEntry()
        snackbarHostState.showSnackbar("RTY TOUR BD Admin Panel-এ স্বাগতম!")
      } else {
        showUnauthorizedAdminGate = true
      }
    }
  }

  // Real-time Anti-Head-Emulator & Anti-Panel Auto-Ban during active/upcoming Mobile-Only matches
  LaunchedEffect(joinedMatchAlerts, appSettings.antiCheatLockEnabled, deviceSecurity.isCleanMobile, isSuperAdmin) {
    if (!isSuperAdmin && appSettings.antiCheatLockEnabled && !deviceSecurity.isCleanMobile) {
      val activeMobileMatch = joinedMatchAlerts.firstOrNull { alert ->
        alert.match.mobileOnly && alert.match.status in listOf("LIVE", "UPCOMING")
      }?.match
      if (activeMobileMatch != null) {
        viewModel.triggerInMatchCheatCheck(
          context = context,
          activeMatchId = activeMobileMatch.id,
          activeMatchTitle = activeMobileMatch.title,
        )
      }
    }
  }

  if (pendingAdminEntry && !staffRoleResolved) {
    ArenaBackdrop {
      Column(
        modifier = Modifier.align(Alignment.Center).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        CircularProgressIndicator(color = BlazeAmber)
        Text(
          text = "অ্যাডমিন অনুমতি যাচাই করা হচ্ছে...",
          style = MaterialTheme.typography.titleSmall,
          color = BlazeGold,
          fontWeight = FontWeight.Bold,
        )
      }
    }
    return
  }

  if (showUnauthorizedAdminGate && !isAdminPanelUser) {
    BackHandler {
      showUnauthorizedAdminGate = false
      onSignOut()
    }
    AdminUnauthorizedGateScreen(
      email = viewModel.currentUserEmail,
      onSignOut = {
        showUnauthorizedAdminGate = false
        onSignOut()
      },
      onContinueAsPlayer = {
        showUnauthorizedAdminGate = false
        onConsumedAdminEntry()
      },
    )
    return
  }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { /* handled cleanly */ }

  LaunchedEffect(Unit) {
    TournamentNotificationHelper.ensureChannel(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      !TournamentNotificationHelper.hasNotificationPermission(context)
    ) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  LaunchedEffect(deepLinkMatchId) {
    if (!deepLinkMatchId.isNullOrBlank()) {
      currentTab = MainTab.MATCHES
      viewModel.selectMatch(deepLinkMatchId)
      onConsumedDeepLink()
    }
  }

  LaunchedEffect(joinedMatchAlerts, matchesState) {
    val allMatches = (matchesState as? UiState.Success)?.data ?: emptyList()
    val snackMessages =
      withContext(Dispatchers.IO) {
        val messages = mutableListOf<String>()
        allMatches.forEach { finished ->
          if (finished.status == "COMPLETED" || finished.status == "CANCELLED") {
            TournamentNotificationHelper.cancelPreMatchReminder(context, finished.id)
          }
        }
        joinedMatchAlerts.forEach { alert ->
          val match = alert.match
          val room = alert.room
          if (match.status == "CANCELLED") {
            val firedCancel =
              TournamentNotificationHelper.notifyMatchCancelled(
                context = context,
                matchId = match.id,
                matchTitle = match.title,
                entryFee = match.entryFee,
              )
            if (firedCancel) {
              val feeNote =
                if (match.entryFee > 0L) " আপনার ৳${match.entryFee} এন্ট্রি ফি ওয়ালেটে ফেরত দেওয়া হয়েছে।"
                else ""
              messages += "❌ ${match.title} ম্যাচটি বাতিল হয়েছে।$feeNote"
            }
            return@forEach
          }
          if (room != null && room.roomId.isNotBlank()) {
            val fired =
              TournamentNotificationHelper.notifyRoomPublished(
                context = context,
                matchId = match.id,
                matchTitle = match.title,
                roomId = room.roomId,
                roomPassword = room.roomPassword,
              )
            if (fired) {
              messages += "🎮 ${match.title}-এর রুম আইডি ও পাসওয়ার্ড প্রকাশ হয়েছে!"
            }
          }
          if (match.status == "LIVE") {
            val firedLive = TournamentNotificationHelper.notifyMatchLive(context, match.id, match.title)
            if (firedLive) {
              messages += "🔴 ${match.title} ম্যাচটি এখন LIVE শুরু হয়েছে!"
            }
          } else if (match.status == "UPCOMING" && match.scheduledEpochMillis != null) {
            TournamentNotificationHelper.schedulePreMatchReminder(
              context = context,
              matchId = match.id,
              matchTitle = match.title,
              startEpochMillis = match.scheduledEpochMillis,
            )
          }
        }
        messages
      }
    snackMessages.forEach { msg ->
      scope.launch { snackbarHostState.showSnackbar(msg) }
    }
  }

  LaunchedEffect(viewModel) {
    viewModel.events.collect { event ->
      when (event) {
        is AppEvent.Message -> snackbarHostState.showSnackbar(event.text)
        is AppEvent.NavigateToWallet -> currentTab = MainTab.WALLET
      }
    }
  }

  ArenaBackdrop {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavRail = maxWidth >= 600.dp

      Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
          if (!useNavRail) {
            Column {
              HorizontalDivider(thickness = 1.dp, color = BlazeAmber.copy(alpha = 0.45f))
              NavigationBar(
                containerColor = ObsidianSurface.copy(alpha = 0.90f),
                contentColor = Color.White,
              ) {
                visibleTabs.forEach { tab ->
                  val selected = currentTab == tab
                  NavigationBarItem(
                    selected = selected,
                    onClick = {
                      if (tab != MainTab.MATCHES) viewModel.selectMatch(null)
                      if (tab != MainTab.SUPPORT) viewModel.selectTicket(null)
                      currentTab = tab
                    },
                    icon = {
                      Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                      )
                    },
                    label = {
                      Text(
                        text = tab.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall,
                      )
                    },
                    colors = NavigationBarItemDefaults.colors(
                      selectedIconColor = Color(0xFF1A0A00),
                      selectedTextColor = BlazeGold,
                      indicatorColor = BlazeAmber,
                      unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                      unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    modifier = Modifier.testTag(tab.testTag),
                  )
                }
              }
            }
          }
        },
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          if (useNavRail) {
            NavigationRail(containerColor = ObsidianSurface.copy(alpha = 0.90f)) {
              visibleTabs.forEach { tab ->
                val selected = currentTab == tab
                NavigationRailItem(
                  selected = selected,
                  onClick = {
                    if (tab != MainTab.MATCHES) viewModel.selectMatch(null)
                    if (tab != MainTab.SUPPORT) viewModel.selectTicket(null)
                    currentTab = tab
                  },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = tab.label,
                    )
                  },
                  label = { Text(tab.label, maxLines = 1) },
                  colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = Color(0xFF1A0A00),
                    selectedTextColor = BlazeGold,
                    indicatorColor = BlazeAmber,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                  modifier = Modifier.testTag(tab.testTag),
                )
              }
            }
          }

          Column(modifier = Modifier.weight(1f).fillMaxSize()) {
            if (!telegramBannerDismissed && appSettings.telegramChannelUrl.isNotBlank()) {
              TelegramTopJoinBanner(
                telegramUrl = appSettings.telegramChannelUrl,
                onJoinClick = {
                  val url = appSettings.telegramChannelUrl.trim()
                  runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    context.startActivity(intent)
                  }.onFailure {
                    scope.launch { snackbarHostState.showSnackbar("টেলিগ্রাম লিংক খোলা যায়নি: $url") }
                  }
                },
                onDismiss = { telegramBannerDismissed = true },
              )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
              when (currentTab) {
                MainTab.MATCHES ->
                  MatchesScreen(
                    viewModel = viewModel,
                    onNavigateToWallet = { currentTab = MainTab.WALLET },
                    onNavigateToScoreboard = { matchId ->
                      focusedScoreboardMatchId = matchId
                      currentTab = MainTab.RANKING
                    },
                    onShowToast = { msg ->
                      scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                  )
                MainTab.TOP_UP ->
                  TopUpScreen(
                    viewModel = viewModel,
                    onNavigateToWallet = { currentTab = MainTab.WALLET },
                    onShowToast = { msg ->
                      scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                  )
                MainTab.RANKING ->
                  ScoreboardAndStandingsHubScreen(
                    viewModel = viewModel,
                    focusedMatchId = focusedScoreboardMatchId,
                  )
                MainTab.WALLET ->
                  WalletScreen(
                    viewModel = viewModel,
                    onShowToast = { msg ->
                      scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                  )
                MainTab.SUPPORT ->
                  SupportScreen(
                    viewModel = viewModel,
                    onSignOut = onSignOut,
                  )
                MainTab.ADMIN ->
                  AdminPanelScreen(
                    viewModel = viewModel,
                    onNavigateToMatchDetail = { matchId ->
                      viewModel.selectMatch(matchId)
                      currentTab = MainTab.MATCHES
                    },
                    onNavigateToWallet = { currentTab = MainTab.WALLET },
                    onShowToast = { msg ->
                      scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    onSignOut = onSignOut,
                  )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TelegramTopJoinBanner(
  telegramUrl: String,
  onJoinClick: () -> Unit,
  onDismiss: () -> Unit,
) {
  Surface(
    color = ObsidianSurface.copy(alpha = 0.94f),
    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
    shape = RoundedCornerShape(14.dp),
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 6.dp)
      .testTag("top_telegram_banner"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.horizontalGradient(
            colors = listOf(
              Color(0xFF002636).copy(alpha = 0.85f),
              ObsidianSurfaceVariant.copy(alpha = 0.9f),
            )
          )
        )
        .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.Send,
        contentDescription = "টেলিগ্রাম চ্যানেল",
        tint = ElectricCyan,
        modifier = Modifier.size(18.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "আমাদের অফিশিয়াল টেলিগ্রাম চ্যানেলে জয়েন করুন",
          style = MaterialTheme.typography.labelLarge,
          color = Color.White,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "লাইভ রুম আপডেট, পুরস্কার ও নোটিশ সবার আগে পেতে: $telegramUrl",
          style = MaterialTheme.typography.labelSmall,
          color = ElectricCyan,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Button(
        onClick = onJoinClick,
        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001C28)),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.height(36.dp).testTag("top_telegram_join_button"),
      ) {
        Text("জয়েন করুন", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
      }
      IconButton(
        onClick = onDismiss,
        modifier = Modifier.size(48.dp).testTag("top_telegram_dismiss_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Close,
          contentDescription = "ব্যানার বন্ধ করুন",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun DeviceLockedGateScreen(
  lock: DeviceLock,
  currentDeviceHash: String,
  onSignOut: () -> Unit,
) {
  ArenaBackdrop {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(24.dp)
        .widthIn(max = 480.dp)
        .align(Alignment.Center),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface.copy(alpha = 0.90f)),
        border = BorderStroke(1.5.dp, BlazeAmber),
        shape = RoundedCornerShape(22.dp),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.PhonelinkLock,
            contentDescription = "ডিভাইস লক সক্রিয়",
            tint = BlazeGold,
            modifier = Modifier.size(56.dp),
          )
          Text(
            text = "এই ডিভাইসে ইতিমধ্যেই ১টি আইডি রেজিস্ট্রেশন করা হয়েছে",
            style = MaterialTheme.typography.headlineSmall,
            color = BlazeGold,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )
          Text(
            text = "নিয়ম অনুযায়ী একই ডিভাইসে দুইবার নতুন আইডি রেজিস্টার করা যাবে না। এই ডিভাইসে নিচের অ্যাকাউন্টটি ইতিমধ্যেই রেজিস্ট্রেশন সম্পন্ন করেছে:",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
          )
          Surface(
            color = ObsidianSurfaceVariant,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text("রেজিস্টার্ড অ্যাকাউন্ট: ${lock.boundName}", style = MaterialTheme.typography.titleSmall, color = VictoryGreen, fontWeight = FontWeight.Bold)
              Text("ইমেইল: ${lock.boundEmail}", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
              Text("Device ID: $currentDeviceHash", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
          Text(
            text = "আপনি চাইলে অন্য ডিভাইসে আগে থেকে রেজিস্টার করা আপনার পুরোনো আইডি দিয়ে এই ডিভাইসে লগইন করতে পারবেন, অথবা মূল অ্যাকাউন্টটি ব্যবহার করুন।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Button(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("device_locked_signout_button"),
            colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
          ) {
            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("সাইন আউট ও পুরোনো আইডি দিয়ে লগইন", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun AdminUnauthorizedGateScreen(
  email: String?,
  onSignOut: () -> Unit,
  onContinueAsPlayer: () -> Unit,
) {
  ArenaBackdrop {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(24.dp)
        .widthIn(max = 480.dp)
        .align(Alignment.Center),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface.copy(alpha = 0.88f)),
        border = BorderStroke(1.5.dp, LiveCrimson),
        shape = RoundedCornerShape(22.dp),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = "Admin অনুমতি নেই",
            tint = LiveCrimson,
            modifier = Modifier.size(56.dp),
          )
          Text(
            text = "অ্যাডমিন লগইন অনুমোদিত নয়",
            style = MaterialTheme.typography.headlineSmall,
            color = LiveCrimson,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          )
          if (!email.isNullOrBlank()) {
            Text(
              text = "বর্তমান অ্যাকাউন্ট: $email",
              style = MaterialTheme.typography.labelLarge,
              color = BlazeGold,
              textAlign = TextAlign.Center,
            )
          }
          Text(
            text = "শুধুমাত্র সুপার অ্যাডমিন অথবা সুপার অ্যাডমিনের অনুমতিপ্রাপ্ত অ্যাকাউন্ট থেকেই Admin Panel-এ লগইন করা যাবে। আপনার অ্যাকাউন্টে Admin অনুমতি দেওয়া হয়নি।",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Button(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_unauthorized_sign_out_button"),
            colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson, contentColor = Color.White),
          ) {
            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
            Text(" সাইন আউট ও অন্য অ্যাকাউন্ট দিন", fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = onContinueAsPlayer,
            border = BorderStroke(1.dp, BlazeAmber),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_unauthorized_player_button"),
          ) {
            Text("সাধারণ প্লেয়ার হিসেবে খেলুন", color = BlazeGold, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
