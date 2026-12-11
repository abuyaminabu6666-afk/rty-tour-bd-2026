package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PublicOff
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AdminActivityLog
import com.example.data.DiamondOrder
import com.example.data.DiamondPackage
import com.example.data.NormalAdminSlot
import com.example.data.TournamentMatch
import com.example.data.TournamentRepository
import com.example.ui.theme.BkashMagenta
import com.example.ui.theme.BlazeAmber
import com.example.ui.theme.BlazeGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.VictoryGreen
import java.text.SimpleDateFormat
import java.util.Locale

private enum class AdminSection(val label: String, val icon: ImageVector, val testTag: String) {
  DASHBOARD("ড্যাশবোর্ড", Icons.Filled.Dashboard, "admin_tab_dashboard"),
  MATCHES("ম্যাচ", Icons.Filled.SportsEsports, "admin_tab_matches"),
  OFFERS("অফার", Icons.Filled.LocalOffer, "admin_tab_offers"),
  ORDERS("অর্ডার", Icons.AutoMirrored.Filled.ReceiptLong, "admin_tab_orders"),
  ACCESS("অ্যাডমিন ও প্লেয়ার", Icons.Filled.Security, "admin_tab_access"),
  ACTIVITY_LOG("অ্যাক্টিভিটি লগ", Icons.Filled.History, "admin_tab_logs"),
}

@Composable
fun AdminPanelScreen(
  viewModel: TournamentViewModel,
  onNavigateToMatchDetail: (String) -> Unit,
  onNavigateToWallet: () -> Unit,
  onShowToast: (String) -> Unit,
  onSignOut: () -> Unit,
) {
  val isSuperAdmin by viewModel.isSuperAdmin.collectAsStateWithLifecycle()
  val isNormalAdmin by viewModel.isNormalAdmin.collectAsStateWithLifecycle()
  val isAdminPanelUser by viewModel.isAdminPanelUser.collectAsStateWithLifecycle()
  val myNormalAdminSlot by viewModel.myNormalAdminSlot.collectAsStateWithLifecycle()
  val normalAdminUnlocked by viewModel.normalAdminUnlocked.collectAsStateWithLifecycle()
  val normalAdminSlotsState by viewModel.normalAdminSlotsState.collectAsStateWithLifecycle()
  val activityLogsState by viewModel.adminActivityLogsState.collectAsStateWithLifecycle()
  val publicMatchesState by viewModel.matchesState.collectAsStateWithLifecycle()

  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
  val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
  val usersState by viewModel.adminUsersState.collectAsStateWithLifecycle()
  val matchesState by viewModel.adminMatchesState.collectAsStateWithLifecycle()
  val packagesState by viewModel.diamondPackagesState.collectAsStateWithLifecycle()
  val ordersState by viewModel.diamondOrdersState.collectAsStateWithLifecycle()
  val depositsState by viewModel.adminDepositsState.collectAsStateWithLifecycle()
  val withdrawsState by viewModel.adminWithdrawsState.collectAsStateWithLifecycle()
  val ownerWallet by viewModel.ownerWalletState.collectAsStateWithLifecycle()
  val superAdminConfig by viewModel.superAdminConfigState.collectAsStateWithLifecycle()
  val clipboard = LocalClipboardManager.current

  if (!isAdminPanelUser) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
      Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.5.dp, LiveCrimson),
        shape = RoundedCornerShape(20.dp),
      ) {
        Column(
          modifier = Modifier.padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(Icons.Filled.Lock, contentDescription = "অনুমতি নেই", tint = LiveCrimson, modifier = Modifier.size(48.dp))
          Text("অ্যাক্সেস অনুমোদিত নয়", style = MaterialTheme.typography.titleLarge, color = LiveCrimson, fontWeight = FontWeight.Bold)
          Text(
            text = "শুধুমাত্র ১ জন সুপার অ্যাডমিন ও অনুমোদিত ৩ জন Normal Admin RTY TOUR BD Admin Panel ব্যবহার করতে পারবে।",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
          )
        }
      }
    }
    return
  }

  // Strictly scoped Normal Admin Panel (Admin 1, 2, 3) — Password Verify + Create/Delete Match ONLY
  if (isNormalAdmin && !isSuperAdmin) {
    val slot = myNormalAdminSlot
    if (!normalAdminUnlocked || slot == null || !slot.active) {
      NormalAdminPasswordGate(
        slot = slot,
        isBusy = isBusy,
        onUnlock = { password -> viewModel.unlockNormalAdmin(password) },
        onSignOut = onSignOut,
      )
    } else {
      NormalAdminMatchPanel(
        slot = slot,
        matchesState = publicMatchesState,
        isBusy = isBusy,
        onCreateMatch = { title, mode, mapName, matchDate, matchTime, fee, prize, slots, roomId, roomPass ->
          val combined = listOf(matchDate.trim(), matchTime.trim()).filter { it.isNotBlank() }.joinToString(" • ")
          viewModel.publishMatch(
            title = title,
            mode = mode,
            mapName = mapName,
            rulesNote = "",
            mobileOnly = true,
            selfRegistrationOpen = true,
            entryFee = fee,
            prizePool = prize,
            perKillPrize = 0L,
            winPoints = 12L,
            killPoints = 1L,
            maxSlots = slots,
            scheduledTime = combined,
            scheduledEpochMillis = null,
            roomId = roomId,
            roomPassword = roomPass,
            matchDate = matchDate.trim(),
            matchTime = matchTime.trim(),
            published = true,
          )
        },
        onDeleteMatch = { matchId, onDone ->
          viewModel.deleteMatch(matchId, onDone)
        },
        onLockPanel = { viewModel.lockNormalAdmin() },
        onSignOut = onSignOut,
      )
    }
    return
  }

  var currentSection by rememberSaveable { mutableStateOf(AdminSection.DASHBOARD) }
  val visibleSections = AdminSection.entries
  var matchFilter by rememberSaveable { mutableStateOf("ALL") }
  var orderFilter by rememberSaveable { mutableStateOf("ALL") }

  var showCreateMatchDialog by remember { mutableStateOf(false) }
  var editMatchTarget by remember { mutableStateOf<TournamentMatch?>(null) }
  var roomTargetMatch by remember { mutableStateOf<TournamentMatch?>(null) }
  var cancelTargetMatch by remember { mutableStateOf<TournamentMatch?>(null) }
  var deleteTargetMatch by remember { mutableStateOf<TournamentMatch?>(null) }

  var showCreateOfferDialog by remember { mutableStateOf(false) }
  var editOfferTarget by remember { mutableStateOf<DiamondPackage?>(null) }
  var deleteOfferTarget by remember { mutableStateOf<DiamondPackage?>(null) }
  var orderActionTarget by remember { mutableStateOf<Pair<DiamondOrder, String>?>(null) }

  val users = (usersState as? UiState.Success)?.data ?: emptyList()
  val matches = (matchesState as? UiState.Success)?.data ?: emptyList()
  val offers = (packagesState as? UiState.Success)?.data ?: emptyList()
  val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
  val deposits = (depositsState as? UiState.Success)?.data ?: emptyList()
  val withdraws = (withdrawsState as? UiState.Success)?.data ?: emptyList()

  val activeMatchesCount = remember(matches) {
    matches.count { it.status == "UPCOMING" || it.status == "LIVE" }
  }
  val draftMatchesCount = remember(matches) { matches.count { !it.published } }
  val pendingOrdersCount = remember(orders) {
    orders.count { it.status == "PENDING" || it.status == "PROCESSING" }
  }
  val pendingDepositsCount = remember(deposits) { deposits.count { it.status == "PENDING" } }
  val pendingWithdrawsCount = remember(withdraws) { withdraws.count { it.status == "PENDING" } }

  val filteredMatches = remember(matches, matchFilter) {
    when (matchFilter) {
      "DRAFT" -> matches.filter { !it.published }
      "ALL" -> matches
      else -> matches.filter { it.status == matchFilter }
    }
  }
  val filteredOrders = remember(orders, orderFilter) {
    when (orderFilter) {
      "PENDING" -> orders.filter { it.status == "PENDING" || it.status == "PROCESSING" }
      "APPROVED" -> orders.filter { it.status == "APPROVED" || it.status == "COMPLETED" }
      "REJECTED" -> orders.filter { it.status == "REJECTED" || it.status == "CANCELLED" }
      else -> orders
    }
  }

  val adminProfile = (profileState as? UiState.Success)?.data

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Branded Admin Header with Free Fire Command Center Artwork
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = ObsidianSurface.copy(alpha = 0.90f),
        border = gamingAccentBorder(primaryColor = BlazeAmber, secondaryColor = ElectricCyan),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_ff_esports_wallet_banner),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.38f,
          )
          Box(
            modifier = Modifier
              .matchParentSize()
              .background(
                Brush.linearGradient(
                  colors = listOf(
                    Color(0xFF0A1424).copy(alpha = 0.90f),
                    ObsidianBg.copy(alpha = 0.84f),
                    Color(0xFF331804).copy(alpha = 0.86f),
                  )
                )
              )
          )
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
              Box(
                modifier = Modifier
                  .size(44.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(BlazeAmber.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(Icons.Filled.AdminPanelSettings, contentDescription = "Admin Panel", tint = BlazeGold, modifier = Modifier.size(26.dp))
              }
              Column {
                Text("RTY TOUR BD ADMIN", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                Text(
                  text = "${adminProfile?.displayName ?: "Super Admin"} • SUPER ADMIN",
                  style = MaterialTheme.typography.labelMedium,
                  color = BlazeGold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            IconButton(
              onClick = onSignOut,
              modifier = Modifier.size(48.dp).testTag("admin_sign_out_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "সাইন আউট", tint = LiveCrimson)
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            BadgeChip(
              text = "Verified Admin Shield ✓",
              containerColor = VictoryGreen.copy(alpha = 0.16f),
              contentColor = VictoryGreen,
            )
            if (isSuperAdmin) {
              Surface(
                color = ObsidianSurface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BlazeAmber.copy(alpha = 0.55f)),
                onClick = onNavigateToWallet,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = BlazeGold, modifier = Modifier.size(14.dp))
                  Text("মালিক ওয়ালেট: ৳${ownerWallet.walletBalance}", style = MaterialTheme.typography.labelSmall, color = BlazeGold, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    }
    }

    // Section Switcher
    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(visibleSections, key = { it.name }) { section ->
          val selected = currentSection == section
          FilterChip(
            selected = selected,
            onClick = { currentSection = section },
            leadingIcon = { Icon(section.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = {
              val badge = when (section) {
                AdminSection.MATCHES -> if (matches.isNotEmpty()) " (${matches.size})" else ""
                AdminSection.OFFERS -> if (offers.isNotEmpty()) " (${offers.size})" else ""
                AdminSection.ORDERS -> if (pendingOrdersCount > 0) " ($pendingOrdersCount)" else ""
                AdminSection.ACCESS -> ""
                AdminSection.ACTIVITY_LOG -> ""
                AdminSection.DASHBOARD -> ""
              }
              Text("${section.label}$badge", fontWeight = FontWeight.Bold)
            },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = BlazeAmber,
              selectedLabelColor = Color(0xFF1A0A00),
              selectedLeadingIconColor = Color(0xFF1A0A00),
            ),
            modifier = Modifier.testTag(section.testTag),
          )
        }
      }
    }

    when (currentSection) {
      AdminSection.DASHBOARD -> {
        item {
          BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val wide = maxWidth >= 560.dp
            if (wide) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminKpiCard("Total Users", "${users.size}", "নিবন্ধিত প্লেয়ার", Icons.Filled.Groups, ElectricCyan, Modifier.weight(1f))
                AdminKpiCard("Total Matches", "${matches.size}", "মোট টুর্নামেন্ট", Icons.Filled.SportsEsports, BlazeGold, Modifier.weight(1f))
                AdminKpiCard("Active Matches", "$activeMatchesCount", "লাইভ ও আসন্ন", Icons.Filled.VerifiedUser, VictoryGreen, Modifier.weight(1f))
                AdminKpiCard("Total Orders", "${orders.size}", "$pendingOrdersCount অপেক্ষমাণ", Icons.Filled.Diamond, BlazeAmber, Modifier.weight(1f))
              }
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  AdminKpiCard("Total Users", "${users.size}", "নিবন্ধিত প্লেয়ার", Icons.Filled.Groups, ElectricCyan, Modifier.weight(1f))
                  AdminKpiCard("Total Matches", "${matches.size}", "মোট টুর্নামেন্ট", Icons.Filled.SportsEsports, BlazeGold, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  AdminKpiCard("Active Matches", "$activeMatchesCount", "লাইভ ও আসন্ন", Icons.Filled.VerifiedUser, VictoryGreen, Modifier.weight(1f))
                  AdminKpiCard("Total Orders", "${orders.size}", "$pendingOrdersCount অপেক্ষমাণ", Icons.Filled.Diamond, BlazeAmber, Modifier.weight(1f))
                }
              }
            }
          }
        }

        item {
          Card(
            colors = gamingGlassCardColors(),
            border = gamingAccentBorder(),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text("দ্রুত অ্যাকশন ও কিউ সারাংশ", style = MaterialTheme.typography.titleMedium, color = BlazeGold, fontWeight = FontWeight.Bold)
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = { showCreateMatchDialog = true },
                  colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
                  modifier = Modifier.weight(1f).testTag("dash_create_match_button"),
                ) {
                  Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("নতুন ম্যাচ", maxLines = 1, fontWeight = FontWeight.Bold)
                }
                Button(
                  onClick = { showCreateOfferDialog = true },
                  colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001C28)),
                  modifier = Modifier.weight(1f).testTag("dash_create_offer_button"),
                ) {
                  Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("নতুন অফার", maxLines = 1, fontWeight = FontWeight.Bold)
                }
              }
              AdminQueueLine("অপেক্ষমাণ ডায়মন্ড অর্ডার", "$pendingOrdersCount টি", if (pendingOrdersCount > 0) BlazeAmber else VictoryGreen) {
                currentSection = AdminSection.ORDERS
                orderFilter = "PENDING"
              }
              AdminQueueLine("ড্রাফট (Unpublished) ম্যাচ", "$draftMatchesCount টি", ElectricCyan) {
                currentSection = AdminSection.MATCHES
                matchFilter = "DRAFT"
              }
              AdminQueueLine("অ্যাড-মানি / উইথড্র অনুরোধ", "${pendingDepositsCount + pendingWithdrawsCount} টি", BlazeGold) {
                onNavigateToWallet()
              }
            }
          }
        }
      }

      AdminSection.MATCHES -> {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("ম্যাচ ম্যানেজমেন্ট (${matches.size})", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
            Button(
              onClick = { showCreateMatchDialog = true },
              colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
              modifier = Modifier.testTag("admin_create_match_button"),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Create New Match", fontWeight = FontWeight.Bold)
            }
          }
        }

        item {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(
              listOf(
                "ALL" to "সব",
                "UPCOMING" to "Upcoming",
                "LIVE" to "Live",
                "COMPLETED" to "Completed",
                "CANCELLED" to "Cancelled",
                "DRAFT" to "Draft ($draftMatchesCount)",
              ),
              key = { it.first },
            ) { (key, label) ->
              FilterChip(
                selected = matchFilter == key,
                onClick = { matchFilter = key },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BlazeAmber, selectedLabelColor = Color(0xFF1A0A00)),
              )
            }
          }
        }

        when (val mState = matchesState) {
          is UiState.Loading -> item { CircularProgressIndicator(color = BlazeAmber) }
          is UiState.Error -> item { ErrorStateCard(mState.message) }
          is UiState.Success -> {
            if (filteredMatches.isEmpty()) {
              item {
                AdminEmptyCard("এই ক্যাটাগরিতে কোনো ম্যাচ নেই", "উপরের 'Create New Match' বাটনে চাপ দিয়ে নতুন ম্যাচ তৈরি করুন।")
              }
            } else {
              items(filteredMatches, key = { it.id }) { match ->
                AdminMatchManagementCard(
                  match = match,
                  isBusy = isBusy,
                  onEdit = { editMatchTarget = match },
                  onDelete = { deleteTargetMatch = match },
                  onTogglePublish = { viewModel.toggleMatchPublished(match.id, !match.published) },
                  onOpenRoom = { roomTargetMatch = match },
                  onOpenScoreboard = { onNavigateToMatchDetail(match.id) },
                  onSelectStatus = { newStatus ->
                    when (newStatus) {
                      "CANCELLED" -> cancelTargetMatch = match
                      "COMPLETED" -> viewModel.endMatchAndUpdateStandings(match)
                      else -> viewModel.updateMatchStatus(match.id, newStatus)
                    }
                  },
                )
              }
            }
          }
        }
      }

      AdminSection.OFFERS -> {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("টপ-আপ অফার (${offers.size})", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
            Button(
              onClick = { showCreateOfferDialog = true },
              colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
              modifier = Modifier.testTag("admin_create_offer_button"),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("Create New Offer", fontWeight = FontWeight.Bold)
            }
          }
        }

        when (val pState = packagesState) {
          is UiState.Loading -> item { CircularProgressIndicator(color = ElectricCyan) }
          is UiState.Error -> item { ErrorStateCard(pState.message) }
          is UiState.Success -> {
            if (offers.isEmpty()) {
              item {
                AdminEmptyCard("কোনো টপ-আপ অফার নেই", "নতুন অফার তৈরি করলে ইউজার অ্যাপের Top-Up সেকশনে সাথে সাথে দেখাবে।")
              }
            } else {
              items(offers, key = { it.id }) { pkg ->
                AdminOfferCard(
                  pkg = pkg,
                  isBusy = isBusy,
                  onToggleActive = { newActive ->
                    viewModel.saveDiamondPackage(
                      packageId = pkg.id,
                      name = pkg.name,
                      diamonds = pkg.diamonds,
                      priceBdt = pkg.priceBdt,
                      category = pkg.category,
                      badgeText = pkg.badgeText,
                      active = newActive,
                      sortOrder = pkg.sortOrder,
                      gameName = pkg.gameName,
                      bonusDiamonds = pkg.bonusDiamonds,
                      imageBase64 = pkg.imageBase64,
                      startDate = pkg.startDate,
                      endDate = pkg.endDate,
                    )
                  },
                  onEdit = { editOfferTarget = pkg },
                  onDelete = { deleteOfferTarget = pkg },
                )
              }
            }
          }
        }
      }

      AdminSection.ORDERS -> {
        item {
          Text("টপ-আপ অর্ডার ম্যানেজমেন্ট (${orders.size})", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
        }

        item {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(
              listOf(
                "ALL" to "সব (${orders.size})",
                "PENDING" to "Pending ($pendingOrdersCount)",
                "APPROVED" to "Approved",
                "REJECTED" to "Rejected",
              ),
              key = { it.first },
            ) { (key, label) ->
              FilterChip(
                selected = orderFilter == key,
                onClick = { orderFilter = key },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricCyan, selectedLabelColor = Color(0xFF001C28)),
              )
            }
          }
        }

        when (val oState = ordersState) {
          is UiState.Loading -> item { CircularProgressIndicator(color = ElectricCyan) }
          is UiState.Error -> item { ErrorStateCard(oState.message) }
          is UiState.Success -> {
            if (filteredOrders.isEmpty()) {
              item { AdminEmptyCard("এই স্ট্যাটাসে কোনো অর্ডার নেই", "নতুন টপ-আপ অর্ডার এলে এখানে যাচাই ও অনুমোদন করতে পারবেন।") }
            } else {
              items(filteredOrders, key = { it.id }) { order ->
                AdminOrderDetailCard(
                  order = order,
                  isBusy = isBusy,
                  onCopyOrderId = {
                    clipboard.setText(AnnotatedString(order.id))
                    onShowToast("Order ID কপি হয়েছে!")
                  },
                  onCopyUid = {
                    clipboard.setText(AnnotatedString(order.ffUid))
                    onShowToast("UID ${order.ffUid} কপি হয়েছে!")
                  },
                  onCopyTrx = { trx ->
                    clipboard.setText(AnnotatedString(trx))
                    onShowToast("TrxID $trx কপি হয়েছে!")
                  },
                  onMarkPending = { viewModel.updateDiamondOrderStatus(order, "PROCESSING", "অর্ডার যাচাই চলছে...") },
                  onApprove = { orderActionTarget = order to "APPROVED" },
                  onReject = { orderActionTarget = order to "REJECTED" },
                )
              }
            }
          }
        }
      }

      AdminSection.ACCESS -> {
        if (isSuperAdmin) {
          val activeSuperEmail =
            superAdminConfig?.superAdminEmail?.takeIf { it.isNotBlank() }
              ?: viewModel.currentUserEmail?.takeIf { it.isNotBlank() }
              ?: TournamentRepository.BOOTSTRAPPED_ADMIN_EMAIL
          val normalSlots = (normalAdminSlotsState as? UiState.Success)?.data ?: emptyList()
          item {
            AdminAccessControlContent(
              users = users,
              normalAdminSlots = normalSlots,
              superAdminUid = viewModel.currentUserId,
              currentSuperAdminEmail = activeSuperEmail,
              isBusy = isBusy,
              onSaveNormalAdminSlot = { slotNum, name, email, pass, active, onDone ->
                viewModel.saveNormalAdminSlot(slotNum, name, email, pass, active, onDone)
              },
              onToggleNormalAdminAccess = { slotId, active ->
                viewModel.toggleNormalAdminAccess(slotId, active)
              },
              onDeleteNormalAdminSlot = { slotId, onDone ->
                viewModel.deleteNormalAdminSlot(slotId, onDone)
              },
              onToggleBan = { user, ban, reason ->
                viewModel.toggleUserBan(user.userId, ban, reason)
              },
              onUnbindDeviceLock = { hash, playerName ->
                viewModel.unbindDeviceLock(hash, playerName)
              },
              onTransferSuperAdminByEmail = { email, onDone ->
                viewModel.transferSuperAdminByEmail(email, onDone)
              },
              onTransferSuperAdminToUser = { user, onDone ->
                viewModel.transferSuperAdminToUser(user, onDone)
              },
            )
          }
        }
      }

      AdminSection.ACTIVITY_LOG -> {
        if (isSuperAdmin) {
          item {
            Text(
              text = "অ্যাডমিন অ্যাক্টিভিটি লগ (Activity Log)",
              style = MaterialTheme.typography.titleMedium,
              color = BlazeGold,
              fontWeight = FontWeight.Bold,
            )
          }
          when (val lState = activityLogsState) {
            is UiState.Loading -> item { CircularProgressIndicator(color = ElectricCyan) }
            is UiState.Error -> item { ErrorStateCard(lState.message) }
            is UiState.Success -> {
              if (lState.data.isEmpty()) {
                item {
                  AdminEmptyCard(
                    title = "এখনো কোনো অ্যাক্টিভিটি লগ নেই",
                    subtitle = "সুপার অ্যাডমিন বা Normal Admin ম্যাচ, অফার, অর্ডার বা সেটিংস পরিবর্তন করলে এখানে স্বয়ংক্রিয়ভাবে রেকর্ড হবে।",
                  )
                }
              } else {
                items(lState.data, key = { it.id }) { log ->
                  AdminActivityLogCard(log = log)
                }
              }
            }
          }
        }
      }
    }
  }

  // Match Dialogs
  if (showCreateMatchDialog || editMatchTarget != null) {
    val target = editMatchTarget
    AdminMatchFormDialog(
      existing = target,
      isBusy = isBusy,
      onDismiss = {
        showCreateMatchDialog = false
        editMatchTarget = null
      },
      onSave = { title, mode, mapName, matchDate, matchTime, fee, prize, killPrize, slots, roomId, roomPass, published, mobileOnly, selfReg, rules, epoch ->
        val combined = listOf(matchDate.trim(), matchTime.trim()).filter { it.isNotBlank() }.joinToString(" • ")
        if (target == null) {
          viewModel.publishMatch(
            title = title,
            mode = mode,
            mapName = mapName,
            rulesNote = rules,
            mobileOnly = mobileOnly,
            selfRegistrationOpen = selfReg,
            entryFee = fee,
            prizePool = prize,
            perKillPrize = killPrize,
            winPoints = 12L,
            killPoints = 1L,
            maxSlots = slots,
            scheduledTime = combined,
            scheduledEpochMillis = epoch,
            roomId = roomId,
            roomPassword = roomPass,
            matchDate = matchDate.trim(),
            matchTime = matchTime.trim(),
            published = published,
          )
        } else {
          viewModel.editMatch(
            matchId = target.id,
            title = title,
            mode = mode,
            mapName = mapName,
            rulesNote = rules,
            mobileOnly = mobileOnly,
            selfRegistrationOpen = selfReg,
            entryFee = fee,
            prizePool = prize,
            perKillPrize = killPrize,
            maxSlots = slots,
            scheduledTime = combined,
            scheduledEpochMillis = epoch,
            matchDate = matchDate.trim(),
            matchTime = matchTime.trim(),
            published = published,
            roomId = roomId.ifBlank { null },
            roomPassword = roomPass.ifBlank { null },
          )
        }
        showCreateMatchDialog = false
        editMatchTarget = null
      },
    )
  }

  val rTarget = roomTargetMatch
  if (rTarget != null) {
    AdminRoomCredentialsDialog(
      match = rTarget,
      isBusy = isBusy,
      onDismiss = { roomTargetMatch = null },
      onPublish = { rId, rPass ->
        viewModel.publishRoomCredentials(rTarget.id, rId, rPass)
        roomTargetMatch = null
      },
    )
  }

  val cTarget = cancelTargetMatch
  if (cTarget != null) {
    AdminCancelMatchConfirmDialog(
      match = cTarget,
      isBusy = isBusy,
      onDismiss = { cancelTargetMatch = null },
      onConfirm = { reason ->
        viewModel.cancelMatchAndRefund(cTarget, reason) { cancelTargetMatch = null }
      },
    )
  }

  val dMatch = deleteTargetMatch
  if (dMatch != null) {
    AdminDeleteMatchConfirmDialog(
      match = dMatch,
      isBusy = isBusy,
      onDismiss = { deleteTargetMatch = null },
      onConfirm = {
        viewModel.deleteMatch(dMatch.id) { deleteTargetMatch = null }
      },
    )
  }

  // Offer Dialogs
  if (showCreateOfferDialog || editOfferTarget != null) {
    CreateOrEditDiamondPackageDialog(
      existing = editOfferTarget,
      isBusy = isBusy,
      onDismiss = {
        showCreateOfferDialog = false
        editOfferTarget = null
      },
      onSave = { id, name, diamonds, price, category, badge, active, sort, gameName, bonusDiamonds, imageBase64, startDate, endDate ->
        viewModel.saveDiamondPackage(
          packageId = id,
          name = name,
          diamonds = diamonds,
          priceBdt = price,
          category = category,
          badgeText = badge,
          active = active,
          sortOrder = sort,
          gameName = gameName,
          bonusDiamonds = bonusDiamonds,
          imageBase64 = imageBase64,
          startDate = startDate,
          endDate = endDate,
        ) {
          showCreateOfferDialog = false
          editOfferTarget = null
        }
      },
    )
  }

  val dOffer = deleteOfferTarget
  if (dOffer != null) {
    AdminDeleteOfferConfirmDialog(
      offer = dOffer,
      isBusy = isBusy,
      onDismiss = { deleteOfferTarget = null },
      onConfirm = {
        viewModel.deleteDiamondPackage(dOffer.id)
        deleteOfferTarget = null
      },
    )
  }

  // Order Action Dialog
  val oAction = orderActionTarget
  if (oAction != null) {
    AdminOrderActionDialog(
      order = oAction.first,
      targetStatus = oAction.second,
      isBusy = isBusy,
      onDismiss = { orderActionTarget = null },
      onConfirm = { note ->
        viewModel.updateDiamondOrderStatus(oAction.first, oAction.second, note) {
          orderActionTarget = null
        }
      },
    )
  }
}

@Composable
private fun AdminKpiCard(
  title: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    colors = gamingGlassCardColors(),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
    shape = RoundedCornerShape(16.dp),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(18.dp))
      }
      Text(value, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
      Text(subtitle, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
  }
}

@Composable
private fun AdminQueueLine(label: String, value: String, accent: Color, onClick: () -> Unit) {
  Surface(
    color = ObsidianSurfaceVariant,
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(1.dp, ObsidianOutline),
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White)
      Text(value, style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
private fun AdminEmptyCard(title: String, subtitle: String) {
  Card(
    colors = gamingGlassCardColors(),
    border = BorderStroke(1.dp, ObsidianOutline),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(title, style = MaterialTheme.typography.titleMedium, color = BlazeGold, fontWeight = FontWeight.Bold)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun AdminMatchManagementCard(
  match: TournamentMatch,
  isBusy: Boolean,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onTogglePublish: () -> Unit,
  onOpenRoom: () -> Unit,
  onOpenScoreboard: () -> Unit,
  onSelectStatus: (String) -> Unit,
) {
  val statusColor = when (match.status) {
    "LIVE" -> LiveCrimson
    "COMPLETED" -> VictoryGreen
    "CANCELLED" -> MaterialTheme.colorScheme.onSurfaceVariant
    else -> BlazeAmber
  }
  val isEditable = match.status == "UPCOMING" || match.status == "LIVE"

  Card(
    colors = gamingGlassCardColors(),
    border = BorderStroke(1.dp, if (match.published) statusColor.copy(alpha = 0.55f) else ObsidianOutline),
    shape = RoundedCornerShape(16.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
        Column(modifier = Modifier.weight(1f)) {
          Text(match.title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
          Text(
            text = "${match.mode} • ${match.mapName} • ${match.scheduledTime}",
            style = MaterialTheme.typography.bodySmall,
            color = ElectricCyan,
          )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
          BadgeChip(match.status, statusColor.copy(alpha = 0.16f), statusColor)
          BadgeChip(
            text = if (match.published) "Published" else "Draft",
            containerColor = (if (match.published) VictoryGreen else BlazeGold).copy(alpha = 0.15f),
            contentColor = if (match.published) VictoryGreen else BlazeGold,
          )
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("এন্ট্রি: ৳${match.entryFee}", style = MaterialTheme.typography.labelMedium, color = BlazeGold)
        Text("প্রাইজ: ৳${match.prizePool}", style = MaterialTheme.typography.labelMedium, color = VictoryGreen)
        Text("খেলোয়াড়: ${match.registeredCount}/${match.maxSlots}", style = MaterialTheme.typography.labelMedium, color = Color.White)
      }

      if (isEditable) {
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf("UPCOMING" to "Upcoming", "LIVE" to "Live", "COMPLETED" to "Completed", "CANCELLED" to "Cancelled").forEach { (key, label) ->
            FilterChip(
              selected = match.status == key,
              enabled = !isBusy,
              onClick = { if (match.status != key) onSelectStatus(key) },
              label = { Text(label, style = MaterialTheme.typography.labelSmall) },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = statusColor, selectedLabelColor = Color.White),
            )
          }
        }
      }

      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (isEditable) {
          OutlinedButton(
            onClick = onTogglePublish,
            enabled = !isBusy,
            border = BorderStroke(1.dp, if (match.published) BlazeGold else VictoryGreen),
            modifier = Modifier.testTag("admin_publish_match_${match.id}"),
          ) {
            Icon(
              imageVector = if (match.published) Icons.Filled.PublicOff else Icons.Filled.Public,
              contentDescription = null,
              tint = if (match.published) BlazeGold else VictoryGreen,
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(if (match.published) "Unpublish" else "Publish", color = if (match.published) BlazeGold else VictoryGreen, style = MaterialTheme.typography.labelSmall)
          }
          OutlinedButton(
            onClick = onOpenRoom,
            enabled = !isBusy,
            border = BorderStroke(1.dp, ElectricCyan),
            modifier = Modifier.testTag("admin_room_match_${match.id}"),
          ) {
            Icon(Icons.Filled.Key, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Room ID/Pass", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
          }
          OutlinedButton(
            onClick = onEdit,
            enabled = !isBusy,
            border = BorderStroke(1.dp, BlazeAmber),
            modifier = Modifier.testTag("admin_edit_match_${match.id}"),
          ) {
            Icon(Icons.Filled.Edit, contentDescription = null, tint = BlazeAmber, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Edit", color = BlazeAmber, style = MaterialTheme.typography.labelSmall)
          }
        } else {
          OutlinedButton(onClick = onOpenScoreboard, border = BorderStroke(1.dp, ElectricCyan)) {
            Text("বিস্তারিত / স্কোর", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
          }
        }

        OutlinedButton(
          onClick = onDelete,
          enabled = !isBusy,
          border = BorderStroke(1.dp, LiveCrimson),
          modifier = Modifier.testTag("admin_delete_match_${match.id}"),
        ) {
          Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = LiveCrimson, modifier = Modifier.size(15.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("Delete", color = LiveCrimson, style = MaterialTheme.typography.labelSmall)
        }
      }
    }
  }
}

@Composable
private fun AdminOfferCard(
  pkg: DiamondPackage,
  isBusy: Boolean,
  onToggleActive: (Boolean) -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val offerBitmap = rememberOfferImageBitmap(pkg.imageBase64)
  Card(
    colors = gamingGlassCardColors(),
    border = BorderStroke(1.dp, if (pkg.active) ElectricCyan.copy(alpha = 0.55f) else LiveCrimson.copy(alpha = 0.4f)),
    shape = RoundedCornerShape(16.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (offerBitmap != null) {
          Image(
            bitmap = offerBitmap,
            contentDescription = pkg.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
          )
        } else {
          Box(
            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(ElectricCyan.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Filled.Diamond, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(28.dp))
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(pkg.gameName.ifBlank { "Free Fire" }, style = MaterialTheme.typography.labelSmall, color = BlazeAmber)
          Text(pkg.name, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
          Text(
            text = "${pkg.diamonds} 💎" + (if (pkg.bonusDiamonds > 0L) " + ${pkg.bonusDiamonds} বোনাস" else "") + " • ৳${pkg.priceBdt}",
            style = MaterialTheme.typography.bodySmall,
            color = BlazeGold,
            fontWeight = FontWeight.Bold,
          )
          if (!pkg.startDate.isNullOrBlank() || !pkg.endDate.isNullOrBlank()) {
            val dates = listOfNotNull(pkg.startDate?.takeIf { it.isNotBlank() }, pkg.endDate?.takeIf { it.isNotBlank() }).joinToString(" - ")
            Text("মেয়াদ: $dates", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }

        Switch(
          checked = pkg.active,
          enabled = !isBusy,
          onCheckedChange = onToggleActive,
          modifier = Modifier.testTag("admin_toggle_offer_${pkg.id}"),
        )
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        BadgeChip(
          text = if (pkg.active) "Active (Published)" else "Inactive (Hidden)",
          containerColor = (if (pkg.active) VictoryGreen else LiveCrimson).copy(alpha = 0.15f),
          contentColor = if (pkg.active) VictoryGreen else LiveCrimson,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = onEdit,
            enabled = !isBusy,
            border = BorderStroke(1.dp, ElectricCyan),
            modifier = Modifier.testTag("admin_edit_offer_${pkg.id}"),
          ) {
            Icon(Icons.Filled.Edit, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Edit", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
          }
          OutlinedButton(
            onClick = onDelete,
            enabled = !isBusy,
            border = BorderStroke(1.dp, LiveCrimson),
            modifier = Modifier.testTag("admin_delete_offer_${pkg.id}"),
          ) {
            Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = LiveCrimson, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Delete", color = LiveCrimson, style = MaterialTheme.typography.labelSmall)
          }
        }
      }
    }
  }
}

@Composable
private fun AdminOrderDetailCard(
  order: DiamondOrder,
  isBusy: Boolean,
  onCopyOrderId: () -> Unit,
  onCopyUid: () -> Unit,
  onCopyTrx: (String) -> Unit,
  onMarkPending: () -> Unit,
  onApprove: () -> Unit,
  onReject: () -> Unit,
) {
  val statusColor = when (order.status) {
    "APPROVED", "COMPLETED" -> VictoryGreen
    "REJECTED", "CANCELLED" -> LiveCrimson
    "PROCESSING" -> ElectricCyan
    else -> BlazeGold
  }
  val payColor = when (order.paymentMethod) {
    "BKASH" -> BkashMagenta
    "NAGAD" -> NagadOrange
    else -> VictoryGreen
  }

  Card(
    colors = gamingGlassCardColors(),
    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f)),
    shape = RoundedCornerShape(16.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Order ID: #${order.id}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
            IconButton(onClick = onCopyOrderId, modifier = Modifier.size(24.dp)) {
              Icon(Icons.Filled.ContentCopy, contentDescription = "Order ID কপি", tint = ElectricCyan, modifier = Modifier.size(13.dp))
            }
          }
          Text("${order.packageName} • ৳${order.priceBdt}", style = MaterialTheme.typography.titleMedium, color = BlazeGold, fontWeight = FontWeight.Bold)
          Text(
            text = "User: ${order.userName} (${order.userId.take(10)}...)" + if (!order.ffIgn.isNullOrBlank()) " • IGN: ${order.ffIgn}" else "",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White,
          )
        }
        BadgeChip(order.status, statusColor.copy(alpha = 0.16f), statusColor)
      }

      Surface(
        color = ObsidianSurfaceVariant,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, ObsidianOutline),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("FF Player UID: ${order.ffUid}", style = MaterialTheme.typography.labelLarge, color = ElectricCyan, fontWeight = FontWeight.Bold)
            if (order.paymentMethod == "WALLET") {
              Text("পেমেন্ট: WALLET (Auto Paid)", style = MaterialTheme.typography.labelSmall, color = VictoryGreen)
            } else {
              Text("${order.paymentMethod}: ${order.senderNumber ?: "-"} • TrxID: ${order.trxId ?: "-"}", style = MaterialTheme.typography.labelSmall, color = payColor)
            }
          }
          Row {
            if (!order.trxId.isNullOrBlank()) {
              IconButton(onClick = { onCopyTrx(order.trxId) }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "TrxID কপি", tint = payColor, modifier = Modifier.size(16.dp))
              }
            }
            IconButton(onClick = onCopyUid, modifier = Modifier.size(34.dp).testTag("admin_order_copy_uid_${order.id}")) {
              Icon(Icons.Filled.ContentCopy, contentDescription = "UID কপি", tint = ElectricCyan, modifier = Modifier.size(16.dp))
            }
          }
        }
      }

      if (!order.adminNote.isNullOrBlank()) {
        Text("নোট: ${order.adminNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }

      if (order.status == "PENDING" || order.status == "PROCESSING") {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          if (order.status == "PENDING") {
            OutlinedButton(
              onClick = onMarkPending,
              enabled = !isBusy,
              modifier = Modifier.weight(1f).testTag("admin_order_pending_${order.id}"),
              border = BorderStroke(1.dp, ElectricCyan),
              contentPadding = PaddingValues(horizontal = 6.dp),
            ) {
              Text("Pending", color = ElectricCyan, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
          }
          OutlinedButton(
            onClick = onReject,
            enabled = !isBusy,
            modifier = Modifier.weight(1f).testTag("admin_order_reject_${order.id}"),
            border = BorderStroke(1.dp, LiveCrimson),
            contentPadding = PaddingValues(horizontal = 6.dp),
          ) {
            Icon(Icons.Filled.Close, contentDescription = null, tint = LiveCrimson, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text("Reject", color = LiveCrimson, style = MaterialTheme.typography.labelSmall, maxLines = 1)
          }
          Button(
            onClick = onApprove,
            enabled = !isBusy,
            modifier = Modifier.weight(1.2f).testTag("admin_order_approve_${order.id}"),
            colors = ButtonDefaults.buttonColors(containerColor = VictoryGreen, contentColor = Color(0xFF002110)),
            contentPadding = PaddingValues(horizontal = 6.dp),
          ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text("Approve", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, maxLines = 1)
          }
        }
      }
    }
  }
}

@Composable
private fun NormalAdminPasswordGate(
  slot: NormalAdminSlot?,
  isBusy: Boolean,
  onUnlock: (String) -> Unit,
  onSignOut: () -> Unit,
) {
  var password by remember { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      colors = gamingGlassCardColors(),
      border = gamingAccentBorder(primaryColor = BlazeAmber, secondaryColor = ElectricCyan),
      shape = RoundedCornerShape(22.dp),
    ) {
      Column(
        modifier = Modifier.padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(BlazeAmber.copy(alpha = 0.18f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Filled.Lock, contentDescription = null, tint = BlazeGold, modifier = Modifier.size(30.dp))
        }
        Text(
          text = "Normal Admin যাচাই (${if (slot != null) "Admin ${slot.slotNumber}" else "Locked"})",
          style = MaterialTheme.typography.titleLarge,
          color = BlazeGold,
          fontWeight = FontWeight.Bold,
        )
        if (slot != null) {
          BadgeChip(
            text = "${slot.displayName} • ${slot.email}",
            containerColor = ElectricCyan.copy(alpha = 0.14f),
            contentColor = ElectricCyan,
          )
        }
        Text(
          text = "সুপার অ্যাডমিনের সেট করা আপনার ব্যক্তিগত Admin পাসওয়ার্ড দিয়ে লগইন করুন। অনুমতি: শুধুমাত্র Create Match ও Delete Match।",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = password,
          onValueChange = { password = it.take(20) },
          label = { Text("Admin Password *") },
          leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, tint = BlazeAmber) },
          trailingIcon = {
            IconButton(onClick = { showPassword = !showPassword }) {
              Icon(
                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription = if (showPassword) "পাসওয়ার্ড লুকান" else "পাসওয়ার্ড দেখুন",
              )
            }
          },
          visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("normal_admin_password_input"),
        )
        Button(
          onClick = { onUnlock(password) },
          enabled = !isBusy && password.trim().length >= 4 && slot?.active == true,
          colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("normal_admin_unlock_button"),
        ) {
          Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("প্যানেল আনলক করুন", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
          onClick = onSignOut,
          border = BorderStroke(1.dp, LiveCrimson),
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("normal_admin_sign_out_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = LiveCrimson, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("সাইন আউট", color = LiveCrimson)
        }
      }
    }
  }
}

@Composable
private fun NormalAdminMatchPanel(
  slot: NormalAdminSlot,
  matchesState: UiState<List<TournamentMatch>>,
  isBusy: Boolean,
  onCreateMatch: (
    title: String,
    mode: String,
    mapName: String,
    matchDate: String,
    matchTime: String,
    entryFee: Long,
    prizePool: Long,
    maxSlots: Long,
    roomId: String,
    roomPassword: String,
  ) -> Unit,
  onDeleteMatch: (matchId: String, onDone: () -> Unit) -> Unit,
  onLockPanel: () -> Unit,
  onSignOut: () -> Unit,
) {
  var showCreateDialog by remember { mutableStateOf(false) }
  var deleteTargetMatch by remember { mutableStateOf<TournamentMatch?>(null) }

  val matches = (matchesState as? UiState.Success)?.data ?: emptyList()

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface.copy(alpha = 0.90f),
        border = gamingAccentBorder(primaryColor = BlazeAmber, secondaryColor = ElectricCyan),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("ADMIN ${slot.slotNumber} PANEL", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
              Text("${slot.displayName} • NORMAL_ADMIN", style = MaterialTheme.typography.labelMedium, color = BlazeGold)
              Text(slot.email, style = MaterialTheme.typography.labelSmall, color = ElectricCyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row {
              IconButton(onClick = onLockPanel, modifier = Modifier.size(48.dp).testTag("normal_admin_lock_button")) {
                Icon(Icons.Filled.Lock, contentDescription = "প্যানেল লক করুন", tint = BlazeGold)
              }
              IconButton(onClick = onSignOut, modifier = Modifier.size(48.dp).testTag("normal_admin_panel_signout_button")) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "সাইন আউট", tint = LiveCrimson)
              }
            }
          }
          Surface(
            color = ElectricCyan.copy(alpha = 0.12f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
          ) {
            Text(
              text = "অনুমতি: শুধুমাত্র Create Match ও Delete Match। অন্যান্য সেটিংস, অফার, অর্ডার, প্লেয়ার বা সুপার অ্যাডমিন ড্যাশবোর্ড অ্যাক্সেস নেই।",
              style = MaterialTheme.typography.labelSmall,
              color = ElectricCyan,
              modifier = Modifier.padding(10.dp),
            )
          }
          Button(
            onClick = { showCreateDialog = true },
            enabled = !isBusy,
            colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("normal_admin_create_match_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Create New Match", fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    item {
      Text(
        text = "ম্যাচ তালিকা — Delete Match (${matches.size})",
        style = MaterialTheme.typography.titleMedium,
        color = Color.White,
        fontWeight = FontWeight.Bold,
      )
    }

    when (val mState = matchesState) {
      is UiState.Loading -> item { CircularProgressIndicator(color = BlazeAmber) }
      is UiState.Error -> item { ErrorStateCard(mState.message) }
      is UiState.Success -> {
        if (matches.isEmpty()) {
          item { AdminEmptyCard("কোনো ম্যাচ নেই", "উপরের 'Create New Match' বাটনে চাপ দিয়ে নতুন ম্যাচ তৈরি করুন।") }
        } else {
          items(matches, key = { it.id }) { match ->
            Card(
              colors = gamingGlassCardColors(),
              border = BorderStroke(1.dp, ObsidianOutline),
              shape = RoundedCornerShape(16.dp),
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(match.title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    Text("${match.mode} • ${match.mapName} • ${match.scheduledTime}", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                  }
                  BadgeChip(match.status, BlazeAmber.copy(alpha = 0.16f), BlazeGold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text("এন্ট্রি: ৳${match.entryFee}", style = MaterialTheme.typography.labelMedium, color = BlazeGold)
                  Text("প্রাইজ: ৳${match.prizePool}", style = MaterialTheme.typography.labelMedium, color = VictoryGreen)
                  Text("স্লট: ${match.registeredCount}/${match.maxSlots}", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
                OutlinedButton(
                  onClick = { deleteTargetMatch = match },
                  enabled = !isBusy,
                  border = BorderStroke(1.dp, LiveCrimson),
                  modifier = Modifier.fillMaxWidth().testTag("normal_admin_delete_match_${match.id}"),
                ) {
                  Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = LiveCrimson, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("Delete Match", color = LiveCrimson, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCreateDialog) {
    NormalAdminMatchCreateDialog(
      isBusy = isBusy,
      onDismiss = { showCreateDialog = false },
      onCreateMatch = { title, mode, mapName, matchDate, matchTime, fee, prize, slots, roomId, roomPass ->
        onCreateMatch(title, mode, mapName, matchDate, matchTime, fee, prize, slots, roomId, roomPass)
        showCreateDialog = false
      },
    )
  }

  val dTarget = deleteTargetMatch
  if (dTarget != null) {
    AdminDeleteMatchConfirmDialog(
      match = dTarget,
      isBusy = isBusy,
      onDismiss = { deleteTargetMatch = null },
      onConfirm = {
        onDeleteMatch(dTarget.id) { deleteTargetMatch = null }
      },
    )
  }
}

@Composable
private fun AdminActivityLogCard(log: AdminActivityLog) {
  val dateText = remember(log.createdAt) {
    val date = log.createdAt?.toDate()
    if (date != null) SimpleDateFormat("dd MMM • hh:mm a", Locale.getDefault()).format(date)
    else "এইমাত্র"
  }
  val roleBadge = when {
    log.actorRole == "SUPER_ADMIN" -> "SUPER ADMIN"
    !log.slotId.isNullOrBlank() -> log.slotId.uppercase().replace("_", " ")
    else -> "NORMAL ADMIN"
  }
  val roleColor = if (log.actorRole == "SUPER_ADMIN") BlazeGold else ElectricCyan

  Card(
    colors = gamingGlassCardColors(),
    border = BorderStroke(1.dp, roleColor.copy(alpha = 0.4f)),
    shape = RoundedCornerShape(14.dp),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          BadgeChip(roleBadge, roleColor.copy(alpha = 0.16f), roleColor)
          BadgeChip(log.actionType, BlazeAmber.copy(alpha = 0.16f), BlazeGold)
        }
        Text(dateText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Text(log.targetTitle, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
      Text("${log.actorName} (${log.actorEmail})", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
      if (!log.details.isNullOrBlank()) {
        Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}
