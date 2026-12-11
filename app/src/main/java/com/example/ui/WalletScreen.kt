package com.example.ui

import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.DepositRequest
import com.example.data.OwnerWallet
import com.example.data.OwnerWalletTransaction
import com.example.data.ReferralCodeUtil
import com.example.data.ReferralRecord
import com.example.data.WalletTransaction
import com.example.data.WithdrawRequest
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

@Composable
fun WalletScreen(
  viewModel: TournamentViewModel,
  onShowToast: (String) -> Unit,
) {
  val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
  val appSettings by viewModel.appSettingsState.collectAsStateWithLifecycle()
  val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
  val userDepositsState by viewModel.userDepositsState.collectAsStateWithLifecycle()
  val adminDepositsState by viewModel.adminDepositsState.collectAsStateWithLifecycle()
  val userWithdrawsState by viewModel.userWithdrawsState.collectAsStateWithLifecycle()
  val adminWithdrawsState by viewModel.adminWithdrawsState.collectAsStateWithLifecycle()
  val userReferralsState by viewModel.userReferralsState.collectAsStateWithLifecycle()
  val ownerWallet by viewModel.ownerWalletState.collectAsStateWithLifecycle()
  val ownerTransactionsState by viewModel.ownerTransactionsState.collectAsStateWithLifecycle()
  val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
  val isSuperAdmin by viewModel.isSuperAdmin.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

  val profile = (profileState as? UiState.Success)?.data
  val clipboard = LocalClipboardManager.current
  val context = LocalContext.current
  val hasWithdrawPassword = !profile?.withdrawPassHash.isNullOrBlank()

  var walletMode by remember { mutableStateOf("ADD_MONEY") } // ADD_MONEY, WITHDRAW, REFER
  var selectedMethod by remember { mutableStateOf("BKASH") }
  var senderNumber by remember { mutableStateOf(profile?.phone ?: "") }
  var trxId by remember { mutableStateOf("") }
  var amountInput by remember { mutableStateOf("100") }

  var withdrawMethod by remember { mutableStateOf("BKASH") }
  var withdrawNumber by remember { mutableStateOf(profile?.phone ?: "") }
  var withdrawAmountInput by remember { mutableStateOf("100") }
  var withdrawPasswordInput by remember { mutableStateOf("") }
  var showWithdrawPass by remember { mutableStateOf(false) }

  var referCodeInput by remember { mutableStateOf("") }
  var showPasswordSetupDialog by remember { mutableStateOf(false) }
  var ownerPayoutDialogMode by remember { mutableStateOf<String?>(null) } // "TRANSFER" or "CASHOUT"
  var showAllOwnerTransactions by remember { mutableStateOf(false) }

  LaunchedEffect(profile?.phone) {
    val savedPhone = profile?.phone
    if (!savedPhone.isNullOrBlank()) {
      if (senderNumber.isBlank()) senderNumber = savedPhone
      if (withdrawNumber.isBlank()) withdrawNumber = savedPhone
    }
  }

  val targetNumber = if (selectedMethod == "BKASH") appSettings.bkashNumber else appSettings.nagadNumber
  val methodColor = if (selectedMethod == "BKASH") BkashMagenta else NagadOrange
  val withdrawColor = if (withdrawMethod == "BKASH") BkashMagenta else NagadOrange

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      GamingHudSectionHeader(
        title = "ই-স্পোর্টস গেমিং ওয়ালেট",
        subtitle = "অ্যাড মানি, প্রাইজ উইথড্র ও রেফারেল আয়",
        accentColor = BlazeGold,
      )
    }

    if (isSuperAdmin) {
      item {
        OwnerRevenueWalletCard(
          ownerWallet = ownerWallet,
          ownerTransactionsState = ownerTransactionsState,
          isBusy = isBusy,
          showAll = showAllOwnerTransactions,
          onToggleShowAll = { showAllOwnerTransactions = !showAllOwnerTransactions },
          onTransferToPersonal = { ownerPayoutDialogMode = "TRANSFER" },
          onCashOut = { ownerPayoutDialogMode = "CASHOUT" },
        )
      }
    }

    // Balance & Quick Actions Card with Free Fire Vault Artwork
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = ObsidianSurface.copy(alpha = 0.88f),
        border = gamingAccentBorder(primaryColor = BlazeGold, secondaryColor = ElectricCyan),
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
            alpha = 0.56f,
          )
          Box(
            modifier = Modifier
              .matchParentSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(
                    ObsidianBg.copy(alpha = 0.65f),
                    ObsidianBg.copy(alpha = 0.86f),
                    ObsidianBg.copy(alpha = 0.94f),
                  )
                )
              )
          )
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text("বর্তমান ব্যালেন্স", style = MaterialTheme.typography.bodySmall, color = Color(0xFFD5DFEF))
              Text(
                text = "৳${profile?.walletBalance ?: 0L}",
                style = MaterialTheme.typography.displaySmall,
                color = BlazeGold,
                fontWeight = FontWeight.Bold,
              )
            }
            Box(
              modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(BlazeAmber.copy(alpha = 0.2f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = BlazeGold, modifier = Modifier.size(26.dp))
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatBox("অ্যাড মানি", "৳${profile?.totalDeposited ?: 0L}", VictoryGreen, Modifier.weight(1f))
            StatBox("ম্যাচে খরচ", "৳${profile?.totalSpent ?: 0L}", ElectricCyan, Modifier.weight(1f))
            StatBox("উইথড্র", "৳${profile?.totalWithdrawn ?: 0L}", BlazeGold, Modifier.weight(1f))
          }

          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
              onClick = { walletMode = "ADD_MONEY" },
              modifier = Modifier.weight(1f).height(48.dp).testTag("wallet_mode_add_money"),
              colors = ButtonDefaults.buttonColors(
                containerColor = if (walletMode == "ADD_MONEY") VictoryGreen else ObsidianSurfaceVariant,
                contentColor = if (walletMode == "ADD_MONEY") Color(0xFF002110) else Color.White,
              ),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Filled.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("অ্যাড মানি", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
              onClick = { walletMode = "WITHDRAW" },
              modifier = Modifier.weight(1f).height(48.dp).testTag("wallet_mode_withdraw"),
              colors = ButtonDefaults.buttonColors(
                containerColor = if (walletMode == "WITHDRAW") BlazeAmber else ObsidianSurfaceVariant,
                contentColor = if (walletMode == "WITHDRAW") Color(0xFF1A0A00) else Color.White,
              ),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Filled.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("উইথড্র", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
              onClick = { walletMode = "REFER" },
              modifier = Modifier.weight(1f).height(48.dp).testTag("wallet_mode_refer"),
              colors = ButtonDefaults.buttonColors(
                containerColor = if (walletMode == "REFER") ElectricCyan else ObsidianSurfaceVariant,
                contentColor = if (walletMode == "REFER") Color(0xFF001C28) else Color.White,
              ),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                "রেফার ও আয় (৳${appSettings.referralBonusAmount})",
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            OutlinedButton(
              onClick = { showPasswordSetupDialog = true },
              modifier = Modifier.weight(1f).height(48.dp).testTag("manage_withdraw_password_button"),
              border = BorderStroke(1.dp, if (hasWithdrawPassword) ElectricCyan.copy(alpha = 0.65f) else BlazeAmber),
              shape = RoundedCornerShape(12.dp),
            ) {
              Icon(
                imageVector = if (hasWithdrawPassword) Icons.Filled.Lock else Icons.Filled.Key,
                contentDescription = null,
                tint = if (hasWithdrawPassword) ElectricCyan else BlazeGold,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = if (hasWithdrawPassword) "পাসওয়ার্ড বদলান" else "পাসওয়ার্ড সেট",
                color = if (hasWithdrawPassword) ElectricCyan else BlazeGold,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
      }
    }

    // Admin Pending Queues (Add Money & Withdraw)
    if (isAdmin) {
      val pendingDeposits = ((adminDepositsState as? UiState.Success)?.data ?: emptyList()).filter { it.status == "PENDING" }
      if (pendingDeposits.isNotEmpty()) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCardElevated),
            border = BorderStroke(1.dp, VictoryGreen),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "অ্যাড মানি অনুমোদন (${pendingDeposits.size}টি অপেক্ষমাণ)",
                style = MaterialTheme.typography.titleMedium,
                color = VictoryGreen,
              )
              pendingDeposits.forEach { req ->
                AdminDepositApprovalCard(
                  request = req,
                  isBusy = isBusy,
                  onApprove = { viewModel.handleDepositDecision(req, approve = true) },
                  onReject = { viewModel.handleDepositDecision(req, approve = false) },
                )
              }
            }
          }
        }
      }

      val pendingWithdraws = ((adminWithdrawsState as? UiState.Success)?.data ?: emptyList()).filter { it.status == "PENDING" }
      if (pendingWithdraws.isNotEmpty()) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCardElevated),
            border = BorderStroke(1.dp, BlazeAmber),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "উইথড্র পেমেন্ট অনুমোদন (${pendingWithdraws.size}টি অপেক্ষমাণ)",
                style = MaterialTheme.typography.titleMedium,
                color = BlazeGold,
              )
              pendingWithdraws.forEach { req ->
                AdminWithdrawApprovalCard(
                  request = req,
                  isBusy = isBusy,
                  onApprove = { viewModel.handleWithdrawDecision(req, approve = true) },
                  onReject = { viewModel.handleWithdrawDecision(req, approve = false) },
                )
              }
            }
          }
        }
      }
    }

    if (walletMode == "ADD_MONEY") {
      // Add Money Form
      item {
        Card(
          colors = gamingGlassCardColors(),
          border = BorderStroke(1.dp, methodColor.copy(alpha = 0.6f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("অ্যাড মানি (bKash / Nagad)", style = MaterialTheme.typography.titleLarge, color = Color.White)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              PaymentMethodCard(
                name = "bKash (বিকাশ)",
                selected = selectedMethod == "BKASH",
                accent = BkashMagenta,
                onClick = { selectedMethod = "BKASH" },
                modifier = Modifier.weight(1f).testTag("select_bkash_button"),
              )
              PaymentMethodCard(
                name = "Nagad (নগদ)",
                selected = selectedMethod == "NAGAD",
                accent = NagadOrange,
                onClick = { selectedMethod = "NAGAD" },
                modifier = Modifier.weight(1f).testTag("select_nagad_button"),
              )
            }

            Surface(
              color = methodColor.copy(alpha = 0.14f),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, methodColor.copy(alpha = 0.45f)),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = "১. নিচের Personal নম্বরে Send Money করুন:",
                  style = MaterialTheme.typography.labelLarge,
                  color = Color.White,
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "$targetNumber (${if (selectedMethod == "BKASH") "bKash" else "Nagad"} Personal)",
                    style = MaterialTheme.typography.titleMedium,
                    color = methodColor,
                    fontWeight = FontWeight.Bold,
                  )
                  IconButton(onClick = {
                    clipboard.setText(AnnotatedString(targetNumber.replace("-", "")))
                    onShowToast("নম্বর কপি হয়েছে!")
                  }) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "নম্বর কপি করুন", tint = Color.White)
                  }
                }
                Text(
                  text = "২. টাকা পাঠানোর পর আপনার নম্বর, পরিমাণ ও TrxID নিচে জমা দিলে অ্যাডমিন যাচাই করে অ্যাড মানি করে দেবেন।",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(listOf("50", "100", "200", "500", "1000")) { amt ->
                FilterChip(
                  selected = amountInput == amt,
                  onClick = { amountInput = amt },
                  label = { Text("৳$amt") },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = methodColor,
                    selectedLabelColor = Color.White,
                  ),
                )
              }
            }

            OutlinedTextField(
              value = amountInput,
              onValueChange = { amountInput = it.filter(Char::isDigit) },
              label = { Text("অ্যাড মানি পরিমাণ (৳)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("deposit_amount_input"),
            )

            OutlinedTextField(
              value = senderNumber,
              onValueChange = { senderNumber = it },
              label = { Text("যে নম্বর থেকে টাকা পাঠিয়েছেন") },
              placeholder = { Text("017XXXXXXXX") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("deposit_sender_input"),
            )

            OutlinedTextField(
              value = trxId,
              onValueChange = { trxId = it },
              label = { Text("Transaction ID (TrxID)") },
              placeholder = { Text("যেমন: BKH8A91X20") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("deposit_trx_input"),
            )

            val parsedAmt = amountInput.toLongOrNull() ?: 0L
            Button(
              onClick = {
                viewModel.submitDeposit(
                  method = selectedMethod,
                  senderNumber = senderNumber,
                  trxId = trxId,
                  amount = parsedAmt,
                )
                trxId = ""
              },
              enabled = !isBusy && parsedAmt in 10..100000 && senderNumber.trim().length >= 10 && trxId.trim().length >= 4,
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("submit_deposit_button"),
              colors = ButtonDefaults.buttonColors(containerColor = methodColor, contentColor = Color.White),
            ) {
              if (isBusy) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
              } else {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("অ্যাড মানি অনুরোধ পাঠান", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      item {
        Text("আপনার অ্যাড মানি অনুরোধসমূহ", style = MaterialTheme.typography.titleMedium, color = Color.White)
      }

      when (val depState = userDepositsState) {
        is UiState.Loading -> item { CircularProgressIndicator(color = BlazeAmber) }
        is UiState.Error -> item { ErrorStateCard(depState.message) }
        is UiState.Success -> {
          if (depState.data.isEmpty()) {
            item {
              Text(
                text = "এখনো কোনো অ্যাড মানি অনুরোধ নেই।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            items(depState.data, key = { it.id }) { req ->
              DepositRequestCard(req)
            }
          }
        }
      }
    } else if (walletMode == "REFER") {
      // Referral Program UI
      val myCode = profile?.referralCode?.takeIf { it.isNotBlank() }
        ?: ReferralCodeUtil.generateForUser(viewModel.currentUserId)
      val referBonus = appSettings.referralBonusAmount.coerceIn(0L, 500L)
      val welcomeBonus = if (referBonus >= 10L) 10L else referBonus

      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = ObsidianCardElevated),
          border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = ElectricCyan)
                Text("রেফার করুন ও বোনাস আয় করুন!", style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
              }
              BadgeChip("৳$referBonus / রেফার", VictoryGreen.copy(alpha = 0.16f), VictoryGreen)
            }

            Text(
              text = "বন্ধুকে আপনার রেফার কোড দিন। সে কোড ব্যবহার করলে আপনি পাবেন ৳$referBonus এবং আপনার বন্ধু পাবে ৳$welcomeBonus ওয়েলকাম বোনাস!",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
              color = ElectricCyan.copy(alpha = 0.12f),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column {
                  Text("আপনার রেফার কোড", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                  Text(
                    text = myCode,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  IconButton(
                    onClick = {
                      clipboard.setText(AnnotatedString(myCode))
                      onShowToast("রেফার কোড $myCode কপি হয়েছে!")
                    },
                    modifier = Modifier.testTag("copy_refer_code_button"),
                  ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "রেফার কোড কপি করুন", tint = Color.White)
                  }
                  IconButton(
                    onClick = {
                      val shareMsg =
                        "RTY TOUR BD ফ্রি ফায়ার টুর্নামেন্টে জয়েন করুন! আমার রেফার কোড '$myCode' ব্যবহার করলে সাথে সাথে ৳$welcomeBonus ওয়ালেট বোনাস পাবেন।"
                      val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareMsg)
                      }
                      context.startActivity(Intent.createChooser(intent, "রেফার কোড শেয়ার করুন"))
                    },
                    modifier = Modifier.testTag("share_refer_code_button"),
                  ) {
                    Icon(Icons.Filled.Share, contentDescription = "রেফার কোড শেয়ার করুন", tint = ElectricCyan)
                  }
                }
              }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              StatBox("মোট রেফার", "${profile?.referralCount ?: 0L} জন", ElectricCyan, Modifier.weight(1f))
              StatBox("মোট রেফার আয়", "৳${profile?.referralEarnings ?: 0L}", VictoryGreen, Modifier.weight(1f))
            }
          }
        }
      }

      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = ObsidianSurface.copy(alpha = 0.9f)),
          border = BorderStroke(1.dp, ObsidianOutline),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Filled.GroupAdd, contentDescription = null, tint = BlazeGold)
              Text("বন্ধুর রেফার কোড ব্যবহার করুন", style = MaterialTheme.typography.titleMedium, color = BlazeGold)
            }
            val alreadyReferred = !profile?.referredByUserId.isNullOrBlank()
            if (alreadyReferred) {
              Surface(
                color = VictoryGreen.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, VictoryGreen.copy(alpha = 0.5f)),
              ) {
                Text(
                  text = "✅ আপনি ইতিমধ্যেই '${profile?.referredByCode ?: ""}' রেফার কোড ব্যবহার করে বোনাস পেয়েছেন।",
                  style = MaterialTheme.typography.bodySmall,
                  color = VictoryGreen,
                  modifier = Modifier.padding(12.dp),
                )
              }
            } else {
              OutlinedTextField(
                value = referCodeInput,
                onValueChange = { referCodeInput = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' } },
                label = { Text("বন্ধুর রেফার কোড লিখুন (যেমন: RTY12AB34)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("refer_code_input"),
              )
              Button(
                onClick = {
                  viewModel.claimReferralCode(referCodeInput) {
                    referCodeInput = ""
                  }
                },
                enabled = !isBusy && referCodeInput.trim().length >= 4,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("claim_refer_code_button"),
                colors = ButtonDefaults.buttonColors(containerColor = VictoryGreen, contentColor = Color(0xFF002110)),
              ) {
                if (isBusy) {
                  CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color(0xFF002110), strokeWidth = 2.dp)
                } else {
                  Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text("রেফার বোনাস নিন", fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }

      item {
        Text("আপনার রেফার করা বন্ধুরা", style = MaterialTheme.typography.titleMedium, color = Color.White)
      }

      when (val refState = userReferralsState) {
        is UiState.Loading -> item { CircularProgressIndicator(color = ElectricCyan) }
        is UiState.Error -> item { ErrorStateCard(refState.message) }
        is UiState.Success -> {
          if (refState.data.isEmpty()) {
            item {
              Text(
                text = "এখনো কেউ আপনার রেফার কোড ব্যবহার করেনি। কোড শেয়ার করে বোনাস আয় শুরু করুন!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            items(refState.data, key = { it.id }) { rec ->
              ReferralRecordCard(rec)
            }
          }
        }
      }
    } else {
      // Withdraw Section (Password-Protected)
      if (!hasWithdrawPassword) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = ObsidianCardElevated),
            border = BorderStroke(1.dp, BlazeAmber),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Key, contentDescription = null, tint = BlazeGold)
                Text("আগে আপনার উইথড্র পাসওয়ার্ড সেট করুন", style = MaterialTheme.typography.titleMedium, color = BlazeGold)
              }
              Text(
                text = "আপনার ওয়ালেটের নিরাপত্তার জন্য টাকা তোলার আগে নিজের ৪-২০ অক্ষরের একটি গোপন উইথড্র পাসওয়ার্ড সেট করে নিন।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Button(
                onClick = { showPasswordSetupDialog = true },
                modifier = Modifier.fillMaxWidth().testTag("inline_set_withdraw_password_button"),
                colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
              ) {
                Text("এখনই উইথড্র পাসওয়ার্ড সেট করুন", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      item {
        Card(
          colors = gamingGlassCardColors(),
          border = BorderStroke(1.dp, withdrawColor.copy(alpha = 0.6f)),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("টাকা উইথড্র করুন (পাসওয়ার্ড সুরক্ষিত)", style = MaterialTheme.typography.titleLarge, color = Color.White)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              PaymentMethodCard(
                name = "bKash (বিকাশ)",
                selected = withdrawMethod == "BKASH",
                accent = BkashMagenta,
                onClick = { withdrawMethod = "BKASH" },
                modifier = Modifier.weight(1f),
              )
              PaymentMethodCard(
                name = "Nagad (নগদ)",
                selected = withdrawMethod == "NAGAD",
                accent = NagadOrange,
                onClick = { withdrawMethod = "NAGAD" },
                modifier = Modifier.weight(1f),
              )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(listOf("50", "100", "200", "500", "1000")) { amt ->
                FilterChip(
                  selected = withdrawAmountInput == amt,
                  onClick = { withdrawAmountInput = amt },
                  label = { Text("৳$amt") },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = withdrawColor,
                    selectedLabelColor = Color.White,
                  ),
                )
              }
            }

            OutlinedTextField(
              value = withdrawAmountInput,
              onValueChange = { withdrawAmountInput = it.filter(Char::isDigit) },
              label = { Text("উইথড্র পরিমাণ (সর্বনিম্ন ৳৫০)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("withdraw_amount_input"),
            )

            OutlinedTextField(
              value = withdrawNumber,
              onValueChange = { withdrawNumber = it },
              label = { Text("আপনার Personal বিকাশ/নগদ নম্বর") },
              placeholder = { Text("017XXXXXXXX") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("withdraw_number_input"),
            )

            OutlinedTextField(
              value = withdrawPasswordInput,
              onValueChange = { withdrawPasswordInput = it },
              label = { Text("আপনার উইথড্র পাসওয়ার্ড দিন") },
              placeholder = { Text("সেট করা পাসওয়ার্ড লিখুন") },
              leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = BlazeGold) },
              trailingIcon = {
                IconButton(onClick = { showWithdrawPass = !showWithdrawPass }) {
                  Icon(
                    imageVector = if (showWithdrawPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (showWithdrawPass) "লুকান" else "দেখুন",
                  )
                }
              },
              visualTransformation = if (showWithdrawPass) VisualTransformation.None else PasswordVisualTransformation(),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("withdraw_password_input"),
            )

            val parsedWithdrawAmt = withdrawAmountInput.toLongOrNull() ?: 0L
            val balance = profile?.walletBalance ?: 0L
            val canWithdraw =
              !isBusy &&
                hasWithdrawPassword &&
                parsedWithdrawAmt in 50..50000 &&
                parsedWithdrawAmt <= balance &&
                withdrawNumber.trim().count(Char::isDigit) in 10..15 &&
                withdrawPasswordInput.trim().length in 4..20

            if (parsedWithdrawAmt > balance && parsedWithdrawAmt >= 50) {
              Text(
                text = "পর্যাপ্ত ব্যালেন্স নেই (বর্তমান ব্যালেন্স: ৳$balance)",
                style = MaterialTheme.typography.bodySmall,
                color = LiveCrimson,
              )
            }

            Button(
              onClick = {
                viewModel.submitWithdraw(
                  method = withdrawMethod,
                  receiverNumber = withdrawNumber,
                  amount = parsedWithdrawAmt,
                  withdrawPassword = withdrawPasswordInput,
                ) {
                  withdrawPasswordInput = ""
                }
              },
              enabled = canWithdraw,
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("submit_withdraw_button"),
              colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
            ) {
              if (isBusy) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color(0xFF1A0A00), strokeWidth = 2.dp)
              } else {
                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("পাসওয়ার্ড দিয়ে উইথড্র করুন", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      item {
        Text("আপনার উইথড্র অনুরোধসমূহ", style = MaterialTheme.typography.titleMedium, color = Color.White)
      }

      when (val wState = userWithdrawsState) {
        is UiState.Loading -> item { CircularProgressIndicator(color = BlazeAmber) }
        is UiState.Error -> item { ErrorStateCard(wState.message) }
        is UiState.Success -> {
          if (wState.data.isEmpty()) {
            item {
              Text(
                text = "এখনো কোনো উইথড্র অনুরোধ নেই।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            items(wState.data, key = { it.id }) { req ->
              WithdrawRequestCard(req)
            }
          }
        }
      }
    }

    // Transaction Ledger
    item {
      Text("ওয়ালেট লেনদেনের ইতিহাস", style = MaterialTheme.typography.titleMedium, color = Color.White)
    }

    when (val txState = transactionsState) {
      is UiState.Loading -> item { CircularProgressIndicator(color = BlazeAmber) }
      is UiState.Error -> item { ErrorStateCard(txState.message) }
      is UiState.Success -> {
        if (txState.data.isEmpty()) {
          item {
            Text(
              text = "কোনো লেনদেন পাওয়া যায়নি।",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          items(txState.data, key = { it.id }) { tx ->
            TransactionRowCard(tx)
          }
        }
      }
    }
  }

  if (showPasswordSetupDialog) {
    WithdrawPasswordDialog(
      hasExistingPassword = hasWithdrawPassword,
      isBusy = isBusy,
      onDismiss = { showPasswordSetupDialog = false },
      onSave = { currentPass, newPass ->
        viewModel.saveWithdrawPassword(currentPass, newPass) {
          showPasswordSetupDialog = false
        }
      },
    )
  }

  val activeOwnerDialog = ownerPayoutDialogMode
  if (activeOwnerDialog != null && isSuperAdmin) {
    OwnerWalletPayoutDialog(
      transferToPersonal = activeOwnerDialog == "TRANSFER",
      availableBalance = ownerWallet.walletBalance,
      defaultPhone = profile?.phone ?: appSettings.bkashNumber.replace("-", ""),
      isBusy = isBusy,
      onDismiss = { ownerPayoutDialogMode = null },
      onConfirm = { amount, method, noteOrNumber, transferToPersonal ->
        viewModel.withdrawOwnerWallet(amount, method, noteOrNumber, transferToPersonal) {
          ownerPayoutDialogMode = null
        }
      },
    )
  }
}

@Composable
fun WithdrawPasswordDialog(
  hasExistingPassword: Boolean,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSave: (String?, String) -> Unit,
) {
  var currentPass by remember { mutableStateOf("") }
  var newPass by remember { mutableStateOf("") }
  var confirmPass by remember { mutableStateOf("") }
  var showPasswords by remember { mutableStateOf(false) }

  val matches = newPass.trim().length in 4..20 && newPass.trim() == confirmPass.trim()
  val validCurrent = !hasExistingPassword || currentPass.trim().length in 4..20

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = {
      Text(
        text = if (hasExistingPassword) "উইথড্র পাসওয়ার্ড পরিবর্তন" else "নতুন উইথড্র পাসওয়ার্ড সেট করুন",
        color = BlazeGold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "টাকা উইথড্র করার সময় নিরাপত্তা যাচাইয়ের জন্য এই পাসওয়ার্ডটি প্রয়োজন হবে। পাসওয়ার্ডটি ৪ থেকে ২০ অক্ষরের মধ্যে রাখুন।",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (hasExistingPassword) {
          OutlinedTextField(
            value = currentPass,
            onValueChange = { currentPass = it },
            label = { Text("বর্তমান উইথড্র পাসওয়ার্ড") },
            visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("current_withdraw_pass_input"),
          )
        }
        OutlinedTextField(
          value = newPass,
          onValueChange = { newPass = it },
          label = { Text("নতুন উইথড্র পাসওয়ার্ড") },
          visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("new_withdraw_pass_input"),
        )
        OutlinedTextField(
          value = confirmPass,
          onValueChange = { confirmPass = it },
          label = { Text("পাসওয়ার্ড আবার লিখুন (Confirm)") },
          visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
          trailingIcon = {
            IconButton(onClick = { showPasswords = !showPasswords }) {
              Icon(
                imageVector = if (showPasswords) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription = if (showPasswords) "লুকান" else "দেখুন",
              )
            }
          },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("confirm_withdraw_pass_input"),
        )
        if (confirmPass.isNotEmpty() && newPass.trim() != confirmPass.trim()) {
          Text("দুইটি পাসওয়ার্ড মিলছে না!", style = MaterialTheme.typography.bodySmall, color = LiveCrimson)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(if (hasExistingPassword) currentPass else null, newPass) },
        enabled = !isBusy && matches && validCurrent,
        colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
        modifier = Modifier.testTag("save_withdraw_password_button"),
      ) {
        Text("পাসওয়ার্ড সেভ করুন", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
private fun PaymentMethodCard(
  name: String,
  selected: Boolean,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = if (selected) accent.copy(alpha = 0.2f) else ObsidianSurfaceVariant,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else ObsidianOutline),
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick),
  ) {
    Box(
      modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = name,
        style = MaterialTheme.typography.titleSmall,
        color = if (selected) accent else Color.White,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
private fun AdminDepositApprovalCard(
  request: DepositRequest,
  isBusy: Boolean,
  onApprove: () -> Unit,
  onReject: () -> Unit,
) {
  val accent = if (request.method == "BKASH") BkashMagenta else NagadOrange
  Surface(
    color = ObsidianSurface,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, ObsidianOutline),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column(modifier = Modifier.weight(1f)) {
          Text("${request.userName} • ${request.method} (Add Money)", style = MaterialTheme.typography.titleSmall, color = accent)
          Text("নম্বর: ${request.senderNumber} | TrxID: ${request.trxId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("৳${request.amount}", style = MaterialTheme.typography.titleMedium, color = VictoryGreen, fontWeight = FontWeight.Bold)
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = onReject,
          enabled = !isBusy,
          modifier = Modifier.weight(1f),
          border = BorderStroke(1.dp, LiveCrimson),
        ) {
          Icon(Icons.Filled.Close, contentDescription = null, tint = LiveCrimson, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("বাতিল", color = LiveCrimson)
        }
        Button(
          onClick = onApprove,
          enabled = !isBusy,
          modifier = Modifier.weight(1f),
          colors = ButtonDefaults.buttonColors(containerColor = VictoryGreen, contentColor = Color(0xFF002110)),
        ) {
          Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("অনুমোদন", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun AdminWithdrawApprovalCard(
  request: WithdrawRequest,
  isBusy: Boolean,
  onApprove: () -> Unit,
  onReject: () -> Unit,
) {
  val accent = if (request.method == "BKASH") BkashMagenta else NagadOrange
  Surface(
    color = ObsidianSurface,
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, ObsidianOutline),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column(modifier = Modifier.weight(1f)) {
          Text("${request.userName} • ${request.method} (Withdraw)", style = MaterialTheme.typography.titleSmall, color = accent)
          Text("প্রাপক নম্বর: ${request.receiverNumber}", style = MaterialTheme.typography.bodySmall, color = Color.White)
        }
        Text("৳${request.amount}", style = MaterialTheme.typography.titleMedium, color = BlazeGold, fontWeight = FontWeight.Bold)
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = onReject,
          enabled = !isBusy,
          modifier = Modifier.weight(1f),
          border = BorderStroke(1.dp, LiveCrimson),
        ) {
          Icon(Icons.Filled.Close, contentDescription = null, tint = LiveCrimson, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("বাতিল ও ফেরত", color = LiveCrimson)
        }
        Button(
          onClick = onApprove,
          enabled = !isBusy,
          modifier = Modifier.weight(1f),
          colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
        ) {
          Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("পেমেন্ট সম্পন্ন", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun DepositRequestCard(req: DepositRequest) {
  val statusColor =
    when (req.status) {
      "APPROVED" -> VictoryGreen
      "REJECTED" -> LiveCrimson
      else -> BlazeGold
    }
  val statusText =
    when (req.status) {
      "APPROVED" -> "অনুমোদিত ✅"
      "REJECTED" -> "বাতিল ❌"
      else -> "অপেক্ষমাণ ⏳"
    }

  Card(
    colors = gamingGlassCardColors(),
    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("${req.method} অ্যাড মানি • ৳${req.amount}", style = MaterialTheme.typography.titleSmall, color = Color.White)
        Text("TrxID: ${req.trxId} | ${req.senderNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      BadgeChip(statusText, statusColor.copy(alpha = 0.16f), statusColor)
    }
  }
}

@Composable
private fun WithdrawRequestCard(req: WithdrawRequest) {
  val statusColor =
    when (req.status) {
      "APPROVED" -> VictoryGreen
      "REJECTED" -> LiveCrimson
      else -> BlazeGold
    }
  val statusText =
    when (req.status) {
      "APPROVED" -> "পেমেন্ট সম্পন্ন ✅"
      "REJECTED" -> "বাতিল (ফেরত) ↩️"
      else -> "অপেক্ষমাণ ⏳"
    }

  Card(
    colors = gamingGlassCardColors(),
    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("${req.method} উইথড্র • ৳${req.amount}", style = MaterialTheme.typography.titleSmall, color = Color.White)
        Text("নম্বর: ${req.receiverNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      BadgeChip(statusText, statusColor.copy(alpha = 0.16f), statusColor)
    }
  }
}

@Composable
private fun OwnerRevenueWalletCard(
  ownerWallet: OwnerWallet,
  ownerTransactionsState: UiState<List<OwnerWalletTransaction>>,
  isBusy: Boolean,
  showAll: Boolean,
  onToggleShowAll: () -> Unit,
  onTransferToPersonal: () -> Unit,
  onCashOut: () -> Unit,
) {
  val txList = (ownerTransactionsState as? UiState.Success)?.data ?: emptyList()
  val visibleTx = if (showAll) txList.take(20) else txList.take(4)

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("owner_wallet_card"),
    shape = RoundedCornerShape(22.dp),
    color = ObsidianSurface.copy(alpha = 0.90f),
    border = gamingAccentBorder(primaryColor = BlazeGold, secondaryColor = BlazeAmber),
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
        alpha = 0.42f,
      )
      Box(
        modifier = Modifier
          .matchParentSize()
          .background(
            Brush.linearGradient(
              colors = listOf(
                Color(0xFF332000).copy(alpha = 0.88f),
                ObsidianBg.copy(alpha = 0.86f),
                ObsidianCardElevated.copy(alpha = 0.92f),
              )
            )
          )
      )
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = BlazeGold, modifier = Modifier.size(20.dp))
            Text("মালিকের ম্যাচ আয় ওয়ালেট", style = MaterialTheme.typography.titleMedium, color = BlazeGold, fontWeight = FontWeight.Bold)
          }
          Text(
            text = "ম্যাচ রেজিস্ট্রেশন ও ওয়ালেট-পেইড ডায়মন্ড টপ-আপের আয় সরাসরি এখানে জমা হয়।",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFEBD9B4),
          )
        }
        BadgeChip("OWNER WALLET", BlazeGold.copy(alpha = 0.2f), BlazeGold)
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("মালিকের বর্তমান ব্যালেন্স", style = MaterialTheme.typography.labelSmall, color = Color(0xFFEBD9B4))
          Text(
            text = "৳${ownerWallet.walletBalance}",
            style = MaterialTheme.typography.displaySmall,
            color = BlazeGold,
            fontWeight = FontWeight.Bold,
          )
        }
        Icon(Icons.Filled.TrendingUp, contentDescription = null, tint = VictoryGreen, modifier = Modifier.size(32.dp))
      }

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatBox("মোট ম্যাচ আয়", "৳${ownerWallet.totalCollected}", VictoryGreen, Modifier.weight(1f))
        StatBox("মোট উত্তোলিত", "৳${ownerWallet.totalWithdrawn}", ElectricCyan, Modifier.weight(1f))
      }

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
          onClick = onTransferToPersonal,
          enabled = !isBusy && ownerWallet.walletBalance >= 10L,
          modifier = Modifier.weight(1f).height(48.dp).testTag("owner_transfer_personal_button"),
          colors = ButtonDefaults.buttonColors(containerColor = VictoryGreen, contentColor = Color(0xFF002110)),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(5.dp))
          Text("নিজের ওয়ালেটে নিন", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Button(
          onClick = onCashOut,
          enabled = !isBusy && ownerWallet.walletBalance >= 10L,
          modifier = Modifier.weight(1f).height(48.dp).testTag("owner_cashout_button"),
          colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(Icons.Filled.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(5.dp))
          Text("ক্যাশ-আউট", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      if (visibleTx.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("সাম্প্রতিক আয় ও উত্তোলন", style = MaterialTheme.typography.labelLarge, color = Color.White)
            if (txList.size > 4) {
              TextButton(onClick = onToggleShowAll) {
                Text(if (showAll) "কম দেখুন" else "সব দেখুন (${txList.size})", color = BlazeGold)
              }
            }
          }
          visibleTx.forEach { otx ->
            val isCollected = otx.type == "ENTRY_FEE_COLLECTED" || otx.type == "DIAMOND_ORDER_COLLECTED"
            val rowTint = if (isCollected) VictoryGreen else BlazeGold
            val prefix = if (isCollected) "+" else "-"
            Surface(
              color = ObsidianSurface.copy(alpha = 0.85f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, ObsidianOutline),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = otx.title.ifBlank { "ম্যাচ রেজিস্ট্রেশন আয়" },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  val refTag = when {
                    !otx.matchId.isNullOrBlank() -> " • Match: ${otx.matchId.take(10)}"
                    !otx.orderId.isNullOrBlank() -> " • TopUp: ${otx.orderId.take(10)}"
                    else -> ""
                  }
                  Text(
                    text = "${otx.method}$refTag",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = "$prefix৳${otx.amount}",
                  style = MaterialTheme.typography.titleSmall,
                  color = rowTint,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      } else {
        Text(
          text = "প্লেয়াররা ম্যাচে জয়েন করলে প্রতিটি এন্ট্রি ফি অটোমেটিক এখানে দেখা যাবে।",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      }
    }
  }
}

@Composable
private fun OwnerWalletPayoutDialog(
  transferToPersonal: Boolean,
  availableBalance: Long,
  defaultPhone: String,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (Long, String, String, Boolean) -> Unit,
) {
  var amountText by remember { mutableStateOf(availableBalance.coerceAtLeast(10L).toString()) }
  var method by remember { mutableStateOf("BKASH") }
  var phoneOrNote by remember { mutableStateOf(if (transferToPersonal) "ব্যক্তিগত ওয়ালেটে ট্রান্সফার" else defaultPhone) }
  val parsedAmt = amountText.toLongOrNull() ?: 0L

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = {
      Text(
        text = if (transferToPersonal) "নিজের প্লেয়ার ওয়ালেটে নিন" else "মালিকের আয় ক্যাশ-আউট",
        color = BlazeGold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "মালিকের ওয়ালেট ব্যালেন্স: ৳$availableBalance (সর্বনিম্ন ৳১০)",
          style = MaterialTheme.typography.bodySmall,
          color = VictoryGreen,
        )
        if (!transferToPersonal) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = method == "BKASH",
              onClick = { method = "BKASH" },
              label = { Text("bKash") },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BkashMagenta, selectedLabelColor = Color.White),
            )
            FilterChip(
              selected = method == "NAGAD",
              onClick = { method = "NAGAD" },
              label = { Text("Nagad") },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NagadOrange, selectedLabelColor = Color.White),
            )
          }
        }
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it.filter(Char::isDigit) },
          label = { Text("উত্তোলনের পরিমাণ (৳)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("owner_payout_amount_input"),
        )
        OutlinedTextField(
          value = phoneOrNote,
          onValueChange = { phoneOrNote = it },
          label = { Text(if (transferToPersonal) "নোট (ঐচ্ছিক)" else "আপনার বিকাশ/নগদ নম্বর") },
          keyboardOptions = KeyboardOptions(keyboardType = if (transferToPersonal) KeyboardType.Text else KeyboardType.Phone),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("owner_payout_note_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onConfirm(
            parsedAmt,
            if (transferToPersonal) "WALLET" else method,
            phoneOrNote,
            transferToPersonal,
          )
        },
        enabled = !isBusy && parsedAmt in 10..availableBalance && (transferToPersonal || phoneOrNote.trim().count(Char::isDigit) >= 10),
        colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
        modifier = Modifier.testTag("confirm_owner_payout_button"),
      ) {
        Text("নিশ্চিত করুন", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
private fun ReferralRecordCard(rec: ReferralRecord) {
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
      Column(modifier = Modifier.weight(1f)) {
        Text(rec.referredName.ifBlank { "Player" }, style = MaterialTheme.typography.titleSmall, color = Color.White)
        Text("কোড: ${rec.code} • সফল রেফারেল", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      BadgeChip("+৳${rec.bonusAmount}", VictoryGreen.copy(alpha = 0.16f), VictoryGreen)
    }
  }
}

@Composable
private fun TransactionRowCard(tx: WalletTransaction) {
  val isCredit =
    tx.type == "DEPOSIT" ||
      tx.type == "PRIZE" ||
      tx.type == "WITHDRAW_REFUND" ||
      tx.type == "REFERRAL_BONUS" ||
      tx.type == "OWNER_PAYOUT" ||
      tx.type == "DIAMOND_REFUND" ||
      tx.type == "MATCH_REFUND"
  val tint = if (isCredit) VictoryGreen else LiveCrimson
  val prefix = if (isCredit) "+" else "-"

  Card(
    colors = gamingGlassCardColors(),
    border = BorderStroke(1.dp, ObsidianOutline),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isCredit) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
          contentDescription = null,
          tint = tint,
          modifier = Modifier.size(20.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(tx.title, style = MaterialTheme.typography.titleSmall, color = Color.White)
        Text("${tx.method}${if (!tx.referenceId.isNullOrBlank()) " • ${tx.referenceId}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      Text(
        text = "$prefix৳${tx.amount}",
        style = MaterialTheme.typography.titleMedium,
        color = tint,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}
