package com.example.data

import android.app.PendingIntent
import android.app.RemoteInput
import android.graphics.Bitmap
import androidx.annotation.StringRes
import com.example.R

enum class ThemeMode(@StringRes val labelRes: Int) {
    SYSTEM(R.string.theme_system),
    LIGHT(R.string.theme_light),
    DARK(R.string.theme_dark)
}

enum class AnimationSpeed(@StringRes val labelRes: Int) {
    STANDARD(R.string.anim_speed_standard),
    FAST(R.string.anim_speed_fast),
    DISABLED(R.string.anim_speed_disabled)
}

enum class AppLanguage {
    SYSTEM,
    EN,
    PT,
    ES
}

enum class TriggerPosition(@StringRes val labelRes: Int, @StringRes val shortLabelRes: Int) {
    FULL(R.string.trigger_full, R.string.trigger_full_short),
    LEFT_HALF(R.string.trigger_left, R.string.trigger_left_short),
    RIGHT_HALF(R.string.trigger_right, R.string.trigger_right_short)
}

enum class TileId(@StringRes val titleRes: Int, val defaultLarge: Boolean, val defaultPage: Int) {
    WIFI(R.string.tile_wifi, true, 0),
    BLUETOOTH(R.string.tile_bluetooth, true, 0),
    FLASHLIGHT(R.string.tile_flashlight, false, 0),
    AUTO_BRIGHTNESS(R.string.tile_auto_brightness, false, 0),
    DND(R.string.tile_dnd, true, 0),
    AIRPLANE(R.string.tile_airplane, false, 0),
    AUTO_ROTATE(R.string.tile_rotate, false, 0),
    RINGER(R.string.tile_ringer_normal, true, 0),
    LOCATION(R.string.tile_location, false, 0),
    HOTSPOT(R.string.tile_hotspot, false, 0),
    BATTERY_SAVER(R.string.tile_battery_saver, false, 0),
    SCREENSHOT(R.string.tile_screenshot, false, 0),
    CAFFEINE(R.string.tile_caffeine, true, 1),
    PRIVATE_DNS(R.string.tile_private_dns, true, 1),
    COLOR_INVERSION(R.string.tile_color_inversion, false, 1),
    CALCULATOR(R.string.tile_calculator, false, 1),
    DARK_MODE(R.string.tile_dark_mode, false, 1),
    NFC(R.string.tile_nfc, false, 1),
    DATA_SAVER(R.string.tile_data_saver, false, 1)
}

data class TilePlacement(
    val id: TileId,
    val isLarge: Boolean,
    val page: Int,
    val order: Int,
    val visible: Boolean = true
)

object TileLayoutDefaults {
    const val MAX_ROWS_PER_PAGE = 4
    const val COLS_PER_ROW = 4

    fun defaultPlacements(): List<TilePlacement> = listOf(
        // Page 1 (4 rows)
        TilePlacement(TileId.WIFI, true, 0, 0, true),
        TilePlacement(TileId.BLUETOOTH, true, 0, 1, true),
        TilePlacement(TileId.FLASHLIGHT, false, 0, 2, true),
        TilePlacement(TileId.AUTO_BRIGHTNESS, false, 0, 3, true),
        TilePlacement(TileId.DND, true, 0, 4, true),
        TilePlacement(TileId.AIRPLANE, false, 0, 5, true),
        TilePlacement(TileId.AUTO_ROTATE, false, 0, 6, true),
        TilePlacement(TileId.RINGER, true, 0, 7, true),
        TilePlacement(TileId.LOCATION, false, 0, 8, true),
        TilePlacement(TileId.HOTSPOT, false, 0, 9, true),
        TilePlacement(TileId.BATTERY_SAVER, false, 0, 10, true),
        TilePlacement(TileId.SCREENSHOT, false, 0, 11, true),
        // Page 2
        TilePlacement(TileId.CAFFEINE, true, 1, 0, true),
        TilePlacement(TileId.PRIVATE_DNS, true, 1, 1, true),
        TilePlacement(TileId.COLOR_INVERSION, false, 1, 2, true),
        TilePlacement(TileId.CALCULATOR, false, 1, 3, true),
        TilePlacement(TileId.DARK_MODE, false, 1, 4, true),
        TilePlacement(TileId.NFC, false, 1, 5, true),
        TilePlacement(TileId.DATA_SAVER, false, 1, 6, true)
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
)

data class SystemStatus(
    val wifiEnabled: Boolean = true,
    val wifiConnected: Boolean = false,
    val mobileDataEnabled: Boolean = false,
    val carrierName: String = "",
    val signalLevel: Int = 4,
    val networkType: String = "",
    val alarmSet: Boolean = false,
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
    val autoBrightnessEnabled: Boolean = false,
    val darkModeEnabled: Boolean = false,
    val nfcEnabled: Boolean = false,
    val nfcAvailable: Boolean = false,
    val dataSaverEnabled: Boolean = false,
    val brightness: Float = 0.65f,
    val battery: BatteryState = BatteryState()
)

enum class RingerState(@StringRes val labelRes: Int, @StringRes val subtitleRes: Int) {
    NORMAL(R.string.tile_ringer_normal, R.string.tile_ringer_normal_sub),
    VIBRATE(R.string.tile_ringer_vibrate, R.string.tile_ringer_vibrate_sub),
    SILENT(R.string.tile_ringer_silent, R.string.tile_ringer_silent_sub)
}

data class NotificationActionItem(
    val index: Int,
    val title: String,
    val actionIntent: PendingIntent?,
    val remoteInputs: List<RemoteInput> = emptyList(),
    val isReply: Boolean = false
)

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
    val isAutoCancel: Boolean = true,
    val actions: List<NotificationActionItem> = emptyList()
)

data class MediaPlaybackState(
    val isActive: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val appName: String = "",
    val packageName: String = "",
    val albumArt: Bitmap? = null,
    val accentColorArgb: Int? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val outputLabel: String = "",
    val lastUpdateElapsedMs: Long = 0L
)

data class PermissionStatus(
    val overlayGranted: Boolean = false,
    val writeSettingsGranted: Boolean = false,
    val notificationListenerGranted: Boolean = false,
    val dndPolicyGranted: Boolean = false,
    val accessibilityGranted: Boolean = false,
    val postNotificationsGranted: Boolean = false
) {
    /** All core permissions required for v4.0 Control Center operation. */
    val allRequiredGranted: Boolean
        get() = overlayGranted && writeSettingsGranted && notificationListenerGranted && accessibilityGranted

    val missingRequiredCount: Int
        get() = listOf(
            overlayGranted,
            writeSettingsGranted,
            notificationListenerGranted,
            accessibilityGranted
        ).count { !it }
}

enum class ExtractionResult {
    SUCCESS_WALLPAPER,
    SUCCESS_PICKER,
    BLOCKED_BY_OS,
    FAILED
}

data class AppPrefsSnapshot(
    val activePaletteId: String = "lavanda_pixel",
    val dynamicWallpaperEnabled: Boolean = true,
    val amoledDeepBlack: Boolean = false,
    val blockSystemShade: Boolean = true,
    val isFirstLaunch: Boolean = true,
    val hasCompletedNameOnboarding: Boolean = false,
    val userName: String = "",
    val holidayDecorationsEnabled: Boolean = true,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val triggerPosition: TriggerPosition = TriggerPosition.FULL,
    val triggerHeightDp: Int = 40,
    val tileHeightDp: Int = 64,
    val brightnessHeightDp: Int = 40,
    val panelOpacity: Float = 0.88f,
    val animationSpeed: AnimationSpeed = AnimationSpeed.STANDARD,
    val showTriggerGuide: Boolean = false,
    val serviceEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val lastWallpaperHex: Int? = null,
    val lastColorUpdateMillis: Long = 0L,
    val tileLayout: List<TilePlacement> = TileLayoutDefaults.defaultPlacements(),
    val pinnedThirdPartyTiles: List<String> = emptyList(),
    val prefsLoaded: Boolean = false
)
