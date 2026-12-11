package com.example.ui

import android.app.Activity
import android.content.Context
import android.util.Log
import android.util.Patterns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.data.PasswordHashUtil
import com.example.ui.theme.BlazeAmber
import com.example.ui.theme.BlazeGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.VictoryGreen
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

fun attemptAutoSignIn(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: () -> Unit,
  onUnauthenticated: () -> Unit,
  scope: CoroutineScope,
) {
  if (Firebase.auth.currentUser != null) {
    onAuthSuccess()
    return
  }
  val clientId =
    try {
      context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
      onUnauthenticated()
      return
    }
  val googleIdOption =
    GetGoogleIdOption.Builder()
      .setFilterByAuthorizedAccounts(true)
      .setServerClientId(clientId)
      .setAutoSelectEnabled(true)
      .build()
  val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
  scope.launch {
    try {
      val cred = credentialManager.getCredential(context, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
      } else {
        onUnauthenticated()
      }
    } catch (_: Exception) {
      onUnauthenticated()
    }
  }
}

fun onGoogleSignInClicked(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
  scope: CoroutineScope,
  onAuthCancelled: () -> Unit = {},
) {
  val clientId =
    try {
      context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
      onAuthError("Google Sign-In কনফিগারেশন পাওয়া যায়নি")
      return
    }
  val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
  val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
  scope.launch {
    try {
      val activity = context as? Activity
      if (activity == null) {
        onAuthError("Activity পাওয়া যায়নি")
        return@launch
      }
      val cred = credentialManager.getCredential(activity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
      } else {
        onAuthError("অপ্রত্যাশিত ক্রেডেনশিয়াল টাইপ")
      }
    } catch (e: GetCredentialCancellationException) {
      Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
      onAuthCancelled()
    } catch (e: Exception) {
      Log.e("Auth", "Google Sign-In failed", e)
      onAuthError(e.localizedMessage ?: "সাইন-ইন সম্পন্ন করা যায়নি")
    }
  }
}

fun signOut(
  credentialManager: CredentialManager,
  scope: CoroutineScope,
  onSignOutComplete: () -> Unit = {},
) {
  scope.launch {
    withContext(NonCancellable) {
      try {
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w("Auth", "Failed to clear credential state: ${e.message}")
      } finally {
        Firebase.auth.signOut()
        onSignOutComplete()
      }
    }
  }
}

data class RegistrationDraft(
  val email: String? = null,
  val phone: String? = null,
  val passHash: String? = null,
)

object RegistrationDraftStore {
  private const val PREF_NAME = "rty_registration_draft"
  private const val KEY_EMAIL = "pending_email"
  private const val KEY_PHONE = "pending_phone"
  private const val KEY_PASS_HASH = "pending_pass_hash"

  fun saveDraft(context: Context, email: String, phone: String, password: String) {
    val cleanEmail = email.trim()
    val passHash = PasswordHashUtil.hashPassword(password.trim())
    context.applicationContext
      .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_EMAIL, cleanEmail.ifBlank { null })
      .putString(KEY_PHONE, phone.trim())
      .putString(KEY_PASS_HASH, passHash)
      .apply()
  }

  fun peekDraft(context: Context): RegistrationDraft {
    val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    return RegistrationDraft(
      email = prefs.getString(KEY_EMAIL, null),
      phone = prefs.getString(KEY_PHONE, null),
      passHash = prefs.getString(KEY_PASS_HASH, null),
    )
  }

  fun clearDraft(context: Context) {
    context.applicationContext
      .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
      .edit()
      .clear()
      .apply()
  }
}

@Composable
fun AuthScreen(
  onAuthSuccess: (isAdminLoginIntent: Boolean) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var isRegisterMode by remember { mutableStateOf(true) }
  var emailInput by remember { mutableStateOf("") }
  var phoneInput by remember { mutableStateOf("") }
  var passwordInput by remember { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianBg)
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_ff_battle_backdrop),
      contentDescription = "RTY TOUR BD Free Fire Arena Background",
      modifier = Modifier.fillMaxSize(),
      contentScale = ContentScale.Crop,
      alpha = 0.56f,
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              ObsidianBg.copy(alpha = 0.44f),
              ObsidianBg.copy(alpha = 0.78f),
              ObsidianBg.copy(alpha = 0.94f),
            )
          )
        )
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 20.dp)
        .widthIn(max = 520.dp)
        .align(Alignment.Center),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_victory_trophy),
        contentDescription = "RTY TOUR BD Trophy",
        modifier = Modifier
          .size(96.dp)
          .clip(CircleShape)
          .border(2.dp, BlazeGold.copy(alpha = 0.8f), CircleShape),
        contentScale = ContentScale.Crop,
      )

      Spacer(modifier = Modifier.height(14.dp))

      Surface(
        color = BlazeAmber.copy(alpha = 0.22f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, BlazeGold.copy(alpha = 0.7f)),
      ) {
        Text(
          text = "FREE FIRE ESPORTS ARENA • BOOYAH HUB",
          style = MaterialTheme.typography.labelMedium,
          color = BlazeGold,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = "RTY TOUR BD",
        style = MaterialTheme.typography.displaySmall,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(4.dp))

      Text(
        text = "ফ্রি ফায়ার টুর্নামেন্ট, লাইভ স্কোরবোর্ড, অটোমেটিক পয়েন্ট টেবিল ও বিকাশ/নগদ ওয়ালেট",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(16.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = isRegisterMode,
          onClick = {
            isRegisterMode = true
            errorMessage = null
          },
          leadingIcon = { Icon(Icons.Filled.HowToReg, contentDescription = null, modifier = Modifier.size(18.dp)) },
          label = { Text("নতুন রেজিস্ট্রেশন") },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = BlazeAmber,
            selectedLabelColor = Color(0xFF1A0A00),
            selectedLeadingIconColor = Color(0xFF1A0A00),
          ),
          modifier = Modifier.weight(1f).testTag("auth_mode_register_chip"),
        )
        FilterChip(
          selected = !isRegisterMode,
          onClick = {
            isRegisterMode = false
            errorMessage = null
          },
          leadingIcon = { Icon(Icons.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp)) },
          label = { Text("পুরোনো আইডি লগইন") },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = BlazeAmber,
            selectedLabelColor = Color(0xFF1A0A00),
            selectedLeadingIconColor = Color(0xFF1A0A00),
          ),
          modifier = Modifier.weight(1f).testTag("auth_mode_login_chip"),
        )
      }

      Spacer(modifier = Modifier.height(12.dp))

      if (isRegisterMode) {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = ObsidianSurface.copy(alpha = 0.86f)),
          border = gamingAccentBorder(primaryColor = BlazeAmber, secondaryColor = ElectricCyan),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "মোবাইল নম্বর ও পাসওয়ার্ড দিয়ে রেজিস্ট্রেশন",
              style = MaterialTheme.typography.titleMedium,
              color = BlazeGold,
              fontWeight = FontWeight.Bold,
            )
            OutlinedTextField(
              value = phoneInput,
              onValueChange = {
                phoneInput = it
                errorMessage = null
              },
              label = { Text("মোবাইল নম্বর (Mobile Number) *") },
              placeholder = { Text("017XXXXXXXX") },
              leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null, tint = VictoryGreen) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("auth_phone_input"),
            )
            OutlinedTextField(
              value = passwordInput,
              onValueChange = {
                passwordInput = it
                errorMessage = null
              },
              label = { Text("পাসওয়ার্ড সেট করুন (৪-২০ অক্ষর) *") },
              placeholder = { Text("গোপন পাসওয়ার্ড লিখুন") },
              leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = BlazeAmber) },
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
              modifier = Modifier.fillMaxWidth().testTag("auth_password_input"),
            )
            OutlinedTextField(
              value = emailInput,
              onValueChange = {
                emailInput = it
                errorMessage = null
              },
              label = { Text("ইমেইল (ঐচ্ছিক - থাকলে দিন)") },
              placeholder = { Text("example@gmail.com") },
              leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null, tint = BlazeGold) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("auth_email_input"),
            )
            Text(
              text = "নম্বর ও পাসওয়ার্ড দেওয়ার পর নিরাপদ Google ভেরিফিকেশনের মাধ্যমে আপনার অ্যাকাউন্ট তৈরি হবে। সতর্কতা: প্রতিটি ডিভাইসে মাত্র ১ বারই নতুন আইডি রেজিস্টার করা যাবে (অন্য ডিভাইসের পুরোনো আইডি থাকলে 'পুরোনো আইডি লগইন' ট্যাব ব্যবহার করুন)।",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Spacer(modifier = Modifier.height(14.dp))
      }

      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface.copy(alpha = 0.84f)),
        border = gamingAccentBorder(primaryColor = ElectricCyan, secondaryColor = BlazeAmber),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FeatureRow(
            icon = Icons.Filled.EmojiEvents,
            tint = BlazeGold,
            title = "একবার রেজিস্ট্রেশন, যেকোনো ডিভাইসে লগইন",
            subtitle = "একই ডিভাইসে ২ বার রেজিস্টার করা যাবে না, তবে অন্য ডিভাইসে খোলা পুরোনো আইডি দিয়ে লগইন করা যাবে",
          )
          FeatureRow(
            icon = Icons.Filled.Security,
            tint = ElectricCyan,
            title = "RTY Anti-Cheat & Emulator Shield",
            subtitle = "প্যানেল, হ্যাক, চিট, রুট ও PC এমুলেটর সম্পূর্ণ নিষিদ্ধ",
          )
          if (!isRegisterMode) {
            FeatureRow(
              icon = Icons.Filled.AccountBalanceWallet,
              tint = VictoryGreen,
              title = "বিকাশ ও নগদ ওয়ালেট",
              subtitle = "সেন্ড মানি করে ওয়ালেটে টাকা যোগ করুন এবং এন্ট্রি ফি পরিশোধ করুন",
            )
            FeatureRow(
              icon = Icons.Filled.Leaderboard,
              tint = BlazeAmber,
              title = "লাইভ স্কোরবোর্ড ও ২৪/৭ সাপোর্ট",
              subtitle = "অটোমেটিক পয়েন্ট টেবিল ও অ্যাডমিনের সাথে সরাসরি লাইভ চ্যাট",
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      if (errorMessage != null) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        ) {
          Text(
            text = errorMessage ?: "",
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      Button(
        onClick = {
          if (isRegisterMode) {
            val cleanPhone = phoneInput.trim()
            val cleanPass = passwordInput.trim()
            val cleanEmail = emailInput.trim()
            if (cleanPhone.count(Char::isDigit) !in 10..15 || cleanPhone.length !in 10..20) {
              errorMessage = "অনুগ্রহ করে সঠিক ১১ ডিজিটের মোবাইল নম্বর লিখুন (যেমন: 017XXXXXXXX)"
              return@Button
            }
            if (cleanPass.length !in 4..20) {
              errorMessage = "পাসওয়ার্ড কমপক্ষে ৪ থেকে ২০ অক্ষরের মধ্যে দিন"
              return@Button
            }
            if (cleanEmail.isNotBlank() && (cleanEmail.length !in 5..150 || !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches())) {
              errorMessage = "ইমেইল লিখলে সঠিক ফরম্যাটে লিখুন (অথবা খালি রাখুন)"
              return@Button
            }
            RegistrationDraftStore.saveDraft(context, cleanEmail, cleanPhone, cleanPass)
          } else {
            RegistrationDraftStore.clearDraft(context)
          }

          isLoading = true
          errorMessage = null
          onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
              isLoading = false
              onAuthSuccess(false)
            },
            onAuthError = { msg ->
              isLoading = false
              errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
              isLoading = false
            },
          )
        },
        enabled = !isLoading,
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("google_sign_in_button"),
        colors = ButtonDefaults.buttonColors(
          containerColor = BlazeAmber,
          contentColor = Color(0xFF1A0A00),
        ),
        shape = RoundedCornerShape(14.dp),
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            color = Color(0xFF1A0A00),
            strokeWidth = 2.5.dp,
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text("যাচাই করা হচ্ছে...", fontWeight = FontWeight.Bold)
        } else {
          Text(
            text = if (isRegisterMode) "নম্বর ও পাসওয়ার্ডে রেজিস্ট্রেশন করুন" else "Google দিয়ে লগইন করুন",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedButton(
        onClick = {
          RegistrationDraftStore.clearDraft(context)
          isLoading = true
          errorMessage = null
          onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
              isLoading = false
              onAuthSuccess(true)
            },
            onAuthError = { msg ->
              isLoading = false
              errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
              isLoading = false
            },
          )
        },
        enabled = !isLoading,
        border = BorderStroke(1.dp, BlazeGold.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("admin_login_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.AdminPanelSettings,
          contentDescription = "Admin Login",
          tint = BlazeGold,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "অ্যাডমিন প্যানেল লগইন (Super / Admin 1-3)",
          color = BlazeGold,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }

      Spacer(modifier = Modifier.height(6.dp))

      Text(
        text = "শুধুমাত্র ১ জন সুপার অ্যাডমিন ও অনুমোদিত ৩ জন Normal Admin অ্যাকাউন্ট থেকেই অ্যাডমিন প্যানেলে লগইন করা যাবে।",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun FeatureRow(
  icon: ImageVector,
  tint: Color,
  title: String,
  subtitle: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .size(40.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(tint.copy(alpha = 0.14f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = tint,
        modifier = Modifier.size(22.dp),
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
