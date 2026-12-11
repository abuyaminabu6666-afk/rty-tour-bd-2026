package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class TournamentRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  companion object {
    const val BOOTSTRAPPED_ADMIN_EMAIL = "abushyedrafi99@gmail.com"
    const val ORGANIZER_BKASH_NUMBER = "01711-000111"
    const val ORGANIZER_NAGAD_NUMBER = "01811-000222"
  }

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Google Sign-In required before accessing Firestore.")

  fun currentUserEmail(): String? = auth.currentUser?.email

  fun isCurrentUserAdminByEmail(): Boolean {
    val user = auth.currentUser ?: return false
    return user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
  }

  fun observeSuperAdminConfig(): Flow<SuperAdminConfig?> {
    if (auth.currentUser == null) return flowOf(null)
    return db.collection("app_config").document("super_admin")
      .snapshots()
      .map { snap ->
        if (snap.exists()) {
          snap.toObject(SuperAdminConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else {
          null
        }
      }
      .catch { emit(null) }
  }

  private suspend fun isCurrentUserSuperAdmin(): Boolean {
    val user = auth.currentUser ?: return false
    if (!user.isEmailVerified) return false
    val snap = db.collection("app_config").document("super_admin").get().await()
    return if (snap.exists()) {
      snap.getString("superAdminUid") == user.uid
    } else {
      isCurrentUserAdminByEmail()
    }
  }

  private fun observeNormalAdminSlotDoc(slotId: String): Flow<NormalAdminSlot?> =
    db.collection("normal_admins").document(slotId)
      .snapshots()
      .map { snap ->
        if (snap.exists()) {
          snap.toObject(NormalAdminSlot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else {
          null
        }
      }
      .catch { emit(null) }

  fun observeMyNormalAdminSlot(uid: String, email: String?): Flow<NormalAdminSlot?> {
    val cleanEmail = email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
    if (uid.isBlank() || cleanEmail == null || auth.currentUser?.isEmailVerified != true) {
      return flowOf(null)
    }
    return combine(
      observeNormalAdminSlotDoc("admin_1"),
      observeNormalAdminSlotDoc("admin_2"),
      observeNormalAdminSlotDoc("admin_3"),
    ) { s1, s2, s3 ->
      listOfNotNull(s1, s2, s3).firstOrNull { slot ->
        slot.role == "NORMAL_ADMIN" && slot.email.trim().lowercase() == cleanEmail
      }
    }.catch { emit(null) }
  }

  fun observeStaffRole(uid: String): Flow<String> {
    if (uid.isBlank() || auth.currentUser?.isEmailVerified != true) return flowOf("NONE")
    val mySlotFlow = observeMyNormalAdminSlot(uid, auth.currentUser?.email)

    return combine(observeSuperAdminConfig(), mySlotFlow) { superAdminCfg, slot ->
      val isSuper = if (superAdminCfg != null) {
        superAdminCfg.superAdminUid == uid
      } else {
        isCurrentUserAdminByEmail()
      }
      when {
        isSuper -> "SUPER_ADMIN"
        slot != null && slot.active && slot.role == "NORMAL_ADMIN" -> "NORMAL_ADMIN"
        else -> "NONE"
      }
    }
  }

  fun observeIsAdmin(uid: String): Flow<Boolean> =
    observeStaffRole(uid).map { it == "SUPER_ADMIN" }

  fun observeNormalAdminSlotsForSuperAdmin(uid: String): Flow<List<NormalAdminSlot>> = flow {
    require(uid.isNotBlank())
    emitAll(
      db.collection("normal_admins")
        .snapshots()
        .map { snap ->
          snap.toObjects(NormalAdminSlot::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.slotNumber }
        }
        .catch { emit(emptyList()) }
    )
  }

  fun observeAdminActivityLogs(uid: String): Flow<List<AdminActivityLog>> = flow {
    require(uid.isNotBlank())
    emitAll(
      db.collection("admin_activity_logs")
        .snapshots()
        .map { snap ->
          snap.toObjects(AdminActivityLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            .take(120)
        }
        .catch { emit(emptyList()) }
    )
  }

  private suspend fun resolveActorContext(): Triple<String, String?, String> {
    val user = auth.currentUser ?: return Triple("NONE", null, "Admin")
    val email = (user.email ?: "").trim().lowercase()
    if (isCurrentUserSuperAdmin()) {
      val userSnap = runCatching { db.collection("users").document(user.uid).get().await() }.getOrNull()
      val name = (userSnap?.getString("displayName")?.takeIf { it.isNotBlank() }
        ?: user.displayName?.takeIf { it.isNotBlank() }
        ?: "Super Admin").take(80)
      return Triple("SUPER_ADMIN", null, name)
    }
    for (slotId in listOf("admin_1", "admin_2", "admin_3")) {
      val snap = runCatching { db.collection("normal_admins").document(slotId).get().await() }.getOrNull()
      if (snap != null && snap.exists() &&
        snap.getBoolean("active") == true &&
        snap.getString("role") == "NORMAL_ADMIN" &&
        snap.getString("email")?.trim()?.lowercase() == email
      ) {
        val name = (snap.getString("displayName")?.takeIf { it.isNotBlank() } ?: "Normal Admin").take(80)
        return Triple("NORMAL_ADMIN", slotId, name)
      }
    }
    return Triple("NONE", null, "User")
  }

  private suspend fun recordAdminActivity(
    actionType: String,
    targetId: String? = null,
    targetTitle: String,
    details: String? = null,
  ) {
    try {
      val user = auth.currentUser ?: return
      val (role, slotId, actorName) = resolveActorContext()
      if (role !in listOf("SUPER_ADMIN", "NORMAL_ADMIN")) return
      val logId = "log_${UUID.randomUUID().toString().replace("-", "").take(16)}"
      val payload = mutableMapOf<String, Any>(
        "actorUid" to user.uid,
        "actorName" to actorName.take(80),
        "actorEmail" to (user.email ?: "admin@rtytourbd.app").trim().lowercase().take(150),
        "actorRole" to role,
        "actionType" to actionType,
        "targetTitle" to targetTitle.trim().ifBlank { actionType }.take(160),
        "createdAt" to FieldValue.serverTimestamp(),
      )
      if (slotId != null) payload["slotId"] = slotId
      val cleanTargetId = targetId?.trim()?.takeIf { it.isNotBlank() }?.take(128)
      if (cleanTargetId != null) payload["targetId"] = cleanTargetId
      val cleanDetails = details?.trim()?.takeIf { it.isNotBlank() }?.take(300)
      if (cleanDetails != null) payload["details"] = cleanDetails
      db.collection("admin_activity_logs").document(logId).set(payload).await()
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      // Best-effort audit log; never crash caller
    }
  }

  suspend fun ensureUserProfile(
    deviceHash: String? = null,
    securityStatus: String = "CLEAN",
    preferredEmail: String? = null,
    preferredPhone: String? = null,
    preferredPassHash: String? = null,
  ): Result<Unit> {
    val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
    val docPath = "users/${user.uid}"
    return try {
      val docRef = db.collection("users").document(user.uid)
      val snap = docRef.get().await()
      val safeStatus = if (securityStatus in listOf("CLEAN", "EMULATOR", "TAMPERED")) securityStatus else "CLEAN"
      val safeHash = deviceHash?.take(80)
      val cleanPreferredEmail = preferredEmail?.trim()?.takeIf { it.length in 5..150 && it.contains("@") }
      val cleanPreferredPhone = preferredPhone?.trim()?.takeIf { it.length in 10..20 }
      val cleanPreferredPassHash = preferredPassHash?.trim()?.takeIf { it.length in 10..160 && it.contains(":") }
      val myReferralCode = ReferralCodeUtil.generateForUser(user.uid)
      val displayNameForCode = (user.displayName?.takeIf { it.isNotBlank() } ?: "Player").take(80)
      if (!snap.exists()) {
        val email = (cleanPreferredEmail ?: user.email?.takeIf { it.isNotBlank() } ?: "player@rtytourbd.app").take(150)
        val payload =
          mapOf(
            "userId" to user.uid,
            "displayName" to displayNameForCode,
            "email" to email,
            "photoUrl" to user.photoUrl?.toString()?.take(500),
            "phone" to cleanPreferredPhone,
            "withdrawPassHash" to cleanPreferredPassHash,
            "referralCode" to myReferralCode,
            "referralCount" to 0L,
            "referralEarnings" to 0L,
            "accountCompleted" to false,
            "deviceHash" to safeHash,
            "securityStatus" to safeStatus,
            "cheatStrikes" to 0L,
            "banned" to false,
            "walletBalance" to 0L,
            "totalDeposited" to 0L,
            "totalSpent" to 0L,
            "totalWithdrawn" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
        docRef.set(payload).await()
        ensureReferralCodeDirectoryEntry(myReferralCode, user.uid, displayNameForCode)
      } else {
        val existingCode = snap.getString("referralCode")?.takeIf { it.isNotBlank() }
        val codeToEnsure = existingCode ?: myReferralCode
        val updateMap = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (safeHash != null) {
          updateMap["deviceHash"] = safeHash
          updateMap["securityStatus"] = safeStatus
        }
        if (existingCode == null) {
          updateMap["referralCode"] = codeToEnsure
        }
        val alreadyCompleted = snap.getBoolean("accountCompleted") == true
        if (!alreadyCompleted && cleanPreferredEmail != null) {
          updateMap["email"] = cleanPreferredEmail
        }
        if (!alreadyCompleted && cleanPreferredPhone != null) {
          updateMap["phone"] = cleanPreferredPhone
        }
        if (!alreadyCompleted && cleanPreferredPassHash != null && snap.getString("withdrawPassHash").isNullOrBlank()) {
          updateMap["withdrawPassHash"] = cleanPreferredPassHash
        }
        if (updateMap.size > 1) {
          docRef.update(updateMap).await()
        }
        val existingDisplayName = snap.getString("displayName")?.takeIf { it.isNotBlank() } ?: displayNameForCode
        ensureReferralCodeDirectoryEntry(codeToEnsure, user.uid, existingDisplayName)
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateUserAccountProfile(
    displayName: String,
    email: String,
    ffIgn: String,
    ffUid: String,
    phone: String,
    newPassword: String? = null,
    deviceHash: String? = null,
  ): Result<Unit> {
    var docPath = "users"
    return try {
      val user = auth.currentUser ?: throw IllegalStateException("অ্যাকাউন্ট লগইন করা নেই")
      val uid = user.uid
      val cleanName = displayName.trim()
      val cleanEmail = email.trim()
      val cleanIgn = ffIgn.trim()
      val cleanUid = ffUid.trim()
      val cleanPhone = phone.trim()
      val cleanPassword = newPassword?.trim()?.takeIf { it.isNotEmpty() }

      require(cleanName.length in 2..80) { "আপনার নাম কমপক্ষে ২ অক্ষরের হতে হবে" }
      require(cleanEmail.length in 5..150 && android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        "সঠিক ইমেইল ঠিকানা লিখুন"
      }
      require(cleanIgn.length in 2..60) { "আপনার গেমের নাম (IGN) দিন" }
      require(cleanUid.length in 4..30) { "সঠিক Free Fire UID দিন" }
      require(cleanPhone.count(Char::isDigit) in 10..15 && cleanPhone.length in 10..20) {
        "সঠিক মোবাইল নম্বর দিন (১১ ডিজিট)"
      }
      if (cleanPassword != null) {
        require(cleanPassword.length in 4..20) { "পাসওয়ার্ড কমপক্ষে ৪ থেকে ২০ অক্ষরের হতে হবে" }
      }

      val docRef = db.collection("users").document(uid)
      docPath = docRef.path
      val userSnap = docRef.get().await()
      val alreadyCompleted = userSnap.getBoolean("accountCompleted") == true
      val existingRegHash = userSnap.getString("registeredDeviceHash")?.takeIf { it.isNotBlank() }
      val effectiveDeviceHash =
        deviceHash?.trim()?.takeIf { it.isNotBlank() && it != "DEV-CHECKING" }?.take(80)
          ?: userSnap.getString("deviceHash")?.trim()?.takeIf { it.isNotBlank() && it != "DEV-CHECKING" }?.take(80)

      val updates =
        mutableMapOf<String, Any>(
          "displayName" to cleanName,
          "email" to cleanEmail,
          "ffIgn" to cleanIgn,
          "ffUid" to cleanUid,
          "phone" to cleanPhone,
          "accountCompleted" to true,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (cleanPassword != null) {
        updates["withdrawPassHash"] = PasswordHashUtil.hashPassword(cleanPassword)
      }
      if (!effectiveDeviceHash.isNullOrBlank()) {
        updates["deviceHash"] = effectiveDeviceHash
        if (!alreadyCompleted && existingRegHash == null) {
          updates["registeredDeviceHash"] = effectiveDeviceHash
        }
      }

      if (!alreadyCompleted && !effectiveDeviceHash.isNullOrBlank() && !isCurrentUserSuperAdmin()) {
        val lockRef = db.collection("device_locks").document(effectiveDeviceHash)
        val lockSnap = lockRef.get().await()
        val existingBoundUid = lockSnap.getString("boundUserId")
        if (lockSnap.exists() && existingBoundUid != null && existingBoundUid != uid) {
          throw IllegalStateException("এই ডিভাইসে ইতিমধ্যেই একটি আইডি রেজিস্টার করা হয়েছে। একই ডিভাইসে দুইবার রেজিস্টার করা যাবে না।")
        }
        val batch = db.batch()
        batch.update(docRef, updates)
        if (!lockSnap.exists()) {
          batch.set(
            lockRef,
            mapOf(
              "deviceHash" to effectiveDeviceHash,
              "boundUserId" to uid,
              "boundEmail" to cleanEmail.lowercase().take(150),
              "boundName" to cleanName.take(80),
              "locked" to true,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        batch.commit().await()
      } else {
        docRef.update(updates).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  private fun <T> Flow<T>.handleFirestoreStreamError(op: OperationType, path: String, uid: String): Flow<T> =
    catch { error ->
      val firestoreError =
        generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val exceptionToLog = firestoreError ?: (error as? Exception)
      if (exceptionToLog != null && auth.currentUser?.uid == uid) {
        handleFirestoreError(exceptionToLog, op, path)
      }
      throw error
    }

  fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
    require(uid.isNotBlank())
    val path = "users/$uid"
    emitAll(
      db.collection("users").document(uid)
        .snapshots()
        .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .handleFirestoreStreamError(OperationType.GET, path, uid)
    )
  }

  fun observeAppSettings(uid: String): Flow<AppSettings> = flow {
    require(uid.isNotBlank())
    val path = "app_config/settings"
    emitAll(
      db.collection("app_config").document("settings")
        .snapshots()
        .map { snap ->
          if (snap.exists()) {
            snap.toObject(AppSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: AppSettings()
          } else {
            AppSettings()
          }
        }
        .handleFirestoreStreamError(OperationType.GET, path, uid)
    )
  }

  suspend fun ensureOwnerWallet(): Result<Unit> {
    val docPath = "app_config/owner_wallet"
    return try {
      if (!isCurrentUserSuperAdmin()) return Result.success(Unit)
      val ref = db.collection("app_config").document("owner_wallet")
      val snap = ref.get().await()
      if (!snap.exists()) {
        ref.set(
          mapOf(
            "walletBalance" to 0L,
            "totalCollected" to 0L,
            "totalWithdrawn" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  fun observeOwnerWallet(uid: String): Flow<OwnerWallet> = flow {
    require(uid.isNotBlank())
    val path = "app_config/owner_wallet"
    emitAll(
      db.collection("app_config").document("owner_wallet")
        .snapshots()
        .map { snap ->
          if (snap.exists()) {
            snap.toObject(OwnerWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: OwnerWallet()
          } else {
            OwnerWallet()
          }
        }
        .handleFirestoreStreamError(OperationType.GET, path, uid)
    )
  }

  fun observeOwnerWalletTransactions(uid: String): Flow<List<OwnerWalletTransaction>> = flow {
    require(uid.isNotBlank())
    val path = "app_config/owner_wallet/transactions"
    emitAll(
      db.collection("app_config").document("owner_wallet").collection("transactions")
        .snapshots()
        .map { snap ->
          snap.toObjects(OwnerWalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  suspend fun withdrawFromOwnerWallet(
    amount: Long,
    method: String,
    noteOrNumber: String,
    transferToPersonal: Boolean,
  ): Result<Unit> {
    val docPath = "app_config/owner_wallet"
    return try {
      val uid = requireUserId()
      check(isCurrentUserSuperAdmin()) { "শুধুমাত্র বর্তমান সুপার অ্যাডমিন (Super Admin) এই ওয়ালেট ব্যবহার করতে পারবেন" }
      require(amount in 10..1000000) { "সঠিক পরিমাণ লিখুন (৳১০ - ৳১০,০০,০০০)" }
      require(method in listOf("WALLET", "BKASH", "NAGAD")) { "পেমেন্ট মাধ্যম সঠিক নয়" }

      val ownerWalletRef = db.collection("app_config").document("owner_wallet")
      val userRef = db.collection("users").document(uid)
      val otxId = "otx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
      val otxRef = ownerWalletRef.collection("transactions").document(otxId)
      val utxId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
      val utxRef = userRef.collection("transactions").document(utxId)
      val cleanNote = noteOrNumber.trim().take(200)

      db.runTransaction { tx ->
        val ownerSnap = tx.get(ownerWalletRef)
        check(ownerSnap.exists()) { "মালিকের ওয়ালেট এখনো তৈরি হয়নি" }
        val ownerBal = ownerSnap.getLong("walletBalance") ?: 0L
        val ownerWithdrawn = ownerSnap.getLong("totalWithdrawn") ?: 0L
        require(ownerBal >= amount) { "মালিকের ওয়ালেটে পর্যাপ্ত ব্যালেন্স নেই (বর্তমান ৳$ownerBal)" }

        val userSnap = if (transferToPersonal) tx.get(userRef) else null
        if (transferToPersonal) {
          check(userSnap != null && userSnap.exists()) { "আপনার ইউজার প্রোফাইল পাওয়া যায়নি" }
        }

        tx.update(
          ownerWalletRef,
          mapOf(
            "walletBalance" to ownerBal - amount,
            "totalWithdrawn" to ownerWithdrawn + amount,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )

        val ownerTxData =
          mutableMapOf<String, Any>(
            "type" to if (transferToPersonal) "TRANSFER_TO_PERSONAL" else "OWNER_WITHDRAW",
            "method" to if (transferToPersonal) "WALLET" else method,
            "amount" to amount,
            "title" to if (transferToPersonal) {
              "নিজের ওয়ালেটে ট্রান্সফার"
            } else {
              "${if (method == "BKASH") "bKash" else "Nagad"} ক্যাশ-আউট${if (cleanNote.isNotBlank()) " ($cleanNote)" else ""}"
            }.take(160),
            "createdAt" to FieldValue.serverTimestamp(),
          )
        if (cleanNote.isNotBlank()) {
          ownerTxData["note"] = cleanNote
        }
        tx.set(otxRef, ownerTxData)

        if (transferToPersonal && userSnap != null) {
          val myBal = userSnap.getLong("walletBalance") ?: 0L
          tx.update(
            userRef,
            mapOf(
              "walletBalance" to myBal + amount,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          tx.set(
            utxRef,
            mapOf(
              "userId" to uid,
              "type" to "OWNER_PAYOUT",
              "method" to "WALLET",
              "amount" to amount,
              "title" to "মালিকের আয় ওয়ালেট থেকে প্রাপ্তি",
              "referenceId" to "owner_wallet",
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        null
      }.await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  private suspend fun ensureReferralCodeDirectoryEntry(
    code: String,
    uid: String,
    displayName: String,
  ) {
    try {
      val codeRef = db.collection("referral_codes").document(code)
      val snap = codeRef.get().await()
      if (!snap.exists()) {
        codeRef.set(
          mapOf(
            "code" to code,
            "userId" to uid,
            "displayName" to displayName.ifBlank { "Player" }.take(80),
            "createdAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      // Non-fatal if already registered
    }
  }

  fun observeUserReferrals(uid: String): Flow<List<ReferralRecord>> = flow {
    require(uid.isNotBlank())
    val path = "referrals"
    emitAll(
      db.collection(path)
        .whereEqualTo("referrerId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  suspend fun applyReferralCode(rawCode: String): Result<Pair<Long, Long>> {
    var docPath = "referrals"
    return try {
      val uid = requireUserId()
      val cleanCode = rawCode.trim().uppercase()
      require(cleanCode.length in 4..24 && cleanCode.all { it.isLetterOrDigit() || it == '_' }) {
        "সঠিক রেফার কোড দিন (যেমন: RTYXXXXXX)"
      }

      val codeSnap = db.collection("referral_codes").document(cleanCode).get().await()
      check(codeSnap.exists()) { "দুঃখিত, '$cleanCode' রেফার কোডটি খুঁজে পাওয়া যায়নি!" }
      val referrerId = codeSnap.getString("userId")?.takeIf { it.isNotBlank() }
        ?: throw IllegalStateException("রেফার কোডটি বৈধ নয়")
      require(referrerId != uid) { "নিজের রেফার কোড নিজে ব্যবহার করা যাবে না!" }

      val settingsSnap = db.collection("app_config").document("settings").get().await()
      val bonusAmount =
        if (settingsSnap.exists() && settingsSnap.contains("referralBonusAmount")) {
          (settingsSnap.getLong("referralBonusAmount") ?: 20L).coerceIn(0L, 500L)
        } else {
          20L
        }
      val welcomeBonus = if (bonusAmount >= 10L) 10L else bonusAmount

      val myUserRef = db.collection("users").document(uid)
      val referrerUserRef = db.collection("users").document(referrerId)
      val referralDocRef = db.collection("referrals").document(uid)
      docPath = referralDocRef.path

      db.runTransaction { tx ->
        val refSnap = tx.get(referralDocRef)
        check(!refSnap.exists()) { "আপনি ইতিমধ্যেই একটি রেফার কোড ব্যবহার করেছেন" }

        val mySnap = tx.get(myUserRef)
        check(mySnap.exists()) { "ইউজার প্রোফাইল পাওয়া যায়নি" }
        check(mySnap.getString("referredByUserId").isNullOrBlank()) { "আপনি ইতিমধ্যেই রেফার কোড ব্যবহার করেছেন" }

        val referrerSnap = tx.get(referrerUserRef)
        check(referrerSnap.exists()) { "রেফারকারী ইউজার পাওয়া যায়নি" }

        val myName = mySnap.getString("displayName")?.takeIf { it.isNotBlank() } ?: "Player"
        val myBalance = mySnap.getLong("walletBalance") ?: 0L

        val refBalance = referrerSnap.getLong("walletBalance") ?: 0L
        val prevCount = referrerSnap.getLong("referralCount") ?: 0L
        val prevEarnings = referrerSnap.getLong("referralEarnings") ?: 0L

        tx.set(
          referralDocRef,
          mapOf(
            "referrerId" to referrerId,
            "referredUserId" to uid,
            "referredName" to myName.take(80),
            "code" to cleanCode,
            "bonusAmount" to bonusAmount,
            "welcomeBonus" to welcomeBonus,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )

        tx.update(
          myUserRef,
          mapOf(
            "referredByUserId" to referrerId,
            "referredByCode" to cleanCode,
            "walletBalance" to myBalance + welcomeBonus,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )

        tx.update(
          referrerUserRef,
          mapOf(
            "walletBalance" to refBalance + bonusAmount,
            "referralCount" to prevCount + 1L,
            "referralEarnings" to prevEarnings + bonusAmount,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )

        if (bonusAmount > 0L) {
          val refTxId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
          tx.set(
            referrerUserRef.collection("transactions").document(refTxId),
            mapOf(
              "userId" to referrerId,
              "type" to "REFERRAL_BONUS",
              "method" to "REFERRAL",
              "amount" to bonusAmount,
              "title" to "রেফার বোনাস ($myName)",
              "referenceId" to uid,
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
        }

        if (welcomeBonus > 0L) {
          val myTxId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
          tx.set(
            myUserRef.collection("transactions").document(myTxId),
            mapOf(
              "userId" to uid,
              "type" to "REFERRAL_BONUS",
              "method" to "REFERRAL",
              "amount" to welcomeBonus,
              "title" to "রেফার ওয়েলকাম বোনাস ($cleanCode)",
              "referenceId" to referrerId,
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        null
      }.await()

      Result.success(Pair(welcomeBonus, bonusAmount))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateAppSettings(
    bkashNumber: String,
    nagadNumber: String,
    announcementText: String,
    antiCheatLockEnabled: Boolean,
    referralBonusAmount: Long = 20L,
    telegramChannelUrl: String = "https://t.me/rtytourbd",
  ): Result<Unit> {
    val docPath = "app_config/settings"
    return try {
      requireUserId()
      val cleanBkash = bkashNumber.trim()
      val cleanNagad = nagadNumber.trim()
      val cleanAnnouncement = announcementText.trim()
      val cleanTelegram = telegramChannelUrl.trim().take(200)
      require(cleanBkash.length in 10..25) { "সঠিক বিকাশ নম্বর দিন" }
      require(cleanNagad.length in 10..25) { "সঠিক নগদ নম্বর দিন" }
      require(cleanAnnouncement.length in 2..240) { "ঘোষণা টেক্সট ২-২৪০ অক্ষরের মধ্যে দিন" }
      require(referralBonusAmount in 0..500) { "রেফার বোনাস ০ থেকে ৳৫০০ এর মধ্যে হতে হবে" }
      if (cleanTelegram.isNotEmpty()) {
        require(
          cleanTelegram.startsWith("https://t.me/", ignoreCase = true) ||
            cleanTelegram.startsWith("https://telegram.me/", ignoreCase = true) ||
            cleanTelegram.startsWith("tg://", ignoreCase = true)
        ) {
          "টেলিগ্রাম লিংকটি https://t.me/... ফরম্যাটে দিন"
        }
      }

      val payload = mutableMapOf<String, Any>(
        "bkashNumber" to cleanBkash,
        "nagadNumber" to cleanNagad,
        "announcementText" to cleanAnnouncement,
        "antiCheatLockEnabled" to antiCheatLockEnabled,
        "referralBonusAmount" to referralBonusAmount,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (cleanTelegram.isNotEmpty()) {
        payload["telegramChannelUrl"] = cleanTelegram
      }
      db.collection("app_config").document("settings").set(payload).await()
      recordAdminActivity(
        actionType = "UPDATE_SETTINGS",
        targetId = "settings",
        targetTitle = "অ্যাপ সেটিংস আপডেট",
        details = "AntiCheat=$antiCheatLockEnabled • Refer=৳$referralBonusAmount",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  fun observeAllUsersForAdmin(uid: String): Flow<List<UserProfile>> = flow {
    require(uid.isNotBlank())
    val path = "users"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(
              compareByDescending<UserProfile> { it.banned }
                .thenByDescending { it.securityStatus != "CLEAN" }
                .thenByDescending { it.cheatStrikes }
                .thenBy { it.displayName }
            )
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  fun observeUserCheatReports(uid: String): Flow<List<CheatReport>> = flow {
    require(uid.isNotBlank())
    val path = "cheat_reports"
    emitAll(
      db.collection(path)
        .whereEqualTo("reporterId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(CheatReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  fun observeAllCheatReportsForAdmin(uid: String): Flow<List<CheatReport>> = flow {
    require(uid.isNotBlank())
    val path = "cheat_reports"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap.toObjects(CheatReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(
              compareBy<CheatReport> { if (it.status == "PENDING") 0 else 1 }
                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
            )
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  fun observeTransactions(uid: String): Flow<List<WalletTransaction>> = flow {
    require(uid.isNotBlank())
    val path = "users/$uid/transactions"
    emitAll(
      db.collection("users").document(uid).collection("transactions")
        .snapshots()
        .map { snap ->
          snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  fun observeUserDeposits(uid: String): Flow<List<DepositRequest>> = flow {
    require(uid.isNotBlank())
    val path = "deposit_requests"
    emitAll(
      db.collection(path)
        .whereEqualTo("userId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(DepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  fun observeAllDepositsForAdmin(uid: String): Flow<List<DepositRequest>> = flow {
    require(uid.isNotBlank())
    val path = "deposit_requests"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap.toObjects(DepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  fun observeUserWithdraws(uid: String): Flow<List<WithdrawRequest>> = flow {
    require(uid.isNotBlank())
    val path = "withdraw_requests"
    emitAll(
      db.collection(path)
        .whereEqualTo("userId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(WithdrawRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  fun observeAllWithdrawsForAdmin(uid: String): Flow<List<WithdrawRequest>> = flow {
    require(uid.isNotBlank())
    val path = "withdraw_requests"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap.toObjects(WithdrawRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  fun observeMatches(uid: String): Flow<List<TournamentMatch>> = flow {
    require(uid.isNotBlank())
    val path = "matches"
    emitAll(
      db.collection(path)
        .whereEqualTo("published", true)
        .snapshots()
        .map { snap ->
          snap.toObjects(TournamentMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(
              compareBy<TournamentMatch>(
                {
                  when (it.status) {
                    "LIVE" -> 0
                    "UPCOMING" -> 1
                    else -> 2
                  }
                },
                { -(it.createdAt?.seconds ?: 0L) }
              )
            )
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  fun observeAllMatchesForAdmin(uid: String): Flow<List<TournamentMatch>> = flow {
    require(uid.isNotBlank())
    val path = "matches"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap.toObjects(TournamentMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(
              compareBy<TournamentMatch>(
                {
                  when {
                    it.status == "LIVE" -> 0
                    it.status == "UPCOMING" && it.published -> 1
                    !it.published && it.status in listOf("UPCOMING", "LIVE") -> 2
                    it.status == "COMPLETED" -> 3
                    else -> 4
                  }
                },
                { -(it.createdAt?.seconds ?: 0L) }
              )
            )
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  fun observeMatch(matchId: String, uid: String): Flow<TournamentMatch?> = flow {
    require(uid.isNotBlank() && matchId.isNotBlank())
    val path = "matches/$matchId"
    emitAll(
      db.collection("matches").document(matchId)
        .snapshots()
        .map { snap -> snap.toObject(TournamentMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .handleFirestoreStreamError(OperationType.GET, path, uid)
    )
  }

  fun observeRegistrations(matchId: String, uid: String): Flow<List<MatchRegistration>> = flow {
    require(uid.isNotBlank() && matchId.isNotBlank())
    val path = "matches/$matchId/registrations"
    emitAll(
      db.collection("matches").document(matchId).collection("registrations")
        .whereEqualTo("matchId", matchId)
        .snapshots()
        .map { snap ->
          snap.toObjects(MatchRegistration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(
              compareByDescending<MatchRegistration> { it.matchPoints }
                .thenByDescending { it.kills }
                .thenBy { if (it.placement == 0L) Long.MAX_VALUE else it.placement }
            )
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  fun observeMyRegistrationExists(matchId: String, uid: String): Flow<Boolean> {
    if (uid.isBlank() || matchId.isBlank()) return flowOf(false)
    return db.collection("matches").document(matchId)
      .collection("registrations").document(uid)
      .snapshots()
      .map { it.exists() }
      .catch { emit(false) }
  }

  fun observeRoomCredentials(matchId: String, uid: String): Flow<RoomCredentials?> = flow {
    require(uid.isNotBlank() && matchId.isNotBlank())
    val path = "matches/$matchId/room/credentials"
    emitAll(
      db.collection("matches").document(matchId).collection("room").document("credentials")
        .snapshots()
        .map { snap ->
          if (snap.exists()) {
            snap.toObject(RoomCredentials::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else null
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
            // Expected when user has not joined this match yet
            emit(null)
          } else {
            if (firestoreError == null && error is CancellationException) throw error
            throw error
          }
        }
    )
  }

  fun observeStandings(uid: String): Flow<List<TournamentStanding>> = flow {
    require(uid.isNotBlank())
    val path = "standings"
    emitAll(
      db.collection(path)
        .whereEqualTo("published", true)
        .snapshots()
        .map { snap ->
          snap.toObjects(TournamentStanding::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(
              compareByDescending<TournamentStanding> { it.totalPoints }
                .thenByDescending { it.booyahWins }
                .thenByDescending { it.totalKills }
            )
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  fun observeUserTickets(uid: String): Flow<List<SupportTicket>> = flow {
    require(uid.isNotBlank())
    val path = "support_tickets"
    emitAll(
      db.collection(path)
        .whereEqualTo("userId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  fun observeAllTicketsForAdmin(uid: String): Flow<List<SupportTicket>> = flow {
    require(uid.isNotBlank())
    val path = "support_tickets"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(
              compareByDescending<SupportTicket> { it.unreadByAdmin }
                .thenByDescending { it.updatedAt ?: Timestamp(0, 0) }
            )
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  fun observeTicketMessages(ticketId: String, ticketOwnerId: String, currentUid: String): Flow<List<SupportMessage>> = flow {
    require(currentUid.isNotBlank() && ticketId.isNotBlank() && ticketOwnerId.isNotBlank())
    val path = "support_tickets/$ticketId/messages"
    emitAll(
      db.collection("support_tickets").document(ticketId).collection("messages")
        .whereEqualTo("ticketOwnerId", ticketOwnerId)
        .snapshots()
        .map { snap ->
          snap.toObjects(SupportMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.createdAt ?: Timestamp(0, 0) }
        }
        .handleFirestoreStreamError(OperationType.LIST, path, currentUid)
    )
  }

  suspend fun submitDepositRequest(
    userName: String,
    method: String,
    senderNumber: String,
    trxId: String,
    amount: Long,
  ): Result<Unit> {
    var docPath = "deposit_requests"
    return try {
      val uid = requireUserId()
      val cleanNumber = senderNumber.trim()
      val cleanTrx = trxId.trim().uppercase()
      require(method in listOf("BKASH", "NAGAD")) { "পেমেন্ট মাধ্যম সঠিক নয়" }
      require(cleanNumber.length in 10..20) { "সঠিক মোবাইল নম্বর দিন (১১ ডিজিট)" }
      require(cleanTrx.length in 4..50) { "সঠিক Transaction ID (TrxID) দিন" }
      require(amount in 10..100000) { "টাকার পরিমাণ ৳১০ থেকে ৳১,০০,০০০ এর মধ্যে হতে হবে" }

      val reqId = "dep_${UUID.randomUUID().toString().replace("-", "").take(16)}"
      val docRef = db.collection("deposit_requests").document(reqId)
      docPath = docRef.path

      val payload =
        mapOf(
          "userId" to uid,
          "userName" to userName.trim().ifBlank { "Player" }.take(80),
          "method" to method,
          "senderNumber" to cleanNumber,
          "trxId" to cleanTrx,
          "amount" to amount,
          "status" to "PENDING",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun approveOrRejectDeposit(request: DepositRequest, approve: Boolean, adminNote: String? = null): Result<Unit> {
    val docPath = "deposit_requests/${request.id}"
    return try {
      requireUserId()
      require(request.id.isNotBlank() && request.userId.isNotBlank())
      val reqRef = db.collection("deposit_requests").document(request.id)
      val userRef = db.collection("users").document(request.userId)
      val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
      val txRef = userRef.collection("transactions").document(txId)

      db.runTransaction { tx ->
        val reqSnap = tx.get(reqRef)
        check(reqSnap.exists()) { "Deposit request not found" }
        check(reqSnap.getString("status") == "PENDING") { "এই অনুরোধটি আগেই প্রক্রিয়া করা হয়েছে" }

        val userSnap = if (approve) tx.get(userRef) else null

        val updateMap =
          mutableMapOf<String, Any>(
            "status" to if (approve) "APPROVED" else "REJECTED",
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        if (!adminNote.isNullOrBlank()) {
          updateMap["adminNote"] = adminNote.trim().take(200)
        }
        tx.update(reqRef, updateMap)

        if (approve) {
          val currentBalance = userSnap?.getLong("walletBalance") ?: 0L
          val currentDeposited = userSnap?.getLong("totalDeposited") ?: 0L
          tx.update(
            userRef,
            mapOf(
              "walletBalance" to currentBalance + request.amount,
              "totalDeposited" to currentDeposited + request.amount,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          val methodName = if (request.method == "BKASH") "bKash" else "Nagad"
          tx.set(
            txRef,
            mapOf(
              "userId" to request.userId,
              "type" to "DEPOSIT",
              "method" to request.method,
              "amount" to request.amount,
              "title" to "$methodName ডিপোজিট অনুমোদিত",
              "referenceId" to request.trxId,
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        null
      }.await()

      recordAdminActivity(
        actionType = "DEPOSIT_DECISION",
        targetId = request.id,
        targetTitle = "${request.userName} • ৳${request.amount}",
        details = if (approve) "APPROVED (${request.method})" else "REJECTED (${request.method})",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun setOrUpdateWithdrawPassword(
    currentPassword: String?,
    newPassword: String,
  ): Result<Unit> {
    var docPath = "users"
    return try {
      val uid = requireUserId()
      val cleanNew = newPassword.trim()
      require(cleanNew.length in 4..20) { "উইথড্র পাসওয়ার্ড কমপক্ষে ৪ থেকে ২০ অক্ষরের হতে হবে" }

      val userRef = db.collection("users").document(uid)
      docPath = userRef.path
      db.runTransaction { tx ->
        val snap = tx.get(userRef)
        check(snap.exists()) { "ইউজার প্রোফাইল পাওয়া যায়নি" }
        val existingHash = snap.getString("withdrawPassHash")
        if (!existingHash.isNullOrBlank()) {
          require(!currentPassword.isNullOrBlank() && PasswordHashUtil.verifyPassword(currentPassword.trim(), existingHash)) {
            "বর্তমান উইথড্র পাসওয়ার্ডটি সঠিক নয়"
          }
        }
        tx.update(
          userRef,
          mapOf(
            "withdrawPassHash" to PasswordHashUtil.hashPassword(cleanNew),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        null
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun submitWithdrawRequest(
    userName: String,
    method: String,
    receiverNumber: String,
    amount: Long,
    withdrawPassword: String,
  ): Result<Unit> {
    var docPath = "withdraw_requests"
    return try {
      val uid = requireUserId()
      val cleanNumber = receiverNumber.trim()
      val cleanPassword = withdrawPassword.trim()
      require(method in listOf("BKASH", "NAGAD")) { "পেমেন্ট মাধ্যম সঠিক নয়" }
      require(cleanNumber.count(Char::isDigit) in 10..15 && cleanNumber.length in 10..20) {
        "সঠিক বিকাশ/নগদ নম্বর দিন (১১ ডিজিট)"
      }
      require(amount in 50..50000) { "উইথড্র পরিমাণ ৳৫০ থেকে ৳৫০,০০০ এর মধ্যে হতে হবে" }
      require(cleanPassword.length in 4..20) { "সঠিক উইথড্র পাসওয়ার্ড দিন" }

      val userRef = db.collection("users").document(uid)
      val reqId = "wd_${UUID.randomUUID().toString().replace("-", "").take(16)}"
      val reqRef = db.collection("withdraw_requests").document(reqId)
      val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
      val txRef = userRef.collection("transactions").document(txId)
      docPath = reqRef.path

      db.runTransaction { tx ->
        val userSnap = tx.get(userRef)
        check(userSnap.exists()) { "ইউজার প্রোফাইল পাওয়া যায়নি" }
        val passHash = userSnap.getString("withdrawPassHash")
        require(!passHash.isNullOrBlank()) { "উইথড্র করার আগে আপনার উইথড্র পাসওয়ার্ড সেট করুন" }
        require(PasswordHashUtil.verifyPassword(cleanPassword, passHash)) { "উইথড্র পাসওয়ার্ড ভুল হয়েছে!" }

        val balance = userSnap.getLong("walletBalance") ?: 0L
        val currentWithdrawn = userSnap.getLong("totalWithdrawn") ?: 0L
        require(balance >= amount) { "আপনার ওয়ালেটে পর্যাপ্ত ব্যালেন্স নেই (বর্তমান ৳$balance)" }

        tx.update(
          userRef,
          mapOf(
            "walletBalance" to balance - amount,
            "totalWithdrawn" to currentWithdrawn + amount,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )

        tx.set(
          reqRef,
          mapOf(
            "userId" to uid,
            "userName" to userName.trim().ifBlank { "Player" }.take(80),
            "method" to method,
            "receiverNumber" to cleanNumber,
            "amount" to amount,
            "status" to "PENDING",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )

        val methodName = if (method == "BKASH") "bKash" else "Nagad"
        tx.set(
          txRef,
          mapOf(
            "userId" to uid,
            "type" to "WITHDRAW",
            "method" to method,
            "amount" to amount,
            "title" to "$methodName উইথড্র ($cleanNumber)",
            "referenceId" to reqId,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        null
      }.await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun approveOrRejectWithdraw(
    request: WithdrawRequest,
    approve: Boolean,
    adminNote: String? = null,
  ): Result<Unit> {
    val docPath = "withdraw_requests/${request.id}"
    return try {
      requireUserId()
      require(request.id.isNotBlank() && request.userId.isNotBlank())
      val reqRef = db.collection("withdraw_requests").document(request.id)
      val userRef = db.collection("users").document(request.userId)
      val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
      val txRef = userRef.collection("transactions").document(txId)

      db.runTransaction { tx ->
        val reqSnap = tx.get(reqRef)
        check(reqSnap.exists()) { "উইথড্র অনুরোধ পাওয়া যায়নি" }
        check(reqSnap.getString("status") == "PENDING") { "এই অনুরোধটি আগেই প্রক্রিয়া করা হয়েছে" }

        val userSnap = if (!approve) tx.get(userRef) else null

        val updateMap =
          mutableMapOf<String, Any>(
            "status" to if (approve) "APPROVED" else "REJECTED",
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        if (!adminNote.isNullOrBlank()) {
          updateMap["adminNote"] = adminNote.trim().take(200)
        }
        tx.update(reqRef, updateMap)

        if (!approve && userSnap != null && userSnap.exists()) {
          val balance = userSnap.getLong("walletBalance") ?: 0L
          val withdrawn = userSnap.getLong("totalWithdrawn") ?: 0L
          tx.update(
            userRef,
            mapOf(
              "walletBalance" to balance + request.amount,
              "totalWithdrawn" to (withdrawn - request.amount).coerceAtLeast(0L),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          val methodName = if (request.method == "BKASH") "bKash" else "Nagad"
          tx.set(
            txRef,
            mapOf(
              "userId" to request.userId,
              "type" to "WITHDRAW_REFUND",
              "method" to request.method,
              "amount" to request.amount,
              "title" to "$methodName উইথড্র বাতিল - ব্যালেন্স ফেরত",
              "referenceId" to request.id,
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        null
      }.await()

      recordAdminActivity(
        actionType = "WITHDRAW_DECISION",
        targetId = request.id,
        targetTitle = "${request.userName} • ৳${request.amount}",
        details = if (approve) "APPROVED (${request.method})" else "REJECTED & REFUNDED (${request.method})",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun createMatch(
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
  ): Result<String> {
    var docPath = "matches"
    return try {
      val uid = requireUserId()
      val cleanTitle = title.trim()
      val cleanMode = mode.trim()
      val cleanMap = mapName.trim()
      val cleanRules = rulesNote.trim()
      val cleanDate = matchDate?.trim()?.takeIf { it.isNotBlank() }?.take(40)
      val cleanTime = matchTime?.trim()?.takeIf { it.isNotBlank() }?.take(40)
      val combinedSchedule =
        scheduledTime.trim().ifBlank {
          listOfNotNull(cleanDate, cleanTime).joinToString(" • ")
        }
      require(cleanTitle.length in 2..100) { "ম্যাচের শিরোনাম ২-১০০ অক্ষরের মধ্যে দিন" }
      require(cleanMode.length in 2..40) { "ম্যাচ মোড ২-৪০ অক্ষরের মধ্যে দিন" }
      require(cleanMap.length in 2..40) { "ম্যাপের নাম ২-৪০ অক্ষরের মধ্যে দিন" }
      require(entryFee in 0..50000) { "এন্ট্রি ফি ০-৫০,০০০ টাকার মধ্যে দিন" }
      require(prizePool in 0..1000000) { "প্রাইজ পুল সঠিক নয়" }
      require(maxSlots in 2..100) { "স্লট সংখ্যা ২-১০০ এর মধ্যে দিন" }
      require(combinedSchedule.length in 2..80) { "ম্যাচের তারিখ ও সময় দিন" }

      val matchId = "ff_${UUID.randomUUID().toString().replace("-", "").take(14)}"
      val matchRef = db.collection("matches").document(matchId)
      docPath = matchRef.path

      val matchPayload =
        mutableMapOf<String, Any>(
          "createdBy" to uid,
          "title" to cleanTitle,
          "mode" to cleanMode,
          "mapName" to cleanMap,
          "mobileOnly" to mobileOnly,
          "selfRegistrationOpen" to selfRegistrationOpen,
          "entryFee" to entryFee,
          "prizePool" to prizePool,
          "perKillPrize" to perKillPrize.coerceIn(0L, 10000L),
          "winPoints" to winPoints.coerceIn(0L, 100L),
          "killPoints" to killPoints.coerceIn(1L, 50L),
          "maxSlots" to maxSlots,
          "registeredCount" to 0L,
          "scheduledTime" to combinedSchedule.take(80),
          "status" to "UPCOMING",
          "published" to published,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (cleanDate != null) matchPayload["matchDate"] = cleanDate
      if (cleanTime != null) matchPayload["matchTime"] = cleanTime
      if (scheduledEpochMillis != null && scheduledEpochMillis >= 0L) {
        matchPayload["scheduledEpochMillis"] = scheduledEpochMillis
      }
      if (cleanRules.isNotEmpty()) {
        matchPayload["rulesNote"] = cleanRules.take(400)
      }

      val batch = db.batch()
      batch.set(matchRef, matchPayload)

      if (roomId.isNotBlank() && roomPassword.isNotBlank()) {
        val roomRef = matchRef.collection("room").document("credentials")
        batch.set(
          roomRef,
          mapOf(
            "roomId" to roomId.trim().take(40),
            "roomPassword" to roomPassword.trim().take(40),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      recordAdminActivity(
        actionType = "CREATE_MATCH",
        targetId = matchId,
        targetTitle = cleanTitle,
        details = "$cleanMode • $cleanMap • Entry ৳$entryFee • Prize ৳$prizePool",
      )
      Result.success(matchId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun editMatch(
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
  ): Result<Unit> {
    val docPath = "matches/$matchId"
    return try {
      requireUserId()
      val cleanTitle = title.trim()
      val cleanMode = mode.trim()
      val cleanMap = mapName.trim()
      val cleanRules = rulesNote.trim()
      val cleanDate = matchDate?.trim()?.takeIf { it.isNotBlank() }?.take(40)
      val cleanTime = matchTime?.trim()?.takeIf { it.isNotBlank() }?.take(40)
      val combinedSchedule =
        scheduledTime.trim().ifBlank {
          listOfNotNull(cleanDate, cleanTime).joinToString(" • ")
        }
      require(cleanTitle.length in 2..100) { "ম্যাচের শিরোনাম ২-১০০ অক্ষরের মধ্যে দিন" }
      require(cleanMode.length in 2..40) { "ম্যাচ মোড সঠিক নয়" }
      require(cleanMap.length in 2..40) { "ম্যাপের নাম দিন" }
      require(maxSlots in 2..100) { "স্লট সংখ্যা ২-১০০ এর মধ্যে দিন" }
      require(combinedSchedule.length in 2..80) { "ম্যাচের তারিখ ও সময় দিন" }

      val payload =
        mutableMapOf<String, Any?>(
          "title" to cleanTitle,
          "mode" to cleanMode,
          "mapName" to cleanMap,
          "mobileOnly" to mobileOnly,
          "selfRegistrationOpen" to selfRegistrationOpen,
          "entryFee" to entryFee.coerceIn(0L, 50000L),
          "prizePool" to prizePool.coerceIn(0L, 1000000L),
          "perKillPrize" to perKillPrize.coerceIn(0L, 10000L),
          "maxSlots" to maxSlots,
          "scheduledTime" to combinedSchedule.take(80),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (matchDate != null) payload["matchDate"] = cleanDate
      if (matchTime != null) payload["matchTime"] = cleanTime
      if (published != null) payload["published"] = published
      if (scheduledEpochMillis != null && scheduledEpochMillis >= 0L) {
        payload["scheduledEpochMillis"] = scheduledEpochMillis
      }
      if (cleanRules.isNotEmpty()) {
        payload["rulesNote"] = cleanRules.take(400)
      }

      val matchRef = db.collection("matches").document(matchId)
      val batch = db.batch()
      batch.update(matchRef, payload)
      if (!roomId.isNullOrBlank() && !roomPassword.isNullOrBlank()) {
        batch.set(
          matchRef.collection("room").document("credentials"),
          mapOf(
            "roomId" to roomId.trim().take(40),
            "roomPassword" to roomPassword.trim().take(40),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      recordAdminActivity(
        actionType = "EDIT_MATCH",
        targetId = matchId,
        targetTitle = cleanTitle,
        details = "$cleanMode • $cleanMap • Entry ৳$entryFee",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun toggleMatchPublished(matchId: String, published: Boolean): Result<Unit> {
    val docPath = "matches/$matchId"
    return try {
      requireUserId()
      val snap = db.collection("matches").document(matchId).get().await()
      val matchTitle = snap.getString("title") ?: matchId
      db.collection("matches").document(matchId)
        .update(mapOf("published" to published, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      recordAdminActivity(
        actionType = "TOGGLE_PUBLISH",
        targetId = matchId,
        targetTitle = matchTitle,
        details = if (published) "Published to Players" else "Unpublished (Draft)",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteMatch(matchId: String): Result<Unit> {
    val docPath = "matches/$matchId"
    return try {
      requireUserId()
      val matchRef = db.collection("matches").document(matchId)
      val matchSnap = matchRef.get().await()
      check(matchSnap.exists()) { "ম্যাচটি খুঁজে পাওয়া যায়নি" }
      val regCount = matchSnap.getLong("registeredCount") ?: 0L
      check(regCount == 0L) { "ইতিমধ্যে প্লেয়ার জয়েন করেছে — ডিলিট করার আগে ম্যাচ বাতিল করে এন্ট্রি ফি ফেরত দিন" }
      val deletedTitle = matchSnap.getString("title")?.takeIf { it.isNotBlank() } ?: matchId

      val roomRef = matchRef.collection("room").document("credentials")
      val batch = db.batch()
      batch.delete(roomRef)
      batch.delete(matchRef)
      batch.commit().await()
      recordAdminActivity(
        actionType = "DELETE_MATCH",
        targetId = matchId,
        targetTitle = deletedTitle,
        details = "ম্যাচ ডিলিট করা হয়েছে",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun toggleMatchSelfRegistration(matchId: String, open: Boolean): Result<Unit> {
    val docPath = "matches/$matchId"
    return try {
      requireUserId()
      db.collection("matches").document(matchId)
        .update(mapOf("selfRegistrationOpen" to open, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateMatchStatus(matchId: String, newStatus: String): Result<Unit> {
    val docPath = "matches/$matchId"
    return try {
      requireUserId()
      require(newStatus in listOf("UPCOMING", "LIVE", "COMPLETED"))
      val snap = db.collection("matches").document(matchId).get().await()
      val matchTitle = snap.getString("title") ?: matchId
      db.collection("matches").document(matchId)
        .update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      recordAdminActivity(
        actionType = "UPDATE_STATUS",
        targetId = matchId,
        targetTitle = matchTitle,
        details = "Status -> $newStatus",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun publishRoomCredentials(matchId: String, roomId: String, roomPassword: String): Result<Unit> {
    val docPath = "matches/$matchId/room/credentials"
    return try {
      requireUserId()
      require(roomId.trim().length in 1..40) { "সঠিক Room ID দিন" }
      require(roomPassword.trim().length in 1..40) { "সঠিক Room Password দিন" }
      db.collection("matches").document(matchId).collection("room").document("credentials")
        .set(
          mapOf(
            "roomId" to roomId.trim(),
            "roomPassword" to roomPassword.trim(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      recordAdminActivity(
        actionType = "SET_ROOM",
        targetId = matchId,
        targetTitle = "Room ID: ${roomId.trim()}",
        details = "Match $matchId রুম পাসওয়ার্ড আপডেট",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun joinMatchWithWallet(
    match: TournamentMatch,
    teamName: String,
    playerNames: List<String>,
    contactNumber: String,
  ): Result<Unit> {
    val docPath = "matches/${match.id}/registrations"
    return try {
      val uid = requireUserId()
      val cleanTeam = teamName.trim()
      val cleanPlayers = playerNames.map { it.trim() }.filter { it.isNotBlank() }.take(5)
      val cleanContact = contactNumber.trim()

      require(cleanTeam.length in 2..60) { "দলের নাম ২-৬০ অক্ষরের মধ্যে দিন" }
      require(cleanPlayers.isNotEmpty()) { "কমপক্ষে একজন খেলোয়াড়ের নাম/IGN দিন" }
      require(cleanContact.length in 10..20) { "সঠিক যোগাযোগের নম্বর দিন (১১ ডিজিট)" }

      val matchRef = db.collection("matches").document(match.id)
      val userRef = db.collection("users").document(uid)
      val ownerWalletRef = db.collection("app_config").document("owner_wallet")
      val regRef = matchRef.collection("registrations").document(uid)
      val contactRef = regRef.collection("private").document("contact")
      val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
      val txRef = userRef.collection("transactions").document(txId)
      val ownerTxId = "otx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
      val ownerTxRef = ownerWalletRef.collection("transactions").document(ownerTxId)

      db.runTransaction { tx ->
        val matchSnap = tx.get(matchRef)
        check(matchSnap.exists()) { "ম্যাচটি পাওয়া যায়নি" }
        val status = matchSnap.getString("status") ?: "UPCOMING"
        check(status == "UPCOMING") { "এই ম্যাচের রেজিস্ট্রেশন বন্ধ হয়ে গেছে" }
        val selfRegOpen = matchSnap.getBoolean("selfRegistrationOpen") ?: true
        check(selfRegOpen) { "এই ম্যাচে সেলফ-রেজিস্ট্রেশন সাময়িকভাবে বন্ধ রয়েছে" }
        val maxSlots = matchSnap.getLong("maxSlots") ?: 0L
        val regCount = matchSnap.getLong("registeredCount") ?: 0L
        check(regCount < maxSlots) { "ম্যাচের সব স্লট পূর্ণ হয়ে গেছে" }
        val entryFee = matchSnap.getLong("entryFee") ?: 0L

        val existingReg = tx.get(regRef)
        check(!existingReg.exists()) { "আপনি ইতিমধ্যে এই ম্যাচে নিবন্ধন করেছেন" }

        val userSnap = if (entryFee > 0L) tx.get(userRef) else null
        val ownerWalletSnap = if (entryFee > 0L) tx.get(ownerWalletRef) else null

        if (entryFee > 0L && userSnap != null) {
          val balance = userSnap.getLong("walletBalance") ?: 0L
          val spent = userSnap.getLong("totalSpent") ?: 0L
          check(balance >= entryFee) { "আপনার ওয়ালেটে পর্যাপ্ত টাকা নেই (প্রয়োজন ৳$entryFee)" }

          tx.update(
            userRef,
            mapOf(
              "walletBalance" to balance - entryFee,
              "totalSpent" to spent + entryFee,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          tx.set(
            txRef,
            mapOf(
              "userId" to uid,
              "type" to "MATCH_ENTRY",
              "method" to "WALLET",
              "amount" to entryFee,
              "title" to "${match.title.take(120)} এন্ট্রি ফি",
              "referenceId" to match.id,
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )

          if (ownerWalletSnap != null && ownerWalletSnap.exists()) {
            val ownerBal = ownerWalletSnap.getLong("walletBalance") ?: 0L
            val ownerCol = ownerWalletSnap.getLong("totalCollected") ?: 0L
            tx.update(
              ownerWalletRef,
              mapOf(
                "walletBalance" to ownerBal + entryFee,
                "totalCollected" to ownerCol + entryFee,
                "lastMatchId" to match.id,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          } else {
            tx.set(
              ownerWalletRef,
              mapOf(
                "walletBalance" to entryFee,
                "totalCollected" to entryFee,
                "totalWithdrawn" to 0L,
                "lastMatchId" to match.id,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }

          tx.set(
            ownerTxRef,
            mapOf(
              "type" to "ENTRY_FEE_COLLECTED",
              "method" to "WALLET",
              "amount" to entryFee,
              "title" to "${cleanTeam.take(60)} — ${match.title.take(80)}",
              "matchId" to match.id,
              "payerUserId" to uid,
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
        }

        tx.set(
          regRef,
          mapOf(
            "matchId" to match.id,
            "userId" to uid,
            "teamName" to cleanTeam,
            "playerNames" to cleanPlayers,
            "paidAmount" to entryFee,
            "kills" to 0L,
            "placement" to 0L,
            "matchPoints" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.set(
          contactRef,
          mapOf(
            "userId" to uid,
            "matchId" to match.id,
            "contactNumber" to cleanContact,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(
          matchRef,
          mapOf(
            "registeredCount" to regCount + 1L,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        null
      }.await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateTeamScore(
    match: TournamentMatch,
    registration: MatchRegistration,
    newKills: Int,
    newPlacement: Int,
  ): Result<Unit> {
    val docPath = "matches/${match.id}/registrations/${registration.userId}"
    return try {
      requireUserId()
      val safeKills = newKills.coerceIn(0, 99)
      val safePlacement = newPlacement.coerceIn(0, 100)
      val points =
        ScoringCalculator.calculateMatchPoints(
          placement = safePlacement,
          kills = safeKills,
          winPoints = match.winPoints.toInt(),
          killPoints = match.killPoints.toInt(),
        )
      db.collection("matches").document(match.id)
        .collection("registrations").document(registration.userId)
        .update(
          mapOf(
            "kills" to safeKills.toLong(),
            "placement" to safePlacement.toLong(),
            "matchPoints" to points.toLong(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun endMatchAndAutoUpdateStandings(match: TournamentMatch): Result<Unit> {
    val docPath = "matches/${match.id}"
    return try {
      requireUserId()
      val matchRef = db.collection("matches").document(match.id)
      val regSnaps =
        matchRef.collection("registrations")
          .whereEqualTo("matchId", match.id)
          .get()
          .await()
          .toObjects(MatchRegistration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

      // Determine winner (placement == 1 or highest matchPoints)
      val winnerReg =
        regSnaps.firstOrNull { it.placement == 1L }
          ?: regSnaps.maxWithOrNull(compareBy<MatchRegistration> { it.matchPoints }.thenBy { it.kills })

      db.runTransaction { tx ->
        val standingSnaps =
          regSnaps.associate { reg ->
            val stRef = db.collection("standings").document(reg.userId)
            reg.userId to Pair(stRef, tx.get(stRef))
          }

        regSnaps.forEach { reg ->
          val pair = standingSnaps[reg.userId] ?: return@forEach
          val stRef = pair.first
          val stSnap = pair.second

          val pPts =
            if (reg.placement > 0L) {
              ScoringCalculator.placementPointsForRank(reg.placement.toInt(), match.winPoints.toInt()).toLong()
            } else 0L
          val kPts = reg.kills * match.killPoints
          val mTotal = pPts + kPts
          val isBooyah = if (reg.placement == 1L) 1L else 0L

          if (stSnap.exists()) {
            val prevMatches = stSnap.getLong("matchesPlayed") ?: 0L
            val prevBooyah = stSnap.getLong("booyahWins") ?: 0L
            val prevKills = stSnap.getLong("totalKills") ?: 0L
            val prevPlacePts = stSnap.getLong("placementPoints") ?: 0L
            val prevKillPts = stSnap.getLong("killPoints") ?: 0L
            val prevTotal = stSnap.getLong("totalPoints") ?: 0L

            tx.update(
              stRef,
              mapOf(
                "teamName" to reg.teamName,
                "matchesPlayed" to prevMatches + 1L,
                "booyahWins" to prevBooyah + isBooyah,
                "totalKills" to prevKills + reg.kills,
                "placementPoints" to prevPlacePts + pPts,
                "killPoints" to prevKillPts + kPts,
                "totalPoints" to prevTotal + mTotal,
                "published" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          } else {
            tx.set(
              stRef,
              mapOf(
                "userId" to reg.userId,
                "teamName" to reg.teamName,
                "matchesPlayed" to 1L,
                "booyahWins" to isBooyah,
                "totalKills" to reg.kills,
                "placementPoints" to pPts,
                "killPoints" to kPts,
                "totalPoints" to mTotal,
                "published" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
        }

        val matchUpdate =
          mutableMapOf<String, Any>(
            "status" to "COMPLETED",
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        if (winnerReg != null) {
          matchUpdate["winnerTeam"] = winnerReg.teamName.take(80)
        }
        tx.update(matchRef, matchUpdate)
        null
      }.await()

      recordAdminActivity(
        actionType = "END_MATCH",
        targetId = match.id,
        targetTitle = match.title,
        details = "Winner: ${winnerReg?.teamName ?: "-"}",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun cancelMatchAndRefundEntryFees(
    match: TournamentMatch,
    cancelReason: String? = null,
  ): Result<Pair<Int, Long>> {
    val docPath = "matches/${match.id}"
    return try {
      requireUserId()
      require(match.id.isNotBlank()) { "ম্যাচের তথ্য সঠিক নয়" }
      check(match.status in listOf("UPCOMING", "LIVE")) {
        "শুধুমাত্র আসন্ন বা লাইভ ম্যাচ বাতিল করা যাবে"
      }

      val cleanReason = cancelReason?.trim()?.takeIf { it.isNotBlank() }?.take(240)
      val matchRef = db.collection("matches").document(match.id)
      val ownerWalletRef = db.collection("app_config").document("owner_wallet")

      var refundedTeamsCount = 0
      var totalRefundedAmount = 0L

      for (attempt in 0..1) {
        val regDocs =
          matchRef.collection("registrations")
            .whereEqualTo("matchId", match.id)
            .get()
            .await()
            .documents

        var retryNeeded = false
        db.runTransaction { tx ->
          val matchSnap = tx.get(matchRef)
          check(matchSnap.exists()) { "ম্যাচটি খুঁজে পাওয়া যায়নি" }
          val liveStatus = matchSnap.getString("status") ?: "UPCOMING"
          check(liveStatus in listOf("UPCOMING", "LIVE")) {
            if (liveStatus == "CANCELLED") "এই ম্যাচটি আগেই বাতিল করা হয়েছে"
            else "সমাপ্ত ম্যাচ বাতিল করা যাবে না"
          }
          val liveRegisteredCount = matchSnap.getLong("registeredCount") ?: 0L
          if (attempt == 0 && liveRegisteredCount > regDocs.size.toLong()) {
            retryNeeded = true
            return@runTransaction null
          }

          val liveTitle = matchSnap.getString("title")?.takeIf { it.isNotBlank() } ?: match.title
          val ownerWalletSnap = tx.get(ownerWalletRef)

          val prepared =
            regDocs.map { doc ->
              val regRef = matchRef.collection("registrations").document(doc.id)
              val regSnap = tx.get(regRef)
              val regUid = regSnap.getString("userId")?.takeIf { it.isNotBlank() } ?: doc.id
              val userRef = db.collection("users").document(regUid)
              val userSnap = tx.get(userRef)
              Triple(regRef, regSnap, Pair(userRef, userSnap))
            }

          var count = 0
          var sumRefund = 0L

          prepared.forEach { (regRef, regSnap, userPair) ->
            if (!regSnap.exists()) return@forEach
            if (regSnap.getBoolean("refunded") == true) return@forEach

            val paidAmount = regSnap.getLong("paidAmount") ?: 0L
            val (userRef, userSnap) = userPair
            val regUid = userRef.id

            if (paidAmount > 0L && userSnap.exists()) {
              val curBalance = userSnap.getLong("walletBalance") ?: 0L
              val curSpent = userSnap.getLong("totalSpent") ?: 0L
              tx.update(
                userRef,
                mapOf(
                  "walletBalance" to curBalance + paidAmount,
                  "totalSpent" to (curSpent - paidAmount).coerceAtLeast(0L),
                  "updatedAt" to FieldValue.serverTimestamp(),
                ),
              )
              val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
              tx.set(
                userRef.collection("transactions").document(txId),
                mapOf(
                  "userId" to regUid,
                  "type" to "MATCH_REFUND",
                  "method" to "WALLET",
                  "amount" to paidAmount,
                  "title" to "ম্যাচ বাতিল — ${liveTitle.take(90)} এন্ট্রি ফি ফেরত",
                  "referenceId" to match.id,
                  "createdAt" to FieldValue.serverTimestamp(),
                ),
              )
              count += 1
              sumRefund += paidAmount
            }

            tx.update(
              regRef,
              mapOf(
                "refunded" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }

          if (sumRefund > 0L && ownerWalletSnap.exists()) {
            val ownerBal = ownerWalletSnap.getLong("walletBalance") ?: 0L
            val deduct = minOf(ownerBal, sumRefund)
            if (deduct > 0L) {
              tx.update(
                ownerWalletRef,
                mapOf(
                  "walletBalance" to ownerBal - deduct,
                  "lastMatchId" to match.id,
                  "updatedAt" to FieldValue.serverTimestamp(),
                ),
              )
              val otxId = "otx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
              tx.set(
                ownerWalletRef.collection("transactions").document(otxId),
                mapOf(
                  "type" to "MATCH_CANCEL_REFUND",
                  "method" to "WALLET",
                  "amount" to deduct,
                  "title" to "ম্যাচ বাতিল ফি রিফান্ড: ${liveTitle.take(70)} ($count টি দল)",
                  "matchId" to match.id,
                  "createdAt" to FieldValue.serverTimestamp(),
                ),
              )
            }
          }

          val matchUpdate =
            mutableMapOf<String, Any>(
              "status" to "CANCELLED",
              "selfRegistrationOpen" to false,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          if (cleanReason != null) {
            matchUpdate["cancelReason"] = cleanReason
          }
          tx.update(matchRef, matchUpdate)

          refundedTeamsCount = count
          totalRefundedAmount = sumRefund
          null
        }.await()

        if (!retryNeeded) break
      }

      recordAdminActivity(
        actionType = "CANCEL_MATCH",
        targetId = match.id,
        targetTitle = match.title,
        details = "Refunded $refundedTeamsCount teams (৳$totalRefundedAmount)",
      )
      Result.success(Pair(refundedTeamsCount, totalRefundedAmount))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun createSupportTicket(userName: String, subject: String, firstMessage: String): Result<String> {
    var docPath = "support_tickets"
    return try {
      val uid = requireUserId()
      val cleanSubject = subject.trim()
      val cleanMsg = firstMessage.trim()
      require(cleanSubject.length in 2..120) { "সঠিক বিষয় লিখুন" }
      require(cleanMsg.length in 1..1000) { "আপনার সমস্যার কথা লিখুন" }

      val ticketId = "sup_${UUID.randomUUID().toString().replace("-", "").take(14)}"
      val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(14)}"
      val ticketRef = db.collection("support_tickets").document(ticketId)
      val msgRef = ticketRef.collection("messages").document(msgId)
      docPath = ticketRef.path

      val batch = db.batch()
      batch.set(
        ticketRef,
        mapOf(
          "userId" to uid,
          "userName" to userName.trim().ifBlank { "Player" }.take(80),
          "subject" to cleanSubject,
          "status" to "OPEN",
          "lastMessage" to cleanMsg.take(500),
          "unreadByAdmin" to true,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        msgRef,
        mapOf(
          "ticketId" to ticketId,
          "ticketOwnerId" to uid,
          "senderId" to uid,
          "senderName" to userName.trim().ifBlank { "Player" }.take(80),
          "senderRole" to "USER",
          "text" to cleanMsg,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(ticketId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun sendSupportMessage(
    ticket: SupportTicket,
    senderName: String,
    text: String,
    asAdmin: Boolean,
  ): Result<Unit> {
    val docPath = "support_tickets/${ticket.id}/messages"
    return try {
      val uid = requireUserId()
      val cleanText = text.trim()
      require(cleanText.length in 1..1000) { "মেসেজ খালি রাখা যাবে না" }

      val ticketRef = db.collection("support_tickets").document(ticket.id)
      val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(14)}"
      val msgRef = ticketRef.collection("messages").document(msgId)

      val batch = db.batch()
      batch.set(
        msgRef,
        mapOf(
          "ticketId" to ticket.id,
          "ticketOwnerId" to ticket.userId,
          "senderId" to uid,
          "senderName" to senderName.trim().ifBlank { if (asAdmin) "Admin" else "Player" }.take(80),
          "senderRole" to if (asAdmin) "ADMIN" else "USER",
          "text" to cleanText,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.update(
        ticketRef,
        mapOf(
          "status" to if (asAdmin) "REPLIED" else "OPEN",
          "lastMessage" to cleanText.take(500),
          "unreadByAdmin" to !asAdmin,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun resolveSupportTicket(ticketId: String): Result<Unit> {
    val docPath = "support_tickets/$ticketId"
    return try {
      requireUserId()
      db.collection("support_tickets").document(ticketId)
        .update(
          mapOf(
            "status" to "RESOLVED",
            "unreadByAdmin" to false,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun submitCheatReport(
    reporterName: String,
    matchId: String?,
    matchTitle: String?,
    suspectUserId: String?,
    suspectName: String,
    suspectUid: String,
    cheatType: String,
    description: String,
  ): Result<Unit> {
    var docPath = "cheat_reports"
    return try {
      val uid = requireUserId()
      val cleanSuspectName = suspectName.trim()
      val cleanSuspectUid = suspectUid.trim().ifBlank { "Unknown" }
      val cleanDesc = description.trim()
      require(cleanSuspectName.isNotEmpty()) { "সন্দেহভাজন খেলোয়াড় বা দলের নাম দিন" }
      require(cleanDesc.length >= 2) { "বিস্তারিত অভিযোগ লিখুন" }

      val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(14)}"
      val docRef = db.collection("cheat_reports").document(reportId)
      docPath = docRef.path

      val payload =
        mutableMapOf<String, Any>(
          "reporterId" to uid,
          "reporterName" to reporterName.trim().ifBlank { "Player" }.take(80),
          "suspectName" to cleanSuspectName.take(80),
          "suspectUid" to cleanSuspectUid.take(40),
          "cheatType" to cheatType,
          "description" to cleanDesc.take(500),
          "status" to "PENDING",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (!matchId.isNullOrBlank()) payload["matchId"] = matchId.take(128)
      if (!matchTitle.isNullOrBlank()) payload["matchTitle"] = matchTitle.take(120)
      if (!suspectUserId.isNullOrBlank()) payload["suspectUserId"] = suspectUserId.take(128)

      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun moderateCheatReport(
    report: CheatReport,
    newStatus: String, // BANNED, WARNED, DISMISSED
    adminNote: String? = null,
  ): Result<Unit> {
    val docPath = "cheat_reports/${report.id}"
    return try {
      requireUserId()
      require(newStatus in listOf("BANNED", "WARNED", "DISMISSED"))
      val reportRef = db.collection("cheat_reports").document(report.id)
      var resolvedSuspectUserId = report.suspectUserId?.takeIf { it.isNotBlank() }
      if (resolvedSuspectUserId == null && newStatus != "DISMISSED") {
        val cleanUid = report.suspectUid.trim()
        if (cleanUid.isNotBlank() && !cleanUid.equals("Unknown", ignoreCase = true)) {
          val byUid = db.collection("users").whereEqualTo("ffUid", cleanUid).limit(1).get().await()
          resolvedSuspectUserId = byUid.documents.firstOrNull()?.id
        }
        if (resolvedSuspectUserId == null && report.suspectName.isNotBlank()) {
          val cleanName = report.suspectName.trim()
          val byIgn = db.collection("users").whereEqualTo("ffIgn", cleanName).limit(1).get().await()
          resolvedSuspectUserId = byIgn.documents.firstOrNull()?.id
        }
      }

      db.runTransaction { tx ->
        val userRef = resolvedSuspectUserId?.let { db.collection("users").document(it) }
        val userSnap = userRef?.let { tx.get(it) }

        val repUpdate = mutableMapOf<String, Any>(
          "status" to newStatus,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!adminNote.isNullOrBlank()) {
          repUpdate["adminNote"] = adminNote.trim().take(240)
        }
        tx.update(reportRef, repUpdate)

        if (userRef != null && userSnap != null && userSnap.exists()) {
          val prevStrikes = userSnap.getLong("cheatStrikes") ?: 0L
          when (newStatus) {
            "BANNED" -> {
              val reason = adminNote?.takeIf { it.isNotBlank() }
                ?: "অ্যান্টি-চিট নিয়ম ভঙ্গ (${report.cheatType})"
              tx.update(
                userRef,
                mapOf(
                  "banned" to true,
                  "banReason" to reason.take(240),
                  "cheatStrikes" to (prevStrikes + 1L).coerceAtMost(100L),
                  "updatedAt" to FieldValue.serverTimestamp(),
                ),
              )
            }
            "WARNED" -> {
              val nextStrikes = (prevStrikes + 1L).coerceAtMost(100L)
              val autoBan = nextStrikes >= 3L
              val userUpdate = mutableMapOf<String, Any>(
                "cheatStrikes" to nextStrikes,
                "banned" to autoBan,
                "updatedAt" to FieldValue.serverTimestamp(),
              )
              if (autoBan) {
                userUpdate["banReason"] = "৩টি অ্যান্টি-চিট স্ট্রাইক পূর্ণ হওয়ায় স্বয়ংক্রিয় ব্যান"
              }
              tx.update(userRef, userUpdate)
            }
          }
        }
        null
      }.await()

      if (newStatus in listOf("BANNED", "WARNED")) {
        recordAdminActivity(
          actionType = if (newStatus == "BANNED") "BAN_PLAYER" else "WARN_PLAYER",
          targetId = resolvedSuspectUserId ?: report.id,
          targetTitle = report.suspectName,
          details = "${report.cheatType} -> $newStatus",
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun setUserBanStatus(
    targetUserId: String,
    ban: Boolean,
    reason: String? = null,
  ): Result<Unit> {
    val docPath = "users/$targetUserId"
    return try {
      requireUserId()
      val userRef = db.collection("users").document(targetUserId)
      db.runTransaction { tx ->
        val snap = tx.get(userRef)
        check(snap.exists()) { "ইউজার প্রোফাইল পাওয়া যায়নি" }
        val prevStrikes = snap.getLong("cheatStrikes") ?: 0L
        val payload = mutableMapOf<String, Any>(
          "banned" to ban,
          "cheatStrikes" to if (ban) (prevStrikes + 1L).coerceAtMost(100L) else prevStrikes,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (ban) {
          payload["banReason"] = (reason?.takeIf { it.isNotBlank() }
            ?: "প্যানেল / হ্যাক / এমুলেটর ব্যবহারের দায়ে ব্যান করা হয়েছে").take(240)
        } else {
          payload["banReason"] = ""
        }
        tx.update(userRef, payload)
        null
      }.await()
      val targetSnap = runCatching { userRef.get().await() }.getOrNull()
      val targetName = targetSnap?.getString("displayName") ?: targetUserId
      recordAdminActivity(
        actionType = if (ban) "BAN_PLAYER" else "UNBAN_PLAYER",
        targetId = targetUserId,
        targetTitle = targetName,
        details = reason?.takeIf { it.isNotBlank() },
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun checkAndBindDeviceLock(deviceHash: String): Result<DeviceLock?> {
    val user = auth.currentUser ?: return Result.failure(IllegalStateException("অ্যাকাউন্ট লগইন নেই"))
    val cleanHash = deviceHash.trim().take(80)
    if (cleanHash.isBlank() || cleanHash == "DEV-CHECKING") return Result.success(null)
    return try {
      if (isCurrentUserSuperAdmin()) {
        return Result.success(null)
      }
      // Existing already-registered accounts (from another device or original device) can always log in on any device
      val userSnap = db.collection("users").document(user.uid).get().await()
      if (userSnap.getBoolean("accountCompleted") == true) {
        return Result.success(null)
      }
      // New registration attempt: block if this device already has a completed registration lock for another UID
      val lockSnap = db.collection("device_locks").document(cleanHash).get().await()
      val lock = lockSnap.toObject(DeviceLock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      if (lock != null && lock.boundUserId != user.uid) {
        Result.success(lock)
      } else {
        Result.success(null)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.success(null)
    }
  }

  suspend fun unbindDeviceLock(deviceHash: String, playerName: String? = null): Result<Unit> {
    val cleanHash = deviceHash.trim().take(80)
    val docPath = "device_locks/$cleanHash"
    return try {
      requireUserId()
      require(isCurrentUserSuperAdmin()) { "শুধুমাত্র সুপার অ্যাডমিন ডিভাইস লক রিসেট করতে পারবেন" }
      require(cleanHash.isNotBlank()) { "ডিভাইস আইডি সঠিক নয়" }
      db.collection("device_locks").document(cleanHash).delete().await()
      recordAdminActivity(
        actionType = "UNBIND_DEVICE",
        targetId = cleanHash,
        targetTitle = playerName ?: cleanHash,
        details = "Device $cleanHash আনবাইন্ড করা হয়েছে",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun triggerInMatchAntiCheatBan(
    report: com.example.security.DeviceSecurityReport,
    activeMatchId: String? = null,
    activeMatchTitle: String? = null,
  ): Result<Boolean> {
    val user = auth.currentUser ?: return Result.success(false)
    return try {
      if (isCurrentUserSuperAdmin()) return Result.success(false)
      if (report.isCleanMobile || report.securityStatus !in listOf("EMULATOR", "TAMPERED")) {
        return Result.success(false)
      }
      val settingsSnap = runCatching { db.collection("app_config").document("settings").get().await() }.getOrNull()
      val antiCheatOn = settingsSnap?.getBoolean("antiCheatLockEnabled") ?: true
      if (!antiCheatOn) return Result.success(false)

      val userRef = db.collection("users").document(user.uid)
      val userSnap = userRef.get().await()
      if (!userSnap.exists()) return Result.success(false)
      if (userSnap.getBoolean("banned") == true) return Result.success(true)

      val prevStrikes = userSnap.getLong("cheatStrikes") ?: 0L
      val ffIgn = userSnap.getString("ffIgn")?.takeIf { it.isNotBlank() }
      val ffUid = userSnap.getString("ffUid")?.takeIf { it.isNotBlank() }
      val displayName = userSnap.getString("displayName")?.takeIf { it.isNotBlank() } ?: "Player"
      val reasonPrimary = report.riskReasons.firstOrNull() ?: "হেড ইমুলেটর / প্যানেল শনাক্ত"
      val banReason = "ইন-ম্যাচ ডাইরেক্ট ব্যান: ${reasonPrimary.take(180)}".take(240)

      val reportId = "auto_${UUID.randomUUID().toString().replace("-", "").take(14)}"
      val reportRef = db.collection("cheat_reports").document(reportId)

      val batch = db.batch()
      batch.update(
        userRef,
        mapOf(
          "banned" to true,
          "banReason" to banReason,
          "cheatStrikes" to (prevStrikes + 1L).coerceAtMost(100L),
          "securityStatus" to report.securityStatus,
          "deviceHash" to report.deviceHash.take(80),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      val reportMap = mutableMapOf<String, Any>(
        "reporterId" to user.uid,
        "reporterName" to "Anti-Cheat Watchdog",
        "suspectUserId" to user.uid,
        "suspectName" to (ffIgn ?: displayName).take(80),
        "suspectUid" to (ffUid ?: report.deviceHash).take(40),
        "cheatType" to report.recommendedCheatType,
        "description" to "অটোমেটিক ইন-ম্যাচ ডিটেকশন: ${report.riskReasons.joinToString(" | ").ifBlank { report.securityStatus }} (Device: ${report.deviceHash})".take(500),
        "status" to "BANNED",
        "adminNote" to "Auto-Banned In-Match • Ready for Garena FF Support Report",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (!activeMatchId.isNullOrBlank()) reportMap["matchId"] = activeMatchId.take(128)
      if (!activeMatchTitle.isNullOrBlank()) reportMap["matchTitle"] = activeMatchTitle.take(120)
      batch.set(reportRef, reportMap)
      batch.commit().await()
      Result.success(true)
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      Result.success(false)
    }
  }

  suspend fun saveNormalAdminSlot(
    slotNumber: Int,
    displayName: String,
    email: String,
    plainPassword: String?,
    active: Boolean,
  ): Result<Unit> {
    val slotId = "admin_$slotNumber"
    val docPath = "normal_admins/$slotId"
    return try {
      val myUid = requireUserId()
      require(isCurrentUserSuperAdmin()) { "শুধুমাত্র সুপার অ্যাডমিন Normal Admin তৈরি ও পরিচালনা করতে পারবেন" }
      require(slotNumber in 1..3) { "সর্বোচ্চ ৩ জন Normal Admin (Admin 1, 2, 3) তৈরি করা যাবে" }
      val cleanName = displayName.trim()
      val cleanEmail = email.trim().lowercase()
      require(cleanName.length in 2..80) { "অ্যাডমিনের নাম ২-৮০ অক্ষরের মধ্যে দিন" }
      require(cleanEmail.length in 5..150 && android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        "সঠিক Gmail / ইমেইল ঠিকানা লিখুন"
      }
      val myEmail = (currentUserEmail() ?: "").trim().lowercase()
      require(cleanEmail != myEmail) { "সুপার অ্যাডমিনের নিজস্ব ইমেইল Normal Admin হিসেবে দেওয়া যাবে না" }

      for (otherIdx in 1..3) {
        if (otherIdx == slotNumber) continue
        val otherSnap = db.collection("normal_admins").document("admin_$otherIdx").get().await()
        if (otherSnap.exists() && otherSnap.getString("email")?.trim()?.lowercase() == cleanEmail) {
          throw IllegalArgumentException("এই ইমেইলটি ইতিমধ্যেই Admin $otherIdx স্লটে যুক্ত আছে!")
        }
      }

      val slotRef = db.collection("normal_admins").document(slotId)
      val existingSnap = slotRef.get().await()
      val cleanPass = plainPassword?.trim()?.takeIf { it.isNotEmpty() }

      if (!existingSnap.exists()) {
        require(cleanPass != null && cleanPass.length in 4..20) {
          "নতুন Normal Admin-এর জন্য ৪ থেকে ২০ অক্ষরের পাসওয়ার্ড দিন"
        }
        slotRef.set(
          mapOf(
            "slotId" to slotId,
            "slotNumber" to slotNumber.toLong(),
            "displayName" to cleanName,
            "email" to cleanEmail,
            "passwordHash" to PasswordHashUtil.hashPassword(cleanPass),
            "role" to "NORMAL_ADMIN",
            "active" to active,
            "createdBy" to myUid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
        recordAdminActivity(
          actionType = "CREATE_NORMAL_ADMIN",
          targetId = slotId,
          targetTitle = "Admin $slotNumber • $cleanName",
          details = "Email: $cleanEmail • Active=$active",
        )
      } else {
        val existingHash = existingSnap.getString("passwordHash")
        val nextHash =
          if (cleanPass != null) {
            require(cleanPass.length in 4..20) { "পাসওয়ার্ড ৪ থেকে ২০ অক্ষরের মধ্যে হতে হবে" }
            PasswordHashUtil.hashPassword(cleanPass)
          } else {
            require(!existingHash.isNullOrBlank()) { "পাসওয়ার্ড দিন" }
            existingHash
          }
        slotRef.update(
          mapOf(
            "displayName" to cleanName,
            "email" to cleanEmail,
            "passwordHash" to nextHash,
            "active" to active,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
        recordAdminActivity(
          actionType = "UPDATE_NORMAL_ADMIN",
          targetId = slotId,
          targetTitle = "Admin $slotNumber • $cleanName",
          details = "Email: $cleanEmail • Active=$active" + if (cleanPass != null) " • Password Updated" else "",
        )
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun toggleNormalAdminAccess(slotId: String, active: Boolean): Result<Unit> {
    val docPath = "normal_admins/$slotId"
    return try {
      requireUserId()
      require(isCurrentUserSuperAdmin()) { "শুধুমাত্র সুপার অ্যাডমিন অ্যাক্সেস চালু/বন্ধ করতে পারবেন" }
      require(slotId in listOf("admin_1", "admin_2", "admin_3"))
      val ref = db.collection("normal_admins").document(slotId)
      val snap = ref.get().await()
      check(snap.exists()) { "এই Admin স্লটটি এখনো তৈরি করা হয়নি" }
      val name = snap.getString("displayName") ?: slotId
      ref.update(
        mapOf(
          "active" to active,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      recordAdminActivity(
        actionType = "TOGGLE_ADMIN_ACCESS",
        targetId = slotId,
        targetTitle = "$slotId ($name)",
        details = if (active) "অ্যাক্সেস চালু করা হয়েছে" else "অ্যাক্সেস বন্ধ করা হয়েছে",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteNormalAdminSlot(slotId: String): Result<Unit> {
    val docPath = "normal_admins/$slotId"
    return try {
      requireUserId()
      require(isCurrentUserSuperAdmin()) { "শুধুমাত্র সুপার অ্যাডমিন Normal Admin স্লট রিসেট/মুছতে পারবেন" }
      require(slotId in listOf("admin_1", "admin_2", "admin_3"))
      val ref = db.collection("normal_admins").document(slotId)
      val snap = ref.get().await()
      val name = snap.getString("displayName") ?: slotId
      ref.delete().await()
      recordAdminActivity(
        actionType = "DELETE_NORMAL_ADMIN",
        targetId = slotId,
        targetTitle = "$slotId ($name)",
        details = "স্লট খালি করা হয়েছে",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  suspend fun transferSuperAdminToUser(
    targetUser: UserProfile,
  ): Result<String> {
    return performSuperAdminTransfer(
      targetUid = targetUser.userId,
      targetEmail = targetUser.email,
      targetName = targetUser.displayName,
    )
  }

  suspend fun transferSuperAdminByEmail(
    emailInput: String,
  ): Result<String> {
    return try {
      requireUserId()
      require(isCurrentUserSuperAdmin()) { "শুধুমাত্র বর্তমান সুপার অ্যাডমিন এই পদ হস্তান্তর করতে পারবেন" }
      val cleanEmail = emailInput.trim()
      require(cleanEmail.length in 5..150 && android.util.Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        "সঠিক Gmail / ইমেইল ঠিকানা লিখুন"
      }
      val usersSnap = db.collection("users").get().await()
      val matchedDoc =
        usersSnap.documents.firstOrNull { doc ->
          val docEmail = doc.getString("email") ?: ""
          docEmail.equals(cleanEmail, ignoreCase = true)
        }
          ?: throw IllegalStateException(
            "এই ইমেইল দিয়ে এখনো অ্যাপে সাইন-ইন করা হয়নি — যাকে সুপার অ্যাডমিন বানাবেন তাঁকে আগে অ্যাপে একবার Google লগইন করতে বলুন।"
          )
      val targetName = (matchedDoc.getString("displayName")?.takeIf { it.isNotBlank() } ?: cleanEmail).take(80)
      performSuperAdminTransfer(
        targetUid = matchedDoc.id,
        targetEmail = cleanEmail,
        targetName = targetName,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "app_config/super_admin")
      Result.failure(e)
    }
  }

  private suspend fun performSuperAdminTransfer(
    targetUid: String,
    targetEmail: String,
    targetName: String,
  ): Result<String> {
    val docPath = "app_config/super_admin"
    return try {
      val myUid = requireUserId()
      require(isCurrentUserSuperAdmin()) { "শুধুমাত্র বর্তমান সুপার অ্যাডমিন এই পদ হস্তান্তর করতে পারবেন" }
      require(targetUid.isNotBlank() && targetUid != myUid) {
        "নিজেকেই আবার সুপার অ্যাডমিন হিসেবে নির্বাচন করা যাবে না"
      }
      val cleanTargetEmail = targetEmail.trim().take(150)
      require(cleanTargetEmail.length >= 3) { "নতুন সুপার অ্যাডমিনের সঠিক ইমেইল পাওয়া যায়নি" }
      val cleanTargetName = targetName.trim().ifBlank { cleanTargetEmail }.take(80)

      val targetSnap = db.collection("users").document(targetUid).get().await()
      check(targetSnap.exists()) { "নতুন সুপার অ্যাডমিনের ইউজার প্রোফাইল পাওয়া যায়নি" }
      check(targetSnap.getBoolean("banned") != true) { "ব্যানকৃত অ্যাকাউন্টকে সুপার অ্যাডমিন বানানো যাবে না" }

      val myEmail = (auth.currentUser?.email ?: "").take(150)
      val superAdminRef = db.collection("app_config").document("super_admin")
      val existingSuperAdminSnap = superAdminRef.get().await()

      recordAdminActivity(
        actionType = "TRANSFER_SUPER_ADMIN",
        targetId = targetUid,
        targetTitle = cleanTargetName,
        details = "নতুন সুপার অ্যাডমিন: $cleanTargetEmail",
      )

      val batch = db.batch()
      if (!existingSuperAdminSnap.exists()) {
        batch.set(
          superAdminRef,
          mapOf(
            "superAdminUid" to targetUid,
            "superAdminEmail" to cleanTargetEmail,
            "superAdminName" to cleanTargetName,
            "transferredByUid" to myUid,
            "transferredByEmail" to myEmail,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      } else {
        batch.update(
          superAdminRef,
          mapOf(
            "superAdminUid" to targetUid,
            "superAdminEmail" to cleanTargetEmail,
            "superAdminName" to cleanTargetName,
            "transferredByUid" to myUid,
            "transferredByEmail" to myEmail,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
      }
      batch.commit().await()
      Result.success(cleanTargetName)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun ensureDefaultDiamondPackages(): Result<Unit> {
    val docPath = "diamond_packages"
    return try {
      requireUserId()
      if (!isCurrentUserSuperAdmin()) return Result.success(Unit)
      val existing = db.collection("diamond_packages").limit(1).get().await()
      if (!existing.isEmpty) return Result.success(Unit)

      data class SeedPkg(
        val id: String,
        val name: String,
        val diamonds: Long,
        val price: Long,
        val category: String,
        val badge: String?,
        val sort: Long,
      )
      val defaults = listOf(
        SeedPkg("pkg_25", "25 Diamonds", 25L, 25L, "UID_TOPUP", "মিনি", 1L),
        SeedPkg("pkg_50", "50 Diamonds", 50L, 45L, "UID_TOPUP", null, 2L),
        SeedPkg("pkg_115", "115 Diamonds", 115L, 85L, "UID_TOPUP", "জনপ্রিয় 🔥", 3L),
        SeedPkg("pkg_240", "240 Diamonds", 240L, 170L, "UID_TOPUP", null, 4L),
        SeedPkg("pkg_610", "610 Diamonds", 610L, 410L, "UID_TOPUP", "বেস্ট ডিল", 5L),
        SeedPkg("pkg_1240", "1240 Diamonds", 1240L, 810L, "UID_TOPUP", null, 6L),
        SeedPkg("pkg_weekly", "Weekly Membership", 450L, 165L, "MEMBERSHIP", "সাপ্তাহিক", 7L),
        SeedPkg("pkg_monthly", "Monthly Membership", 2600L, 790L, "MEMBERSHIP", "VIP মাসিক", 8L),
      )
      val batch = db.batch()
      defaults.forEach { seed ->
        val ref = db.collection("diamond_packages").document(seed.id)
        val payload = mutableMapOf<String, Any>(
          "name" to seed.name,
          "diamonds" to seed.diamonds,
          "priceBdt" to seed.price,
          "category" to seed.category,
          "active" to true,
          "sortOrder" to seed.sort,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (!seed.badge.isNullOrBlank()) {
          payload["badgeText"] = seed.badge
        }
        batch.set(ref, payload)
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  fun observeActiveDiamondPackages(uid: String): Flow<List<DiamondPackage>> = flow {
    require(uid.isNotBlank())
    val path = "diamond_packages"
    emitAll(
      db.collection(path)
        .whereEqualTo("active", true)
        .snapshots()
        .map { snap ->
          snap.toObjects(DiamondPackage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(compareBy<DiamondPackage> { it.sortOrder }.thenBy { it.priceBdt })
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  fun observeAllDiamondPackagesForAdmin(uid: String): Flow<List<DiamondPackage>> = flow {
    require(uid.isNotBlank())
    val path = "diamond_packages"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap.toObjects(DiamondPackage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(compareBy<DiamondPackage> { it.sortOrder }.thenBy { it.priceBdt })
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  suspend fun saveDiamondPackage(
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
  ): Result<Unit> {
    var docPath = "diamond_packages"
    return try {
      requireUserId()
      val cleanName = name.trim()
      val cleanGame = gameName.trim().ifBlank { "Free Fire" }.take(60)
      require(cleanName.length in 2..80) { "অফারের নাম ২-৮০ অক্ষরের মধ্যে দিন" }
      require(diamonds in 0..100000) { "ডায়মন্ড সংখ্যা ০ থেকে ১,০০,০০০ এর মধ্যে হতে হবে" }
      require(bonusDiamonds in 0..100000) { "বোনাস ডায়মন্ড ০ থেকে ১,০০,০০০ এর মধ্যে হতে হবে" }
      require(priceBdt in 10..100000) { "মূল্য ৳১০ থেকে ৳১,০০,০০০ এর মধ্যে হতে হবে" }
      require(category in listOf("UID_TOPUP", "MEMBERSHIP", "AIRDROP")) { "ক্যাটাগরি সঠিক নয়" }
      val cleanSort = sortOrder.coerceIn(0L, 1000L)
      val cleanBadge = badgeText?.trim()?.takeIf { it.isNotBlank() }?.take(30)
      val cleanImage = imageBase64?.trim()?.takeIf { it.isNotBlank() && it.length <= 150000 }
      val cleanStart = startDate?.trim()?.takeIf { it.isNotBlank() }?.take(40)
      val cleanEnd = endDate?.trim()?.takeIf { it.isNotBlank() }?.take(40)

      val id = packageId?.takeIf { it.isNotBlank() }
        ?: "pkg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
      val docRef = db.collection("diamond_packages").document(id)
      docPath = docRef.path

      if (packageId.isNullOrBlank()) {
        val payload = mutableMapOf<String, Any>(
          "name" to cleanName,
          "gameName" to cleanGame,
          "diamonds" to diamonds,
          "bonusDiamonds" to bonusDiamonds,
          "priceBdt" to priceBdt,
          "category" to category,
          "active" to active,
          "sortOrder" to cleanSort,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (cleanBadge != null) payload["badgeText"] = cleanBadge
        if (cleanImage != null) payload["imageBase64"] = cleanImage
        if (cleanStart != null) payload["startDate"] = cleanStart
        if (cleanEnd != null) payload["endDate"] = cleanEnd
        docRef.set(payload).await()
      } else {
        val updates = mutableMapOf<String, Any?>(
          "name" to cleanName,
          "gameName" to cleanGame,
          "diamonds" to diamonds,
          "bonusDiamonds" to bonusDiamonds,
          "priceBdt" to priceBdt,
          "category" to category,
          "badgeText" to cleanBadge,
          "imageBase64" to cleanImage,
          "startDate" to cleanStart,
          "endDate" to cleanEnd,
          "active" to active,
          "sortOrder" to cleanSort,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.update(updates).await()
      }
      recordAdminActivity(
        actionType = if (packageId.isNullOrBlank()) "CREATE_OFFER" else "EDIT_OFFER",
        targetId = id,
        targetTitle = cleanName,
        details = "$cleanGame • ${diamonds}+${bonusDiamonds} Diamonds • ৳$priceBdt • Active=$active",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteDiamondPackage(packageId: String): Result<Unit> {
    val docPath = "diamond_packages/$packageId"
    return try {
      requireUserId()
      require(packageId.isNotBlank())
      val snap = db.collection("diamond_packages").document(packageId).get().await()
      val pkgName = snap.getString("name") ?: packageId
      db.collection("diamond_packages").document(packageId).delete().await()
      recordAdminActivity(
        actionType = "DELETE_OFFER",
        targetId = packageId,
        targetTitle = pkgName,
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  fun observeUserDiamondOrders(uid: String): Flow<List<DiamondOrder>> = flow {
    require(uid.isNotBlank())
    val path = "diamond_orders"
    emitAll(
      db.collection(path)
        .whereEqualTo("userId", uid)
        .snapshots()
        .map { snap ->
          snap.toObjects(DiamondOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  fun observeAllDiamondOrdersForAdmin(uid: String): Flow<List<DiamondOrder>> = flow {
    require(uid.isNotBlank())
    val path = "diamond_orders"
    emitAll(
      db.collection(path)
        .snapshots()
        .map { snap ->
          snap.toObjects(DiamondOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(
              compareBy<DiamondOrder> {
                when (it.status) {
                  "PENDING" -> 0
                  "PROCESSING" -> 1
                  "APPROVED", "COMPLETED" -> 2
                  else -> 3
                }
              }.thenByDescending { it.createdAt ?: Timestamp(0, 0) }
            )
        }
        .handleFirestoreStreamError(OperationType.LIST, path, uid)
    )
  }

  suspend fun placeDiamondOrder(
    pkg: DiamondPackage,
    userName: String,
    ffUid: String,
    ffIgn: String?,
    paymentMethod: String, // WALLET, BKASH, NAGAD
    senderNumber: String?,
    trxId: String?,
  ): Result<Unit> {
    var docPath = "diamond_orders"
    return try {
      val uid = requireUserId()
      val cleanUid = ffUid.trim()
      val cleanIgn = ffIgn?.trim()?.takeIf { it.isNotBlank() }?.take(60)
      require(cleanUid.length in 5..30 && cleanUid.all { it.isDigit() }) {
        "সঠিক Free Fire UID লিখুন (শুধুমাত্র ৫-৩০ ডিজিট সংখ্যা)"
      }
      require(paymentMethod in listOf("WALLET", "BKASH", "NAGAD")) { "পেমেন্ট মাধ্যম সঠিক নয়" }
      require(pkg.id.isNotBlank() && pkg.active && pkg.priceBdt in 10..100000) {
        "এই ডায়মন্ড প্যাকেজটি বর্তমানে উপলব্ধ নয়"
      }

      val cleanSender = senderNumber?.trim()?.takeIf { it.isNotBlank() }?.take(20)
      val cleanTrx = trxId?.trim()?.uppercase()?.takeIf { it.isNotBlank() }?.take(50)
      if (paymentMethod != "WALLET") {
        require(!cleanSender.isNullOrBlank() && cleanSender.length in 10..20) { "সঠিক বিকাশ/নগদ নম্বর দিন (১১ ডিজিট)" }
        require(!cleanTrx.isNullOrBlank() && cleanTrx.length in 4..50) { "সঠিক Transaction ID (TrxID) লিখুন" }
      }

      val orderId = "dia_${UUID.randomUUID().toString().replace("-", "").take(16)}"
      val pkgRef = db.collection("diamond_packages").document(pkg.id)
      val orderRef = db.collection("diamond_orders").document(orderId)
      val userRef = db.collection("users").document(uid)
      val ownerWalletRef = db.collection("app_config").document("owner_wallet")
      val txId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
      val txRef = userRef.collection("transactions").document(txId)
      val otxId = "otx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
      val otxRef = ownerWalletRef.collection("transactions").document(otxId)
      docPath = orderRef.path

      db.runTransaction { tx ->
        val pkgSnap = tx.get(pkgRef)
        check(pkgSnap.exists() && pkgSnap.getBoolean("active") == true) { "প্যাকেজটি এখন বন্ধ রয়েছে" }
        val livePrice = pkgSnap.getLong("priceBdt") ?: pkg.priceBdt
        val liveDiamonds = pkgSnap.getLong("diamonds") ?: pkg.diamonds
        val liveName = pkgSnap.getString("name") ?: pkg.name

        val userSnap = if (paymentMethod == "WALLET") tx.get(userRef) else null
        val ownerWalletSnap = if (paymentMethod == "WALLET") tx.get(ownerWalletRef) else null

        if (paymentMethod == "WALLET" && userSnap != null) {
          check(userSnap.exists()) { "ইউজার প্রোফাইল পাওয়া যায়নি" }
          val balance = userSnap.getLong("walletBalance") ?: 0L
          val spent = userSnap.getLong("totalSpent") ?: 0L
          check(balance >= livePrice) { "আপনার ওয়ালেটে পর্যাপ্ত টাকা নেই (প্রয়োজন ৳$livePrice, বর্তমান ৳$balance)" }

          tx.update(
            userRef,
            mapOf(
              "walletBalance" to balance - livePrice,
              "totalSpent" to spent + livePrice,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          tx.set(
            txRef,
            mapOf(
              "userId" to uid,
              "type" to "DIAMOND_TOPUP",
              "method" to "WALLET",
              "amount" to livePrice,
              "title" to "${liveName.take(80)} (UID: $cleanUid)",
              "referenceId" to orderId,
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )

          if (ownerWalletSnap != null && ownerWalletSnap.exists()) {
            val ownerBal = ownerWalletSnap.getLong("walletBalance") ?: 0L
            val ownerCol = ownerWalletSnap.getLong("totalCollected") ?: 0L
            tx.update(
              ownerWalletRef,
              mapOf(
                "walletBalance" to ownerBal + livePrice,
                "totalCollected" to ownerCol + livePrice,
                "lastOrderId" to orderId,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          } else {
            tx.set(
              ownerWalletRef,
              mapOf(
                "walletBalance" to livePrice,
                "totalCollected" to livePrice,
                "totalWithdrawn" to 0L,
                "lastOrderId" to orderId,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }

          tx.set(
            otxRef,
            mapOf(
              "type" to "DIAMOND_ORDER_COLLECTED",
              "method" to "WALLET",
              "amount" to livePrice,
              "title" to "ডায়মন্ড অর্ডার: ${liveName.take(60)} (UID: $cleanUid)",
              "orderId" to orderId,
              "payerUserId" to uid,
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
        }

        val orderPayload = mutableMapOf<String, Any>(
          "userId" to uid,
          "userName" to userName.trim().ifBlank { "Player" }.take(80),
          "packageId" to pkg.id,
          "packageName" to liveName.take(80),
          "diamonds" to liveDiamonds,
          "priceBdt" to livePrice,
          "ffUid" to cleanUid,
          "paymentMethod" to paymentMethod,
          "status" to "PENDING",
          "refunded" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        if (cleanIgn != null) orderPayload["ffIgn"] = cleanIgn
        if (paymentMethod != "WALLET" && cleanSender != null && cleanTrx != null) {
          orderPayload["senderNumber"] = cleanSender
          orderPayload["trxId"] = cleanTrx
        }
        tx.set(orderRef, orderPayload)
        null
      }.await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateDiamondOrderStatus(
    order: DiamondOrder,
    newStatus: String, // PROCESSING, APPROVED, COMPLETED, REJECTED, CANCELLED
    adminNote: String? = null,
  ): Result<Unit> {
    val docPath = "diamond_orders/${order.id}"
    return try {
      requireUserId()
      require(order.id.isNotBlank() && order.userId.isNotBlank())
      require(newStatus in listOf("PROCESSING", "APPROVED", "COMPLETED", "REJECTED", "CANCELLED"))

      val orderRef = db.collection("diamond_orders").document(order.id)
      val userRef = db.collection("users").document(order.userId)
      val refundTxId = "tx_${UUID.randomUUID().toString().replace("-", "").take(16)}"
      val refundTxRef = userRef.collection("transactions").document(refundTxId)

      db.runTransaction { tx ->
        val orderSnap = tx.get(orderRef)
        check(orderSnap.exists()) { "অর্ডারটি খুঁজে পাওয়া যায়নি" }
        val prevStatus = orderSnap.getString("status") ?: "PENDING"
        check(prevStatus in listOf("PENDING", "PROCESSING")) { "এই অর্ডারটি ইতিমধ্যেই চূড়ান্ত করা হয়েছে" }

        val shouldRefundWallet =
          newStatus in listOf("REJECTED", "CANCELLED") &&
            order.paymentMethod == "WALLET" &&
            orderSnap.getBoolean("refunded") != true

        val userSnap = if (shouldRefundWallet) tx.get(userRef) else null

        val updateMap = mutableMapOf<String, Any>(
          "status" to newStatus,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        val cleanNote = adminNote?.trim()?.takeIf { it.isNotBlank() }?.take(200)
        if (cleanNote != null) {
          updateMap["adminNote"] = cleanNote
        }
        if (shouldRefundWallet) {
          updateMap["refunded"] = true
        }
        tx.update(orderRef, updateMap)

        if (shouldRefundWallet && userSnap != null && userSnap.exists()) {
          val balance = userSnap.getLong("walletBalance") ?: 0L
          tx.update(
            userRef,
            mapOf(
              "walletBalance" to balance + order.priceBdt,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          tx.set(
            refundTxRef,
            mapOf(
              "userId" to order.userId,
              "type" to "DIAMOND_REFUND",
              "method" to "WALLET",
              "amount" to order.priceBdt,
              "title" to "${order.packageName.take(70)} অর্ডার বাতিল — টাকা ফেরত",
              "referenceId" to order.id,
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        null
      }.await()

      recordAdminActivity(
        actionType = "UPDATE_ORDER",
        targetId = order.id,
        targetTitle = "${order.packageName} • UID: ${order.ffUid}",
        details = "Status -> $newStatus (${order.userName})",
      )
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteMyAccount(): Result<Unit> {
    val user = auth.currentUser ?: return Result.failure(IllegalStateException("অ্যাকাউন্ট লগইন করা নেই"))
    val docPath = "users/${user.uid}"
    return try {
      val profileRef = db.collection("users").document(user.uid)
      profileRef.delete().await()
      try {
        user.delete().await()
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // If FirebaseAuthRecentLoginRequiredException occurs, profile is already removed and session signs out
        auth.signOut()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }
}
