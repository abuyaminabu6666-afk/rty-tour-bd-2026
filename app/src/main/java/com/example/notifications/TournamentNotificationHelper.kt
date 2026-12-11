package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object TournamentNotificationHelper {
  const val CHANNEL_ID = "rty_match_alerts"
  private const val PREF_NAME = "rty_notif_state"
  const val EXTRA_MATCH_ID = "extra_match_id"
  const val EXTRA_MATCH_TITLE = "extra_match_title"

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(NotificationManager::class.java) ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            "ম্যাচ ও রুম আইডি অ্যালার্ট",
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description = "ফ্রি ফায়ার ম্যাচ শুরু হওয়ার আগে এবং রুম আইডি ও পাসওয়ার্ড প্রকাশের অটোমেটিক নোটিফিকেশন"
            enableVibration(true)
          }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun notifyRoomPublished(
    context: Context,
    matchId: String,
    matchTitle: String,
    roomId: String,
    roomPassword: String,
  ): Boolean {
    val signature = "${roomId.trim()}|${roomPassword.trim()}"
    val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    val key = "room_$matchId"
    if (prefs.getString(key, null) == signature) return false
    prefs.edit().putString(key, signature).apply()

    showNotification(
      context = context,
      notificationId = ("room_$matchId").hashCode(),
      matchId = matchId,
      title = "🎮 রুম আইডি ও পাসওয়ার্ড প্রকাশ হয়েছে!",
      body = "$matchTitle • Room ID: $roomId • Pass: $roomPassword",
    )
    return true
  }

  fun notifyMatchLive(
    context: Context,
    matchId: String,
    matchTitle: String,
  ): Boolean {
    val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    val key = "live_$matchId"
    if (prefs.getBoolean(key, false)) return false
    prefs.edit().putBoolean(key, true).apply()

    cancelPreMatchReminder(context, matchId)
    showNotification(
      context = context,
      notificationId = ("live_$matchId").hashCode(),
      matchId = matchId,
      title = "🔴 ম্যাচ শুরু হয়েছে! ($matchTitle)",
      body = "আপনার ম্যাচটি এখন LIVE — এখনই কাস্টম রুমে জয়েন করুন!",
    )
    return true
  }

  fun notifyMatchCancelled(
    context: Context,
    matchId: String,
    matchTitle: String,
    entryFee: Long,
  ): Boolean {
    val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    val key = "cancel_$matchId"
    if (prefs.getBoolean(key, false)) return false
    prefs.edit().putBoolean(key, true).apply()

    cancelPreMatchReminder(context, matchId)
    val body =
      if (entryFee > 0L) {
        "দুঃখিত, $matchTitle ম্যাচটি বাতিল করা হয়েছে। আপনার ৳$entryFee এন্ট্রি ফি ওয়ালেটে অটোমেটিক ফেরত দেওয়া হয়েছে!"
      } else {
        "দুঃখিত, $matchTitle ম্যাচটি বাতিল করা হয়েছে।"
      }
    showNotification(
      context = context,
      notificationId = ("cancel_$matchId").hashCode(),
      matchId = matchId,
      title = "❌ ম্যাচ বাতিল — এন্ট্রি ফি ফেরত ($matchTitle)",
      body = body,
    )
    return true
  }

  fun schedulePreMatchReminder(
    context: Context,
    matchId: String,
    matchTitle: String,
    startEpochMillis: Long,
  ) {
    val now = System.currentTimeMillis()
    if (startEpochMillis <= now + 15_000L) return

    val reminderAt = startEpochMillis - 10 * 60_000L
    val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    val key = "pre_sent_$matchId"

    if (reminderAt <= now) {
      if (!prefs.getBoolean(key, false)) {
        prefs.edit().putBoolean(key, true).apply()
        val minsLeft = ((startEpochMillis - now) / 60_000L).coerceAtLeast(1L)
        showNotification(
          context = context,
          notificationId = ("pre_$matchId").hashCode(),
          matchId = matchId,
          title = "⏰ ম্যাচ শুরু হতে $minsLeft মিনিট বাকি!",
          body = "$matchTitle • রুম আইডি দেখে দ্রুত কাস্টম রুমে প্রবেশ করুন।",
        )
      }
      return
    }

    val scheduledKey = "pre_sched_$matchId"
    if (prefs.getLong(scheduledKey, 0L) == reminderAt) return
    prefs.edit().putLong(scheduledKey, reminderAt).apply()

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pendingIntent = buildReminderPendingIntent(context, matchId, matchTitle)
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminderAt, pendingIntent)
      } else {
        alarmManager.set(AlarmManager.RTC_WAKEUP, reminderAt, pendingIntent)
      }
    } catch (_: SecurityException) {
      // Fallback gracefully if OEM denies alarm scheduling
    }
  }

  fun cancelPreMatchReminder(context: Context, matchId: String) {
    val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    val scheduledKey = "pre_sched_$matchId"
    if (prefs.getLong(scheduledKey, 0L) == 0L) return
    prefs.edit().remove(scheduledKey).apply()
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pendingIntent = buildReminderPendingIntent(context, matchId, "")
    alarmManager.cancel(pendingIntent)
  }

  private fun buildReminderPendingIntent(
    context: Context,
    matchId: String,
    matchTitle: String,
  ): PendingIntent {
    val intent =
      Intent(context.applicationContext, MatchReminderReceiver::class.java).apply {
        putExtra(EXTRA_MATCH_ID, matchId)
        putExtra(EXTRA_MATCH_TITLE, matchTitle)
      }
    return PendingIntent.getBroadcast(
      context.applicationContext,
      ("alarm_$matchId").hashCode(),
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  fun showNotification(
    context: Context,
    notificationId: Int,
    matchId: String,
    title: String,
    body: String,
  ) {
    if (!hasNotificationPermission(context)) return
    ensureChannel(context)

    val launchIntent =
      Intent(context.applicationContext, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(EXTRA_MATCH_ID, matchId)
      }
    val contentIntent =
      PendingIntent.getActivity(
        context.applicationContext,
        notificationId,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context.applicationContext, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(contentIntent)
        .build()

    val manager = context.getSystemService(NotificationManager::class.java) ?: return
    manager.notify(notificationId, notification)
  }
}

class MatchReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val matchId = intent.getStringExtra(TournamentNotificationHelper.EXTRA_MATCH_ID) ?: return
    val matchTitle = intent.getStringExtra(TournamentNotificationHelper.EXTRA_MATCH_TITLE)?.ifBlank { "টুর্নামেন্ট ম্যাচ" } ?: "টুর্নামেন্ট ম্যাচ"
    val prefs = context.applicationContext.getSharedPreferences("rty_notif_state", Context.MODE_PRIVATE)
    prefs.edit().putBoolean("pre_sent_$matchId", true).apply()

    TournamentNotificationHelper.showNotification(
      context = context,
      notificationId = ("pre_$matchId").hashCode(),
      matchId = matchId,
      title = "⏰ আর ১০ মিনিট পর ম্যাচ শুরু! ($matchTitle)",
      body = "অ্যাপে ঢুকে রুম আইডি ও পাসওয়ার্ড চেক করে রুমে জয়েন করুন।",
    )
  }
}
