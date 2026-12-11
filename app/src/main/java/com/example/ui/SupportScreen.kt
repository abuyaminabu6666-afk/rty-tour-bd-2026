package com.example.ui

import android.content.Intent
import android.net.Uri
import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CheatReport
import com.example.data.SupportMessage
import com.example.data.SupportTicket
import com.example.data.UserProfile
import com.example.ui.theme.BlazeAmber
import com.example.ui.theme.BlazeGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.VictoryGreen

@Composable
fun SupportScreen(
  viewModel: TournamentViewModel,
  onSignOut: () -> Unit,
) {
  val ticketsState by viewModel.supportTicketsState.collectAsStateWithLifecycle()
  val selectedTicket by viewModel.selectedTicket.collectAsStateWithLifecycle()
  val messagesState by viewModel.selectedTicketMessagesState.collectAsStateWithLifecycle()
  val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
  val cheatReportsState by viewModel.cheatReportsState.collectAsStateWithLifecycle()
  val adminUsersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
  val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
  val isNormalAdmin by viewModel.isNormalAdmin.collectAsStateWithLifecycle()
  val isSuperAdmin by viewModel.isSuperAdmin.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
  val deviceSecurity by viewModel.deviceSecurityState.collectAsStateWithLifecycle()
  val clipboard = LocalClipboardManager.current
  val context = LocalContext.current

  var showNewTicketDialog by remember { mutableStateOf(false) }
  var showPolicyDialog by remember { mutableStateOf(false) }
  var showEditProfileDialog by remember { mutableStateOf(false) }
  var showCheatReportDialog by remember { mutableStateOf(false) }
  var showDeleteAccountDialog by remember { mutableStateOf(false) }
  var showPlayReleaseKitDialog by remember { mutableStateOf(false) }
  var showWithdrawPassDialog by remember { mutableStateOf(false) }
  var banTargetUser by remember { mutableStateOf<UserProfile?>(null) }
  var playerSearchQuery by remember { mutableStateOf("") }
  var playerFilter by remember { mutableStateOf("ALL") }

  val currentTicket =
    selectedTicket?.let { sel ->
      (ticketsState as? UiState.Success)?.data?.firstOrNull { it.id == sel.id } ?: sel
    }

  if (currentTicket != null) {
    BackHandler { viewModel.selectTicket(null) }
    SupportChatThreadScreen(
      ticket = currentTicket,
      messagesState = messagesState,
      currentUserId = viewModel.currentUserId,
      isAdmin = isAdmin,
      isBusy = isBusy,
      onBack = { viewModel.selectTicket(null) },
      onSendMessage = { text -> viewModel.sendSupportMessage(currentTicket, text) },
      onResolve = { viewModel.resolveTicket(currentTicket.id) },
    )
    return
  }

  val profile = (profileState as? UiState.Success)?.data

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      GamingHeroBanner(
        drawableResId = R.drawable.img_ff_battle_backdrop,
        badgeText = "PLAYER PROFILE • 24/7 SUPPORT",
        title = "ইউজার অ্যাকাউন্ট ও লাইভ সাপোর্ট",
        subtitle = "আপনার প্রোফাইল তথ্য পরিচালনা করুন ও অ্যাডমিনকে মেসেজ করুন",
        accentColor = ElectricCyan,
        secondaryColor = BlazeAmber,
      )
    }

    // Account & Policy Card
    item {
      Card(
        colors = gamingGlassCardColors(),
        border = gamingAccentBorder(primaryColor = BlazeAmber, secondaryColor = ElectricCyan),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(profile?.displayName ?: "খেলোয়াড়", style = MaterialTheme.typography.titleMedium, color = Color.White)
              Text(profile?.email ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            when {
              isSuperAdmin -> BadgeChip("SUPER ADMIN", ElectricCyan.copy(alpha = 0.2f), ElectricCyan)
              isNormalAdmin -> BadgeChip("NORMAL ADMIN", BlazeAmber.copy(alpha = 0.2f), BlazeGold)
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            StatBox("FF IGN", profile?.ffIgn ?: "-", BlazeGold, Modifier.weight(1f))
            StatBox("FF UID", profile?.ffUid ?: "-", ElectricCyan, Modifier.weight(1f))
            StatBox("মোবাইল", profile?.phone ?: "-", VictoryGreen, Modifier.weight(1f))
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = { showEditProfileDialog = true },
              modifier = Modifier.weight(1f).testTag("edit_account_profile_button"),
              border = BorderStroke(1.dp, BlazeAmber.copy(alpha = 0.7f)),
            ) {
              Text("প্রোফাইল এডিট", color = BlazeGold, maxLines = 1)
            }
            OutlinedButton(
              onClick = { showPolicyDialog = true },
              modifier = Modifier.weight(1f).testTag("privacy_policy_button"),
              border = BorderStroke(1.dp, ObsidianOutline),
            ) {
              Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("প্রাইভেসি ও নীতি", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = onSignOut,
              modifier = Modifier.weight(1f).testTag("sign_out_button"),
              border = BorderStroke(1.dp, BlazeAmber.copy(alpha = 0.55f)),
            ) {
              Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "লগআউট", tint = BlazeGold, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("লগআউট", color = BlazeGold)
            }
            if (!isSuperAdmin && profile?.banned != true) {
              OutlinedButton(
                onClick = { showDeleteAccountDialog = true },
                modifier = Modifier.weight(1f).testTag("delete_account_button"),
                border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.7f)),
              ) {
                Icon(Icons.Filled.DeleteForever, contentDescription = "অ্যাকাউন্ট ডিলিট", tint = LiveCrimson, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("অ্যাকাউন্ট ডিলিট", color = LiveCrimson, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }

          val hasWithdrawPass = !profile?.withdrawPassHash.isNullOrBlank()
          OutlinedButton(
            onClick = { showWithdrawPassDialog = true },
            modifier = Modifier.fillMaxWidth().testTag("account_withdraw_password_button"),
            border = BorderStroke(1.dp, if (hasWithdrawPass) ElectricCyan.copy(alpha = 0.6f) else BlazeAmber.copy(alpha = 0.8f)),
          ) {
            Icon(
              Icons.Filled.Key,
              contentDescription = null,
              tint = if (hasWithdrawPass) ElectricCyan else BlazeGold,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (hasWithdrawPass) "উইথড্র পাসওয়ার্ড পরিবর্তন করুন" else "নতুন উইথড্র পাসওয়ার্ড সেট করুন",
              color = if (hasWithdrawPass) ElectricCyan else BlazeGold,
            )
          }
        }
      }
    }

    // Device Security & Anti-Cheat Shield Card
    item {
      val shieldClean = deviceSecurity.isCleanMobile
      val shieldColor = if (shieldClean) VictoryGreen else LiveCrimson
      Card(
        colors = gamingGlassCardColors(),
        border = BorderStroke(1.dp, shieldColor.copy(alpha = 0.6f)),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(
                imageVector = if (shieldClean) Icons.Filled.Security else Icons.Filled.GppBad,
                contentDescription = "RTY Anti-Cheat Shield",
                tint = shieldColor,
              )
              Text("RTY Anti-Cheat & Device Shield", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
            }
            BadgeChip(
              text = deviceSecurity.securityStatus,
              containerColor = shieldColor.copy(alpha = 0.18f),
              contentColor = shieldColor,
            )
          }
          Text(
            text = "${deviceSecurity.deviceLabel} • ABI: ${deviceSecurity.primaryAbi} • ID: ${deviceSecurity.deviceHash}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (deviceSecurity.riskReasons.isNotEmpty()) {
            deviceSecurity.riskReasons.forEach { reason ->
              Text("• $reason", style = MaterialTheme.typography.bodySmall, color = LiveCrimson)
            }
          } else {
            Text(
              text = "ডিভাইস সম্পূর্ণ নিরাপদ — কোনো PC এমুলেটর, প্যানেল হুক, রুট বা ভার্চুয়াল স্পেস পাওয়া যায়নি।",
              style = MaterialTheme.typography.bodySmall,
              color = VictoryGreen,
            )
          }
          OutlinedButton(
            onClick = { showCheatReportDialog = true },
            modifier = Modifier.fillMaxWidth().testTag("open_cheat_report_button"),
            border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.7f)),
          ) {
            Icon(Icons.Filled.Flag, contentDescription = null, tint = LiveCrimson, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("হ্যাকার / প্যানেল / এমুলেটর রিপোর্ট করুন", color = LiveCrimson)
          }
        }
      }
    }

    // Admin Anti-Cheat Reports & Players Control
    if (isAdmin) {
      val reports = (cheatReportsState as? UiState.Success)?.data ?: emptyList()
      val actionReports = reports.filter { it.status == "PENDING" || it.status == "BANNED" }.take(20)
      if (actionReports.isNotEmpty()) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCardElevated.copy(alpha = 0.92f)),
            border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.7f)),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text("অ্যান্টি-চিট রিপোর্ট ও অটো-ব্যান (${actionReports.size}টি)", style = MaterialTheme.typography.titleMedium, color = LiveCrimson)
              actionReports.forEach { report ->
                AdminCheatReportCard(
                  report = report,
                  isBusy = isBusy,
                  onBan = { viewModel.moderateCheatReport(report, "BANNED", "হেড-ইমুলেটর/প্যানেল প্রমাণিত") },
                  onWarn = { viewModel.moderateCheatReport(report, "WARNED", "সতর্কতামূলক স্ট্রাইক") },
                  onDismiss = { viewModel.moderateCheatReport(report, "DISMISSED", "পর্যাপ্ত প্রমাণ নেই") },
                  onReportToGarena = {
                    val evidence = buildString {
                      appendLine("Free Fire Anti-Cheat Report (RTY TOUR BD)")
                      appendLine("Suspect IGN: ${report.suspectName}")
                      appendLine("Suspect FF UID: ${report.suspectUid}")
                      appendLine("Cheat Type: ${report.cheatType}")
                      if (!report.matchTitle.isNullOrBlank()) appendLine("Match: ${report.matchTitle}")
                      appendLine("Details: ${report.description}")
                    }.trim()
                    clipboard.setText(AnnotatedString(evidence))
                    viewModel.showMessage("UID ও প্রমাণ কপি হয়েছে — Garena FF Support খুলছে...")
                    runCatching {
                      context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://ffsupport.garena.com/")))
                    }
                  },
                )
              }
            }
          }
        }
      }

      if (isAdmin) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCardElevated.copy(alpha = 0.92f)),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.RocketLaunch, contentDescription = null, tint = ElectricCyan)
                Text("অ্যাপ APK ও গুগল প্লে স্টোর রিলিজ কিট", style = MaterialTheme.typography.titleSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
              }
              Text(
                text = "ব্যবহারকারীদের APK দিন এবং Play Store-এ AAB পাবলিশ করার জন্য লিস্টিং, প্রাইভেসি পলিসি ও ডাটা সেফটি তথ্য কপি করুন।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Button(
                onClick = { showPlayReleaseKitDialog = true },
                modifier = Modifier.fillMaxWidth().testTag("open_play_release_kit_button"),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001F29)),
              ) {
                Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("প্লে স্টোর ও APK গাইড খুলুন", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      val allUsers = ((adminUsersState as? UiState.Success)?.data ?: emptyList())
        .filter { it.userId != viewModel.currentUserId }
      val flaggedCount = allUsers.count { !it.banned && (it.securityStatus != "CLEAN" || it.cheatStrikes > 0) }
      val bannedCount = allUsers.count { it.banned }
      val query = playerSearchQuery.trim()
      val filteredUsers = allUsers.filter { user ->
        val matchesFilter =
          when (playerFilter) {
            "FLAGGED" -> user.securityStatus != "CLEAN" || user.cheatStrikes > 0
            "BANNED" -> user.banned
            else -> true
          }
        val matchesQuery =
          query.isBlank() ||
            user.displayName.contains(query, ignoreCase = true) ||
            (user.ffIgn ?: "").contains(query, ignoreCase = true) ||
            (user.ffUid ?: "").contains(query, ignoreCase = true) ||
            user.email.contains(query, ignoreCase = true) ||
            (user.deviceHash ?: "").contains(query, ignoreCase = true)
        matchesFilter && matchesQuery
      }

      item {
        Card(
          colors = gamingGlassCardColors(),
          border = BorderStroke(1.dp, BlazeAmber.copy(alpha = 0.55f)),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "খেলোয়াড় নিরাপত্তা, ব্যান ও ডিভাইস লক কন্ট্রোল (Super Admin)",
              style = MaterialTheme.typography.titleSmall,
              color = BlazeGold,
            )
            Text(
              text = "হেড ইমুলেটর বা প্যানেল ব্যবহারকারী খেলোয়াড়কে ব্যান/আনব্যান করুন অথবা ১-ডিভাইস লক রিসেট (আনবাইন্ড) করুন।",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
              value = playerSearchQuery,
              onValueChange = { playerSearchQuery = it },
              label = { Text("নাম, FF IGN, FF UID বা ইমেইল খুঁজুন") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("admin_player_search_input"),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              val filterItems = listOf(
                "ALL" to "সবাই (${allUsers.size})",
                "FLAGGED" to "সন্দেহজনক ($flaggedCount)",
                "BANNED" to "ব্যানকৃত ($bannedCount)",
              )
              items(filterItems) { (key, label) ->
                FilterChip(
                  selected = playerFilter == key,
                  onClick = { playerFilter = key },
                  label = { Text(label) },
                )
              }
            }
            if (filteredUsers.isEmpty()) {
              Text(
                text = "এই ফিল্টারে কোনো খেলোয়াড় পাওয়া যায়নি।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              filteredUsers.take(25).forEach { player ->
                AdminPlayerSecurityRow(
                  player = player,
                  canManageDeviceLock = isSuperAdmin,
                  isBusy = isBusy,
                  onToggleBan = {
                    if (player.banned) {
                      viewModel.toggleUserBan(targetUserId = player.userId, ban = false, reason = null)
                    } else {
                      banTargetUser = player
                    }
                  },
                  onUnbindDevice = {
                    val hash = player.deviceHash
                    if (!hash.isNullOrBlank()) {
                      viewModel.unbindDeviceLock(hash, player.displayName)
                    }
                  },
                )
              }
            }
          }
        }
      }
    }

    // Create Support Ticket CTA
    item {
      Button(
        onClick = { showNewTicketDialog = true },
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("new_support_ticket_button"),
        colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
      ) {
        Icon(Icons.Filled.AddComment, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("অ্যাডমিনকে নতুন সাপোর্ট মেসেজ দিন", fontWeight = FontWeight.Bold)
      }
    }

    item {
      GamingHudSectionHeader(
        title = if (isAdmin) "সকল সাপোর্ট টিকিট (Admin)" else "আপনার সাপোর্ট চ্যাটসমূহ",
        accentColor = ElectricCyan,
      )
    }

    when (val state = ticketsState) {
      is UiState.Loading -> {
        item {
          Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = BlazeAmber)
          }
        }
      }
      is UiState.Error -> {
        item { ErrorStateCard(state.message) }
      }
      is UiState.Success -> {
        if (state.data.isEmpty()) {
          item {
            Card(
              colors = gamingGlassCardColors(),
              border = gamingAccentBorder(primaryColor = ElectricCyan, secondaryColor = BlazeAmber),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Filled.SupportAgent, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(44.dp))
                Text("কোনো সাপোর্ট টিকিট নেই", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(
                  text = "ডিপোজিট, রুম আইডি বা ম্যাচ সংক্রান্ত যেকোনো সমস্যায় উপরে ক্লিক করে মেসেজ পাঠান।",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          items(state.data, key = { it.id }) { ticket ->
            SupportTicketCard(
              ticket = ticket,
              showUserName = isAdmin,
              onClick = { viewModel.selectTicket(ticket) },
            )
          }
        }
      }
    }
  }

  if (showNewTicketDialog) {
    NewSupportTicketDialog(
      isBusy = isBusy,
      onDismiss = { showNewTicketDialog = false },
      onSubmit = { subject, msg ->
        viewModel.createSupportTicket(subject, msg) {
          showNewTicketDialog = false
        }
      },
    )
  }

  if (showCheatReportDialog) {
    CheatReportDialog(
      initialSuspectName = "",
      isBusy = isBusy,
      onDismiss = { showCheatReportDialog = false },
      onSubmit = { suspectName, suspectUid, cheatType, desc ->
        viewModel.submitCheatReport(
          matchId = null,
          matchTitle = null,
          suspectUserId = null,
          suspectName = suspectName,
          suspectUid = suspectUid,
          cheatType = cheatType,
          description = desc,
        ) {
          showCheatReportDialog = false
        }
      },
    )
  }

  if (showPolicyDialog) {
    AlertDialog(
      onDismissRequest = { showPolicyDialog = false },
      containerColor = ObsidianSurface,
      title = { Text("RTY TOUR BD নীতিমালা, প্রাইভেসি ও ডাটা সেফটি", color = BlazeGold) },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text("১. ফেয়ার-প্লে ও অ্যান্টি-চিট: কোনো হ্যাক, প্যানেল, স্ক্রিপ্ট, টিম-আপ বা PC এমুলেটর অনুমোদিত নয়। প্রমাণিত হলে অ্যাকাউন্ট স্থায়ীভাবে ব্যান করা হবে।", style = MaterialTheme.typography.bodySmall)
          Text("২. সংগৃহীত তথ্য (Data Safety): লগইনের জন্য Google নাম/ইমেইল, টুর্নামেন্টের জন্য Free Fire IGN/UID ও মোবাইল নম্বর, ডিপোজিট যাচাইয়ের জন্য TrxID এবং এমুলেটর/চিট প্রতিরোধের জন্য ডিভাইস সিকিউরিটি স্ট্যাটাস সংরক্ষিত হয়।", style = MaterialTheme.typography.bodySmall)
          Text("৩. তথ্যের গোপনীয়তা: খেলোয়াড়দের ব্যক্তিগত মোবাইল নম্বর ও রুম পাসওয়ার্ড এনক্রিপ্টেড ফায়ারবেস ডাটাবেসে সুরক্ষিত থাকে এবং কখনোই তৃতীয় পক্ষের কাছে বিক্রি বা শেয়ার করা হয় না।", style = MaterialTheme.typography.bodySmall)
          Text("৪. অ্যাকাউন্ট ডিলিট অধিকার: Google Play-এর নিয়ম অনুযায়ী যেকোনো সাধারণ ব্যবহারকারী প্রোফাইল থেকে যেকোনো সময় নিজের অ্যাকাউন্ট ও ডেটা স্থায়ীভাবে মুছে ফেলতে পারবেন।", style = MaterialTheme.typography.bodySmall)
        }
      },
      confirmButton = {
        TextButton(onClick = { showPolicyDialog = false }) { Text("বুঝেছি") }
      },
    )
  }

  if (showDeleteAccountDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteAccountDialog = false },
      containerColor = ObsidianSurface,
      title = { Text("অ্যাকাউন্ট স্থায়ীভাবে ডিলিট করবেন?", color = LiveCrimson) },
      text = {
        Text(
          text = "ডিলিট করলে আপনার প্রোফাইল তথ্য, ওয়ালেট ব্যালেন্স এবং গেম আইডি স্থায়ীভাবে মুছে যাবে। আপনি চাইলে পরে আবার নতুন করে অ্যাকাউন্ট খুলতে পারবেন।",
          style = MaterialTheme.typography.bodySmall,
          color = Color.White,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deleteMyAccount {
              showDeleteAccountDialog = false
              onSignOut()
            }
          },
          enabled = !isBusy,
          colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson, contentColor = Color.White),
          modifier = Modifier.testTag("confirm_delete_account_button"),
        ) {
          Text("হ্যাঁ, অ্যাকাউন্ট মুছুন", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteAccountDialog = false }) { Text("না, থাকুক") }
      },
    )
  }

  if (showPlayReleaseKitDialog) {
    PlayReleaseKitDialog(
      onDismiss = { showPlayReleaseKitDialog = false },
      onCopy = { label, text ->
        clipboard.setText(AnnotatedString(text))
        viewModel.showMessage("$label কপি হয়েছে!")
      },
    )
  }

  if (showWithdrawPassDialog) {
    WithdrawPasswordDialog(
      hasExistingPassword = !profile?.withdrawPassHash.isNullOrBlank(),
      isBusy = isBusy,
      onDismiss = { showWithdrawPassDialog = false },
      onSave = { currentPass, newPass ->
        viewModel.saveWithdrawPassword(currentPass, newPass) {
          showWithdrawPassDialog = false
        }
      },
    )
  }

  if (showEditProfileDialog && profile != null) {
    var editName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var editEmail by remember(profile.email) { mutableStateOf(profile.email) }
    var editIgn by remember(profile.ffIgn) { mutableStateOf(profile.ffIgn ?: "") }
    var editUid by remember(profile.ffUid) { mutableStateOf(profile.ffUid ?: "") }
    var editPhone by remember(profile.phone) { mutableStateOf(profile.phone ?: "") }

    AlertDialog(
      onDismissRequest = { showEditProfileDialog = false },
      containerColor = ObsidianSurface,
      title = { Text("অ্যাকাউন্ট প্রোফাইল এডিট", color = BlazeGold) },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedTextField(
            value = editName,
            onValueChange = { editName = it },
            label = { Text("আপনার নাম") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = editEmail,
            onValueChange = { editEmail = it },
            label = { Text("ইমেইল ঠিকানা (Email)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("edit_profile_email_input"),
          )
          OutlinedTextField(
            value = editPhone,
            onValueChange = { editPhone = it },
            label = { Text("মোবাইল নম্বর") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("edit_profile_phone_input"),
          )
          OutlinedTextField(
            value = editIgn,
            onValueChange = { editIgn = it },
            label = { Text("ফ্রি ফায়ার IGN") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = editUid,
            onValueChange = { editUid = it.filter(Char::isDigit) },
            label = { Text("ফ্রি ফায়ার UID") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        val cleanEmail = editEmail.trim()
        val cleanPhone = editPhone.trim()
        Button(
          onClick = {
            viewModel.saveAccountProfile(editName, editEmail, editIgn, editUid, editPhone) {
              showEditProfileDialog = false
            }
          },
          enabled = !isBusy &&
            editName.trim().length >= 2 &&
            cleanEmail.length in 5..150 &&
            Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() &&
            editIgn.trim().length >= 2 &&
            editUid.trim().length >= 4 &&
            cleanPhone.count(Char::isDigit) in 10..15 &&
            cleanPhone.length in 10..20,
          colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
        ) {
          Text("সেভ করুন", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showEditProfileDialog = false }) { Text("বাতিল") }
      },
    )
  }

  val targetPlayer = banTargetUser
  if (targetPlayer != null) {
    val defaultReason =
      if (targetPlayer.securityStatus != "CLEAN") {
        "সন্দেহজনক ডিভাইস/প্যানেল/এমুলেটর (${targetPlayer.securityStatus})"
      } else {
        "প্যানেল / হ্যাক / এমুলেটর ব্যবহার"
      }
    AdminBanPlayerDialog(
      playerName = "${targetPlayer.displayName} (${targetPlayer.ffIgn ?: targetPlayer.email})",
      initialReason = defaultReason,
      isBusy = isBusy,
      onDismiss = { banTargetUser = null },
      onConfirmBan = { reason ->
        viewModel.toggleUserBan(targetUserId = targetPlayer.userId, ban = true, reason = reason)
        banTargetUser = null
      },
    )
  }
}

@Composable
private fun SupportTicketCard(
  ticket: SupportTicket,
  showUserName: Boolean,
  onClick: () -> Unit,
) {
  val statusColor =
    when (ticket.status) {
      "REPLIED" -> ElectricCyan
      "RESOLVED" -> VictoryGreen
      else -> BlazeGold
    }
  val statusLabel =
    when (ticket.status) {
      "REPLIED" -> "উত্তর এসেছে"
      "RESOLVED" -> "সমাধান হয়েছে"
      else -> "খোলা আছে"
    }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick),
    colors = gamingGlassCardColors(),
    border = BorderStroke(1.dp, if (ticket.unreadByAdmin && showUserName) BlazeAmber else ObsidianOutline),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = if (showUserName) "${ticket.userName}: ${ticket.subject}" else ticket.subject,
          style = MaterialTheme.typography.titleSmall,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        BadgeChip(statusLabel, statusColor.copy(alpha = 0.16f), statusColor)
      }
      Text(
        text = ticket.lastMessage,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun SupportChatThreadScreen(
  ticket: SupportTicket,
  messagesState: UiState<List<SupportMessage>>,
  currentUserId: String,
  isAdmin: Boolean,
  isBusy: Boolean,
  onBack: () -> Unit,
  onSendMessage: (String) -> Unit,
  onResolve: () -> Unit,
) {
  var messageInput by remember { mutableStateOf("") }

  Column(modifier = Modifier.fillMaxSize()) {
    Surface(color = ObsidianSurface, tonalElevation = 4.dp) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "পেছনে যান")
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(ticket.subject, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
          Text(ticket.userName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (isAdmin && ticket.status != "RESOLVED") {
          TextButton(onClick = onResolve) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = VictoryGreen, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("সমাধান", color = VictoryGreen)
          }
        }
      }
    }

    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      when (messagesState) {
        is UiState.Loading -> {
          CircularProgressIndicator(color = BlazeAmber, modifier = Modifier.align(Alignment.Center))
        }
        is UiState.Error -> {
          ErrorStateCard(messagesState.message, modifier = Modifier.padding(16.dp))
        }
        is UiState.Success -> {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(messagesState.data, key = { it.id }) { msg ->
              val isMe = msg.senderId == currentUserId
              val isAdminBubble = msg.senderRole == "ADMIN"
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start,
              ) {
                Surface(
                  color =
                    when {
                      isMe -> BlazeAmber
                      isAdminBubble -> ObsidianCardElevated
                      else -> ObsidianSurfaceVariant
                    },
                  shape = RoundedCornerShape(16.dp),
                  border = if (isAdminBubble && !isMe) BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)) else null,
                  modifier = Modifier.widthIn(max = 290.dp),
                ) {
                  Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                      text = msg.senderName,
                      style = MaterialTheme.typography.labelSmall,
                      color = if (isMe) Color(0xFF2B1400) else ElectricCyan,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = msg.text,
                      style = MaterialTheme.typography.bodyMedium,
                      color = if (isMe) Color(0xFF1A0A00) else Color.White,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    if (ticket.status != "RESOLVED" || isAdmin) {
      Surface(color = ObsidianSurface, border = BorderStroke(1.dp, ObsidianOutline)) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = messageInput,
            onValueChange = { messageInput = it },
            placeholder = { Text("মেসেজ লিখুন...") },
            modifier = Modifier.weight(1f),
            maxLines = 3,
          )
          IconButton(
            onClick = {
              val txt = messageInput.trim()
              if (txt.isNotEmpty()) {
                onSendMessage(txt)
                messageInput = ""
              }
            },
            enabled = !isBusy && messageInput.isNotBlank(),
            modifier = Modifier
              .size(48.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(BlazeAmber),
          ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "পাঠান", tint = Color(0xFF1A0A00))
          }
        }
      }
    }
  }
}

@Composable
private fun NewSupportTicketDialog(
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSubmit: (String, String) -> Unit,
) {
  val topics = listOf("বিকাশ/নগদ ডিপোজিট", "রুম আইডি ও পাসওয়ার্ড", "দলের নিবন্ধন সমস্যা", "পয়েন্ট টেবিল", "অন্যান্য")
  var subject by remember { mutableStateOf(topics.first()) }
  var message by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = { Text("লাইভ সাপোর্ট মেসেজ", color = BlazeGold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("সমস্যার ধরন বেছে নিন:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(topics) { topic ->
            FilterChip(
              selected = subject == topic,
              onClick = { subject = topic },
              label = { Text(topic) },
            )
          }
        }
        OutlinedTextField(
          value = subject,
          onValueChange = { subject = it },
          label = { Text("বিষয়") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = message,
          onValueChange = { message = it },
          label = { Text("বিস্তারিত লিখুন") },
          minLines = 3,
          maxLines = 5,
          modifier = Modifier.fillMaxWidth().testTag("support_message_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSubmit(subject, message) },
        enabled = !isBusy && subject.trim().length >= 2 && message.trim().isNotEmpty(),
        colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
        modifier = Modifier.testTag("submit_support_ticket_button"),
      ) {
        Text("পাঠান", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
private fun AdminCheatReportCard(
  report: CheatReport,
  isBusy: Boolean,
  onBan: () -> Unit,
  onWarn: () -> Unit,
  onDismiss: () -> Unit,
  onReportToGarena: () -> Unit,
) {
  Surface(
    color = ObsidianSurface,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, if (report.status == "BANNED") LiveCrimson else ObsidianOutline),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(report.suspectName, style = MaterialTheme.typography.titleSmall, color = Color.White, modifier = Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          BadgeChip(report.cheatType, LiveCrimson.copy(alpha = 0.2f), LiveCrimson)
          if (report.status == "BANNED") {
            BadgeChip("AUTO BANNED", VictoryGreen.copy(alpha = 0.2f), VictoryGreen)
          }
        }
      }
      Text("UID: ${report.suspectUid} | রিপোর্টার: ${report.reporterName}", style = MaterialTheme.typography.labelSmall, color = BlazeGold)
      if (!report.matchTitle.isNullOrBlank()) {
        Text("ম্যাচ: ${report.matchTitle}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
      }
      Text(report.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      if (report.status == "PENDING") {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(onClick = onDismiss, enabled = !isBusy, modifier = Modifier.weight(1f)) {
            Text("বাতিল", maxLines = 1)
          }
          OutlinedButton(
            onClick = onWarn,
            enabled = !isBusy,
            modifier = Modifier.weight(1f),
            border = BorderStroke(1.dp, BlazeAmber),
          ) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = BlazeGold, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text("স্ট্রাইক", color = BlazeGold, maxLines = 1)
          }
          Button(
            onClick = onBan,
            enabled = !isBusy,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson, contentColor = Color.White),
          ) {
            Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text("ব্যান", fontWeight = FontWeight.Bold, maxLines = 1)
          }
        }
      }
      OutlinedButton(
        onClick = onReportToGarena,
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth().testTag("garena_report_${report.id}"),
      ) {
        Icon(Icons.Filled.Public, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Garena FF Support-এ রিপোর্ট করুন (UID কপি + ওপেন)", color = ElectricCyan, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
      }
    }
  }
}

@Composable
private fun AdminPlayerSecurityRow(
  player: UserProfile,
  canManageDeviceLock: Boolean,
  isBusy: Boolean,
  onToggleBan: () -> Unit,
  onUnbindDevice: () -> Unit,
) {
  Surface(
    color = ObsidianSurfaceVariant.copy(alpha = 0.8f),
    shape = RoundedCornerShape(10.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${player.displayName} • ${player.ffIgn ?: "-"}",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "UID: ${player.ffUid ?: "-"} • ${player.email}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "স্ট্যাটাস: ${player.securityStatus} • স্ট্রাইক: ${player.cheatStrikes} • ID: ${player.deviceHash ?: "-"}",
            style = MaterialTheme.typography.labelSmall,
            color = if (player.banned || player.securityStatus != "CLEAN") LiveCrimson else BlazeGold,
          )
          if (player.banned && !player.banReason.isNullOrBlank()) {
            Text(
              text = "ব্যান কারণ: ${player.banReason}",
              style = MaterialTheme.typography.labelSmall,
              color = LiveCrimson,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        if (canManageDeviceLock && !player.deviceHash.isNullOrBlank()) {
          OutlinedButton(
            onClick = onUnbindDevice,
            enabled = !isBusy,
            modifier = Modifier.weight(1f).testTag("support_unbind_device_${player.userId}"),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
          ) {
            Icon(
              imageVector = Icons.Filled.PhonelinkLock,
              contentDescription = null,
              tint = ElectricCyan,
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "ডিভাইস আনবাইন্ড",
              color = ElectricCyan,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        OutlinedButton(
          onClick = onToggleBan,
          enabled = !isBusy,
          modifier = Modifier.weight(1f),
          border = BorderStroke(1.dp, if (player.banned) VictoryGreen.copy(alpha = 0.7f) else LiveCrimson.copy(alpha = 0.7f)),
        ) {
          Icon(
            imageVector = Icons.Filled.Block,
            contentDescription = null,
            tint = if (player.banned) VictoryGreen else LiveCrimson,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (player.banned) "আনব্যান করুন" else "ব্যান করুন",
            color = if (player.banned) VictoryGreen else LiveCrimson,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun PlayReleaseKitDialog(
  onDismiss: () -> Unit,
  onCopy: (String, String) -> Unit,
) {
  var tab by remember { mutableStateOf("EXPORT") }

  val shortDesc = "Free Fire tournaments, live scoreboard, points table, anti-cheat & support."
  val fullDesc = """
    RTY TOUR BD is a community-hosted Free Fire esports tournament platform built for fair play and smooth match management.

    Key Features:
    - Custom Matches: Join Solo, Duo, Squad, or Clash Squad tournaments across Bermuda, Purgatory, Kalahari, and NeXTerra.
    - Live Joined Roster & Auto Slot List: View registered squads and copy or share full player lists in one tap.
    - Live Scoreboard & Auto Points Table: Track match kills, Booyah rankings, and seasonal standings in real time.
    - RTY Anti-Cheat Shield: Detects PC emulators, root tampering, and cheat hooks to protect mobile-only lobbies.
    - In-App Wallet & 24/7 Live Support: Submit bKash/Nagad deposit verification and chat directly with tournament organizers.
  """.trimIndent()

  val privacyPolicyText = """
    Privacy Policy for RTY TOUR BD

    1. Information We Collect:
    - Account Info: Google display name and verified email address for authentication.
    - Gaming & Contact Info: Free Fire IGN, Free Fire UID, and mobile number for match slot verification.
    - Payment Verification Records: bKash/Nagad sender numbers and Transaction IDs (TrxID) submitted voluntarily for tournament entry wallet credits.
    - Device Integrity Signals: Non-personal device hardware/ABI checks and a truncated SHA-256 device hash strictly to block PC emulators and cheat tools.

    2. How We Use & Protect Data:
    - All data is stored securely in Google Firebase Firestore with strict owner-only access rules.
    - Contact numbers and room credentials are isolated and never sold or shared with third-party advertisers.

    3. Account Deletion:
    - Users may permanently delete their RTY TOUR BD profile directly inside the app under the Account & Support tab at any time.
  """.trimIndent()

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = { Text("APK ও Google Play Store রিলিজ কিট", color = ElectricCyan) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = tab == "EXPORT",
            onClick = { tab = "EXPORT" },
            label = { Text("APK / AAB ধাপ") },
          )
          FilterChip(
            selected = tab == "LISTING",
            onClick = { tab = "LISTING" },
            label = { Text("প্লে স্টোর টেক্সট") },
          )
        }

        if (tab == "EXPORT") {
          Surface(color = ObsidianSurfaceVariant, shape = RoundedCornerShape(12.dp)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("১. APK ডাউনলোড ও Google Drive শেয়ার (Google Search):", style = MaterialTheme.typography.titleSmall, color = BlazeGold)
              Text(
                text = "• AI Studio-এর উপরের ডানদিকে Settings (⚙️) মেনু থেকে 'Generate APK' নির্বাচন করে .apk ফাইল আপনার ফোন/পিসিতে ডাউনলোড করুন।\n• drive.google.com-এ আপনার Google Drive-এ APK ফাইলটি Upload করুন -> Share -> 'Anyone with the link' চালু করে ডাউনলোড লিংক কপি করুন।\n• Google Search-এ খেলোয়াড়রা সহজে খুঁজে পেতে একটি ফ্রি Google Sites বা ব্লগ পেজে ('RTY TOUR BD APK Download') এই Google Drive লিংকটি পাবলিশ করুন।",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
              )
              Text("২. Play Store-এর জন্য AAB ডাউনলোড:", style = MaterialTheme.typography.titleSmall, color = BlazeGold)
              Text(
                text = "একই Settings (⚙️) মেনু থেকে 'Generate AAB' নির্বাচন করে .aab (Android App Bundle) ডাউনলোড করুন। এতে R8 নিরাপত্তা ও ProGuard আগে থেকেই চালু করা আছে।",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
              )
              Text("৩. Google Play Console-এ পাবলিশ:", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
              Text(
                text = "• play.google.com/console এ Create App -> App Name: RTY TOUR BD\n• Privacy Policy URL-এ নিচের কপি করা টেক্সট Google Sites বা GitHub Pages-এ হোস্ট করে লিংক দিন\n• Data Safety: Name, Email, Phone, User IDs (Account/Security) টিক দিন\n• Closed Testing / Production রিলিজে .aab ফাইল আপলোড করে Submit দিন।",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
              )
            }
          }
        } else {
          CopyKitBlock("App Title", "RTY TOUR BD", onCopy)
          CopyKitBlock("Short Description", shortDesc, onCopy)
          CopyKitBlock("Full Description", fullDesc, onCopy)
          CopyKitBlock("Privacy Policy (হোস্ট করার জন্য)", privacyPolicyText, onCopy)
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("বন্ধ করুন") }
    },
  )
}

@Composable
private fun CopyKitBlock(
  title: String,
  content: String,
  onCopy: (String, String) -> Unit,
) {
  Surface(
    color = ObsidianSurfaceVariant,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, ObsidianOutline),
  ) {
    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = BlazeGold)
        TextButton(onClick = { onCopy(title, content) }) {
          Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("কপি", color = ElectricCyan)
        }
      }
      Text(content, style = MaterialTheme.typography.bodySmall, color = Color.White)
    }
  }
}

@Composable
fun AdminBanPlayerDialog(
  playerName: String,
  initialReason: String,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onConfirmBan: (String) -> Unit,
) {
  val presets = listOf(
    "PC এমুলেটর ব্যবহার",
    "প্যানেল / অটো-হেডশট",
    "হ্যাক / চিট / ফাইল মডিফাই",
    "টিম-আপ / ম্যাচ অনিয়ম",
  )
  var reason by remember(initialReason) { mutableStateOf(initialReason) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = { Text("অ্যাকাউন্ট ব্যান নিশ্চিত করুন", color = LiveCrimson) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("খেলোয়াড়: $playerName", style = MaterialTheme.typography.titleSmall, color = Color.White)
        Text(
          text = "ব্যান করলে এই খেলোয়াড় আর কোনো ম্যাচে জয়েন করতে, রুম আইডি দেখতে বা ডিপোজিট করতে পারবে না।",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(presets) { preset ->
            FilterChip(
              selected = reason == preset,
              onClick = { reason = preset },
              label = { Text(preset) },
            )
          }
        }
        OutlinedTextField(
          value = reason,
          onValueChange = { reason = it },
          label = { Text("ব্যান করার কারণ") },
          minLines = 2,
          maxLines = 3,
          modifier = Modifier.fillMaxWidth().testTag("ban_reason_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirmBan(reason.trim().ifBlank { "অ্যান্টি-চিট নিয়ম ভঙ্গ" }) },
        enabled = !isBusy,
        colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson, contentColor = Color.White),
        modifier = Modifier.testTag("confirm_ban_button"),
      ) {
        Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("ব্যান করুন", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
fun CheatReportDialog(
  initialSuspectName: String,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSubmit: (String, String, String, String) -> Unit,
) {
  val types = listOf(
    "PANEL_AIMBOT" to "প্যানেল / অটো-হেডশট",
    "WALLHACK_ESP" to "ওয়ালহ্যাক / লোকেশন",
    "SPEED_FLY_HACK" to "স্পিড / ফ্লাই হ্যাক",
    "PC_EMULATOR" to "PC এমুলেটর ব্যবহার",
    "TEAMING" to "টিম-আপ",
  )
  var suspectName by remember { mutableStateOf(initialSuspectName) }
  var suspectUid by remember { mutableStateOf("") }
  var cheatType by remember { mutableStateOf("PANEL_AIMBOT") }
  var description by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = { Text("হ্যাকার / প্যানেল / এমুলেটর রিপোর্ট", color = LiveCrimson) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = suspectName,
          onValueChange = { suspectName = it },
          label = { Text("অভিযুক্ত খেলোয়াড় বা দলের নাম") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("cheat_suspect_name_input"),
        )
        OutlinedTextField(
          value = suspectUid,
          onValueChange = { suspectUid = it },
          label = { Text("ফ্রি ফায়ার UID (ঐচ্ছিক)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text("অভিযোগের ধরন:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(types) { (key, label) ->
            FilterChip(
              selected = cheatType == key,
              onClick = { cheatType = key },
              label = { Text(label) },
            )
          }
        }
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("ঘটনার বিবরণ লিখুন") },
          minLines = 2,
          maxLines = 4,
          modifier = Modifier.fillMaxWidth().testTag("cheat_description_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSubmit(suspectName, suspectUid, cheatType, description) },
        enabled = !isBusy && suspectName.trim().isNotEmpty() && description.trim().length >= 2,
        colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson, contentColor = Color.White),
        modifier = Modifier.testTag("submit_cheat_report_button"),
      ) {
        Text("রিপোর্ট জমা দিন", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}
