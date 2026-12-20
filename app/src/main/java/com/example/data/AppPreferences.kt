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
        val triggerOrdinal = prefs.getInt(KEY_TRIGGER_POSITION, TriggerPosition.FULL.ordinal)
            .coerceIn(0, TriggerPosition.entries.lastIndex)
        val hasHex = prefs.contains(KEY_LAST_WALLPAPER_HEX)
        val layoutRaw = prefs.getString(KEY_TILE_LAYOUT, null)
        return AppPrefsSnapshot(
            activePaletteId = prefs.getString(KEY_PALETTE_ID, "lavanda_pixel") ?: "lavanda_pixel",
            dynamicWallpaperEnabled = prefs.getBoolean(KEY_DYNAMIC_WALLPAPER, true),
            pauseAtLowBatteryEnabled = prefs.getBoolean(KEY_PAUSE_LOW_BATTERY, true),
            gestureHeightDp = prefs.getInt(KEY_GESTURE_HEIGHT_DP, 36).coerceIn(28, 56),
            triggerPosition = TriggerPosition.entries[triggerOrdinal],
            serviceEnabled = prefs.getBoolean(KEY_SERVICE_ENABLED, false),
            themeMode = ThemeMode.entries[themeOrdinal],
            lastWallpaperHex = if (hasHex) prefs.getInt(KEY_LAST_WALLPAPER_HEX, 0x7E8CE0) else null,
            lastColorUpdateMillis = prefs.getLong(KEY_LAST_COLOR_UPDATE, 0L),
            tileLayout = TileLayoutDefaults.deserialize(layoutRaw)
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
        prefs.edit().putInt(KEY_GESTURE_HEIGHT_DP, heightDp.coerceIn(28, 56)).apply()
        _state.value = readSnapshot()
    }

    fun setTriggerPosition(position: TriggerPosition) {
        prefs.edit().putInt(KEY_TRIGGER_POSITION, position.ordinal).apply()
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

    fun setTileLayout(items: List<TilePlacement>) {
        val normalized = normalizeOrders(items)
        prefs.edit().putString(KEY_TILE_LAYOUT, TileLayoutDefaults.serialize(normalized)).apply()
        _state.value = readSnapshot()
    }

    fun resetTileLayout() {
        setTileLayout(TileLayoutDefaults.defaultPlacements())
    }

    private fun normalizeOrders(items: List<TilePlacement>): List<TilePlacement> {
        val page0 = items.filter { it.page == 0 && it.visible }.sortedBy { it.order }
            .mapIndexed { idx, p -> p.copy(order = idx) }
        val page1 = items.filter { it.page == 1 && it.visible }.sortedBy { it.order }
            .mapIndexed { idx, p -> p.copy(order = idx) }
        val hidden = items.filter { !it.visible }
        return page0 + page1 + hidden
    }

    companion object {
        private const val PREFS_NAME = "pixel_qs_control_prefs"
        private const val KEY_PALETTE_ID = "active_palette_id"
        private const val KEY_DYNAMIC_WALLPAPER = "dynamic_wallpaper_enabled"
        private const val KEY_PAUSE_LOW_BATTERY = "pause_low_battery_enabled"
        private const val KEY_GESTURE_HEIGHT_DP = "gesture_height_dp"
        private const val KEY_TRIGGER_POSITION = "trigger_position"
        private const val KEY_SERVICE_ENABLED = "service_enabled"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LAST_WALLPAPER_HEX = "last_wallpaper_hex"
        private const val KEY_LAST_COLOR_UPDATE = "last_color_update_ms"
        private const val KEY_TILE_LAYOUT = "tile_layout_v2"

        @Volatile
        private var instance: AppPreferences? = null

        fun getInstance(context: Context): AppPreferences =
            instance ?: synchronized(this) {
                instance ?: AppPreferences(context).also { instance = it }
            }
    }
}
