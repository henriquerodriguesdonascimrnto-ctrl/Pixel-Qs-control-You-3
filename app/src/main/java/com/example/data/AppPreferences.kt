package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * SharedPreferences-backed reactive store shared between MainActivity, Settings,
 * ControlCenterService, and WallpaperChangeReceiver.
 */
class AppPreferences private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(readSnapshot())
    val state: StateFlow<AppPrefsSnapshot> = _state.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _state.value = readSnapshot()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    private fun readSnapshot(): AppPrefsSnapshot {
        val themeOrdinal = prefs.getInt(KEY_THEME_MODE, ThemeMode.SYSTEM.ordinal)
            .coerceIn(0, ThemeMode.entries.lastIndex)
        val hasHex = prefs.contains(KEY_LAST_WALLPAPER_HEX)
        return AppPrefsSnapshot(
            activePaletteId = prefs.getString(KEY_PALETTE_ID, "lavanda_pixel") ?: "lavanda_pixel",
            dynamicWallpaperEnabled = prefs.getBoolean(KEY_DYNAMIC_WALLPAPER, true),
            pauseAtLowBatteryEnabled = prefs.getBoolean(KEY_PAUSE_LOW_BATTERY, true),
            gestureHeightDp = prefs.getInt(KEY_GESTURE_HEIGHT_DP, 36).coerceIn(24, 60),
            serviceEnabled = prefs.getBoolean(KEY_SERVICE_ENABLED, false),
            themeMode = ThemeMode.entries[themeOrdinal],
            lastWallpaperHex = if (hasHex) prefs.getInt(KEY_LAST_WALLPAPER_HEX, 0x7E8CE0) else null,
            lastColorUpdateMillis = prefs.getLong(KEY_LAST_COLOR_UPDATE, 0L)
        )
    }

    fun setActivePaletteId(id: String, extractedHex: Int? = null) {
        prefs.edit().apply {
            putString(KEY_PALETTE_ID, id)
            putLong(KEY_LAST_COLOR_UPDATE, System.currentTimeMillis())
            if (extractedHex != null) {
                putInt(KEY_LAST_WALLPAPER_HEX, extractedHex)
            }
            apply()
        }
        _state.value = readSnapshot()
    }

    fun setDynamicWallpaperEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC_WALLPAPER, enabled).apply()
        _state.value = readSnapshot()
    }

    fun setPauseAtLowBatteryEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PAUSE_LOW_BATTERY, enabled).apply()
        _state.value = readSnapshot()
    }

    fun setGestureHeightDp(heightDp: Int) {
        prefs.edit().putInt(KEY_GESTURE_HEIGHT_DP, heightDp.coerceIn(24, 60)).apply()
        _state.value = readSnapshot()
    }

    fun setServiceEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SERVICE_ENABLED, enabled).apply()
        _state.value = readSnapshot()
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putInt(KEY_THEME_MODE, mode.ordinal).apply()
        _state.value = readSnapshot()
    }

    companion object {
        private const val PREFS_NAME = "pixel_qs_control_prefs"
        private const val KEY_PALETTE_ID = "active_palette_id"
        private const val KEY_DYNAMIC_WALLPAPER = "dynamic_wallpaper_enabled"
        private const val KEY_PAUSE_LOW_BATTERY = "pause_low_battery_enabled"
        private const val KEY_GESTURE_HEIGHT_DP = "gesture_height_dp"
        private const val KEY_SERVICE_ENABLED = "service_enabled"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LAST_WALLPAPER_HEX = "last_wallpaper_hex"
        private const val KEY_LAST_COLOR_UPDATE = "last_color_update_ms"

        @Volatile
        private var instance: AppPreferences? = null

        fun getInstance(context: Context): AppPreferences =
            instance ?: synchronized(this) {
                instance ?: AppPreferences(context).also { instance = it }
            }
    }
}
