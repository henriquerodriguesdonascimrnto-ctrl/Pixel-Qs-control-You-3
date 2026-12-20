package com.example.data

import android.app.PendingIntent
import android.graphics.Bitmap

enum class ThemeMode(val label: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Escuro")
}

enum class TriggerPosition(val label: String, val shortLabel: String) {
    FULL("Largura total", "Total"),
    LEFT_HALF("Lado esquerdo 50%", "Esquerda"),
    RIGHT_HALF("Lado direito 50%", "Direita")
}

enum class SplashDurationOption(val label: String, val durationMs: Long) {
    SHORT("2s", 2000L),
    MEDIUM("5s", 5500L),
    LONG("8s", 8000L)
}

enum class TileId(val defaultTitle: String, val defaultLarge: Boolean, val defaultPage: Int) {
    WIFI("Wi-Fi", true, 0),
    BLUETOOTH("Bluetooth", true, 0),
    FLASHLIGHT("Lanterna", false, 0),
    MOBILE_DATA("Dados móveis", false, 0),
    DND("Não perturbe", true, 0),
    AIRPLANE("Modo avião", false, 0),
    AUTO_ROTATE("Rotação", false, 0),
    RINGER("Som / Vibração", true, 0),
    LOCATION("Localização", true, 1),
    HOTSPOT("Roteador", true, 1),
    BATTERY_SAVER("Economia", false, 1),
    SCREENSHOT("Captura", false, 1),
    CAFFEINE("Cafeína", true, 1),
    PRIVATE_DNS("DNS Privado", true, 1),
    COLOR_INVERSION("Inversão", false, 1),
    CALCULATOR("Calculadora", false, 1)
}

data class TilePlacement(
    val id: TileId,
    val isLarge: Boolean,
    val page: Int,
    val order: Int,
    val visible: Boolean = true
)

object TileLayoutDefaults {
    fun defaultPlacements(): List<TilePlacement> = listOf(
        // Page 1
        TilePlacement(TileId.WIFI, true, 0, 0, true),
        TilePlacement(TileId.BLUETOOTH, true, 0, 1, true),
        TilePlacement(TileId.FLASHLIGHT, false, 0, 2, true),
        TilePlacement(TileId.MOBILE_DATA, false, 0, 3, true),
        TilePlacement(TileId.DND, true, 0, 4, true),
        TilePlacement(TileId.AIRPLANE, false, 0, 5, true),
        TilePlacement(TileId.AUTO_ROTATE, false, 0, 6, true),
        TilePlacement(TileId.RINGER, true, 0, 7, true),
        // Page 2
        TilePlacement(TileId.LOCATION, true, 1, 0, true),
        TilePlacement(TileId.HOTSPOT, true, 1, 1, true),
        TilePlacement(TileId.BATTERY_SAVER, false, 1, 2, true),
        TilePlacement(TileId.SCREENSHOT, false, 1, 3, true),
        TilePlacement(TileId.CAFFEINE, true, 1, 4, true),
        TilePlacement(TileId.PRIVATE_DNS, true, 1, 5, true),
        TilePlacement(TileId.COLOR_INVERSION, false, 1, 6, true),
        TilePlacement(TileId.CALCULATOR, false, 1, 7, true)
    )

    fun serialize(items: List<TilePlacement>): String =
        items.joinToString(";") {
            "${it.id.name},${if (it.isLarge) 1 else 0},${it.page},${it.order},${if (it.visible) 1 else 0}"
        }

    fun deserialize(raw: String?): List<TilePlacement> {
        if (raw.isNullOrBlank()) return defaultPlacements()
        val parsed = raw.split(";").mapNotNull { entry ->
            val parts = entry.split(",")
            if (parts.size != 5) return@mapNotNull null
            val id = runCatching { TileId.valueOf(parts[0]) }.getOrNull() ?: return@mapNotNull null
            val isLarge = parts[1] == "1"
            val page = parts[2].toIntOrNull()?.coerceIn(0, 1) ?: 0
            val order = parts[3].toIntOrNull() ?: 0
            val visible = parts[4] == "1"
            TilePlacement(id, isLarge, page, order, visible)
        }
        val existingIds = parsed.map { it.id }.toSet()
        val missing = defaultPlacements().filter { it.id !in existingIds }
        return if (parsed.isEmpty()) defaultPlacements() else parsed + missing
    }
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
    val isClearable: Boolean = true,
    val contentIntent: PendingIntent? = null,
    val isAutoCancel: Boolean = true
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
    val triggerPosition: TriggerPosition = TriggerPosition.FULL,
    val serviceEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val splashDuration: SplashDurationOption = SplashDurationOption.MEDIUM,
    val lastWallpaperHex: Int? = null,
    val lastColorUpdateMillis: Long = 0L,
    val tileLayout: List<TilePlacement> = TileLayoutDefaults.defaultPlacements()
)
