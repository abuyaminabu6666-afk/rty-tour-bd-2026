package com.example.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Sync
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.DiamondOrder
import com.example.data.DiamondPackage
import com.example.ui.theme.BkashMagenta
import com.example.ui.theme.BlazeAmber
import com.example.ui.theme.BlazeGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.ObsidianCardElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.VictoryGreen

@Composable
fun TopUpScreen(
  viewModel: TournamentViewModel,
  onNavigateToWallet: () -> Unit,
  onShowToast: (String) -> Unit,
) {
  val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
  val appSettings by viewModel.appSettingsState.collectAsStateWithLifecycle()
  val packagesState by viewModel.diamondPackagesState.collectAsStateWithLifecycle()
  val ordersState by viewModel.diamondOrdersState.collectAsStateWithLifecycle()
  val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

  val profile = (profileState as? UiState.Success)?.data
  val clipboard = LocalClipboardManager.current

  var selectedCategory by remember { mutableStateOf("ALL") } // ALL, UID_TOPUP, MEMBERSHIP
  var orderFilter by remember { mutableStateOf("PENDING") } // PENDING, ALL, COMPLETED
  var orderPackageTarget by remember { mutableStateOf<DiamondPackage?>(null) }
  var editPackageTarget by remember { mutableStateOf<DiamondPackage?>(null) }
  var showCreatePackageDialog by remember { mutableStateOf(false) }
  var adminActionDialogState by remember { mutableStateOf<Pair<DiamondOrder, String>?>(null) }

  val allPackages = (packagesState as? UiState.Success)?.data ?: emptyList()
  val filteredPackages = remember(allPackages, selectedCategory) {
    if (selectedCategory == "ALL") allPackages
    else allPackages.filter { it.category == selectedCategory }
  }
  val chunkedPackages = remember(filteredPackages) { filteredPackages.chunked(2) }
  val allOrders = (ordersState as? UiState.Success)?.data ?: emptyList()
  val pendingCount = allOrders.count { it.status == "PENDING" || it.status == "PROCESSING" }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Hero Banner with Free Fire Diamond Vault Artwork
    item {
      GamingHeroBanner(
        drawableResId = R.drawable.img_ff_diamond_vault_banner,
        badgeText = "FF DIAMOND VAULT • INSTANT UID TOP-UP",
        title = "ফ্রি ফায়ার ডায়মন্ড টপ-আপ",
        subtitle = "UID দিয়ে অর্ডার দিন — দ্রুত ও নিরাপদ অফিসিয়াল ডায়মন্ড ডেলিভারি।",
        accentColor = ElectricCyan,
        secondaryColor = BlazeAmber,
        trailingBadge = {
          Surface(
            color = ObsidianSurface.copy(alpha = 0.86f),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, BlazeGold.copy(alpha = 0.65f)),
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .clickable(onClick = onNavigateToWallet),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(Icons.Filled.AccountBalanceWallet, contentDescription = "ওয়ালেট ব্যালেন্স", tint = BlazeGold, modifier = Modifier.size(15.dp))
              Text(
                text = "৳${profile?.walletBalance ?: 0L}",
                style = MaterialTheme.typography.labelLarge,
                color = BlazeGold,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        },
        bottomContent = if (isAdmin) {
          {
            Button(
              onClick = { showCreatePackageDialog = true },
              modifier = Modifier.testTag("add_diamond_package_button"),
              colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text("নতুন প্যাকেজ যোগ করুন", fontWeight = FontWeight.Bold)
            }
          }
        } else null,
      )
    }

    // Admin Fulfillment Queue (Copy Player UID -> Top-up on external site -> Mark Completed)
    if (isAdmin && allOrders.isNotEmpty()) {
      item {
        Card(
          colors = gamingGlassCardColors(elevated = true),
          border = BorderStroke(1.dp, if (pendingCount > 0) BlazeAmber else ObsidianOutline),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "অ্যাডমিন টপ-আপ অর্ডার (${pendingCount}টি অপেক্ষমাণ)",
                style = MaterialTheme.typography.titleMedium,
                color = BlazeGold,
                fontWeight = FontWeight.Bold,
              )
              BadgeChip("ডেলিভারি কিউ", ElectricCyan.copy(alpha = 0.16f), ElectricCyan)
            }
            Text(
              text = "টিপস: UID কপি বাটনে চাপ দিয়ে প্লেয়ারের UID কপি করে আপনার টপ-আপ সাইটে ডায়মন্ড পাঠান, তারপর 'ডেলিভার্ড' চাপুন।",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(
                listOf(
                  Triple("PENDING", "অপেক্ষমাণ ($pendingCount)", BlazeAmber),
                  Triple("COMPLETED", "ডেলিভার্ড", VictoryGreen),
                  Triple("ALL", "সব (${allOrders.size})", ElectricCyan),
                )
              ) { (key, label, tint) ->
                FilterChip(
                  selected = orderFilter == key,
                  onClick = { orderFilter = key },
                  label = { Text(label) },
                  colors = FilterChipDefaults.filterChipColors(selectedContainerColor = tint, selectedLabelColor = Color(0xFF101010)),
                )
              }
            }

            val visibleAdminOrders = when (orderFilter) {
              "PENDING" -> allOrders.filter { it.status == "PENDING" || it.status == "PROCESSING" }
              "COMPLETED" -> allOrders.filter { it.status == "COMPLETED" || it.status == "APPROVED" }
              else -> allOrders
            }.take(25)

            if (visibleAdminOrders.isEmpty()) {
              Text(
                text = "এই ফিল্টারে কোনো ডায়মন্ড অর্ডার নেই।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              visibleAdminOrders.forEach { order ->
                AdminDiamondOrderCard(
                  order = order,
                  isBusy = isBusy,
                  onCopyUid = {
                    clipboard.setText(AnnotatedString(order.ffUid))
                    onShowToast("UID ${order.ffUid} কপি হয়েছে! টপ-আপ সাইটে পেস্ট করুন।")
                  },
                  onCopyTrx = { trx ->
                    clipboard.setText(AnnotatedString(trx))
                    onShowToast("TrxID $trx কপি হয়েছে!")
                  },
                  onMarkProcessing = {
                    viewModel.updateDiamondOrderStatus(order, "PROCESSING", "টপ-আপ প্রসেস শুরু হয়েছে...")
                  },
                  onMarkCompleted = { adminActionDialogState = order to "COMPLETED" },
                  onCancelOrder = { adminActionDialogState = order to "CANCELLED" },
                )
              }
            }
          }
        }
      }
    }

    // Category Filter
    item {
      GamingHudSectionHeader(
        title = "ডায়মন্ড প্যাকেজসমূহ",
        subtitle = "যেকোনো প্যাক বেছে নিয়ে UID দিয়ে অর্ডার করুন",
        accentColor = ElectricCyan,
        trailing = {
          if (isAdmin && allPackages.isEmpty()) {
            OutlinedButton(
              onClick = { viewModel.seedDefaultDiamondPackages() },
              enabled = !isBusy,
              border = BorderStroke(1.dp, ElectricCyan),
            ) {
              Text("ডিফল্ট প্যাকেজ লোড", color = ElectricCyan)
            }
          }
        },
      )
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(
          listOf(
            "ALL" to "সব প্যাকেজ",
            "UID_TOPUP" to "UID টপ-আপ 💎",
            "MEMBERSHIP" to "মেম্বারশিপ 👑",
          )
        ) { (key, label) ->
          FilterChip(
            selected = selectedCategory == key,
            onClick = { selectedCategory = key },
            label = { Text(label) },
            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricCyan, selectedLabelColor = Color(0xFF001C28)),
          )
        }
      }
    }

    when (val pkgState = packagesState) {
      is UiState.Loading -> {
        item {
          Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ElectricCyan)
          }
        }
      }
      is UiState.Error -> item { ErrorStateCard(pkgState.message) }
      is UiState.Success -> {
        if (filteredPackages.isEmpty()) {
          item {
            Card(
              colors = gamingGlassCardColors(),
              border = gamingAccentBorder(primaryColor = ElectricCyan, secondaryColor = BlazeAmber),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(36.dp))
                Text("এখনো কোনো ডায়মন্ড প্যাকেজ যোগ করা হয়নি", color = Color.White, style = MaterialTheme.typography.titleMedium)
              }
            }
          }
        } else {
          items(chunkedPackages, key = { row -> row.first().id }, contentType = { "diamond_pkg_row" }) { rowPkgs ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              rowPkgs.forEach { pkg ->
                DiamondPackageCard(
                  pkg = pkg,
                  isAdmin = isAdmin,
                  onOrderClick = { orderPackageTarget = pkg },
                  onEditClick = { editPackageTarget = pkg },
                  onDeleteClick = { viewModel.deleteDiamondPackage(pkg.id) },
                  modifier = Modifier.weight(1f),
                )
              }
              if (rowPkgs.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        }
      }
    }

    // Player's Own Orders Section
    item {
      GamingHudSectionHeader(
        title = if (isAdmin) "আমার নিজের অর্ডারসমূহ" else "আপনার ডায়মন্ড অর্ডারসমূহ",
        accentColor = BlazeAmber,
      )
    }

    when (val ordState = ordersState) {
      is UiState.Loading -> item { CircularProgressIndicator(color = ElectricCyan) }
      is UiState.Error -> item { ErrorStateCard(ordState.message) }
      is UiState.Success -> {
        val myOrders = ordState.data.filter { it.userId == viewModel.currentUserId }
        if (myOrders.isEmpty()) {
          item {
            Text(
              text = "এখনো কোনো ডায়মন্ড অর্ডার করেননি। উপরের যেকোনো প্যাকেজে ট্যাপ করে আপনার UID দিয়ে অর্ডার করুন!",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          items(myOrders, key = { it.id }) { order ->
            UserDiamondOrderCard(order)
          }
        }
      }
    }
  }

  val pkgToOrder = orderPackageTarget
  if (pkgToOrder != null) {
    PlaceDiamondOrderDialog(
      pkg = pkgToOrder,
      profile = profile,
      appSettings = appSettings,
      isBusy = isBusy,
      onNavigateToWallet = onNavigateToWallet,
      onShowToast = onShowToast,
      onDismiss = { orderPackageTarget = null },
      onSubmitOrder = { uid, ign, method, sender, trx ->
        viewModel.placeDiamondOrder(
          pkg = pkgToOrder,
          ffUid = uid,
          ffIgn = ign,
          paymentMethod = method,
          senderNumber = sender,
          trxId = trx,
        ) {
          orderPackageTarget = null
        }
      },
    )
  }

  if (showCreatePackageDialog || editPackageTarget != null) {
    CreateOrEditDiamondPackageDialog(
      existing = editPackageTarget,
      isBusy = isBusy,
      onDismiss = {
        showCreatePackageDialog = false
        editPackageTarget = null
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
          showCreatePackageDialog = false
          editPackageTarget = null
        }
      },
    )
  }

  val pendingAction = adminActionDialogState
  if (pendingAction != null) {
    AdminOrderActionDialog(
      order = pendingAction.first,
      targetStatus = pendingAction.second,
      isBusy = isBusy,
      onDismiss = { adminActionDialogState = null },
      onConfirm = { note ->
        viewModel.updateDiamondOrderStatus(pendingAction.first, pendingAction.second, note) {
          adminActionDialogState = null
        }
      },
    )
  }
}

@Composable
private fun DiamondPackageCard(
  pkg: DiamondPackage,
  isAdmin: Boolean,
  onOrderClick: () -> Unit,
  onEditClick: () -> Unit,
  onDeleteClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val offerBitmap = rememberOfferImageBitmap(pkg.imageBase64)
  Card(
    colors = CardDefaults.cardColors(
      containerColor = if (pkg.active) ObsidianSurface.copy(alpha = 0.84f) else ObsidianSurfaceVariant.copy(alpha = 0.56f),
    ),
    border = BorderStroke(
      width = 1.dp,
      color = if (!pkg.active) LiveCrimson.copy(alpha = 0.5f)
      else if (pkg.badgeText != null) BlazeAmber.copy(alpha = 0.7f)
      else ElectricCyan.copy(alpha = 0.45f),
    ),
    shape = RoundedCornerShape(16.dp),
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .clickable(enabled = pkg.active, onClick = onOrderClick)
      .testTag("diamond_pkg_${pkg.id}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (offerBitmap != null) {
        androidx.compose.foundation.Image(
          bitmap = offerBitmap,
          contentDescription = pkg.name,
          contentScale = androidx.compose.ui.layout.ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(78.dp)
            .clip(RoundedCornerShape(10.dp)),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(ElectricCyan.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Filled.Diamond, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
        }
        if (!pkg.active) {
          BadgeChip("স্টক আউট", LiveCrimson.copy(alpha = 0.18f), LiveCrimson)
        } else if (!pkg.badgeText.isNullOrBlank()) {
          BadgeChip(pkg.badgeText, BlazeAmber.copy(alpha = 0.2f), BlazeGold)
        }
      }

      Text(
        text = pkg.gameName.ifBlank { "Free Fire" },
        style = MaterialTheme.typography.labelSmall,
        color = BlazeAmber,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      Text(
        text = pkg.name,
        style = MaterialTheme.typography.titleSmall,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      val diamondLabel = buildString {
        if (pkg.category == "MEMBERSHIP") append("মেম্বারশিপ প্যাক")
        else append("${pkg.diamonds} 💎")
        if (pkg.bonusDiamonds > 0L) append(" + ${pkg.bonusDiamonds} বোনাস")
      }
      Text(
        text = diamondLabel,
        style = MaterialTheme.typography.labelSmall,
        color = ElectricCyan,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )

      if (!pkg.startDate.isNullOrBlank() || !pkg.endDate.isNullOrBlank()) {
        val dateText = listOfNotNull(pkg.startDate?.takeIf { it.isNotBlank() }, pkg.endDate?.takeIf { it.isNotBlank() }).joinToString(" → ")
        Text(
          text = "মেয়াদ: $dateText",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "৳${pkg.priceBdt}",
          style = MaterialTheme.typography.titleMedium,
          color = BlazeGold,
          fontWeight = FontWeight.Bold,
        )
        if (isAdmin) {
          Row {
            IconButton(onClick = onEditClick, modifier = Modifier.size(30.dp)) {
              Icon(Icons.Filled.Edit, contentDescription = "প্যাকেজ এডিট", tint = ElectricCyan, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onDeleteClick, modifier = Modifier.size(30.dp)) {
              Icon(Icons.Filled.DeleteOutline, contentDescription = "প্যাকেজ ডিলিট", tint = LiveCrimson, modifier = Modifier.size(16.dp))
            }
          }
        }
      }

      Button(
        onClick = onOrderClick,
        enabled = pkg.active,
        modifier = Modifier.fillMaxWidth().height(40.dp),
        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001C28)),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
      ) {
        Text(if (pkg.active) "অর্ডার করুন" else "স্টক নেই", fontWeight = FontWeight.Bold, maxLines = 1)
      }
    }
  }
}

@Composable
private fun AdminDiamondOrderCard(
  order: DiamondOrder,
  isBusy: Boolean,
  onCopyUid: () -> Unit,
  onCopyTrx: (String) -> Unit,
  onMarkProcessing: () -> Unit,
  onMarkCompleted: () -> Unit,
  onCancelOrder: () -> Unit,
) {
  val statusColor = when (order.status) {
    "APPROVED", "COMPLETED" -> VictoryGreen
    "REJECTED", "CANCELLED" -> LiveCrimson
    "PROCESSING" -> ElectricCyan
    else -> BlazeGold
  }
  val payTint = when (order.paymentMethod) {
    "BKASH" -> BkashMagenta
    "NAGAD" -> NagadOrange
    else -> VictoryGreen
  }

  Surface(
    color = ObsidianSurface,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
        Column(modifier = Modifier.weight(1f)) {
          Text("${order.packageName} • ৳${order.priceBdt}", style = MaterialTheme.typography.titleSmall, color = BlazeGold, fontWeight = FontWeight.Bold)
          Text("ক্রেতা: ${order.userName}${if (!order.ffIgn.isNullOrBlank()) " (${order.ffIgn})" else ""}", style = MaterialTheme.typography.bodySmall, color = Color.White)
        }
        BadgeChip(order.status, statusColor.copy(alpha = 0.16f), statusColor)
      }

      Surface(
        color = ElectricCyan.copy(alpha = 0.12f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("FF UID: ${order.ffUid}", style = MaterialTheme.typography.titleSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
          OutlinedButton(
            onClick = onCopyUid,
            modifier = Modifier.height(34.dp).testTag("copy_order_uid_${order.id}"),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
            border = BorderStroke(1.dp, ElectricCyan),
          ) {
            Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("UID কপি", color = ElectricCyan, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
          }
        }
      }

      if (order.paymentMethod == "WALLET") {
        Text("✅ ওয়ালেট পেইড (মালিকের ওয়ালেটে জমা)", style = MaterialTheme.typography.bodySmall, color = VictoryGreen)
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "${order.paymentMethod}: ${order.senderNumber ?: "-"} | TrxID: ${order.trxId ?: "-"}",
            style = MaterialTheme.typography.bodySmall,
            color = payTint,
            modifier = Modifier.weight(1f),
          )
          if (!order.trxId.isNullOrBlank()) {
            IconButton(onClick = { onCopyTrx(order.trxId) }, modifier = Modifier.size(28.dp)) {
              Icon(Icons.Filled.ContentCopy, contentDescription = "TrxID কপি", tint = payTint, modifier = Modifier.size(14.dp))
            }
          }
        }
      }

      if (!order.adminNote.isNullOrBlank()) {
        Text("নোট: ${order.adminNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }

      if (order.status == "PENDING" || order.status == "PROCESSING") {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          if (order.status == "PENDING") {
            OutlinedButton(
              onClick = onMarkProcessing,
              enabled = !isBusy,
              modifier = Modifier.weight(1f),
              contentPadding = PaddingValues(horizontal = 6.dp),
              border = BorderStroke(1.dp, ElectricCyan),
            ) {
              Icon(Icons.Filled.Sync, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
              Spacer(modifier = Modifier.width(3.dp))
              Text("প্রসেসিং", color = ElectricCyan, maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
          }
          OutlinedButton(
            onClick = onCancelOrder,
            enabled = !isBusy,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 6.dp),
            border = BorderStroke(1.dp, LiveCrimson),
          ) {
            Icon(Icons.Filled.Close, contentDescription = null, tint = LiveCrimson, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text("বাতিল", color = LiveCrimson, maxLines = 1, style = MaterialTheme.typography.labelSmall)
          }
          Button(
            onClick = onMarkCompleted,
            enabled = !isBusy,
            modifier = Modifier.weight(1.2f).testTag("complete_order_${order.id}"),
            contentPadding = PaddingValues(horizontal = 8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = VictoryGreen, contentColor = Color(0xFF002110)),
          ) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text("ডেলিভার্ড", fontWeight = FontWeight.Bold, maxLines = 1, style = MaterialTheme.typography.labelSmall)
          }
        }
      }
    }
  }
}

@Composable
private fun UserDiamondOrderCard(order: DiamondOrder) {
  val statusColor = when (order.status) {
    "APPROVED", "COMPLETED" -> VictoryGreen
    "REJECTED", "CANCELLED" -> LiveCrimson
    "PROCESSING" -> ElectricCyan
    else -> BlazeGold
  }
  val statusLabel = when (order.status) {
    "APPROVED" -> "অ্যাপ্রুভড ✅"
    "COMPLETED" -> "ডেলিভার্ড ✅"
    "REJECTED" -> if (order.refunded) "রিজেক্টেড (টাকা ফেরত) ↩️" else "রিজেক্টেড ❌"
    "CANCELLED" -> if (order.refunded) "বাতিল (টাকা ফেরত) ↩️" else "বাতিল ❌"
    "PROCESSING" -> "টপ-আপ চলছে ⚙️"
    else -> "অপেক্ষমাণ ⏳"
  }

  Card(
    colors = gamingGlassCardColors(),
    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("${order.packageName} • ৳${order.priceBdt}", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
          Text(
            text = "FF UID: ${order.ffUid} • পেমেন্ট: ${order.paymentMethod}",
            style = MaterialTheme.typography.bodySmall,
            color = ElectricCyan,
          )
        }
        BadgeChip(statusLabel, statusColor.copy(alpha = 0.16f), statusColor)
      }
      if (!order.trxId.isNullOrBlank()) {
        Text("TrxID: ${order.trxId} (${order.senderNumber ?: ""})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      if (!order.adminNote.isNullOrBlank()) {
        Text("অ্যাডমিন বার্তা: ${order.adminNote}", style = MaterialTheme.typography.bodySmall, color = BlazeGold)
      }
    }
  }
}
