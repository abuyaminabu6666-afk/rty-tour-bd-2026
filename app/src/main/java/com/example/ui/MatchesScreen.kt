package com.example.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AppSettings
import com.example.data.MatchRegistration
import com.example.data.RoomCredentials
import com.example.data.TournamentMatch
import com.example.data.UserProfile
import com.example.notifications.TournamentNotificationHelper
import com.example.security.DeviceSecurityReport
import com.example.ui.theme.BlazeAmber
import com.example.ui.theme.BlazeGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.VictoryGreen

@Composable
fun MatchesScreen(
  viewModel: TournamentViewModel,
  onNavigateToWallet: () -> Unit,
  onNavigateToScoreboard: (String) -> Unit,
  onShowToast: (String) -> Unit,
) {
  val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
  val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
  val appSettings by viewModel.appSettingsState.collectAsStateWithLifecycle()
  val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
  val canManageRoom = isAdmin
  val selectedMatchId by viewModel.selectedMatchId.collectAsStateWithLifecycle()
  val selectedMatchState by viewModel.selectedMatchState.collectAsStateWithLifecycle()
  val registrationsState by viewModel.selectedMatchRegistrationsState.collectAsStateWithLifecycle()
  val roomState by viewModel.selectedMatchRoomState.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
  val deviceSecurity by viewModel.deviceSecurityState.collectAsStateWithLifecycle()
  val context = LocalContext.current

  var selectedFilter by remember { mutableStateOf("ALL") }
  var showCreateMatchDialog by remember { mutableStateOf(false) }
  var showAdminSettingsDialog by remember { mutableStateOf(false) }
  var quickJoinMatch by remember { mutableStateOf<TournamentMatch?>(null) }
  var quickRoomMatch by remember { mutableStateOf<TournamentMatch?>(null) }

  val userProfile = (profileState as? UiState.Success)?.data
  val walletBalance = userProfile?.walletBalance ?: 0L
  val filters = remember {
    listOf(
      "ALL" to "সব ম্যাচ",
      "LIVE" to "লাইভ 🔴",
      "UPCOMING" to "আসন্ন",
      "COMPLETED" to "সমাপ্ত",
      "CANCELLED" to "বাতিল",
    )
  }
  val filteredMatches = remember(matchesState, selectedFilter) {
    val all = (matchesState as? UiState.Success)?.data ?: emptyList()
    if (selectedFilter == "ALL") all else all.filter { it.status == selectedFilter }
  }

  if (selectedMatchId != null) {
    BackHandler { viewModel.selectMatch(null) }
    val match = (selectedMatchState as? UiState.Success)?.data
    val registrations = (registrationsState as? UiState.Success)?.data ?: emptyList()
    val room = (roomState as? UiState.Success)?.data
    MatchDetailScreen(
      match = match,
      registrations = registrations,
      roomCredentials = room,
      userProfile = userProfile,
      appSettings = appSettings,
      deviceSecurity = deviceSecurity,
      currentUserId = viewModel.currentUserId,
      walletBalance = walletBalance,
      isAdmin = isAdmin,
      isBusy = isBusy,
      onBack = { viewModel.selectMatch(null) },
      onJoinMatch = { targetMatch, teamName, players, contact, onDone ->
        viewModel.joinMatch(targetMatch, teamName, players, contact, onDone)
      },
      onGoToWallet = {
        viewModel.selectMatch(null)
        onNavigateToWallet()
      },
      onOpenScoreboard = { mId ->
        viewModel.selectMatch(null)
        onNavigateToScoreboard(mId)
      },
      onPublishRoom = { mId, rId, rPass -> viewModel.publishRoomCredentials(mId, rId, rPass) },
      onEditMatch = { mId, title, mode, map, rules, mobileOnly, selfRegOpen, fee, prize, kill, slots, time, epochMillis ->
        viewModel.editMatch(mId, title, mode, map, rules, mobileOnly, selfRegOpen, fee, prize, kill, slots, time, epochMillis)
      },
      onToggleSelfRegistration = { mId, open -> viewModel.toggleSelfRegistration(mId, open) },
      onUpdateStatus = { mId, status -> viewModel.updateMatchStatus(mId, status) },
      onEndMatch = { m -> viewModel.endMatchAndUpdateStandings(m) },
      onCancelMatch = { m, reason, onDone -> viewModel.cancelMatchAndRefund(m, reason, onDone) },
      onSubmitCheatReport = { m, sName, sUid, cType, desc, onDone ->
        viewModel.submitCheatReport(m.id, m.title, null, sName, sUid, cType, desc, onDone)
      },
      onVerifyInMatchAntiCheat = { m ->
        viewModel.triggerInMatchCheatCheck(context, m.id, m.title)
      },
      onBanUser = { targetUserId, reason ->
        viewModel.toggleUserBan(targetUserId, true, reason)
      },
      onCopySuccess = onShowToast,
    )
    return
  }

  Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        ArenaHeroHeader(
          walletBalance = walletBalance,
          isAdmin = isAdmin,
          onWalletClick = onNavigateToWallet,
          onAdminSettingsClick = { showAdminSettingsDialog = true },
        )
      }

      item {
        val shieldClean = deviceSecurity.isCleanMobile
        val shieldColor = if (shieldClean) VictoryGreen else LiveCrimson
        Surface(
          color = ObsidianSurface.copy(alpha = 0.84f),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, shieldColor.copy(alpha = 0.55f)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = if (shieldClean) Icons.Filled.Security else Icons.Filled.GppBad,
              contentDescription = "RTY Anti-Cheat Shield",
              tint = shieldColor,
              modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (shieldClean) "RTY Shield: মোবাইল ভেরিফায়েড (কোনো হ্যাক/এমুলেটর নেই)"
                else "RTY Shield সতর্কতা: ${deviceSecurity.riskReasons.firstOrNull() ?: "অনিরাপদ ডিভাইস"}",
                style = MaterialTheme.typography.labelMedium,
                color = shieldColor,
              )
              Text(
                text = "${deviceSecurity.deviceLabel} • ${deviceSecurity.deviceHash}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      item {
        val hasNotifPerm = TournamentNotificationHelper.hasNotificationPermission(context)
        val notifColor = if (hasNotifPerm) ElectricCyan else BlazeGold
        Surface(
          color = ObsidianSurface.copy(alpha = 0.84f),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, notifColor.copy(alpha = 0.5f)),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = !hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
              val settingsIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
              }
              context.startActivity(settingsIntent)
            }
            .testTag("match_notification_status_banner"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = if (hasNotifPerm) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
              contentDescription = "ম্যাচ পুশ নোটিফিকেশন",
              tint = notifColor,
              modifier = Modifier.size(18.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (hasNotifPerm) {
                  "অটোমেটিক পুশ অ্যালার্ট চালু ✅"
                } else {
                  "নোটিফিকেশন বন্ধ — রুম আইডি অ্যালার্ট পেতে চালু করুন"
                },
                style = MaterialTheme.typography.labelMedium,
                color = notifColor,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "ম্যাচ শুরুর ১০ মিনিট আগে এবং রুম আইডি ও পাসওয়ার্ড প্রকাশ হলে অটোমেটিক নোটিফিকেশন পাবেন।",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      if (appSettings.announcementText.isNotBlank()) {
        item {
          Surface(
            color = ObsidianSurface.copy(alpha = 0.84f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, BlazeAmber.copy(alpha = 0.5f)),
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(Icons.Filled.Campaign, contentDescription = null, tint = BlazeGold, modifier = Modifier.size(20.dp))
              Text(
                text = appSettings.announcementText,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                modifier = Modifier.weight(1f),
              )
              if (isAdmin) {
                IconButton(
                  onClick = { showAdminSettingsDialog = true },
                  modifier = Modifier.size(32.dp),
                ) {
                  Icon(Icons.Filled.Edit, contentDescription = "ঘোষণা এডিট", tint = BlazeGold, modifier = Modifier.size(16.dp))
                }
              }
            }
          }
        }
      }

      item {
        LazyRow(
          contentPadding = PaddingValues(horizontal = 16.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(filters, key = { it.first }) { (key, label) ->
            FilterChip(
              selected = selectedFilter == key,
              onClick = { selectedFilter = key },
              label = { Text(label) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = BlazeAmber,
                selectedLabelColor = Color(0xFF1A0A00),
              ),
            )
          }
        }
      }

      when (val state = matchesState) {
        is UiState.Loading -> {
          item {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(40.dp),
              contentAlignment = Alignment.Center,
            ) {
              CircularProgressIndicator(color = BlazeAmber)
            }
          }
        }
        is UiState.Error -> {
          item {
            ErrorStateCard(message = state.message, modifier = Modifier.padding(horizontal = 16.dp))
          }
        }
        is UiState.Success -> {
          if (filteredMatches.isEmpty()) {
            item {
              EmptyMatchesCard(
                isAdmin = isAdmin,
                onCreateClick = { showCreateMatchDialog = true },
              )
            }
          } else {
            items(filteredMatches, key = { it.id }, contentType = { "match_card" }) { match ->
              val securityBlocked = !canManageRoom && appSettings.antiCheatLockEnabled && match.mobileOnly && !deviceSecurity.isCleanMobile
              MatchCard(
                match = match,
                onClick = { viewModel.selectMatch(match.id) },
                onQuickJoin = if (match.status == "UPCOMING" && match.selfRegistrationOpen && match.registeredCount < match.maxSlots) {
                  {
                    if (securityBlocked) {
                      viewModel.selectMatch(match.id)
                    } else {
                      quickJoinMatch = match
                    }
                  }
                } else null,
                onQuickRoomSetup = if (canManageRoom && match.status !in listOf("COMPLETED", "CANCELLED")) {
                  { quickRoomMatch = match }
                } else null,
                modifier = Modifier.padding(horizontal = 16.dp),
              )
            }
          }
        }
      }
    }

    if (isAdmin) {
      ExtendedFloatingActionButton(
        onClick = { showCreateMatchDialog = true },
        icon = { Icon(Icons.Filled.Add, contentDescription = "নতুন ম্যাচ দিন") },
        text = { Text("নতুন ম্যাচ দিন", fontWeight = FontWeight.Bold) },
        containerColor = BlazeAmber,
        contentColor = Color(0xFF1A0A00),
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .padding(16.dp)
          .testTag("create_match_fab"),
      )
    }
  }

  val targetQuickRoom = quickRoomMatch
  if (targetQuickRoom != null) {
    PublishRoomDialog(
      initialRoomId = "",
      initialPassword = "",
      onDismiss = { quickRoomMatch = null },
      onSave = { rId, rPass ->
        viewModel.publishRoomCredentials(targetQuickRoom.id, rId, rPass)
        quickRoomMatch = null
      },
    )
  }

  val targetQuickJoin = quickJoinMatch
  if (targetQuickJoin != null) {
    TeamRegistrationDialog(
      match = targetQuickJoin,
      userProfile = userProfile,
      walletBalance = walletBalance,
      isBusy = isBusy,
      onDismiss = { quickJoinMatch = null },
      onGoToWallet = {
        quickJoinMatch = null
        onNavigateToWallet()
      },
      onSubmit = { teamName, players, contact ->
        viewModel.joinMatch(targetQuickJoin, teamName, players, contact) {
          quickJoinMatch = null
          viewModel.selectMatch(targetQuickJoin.id)
        }
      },
    )
  }

  if (showCreateMatchDialog) {
    CreateOrEditMatchDialog(
      existingMatch = null,
      isBusy = isBusy,
      onDismiss = { showCreateMatchDialog = false },
      onCreate = { title, mode, mapName, rules, mobileOnly, selfRegOpen, entryFee, prizePool, perKill, winPts, killPts, maxSlots, time, epochMillis, rId, rPass ->
        viewModel.publishMatch(
          title = title,
          mode = mode,
          mapName = mapName,
          rulesNote = rules,
          mobileOnly = mobileOnly,
          selfRegistrationOpen = selfRegOpen,
          entryFee = entryFee,
          prizePool = prizePool,
          perKillPrize = perKill,
          winPoints = winPts,
          killPoints = killPts,
          maxSlots = maxSlots,
          scheduledTime = time,
          scheduledEpochMillis = epochMillis,
          roomId = rId,
          roomPassword = rPass,
        )
        showCreateMatchDialog = false
      },
    )
  }

  if (showAdminSettingsDialog) {
    AdminSettingsDialog(
      settings = appSettings,
      isBusy = isBusy,
      onDismiss = { showAdminSettingsDialog = false },
      onSave = { bkash, nagad, announcement, antiCheatLock, referralBonus, telegramUrl ->
        viewModel.saveAppSettings(bkash, nagad, announcement, antiCheatLock, referralBonus, telegramUrl)
        showAdminSettingsDialog = false
      },
    )
  }
}

@Composable
private fun ArenaHeroHeader(
  walletBalance: Long,
  isAdmin: Boolean,
  onWalletClick: () -> Unit,
  onAdminSettingsClick: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .height(182.dp)
      .padding(horizontal = 16.dp, vertical = 10.dp),
    shape = RoundedCornerShape(22.dp),
    color = ObsidianSurface.copy(alpha = 0.90f),
    border = gamingAccentBorder(primaryColor = BlazeAmber, secondaryColor = ElectricCyan),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .clip(RoundedCornerShape(22.dp))
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_esports_arena_banner),
        contentDescription = "RTY TOUR BD Esports Arena",
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Crop,
        alpha = 0.82f,
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.horizontalGradient(
              colors = listOf(
                ObsidianBg.copy(alpha = 0.92f),
                ObsidianBg.copy(alpha = 0.65f),
                ObsidianBg.copy(alpha = 0.34f),
              )
            )
          )
      )

      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
              color = BlazeAmber,
              shape = RoundedCornerShape(8.dp),
            ) {
              Text(
                text = "FF ARENA • RTY TOUR BD",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF1A0A00),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            if (isAdmin) {
              Surface(
                color = ElectricCyan.copy(alpha = 0.22f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .clickable(onClick = onAdminSettingsClick)
                  .testTag("admin_settings_chip"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(Icons.Filled.Settings, contentDescription = "অ্যাডমিন সেটিংস", tint = ElectricCyan, modifier = Modifier.size(13.dp))
                  Text("কন্ট্রোল", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                }
              }
            }
          }

        Surface(
          color = ObsidianSurface.copy(alpha = 0.92f),
          shape = RoundedCornerShape(50),
          border = BorderStroke(1.dp, BlazeGold.copy(alpha = 0.55f)),
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onWalletClick)
            .testTag("hero_wallet_chip"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              Icons.Filled.AccountBalanceWallet,
              contentDescription = "ওয়ালেট ব্যালেন্স",
              tint = BlazeGold,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "৳$walletBalance",
              style = MaterialTheme.typography.labelLarge,
              color = BlazeGold,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      Column {
        Text(
          text = "ফ্রি ফায়ার চ্যাম্পিয়নশিপ",
          style = MaterialTheme.typography.headlineSmall,
          color = Color.White,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "ম্যাচ জয়েন করুন, লাইভ স্কোর দেখুন ও পুরস্কার জিতুন",
          style = MaterialTheme.typography.bodySmall,
          color = Color(0xFFD5DFEF),
        )
      }
      }
    }
  }
}

@Composable
fun MatchCard(
  match: TournamentMatch,
  onClick: () -> Unit,
  onQuickJoin: (() -> Unit)? = null,
  onQuickRoomSetup: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val statusColor =
    when (match.status) {
      "LIVE" -> LiveCrimson
      "COMPLETED" -> VictoryGreen
      "CANCELLED" -> LiveCrimson
      else -> BlazeGold
    }
  val statusLabel =
    when (match.status) {
      "LIVE" -> "LIVE 🔴"
      "COMPLETED" -> "সমাপ্ত ✅"
      "CANCELLED" -> "বাতিল ↩️"
      else -> "আসন্ন"
    }
  val progress =
    if (match.maxSlots > 0) (match.registeredCount.toFloat() / match.maxSlots.toFloat()).coerceIn(0f, 1f)
    else 0f

  Card(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick)
      .testTag("match_card_${match.id}"),
    colors = gamingGlassCardColors(),
    border = when (match.status) {
      "LIVE" -> BorderStroke(1.4.dp, LiveCrimson.copy(alpha = 0.8f))
      "UPCOMING" -> gamingAccentBorder(primaryColor = BlazeAmber, secondaryColor = ElectricCyan)
      else -> BorderStroke(1.dp, ObsidianOutline)
    },
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          BadgeChip(text = match.mode, containerColor = ObsidianCardElevated, contentColor = ElectricCyan)
          BadgeChip(text = match.mapName, containerColor = ObsidianCardElevated, contentColor = Color.White)
          if (match.mobileOnly) {
            BadgeChip(text = "Mobile", containerColor = VictoryGreen.copy(alpha = 0.16f), contentColor = VictoryGreen)
          }
        }
        BadgeChip(
          text = statusLabel,
          containerColor = statusColor.copy(alpha = 0.16f),
          contentColor = statusColor,
        )
      }

      Text(
        text = match.title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      if (!match.rulesNote.isNullOrBlank()) {
        Text(
          text = "নিয়ম: ${match.rulesNote}",
          style = MaterialTheme.typography.bodySmall,
          color = BlazeGold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        StatBox(
          label = "এন্ট্রি ফি",
          value = if (match.entryFee == 0L) "ফ্রি" else "৳${match.entryFee}",
          valueColor = if (match.entryFee == 0L) VictoryGreen else BlazeGold,
          modifier = Modifier.weight(1f),
        )
        StatBox(
          label = "প্রাইজ পুল",
          value = "৳${match.prizePool}",
          valueColor = BlazeAmber,
          modifier = Modifier.weight(1f),
        )
        StatBox(
          label = "প্রতি কিল",
          value = "৳${match.perKillPrize}",
          valueColor = ElectricCyan,
          modifier = Modifier.weight(1f),
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
            Text(match.scheduledTime, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Text(
            text = "${match.registeredCount}/${match.maxSlots} স্লট",
            style = MaterialTheme.typography.labelMedium,
            color = if (match.registeredCount >= match.maxSlots) LiveCrimson else VictoryGreen,
          )
        }
        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(50)),
          color = if (match.status == "LIVE") LiveCrimson else BlazeAmber,
          trackColor = ObsidianSurfaceVariant,
        )
      }

      if (onQuickJoin != null) {
        Button(
          onClick = onQuickJoin,
          modifier = Modifier.fillMaxWidth().height(44.dp),
          colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
        ) {
          Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (match.entryFee == 0L) "ফ্রি রেজিস্ট্রেশন ও জয়েন করুন" else "নিজে রেজিস্ট্রেশন ও জয়েন করুন (৳${match.entryFee})",
            fontWeight = FontWeight.Bold,
          )
        }
      } else if (match.status == "UPCOMING" && !match.selfRegistrationOpen) {
        BadgeChip(
          text = "সেলফ-রেজিস্ট্রেশন আপাতত বন্ধ",
          containerColor = LiveCrimson.copy(alpha = 0.16f),
          contentColor = LiveCrimson,
        )
      }

      if (onQuickRoomSetup != null) {
        OutlinedButton(
          onClick = onQuickRoomSetup,
          modifier = Modifier.fillMaxWidth().height(42.dp).testTag("quick_room_setup_${match.id}"),
          border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
        ) {
          Icon(Icons.Filled.Key, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("রুম আইডি ও পাসওয়ার্ড বসান", color = ElectricCyan, fontWeight = FontWeight.SemiBold)
        }
      }

      if (match.status == "CANCELLED") {
        Surface(
          color = LiveCrimson.copy(alpha = 0.14f),
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = if (match.entryFee > 0L) "ম্যাচ বাতিল — সব এন্ট্রি ফি ওয়ালেটে অটোমেটিক ফেরত দেওয়া হয়েছে"
              else "ম্যাচটি বাতিল করা হয়েছে",
              style = MaterialTheme.typography.labelMedium,
              color = LiveCrimson,
              fontWeight = FontWeight.SemiBold,
            )
            if (!match.cancelReason.isNullOrBlank()) {
              Text(
                text = "কারণ: ${match.cancelReason}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      } else if (!match.winnerTeam.isNullOrBlank()) {
        Surface(
          color = VictoryGreen.copy(alpha = 0.14f),
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = BlazeGold, modifier = Modifier.size(18.dp))
            Text(
              text = "বিজয়ী: ${match.winnerTeam}",
              style = MaterialTheme.typography.titleSmall,
              color = VictoryGreen,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MatchDetailScreen(
  match: TournamentMatch?,
  registrations: List<MatchRegistration>,
  roomCredentials: RoomCredentials?,
  userProfile: UserProfile?,
  appSettings: AppSettings,
  deviceSecurity: DeviceSecurityReport,
  currentUserId: String,
  walletBalance: Long,
  isAdmin: Boolean,
  isBusy: Boolean,
  onBack: () -> Unit,
  onJoinMatch: (TournamentMatch, String, List<String>, String, () -> Unit) -> Unit,
  onGoToWallet: () -> Unit,
  onOpenScoreboard: (String) -> Unit,
  onPublishRoom: (String, String, String) -> Unit,
  onEditMatch: (String, String, String, String, String, Boolean, Boolean, Long, Long, Long, Long, String, Long?) -> Unit,
  onToggleSelfRegistration: (String, Boolean) -> Unit,
  onUpdateStatus: (String, String) -> Unit,
  onEndMatch: (TournamentMatch) -> Unit,
  onCancelMatch: (TournamentMatch, String?, () -> Unit) -> Unit,
  onSubmitCheatReport: (TournamentMatch, String, String, String, String, () -> Unit) -> Unit,
  onVerifyInMatchAntiCheat: (TournamentMatch) -> Unit,
  onBanUser: (String, String) -> Unit,
  onCopySuccess: (String) -> Unit,
) {
  if (match == null) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator(color = BlazeAmber)
    }
    return
  }

  val canManageRoom = isAdmin
  val isMatchEndedOrCancelled = match.status == "COMPLETED" || match.status == "CANCELLED"
  val clipboard = LocalClipboardManager.current
  val context = LocalContext.current
  val alreadyJoined = registrations.any { it.userId == currentUserId }
  val isSecurityBlocked = !canManageRoom && appSettings.antiCheatLockEnabled && match.mobileOnly && !deviceSecurity.isCleanMobile

  LaunchedEffect(match.id, match.status, alreadyJoined, appSettings.antiCheatLockEnabled, canManageRoom) {
    if (!canManageRoom && alreadyJoined && match.mobileOnly && appSettings.antiCheatLockEnabled && match.status in listOf("UPCOMING", "LIVE")) {
      onVerifyInMatchAntiCheat(match)
    }
  }
  var showJoinDialog by remember { mutableStateOf(false) }
  var showRoomDialog by remember { mutableStateOf(false) }
  var showEditDialog by remember { mutableStateOf(false) }
  var showCancelDialog by remember { mutableStateOf(false) }
  var showCheatReportDialog by remember { mutableStateOf(false) }
  var showPlayerListDialog by remember { mutableStateOf(false) }
  var showNamesOnlyInline by remember { mutableStateOf(false) }
  var banRosterTarget by remember { mutableStateOf<MatchRegistration?>(null) }
  val slotOrderedRegistrations = remember(registrations) {
    registrations.sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
  }
  val inlineAllPlayers = remember(slotOrderedRegistrations) {
    buildList {
      slotOrderedRegistrations.forEachIndexed { slotIdx, reg ->
        reg.playerNames.forEach { playerName ->
          add(Triple(slotIdx + 1, reg, playerName))
        }
      }
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("match_detail_back_button")) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "পেছনে যান")
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(match.title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
          Text("${match.mode} • ${match.mapName} • ${match.scheduledTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (isAdmin && !isMatchEndedOrCancelled) {
          IconButton(onClick = { showEditDialog = true }) {
            Icon(Icons.Filled.Edit, contentDescription = "ম্যাচ এডিট করুন", tint = BlazeGold)
          }
        }
      }
    }

    item {
      Card(
        colors = gamingGlassCardColors(),
        border = gamingAccentBorder(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatBox("এন্ট্রি ফি", if (match.entryFee == 0L) "ফ্রি" else "৳${match.entryFee}", BlazeGold, Modifier.weight(1f))
            StatBox("প্রাইজ পুল", "৳${match.prizePool}", BlazeAmber, Modifier.weight(1f))
            StatBox("প্রতি কিল", "৳${match.perKillPrize}", ElectricCyan, Modifier.weight(1f))
          }
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatBox("Booyah পয়েন্ট", "${match.winPoints}", VictoryGreen, Modifier.weight(1f))
            StatBox("কিল পয়েন্ট", "${match.killPoints}/কিল", ElectricCyan, Modifier.weight(1f))
            StatBox("স্লট", "${match.registeredCount}/${match.maxSlots}", Color.White, Modifier.weight(1f))
          }
          if (!match.rulesNote.isNullOrBlank()) {
            Surface(color = ObsidianSurfaceVariant, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "ম্যাচের নিয়মাবলি: ${match.rulesNote}",
                style = MaterialTheme.typography.bodySmall,
                color = BlazeGold,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
        }
      }
    }

    if (alreadyJoined || canManageRoom) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = ObsidianCardElevated.copy(alpha = 0.92f)),
          border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Key, contentDescription = null, tint = ElectricCyan)
                Text("কাস্টম রুম আইডি ও পাসওয়ার্ড", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
              }
              if (canManageRoom && !isMatchEndedOrCancelled) {
                TextButton(onClick = { showRoomDialog = true }, modifier = Modifier.testTag("detail_update_room_button")) {
                  Text(if (roomCredentials == null) "রুম দিন" else "আপডেট করুন")
                }
              }
            }
            if (roomCredentials == null) {
              Text(
                text = "ম্যাচ শুরুর কিছুক্ষণ আগে অ্যাডমিন বা অফিসার রুম আইডি ও পাসওয়ার্ড প্রকাশ করবেন।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (canManageRoom && !isMatchEndedOrCancelled) {
                Button(
                  onClick = { showRoomDialog = true },
                  modifier = Modifier.fillMaxWidth(),
                  colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001F29)),
                ) {
                  Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("এখনই রুম আইডি ও পাসওয়ার্ড সেট করুন", fontWeight = FontWeight.Bold)
                }
              }
            } else {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                  Text("Room ID: ${roomCredentials.roomId}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                  Text("Password: ${roomCredentials.roomPassword}", style = MaterialTheme.typography.titleMedium, color = BlazeGold)
                }
                IconButton(onClick = {
                  clipboard.setText(AnnotatedString("Room ID: ${roomCredentials.roomId} | Pass: ${roomCredentials.roomPassword}"))
                  onCopySuccess("রুম আইডি ও পাসওয়ার্ড কপি হয়েছে!")
                }) {
                  Icon(Icons.Filled.ContentCopy, contentDescription = "কপি করুন", tint = BlazeGold)
                }
              }
            }
          }
        }
      }
    }

    if (alreadyJoined && match.mobileOnly && appSettings.antiCheatLockEnabled && !canManageRoom && !isSecurityBlocked) {
      item {
        Surface(
          color = VictoryGreen.copy(alpha = 0.12f),
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, VictoryGreen.copy(alpha = 0.55f)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(Icons.Filled.Shield, contentDescription = "Anti-Cheat Shield", tint = VictoryGreen, modifier = Modifier.size(20.dp))
            Text(
              text = "ইন-ম্যাচ Anti-Head-Emulator ও Anti-Panel শিল্ড সক্রিয়: হেড ইমুলেটর বা প্যানেল ব্যবহার করলে সাথে সাথে আইডি ডাইরেক্ট ব্যান ও Garena FF Support-এ রিপোর্ট হবে।",
              style = MaterialTheme.typography.labelSmall,
              color = VictoryGreen,
            )
          }
        }
      }
    }

    if (isSecurityBlocked) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = ObsidianSurface.copy(alpha = 0.92f)),
          border = BorderStroke(1.5.dp, LiveCrimson),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Filled.GppBad, contentDescription = null, tint = LiveCrimson)
              Text("হেড ইমুলেটর / চিট / প্যানেল ব্লক ও ব্যান", style = MaterialTheme.typography.titleMedium, color = LiveCrimson, fontWeight = FontWeight.Bold)
            }
            Text(
              text = "এই ম্যাচটি শুধুমাত্র ভেরিফায়েড মোবাইল খেলোয়াড়দের জন্য। আপনার ডিভাইসে নিচের ঝুঁকি পাওয়া গেছে:",
              style = MaterialTheme.typography.bodySmall,
              color = Color.White,
            )
            deviceSecurity.riskReasons.forEach { reason ->
              Text("• $reason", style = MaterialTheme.typography.bodySmall, color = BlazeGold)
            }
          }
        }
      }
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (match.status == "CANCELLED") {
          Card(
            colors = CardDefaults.cardColors(containerColor = LiveCrimson.copy(alpha = 0.14f)),
            border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.6f)),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Cancel, contentDescription = null, tint = LiveCrimson)
                Text("এই ম্যাচটি বাতিল করা হয়েছে", color = LiveCrimson, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
              if (!match.cancelReason.isNullOrBlank()) {
                Text("কারণ: ${match.cancelReason}", style = MaterialTheme.typography.bodySmall, color = Color.White)
              }
              val myReg = registrations.firstOrNull { it.userId == currentUserId }
              if (myReg != null && myReg.paidAmount > 0L) {
                Text(
                  text = "✅ আপনার ৳${myReg.paidAmount} এন্ট্রি ফি আপনার ওয়ালেটে অটোমেটিক ফেরত দেওয়া হয়েছে!",
                  style = MaterialTheme.typography.bodySmall,
                  color = VictoryGreen,
                  fontWeight = FontWeight.SemiBold,
                )
                OutlinedButton(
                  onClick = onGoToWallet,
                  border = BorderStroke(1.dp, VictoryGreen),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = VictoryGreen, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("ওয়ালেটে রিফান্ড দেখুন", color = VictoryGreen, fontWeight = FontWeight.Bold)
                }
              } else if (match.entryFee > 0L) {
                Text(
                  text = "নিবন্ধিত সব খেলোয়াড়ের এন্ট্রি ফি ওয়ালেটে অটোমেটিক ফেরত দেওয়া হয়েছে।",
                  style = MaterialTheme.typography.bodySmall,
                  color = BlazeGold,
                )
              }
            }
          }
        } else if (match.status == "UPCOMING" && !alreadyJoined && match.registeredCount < match.maxSlots) {
          val canSelfJoin = !isSecurityBlocked && match.selfRegistrationOpen
          Button(
            onClick = { showJoinDialog = true },
            enabled = canSelfJoin && !isBusy,
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("join_match_button"),
            colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
          ) {
            Icon(Icons.Filled.Groups, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            val feeText =
              when {
                isSecurityBlocked -> "মোবাইল ডিভাইস ছাড়া জয়েন করা যাবে না"
                !match.selfRegistrationOpen -> "সেলফ-রেজিস্ট্রেশন আপাতত বন্ধ রয়েছে"
                match.entryFee == 0L -> "ফ্রি নিবন্ধন করুন"
                else -> "৳${match.entryFee} দিয়ে দলে নিবন্ধন করুন"
              }
            Text(feeText, fontWeight = FontWeight.Bold)
          }
        } else if (alreadyJoined) {
          Surface(
            color = VictoryGreen.copy(alpha = 0.14f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, VictoryGreen.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Filled.Verified, contentDescription = null, tint = VictoryGreen)
              Text("আপনার দল এই ম্যাচে নিবন্ধিত আছে!", color = VictoryGreen, style = MaterialTheme.typography.titleSmall)
            }
          }
        }

        OutlinedButton(
          onClick = { onOpenScoreboard(match.id) },
          modifier = Modifier.fillMaxWidth().height(48.dp),
          border = BorderStroke(1.dp, ElectricCyan),
        ) {
          Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = ElectricCyan)
          Spacer(modifier = Modifier.width(8.dp))
          Text("লাইভ স্কোরবোর্ড দেখুন", color = ElectricCyan)
        }

        OutlinedButton(
          onClick = { showCheatReportDialog = true },
          modifier = Modifier.fillMaxWidth().height(46.dp),
          border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.7f)),
        ) {
          Icon(Icons.Filled.Flag, contentDescription = null, tint = LiveCrimson, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("হ্যাকার / প্যানেল / এমুলেটর রিপোর্ট করুন", color = LiveCrimson)
        }

        if (isAdmin) {
          Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceVariant.copy(alpha = 0.9f)),
            border = BorderStroke(1.dp, BlazeAmber.copy(alpha = 0.4f)),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("অ্যাডমিন ম্যাচ নিয়ন্ত্রণ", style = MaterialTheme.typography.titleSmall, color = BlazeGold)
              if (match.status == "UPCOMING") {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text("সেলফ-রেজিস্ট্রেশন চালু রাখুন", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    Text("চালু থাকলে প্লেয়াররা নিজেরাই রেজিস্ট্রেশন করে জয়েন করবে", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  Switch(
                    checked = match.selfRegistrationOpen,
                    onCheckedChange = { open -> onToggleSelfRegistration(match.id, open) },
                    enabled = !isBusy,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VictoryGreen),
                  )
                }
              }
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (match.status == "UPCOMING") {
                  Button(
                    onClick = { onUpdateStatus(match.id, "LIVE") },
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson),
                  ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("LIVE শুরু করুন")
                  }
                }
                if (!isMatchEndedOrCancelled) {
                  Button(
                    onClick = { onEndMatch(match) },
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = VictoryGreen, contentColor = Color(0xFF002110)),
                  ) {
                    Text("সমাপ্ত ও র‍্যাঙ্কিং আপডেট", maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }
              }
              if (!isMatchEndedOrCancelled) {
                OutlinedButton(
                  onClick = { showCancelDialog = true },
                  enabled = !isBusy,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("cancel_match_button"),
                  border = BorderStroke(1.dp, LiveCrimson),
                ) {
                  Icon(Icons.Filled.Cancel, contentDescription = null, tint = LiveCrimson, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = if (match.entryFee > 0L) "ম্যাচ বাতিল ও এন্ট্রি ফি অটো-ফেরত" else "ম্যাচ বাতিল করুন",
                    color = LiveCrimson,
                    fontWeight = FontWeight.Bold,
                  )
                }
              } else if (match.status == "CANCELLED") {
                Text(
                  text = "✅ ম্যাচ বাতিল ও সব পেইড এন্ট্রি ফি ফেরত সম্পন্ন হয়েছে।",
                  style = MaterialTheme.typography.bodySmall,
                  color = VictoryGreen,
                )
              }
            }
          }
        }
      }
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "জয়েন করা খেলোয়াড়দের লিস্ট (${registrations.size})",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          if (registrations.isNotEmpty()) {
            OutlinedButton(
              onClick = { showPlayerListDialog = true },
              contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
              border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
              modifier = Modifier.testTag("open_joined_list_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.FormatListBulleted, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("কপি / লিস্ট দিন", color = ElectricCyan, style = MaterialTheme.typography.labelMedium)
            }
          }
        }
        if (registrations.isNotEmpty()) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = !showNamesOnlyInline,
              onClick = { showNamesOnlyInline = false },
              label = { Text("স্লট ও দল (${registrations.size})") },
            )
            FilterChip(
              selected = showNamesOnlyInline,
              onClick = { showNamesOnlyInline = true },
              label = { Text("অটো খেলোয়াড় লিস্ট") },
            )
          }
        }
      }
    }

    if (registrations.isEmpty()) {
      item {
        Text(
          text = "এখনো কোনো দল নিবন্ধন করেনি। প্রথম দল হিসেবে জয়েন করুন!",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else if (showNamesOnlyInline) {
      val allPlayers = inlineAllPlayers
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = ObsidianSurface.copy(alpha = 0.9f)),
          border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "লাইভ অটো-লিস্ট (মোট ${allPlayers.size} জন খেলোয়াড় জয়েন করেছে)",
              style = MaterialTheme.typography.labelLarge,
              color = ElectricCyan,
            )
            allPlayers.forEachIndexed { pIdx, (slotNo, reg, playerName) ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "${(pIdx + 1).toString().padStart(2, '0')}. $playerName",
                  style = MaterialTheme.typography.bodyMedium,
                  color = Color.White,
                  modifier = Modifier.weight(1f),
                )
                Text(
                  text = "Slot #${slotNo.toString().padStart(2, '0')} • ${reg.teamName}",
                  style = MaterialTheme.typography.labelSmall,
                  color = BlazeGold,
                )
              }
            }
          }
        }
      }
    } else {
      itemsIndexed(slotOrderedRegistrations, key = { _, reg -> reg.id }, contentType = { _, _ -> "slot_row" }) { index, reg ->
        Card(
          colors = CardDefaults.cardColors(containerColor = ObsidianSurface.copy(alpha = 0.88f)),
          border = BorderStroke(1.dp, ObsidianOutline),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BadgeChip(
                  text = "Slot #${(index + 1).toString().padStart(2, '0')}",
                  containerColor = ElectricCyan.copy(alpha = 0.16f),
                  contentColor = ElectricCyan,
                )
                Text(reg.teamName, style = MaterialTheme.typography.titleMedium, color = Color.White)
              }
              Text(
                text = reg.playerNames.mapIndexed { pIdx, pName -> "${pIdx + 1}. $pName" }.joinToString("  •  "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              BadgeChip(
                text = "${reg.matchPoints} PTS",
                containerColor = BlazeAmber.copy(alpha = 0.16f),
                contentColor = BlazeGold,
              )
              if (isAdmin && reg.userId != currentUserId) {
                IconButton(
                  onClick = { banRosterTarget = reg },
                  modifier = Modifier.size(34.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Block,
                    contentDescription = "খেলোয়াড় ব্যান করুন",
                    tint = LiveCrimson.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showJoinDialog) {
    TeamRegistrationDialog(
      match = match,
      userProfile = userProfile,
      walletBalance = walletBalance,
      isBusy = isBusy,
      onDismiss = { showJoinDialog = false },
      onGoToWallet = {
        showJoinDialog = false
        onGoToWallet()
      },
      onSubmit = { teamName, players, contact ->
        onJoinMatch(match, teamName, players, contact) {
          showJoinDialog = false
        }
      },
    )
  }

  if (showRoomDialog) {
    PublishRoomDialog(
      initialRoomId = roomCredentials?.roomId ?: "",
      initialPassword = roomCredentials?.roomPassword ?: "",
      onDismiss = { showRoomDialog = false },
      onSave = { rId, rPass ->
        onPublishRoom(match.id, rId, rPass)
        showRoomDialog = false
      },
    )
  }

  if (showEditDialog) {
    CreateOrEditMatchDialog(
      existingMatch = match,
      isBusy = isBusy,
      onDismiss = { showEditDialog = false },
      onCreate = { title, mode, mapName, rules, mobileOnly, selfRegOpen, entryFee, prizePool, perKill, _, _, maxSlots, time, epochMillis, _, _ ->
        onEditMatch(match.id, title, mode, mapName, rules, mobileOnly, selfRegOpen, entryFee, prizePool, perKill, maxSlots, time, epochMillis)
        showEditDialog = false
      },
    )
  }

  if (showCheatReportDialog) {
    CheatReportDialog(
      initialSuspectName = "",
      isBusy = isBusy,
      onDismiss = { showCheatReportDialog = false },
      onSubmit = { sName, sUid, cType, desc ->
        onSubmitCheatReport(match, sName, sUid, cType, desc) {
          showCheatReportDialog = false
        }
      },
    )
  }

  if (showPlayerListDialog) {
    val sortedForDialog = remember(registrations) {
      registrations.sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
    }
    JoinedPlayersListDialog(
      match = match,
      registrations = sortedForDialog,
      onDismiss = { showPlayerListDialog = false },
      onCopyText = { text ->
        clipboard.setText(AnnotatedString(text))
        onCopySuccess("ম্যাচের খেলোয়াড় লিস্ট কপি হয়েছে!")
      },
      onShareText = { text ->
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
          type = "text/plain"
          putExtra(Intent.EXTRA_SUBJECT, "${match.title} — খেলোয়াড়দের তালিকা")
          putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(sendIntent, "খেলোয়াড়দের লিস্ট শেয়ার করুন"))
      },
    )
  }

  val banTarget = banRosterTarget
  if (banTarget != null) {
    AdminBanPlayerDialog(
      playerName = "${banTarget.teamName} (${banTarget.playerNames.firstOrNull() ?: ""})",
      initialReason = "${match.title} ম্যাচে প্যানেল / হ্যাক / এমুলেটর ব্যবহার",
      isBusy = isBusy,
      onDismiss = { banRosterTarget = null },
      onConfirmBan = { reason ->
        onBanUser(banTarget.userId, reason)
        banRosterTarget = null
      },
    )
  }

  if (showCancelDialog) {
    CancelMatchConfirmDialog(
      match = match,
      registrations = registrations,
      isBusy = isBusy,
      onDismiss = { showCancelDialog = false },
      onConfirmCancel = { reason ->
        onCancelMatch(match, reason) {
          showCancelDialog = false
        }
      },
    )
  }
}

@Composable
private fun CancelMatchConfirmDialog(
  match: TournamentMatch,
  registrations: List<MatchRegistration>,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onConfirmCancel: (String?) -> Unit,
) {
  var reasonInput by remember { mutableStateOf("পর্যাপ্ত প্লেয়ার বা রুম সমস্যার কারণে ম্যাচ বাতিল") }
  val paidRegistrations = registrations.filter { it.paidAmount > 0L && !it.refunded }
  val totalRefundAmount = paidRegistrations.sumOf { it.paidAmount }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.Cancel, contentDescription = null, tint = LiveCrimson)
        Text("ম্যাচ বাতিল ও অটো-রিফান্ড", color = LiveCrimson, fontWeight = FontWeight.Bold)
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
          color = ObsidianCardElevated,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("ম্যাচ: ${match.title}", style = MaterialTheme.typography.titleSmall, color = Color.White)
            Text(
              text = "নিবন্ধিত দল: ${registrations.size} টি (${paidRegistrations.size} টি পেইড)",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = if (totalRefundAmount > 0L) {
                "অটো রিফান্ড হবে: মোট ৳$totalRefundAmount (প্রতিটি প্লেয়ারের ওয়ালেটে)"
              } else {
                "এই ম্যাচে কোনো পেইড এন্ট্রি ফি নেই।"
              },
              style = MaterialTheme.typography.bodySmall,
              color = if (totalRefundAmount > 0L) VictoryGreen else BlazeGold,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
        OutlinedTextField(
          value = reasonInput,
          onValueChange = { reasonInput = it },
          label = { Text("বাতিলের কারণ (প্লেয়াররা দেখতে পাবে)") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth().testTag("cancel_match_reason_input"),
        )
        Text(
          text = "নিশ্চিত করলে ম্যাচটি বাতিল হবে এবং সব খেলোয়াড়ের এন্ট্রি ফি অটোমেটিক তাদের ওয়ালেটে ফেরত চলে যাবে।",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirmCancel(reasonInput.trim().takeIf { it.isNotBlank() }) },
        enabled = !isBusy,
        colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson, contentColor = Color.White),
        modifier = Modifier.testTag("confirm_cancel_match_button"),
      ) {
        if (isBusy) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
          Text("হ্যাঁ, বাতিল ও ফেরত দিন", fontWeight = FontWeight.Bold)
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("ফিরে যান") }
    },
  )
}

@Composable
private fun JoinedPlayersListDialog(
  match: TournamentMatch,
  registrations: List<MatchRegistration>,
  onDismiss: () -> Unit,
  onCopyText: (String) -> Unit,
  onShareText: (String) -> Unit,
) {
  var namesOnlyMode by remember { mutableStateOf(false) }

  val formattedList = remember(match, registrations, namesOnlyMode) {
    buildString {
      appendLine("🏆 RTY TOUR BD — ${match.title}")
      appendLine("🎮 ${match.mode} | 🗺️ ${match.mapName} | ⏰ ${match.scheduledTime}")
      appendLine("📋 জয়েন করা তালিকা (${registrations.size}/${match.maxSlots} স্লট):")
      appendLine()
      if (namesOnlyMode) {
        var idx = 1
        registrations.forEach { reg ->
          reg.playerNames.forEach { player ->
            appendLine("${idx.toString().padStart(2, '0')}. $player (${reg.teamName})")
            idx++
          }
        }
      } else {
        registrations.forEachIndexed { index, reg ->
          val slotNo = (index + 1).toString().padStart(2, '0')
          appendLine("$slotNo. ${reg.teamName} — ${reg.playerNames.joinToString(", ")}")
        }
      }
    }.trim()
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = { Text("ম্যাচে জয়েন করা খেলোয়াড় তালিকা", color = BlazeGold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = !namesOnlyMode,
            onClick = { namesOnlyMode = false },
            label = { Text("দল ও খেলোয়াড়") },
          )
          FilterChip(
            selected = namesOnlyMode,
            onClick = { namesOnlyMode = true },
            label = { Text("সব খেলোয়াড়ের নাম") },
          )
        }
        Surface(
          color = ObsidianSurfaceVariant,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, ObsidianOutline),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 140.dp, max = 300.dp),
        ) {
          Column(
            modifier = Modifier
              .padding(12.dp)
              .verticalScroll(rememberScrollState()),
          ) {
            Text(
              text = formattedList,
              style = MaterialTheme.typography.bodySmall,
              color = Color.White,
            )
          }
        }
      }
    },
    confirmButton = {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { onCopyText(formattedList) },
          border = BorderStroke(1.dp, ElectricCyan),
          modifier = Modifier.testTag("copy_joined_list_button"),
        ) {
          Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("কপি", color = ElectricCyan)
        }
        Button(
          onClick = { onShareText(formattedList) },
          colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
          modifier = Modifier.testTag("share_joined_list_button"),
        ) {
          Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("লিস্ট দিন", fontWeight = FontWeight.Bold)
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বন্ধ করুন") }
    },
  )
}

@Composable
private fun TeamRegistrationDialog(
  match: TournamentMatch,
  userProfile: UserProfile?,
  walletBalance: Long,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onGoToWallet: () -> Unit,
  onSubmit: (String, List<String>, String) -> Unit,
) {
  val playerSlots =
    when {
      match.mode.contains("SOLO", ignoreCase = true) || match.mode.contains("1v1", ignoreCase = true) -> 1
      match.mode.contains("DUO", ignoreCase = true) || match.mode.contains("2v2", ignoreCase = true) -> 2
      else -> 4
    }
  val defaultCaptain =
    if (!userProfile?.ffIgn.isNullOrBlank()) {
      if (!userProfile?.ffUid.isNullOrBlank()) "${userProfile?.ffIgn} (${userProfile?.ffUid})"
      else userProfile?.ffIgn ?: ""
    } else ""

  var teamName by remember(playerSlots, userProfile?.ffIgn) {
    mutableStateOf(if (playerSlots == 1) (userProfile?.ffIgn ?: "") else "")
  }
  var contactNumber by remember { mutableStateOf(userProfile?.phone ?: "") }
  val playerInputs = remember(playerSlots) {
    mutableStateListOf(*Array(playerSlots) { idx -> if (idx == 0) defaultCaptain else "" })
  }
  val insufficientFunds = walletBalance < match.entryFee

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = { Text("টুর্নামেন্ট রেজিস্ট্রেশন", color = BlazeGold) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          color = ObsidianCardElevated,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text("এন্ট্রি ফি: ৳${match.entryFee}", style = MaterialTheme.typography.titleSmall, color = BlazeGold)
              Text("আপনার ওয়ালেট: ৳$walletBalance", style = MaterialTheme.typography.bodySmall, color = if (insufficientFunds) LiveCrimson else VictoryGreen)
            }
            if (insufficientFunds) {
              TextButton(onClick = onGoToWallet) {
                Text("টাকা যোগ করুন", color = BlazeAmber)
              }
            }
          }
        }

        OutlinedTextField(
          value = teamName,
          onValueChange = { teamName = it },
          label = { Text("দলের নাম (Team Name)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("reg_team_name_input"),
        )

        for (i in 0 until playerSlots) {
          OutlinedTextField(
            value = playerInputs[i],
            onValueChange = { playerInputs[i] = it },
            label = { Text("খেলোয়াড় ${i + 1} (IGN / UID)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }

        OutlinedTextField(
          value = contactNumber,
          onValueChange = { contactNumber = it },
          label = { Text("যোগাযোগের নম্বর (যেমন: 017XXXXXXXX)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("reg_contact_input"),
        )
      }
    },
    confirmButton = {
      if (insufficientFunds) {
        Button(
          onClick = onGoToWallet,
          colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
        ) {
          Text("ওয়ালেটে টাকা আনুন")
        }
      } else {
        Button(
          onClick = { onSubmit(teamName, playerInputs.toList(), contactNumber) },
          enabled = !isBusy && teamName.trim().length >= 2 && playerInputs.any { it.isNotBlank() } && contactNumber.trim().length >= 10,
          colors = ButtonDefaults.buttonColors(containerColor = VictoryGreen, contentColor = Color(0xFF002110)),
          modifier = Modifier.testTag("confirm_registration_button"),
        ) {
          Text("নিবন্ধন নিশ্চিত করুন")
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
private fun CreateOrEditMatchDialog(
  existingMatch: TournamentMatch?,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onCreate: (String, String, String, String, Boolean, Boolean, Long, Long, Long, Long, Long, Long, String, Long?, String, String) -> Unit,
) {
  var title by remember { mutableStateOf(existingMatch?.title ?: "ফ্রি ফায়ার বারমুডা ক্লাসিক") }
  var mode by remember { mutableStateOf(existingMatch?.mode ?: "SQUAD") }
  var mapName by remember { mutableStateOf(existingMatch?.mapName ?: "Bermuda") }
  var rulesNote by remember { mutableStateOf(existingMatch?.rulesNote ?: "") }
  var mobileOnly by remember { mutableStateOf(existingMatch?.mobileOnly ?: true) }
  var selfRegistrationOpen by remember { mutableStateOf(existingMatch?.selfRegistrationOpen ?: true) }
  var entryFee by remember { mutableStateOf((existingMatch?.entryFee ?: 50L).toString()) }
  var prizePool by remember { mutableStateOf((existingMatch?.prizePool ?: 500L).toString()) }
  var perKill by remember { mutableStateOf((existingMatch?.perKillPrize ?: 10L).toString()) }
  var winPoints by remember { mutableStateOf((existingMatch?.winPoints ?: 12L).toString()) }
  var killPoints by remember { mutableStateOf((existingMatch?.killPoints ?: 1L).toString()) }
  var maxSlots by remember { mutableStateOf((existingMatch?.maxSlots ?: 12L).toString()) }
  var scheduledTime by remember { mutableStateOf(existingMatch?.scheduledTime ?: "৩০ মিনিট পর") }
  var scheduledEpochMillis by remember {
    mutableStateOf(
      existingMatch?.scheduledEpochMillis ?: if (existingMatch == null) System.currentTimeMillis() + 30 * 60_000L else null
    )
  }
  var selectedTimePreset by remember { mutableStateOf(if (existingMatch == null) "৩০ মিনিট পর" else "কাস্টম") }
  var roomId by remember { mutableStateOf("") }
  var roomPass by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = { Text(if (existingMatch == null) "যেকোনো কাস্টম ম্যাচ দিন" else "ম্যাচ এডিট করুন", color = BlazeGold) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("ম্যাচের নাম") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("create_match_title_input"),
        )

        Text("মোড বাছাই বা কাস্টম লিখুন:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(listOf("SOLO", "DUO", "SQUAD", "CLASH_SQUAD", "1v1", "2v2", "4v4", "LONE_WOLF")) { m ->
            FilterChip(
              selected = mode == m,
              onClick = { mode = m },
              label = { Text(m) },
            )
          }
        }
        OutlinedTextField(
          value = mode,
          onValueChange = { mode = it },
          label = { Text("কাস্টম ম্যাচ মোড") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Text("ম্যাপ বাছাই বা কাস্টম লিখুন:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(listOf("Bermuda", "Purgatory", "Kalahari", "Nextera", "Alpine", "Iron Cage")) { map ->
            FilterChip(
              selected = mapName == map,
              onClick = { mapName = map },
              label = { Text(map) },
            )
          }
        }
        OutlinedTextField(
          value = mapName,
          onValueChange = { mapName = it },
          label = { Text("ম্যাপের নাম") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = entryFee,
            onValueChange = { entryFee = it.filter(Char::isDigit) },
            label = { Text("এন্ট্রি ফি (৳)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = prizePool,
            onValueChange = { prizePool = it.filter(Char::isDigit) },
            label = { Text("প্রাইজ পুল (৳)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = perKill,
            onValueChange = { perKill = it.filter(Char::isDigit) },
            label = { Text("প্রতি কিল (৳)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = maxSlots,
            onValueChange = { maxSlots = it.filter(Char::isDigit) },
            label = { Text("মোট স্লট") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
        }

        if (existingMatch == null) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = winPoints,
              onValueChange = { winPoints = it.filter(Char::isDigit) },
              label = { Text("Booyah পয়েন্ট") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = killPoints,
              onValueChange = { killPoints = it.filter(Char::isDigit) },
              label = { Text("কিল পয়েন্ট") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.weight(1f),
            )
          }
        }

        Text("ম্যাচ শুরুর সময় (অটো রিমাইন্ডার অ্যালার্ট):", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val timePresets = listOf(
          "১৫ মিনিট পর" to 15L,
          "৩০ মিনিট পর" to 30L,
          "১ ঘন্টা পর" to 60L,
          "২ ঘন্টা পর" to 120L,
          "কাস্টম" to 0L,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(timePresets) { (label, mins) ->
            FilterChip(
              selected = selectedTimePreset == label,
              onClick = {
                selectedTimePreset = label
                if (mins > 0L) {
                  scheduledTime = label
                  scheduledEpochMillis = System.currentTimeMillis() + mins * 60_000L
                } else {
                  scheduledEpochMillis = null
                }
              },
              label = { Text(label) },
            )
          }
        }

        OutlinedTextField(
          value = scheduledTime,
          onValueChange = {
            scheduledTime = it
            selectedTimePreset = "কাস্টম"
          },
          label = { Text("ম্যাচের সময়") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = rulesNote,
          onValueChange = { rulesNote = it },
          label = { Text("কাস্টম নিয়মাবলি (যেমন: নো গ্রেনেড, অনলি হেডশট)") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )

        Surface(
          color = ObsidianCardElevated,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("সেলফ-রেজিস্ট্রেশন চালু রাখুন", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
              Text("প্লেয়াররা নিজেই রেজিস্ট্রেশন করে ম্যাচে জয়েন করতে পারবে", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
              checked = selfRegistrationOpen,
              onCheckedChange = { selfRegistrationOpen = it },
              colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = ElectricCyan),
            )
          }
        }

        Surface(
          color = ObsidianCardElevated,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Mobile Only (এমুলেটর ও প্যানেল ব্লক)", style = MaterialTheme.typography.labelLarge, color = VictoryGreen)
              Text("চালু থাকলে PC এমুলেটর বা হ্যাক ডিভাইস জয়েন করতে পারবে না", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
              checked = mobileOnly,
              onCheckedChange = { mobileOnly = it },
              colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VictoryGreen),
            )
          }
        }

        if (existingMatch == null) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = roomId,
              onValueChange = { roomId = it },
              label = { Text("Room ID (ঐচ্ছিক)") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = roomPass,
              onValueChange = { roomPass = it },
              label = { Text("Pass (ঐচ্ছিক)") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onCreate(
            title,
            mode,
            mapName,
            rulesNote,
            mobileOnly,
            selfRegistrationOpen,
            entryFee.toLongOrNull() ?: 0L,
            prizePool.toLongOrNull() ?: 0L,
            perKill.toLongOrNull() ?: 0L,
            winPoints.toLongOrNull() ?: 12L,
            (killPoints.toLongOrNull() ?: 1L).coerceAtLeast(1L),
            (maxSlots.toLongOrNull() ?: 12L).coerceIn(2L, 100L),
            scheduledTime,
            scheduledEpochMillis,
            roomId,
            roomPass,
          )
        },
        enabled = !isBusy && title.trim().length >= 2 && mode.trim().length >= 2 && mapName.trim().length >= 2 && scheduledTime.trim().length >= 2,
        colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
        modifier = Modifier.testTag("publish_match_confirm_button"),
      ) {
        Text(if (existingMatch == null) "ম্যাচ প্রকাশ করুন" else "আপডেট সেভ করুন", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
private fun AdminSettingsDialog(
  settings: AppSettings,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSave: (String, String, String, Boolean, Long, String) -> Unit,
) {
  var bkash by remember(settings.bkashNumber) { mutableStateOf(settings.bkashNumber) }
  var nagad by remember(settings.nagadNumber) { mutableStateOf(settings.nagadNumber) }
  var announcement by remember(settings.announcementText) { mutableStateOf(settings.announcementText) }
  var antiCheatLock by remember(settings.antiCheatLockEnabled) { mutableStateOf(settings.antiCheatLockEnabled) }
  var referralBonusInput by remember(settings.referralBonusAmount) { mutableStateOf(settings.referralBonusAmount.toString()) }
  var telegramUrl by remember(settings.telegramChannelUrl) { mutableStateOf(settings.telegramChannelUrl) }

  val parsedReferBonus = referralBonusInput.toLongOrNull()

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = { Text("অ্যাডমিন কন্ট্রোল ও সেটিংস", color = ElectricCyan) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = bkash,
          onValueChange = { bkash = it },
          label = { Text("বিকাশ Personal নম্বর") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = nagad,
          onValueChange = { nagad = it },
          label = { Text("নগদ Personal নম্বর") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = telegramUrl,
          onValueChange = { telegramUrl = it.take(150) },
          label = { Text("টেলিগ্রাম চ্যানেল লিংক (Telegram URL)") },
          placeholder = { Text("https://t.me/rtytourbd") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("admin_telegram_url_input"),
        )
        OutlinedTextField(
          value = referralBonusInput,
          onValueChange = { referralBonusInput = it.filter(Char::isDigit) },
          label = { Text("প্রতি রেফার বোনাস (৳০ - ৳৫০০)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("admin_referral_bonus_input"),
        )
        OutlinedTextField(
          value = announcement,
          onValueChange = { announcement = it },
          label = { Text("অ্যাপ ঘোষণা ব্যানার (Notice)") },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth(),
        )
        Surface(
          color = ObsidianCardElevated,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("গ্লোবাল Anti-Emulator & Anti-Panel লক", style = MaterialTheme.typography.labelLarge, color = VictoryGreen)
              Text("হেড ইমুলেটর বা প্যানেল শনাক্ত হলে ম্যাচের মধ্যে সরাসরি আইডি ব্যান হবে", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
              checked = antiCheatLock,
              onCheckedChange = { antiCheatLock = it },
              colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = VictoryGreen),
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            bkash,
            nagad,
            announcement,
            antiCheatLock,
            parsedReferBonus ?: 20L,
            telegramUrl.trim().ifBlank { "https://t.me/rtytourbd" },
          )
        },
        enabled = !isBusy &&
          bkash.trim().length >= 10 &&
          nagad.trim().length >= 10 &&
          announcement.trim().length >= 2 &&
          parsedReferBonus != null &&
          parsedReferBonus in 0L..500L,
        colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
      ) {
        Text("সেটিংস সেভ করুন", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
private fun PublishRoomDialog(
  initialRoomId: String,
  initialPassword: String,
  onDismiss: () -> Unit,
  onSave: (String, String) -> Unit,
) {
  var roomId by remember { mutableStateOf(initialRoomId) }
  var password by remember { mutableStateOf(initialPassword) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = { Text("কাস্টম রুম তথ্য দিন", color = ElectricCyan) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = roomId,
          onValueChange = { roomId = it },
          label = { Text("Room ID") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = { Text("Room Password") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(roomId, password) },
        enabled = roomId.isNotBlank() && password.isNotBlank(),
      ) {
        Text("সেভ করুন")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
private fun EmptyMatchesCard(
  isAdmin: Boolean,
  onCreateClick: () -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp),
    colors = gamingGlassCardColors(),
    border = gamingAccentBorder(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(Icons.Filled.Map, contentDescription = null, tint = BlazeGold, modifier = Modifier.size(44.dp))
      Text("এই মুহূর্তে কোনো ম্যাচ নেই", style = MaterialTheme.typography.titleMedium, color = Color.White)
      Text(
        text = if (isAdmin) "অ্যাডমিন হিসেবে নিচের বাটনে চাপ দিয়ে যেকোনো সময় নতুন ম্যাচ দিন!" else "খুব শীঘ্রই নতুন ফ্রি ফায়ার ম্যাচ প্রকাশিত হবে।",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (isAdmin) {
        Button(
          onClick = onCreateClick,
          colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
        ) {
          Text("প্রথম ম্যাচ দিন", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
fun BadgeChip(text: String, containerColor: Color, contentColor: Color) {
  Surface(color = containerColor, shape = RoundedCornerShape(8.dp)) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      color = contentColor,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun StatBox(
  label: String,
  value: String,
  valueColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = ObsidianSurfaceVariant.copy(alpha = 0.85f),
    shape = RoundedCornerShape(10.dp),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(value, style = MaterialTheme.typography.titleSmall, color = valueColor, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
fun ErrorStateCard(message: String, modifier: Modifier = Modifier) {
  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onErrorContainer,
      modifier = Modifier.padding(16.dp),
    )
  }
}
