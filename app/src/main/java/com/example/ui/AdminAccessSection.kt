package com.example.ui

import android.util.Patterns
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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.NormalAdminSlot
import com.example.data.UserProfile
import com.example.ui.theme.BlazeAmber
import com.example.ui.theme.BlazeGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.VictoryGreen

private data class SuperAdminTransferCandidate(
  val targetUser: UserProfile?,
  val email: String,
  val displayName: String,
)

@Composable
fun AdminAccessControlContent(
  users: List<UserProfile>,
  normalAdminSlots: List<NormalAdminSlot>,
  superAdminUid: String,
  currentSuperAdminEmail: String,
  isBusy: Boolean,
  onSaveNormalAdminSlot: (
    slotNumber: Int,
    displayName: String,
    email: String,
    plainPassword: String?,
    active: Boolean,
    onDone: () -> Unit,
  ) -> Unit,
  onToggleNormalAdminAccess: (slotId: String, active: Boolean) -> Unit,
  onDeleteNormalAdminSlot: (slotId: String, onDone: () -> Unit) -> Unit,
  onToggleBan: (targetUser: UserProfile, ban: Boolean, reason: String?) -> Unit,
  onUnbindDeviceLock: (deviceHash: String, playerName: String?) -> Unit,
  onTransferSuperAdminByEmail: (email: String, onDone: () -> Unit) -> Unit,
  onTransferSuperAdminToUser: (targetUser: UserProfile, onDone: () -> Unit) -> Unit,
) {
  var userSearch by remember { mutableStateOf("") }
  var transferEmailInput by remember { mutableStateOf("") }
  var pendingTransferCandidate by remember { mutableStateOf<SuperAdminTransferCandidate?>(null) }
  var editingSlotNumber by remember { mutableStateOf<Int?>(null) }
  var deleteSlotTarget by remember { mutableStateOf<NormalAdminSlot?>(null) }
  var banPlayerTarget by remember { mutableStateOf<UserProfile?>(null) }

  val slotsByNumber = remember(normalAdminSlots) {
    normalAdminSlots.associateBy { it.slotNumber.toInt() }
  }

  val filteredUsers = remember(users, userSearch, superAdminUid) {
    val q = userSearch.trim()
    users.filter { it.userId != superAdminUid }
      .filter { user ->
        q.isBlank() ||
          user.displayName.contains(q, ignoreCase = true) ||
          user.email.contains(q, ignoreCase = true) ||
          (user.ffIgn ?: "").contains(q, ignoreCase = true) ||
          (user.ffUid ?: "").contains(q, ignoreCase = true) ||
          (user.deviceHash ?: "").contains(q, ignoreCase = true)
      }
      .take(30)
  }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    // 1. Super Admin Structure Banner (Total 4 Fixed Positions)
    Card(
      colors = gamingGlassCardColors(),
      border = BorderStroke(1.5.dp, VictoryGreen.copy(alpha = 0.65f)),
      shape = RoundedCornerShape(16.dp),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.Security, contentDescription = null, tint = VictoryGreen, modifier = Modifier.size(22.dp))
          Text("৪-পজিশন অ্যাডমিন সিস্টেম (১ Super + ৩ Normal)", style = MaterialTheme.typography.titleMedium, color = VictoryGreen, fontWeight = FontWeight.Bold)
        }
        Text(
          text = "বর্তমান সুপার অ্যাডমিন (SUPER_ADMIN): $currentSuperAdminEmail",
          style = MaterialTheme.typography.labelLarge,
          color = BlazeGold,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "সুপার অ্যাডমিন পুরো অ্যাপের মালিক ও সর্বোচ্চ ক্ষমতার অধিকারী। সর্বোচ্চ ৩ জন Normal Admin (Admin 1, 2, 3) তৈরি করা যাবে এবং তাদের অনুমতি শুধুমাত্র Create Match ও Delete Match-এর মধ্যে সীমাবদ্ধ থাকবে।",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // 2. Fixed 3 Normal Admin Slots (Admin 1, Admin 2, Admin 3)
    Card(
      colors = gamingGlassCardColors(),
      border = BorderStroke(1.5.dp, BlazeAmber.copy(alpha = 0.65f)),
      shape = RoundedCornerShape(16.dp),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = BlazeGold, modifier = Modifier.size(22.dp))
          Text("৩ জন Normal Admin স্লট (Admin 1, 2, 3)", style = MaterialTheme.typography.titleSmall, color = BlazeGold, fontWeight = FontWeight.Bold)
        }
        Text(
          text = "প্রতিটি অ্যাডমিনের আলাদা ইমেইল ও পাসওয়ার্ড থাকবে। Normal Admin শুধুমাত্র ম্যাচ তৈরি ও ম্যাচ ডিলিট করতে পারবে — অন্য কোনো সেটিংস, অফার, প্লেয়ার বা লগ দেখতে পারবে না।",
          style = MaterialTheme.typography.labelSmall,
          color = ElectricCyan,
        )

        (1..3).forEach { slotNum ->
          val slot = slotsByNumber[slotNum]
          val slotId = "admin_$slotNum"
          Surface(
            color = ObsidianSurfaceVariant,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
              1.dp,
              when {
                slot == null -> ObsidianOutline
                slot.active -> VictoryGreen.copy(alpha = 0.65f)
                else -> LiveCrimson.copy(alpha = 0.55f)
              },
            ),
          ) {
            if (slot == null) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text("Admin $slotNum • খালি স্লট", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                  Text("এখনো কোনো Normal Admin নিয়োগ করা হয়নি", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(
                  onClick = { editingSlotNumber = slotNum },
                  enabled = !isBusy,
                  colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
                  modifier = Modifier.testTag("create_normal_admin_$slotNum"),
                ) {
                  Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("সেট করুন", fontWeight = FontWeight.Bold)
                }
              }
            } else {
              Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      BadgeChip(
                        text = "Admin $slotNum",
                        containerColor = BlazeAmber.copy(alpha = 0.2f),
                        contentColor = BlazeGold,
                      )
                      BadgeChip(
                        text = "NORMAL_ADMIN",
                        containerColor = ElectricCyan.copy(alpha = 0.16f),
                        contentColor = ElectricCyan,
                      )
                    }
                    Text(slot.displayName, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(slot.email, style = MaterialTheme.typography.labelSmall, color = ElectricCyan, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                  Column(horizontalAlignment = Alignment.End) {
                    Switch(
                      checked = slot.active,
                      enabled = !isBusy,
                      onCheckedChange = { newActive -> onToggleNormalAdminAccess(slotId, newActive) },
                      modifier = Modifier.testTag("toggle_normal_admin_$slotNum"),
                    )
                    Text(
                      text = if (slot.active) "অ্যাক্সেস চালু" else "অ্যাক্সেস বন্ধ",
                      style = MaterialTheme.typography.labelSmall,
                      color = if (slot.active) VictoryGreen else LiveCrimson,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
                Text(
                  text = "অনুমতি: শুধুমাত্র Create Match ও Delete Match • পাসওয়ার্ড সংরক্ষিত ✓",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                  OutlinedButton(
                    onClick = { editingSlotNumber = slotNum },
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, ElectricCyan),
                    modifier = Modifier.weight(1f).testTag("edit_normal_admin_$slotNum"),
                  ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("নাম/ইমেইল/পাস", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
                  }
                  OutlinedButton(
                    onClick = { deleteSlotTarget = slot },
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, LiveCrimson),
                    modifier = Modifier.weight(1f).testTag("delete_normal_admin_$slotNum"),
                  ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = LiveCrimson, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("স্লট রিসেট", color = LiveCrimson, style = MaterialTheme.typography.labelSmall)
                  }
                }
              }
            }
          }
        }
      }
    }

    // 3. Super Admin Ownership Transfer Card
    Card(
      colors = gamingGlassCardColors(),
      border = BorderStroke(1.5.dp, LiveCrimson.copy(alpha = 0.7f)),
      shape = RoundedCornerShape(16.dp),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = LiveCrimson, modifier = Modifier.size(22.dp))
          Text("আমার জায়গায় নতুন সুপার অ্যাডমিন বানান", style = MaterialTheme.typography.titleSmall, color = BlazeGold, fontWeight = FontWeight.Bold)
        }
        Text(
          text = "সুপার অ্যাডমিন সবসময় মাত্র ১ জন থাকবেন। হস্তান্তর করলে নতুন সুপার অ্যাডমিন পুরো অ্যাপ ও মালিক ওয়ালেট নিয়ন্ত্রণ করবেন এবং আপনি সাধারণ প্লেয়ারে ফিরে যাবেন।",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = transferEmailInput,
          onValueChange = { transferEmailInput = it.take(150) },
          label = { Text("নতুন সুপার অ্যাডমিনের নিবন্ধিত Gmail / Email *") },
          placeholder = { Text("newowner@gmail.com") },
          leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null, tint = LiveCrimson) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("transfer_super_admin_email_input"),
        )
        Button(
          onClick = {
            val clean = transferEmailInput.trim()
            val matched = users.firstOrNull { it.email.equals(clean, ignoreCase = true) }
            pendingTransferCandidate = SuperAdminTransferCandidate(
              targetUser = matched,
              email = clean,
              displayName = matched?.displayName ?: clean,
            )
          },
          enabled = !isBusy && transferEmailInput.trim().contains("@"),
          colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson, contentColor = Color.White),
          modifier = Modifier.fillMaxWidth().testTag("transfer_super_admin_open_button"),
        ) {
          Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("সুপার অ্যাডমিন হস্তান্তর করুন", fontWeight = FontWeight.Bold)
        }
      }
    }

    // 4. Player Management (Ban/Unban, 1-Device Lock Unbind, Super Admin Transfer)
    Card(
      colors = gamingGlassCardColors(),
      border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
      shape = RoundedCornerShape(16.dp),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("প্লেয়ার ম্যানেজমেন্ট ও ডিভাইস লক কন্ট্রোল (${users.size})", style = MaterialTheme.typography.titleSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
        OutlinedTextField(
          value = userSearch,
          onValueChange = { userSearch = it },
          label = { Text("নাম, ইমেইল, FF IGN, UID বা Device ID খুঁজুন") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("access_user_search_input"),
        )
        if (filteredUsers.isEmpty()) {
          Text("কোনো প্লেয়ার পাওয়া যায়নি।", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
          filteredUsers.forEach { user ->
            val matchedSlot = normalAdminSlots.firstOrNull { it.email.equals(user.email, ignoreCase = true) }
            Surface(
              color = ObsidianSurfaceVariant,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, if (user.banned) LiveCrimson.copy(alpha = 0.6f) else ObsidianOutline),
            ) {
              Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(user.displayName, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${user.email} • IGN: ${user.ffIgn ?: "-"} (${user.ffUid ?: "-"})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                      text = "সিকিউরিটি: ${user.securityStatus} • স্ট্রাইক: ${user.cheatStrikes} • ডিভাইস: ${user.deviceHash ?: "-"}",
                      style = MaterialTheme.typography.labelSmall,
                      color = if (user.securityStatus == "CLEAN" && !user.banned) VictoryGreen else LiveCrimson,
                    )
                  }
                  when {
                    user.banned -> BadgeChip("BANNED", LiveCrimson.copy(alpha = 0.2f), LiveCrimson)
                    matchedSlot != null -> BadgeChip("Admin ${matchedSlot.slotNumber}", BlazeAmber.copy(alpha = 0.2f), BlazeGold)
                    else -> BadgeChip("প্লেয়ার", ObsidianSurface, ElectricCyan)
                  }
                }
                Row(
                  modifier = Modifier.horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  OutlinedButton(
                    onClick = {
                      if (user.banned) onToggleBan(user, false, null)
                      else banPlayerTarget = user
                    },
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, if (user.banned) VictoryGreen else LiveCrimson),
                    modifier = Modifier.testTag("player_ban_toggle_${user.userId}"),
                  ) {
                    Icon(
                      imageVector = if (user.banned) Icons.Filled.CheckCircle else Icons.Filled.Block,
                      contentDescription = null,
                      tint = if (user.banned) VictoryGreen else LiveCrimson,
                      modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (user.banned) "আনব্যান করুন" else "ব্যান করুন", color = if (user.banned) VictoryGreen else LiveCrimson, style = MaterialTheme.typography.labelSmall)
                  }

                  if (!user.deviceHash.isNullOrBlank()) {
                    OutlinedButton(
                      onClick = { onUnbindDeviceLock(user.deviceHash, user.displayName) },
                      enabled = !isBusy,
                      border = BorderStroke(1.dp, ElectricCyan),
                      modifier = Modifier.testTag("unbind_device_${user.userId}"),
                    ) {
                      Icon(Icons.Filled.PhonelinkLock, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("ডিভাইস আনবাইন্ড", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
                    }
                  }

                  if (!user.banned) {
                    OutlinedButton(
                      onClick = {
                        pendingTransferCandidate = SuperAdminTransferCandidate(
                          targetUser = user,
                          email = user.email,
                          displayName = user.displayName,
                        )
                      },
                      enabled = !isBusy,
                      border = BorderStroke(1.dp, BlazeGold.copy(alpha = 0.7f)),
                      modifier = Modifier.testTag("make_super_admin_${user.userId}"),
                    ) {
                      Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = BlazeGold, modifier = Modifier.size(14.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Super Admin বানান", color = BlazeGold, style = MaterialTheme.typography.labelSmall)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  // Create / Edit Normal Admin Slot Dialog
  val slotEditNum = editingSlotNumber
  if (slotEditNum != null) {
    val existingSlot = slotsByNumber[slotEditNum]
    NormalAdminSlotEditorDialog(
      slotNumber = slotEditNum,
      existing = existingSlot,
      isBusy = isBusy,
      onDismiss = { editingSlotNumber = null },
      onSave = { name, email, pass, active ->
        onSaveNormalAdminSlot(slotEditNum, name, email, pass, active) {
          editingSlotNumber = null
        }
      },
    )
  }

  // Reset Normal Admin Slot Confirmation
  val dSlot = deleteSlotTarget
  if (dSlot != null) {
    AlertDialog(
      onDismissRequest = { if (!isBusy) deleteSlotTarget = null },
      containerColor = ObsidianSurface,
      title = { Text("Admin ${dSlot.slotNumber} স্লট রিসেট করবেন?", color = LiveCrimson, fontWeight = FontWeight.Bold) },
      text = {
        Text(
          text = "${dSlot.displayName} (${dSlot.email})-এর Normal Admin অনুমতি মুছে স্লটটি খালি করা হবে।",
          style = MaterialTheme.typography.bodySmall,
          color = Color.White,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteNormalAdminSlot(dSlot.slotId) { deleteSlotTarget = null }
          },
          enabled = !isBusy,
          colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson, contentColor = Color.White),
          modifier = Modifier.testTag("confirm_delete_normal_admin_button"),
        ) {
          Text("হ্যাঁ, স্লট খালি করুন", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { deleteSlotTarget = null }, enabled = !isBusy) { Text("বাতিল") }
      },
    )
  }

  val bTarget = banPlayerTarget
  if (bTarget != null) {
    AdminBanPlayerDialog(
      playerName = "${bTarget.displayName} (${bTarget.ffIgn ?: bTarget.email})",
      initialReason = "প্যানেল / হেড-ইমুলেটর / নিয়ম ভঙ্গ",
      isBusy = isBusy,
      onDismiss = { banPlayerTarget = null },
      onConfirmBan = { reason ->
        onToggleBan(bTarget, true, reason)
        banPlayerTarget = null
      },
    )
  }

  val candidate = pendingTransferCandidate
  if (candidate != null) {
    TransferSuperAdminConfirmDialog(
      candidate = candidate,
      isBusy = isBusy,
      onDismiss = { pendingTransferCandidate = null },
      onConfirm = {
        if (candidate.targetUser != null) {
          onTransferSuperAdminToUser(candidate.targetUser) {
            transferEmailInput = ""
            pendingTransferCandidate = null
          }
        } else {
          onTransferSuperAdminByEmail(candidate.email) {
            transferEmailInput = ""
            pendingTransferCandidate = null
          }
        }
      },
    )
  }
}

@Composable
private fun NormalAdminSlotEditorDialog(
  slotNumber: Int,
  existing: NormalAdminSlot?,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onSave: (displayName: String, email: String, plainPassword: String?, active: Boolean) -> Unit,
) {
  var displayName by remember(slotNumber, existing?.slotId) { mutableStateOf(existing?.displayName ?: "") }
  var email by remember(slotNumber, existing?.slotId) { mutableStateOf(existing?.email ?: "") }
  var password by remember(slotNumber, existing?.slotId) { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }
  var active by remember(slotNumber, existing?.slotId) { mutableStateOf(existing?.active ?: true) }

  val cleanName = displayName.trim()
  val cleanEmail = email.trim()
  val cleanPass = password.trim()
  val validPass = if (existing == null) cleanPass.length in 4..20 else (cleanPass.isEmpty() || cleanPass.length in 4..20)
  val canSave =
    !isBusy &&
      cleanName.length in 2..80 &&
      cleanEmail.length in 5..150 &&
      Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() &&
      validPass

  AlertDialog(
    onDismissRequest = { if (!isBusy) onDismiss() },
    containerColor = ObsidianSurface,
    title = {
      Text(
        text = if (existing == null) "Admin $slotNumber তৈরি করুন" else "Admin $slotNumber আপডেট করুন",
        color = BlazeGold,
        fontWeight = FontWeight.Bold,
      )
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
            text = "রোল: NORMAL_ADMIN • এই অ্যাকাউন্ট শুধু নতুন ম্যাচ তৈরি ও ম্যাচ ডিলিট করতে পারবে।",
            style = MaterialTheme.typography.labelSmall,
            color = ElectricCyan,
            modifier = Modifier.padding(10.dp),
          )
        }
        OutlinedTextField(
          value = displayName,
          onValueChange = { displayName = it.take(80) },
          label = { Text("Admin-এর নাম (Name) *") },
          leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = BlazeGold) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("normal_admin_name_input"),
        )
        OutlinedTextField(
          value = email,
          onValueChange = { email = it.take(150) },
          label = { Text("Google / Login ইমেইল *") },
          placeholder = { Text("admin$slotNumber@gmail.com") },
          leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null, tint = ElectricCyan) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("normal_admin_email_input"),
        )
        OutlinedTextField(
          value = password,
          onValueChange = { password = it.take(20) },
          label = {
            Text(
              if (existing == null) "Admin পাসওয়ার্ড সেট করুন (৪-২০ অক্ষর) *"
              else "নতুন পাসওয়ার্ড (না বদলালে খালি রাখুন)",
            )
          },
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
          modifier = Modifier.fillMaxWidth().testTag("normal_admin_slot_password_input"),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("অ্যাকাউন্ট অ্যাক্সেস চালু রাখুন", style = MaterialTheme.typography.labelLarge, color = Color.White)
            Text("বন্ধ থাকলে এই অ্যাডমিন লগইন করতে পারবে না", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          Switch(
            checked = active,
            onCheckedChange = { active = it },
            modifier = Modifier.testTag("normal_admin_active_switch"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(cleanName, cleanEmail, cleanPass.ifEmpty { null }, active) },
        enabled = canSave,
        colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
        modifier = Modifier.testTag("save_normal_admin_slot_button"),
      ) {
        Icon(Icons.Filled.LockOpen, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("সেভ করুন", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isBusy) { Text("বাতিল") }
    },
  )
}

@Composable
private fun TransferSuperAdminConfirmDialog(
  candidate: SuperAdminTransferCandidate,
  isBusy: Boolean,
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  var confirmed by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = { if (!isBusy) onDismiss() },
    containerColor = ObsidianSurface,
    icon = {
      Icon(Icons.Filled.Warning, contentDescription = null, tint = LiveCrimson, modifier = Modifier.size(34.dp))
    },
    title = {
      Text("সুপার অ্যাডমিন হস্তান্তর নিশ্চিত করুন", color = BlazeGold, fontWeight = FontWeight.Bold)
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
          color = ObsidianSurfaceVariant,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, BlazeAmber.copy(alpha = 0.55f)),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("নতুন সুপার অ্যাডমিন:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(candidate.displayName, style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
            Text(candidate.email, style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
          }
        }
        Text(
          text = "হস্তান্তরের সাথে সাথে আপনি সাধারণ প্লেয়ার হয়ে যাবেন এবং মালিক ওয়ালেট, অ্যাডমিন স্লট ও পুরো অ্যাপের সর্বোচ্চ নিয়ন্ত্রণ নতুন সুপার অ্যাডমিনের কাছে চলে যাবে।",
          style = MaterialTheme.typography.bodySmall,
          color = Color.White,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(
            checked = confirmed,
            enabled = !isBusy,
            onCheckedChange = { confirmed = it },
            modifier = Modifier.testTag("confirm_transfer_checkbox"),
          )
          Text(
            text = "হ্যাঁ, আমি আমার জায়গায় তাঁকেই একমাত্র সুপার অ্যাডমিন বানাতে চাই।",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        enabled = !isBusy && confirmed,
        colors = ButtonDefaults.buttonColors(containerColor = LiveCrimson, contentColor = Color.White),
        modifier = Modifier.testTag("confirm_transfer_super_admin_button"),
      ) {
        Text("নিশ্চিত ও হস্তান্তর", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isBusy) {
        Text("বাতিল", color = Color.White)
      }
    },
  )
}
