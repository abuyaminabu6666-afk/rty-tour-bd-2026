package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.DiamondOrder
import com.example.data.DiamondPackage
import com.example.data.UserProfile
import com.example.ui.theme.BkashMagenta
import com.example.ui.theme.BlazeAmber
import com.example.ui.theme.BlazeGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.VictoryGreen
import kotlinx.coroutines.launch

@Composable
fun PlaceDiamondOrderDialog(
  pkg: DiamondPackage,
  profile: UserProfile?,
  appSettings: AppSettings,
  isBusy: Boolean,
  onNavigateToWallet: () -> Unit,
  onShowToast: (String) -> Unit,
  onDismiss: () -> Unit,
  onSubmitOrder: (
    ffUid: String,
    ffIgn: String?,
    paymentMethod: String,
    senderNumber: String?,
    trxId: String?,
  ) -> Unit,
) {
  val clipboard = LocalClipboardManager.current
  var ffUid by remember { mutableStateOf(profile?.ffUid?.filter(Char::isDigit) ?: "") }
  var ffIgn by remember { mutableStateOf(profile?.ffIgn ?: "") }
  val walletBalance = profile?.walletBalance ?: 0L
  var paymentMethod by remember {
    mutableStateOf(if (walletBalance >= pkg.priceBdt) "WALLET" else "BKASH")
  }
  var senderNumber by remember { mutableStateOf(profile?.phone ?: "") }
  var trxId by remember { mutableStateOf("") }

  val targetPayNumber =
    if (paymentMethod == "BKASH") appSettings.bkashNumber else appSettings.nagadNumber
  val accentColor =
    when (paymentMethod) {
      "BKASH" -> BkashMagenta
      "NAGAD" -> NagadOrange
      else -> ElectricCyan
    }

  val validUid = ffUid.trim().length in 5..30 && ffUid.trim().all(Char::isDigit)
  val validWallet = paymentMethod != "WALLET" || walletBalance >= pkg.priceBdt
  val validMobilePay =
    paymentMethod == "WALLET" ||
      (senderNumber.trim().length in 10..20 && trxId.trim().length in 4..50)

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.Diamond, contentDescription = null, tint = ElectricCyan)
        Text(pkg.name, color = BlazeGold, fontWeight = FontWeight.Bold)
      }
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          color = ElectricCyan.copy(alpha = 0.12f),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = if (pkg.diamonds > 0L) "${pkg.diamonds} ডায়মন্ড" else pkg.name,
                style = MaterialTheme.typography.titleSmall,
                color = ElectricCyan,
                fontWeight = FontWeight.Bold,
              )
              Text("সঠিক UID দিলে দ্রুত টপ-আপ হবে", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("৳${pkg.priceBdt}", style = MaterialTheme.typography.headlineSmall, color = BlazeGold, fontWeight = FontWeight.Bold)
          }
        }

        OutlinedTextField(
          value = ffUid,
          onValueChange = { ffUid = it.filter(Char::isDigit).take(30) },
          label = { Text("Free Fire Player UID (সংখ্যায়) *") },
          placeholder = { Text("যেমন: 2458193042") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("topup_ff_uid_input"),
        )

        OutlinedTextField(
          value = ffIgn,
          onValueChange = { ffIgn = it.take(60) },
          label = { Text("গেম নাম / IGN (ঐচ্ছিক - যাচাইয়ের জন্য)") },
          placeholder = { Text("যেমন: RTY_RAFI_YT") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("topup_ff_ign_input"),
        )

        Text("পেমেন্ট মাধ্যম বেছে নিন:", style = MaterialTheme.typography.labelLarge, color = Color.White)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          TopUpMethodChip(
            label = "ওয়ালেট (৳$walletBalance)",
            selected = paymentMethod == "WALLET",
            accent = VictoryGreen,
            onClick = { paymentMethod = "WALLET" },
            modifier = Modifier.weight(1.2f).testTag("topup_pay_wallet"),
          )
          TopUpMethodChip(
            label = "bKash",
            selected = paymentMethod == "BKASH",
            accent = BkashMagenta,
            onClick = { paymentMethod = "BKASH" },
            modifier = Modifier.weight(0.9f).testTag("topup_pay_bkash"),
          )
          TopUpMethodChip(
            label = "Nagad",
            selected = paymentMethod == "NAGAD",
            accent = NagadOrange,
            onClick = { paymentMethod = "NAGAD" },
            modifier = Modifier.weight(0.9f).testTag("topup_pay_nagad"),
          )
        }

        if (paymentMethod == "WALLET") {
          if (walletBalance < pkg.priceBdt) {
            Surface(
              color = LiveCrimson.copy(alpha = 0.14f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, LiveCrimson.copy(alpha = 0.5f)),
            ) {
              Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = "ওয়ালেটে পর্যাপ্ত ব্যালেন্স নেই (প্রয়োজন ৳${pkg.priceBdt})। সরাসরি bKash/Nagad ব্যবহার করুন অথবা আগে অ্যাড মানি করুন।",
                  style = MaterialTheme.typography.bodySmall,
                  color = LiveCrimson,
                )
                OutlinedButton(
                  onClick = {
                    onDismiss()
                    onNavigateToWallet()
                  },
                  border = BorderStroke(1.dp, VictoryGreen),
                ) {
                  Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = VictoryGreen, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text("অ্যাড মানি করতে ওয়ালেটে যান", color = VictoryGreen)
                }
              }
            }
          } else {
            Text(
              text = "✅ আপনার ওয়ালেট থেকে ৳${pkg.priceBdt} কাটা হবে এবং মালিকের ওয়ালেটে জমা হবে।",
              style = MaterialTheme.typography.bodySmall,
              color = VictoryGreen,
            )
          }
        } else {
          Surface(
            color = accentColor.copy(alpha = 0.12f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
          ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(
                text = "নিচের Personal নম্বরে ৳${pkg.priceBdt} Send Money করে TrxID দিন:",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "$targetPayNumber (${if (paymentMethod == "BKASH") "bKash" else "Nagad"})",
                  style = MaterialTheme.typography.titleSmall,
                  color = accentColor,
                  fontWeight = FontWeight.Bold,
                )
                IconButton(
                  onClick = {
                    clipboard.setText(AnnotatedString(targetPayNumber.replace("-", "")))
                    onShowToast("নম্বর কপি হয়েছে!")
                  },
                  modifier = Modifier.size(32.dp),
                ) {
                  Icon(Icons.Filled.ContentCopy, contentDescription = "নম্বর কপি", tint = Color.White, modifier = Modifier.size(16.dp))
                }
              }
            }
          }

          OutlinedTextField(
            value = senderNumber,
            onValueChange = { senderNumber = it },
            label = { Text("আপনার যে নম্বর থেকে টাকা পাঠিয়েছেন *") },
            placeholder = { Text("017XXXXXXXX") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("topup_sender_input"),
          )

          OutlinedTextField(
            value = trxId,
            onValueChange = { trxId = it },
            label = { Text("Transaction ID (TrxID) *") },
            placeholder = { Text("যেমন: BKH8A91X20") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("topup_trx_input"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSubmitOrder(
            ffUid,
            ffIgn.ifBlank { null },
            paymentMethod,
            if (paymentMethod == "WALLET") null else senderNumber,
            if (paymentMethod == "WALLET") null else trxId,
          )
        },
        enabled = !isBusy && validUid && validWallet && validMobilePay,
        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF001C28)),
        modifier = Modifier.testTag("confirm_diamond_order_button"),
      ) {
        if (isBusy) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color(0xFF001C28), strokeWidth = 2.dp)
        } else {
          Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("অর্ডার কনফার্ম (৳${pkg.priceBdt})", fontWeight = FontWeight.Bold)
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
private fun TopUpMethodChip(
  label: String,
  selected: Boolean,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = if (selected) accent.copy(alpha = 0.2f) else ObsidianSurfaceVariant,
    shape = RoundedCornerShape(10.dp),
    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else ObsidianOutline),
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .clickable(onClick = onClick),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = if (selected) accent else Color.White,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
      maxLines = 1,
    )
  }
}

@Composable
fun CreateOrEditDiamondPackageDialog(
  existing: DiamondPackage?,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSave: (
    packageId: String?,
    name: String,
    diamonds: Long,
    priceBdt: Long,
    category: String,
    badgeText: String?,
    active: Boolean,
    sortOrder: Long,
    gameName: String,
    bonusDiamonds: Long,
    imageBase64: String?,
    startDate: String?,
    endDate: String?,
  ) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var name by remember { mutableStateOf(existing?.name ?: "") }
  var gameName by remember { mutableStateOf(existing?.gameName?.ifBlank { "Free Fire" } ?: "Free Fire") }
  var diamondsText by remember { mutableStateOf((existing?.diamonds ?: 115L).toString()) }
  var bonusDiamondsText by remember { mutableStateOf((existing?.bonusDiamonds ?: 0L).toString()) }
  var priceText by remember { mutableStateOf((existing?.priceBdt ?: 85L).toString()) }
  var category by remember { mutableStateOf(existing?.category ?: "UID_TOPUP") }
  var badgeText by remember { mutableStateOf(existing?.badgeText ?: "") }
  var startDate by remember { mutableStateOf(existing?.startDate ?: "") }
  var endDate by remember { mutableStateOf(existing?.endDate ?: "") }
  var imageBase64 by remember { mutableStateOf(existing?.imageBase64) }
  var imageEncoding by remember { mutableStateOf(false) }
  var imageError by remember { mutableStateOf<String?>(null) }
  var active by remember { mutableStateOf(existing?.active ?: true) }
  var sortOrderText by remember { mutableStateOf((existing?.sortOrder ?: 10L).toString()) }

  val offerImageBitmap = rememberOfferImageBitmap(imageBase64)
  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
      if (uri != null) {
        imageEncoding = true
        imageError = null
        scope.launch {
          val encoded = OfferImageUtils.encodeUriToCompactBase64(context, uri)
          if (encoded != null) {
            imageBase64 = encoded
          } else {
            imageError = "ইমেজ প্রসেস করা যায়নি — অন্য ছবি চেষ্টা করুন"
          }
          imageEncoding = false
        }
      }
    }

  val diamondsVal = diamondsText.toLongOrNull() ?: -1L
  val bonusVal = bonusDiamondsText.toLongOrNull() ?: 0L
  val priceVal = priceText.toLongOrNull() ?: -1L
  val sortVal = sortOrderText.toLongOrNull() ?: 10L

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = {
      Text(
        text = if (existing == null) "নতুন টপ-আপ অফার তৈরি" else "টপ-আপ অফার এডিট",
        color = BlazeGold,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it.take(80) },
          label = { Text("অফারের নাম (যেমন: 115 Diamonds Offer) *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("pkg_name_input"),
        )
        OutlinedTextField(
          value = gameName,
          onValueChange = { gameName = it.take(60) },
          label = { Text("গেমের নাম (Game Name) *") },
          placeholder = { Text("Free Fire / Free Fire MAX") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("pkg_game_name_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = diamondsText,
            onValueChange = { diamondsText = it.filter(Char::isDigit) },
            label = { Text("ডায়মন্ড সংখ্যা *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("pkg_diamonds_input"),
          )
          OutlinedTextField(
            value = bonusDiamondsText,
            onValueChange = { bonusDiamondsText = it.filter(Char::isDigit) },
            label = { Text("বোনাস ডায়মন্ড") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("pkg_bonus_diamonds_input"),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = priceText,
            onValueChange = { priceText = it.filter(Char::isDigit) },
            label = { Text("বিক্রয় মূল্য (৳) *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("pkg_price_input"),
          )
          OutlinedTextField(
            value = sortOrderText,
            onValueChange = { sortOrderText = it.filter(Char::isDigit).take(4) },
            label = { Text("ক্রম (Sort)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(0.8f),
          )
        }

        Text("ক্যাটাগরি:", style = MaterialTheme.typography.labelMedium, color = Color.White)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf(
            "UID_TOPUP" to "UID টপ-আপ",
            "MEMBERSHIP" to "মেম্বারশিপ",
            "AIRDROP" to "এয়ারড্রপ",
          ).forEach { (key, label) ->
            FilterChip(
              selected = category == key,
              onClick = { category = key },
              label = { Text(label) },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ElectricCyan, selectedLabelColor = Color(0xFF001C28)),
            )
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = startDate,
            onValueChange = { startDate = it.take(40) },
            label = { Text("শুরুর তারিখ (Start)") },
            placeholder = { Text("10 Dec 2026") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("pkg_start_date_input"),
          )
          OutlinedTextField(
            value = endDate,
            onValueChange = { endDate = it.take(40) },
            label = { Text("শেষ তারিখ (End)") },
            placeholder = { Text("31 Dec 2026") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("pkg_end_date_input"),
          )
        }

        OutlinedTextField(
          value = badgeText,
          onValueChange = { badgeText = it.take(30) },
          label = { Text("ব্যাচ ট্যাগ (ঐচ্ছিক)") },
          placeholder = { Text("জনপ্রিয় 🔥 / হট অফার") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        // Offer Image Upload (Play-Policy compliant Android Photo Picker)
        Surface(
          color = ObsidianSurfaceVariant,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, ObsidianOutline),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("অফার ইমেজ (ঐচ্ছিক)", style = MaterialTheme.typography.labelMedium, color = BlazeGold, fontWeight = FontWeight.Bold)
              if (imageBase64 != null) {
                TextButton(
                  onClick = { imageBase64 = null },
                  modifier = Modifier.testTag("remove_offer_image_button"),
                ) {
                  Icon(Icons.Filled.Delete, contentDescription = null, tint = LiveCrimson, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("মুছুন", color = LiveCrimson)
                }
              }
            }
            if (offerImageBitmap != null) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(110.dp)
                  .clip(RoundedCornerShape(10.dp)),
              ) {
                Image(
                  bitmap = offerImageBitmap,
                  contentDescription = "অফার ইমেজ প্রিভিউ",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxWidth().height(110.dp),
                )
              }
            }
            OutlinedButton(
              onClick = {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              enabled = !imageEncoding && !isBusy,
              border = BorderStroke(1.dp, ElectricCyan),
              modifier = Modifier.fillMaxWidth().testTag("pick_offer_image_button"),
            ) {
              if (imageEncoding) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = ElectricCyan, strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(6.dp))
                Text("ইমেজ প্রসেস হচ্ছে...", color = ElectricCyan)
              } else {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (offerImageBitmap == null) "গ্যালারি থেকে অফার ইমেজ আপলোড করুন" else "অন্য ইমেজ পরিবর্তন করুন",
                  color = ElectricCyan,
                )
              }
            }
            if (imageError != null) {
              Text(imageError ?: "", style = MaterialTheme.typography.labelSmall, color = LiveCrimson)
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("অফার Active / Publish", color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            Text("চালু করলে ইউজার অ্যাপের Top-up সেকশনে দেখাবে", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
          }
          Switch(
            checked = active,
            onCheckedChange = { active = it },
            modifier = Modifier.testTag("pkg_active_switch"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            existing?.id,
            name,
            diamondsVal,
            priceVal,
            category,
            badgeText,
            active,
            sortVal,
            gameName.ifBlank { "Free Fire" },
            bonusVal.coerceIn(0L, 100000L),
            imageBase64,
            startDate.trim().ifBlank { null },
            endDate.trim().ifBlank { null },
          )
        },
        enabled = !isBusy && !imageEncoding && name.trim().length in 2..80 && gameName.trim().isNotEmpty() && diamondsVal in 0..100000 && priceVal in 10..100000,
        colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
        modifier = Modifier.testTag("save_diamond_package_button"),
      ) {
        Text(if (active) "পাবলিশ ও সেভ" else "ড্রাফট সেভ", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
fun AdminOrderActionDialog(
  order: DiamondOrder,
  targetStatus: String, // APPROVED, COMPLETED, REJECTED, CANCELLED
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (note: String?) -> Unit,
) {
  val isApprove = targetStatus == "APPROVED" || targetStatus == "COMPLETED"
  var note by remember {
    mutableStateOf(
      if (isApprove) "${order.packageName} অর্ডার যাচাই করে Approved ও ডেলিভার্ড করা হয়েছে!"
      else "অর্ডারটি যাচাই করে বাতিল / Rejected করা হয়েছে"
    )
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = {
      Text(
        text = when (targetStatus) {
          "APPROVED" -> "অর্ডার Approve নিশ্চিত করুন"
          "COMPLETED" -> "ডায়মন্ড ডেলিভার্ড নিশ্চিত করুন"
          "REJECTED" -> "অর্ডার Reject ও রিফান্ড"
          else -> "অর্ডার বাতিল ও রিফান্ড"
        },
        color = if (isApprove) VictoryGreen else LiveCrimson,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Order ID: #${order.id}\nপ্লেয়ার: ${order.userName} • UID: ${order.ffUid}\nঅফার: ${order.packageName} (৳${order.priceBdt})",
          style = MaterialTheme.typography.bodySmall,
          color = Color.White,
        )
        if (!isApprove && order.paymentMethod == "WALLET") {
          Surface(
            color = VictoryGreen.copy(alpha = 0.14f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, VictoryGreen.copy(alpha = 0.45f)),
          ) {
            Text(
              text = "ওয়ালেট পেমেন্ট হওয়ায় অর্ডার বাতিল/রিজেক্ট করলে ৳${order.priceBdt} স্বয়ংক্রিয়ভাবে প্লেয়ারের ওয়ালেটে ফেরত যাবে।",
              style = MaterialTheme.typography.bodySmall,
              color = VictoryGreen,
              modifier = Modifier.padding(10.dp),
            )
          }
        }
        OutlinedTextField(
          value = note,
          onValueChange = { note = it.take(200) },
          label = { Text(if (isApprove) "অ্যাপ্রুভ/ডেলিভারি নোট" else "রিজেক্ট/বাতিলের কারণ লিখুন") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth().testTag("admin_order_note_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(note) },
        enabled = !isBusy,
        colors = ButtonDefaults.buttonColors(
          containerColor = if (isApprove) VictoryGreen else LiveCrimson,
          contentColor = if (isApprove) Color(0xFF002110) else Color.White,
        ),
        modifier = Modifier.testTag("confirm_admin_order_action_button"),
      ) {
        Text(
          text = when (targetStatus) {
            "APPROVED" -> "Approve করুন ✅"
            "COMPLETED" -> "ডেলিভার্ড ✅"
            "REJECTED" -> "Reject নিশ্চিত ❌"
            else -> "বাতিল নিশ্চিত"
          },
          fontWeight = FontWeight.Bold,
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বন্ধ করুন") }
    },
  )
}
