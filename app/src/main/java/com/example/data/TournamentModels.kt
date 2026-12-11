package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.security.SecureRandom

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String = "",
  val photoUrl: String? = null,
  val ffIgn: String? = null,
  val ffUid: String? = null,
  val phone: String? = null,
  val accountCompleted: Boolean = false,
  val deviceHash: String? = null,
  val registeredDeviceHash: String? = null,
  val securityStatus: String = "CLEAN", // CLEAN, EMULATOR, TAMPERED
  val cheatStrikes: Long = 0L,
  val banned: Boolean = false,
  val banReason: String? = null,
  val withdrawPassHash: String? = null,
  val referralCode: String? = null,
  val referredByUserId: String? = null,
  val referredByCode: String? = null,
  val referralCount: Long = 0L,
  val referralEarnings: Long = 0L,
  val walletBalance: Long = 0L,
  val totalDeposited: Long = 0L,
  val totalSpent: Long = 0L,
  val totalWithdrawn: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
  @DocumentId val id: String = "",
  val userId: String = "",
  val type: String = "DEPOSIT", // DEPOSIT, MATCH_ENTRY, MATCH_REFUND, PRIZE, WITHDRAW, WITHDRAW_REFUND, REFERRAL_BONUS, OWNER_PAYOUT, DIAMOND_TOPUP, DIAMOND_REFUND
  val method: String = "WALLET", // BKASH, NAGAD, WALLET, REFERRAL
  val amount: Long = 0L,
  val title: String = "",
  val referenceId: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DepositRequest(
  @DocumentId val id: String = "",
  val userId: String = "",
  val userName: String = "",
  val method: String = "BKASH", // BKASH, NAGAD
  val senderNumber: String = "",
  val trxId: String = "",
  val amount: Long = 0L,
  val status: String = "PENDING", // PENDING, APPROVED, REJECTED
  val adminNote: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WithdrawRequest(
  @DocumentId val id: String = "",
  val userId: String = "",
  val userName: String = "",
  val method: String = "BKASH", // BKASH, NAGAD
  val receiverNumber: String = "",
  val amount: Long = 0L,
  val status: String = "PENDING", // PENDING, APPROVED, REJECTED
  val adminNote: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TournamentMatch(
  @DocumentId val id: String = "",
  val createdBy: String = "",
  val title: String = "",
  val mode: String = "SQUAD",
  val mapName: String = "Bermuda",
  val rulesNote: String? = null,
  val mobileOnly: Boolean = true,
  val selfRegistrationOpen: Boolean = true,
  val entryFee: Long = 0L,
  val prizePool: Long = 0L,
  val perKillPrize: Long = 0L,
  val winPoints: Long = 12L,
  val killPoints: Long = 1L,
  val maxSlots: Long = 12L,
  val registeredCount: Long = 0L,
  val scheduledTime: String = "",
  val matchDate: String? = null,
  val matchTime: String? = null,
  val scheduledEpochMillis: Long? = null,
  val status: String = "UPCOMING", // UPCOMING, LIVE, COMPLETED, CANCELLED
  val published: Boolean = true,
  val winnerTeam: String? = null,
  val cancelReason: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RoomCredentials(
  @DocumentId val id: String = "",
  val roomId: String = "",
  val roomPassword: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MatchRegistration(
  @DocumentId val id: String = "",
  val matchId: String = "",
  val userId: String = "",
  val teamName: String = "",
  val playerNames: List<String> = emptyList(),
  val paidAmount: Long = 0L,
  val kills: Long = 0L,
  val placement: Long = 0L,
  val matchPoints: Long = 0L,
  val refunded: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TournamentStanding(
  @DocumentId val id: String = "",
  val userId: String = "",
  val teamName: String = "",
  val matchesPlayed: Long = 0L,
  val booyahWins: Long = 0L,
  val totalKills: Long = 0L,
  val placementPoints: Long = 0L,
  val killPoints: Long = 0L,
  val totalPoints: Long = 0L,
  val published: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
  @DocumentId val id: String = "",
  val userId: String = "",
  val userName: String = "",
  val subject: String = "",
  val status: String = "OPEN", // OPEN, REPLIED, RESOLVED
  val lastMessage: String = "",
  val unreadByAdmin: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SupportMessage(
  @DocumentId val id: String = "",
  val ticketId: String = "",
  val ticketOwnerId: String = "",
  val senderId: String = "",
  val senderName: String = "",
  val senderRole: String = "USER", // USER, ADMIN
  val text: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CheatReport(
  @DocumentId val id: String = "",
  val reporterId: String = "",
  val reporterName: String = "",
  val matchId: String? = null,
  val matchTitle: String? = null,
  val suspectUserId: String? = null,
  val suspectName: String = "",
  val suspectUid: String = "",
  val cheatType: String = "PANEL_AIMBOT", // PANEL_AIMBOT, WALLHACK_ESP, SPEED_FLY_HACK, PC_EMULATOR, TEAMING, OTHER
  val description: String = "",
  val status: String = "PENDING", // PENDING, BANNED, WARNED, DISMISSED
  val adminNote: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppSettings(
  @DocumentId val id: String = "",
  val bkashNumber: String = "01711-000111",
  val nagadNumber: String = "01811-000222",
  val announcementText: String = "RTY TOUR BD-তে স্বাগতম! মোবাইল-অনলি ম্যাচে জয়েন করুন (হ্যাক/প্যানেল/এমুলেটর নিষিদ্ধ)।",
  val antiCheatLockEnabled: Boolean = true,
  val referralBonusAmount: Long = 20L,
  val telegramChannelUrl: String = "https://t.me/rtytourbd",
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
  @DocumentId val id: String = "",
  val referrerId: String = "",
  val referredUserId: String = "",
  val referredName: String = "",
  val code: String = "",
  val bonusAmount: Long = 20L,
  val welcomeBonus: Long = 10L,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdminEntry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val email: String = "",
  val displayName: String? = null,
  val role: String = "ADMIN", // ADMIN, OFFICER
  val promotedBy: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OwnerWallet(
  @DocumentId val id: String = "",
  val walletBalance: Long = 0L,
  val totalCollected: Long = 0L,
  val totalWithdrawn: Long = 0L,
  val lastMatchId: String? = null,
  val lastOrderId: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OwnerWalletTransaction(
  @DocumentId val id: String = "",
  val type: String = "ENTRY_FEE_COLLECTED", // ENTRY_FEE_COLLECTED, MATCH_CANCEL_REFUND, DIAMOND_ORDER_COLLECTED, OWNER_WITHDRAW, TRANSFER_TO_PERSONAL
  val method: String = "WALLET", // WALLET, BKASH, NAGAD
  val amount: Long = 0L,
  val title: String = "",
  val matchId: String? = null,
  val orderId: String? = null,
  val payerUserId: String? = null,
  val note: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DiamondPackage(
  @DocumentId val id: String = "",
  val name: String = "",
  val gameName: String = "Free Fire",
  val diamonds: Long = 0L,
  val bonusDiamonds: Long = 0L,
  val priceBdt: Long = 0L,
  val category: String = "UID_TOPUP", // UID_TOPUP, MEMBERSHIP, AIRDROP
  val badgeText: String? = null,
  val imageBase64: String? = null,
  val startDate: String? = null,
  val endDate: String? = null,
  val active: Boolean = true,
  val sortOrder: Long = 10L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DiamondOrder(
  @DocumentId val id: String = "",
  val userId: String = "",
  val userName: String = "",
  val packageId: String = "",
  val packageName: String = "",
  val diamonds: Long = 0L,
  val priceBdt: Long = 0L,
  val ffUid: String = "",
  val ffIgn: String? = null,
  val paymentMethod: String = "WALLET", // WALLET, BKASH, NAGAD
  val senderNumber: String? = null,
  val trxId: String? = null,
  val status: String = "PENDING", // PENDING, PROCESSING, APPROVED, COMPLETED, REJECTED, CANCELLED
  val adminNote: String? = null,
  val refunded: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SuperAdminConfig(
  val superAdminUid: String = "",
  val superAdminEmail: String = "",
  val superAdminName: String = "",
  val transferredByUid: String? = null,
  val transferredByEmail: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NormalAdminSlot(
  @DocumentId val id: String = "",
  val slotId: String = "admin_1", // admin_1, admin_2, admin_3
  val slotNumber: Long = 1L, // 1, 2, 3
  val displayName: String = "",
  val email: String = "",
  val passwordHash: String = "",
  val role: String = "NORMAL_ADMIN",
  val active: Boolean = true,
  val createdBy: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdminActivityLog(
  @DocumentId val id: String = "",
  val actorUid: String = "",
  val actorName: String = "",
  val actorEmail: String = "",
  val actorRole: String = "SUPER_ADMIN", // SUPER_ADMIN, NORMAL_ADMIN
  val slotId: String? = null,
  val actionType: String = "CREATE_MATCH",
  val targetId: String? = null,
  val targetTitle: String = "",
  val details: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DeviceLock(
  @DocumentId val id: String = "",
  val deviceHash: String = "",
  val boundUserId: String = "",
  val boundEmail: String = "",
  val boundName: String = "",
  val locked: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

object ReferralCodeUtil {
  fun generateForUser(uid: String): String {
    val clean = uid.filter { it.isLetterOrDigit() }.uppercase()
    val suffix = if (clean.length >= 6) clean.takeLast(6) else clean.padStart(6, '7')
    return "RTY$suffix"
  }
}

object ScoringCalculator {
  fun placementPointsForRank(placement: Int, winPoints: Int): Int {
    return when (placement) {
      1 -> winPoints
      2 -> (winPoints * 0.75).toInt().coerceAtLeast(9)
      3 -> 8
      4 -> 7
      5 -> 6
      6 -> 5
      7 -> 4
      8 -> 3
      9 -> 2
      10 -> 1
      else -> 0
    }
  }

  fun calculateMatchPoints(placement: Int, kills: Int, winPoints: Int, killPoints: Int): Int {
    val pPts = if (placement > 0) placementPointsForRank(placement, winPoints) else 0
    val kPts = kills.coerceAtLeast(0) * killPoints.coerceAtLeast(1)
    return pPts + kPts
  }
}

object PasswordHashUtil {
  private fun sha256Hex(input: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
  }

  fun hashPassword(password: String): String {
    val saltBytes = ByteArray(16)
    SecureRandom().nextBytes(saltBytes)
    val saltHex = saltBytes.joinToString("") { "%02x".format(it) }
    val digestHex = sha256Hex("$saltHex:$password")
    return "$saltHex:$digestHex"
  }

  fun verifyPassword(password: String, storedHash: String?): Boolean {
    if (storedHash.isNullOrBlank()) return false
    val parts = storedHash.split(":", limit = 2)
    if (parts.size != 2) return false
    val expectedHex = sha256Hex("${parts[0]}:$password")
    return MessageDigest.isEqual(
      expectedHex.toByteArray(Charsets.UTF_8),
      parts[1].toByteArray(Charsets.UTF_8),
    )
  }
}
