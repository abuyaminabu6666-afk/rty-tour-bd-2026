package com.example.security

import android.accessibilityservice.AccessibilityServiceInfo
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.Debug
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import java.io.File
import java.security.MessageDigest

data class DeviceSecurityReport(
  val deviceLabel: String,
  val deviceHash: String,
  val emulatorDetected: Boolean,
  val tamperDetected: Boolean,
  val hookOrPanelDetected: Boolean,
  val virtualSpaceDetected: Boolean,
  val riskReasons: List<String>,
  val primaryAbi: String,
  val sensorCount: Int,
) {
  val isCleanMobile: Boolean
    get() = !emulatorDetected && !tamperDetected && !hookOrPanelDetected && !virtualSpaceDetected

  val securityStatus: String
    get() = when {
      emulatorDetected -> "EMULATOR"
      tamperDetected || hookOrPanelDetected || virtualSpaceDetected -> "TAMPERED"
      else -> "CLEAN"
    }

  val recommendedCheatType: String
    get() = if (emulatorDetected) "PC_EMULATOR" else "PANEL_AIMBOT"
}

object DeviceSecurityGuard {

  private val EMULATOR_SIGNATURES = listOf(
    "bluestacks", "bstk", "msi", "ldplayer", "nox", "bignox", "memu",
    "gameloop", "txgameassistant", "mumu", "genymotion", "vbox86",
    "smartgaga", "phoenixos", "primeos", "waydroid", "anbox",
    "ttvm", "andy", "droid4x", "goldfish", "ranchu", "qemu",
    "sdk_gphone", "generic_x86", "generic_x86_64", "emulator",
    "google_sdk", "remixos", "koplayer",
  )

  private val ROOT_BINARY_PATHS = listOf(
    "/system/bin/su",
    "/system/xbin/su",
    "/sbin/su",
    "/su/bin/su",
    "/data/local/xbin/su",
    "/data/local/bin/su",
    "/system/sd/xbin/su",
    "/system/app/Superuser.apk",
    "/sbin/magisk",
    "/system/bin/.ext/.su",
  )

  private val INJECTOR_MAP_KEYWORDS = listOf(
    "frida",
    "xposed",
    "lsposed",
    "edxposed",
    "substrate",
    "zygisk",
    "riru",
    "gameguardian",
    "cheatengine",
    "libsubstrate",
    "ffh4x",
    "modmenu",
    "regedit",
    "aimbot",
    "headshot",
    "wallhack",
    "injector",
    "esp",
  )

  private val MACRO_ACCESSIBILITY_KEYWORDS = listOf(
    "panel",
    "headshot",
    "ffh4x",
    "regedit",
    "aimbot",
    "autoclicker",
    "macro",
    "injector",
    "cheat",
    "modmenu",
  )

  private val VIRTUAL_PATH_KEYWORDS = listOf(
    "parallel",
    "virtual",
    "dual",
    "clone",
    "dkplugin",
    "vmos",
    "x8sandbox",
    "f1vm",
    "/999/",
  )

  fun initialPlaceholder(): DeviceSecurityReport =
    DeviceSecurityReport(
      deviceLabel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}".take(60),
      deviceHash = "DEV-CHECKING",
      emulatorDetected = false,
      tamperDetected = false,
      hookOrPanelDetected = false,
      virtualSpaceDetected = false,
      riskReasons = emptyList(),
      primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown",
      sensorCount = 0,
    )

  fun inspectDevice(context: Context): DeviceSecurityReport {
    val reasons = mutableListOf<String>()

    val propsJoined = listOf(
      Build.FINGERPRINT,
      Build.MODEL,
      Build.MANUFACTURER,
      Build.BRAND,
      Build.DEVICE,
      Build.PRODUCT,
      Build.HARDWARE,
      Build.BOARD,
      Build.HOST,
    ).joinToString(" ").lowercase()

    val matchedEmulatorSig = EMULATOR_SIGNATURES.firstOrNull { propsJoined.contains(it) }
    val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
    val hasArmAbi = Build.SUPPORTED_ABIS.any { it.contains("arm", ignoreCase = true) }
    val isX86Only = !hasArmAbi && Build.SUPPORTED_ABIS.any { it.contains("x86", ignoreCase = true) }

    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val allSensors = sensorManager?.getSensorList(Sensor.TYPE_ALL) ?: emptyList()
    val hasAccel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
    val hasEmulatorSensor = allSensors.any { s ->
      val combined = "${s.name} ${s.vendor}".lowercase()
      combined.contains("goldfish") || combined.contains("ranchu") ||
        combined.contains("qemu") || combined.contains("bluestacks") ||
        combined.contains("vbox")
    }

    val emulatorDetected = matchedEmulatorSig != null || isX86Only || hasEmulatorSensor || !hasAccel
    if (matchedEmulatorSig != null) {
      reasons += "হেড ইমুলেটর / PC এমুলেটর হার্ডওয়্যার শনাক্ত ($matchedEmulatorSig)"
    } else if (isX86Only) {
      reasons += "PC ভিত্তিক x86 এমুলেটর আর্কিটেকচার শনাক্ত (শুধুমাত্র মোবাইল অনুমোদিত)"
    } else if (hasEmulatorSensor || !hasAccel) {
      reasons += "ভার্চুয়াল এমুলেটর সেন্সর শনাক্ত হয়েছে"
    }

    val testKeys = Build.TAGS?.contains("test-keys", ignoreCase = true) == true
    val suFound = ROOT_BINARY_PATHS.any { path ->
      runCatching { File(path).exists() }.getOrDefault(false)
    }
    val tamperDetected = testKeys || suFound
    if (suFound) {
      reasons += "রুট / Magisk বাইনারি পাওয়া গেছে"
    } else if (testKeys) {
      reasons += "সিস্টেম test-keys / কাস্টম রোম শনাক্ত"
    }

    val debuggerAttached = Debug.isDebuggerConnected() || Debug.waitingForDebugger()
    val isAppDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    val suspiciousMapHit = scanProcMapsForInjectors()
    val suspiciousAccessibilityHit = scanEnabledAccessibilityServices(context)
    val hookOrPanelDetected = debuggerAttached || suspiciousMapHit != null || suspiciousAccessibilityHit != null
    if (debuggerAttached) {
      reasons += "সক্রিয় ডিবাগার বা রানটাইম হুক শনাক্ত"
    }
    if (suspiciousMapHit != null) {
      reasons += "মেমরি ইনজেক্টর / হেডশট প্যানেল ফ্রেমওয়ার্ক শনাক্ত ($suspiciousMapHit)"
    }
    if (suspiciousAccessibilityHit != null) {
      reasons += "সক্রিয় ম্যাক্রো / প্যানেল অটো-ক্লিকার সার্ভিস শনাক্ত ($suspiciousAccessibilityHit)"
    }
    // Note: isAppDebuggable is tracked for diagnostics only so debug builds remain usable by the organizer.
    val _ignoreDebuggableFlag = isAppDebuggable

    val dataPath = context.filesDir.absolutePath.lowercase()
    val virtualHit = VIRTUAL_PATH_KEYWORDS.firstOrNull { dataPath.contains(it) }
    val virtualSpaceDetected = virtualHit != null
    if (virtualHit != null) {
      reasons += "ভার্চুয়াল স্পেস বা ক্লোন অ্যাপ এনভায়রনমেন্ট শনাক্ত ($virtualHit)"
    }

    val deviceLabel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}".take(60)
    val deviceHash = computeDeviceHash(context)

    return DeviceSecurityReport(
      deviceLabel = deviceLabel,
      deviceHash = deviceHash,
      emulatorDetected = emulatorDetected,
      tamperDetected = tamperDetected,
      hookOrPanelDetected = hookOrPanelDetected,
      virtualSpaceDetected = virtualSpaceDetected,
      riskReasons = reasons,
      primaryAbi = primaryAbi,
      sensorCount = allSensors.size,
    )
  }

  private fun scanEnabledAccessibilityServices(context: Context): String? {
    return runCatching {
      val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager ?: return null
      val enabled = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
      enabled.forEach { info ->
        val idLower = (info.id ?: "").lowercase()
        val labelLower = (info.resolveInfo?.loadLabel(context.packageManager)?.toString() ?: "").lowercase()
        val hit = MACRO_ACCESSIBILITY_KEYWORDS.firstOrNull { kw -> idLower.contains(kw) || labelLower.contains(kw) }
        if (hit != null) return hit
      }
      null
    }.getOrNull()
  }

  private fun scanProcMapsForInjectors(): String? {
    return runCatching {
      val mapsFile = File("/proc/self/maps")
      if (!mapsFile.canRead()) return null
      mapsFile.useLines { lines ->
        lines.take(800).forEach { line ->
          val lower = line.lowercase()
          val hit = INJECTOR_MAP_KEYWORDS.firstOrNull { lower.contains(it) }
          if (hit != null) return@useLines hit
        }
        null
      }
    }.getOrNull()
  }

  @SuppressLint("HardwareIds")
  private fun computeDeviceHash(context: Context): String {
    val androidId = runCatching {
      Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
    }.getOrNull().orEmpty()
    val raw = "$androidId|${Build.BOARD}|${Build.HARDWARE}|${Build.BRAND}|${Build.MODEL}"
    val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
    val hex = digest.joinToString("") { "%02x".format(it) }.uppercase()
    return "DEV-${hex.take(12)}"
  }
}
