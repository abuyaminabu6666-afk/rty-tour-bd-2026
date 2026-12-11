package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DiamondPackage
import com.example.data.TournamentMatch
import com.example.ui.theme.BlazeAmber
import com.example.ui.theme.BlazeGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.VictoryGreen

@Composable
fun AdminMatchFormDialog(
  existing: TournamentMatch?,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSave: (
    title: String,
    mode: String,
    mapName: String,
    matchDate: String,
    matchTime: String,
    entryFee: Long,
    prizePool: Long,
    perKillPrize: Long,
    maxSlots: Long,
    roomId: String,
    roomPassword: String,
    published: Boolean,
    mobileOnly: Boolean,
    selfRegistrationOpen: Boolean,
    rulesNote: String,
    scheduledEpochMillis: Long?,
  ) -> Unit,
) {
  var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
  var mode by remember(existing?.id) { mutableStateOf(existing?.mode ?: "SQUAD") }
  var mapName by remember(existing?.id) { mutableStateOf(existing?.mapName ?: "Bermuda") }
  val fallbackScheduleParts = remember(existing?.id) {
    existing?.scheduledTime?.split("•")?.map { it.trim() } ?: emptyList()
  }
  var matchDate by remember(existing?.id) {
    mutableStateOf(existing?.matchDate ?: fallbackScheduleParts.getOrNull(0) ?: "আজ")
  }
  var matchTime by remember(existing?.id) {
    mutableStateOf(existing?.matchTime ?: fallbackScheduleParts.getOrNull(1) ?: "8:30 PM")
  }
  var minutesOffsetText by remember(existing?.id) { mutableStateOf(if (existing == null) "45" else "") }
  var entryFeeText by remember(existing?.id) { mutableStateOf((existing?.entryFee ?: 50L).toString()) }
  var prizePoolText by remember(existing?.id) { mutableStateOf((existing?.prizePool ?: 1500L).toString()) }
  var perKillText by remember(existing?.id) { mutableStateOf((existing?.perKillPrize ?: 10L).toString()) }
  var maxSlotsText by remember(existing?.id) { mutableStateOf((existing?.maxSlots ?: 48L).toString()) }
  var roomId by remember(existing?.id) { mutableStateOf("") }
  var roomPassword by remember(existing?.id) { mutableStateOf("") }
  var published by remember(existing?.id) { mutableStateOf(existing?.published ?: true) }
  var mobileOnly by remember(existing?.id) { mutableStateOf(existing?.mobileOnly ?: true) }
  var selfRegistrationOpen by remember(existing?.id) { mutableStateOf(existing?.selfRegistrationOpen ?: true) }
  var rulesNote by remember(existing?.id) { mutableStateOf(existing?.rulesNote ?: "") }

  val entryVal = entryFeeText.toLongOrNull() ?: 0L
  val prizeVal = prizePoolText.toLongOrNull() ?: 0L
  val perKillVal = perKillText.toLongOrNull() ?: 0L
  val slotsVal = maxSlotsText.toLongOrNull() ?: 48L
  val minutesVal = minutesOffsetText.toLongOrNull()
  val canSubmit =
    !isBusy &&
      title.trim().length in 2..100 &&
      (matchDate.trim().isNotBlank() || matchTime.trim().isNotBlank()) &&
      slotsVal in 2..100

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = {
      Text(
        text = if (existing == null) "নতুন ম্যাচ তৈরি করুন" else "ম্যাচ এডিট করুন",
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
          value = title,
          onValueChange = { title = it.take(100) },
          label = { Text("ম্যাচের নাম (Match Name) *") },
          placeholder = { Text("RTY Evening Squad Cup #12") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("admin_match_name_input"),
        )

        Text("গেম টাইপ (Game Type):", style = MaterialTheme.typography.labelMedium, color = Color.White)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf("SOLO", "DUO", "SQUAD", "CS_4V4", "LONE_WOLF").forEach { option ->
            FilterChip(
              selected = mode == option,
              onClick = { mode = option },
              label = { Text(option) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = BlazeAmber,
                selectedLabelColor = Color(0xFF1A0A00),
              ),
            )
          }
        }

        Text("ম্যাপ (Map):", style = MaterialTheme.typography.labelMedium, color = Color.White)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf("Bermuda", "Purgatory", "Kalahari", "Alpine", "NeXTerra").forEach { option ->
            FilterChip(
              selected = mapName == option,
              onClick = { mapName = option },
              label = { Text(option) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = ElectricCyan,
                selectedLabelColor = Color(0xFF001C28),
              ),
            )
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = matchDate,
            onValueChange = { matchDate = it.take(40) },
            label = { Text("Match Date *") },
            placeholder = { Text("12 Dec 2026") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("admin_match_date_input"),
          )
          OutlinedTextField(
            value = matchTime,
            onValueChange = { matchTime = it.take(40) },
            label = { Text("Match Time *") },
            placeholder = { Text("8:30 PM") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("admin_match_time_input"),
          )
        }

        if (existing == null) {
          OutlinedTextField(
            value = minutesOffsetText,
            onValueChange = { minutesOffsetText = it.filter(Char::isDigit).take(4) },
            label = { Text("অটো রিমাইন্ডার: কত মিনিট পর শুরু (ঐচ্ছিক)") },
            placeholder = { Text("45") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = entryFeeText,
            onValueChange = { entryFeeText = it.filter(Char::isDigit).take(5) },
            label = { Text("Entry Fee (৳)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("admin_match_fee_input"),
          )
          OutlinedTextField(
            value = prizePoolText,
            onValueChange = { prizePoolText = it.filter(Char::isDigit).take(7) },
            label = { Text("Prize Pool (৳)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("admin_match_prize_input"),
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = maxSlotsText,
            onValueChange = { maxSlotsText = it.filter(Char::isDigit).take(3) },
            label = { Text("Max Players (২-১০০)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("admin_match_slots_input"),
          )
          OutlinedTextField(
            value = perKillText,
            onValueChange = { perKillText = it.filter(Char::isDigit).take(5) },
            label = { Text("Per Kill (৳)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = roomId,
            onValueChange = { roomId = it.take(40) },
            label = { Text("Room ID (ঐচ্ছিক)") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("admin_match_room_id_input"),
          )
          OutlinedTextField(
            value = roomPassword,
            onValueChange = { roomPassword = it.take(40) },
            label = { Text("Room Password") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("admin_match_room_pass_input"),
          )
        }

        OutlinedTextField(
          value = rulesNote,
          onValueChange = { rulesNote = it.take(400) },
          label = { Text("ম্যাচের নিয়মাবলি (ঐচ্ছিক)") },
          maxLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("ইউজার অ্যাপে Publish করুন", color = BlazeGold, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            Text("বন্ধ রাখলে ড্রাফট থাকবে — প্লেয়াররা দেখবে না", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
          }
          Switch(
            checked = published,
            onCheckedChange = { published = it },
            modifier = Modifier.testTag("admin_match_publish_switch"),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("সেলফ-রেজিস্ট্রেশন চালু", color = Color.White, style = MaterialTheme.typography.bodySmall)
          Switch(checked = selfRegistrationOpen, onCheckedChange = { selfRegistrationOpen = it })
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Mobile-Only Anti-Cheat", color = Color.White, style = MaterialTheme.typography.bodySmall)
          Switch(checked = mobileOnly, onCheckedChange = { mobileOnly = it })
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val epochMillis =
            if (existing != null) existing.scheduledEpochMillis
            else minutesVal?.let { System.currentTimeMillis() + (it * 60_000L) }
          onSave(
            title,
            mode,
            mapName,
            matchDate,
            matchTime,
            entryVal,
            prizeVal,
            perKillVal,
            slotsVal,
            roomId,
            roomPassword,
            published,
            mobileOnly,
            selfRegistrationOpen,
            rulesNote,
            epochMillis,
          )
        },
        enabled = canSubmit,
        colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
        modifier = Modifier.testTag("admin_save_match_button"),
      ) {
        Text(
          text = when {
            existing != null -> "আপডেট সেভ"
            published -> "Publish ম্যাচ"
            else -> "ড্রাফট সেভ"
          },
          fontWeight = FontWeight.Bold,
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
fun AdminRoomCredentialsDialog(
  match: TournamentMatch,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onPublish: (roomId: String, roomPassword: String) -> Unit,
) {
  var roomId by remember(match.id) { mutableStateOf("") }
  var roomPass by remember(match.id) { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.Key, contentDescription = null, tint = BlazeGold)
        Text("Room ID ও Password সেট", color = BlazeGold, fontWeight = FontWeight.Bold)
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("ম্যাচ: ${match.title}", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
        OutlinedTextField(
          value = roomId,
          onValueChange = { roomId = it.take(40) },
          label = { Text("Custom Room ID *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("admin_room_id_dialog_input"),
        )
        OutlinedTextField(
          value = roomPass,
          onValueChange = { roomPass = it.take(40) },
          label = { Text("Room Password *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("admin_room_pass_dialog_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onPublish(roomId, roomPass) },
        enabled = !isBusy && roomId.isNotBlank() && roomPass.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
        modifier = Modifier.testTag("admin_room_save_button"),
      ) {
        Text("রুম প্রকাশ করুন", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
fun AdminCancelMatchConfirmDialog(
  match: TournamentMatch,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (reason: String?) -> Unit,
) {
  var reason by remember(match.id) { mutableStateOf("অনিবার্য কারণবশত ম্যাচটি বাতিল করা হয়েছে") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.Cancel, contentDescription = null, tint = LiveCrimson)
        Text("ম্যাচ বাতিল ও এন্ট্রি ফি ফেরত", color = LiveCrimson, fontWeight = FontWeight.Bold)
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
          color = VictoryGreen.copy(alpha = 0.14f),
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, VictoryGreen.copy(alpha = 0.45f)),
        ) {
          Text(
            text = "সকল নিবন্ধিত দলের (${match.registeredCount} টিম) এন্ট্রি ফি স্বয়ংক্রিয়ভাবে তাদের ওয়ালেটে ফেরত যাবে।",
            style = MaterialTheme.typography.bodySmall,
            color = VictoryGreen,
            modifier = Modifier.padding(10.dp),
          )
        }
        OutlinedTextField(
          value = reason,
          onValueChange = { reason = it.take(200) },
          label = { Text("বাতিলের কারণ লিখুন") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(reason.trim().ifBlank { null }) },
        enabled = !isBusy,
        colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson, contentColor = Color.White),
        modifier = Modifier.testTag("admin_confirm_cancel_match_button"),
      ) {
        Text("বাতিল ও রিফান্ড নিশ্চিত", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বন্ধ করুন") }
    },
  )
}

@Composable
fun AdminDeleteMatchConfirmDialog(
  match: TournamentMatch,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = LiveCrimson)
        Text("ম্যাচ স্থায়ীভাবে ডিলিট করুন?", color = LiveCrimson, fontWeight = FontWeight.Bold)
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("ম্যাচ: ${match.title}", color = Color.White, style = MaterialTheme.typography.titleSmall)
        if (match.registeredCount > 0L) {
          Text(
            text = "এই ম্যাচে ${match.registeredCount} জন প্লেয়ার ইতিমধ্যেই এন্ট্রি করেছে। ডিলিট করার আগে স্ট্যাটাস 'Cancelled' করে তাদের টাকা ফেরত দিন।",
            style = MaterialTheme.typography.bodySmall,
            color = BlazeGold,
          )
        } else {
          Text(
            text = "ম্যাচটি ডাটাবেস থেকে স্থায়ীভাবে মুছে ফেলা হবে।",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        enabled = !isBusy && match.registeredCount == 0L,
        colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson, contentColor = Color.White),
        modifier = Modifier.testTag("admin_confirm_delete_match_button"),
      ) {
        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("ডিলিট করুন", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
fun AdminDeleteOfferConfirmDialog(
  offer: DiamondPackage,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = { Text("টপ-আপ অফার ডিলিট করবেন?", color = LiveCrimson, fontWeight = FontWeight.Bold) },
    text = {
      Text(
        text = "${offer.name} (৳${offer.priceBdt}) অফারটি ইউজার অ্যাপ থেকে স্থায়ীভাবে মুছে ফেলা হবে।",
        color = Color.White,
        style = MaterialTheme.typography.bodySmall,
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        enabled = !isBusy,
        colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson, contentColor = Color.White),
        modifier = Modifier.testTag("admin_confirm_delete_offer_button"),
      ) {
        Text("ডিলিট নিশ্চিত", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
fun NormalAdminMatchCreateDialog(
  isBusy: Boolean,
  onDismiss: () -> Unit,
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
) {
  var title by remember { mutableStateOf("") }
  var mode by remember { mutableStateOf("SQUAD") }
  var mapName by remember { mutableStateOf("Bermuda") }
  var matchDate by remember { mutableStateOf("আজ") }
  var matchTime by remember { mutableStateOf("8:30 PM") }
  var entryFeeText by remember { mutableStateOf("50") }
  var prizePoolText by remember { mutableStateOf("1000") }
  var maxSlotsText by remember { mutableStateOf("48") }
  var roomId by remember { mutableStateOf("") }
  var roomPassword by remember { mutableStateOf("") }

  val entryVal = entryFeeText.toLongOrNull() ?: 0L
  val prizeVal = prizePoolText.toLongOrNull() ?: 0L
  val slotsVal = maxSlotsText.toLongOrNull() ?: 48L
  val canSubmit =
    !isBusy &&
      title.trim().length in 2..100 &&
      matchDate.trim().isNotBlank() &&
      matchTime.trim().isNotBlank() &&
      slotsVal in 2..100

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = ObsidianSurface,
    title = {
      Text("নতুন ম্যাচ তৈরি (Normal Admin)", color = BlazeGold, fontWeight = FontWeight.Bold)
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          color = ElectricCyan.copy(alpha = 0.12f),
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
        ) {
          Text(
            text = "ম্যাচের নাম, তারিখ-সময়, Room ID ও পাসওয়ার্ড, এন্ট্রি ফি, প্রাইজ পুল, ম্যাপ ও ম্যাচ টাইপ সেট করে নতুন ম্যাচ তৈরি করুন।",
            style = MaterialTheme.typography.labelSmall,
            color = ElectricCyan,
            modifier = Modifier.padding(10.dp),
          )
        }

        OutlinedTextField(
          value = title,
          onValueChange = { title = it.take(100) },
          label = { Text("ম্যাচের নাম (Match Name) *") },
          placeholder = { Text("RTY Daily Squad Match") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("normal_admin_match_name_input"),
        )

        Text("ম্যাচ টাইপ (Match Type):", style = MaterialTheme.typography.labelMedium, color = Color.White)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf("SOLO", "DUO", "SQUAD", "CS_4V4", "LONE_WOLF").forEach { option ->
            FilterChip(
              selected = mode == option,
              onClick = { mode = option },
              label = { Text(option) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = BlazeAmber,
                selectedLabelColor = Color(0xFF1A0A00),
              ),
            )
          }
        }

        Text("ম্যাপ (Map):", style = MaterialTheme.typography.labelMedium, color = Color.White)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf("Bermuda", "Purgatory", "Kalahari", "Alpine", "NeXTerra").forEach { option ->
            FilterChip(
              selected = mapName == option,
              onClick = { mapName = option },
              label = { Text(option) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = ElectricCyan,
                selectedLabelColor = Color(0xFF001C28),
              ),
            )
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = matchDate,
            onValueChange = { matchDate = it.take(40) },
            label = { Text("তারিখ (Date) *") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("normal_admin_match_date_input"),
          )
          OutlinedTextField(
            value = matchTime,
            onValueChange = { matchTime = it.take(40) },
            label = { Text("সময় (Time) *") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("normal_admin_match_time_input"),
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = entryFeeText,
            onValueChange = { entryFeeText = it.filter(Char::isDigit).take(5) },
            label = { Text("Entry Fee (৳)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("normal_admin_match_fee_input"),
          )
          OutlinedTextField(
            value = prizePoolText,
            onValueChange = { prizePoolText = it.filter(Char::isDigit).take(7) },
            label = { Text("Prize Pool (৳)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("normal_admin_match_prize_input"),
          )
        }

        OutlinedTextField(
          value = maxSlotsText,
          onValueChange = { maxSlotsText = it.filter(Char::isDigit).take(3) },
          label = { Text("মোট প্লেয়ার / স্লট (২-১০০)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("normal_admin_match_slots_input"),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = roomId,
            onValueChange = { roomId = it.take(40) },
            label = { Text("Room ID (ঐচ্ছিক)") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("normal_admin_room_id_input"),
          )
          OutlinedTextField(
            value = roomPassword,
            onValueChange = { roomPassword = it.take(40) },
            label = { Text("Room Password") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("normal_admin_room_pass_input"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onCreateMatch(
            title,
            mode,
            mapName,
            matchDate,
            matchTime,
            entryVal,
            prizeVal,
            slotsVal,
            roomId,
            roomPassword,
          )
        },
        enabled = canSubmit,
        colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
        modifier = Modifier.testTag("normal_admin_save_match_button"),
      ) {
        Text("ম্যাচ তৈরি করুন", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}
