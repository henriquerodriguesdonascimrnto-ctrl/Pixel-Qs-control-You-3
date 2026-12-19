package com.example.data

import android.graphics.Bitmap

enum class ThemeMode(val label: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Escuro")
}

data class BatteryState(
    val levelPercent: Int = 100,
    val isCharging: Boolean = false
) {
    val isLowAndNotCharging: Boolean get() = levelPercent <= 20 && !isCharging
}

data class SystemStatus(
    val wifiEnabled: Boolean = true,
    val wifiLabel: String = "Wi-Fi",
    val mobileDataEnabled: Boolean = false,
    val carrierName: String = "Rede",
    val signalLevel: Int = 4,
    val bluetoothEnabled: Boolean = false,
    val flashlightEnabled: Boolean = false,
    val dndEnabled: Boolean = false,
    val airplaneModeEnabled: Boolean = false,
    val autoRotateEnabled: Boolean = true,
    val ringerMode: RingerState = RingerState.NORMAL,
    val locationEnabled: Boolean = true,
    val batterySaverEnabled: Boolean = false,
    val caffeineEnabled: Boolean = false,
    val colorInversionEnabled: Boolean = false,
    val brightness: Float = 0.65f,
    val battery: BatteryState = BatteryState()
)

enum class RingerState(val label: String, val subtitle: String) {
    NORMAL("Som", "Toque ativo"),
    VIBRATE("Vibração", "Só vibrar"),
    SILENT("Silencioso", "Sem som")
}

data class NotificationItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val postTime: Long,
    val icon: Bitmap? = null,
    val isClearable: Boolean = true
)

data class PermissionStatus(
    val overlayGranted: Boolean = false,
    val writeSettingsGranted: Boolean = false,
    val notificationListenerGranted: Boolean = false,
    val dndPolicyGranted: Boolean = false,
    val accessibilityGranted: Boolean = false,
    val postNotificationsGranted: Boolean = false
)

enum class ExtractionResult {
    SUCCESS_WALLPAPER,
    SUCCESS_PICKER,
    BLOCKED_BY_OS,
    PAUSED_LOW_BATTERY,
    FAILED
}

data class AppPrefsSnapshot(
    val activePaletteId: String = "lavanda_pixel",
    val dynamicWallpaperEnabled: Boolean = true,
    val pauseAtLowBatteryEnabled: Boolean = true,
    val gestureHeightDp: Int = 36,
    val serviceEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val lastWallpaperHex: Int? = null,
    val lastColorUpdateMillis: Long = 0L
)
