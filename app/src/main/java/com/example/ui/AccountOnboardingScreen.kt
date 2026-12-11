package com.example.ui

import android.util.Patterns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UserProfile
import com.example.ui.theme.BlazeAmber
import com.example.ui.theme.BlazeGold
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.VictoryGreen

@Composable
fun AccountOnboardingScreen(
  profile: UserProfile,
  initialEmail: String? = null,
  initialPhone: String? = null,
  hasInitialPassHash: Boolean = false,
  isBusy: Boolean,
  onSaveProfile: (String, String, String, String, String, String?) -> Unit,
  onSignOut: () -> Unit,
) {
  var displayName by remember(profile.userId) { mutableStateOf(profile.displayName) }
  var email by remember(profile.userId) {
    mutableStateOf(
      initialEmail?.takeIf { it.isNotBlank() } ?: profile.email
    )
  }
  var ffIgn by remember(profile.userId) { mutableStateOf(profile.ffIgn ?: "") }
  var ffUid by remember(profile.userId) { mutableStateOf(profile.ffUid ?: "") }
  var phone by remember(profile.userId) {
    mutableStateOf(
      initialPhone?.takeIf { it.isNotBlank() } ?: (profile.phone ?: "")
    )
  }
  val passwordAlreadySet = hasInitialPassHash || !profile.withdrawPassHash.isNullOrBlank()
  var password by remember(profile.userId) { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }

  ArenaBackdrop {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 20.dp)
        .widthIn(max = 520.dp)
        .align(Alignment.Center),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_victory_trophy),
        contentDescription = "RTY TOUR BD",
        modifier = Modifier
          .size(84.dp)
          .clip(CircleShape)
          .border(2.dp, BlazeGold, CircleShape),
        contentScale = ContentScale.Crop,
      )

      Spacer(modifier = Modifier.height(12.dp))

      Surface(
        color = BlazeAmber.copy(alpha = 0.22f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, BlazeGold.copy(alpha = 0.65f)),
      ) {
        Text(
          text = "FREE FIRE SQUAD ID • খেলোয়াড় রেজিস্ট্রেশন",
          style = MaterialTheme.typography.labelMedium,
          color = BlazeGold,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = "আপনার ইউজার অ্যাকাউন্ট সম্পন্ন করুন",
        style = MaterialTheme.typography.headlineSmall,
        color = Color.White,
        textAlign = TextAlign.Center,
      )
      Text(
        text = "ইমেইল, মোবাইল নম্বর ও ফ্রি ফায়ার তথ্য দিয়ে রেজিস্ট্রেশন সম্পন্ন করুন",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(18.dp))

      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface.copy(alpha = 0.86f)),
        border = gamingAccentBorder(),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text("আপনার নাম") },
            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = BlazeGold) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input"),
          )

          OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("ইমেইল ঠিকানা (Email)") },
            placeholder = { Text("example@gmail.com") },
            leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null, tint = BlazeGold) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("onboarding_email_input"),
          )

          OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("মোবাইল নম্বর (বিকাশ/নগদ/যোগাযোগ)") },
            placeholder = { Text("017XXXXXXXX") },
            leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null, tint = VictoryGreen) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("onboarding_phone_input"),
          )

          OutlinedTextField(
            value = ffIgn,
            onValueChange = { ffIgn = it },
            label = { Text("ফ্রি ফায়ার গেমের নাম (IGN)") },
            placeholder = { Text("যেমন: RTY_SAKIB") },
            leadingIcon = { Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = BlazeAmber) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("onboarding_ign_input"),
          )

          OutlinedTextField(
            value = ffUid,
            onValueChange = { ffUid = it.filter(Char::isDigit) },
            label = { Text("ফ্রি ফায়ার UID") },
            placeholder = { Text("যেমন: 1928374650") },
            leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null, tint = VictoryGreen) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("onboarding_uid_input"),
          )

          if (!passwordAlreadySet) {
            OutlinedTextField(
              value = password,
              onValueChange = { password = it },
              label = { Text("অ্যাকাউন্ট / উইথড্র পাসওয়ার্ড (৪-২০ অক্ষর)") },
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
              modifier = Modifier.fillMaxWidth().testTag("onboarding_password_input"),
            )
          } else {
            Surface(
              color = VictoryGreen.copy(alpha = 0.14f),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, VictoryGreen.copy(alpha = 0.45f)),
            ) {
              Text(
                text = "নম্বর ও পাসওয়ার্ড সেভ করা হয়েছে ✅",
                style = MaterialTheme.typography.bodySmall,
                color = VictoryGreen,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              )
            }
          }

          val cleanEmail = email.trim()
          val cleanPhone = phone.trim()
          val cleanPassword = password.trim()
          val passwordValid = passwordAlreadySet || cleanPassword.length in 4..20
          val valid =
            displayName.trim().length >= 2 &&
              cleanEmail.length in 5..150 &&
              Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches() &&
              ffIgn.trim().length >= 2 &&
              ffUid.trim().length >= 4 &&
              cleanPhone.count(Char::isDigit) in 10..15 &&
              cleanPhone.length in 10..20 &&
              passwordValid

          Button(
            onClick = {
              onSaveProfile(
                displayName,
                email,
                ffIgn,
                ffUid,
                phone,
                if (passwordAlreadySet) null else cleanPassword,
              )
            },
            enabled = !isBusy && valid,
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("activate_account_button"),
            colors = ButtonDefaults.buttonColors(containerColor = BlazeAmber, contentColor = Color(0xFF1A0A00)),
            shape = RoundedCornerShape(14.dp),
          ) {
            if (isBusy) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color(0xFF1A0A00), strokeWidth = 2.dp)
            } else {
              Icon(Icons.Filled.CheckCircle, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("রেজিস্ট্রেশন সম্পন্ন করুন", fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      TextButton(onClick = onSignOut) {
        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("অন্য অ্যাকাউন্ট দিয়ে সাইন-ইন করুন")
      }
    }
  }
}
