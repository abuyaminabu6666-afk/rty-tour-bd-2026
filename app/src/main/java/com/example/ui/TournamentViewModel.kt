package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminActivityLog
import com.example.data.AppSettings
import com.example.data.CheatReport
import com.example.data.DepositRequest
import com.example.data.DeviceLock
import com.example.data.DiamondOrder
import com.example.data.DiamondPackage
import com.example.data.MatchRegistration
import com.example.data.NormalAdminSlot
import com.example.data.OwnerWallet
import com.example.data.OwnerWalletTransaction
import com.example.data.PasswordHashUtil
import com.example.data.ReferralRecord
import com.example.data.RoomCredentials
import com.example.data.SuperAdminConfig
import com.example.data.SupportMessage
import com.example.data.SupportTicket
import com.example.data.TournamentMatch
import com.example.data.TournamentRepository
import com.example.data.TournamentStanding
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.WithdrawRequest
import com.example.security.DeviceSecurityGuard
import com.example.security.DeviceSecurityReport
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

sealed interface AppEvent {
  data class Message(val text: String, val isError: Boolean = false) : AppEvent
  data object NavigateToWallet : AppEvent
}

data class JoinedMatchAlert(
  val match: TournamentMatch,
  val room: RoomCredentials?,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TournamentViewModel(
  private val repository: TournamentRepository,
  val currentUserId: String,
  appContext: Context,
  val pendingEmail: String? = null,
  val pendingPhone: String? = null,
  val pendingPassHash: String? = null,
) : ViewModel() {

  private val _deviceSecurityState = MutableStateFlow(DeviceSecurityGuard.initialPlaceholder())
  val deviceSecurityState: StateFlow<DeviceSecurityReport> = _deviceSecurityState.asStateFlow()

  val currentUserEmail: String? = repository.currentUserEmail()

  val superAdminConfigState: StateFlow<SuperAdminConfig?> =
    repository.observeSuperAdminConfig()
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null,
      )

  private val _staffRoleResolved = MutableStateFlow(false)
  val staffRoleResolved: StateFlow<Boolean> = _staffRoleResolved.asStateFlow()

  val staffRole: StateFlow<String> =
    repository.observeStaffRole(currentUserId)
      .onEach { _staffRoleResolved.value = true }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = "NONE",
      )

  val isSuperAdmin: StateFlow<Boolean> =
    staffRole
      .map { it == "SUPER_ADMIN" }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false,
      )

  val isNormalAdmin: StateFlow<Boolean> =
    staffRole
      .map { it == "NORMAL_ADMIN" }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false,
      )

  val isAdminPanelUser: StateFlow<Boolean> =
    staffRole
      .map { it == "SUPER_ADMIN" || it == "NORMAL_ADMIN" }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = false,
      )

  // Kept strictly equal to Super Admin so Super-Admin-only streams and controls never leak to Normal Admins
  val isAdmin: StateFlow<Boolean> = isSuperAdmin

  val myNormalAdminSlot: StateFlow<NormalAdminSlot?> =
    repository.observeMyNormalAdminSlot(currentUserId, currentUserEmail)
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null,
      )

  val normalAdminSlotsState: StateFlow<UiState<List<NormalAdminSlot>>> =
    isSuperAdmin
      .flatMapLatest { superAdmin ->
        if (superAdmin) repository.observeNormalAdminSlotsForSuperAdmin(currentUserId)
        else flowOf(emptyList())
      }
      .toUiState("NormalAdminSlotsVM", "অ্যাডমিন স্লট তালিকা লোড করা যায়নি")

  val adminActivityLogsState: StateFlow<UiState<List<AdminActivityLog>>> =
    isSuperAdmin
      .flatMapLatest { superAdmin ->
        if (superAdmin) repository.observeAdminActivityLogs(currentUserId)
        else flowOf(emptyList())
      }
      .toUiState("ActivityLogsVM", "অ্যাডমিন অ্যাক্টিভিটি লগ লোড করা যায়নি")

  private val _normalAdminUnlocked = MutableStateFlow(false)
  val normalAdminUnlocked: StateFlow<Boolean> = _normalAdminUnlocked.asStateFlow()

  private val _deviceLockConflict = MutableStateFlow<DeviceLock?>(null)
  val deviceLockConflict: StateFlow<DeviceLock?> = _deviceLockConflict.asStateFlow()

  private val _deviceLockResolved = MutableStateFlow(false)
  val deviceLockResolved: StateFlow<Boolean> = _deviceLockResolved.asStateFlow()

  private var unlockedPasswordHashSignature: String? = null

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _events = MutableSharedFlow<AppEvent>()
  val events = _events.asSharedFlow()

  private val _selectedMatchId = MutableStateFlow<String?>(null)
  val selectedMatchId: StateFlow<String?> = _selectedMatchId.asStateFlow()

  private val _selectedTicket = MutableStateFlow<SupportTicket?>(null)
  val selectedTicket: StateFlow<SupportTicket?> = _selectedTicket.asStateFlow()

  init {
    val safeAppContext = appContext.applicationContext
    viewModelScope.launch {
      try {
        val report = withContext(Dispatchers.IO) { DeviceSecurityGuard.inspectDevice(safeAppContext) }
        _deviceSecurityState.value = report
        repository.ensureUserProfile(
          deviceHash = report.deviceHash,
          securityStatus = report.securityStatus,
          preferredEmail = pendingEmail,
          preferredPhone = pendingPhone,
          preferredPassHash = pendingPassHash,
        )
        repository.checkAndBindDeviceLock(report.deviceHash).onSuccess { conflict ->
          _deviceLockConflict.value = conflict
        }
      } finally {
        _deviceLockResolved.value = true
      }
    }
    viewModelScope.launch {
      isSuperAdmin.filter { it }.first()
      _deviceLockConflict.value = null
      repository.ensureOwnerWallet()
      repository.ensureDefaultDiamondPackages()
    }
    viewModelScope.launch {
      myNormalAdminSlot.collect { slot ->
        if (slot == null || !slot.active || (unlockedPasswordHashSignature != null && slot.passwordHash != unlockedPasswordHashSignature)) {
          _normalAdminUnlocked.value = false
          unlockedPasswordHashSignature = null
        }
      }
    }
  }

  private fun <T> Flow<T>.toUiState(tag: String, fallbackError: String): StateFlow<UiState<T>> =
    map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(tag, fallbackError, rootError)
        emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
      )

  val userProfileState: StateFlow<UiState<UserProfile?>> =
    repository.observeUserProfile(currentUserId).toUiState("ProfileVM", "প্রোফাইল লোড করা যায়নি")

  val appSettingsState: StateFlow<AppSettings> =
    repository.observeAppSettings(currentUserId)
      .catch { emit(AppSettings()) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AppSettings(),
      )

  val transactionsState: StateFlow<UiState<List<WalletTransaction>>> =
    repository.observeTransactions(currentUserId).toUiState("TxVM", "লেনদেনের তালিকা লোড করা যায়নি")

  val userDepositsState: StateFlow<UiState<List<DepositRequest>>> =
    repository.observeUserDeposits(currentUserId).toUiState("DepositVM", "ডিপোজিট হিস্ট্রি লোড করা যায়নি")

  val adminDepositsState: StateFlow<UiState<List<DepositRequest>>> =
    isAdmin.flatMapLatest { admin ->
      if (admin) repository.observeAllDepositsForAdmin(currentUserId)
      else flowOf(emptyList())
    }.toUiState("AdminDepositVM", "ডিপোজিট অনুরোধ লোড করা যায়নি")

  val userWithdrawsState: StateFlow<UiState<List<WithdrawRequest>>> =
    repository.observeUserWithdraws(currentUserId).toUiState("WithdrawVM", "উইথড্র হিস্ট্রি লোড করা যায়নি")

  val adminWithdrawsState: StateFlow<UiState<List<WithdrawRequest>>> =
    isAdmin.flatMapLatest { admin ->
      if (admin) repository.observeAllWithdrawsForAdmin(currentUserId)
      else flowOf(emptyList())
    }.toUiState("AdminWithdrawVM", "উইথড্র অনুরোধ লোড করা যায়নি")

  val userReferralsState: StateFlow<UiState<List<ReferralRecord>>> =
    repository.observeUserReferrals(currentUserId).toUiState("ReferVM", "রেফার তালিকা লোড করা যায়নি")

  val ownerWalletState: StateFlow<OwnerWallet> =
    isSuperAdmin
      .flatMapLatest { superAdmin ->
        if (superAdmin) repository.observeOwnerWallet(currentUserId) else flowOf(OwnerWallet())
      }
      .catch { emit(OwnerWallet()) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = OwnerWallet(),
      )

  val ownerTransactionsState: StateFlow<UiState<List<OwnerWalletTransaction>>> =
    isSuperAdmin
      .flatMapLatest { superAdmin ->
        if (superAdmin) repository.observeOwnerWalletTransactions(currentUserId) else flowOf(emptyList())
      }
      .toUiState("OwnerWalletVM", "মালিকের আয়ের তালিকা লোড করা যায়নি")

  val diamondPackagesState: StateFlow<UiState<List<DiamondPackage>>> =
    isAdmin.flatMapLatest { admin ->
      if (admin) repository.observeAllDiamondPackagesForAdmin(currentUserId)
      else repository.observeActiveDiamondPackages(currentUserId)
    }.toUiState("DiamondPkgVM", "ডায়মন্ড প্যাকেজ লোড করা যায়নি")

  val diamondOrdersState: StateFlow<UiState<List<DiamondOrder>>> =
    isAdmin.flatMapLatest { admin ->
      if (admin) repository.observeAllDiamondOrdersForAdmin(currentUserId)
      else repository.observeUserDiamondOrders(currentUserId)
    }.toUiState("DiamondOrderVM", "ডায়মন্ড অর্ডার তালিকা লোড করা যায়নি")

  val matchesState: StateFlow<UiState<List<TournamentMatch>>> =
    repository.observeMatches(currentUserId).toUiState("MatchesVM", "ম্যাচ তালিকা লোড করা যায়নি")

  val adminMatchesState: StateFlow<UiState<List<TournamentMatch>>> =
    isAdmin.flatMapLatest { admin ->
      if (admin) repository.observeAllMatchesForAdmin(currentUserId)
      else flowOf(emptyList())
    }.toUiState("AdminMatchesVM", "অ্যাডমিন ম্যাচ তালিকা লোড করা যায়নি")

  val joinedMatchAlerts: StateFlow<List<JoinedMatchAlert>> =
    matchesState
      .map { uiState ->
        val all = (uiState as? UiState.Success)?.data ?: emptyList()
        val active = all.filter { it.status == "UPCOMING" || it.status == "LIVE" }
        val recentCancelled = all.filter { it.status == "CANCELLED" }.take(12)
        active + recentCancelled
      }
      .distinctUntilChangedBy { list -> list.map { it.id to it.status } }
      .flatMapLatest { trackedMatches ->
        if (trackedMatches.isEmpty()) {
          flowOf(emptyList())
        } else {
          val perMatchFlows =
            trackedMatches.map { match ->
              repository.observeMyRegistrationExists(match.id, currentUserId).flatMapLatest { joined ->
                if (!joined) {
                  flowOf(null)
                } else if (match.status == "CANCELLED") {
                  flowOf(JoinedMatchAlert(match = match, room = null))
                } else {
                  repository.observeRoomCredentials(match.id, currentUserId).map { room ->
                    JoinedMatchAlert(match = match, room = room)
                  }
                }
              }
            }
          combine(perMatchFlows) { results -> results.filterNotNull() }
        }
      }
      .catch { emit(emptyList()) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList(),
      )

  val standingsState: StateFlow<UiState<List<TournamentStanding>>> =
    repository.observeStandings(currentUserId).toUiState("StandingsVM", "পয়েন্ট টেবিল লোড করা যায়নি")

  val selectedMatchState: StateFlow<UiState<TournamentMatch?>> =
    _selectedMatchId.flatMapLatest { matchId ->
      if (matchId.isNullOrBlank()) flowOf(null)
      else repository.observeMatch(matchId, currentUserId)
    }.toUiState("SelectedMatchVM", "ম্যাচের তথ্য লোড করা যায়নি")

  val selectedMatchRegistrationsState: StateFlow<UiState<List<MatchRegistration>>> =
    _selectedMatchId.flatMapLatest { matchId ->
      if (matchId.isNullOrBlank()) flowOf(emptyList())
      else repository.observeRegistrations(matchId, currentUserId)
    }.toUiState("RegVM", "রেজিস্ট্রেশন তালিকা লোড করা যায়নি")

  val selectedMatchRoomState: StateFlow<UiState<RoomCredentials?>> =
    _selectedMatchId.flatMapLatest { matchId ->
      if (matchId.isNullOrBlank()) flowOf(null)
      else repository.observeRoomCredentials(matchId, currentUserId)
    }.toUiState("RoomVM", "রুম তথ্য লোড করা যায়নি")

  val supportTicketsState: StateFlow<UiState<List<SupportTicket>>> =
    isAdmin.flatMapLatest { admin ->
      if (admin) repository.observeAllTicketsForAdmin(currentUserId)
      else repository.observeUserTickets(currentUserId)
    }.toUiState("SupportVM", "সাপোর্ট টিকিট লোড করা যায়নি")

  val selectedTicketMessagesState: StateFlow<UiState<List<SupportMessage>>> =
    _selectedTicket.flatMapLatest { ticket ->
      if (ticket == null) flowOf(emptyList())
      else repository.observeTicketMessages(ticket.id, ticket.userId, currentUserId)
    }.toUiState("SupportMsgVM", "সাপোর্ট মেসেজ লোড করা যায়নি")

  val cheatReportsState: StateFlow<UiState<List<CheatReport>>> =
    isAdmin.flatMapLatest { admin ->
      if (admin) repository.observeAllCheatReportsForAdmin(currentUserId)
      else repository.observeUserCheatReports(currentUserId)
    }.toUiState("CheatReportVM", "অ্যান্টি-চিট রিপোর্ট লোড করা যায়নি")

  val adminUsersState: StateFlow<UiState<List<UserProfile>>> =
    isAdmin.flatMapLatest { admin ->
      if (admin) repository.observeAllUsersForAdmin(currentUserId)
      else flowOf(emptyList())
    }.toUiState("AdminUsersVM", "খেলোয়াড় তালিকা লোড করা যায়নি")

  fun selectMatch(matchId: String?) {
    _selectedMatchId.value = matchId
  }

  fun selectTicket(ticket: SupportTicket?) {
    _selectedTicket.value = ticket
  }

  fun requestNavigateToWallet() {
    viewModelScope.launch { _events.emit(AppEvent.NavigateToWallet) }
  }

  private fun runAction(successMessage: String?, block: suspend () -> Result<*>) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        val result = block()
        result.onSuccess {
          if (successMessage != null) {
            _events.emit(AppEvent.Message(successMessage, isError = false))
          }
        }.onFailure { err ->
          _events.emit(AppEvent.Message(err.localizedMessage ?: "কাজটি সম্পন্ন করা যায়নি", isError = true))
        }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun submitDeposit(method: String, senderNumber: String, trxId: String, amount: Long) {
    val displayName =
      (userProfileState.value as? UiState.Success)?.data?.displayName?.ifBlank { "Player" } ?: "Player"
    runAction("ডিপোজিট অনুরোধ পাঠানো হয়েছে! অ্যাডমিন যাচাই করে ওয়ালেটে টাকা যোগ করে দেবেন।") {
      repository.submitDepositRequest(displayName, method, senderNumber, trxId, amount)
    }
  }

  fun handleDepositDecision(request: DepositRequest, approve: Boolean) {
    val msg = if (approve) "৳${request.amount} অ্যাড মানি অনুমোদিত ও ওয়ালেটে যোগ করা হয়েছে!" else "অ্যাড মানি অনুরোধ বাতিল করা হয়েছে।"
    runAction(msg) {
      repository.approveOrRejectDeposit(request, approve)
    }
  }

  fun saveWithdrawPassword(
    currentPassword: String?,
    newPassword: String,
    onDone: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        repository.setOrUpdateWithdrawPassword(currentPassword, newPassword)
          .onSuccess {
            _events.emit(AppEvent.Message("উইথড্র পাসওয়ার্ড সফলভাবে সংরক্ষিত হয়েছে!"))
            onDone()
          }
          .onFailure { err ->
            _events.emit(AppEvent.Message(err.localizedMessage ?: "উইথড্র পাসওয়ার্ড সেভ করা যায়নি", isError = true))
          }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun submitWithdraw(
    method: String,
    receiverNumber: String,
    amount: Long,
    withdrawPassword: String,
    onDone: () -> Unit = {},
  ) {
    val displayName =
      (userProfileState.value as? UiState.Success)?.data?.displayName?.ifBlank { "Player" } ?: "Player"
    viewModelScope.launch {
      _isBusy.value = true
      try {
        repository.submitWithdrawRequest(displayName, method, receiverNumber, amount, withdrawPassword)
          .onSuccess {
            _events.emit(AppEvent.Message("৳$amount উইথড্র অনুরোধ সফলভাবে পাঠানো হয়েছে!"))
            onDone()
          }
          .onFailure { err ->
            _events.emit(AppEvent.Message(err.localizedMessage ?: "উইথড্র করা যায়নি", isError = true))
          }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun handleWithdrawDecision(request: WithdrawRequest, approve: Boolean) {
    val msg = if (approve) "৳${request.amount} উইথড্র পেমেন্ট সম্পন্ন হয়েছে!" else "উইথড্র বাতিল করে ৳${request.amount} ওয়ালেটে ফেরত দেওয়া হয়েছে।"
    runAction(msg) {
      repository.approveOrRejectWithdraw(request, approve)
    }
  }

  fun withdrawOwnerWallet(
    amount: Long,
    method: String,
    noteOrNumber: String,
    transferToPersonal: Boolean,
    onDone: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        repository.withdrawFromOwnerWallet(amount, method, noteOrNumber, transferToPersonal)
          .onSuccess {
            val msg =
              if (transferToPersonal) "৳$amount আপনার ব্যক্তিগত ওয়ালেটে যোগ হয়েছে!"
              else "মালিকের ওয়ালেট থেকে ৳$amount ক্যাশ-আউট রেকর্ড সম্পন্ন হয়েছে!"
            _events.emit(AppEvent.Message(msg))
            onDone()
          }
          .onFailure { err ->
            _events.emit(AppEvent.Message(err.localizedMessage ?: "ওয়ালেট উত্তোলন করা যায়নি", isError = true))
          }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun claimReferralCode(code: String, onDone: () -> Unit = {}) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        repository.applyReferralCode(code)
          .onSuccess { (welcomeBonus, _) ->
            val msg =
              if (welcomeBonus > 0L) "অভিনন্দন! রেফার কোড সফল হয়েছে ও ওয়ালেটে ৳$welcomeBonus বোনাস যোগ হয়েছে!"
              else "রেফার কোড সফলভাবে যুক্ত হয়েছে!"
            _events.emit(AppEvent.Message(msg))
            onDone()
          }
          .onFailure { err ->
            _events.emit(AppEvent.Message(err.localizedMessage ?: "রেফার কোড প্রয়োগ করা যায়নি", isError = true))
          }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun saveAppSettings(
    bkashNumber: String,
    nagadNumber: String,
    announcementText: String,
    antiCheatLockEnabled: Boolean,
    referralBonusAmount: Long = 20L,
    telegramChannelUrl: String = "https://t.me/rtytourbd",
  ) {
    runAction("অ্যাপ সেটিংস, টেলিগ্রাম লিংক ও অ্যান্টি-চিট লক আপডেট হয়েছে!") {
      repository.updateAppSettings(
        bkashNumber = bkashNumber,
        nagadNumber = nagadNumber,
        announcementText = announcementText,
        antiCheatLockEnabled = antiCheatLockEnabled,
        referralBonusAmount = referralBonusAmount,
        telegramChannelUrl = telegramChannelUrl,
      )
    }
  }

  fun saveAccountProfile(
    displayName: String,
    email: String,
    ffIgn: String,
    ffUid: String,
    phone: String,
    newPassword: String? = null,
    onDone: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        repository.updateUserAccountProfile(
          displayName = displayName,
          email = email,
          ffIgn = ffIgn,
          ffUid = ffUid,
          phone = phone,
          newPassword = newPassword,
          deviceHash = _deviceSecurityState.value.deviceHash,
        )
          .onSuccess {
            _events.emit(AppEvent.Message("অ্যাকাউন্ট প্রোফাইল সংরক্ষিত হয়েছে!"))
            onDone()
          }
          .onFailure { err ->
            _events.emit(AppEvent.Message(err.localizedMessage ?: "প্রোফাইল সেভ করা যায়নি", isError = true))
          }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun publishMatch(
    title: String,
    mode: String,
    mapName: String,
    rulesNote: String,
    mobileOnly: Boolean,
    selfRegistrationOpen: Boolean,
    entryFee: Long,
    prizePool: Long,
    perKillPrize: Long,
    winPoints: Long,
    killPoints: Long,
    maxSlots: Long,
    scheduledTime: String,
    scheduledEpochMillis: Long?,
    roomId: String,
    roomPassword: String,
    matchDate: String? = null,
    matchTime: String? = null,
    published: Boolean = true,
  ) {
    val msg =
      if (published) "নতুন ফ্রি ফায়ার ম্যাচ প্রকাশিত হয়েছে!"
      else "ম্যাচটি ড্রাফট হিসেবে সংরক্ষিত হয়েছে — পাবলিশ করলে ইউজাররা দেখতে পাবে।"
    runAction(msg) {
      repository.createMatch(
        title = title,
        mode = mode,
        mapName = mapName,
        rulesNote = rulesNote,
        mobileOnly = mobileOnly,
        selfRegistrationOpen = selfRegistrationOpen,
        entryFee = entryFee,
        prizePool = prizePool,
        perKillPrize = perKillPrize,
        winPoints = winPoints,
        killPoints = killPoints,
        maxSlots = maxSlots,
        scheduledTime = scheduledTime,
        scheduledEpochMillis = scheduledEpochMillis,
        roomId = roomId,
        roomPassword = roomPassword,
        matchDate = matchDate,
        matchTime = matchTime,
        published = published,
      )
    }
  }

  fun editMatch(
    matchId: String,
    title: String,
    mode: String,
    mapName: String,
    rulesNote: String,
    mobileOnly: Boolean,
    selfRegistrationOpen: Boolean,
    entryFee: Long,
    prizePool: Long,
    perKillPrize: Long,
    maxSlots: Long,
    scheduledTime: String,
    scheduledEpochMillis: Long?,
    matchDate: String? = null,
    matchTime: String? = null,
    published: Boolean? = null,
    roomId: String? = null,
    roomPassword: String? = null,
  ) {
    runAction("ম্যাচের তথ্য আপডেট হয়েছে!") {
      repository.editMatch(
        matchId = matchId,
        title = title,
        mode = mode,
        mapName = mapName,
        rulesNote = rulesNote,
        mobileOnly = mobileOnly,
        selfRegistrationOpen = selfRegistrationOpen,
        entryFee = entryFee,
        prizePool = prizePool,
        perKillPrize = perKillPrize,
        maxSlots = maxSlots,
        scheduledTime = scheduledTime,
        scheduledEpochMillis = scheduledEpochMillis,
        matchDate = matchDate,
        matchTime = matchTime,
        published = published,
        roomId = roomId,
        roomPassword = roomPassword,
      )
    }
  }

  fun toggleMatchPublished(matchId: String, published: Boolean) {
    val msg =
      if (published) "ম্যাচটি ইউজার অ্যাপে Publish করা হয়েছে!"
      else "ম্যাচটি Unpublish (ড্রাফট) করা হয়েছে।"
    runAction(msg) { repository.toggleMatchPublished(matchId, published) }
  }

  fun deleteMatch(matchId: String, onDone: () -> Unit = {}) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        repository.deleteMatch(matchId)
          .onSuccess {
            _events.emit(AppEvent.Message("ম্যাচটি স্থায়ীভাবে ডিলিট করা হয়েছে।"))
            onDone()
          }
          .onFailure { err ->
            _events.emit(AppEvent.Message(err.localizedMessage ?: "ম্যাচ ডিলিট করা যায়নি", isError = true))
          }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun toggleSelfRegistration(matchId: String, open: Boolean) {
    val label =
      if (open) "সেলফ-রেজিস্ট্রেশন চালু করা হয়েছে — প্লেয়াররা এখন নিজেই জয়েন করতে পারবে!"
      else "সেলফ-রেজিস্ট্রেশন বন্ধ করা হয়েছে।"
    runAction(label) { repository.toggleMatchSelfRegistration(matchId, open) }
  }

  fun updateMatchStatus(matchId: String, newStatus: String) {
    val label =
      when (newStatus) {
        "LIVE" -> "ম্যাচটি এখন LIVE হয়েছে!"
        "COMPLETED" -> "ম্যাচটি সমাপ্ত হয়েছে!"
        else -> "ম্যাচ স্ট্যাটাস আপডেট হয়েছে"
      }
    runAction(label) { repository.updateMatchStatus(matchId, newStatus) }
  }

  fun publishRoomCredentials(matchId: String, roomId: String, roomPassword: String) {
    runAction("রুম আইডি ও পাসওয়ার্ড আপডেট হয়েছে!") {
      repository.publishRoomCredentials(matchId, roomId, roomPassword)
    }
  }

  fun joinMatch(
    match: TournamentMatch,
    teamName: String,
    playerNames: List<String>,
    contactNumber: String,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        repository.joinMatchWithWallet(match, teamName, playerNames, contactNumber)
          .onSuccess {
            _events.emit(AppEvent.Message("অভিনন্দন! আপনার দল সফলভাবে ম্যাচে নিবন্ধিত হয়েছে।"))
            onSuccess()
          }
          .onFailure { err ->
            _events.emit(AppEvent.Message(err.localizedMessage ?: "নিবন্ধন ব্যর্থ হয়েছে", isError = true))
          }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun updateTeamScore(match: TournamentMatch, reg: MatchRegistration, kills: Int, placement: Int) {
    runAction(null) { repository.updateTeamScore(match, reg, kills, placement) }
  }

  fun endMatchAndUpdateStandings(match: TournamentMatch) {
    runAction("ম্যাচ সমাপ্ত হয়েছে এবং পয়েন্ট টেবিল অটোমেটিক আপডেট হয়েছে!") {
      repository.endMatchAndAutoUpdateStandings(match)
    }
  }

  fun cancelMatchAndRefund(
    match: TournamentMatch,
    cancelReason: String? = null,
    onDone: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        repository.cancelMatchAndRefundEntryFees(match, cancelReason)
          .onSuccess { (refundedCount, totalAmount) ->
            val msg =
              if (refundedCount > 0 && totalAmount > 0L) {
                "ম্যাচ বাতিল হয়েছে! $refundedCount টি দলের মোট ৳$totalAmount এন্ট্রি ফি অটোমেটিক ফেরত দেওয়া হয়েছে।"
              } else {
                "ম্যাচটি বাতিল করা হয়েছে।"
              }
            _events.emit(AppEvent.Message(msg))
            onDone()
          }
          .onFailure { err ->
            _events.emit(AppEvent.Message(err.localizedMessage ?: "ম্যাচ বাতিল করা যায়নি", isError = true))
          }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun createSupportTicket(subject: String, message: String, onCreated: () -> Unit = {}) {
    val displayName =
      (userProfileState.value as? UiState.Success)?.data?.displayName?.ifBlank { "Player" } ?: "Player"
    viewModelScope.launch {
      _isBusy.value = true
      try {
        repository.createSupportTicket(displayName, subject, message)
          .onSuccess {
            _events.emit(AppEvent.Message("সাপোর্ট মেসেজ পাঠানো হয়েছে!"))
            onCreated()
          }
          .onFailure { err ->
            _events.emit(AppEvent.Message(err.localizedMessage ?: "সাপোর্ট টিকিট তৈরি করা যায়নি", isError = true))
          }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun sendSupportMessage(ticket: SupportTicket, text: String) {
    val displayName =
      (userProfileState.value as? UiState.Success)?.data?.displayName?.ifBlank { "Player" } ?: "Player"
    val asAdmin = isAdmin.value && ticket.userId != currentUserId
    runAction(null) {
      repository.sendSupportMessage(ticket, if (asAdmin) "Admin (RTY)" else displayName, text, asAdmin)
    }
  }

  fun resolveTicket(ticketId: String) {
    runAction("সাপোর্ট টিকিট সমাধান হিসেবে চিহ্নিত হয়েছে") {
      repository.resolveSupportTicket(ticketId)
    }
  }

  fun submitCheatReport(
    matchId: String?,
    matchTitle: String?,
    suspectUserId: String?,
    suspectName: String,
    suspectUid: String,
    cheatType: String,
    description: String,
    onSubmitted: () -> Unit = {},
  ) {
    val displayName =
      (userProfileState.value as? UiState.Success)?.data?.displayName?.ifBlank { "Player" } ?: "Player"
    viewModelScope.launch {
      _isBusy.value = true
      try {
        repository.submitCheatReport(
          reporterName = displayName,
          matchId = matchId,
          matchTitle = matchTitle,
          suspectUserId = suspectUserId,
          suspectName = suspectName,
          suspectUid = suspectUid,
          cheatType = cheatType,
          description = description,
        )
          .onSuccess {
            _events.emit(AppEvent.Message("অ্যান্টি-চিট রিপোর্ট জমা হয়েছে! অ্যাডমিন দ্রুত ব্যবস্থা নেবেন।"))
            onSubmitted()
          }
          .onFailure { err ->
            _events.emit(AppEvent.Message(err.localizedMessage ?: "রিপোর্ট পাঠানো যায়নি", isError = true))
          }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun moderateCheatReport(report: CheatReport, status: String, adminNote: String? = null) {
    val msg = when (status) {
      "BANNED" -> "অভিযুক্ত খেলোয়াড়কে ব্যান করা হয়েছে!"
      "WARNED" -> "খেলোয়াড়কে অ্যান্টি-চিট স্ট্রাইক দেওয়া হয়েছে।"
      else -> "রিপোর্টটি ডিসমিস করা হয়েছে।"
    }
    runAction(msg) { repository.moderateCheatReport(report, status, adminNote) }
  }

  fun toggleUserBan(targetUserId: String, ban: Boolean, reason: String? = null) {
    val msg = if (ban) "অ্যাকাউন্টটি ব্যান করা হয়েছে!" else "অ্যাকাউন্ট আনব্যান করা হয়েছে।"
    runAction(msg) { repository.setUserBanStatus(targetUserId, ban, reason) }
  }

  fun unlockNormalAdmin(password: String) {
    val slot = myNormalAdminSlot.value
    if (slot == null || !slot.active || slot.passwordHash.isBlank()) {
      showMessage("আপনার Normal Admin অ্যাক্সেস সক্রিয় নেই। সুপার অ্যাডমিনের সাথে যোগাযোগ করুন।", isError = true)
      return
    }
    if (PasswordHashUtil.verifyPassword(password.trim(), slot.passwordHash)) {
      unlockedPasswordHashSignature = slot.passwordHash
      _normalAdminUnlocked.value = true
      showMessage("স্বাগতম ${slot.displayName}! Admin ${slot.slotNumber} প্যানেল আনলক হয়েছে।")
    } else {
      showMessage("Admin পাসওয়ার্ড সঠিক নয়! আবার চেষ্টা করুন।", isError = true)
    }
  }

  fun lockNormalAdmin() {
    _normalAdminUnlocked.value = false
    unlockedPasswordHashSignature = null
  }

  fun saveNormalAdminSlot(
    slotNumber: Int,
    displayName: String,
    email: String,
    plainPassword: String?,
    active: Boolean,
    onDone: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        repository.saveNormalAdminSlot(slotNumber, displayName, email, plainPassword, active)
          .onSuccess {
            _events.emit(AppEvent.Message("✅ Admin $slotNumber স্লট সফলভাবে সংরক্ষিত হয়েছে!"))
            onDone()
          }
          .onFailure { err ->
            _events.emit(AppEvent.Message(err.localizedMessage ?: "Admin $slotNumber সংরক্ষণ করা যায়নি", isError = true))
          }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun toggleNormalAdminAccess(slotId: String, active: Boolean) {
    val msg = if (active) "Admin অ্যাক্সেস চালু করা হয়েছে!" else "Admin অ্যাক্সেস সাময়িকভাবে বন্ধ করা হয়েছে।"
    runAction(msg) { repository.toggleNormalAdminAccess(slotId, active) }
  }

  fun deleteNormalAdminSlot(slotId: String, onDone: () -> Unit = {}) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        repository.deleteNormalAdminSlot(slotId)
          .onSuccess {
            _events.emit(AppEvent.Message("Admin স্লট খালি করা হয়েছে।"))
            onDone()
          }
          .onFailure { err ->
            _events.emit(AppEvent.Message(err.localizedMessage ?: "স্লট মুছে ফেলা যায়নি", isError = true))
          }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun unbindDeviceLock(deviceHash: String, playerName: String? = null) {
    runAction("${playerName ?: "প্লেয়ার"}-এর ডিভাইস লক রিসেট করা হয়েছে — এখন নতুন অ্যাকাউন্ট লগইন করতে পারবে।") {
      repository.unbindDeviceLock(deviceHash, playerName)
    }
  }

  fun triggerInMatchCheatCheck(
    context: Context,
    activeMatchId: String? = null,
    activeMatchTitle: String? = null,
  ) {
    if (isSuperAdmin.value) return
    val safeCtx = context.applicationContext
    viewModelScope.launch {
      val report = withContext(Dispatchers.IO) { DeviceSecurityGuard.inspectDevice(safeCtx) }
      _deviceSecurityState.value = report
      if (!report.isCleanMobile && appSettingsState.value.antiCheatLockEnabled) {
        repository.triggerInMatchAntiCheatBan(report, activeMatchId, activeMatchTitle)
          .onSuccess { banned ->
            if (banned) {
              _events.emit(
                AppEvent.Message(
                  "🚫 অ্যান্টি-হ্যাক শিল্ড: হেড ইমুলেটর / প্যানেল শনাক্ত হওয়ায় আইডি সরাসরি ব্যান করা হয়েছে!",
                  isError = true,
                )
              )
            }
          }
      }
    }
  }

  fun transferSuperAdminByEmail(
    email: String,
    onDone: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        repository.transferSuperAdminByEmail(email)
          .onSuccess { newOwnerName ->
            _events.emit(AppEvent.Message("👑 $newOwnerName এখন নতুন সুপার অ্যাডমিন!"))
            onDone()
          }
          .onFailure { err ->
            _events.emit(AppEvent.Message(err.localizedMessage ?: "সুপার অ্যাডমিন হস্তান্তর করা যায়নি", isError = true))
          }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun transferSuperAdminToUser(
    targetUser: UserProfile,
    onDone: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        repository.transferSuperAdminToUser(targetUser)
          .onSuccess { newOwnerName ->
            _events.emit(AppEvent.Message("👑 $newOwnerName এখন নতুন সুপার অ্যাডমিন!"))
            onDone()
          }
          .onFailure { err ->
            _events.emit(AppEvent.Message(err.localizedMessage ?: "সুপার অ্যাডমিন হস্তান্তর করা যায়নি", isError = true))
          }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun seedDefaultDiamondPackages() {
    runAction("জনপ্রিয় ডায়মন্ড প্যাকেজসমূহ লোড করা হয়েছে!") {
      repository.ensureDefaultDiamondPackages()
    }
  }

  fun saveDiamondPackage(
    packageId: String?,
    name: String,
    diamonds: Long,
    priceBdt: Long,
    category: String,
    badgeText: String?,
    active: Boolean,
    sortOrder: Long,
    gameName: String = "Free Fire",
    bonusDiamonds: Long = 0L,
    imageBase64: String? = null,
    startDate: String? = null,
    endDate: String? = null,
    onDone: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        repository.saveDiamondPackage(
          packageId = packageId,
          name = name,
          diamonds = diamonds,
          priceBdt = priceBdt,
          category = category,
          badgeText = badgeText,
          active = active,
          sortOrder = sortOrder,
          gameName = gameName,
          bonusDiamonds = bonusDiamonds,
          imageBase64 = imageBase64,
          startDate = startDate,
          endDate = endDate,
        )
          .onSuccess {
            val msg = if (packageId.isNullOrBlank()) "নতুন টপ-আপ অফার যোগ হয়েছে!" else "অফার আপডেট হয়েছে!"
            _events.emit(AppEvent.Message(msg))
            onDone()
          }
          .onFailure { err ->
            _events.emit(AppEvent.Message(err.localizedMessage ?: "অফার সংরক্ষণ করা যায়নি", isError = true))
          }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun deleteDiamondPackage(packageId: String) {
    runAction("প্যাকেজটি মুছে ফেলা হয়েছে।") {
      repository.deleteDiamondPackage(packageId)
    }
  }

  fun placeDiamondOrder(
    pkg: DiamondPackage,
    ffUid: String,
    ffIgn: String?,
    paymentMethod: String,
    senderNumber: String?,
    trxId: String?,
    onDone: () -> Unit = {},
  ) {
    val displayName =
      (userProfileState.value as? UiState.Success)?.data?.displayName?.ifBlank { "Player" } ?: "Player"
    viewModelScope.launch {
      _isBusy.value = true
      try {
        repository.placeDiamondOrder(
          pkg = pkg,
          userName = displayName,
          ffUid = ffUid,
          ffIgn = ffIgn,
          paymentMethod = paymentMethod,
          senderNumber = senderNumber,
          trxId = trxId,
        )
          .onSuccess {
            val msg =
              if (paymentMethod == "WALLET") {
                "ডায়মন্ড অর্ডার সফল হয়েছে! অ্যাডমিন আপনার UID-তে (${ffUid.trim()}) দ্রুত টপ-আপ পাঠিয়ে দেবেন।"
              } else {
                "আপনার ডায়মন্ড অর্ডার জমা হয়েছে! পেমেন্ট যাচাই করেই অ্যাডমিন টপ-আপ পাঠিয়ে দেবেন।"
              }
            _events.emit(AppEvent.Message(msg))
            onDone()
          }
          .onFailure { err ->
            _events.emit(AppEvent.Message(err.localizedMessage ?: "ডায়মন্ড অর্ডার সম্পন্ন করা যায়নি", isError = true))
          }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun updateDiamondOrderStatus(
    order: DiamondOrder,
    newStatus: String,
    adminNote: String? = null,
    onDone: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        repository.updateDiamondOrderStatus(order, newStatus, adminNote)
          .onSuccess {
            val msg = when (newStatus) {
              "PROCESSING" -> "অর্ডারটি প্রসেসিং (টপ-আপ চলছে) হিসেবে চিহ্নিত হয়েছে!"
              "APPROVED" -> "✅ অর্ডার Approved হয়েছে ও টপ-আপ নিশ্চিত করা হয়েছে!"
              "COMPLETED" -> "✅ ডায়মন্ড অর্ডার ডেলিভার্ড হিসেবে সম্পন্ন হয়েছে!"
              "REJECTED" ->
                if (order.paymentMethod == "WALLET") "❌ অর্ডার Rejected করে ৳${order.priceBdt} ওয়ালেটে ফেরত দেওয়া হয়েছে।"
                else "❌ অর্ডারটি Rejected হিসেবে চিহ্নিত হয়েছে।"
              else ->
                if (order.paymentMethod == "WALLET") "অর্ডার বাতিল করে ৳${order.priceBdt} ওয়ালেটে ফেরত দেওয়া হয়েছে।"
                else "অর্ডার বাতিল করা হয়েছে।"
            }
            _events.emit(AppEvent.Message(msg))
            onDone()
          }
          .onFailure { err ->
            _events.emit(AppEvent.Message(err.localizedMessage ?: "অর্ডার স্ট্যাটাস আপডেট করা যায়নি", isError = true))
          }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun deleteMyAccount(onDeleted: () -> Unit) {
    viewModelScope.launch {
      _isBusy.value = true
      try {
        repository.deleteMyAccount()
          .onSuccess {
            _events.emit(AppEvent.Message("আপনার অ্যাকাউন্ট স্থায়ীভাবে মুছে ফেলা হয়েছে।"))
            onDeleted()
          }
          .onFailure { err ->
            _events.emit(AppEvent.Message(err.localizedMessage ?: "অ্যাকাউন্ট ডিলিট করা যায়নি", isError = true))
          }
      } finally {
        _isBusy.value = false
      }
    }
  }

  fun showMessage(text: String, isError: Boolean = false) {
    viewModelScope.launch {
      _events.emit(AppEvent.Message(text, isError = isError))
    }
  }
}
