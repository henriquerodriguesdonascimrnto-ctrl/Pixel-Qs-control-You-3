package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * SharedPreferences-backed reactive store with in-memory StateFlow cache.
 * All disk reads and writes execute safely on Dispatchers.IO inside runCatching
 * so the UI thread and overlay Service never block or crash.
 */
class AppPreferences private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var prefsBacking: SharedPreferences? = null

    private val _state = MutableStateFlow(AppPrefsSnapshot())
    val state: StateFlow<AppPrefsSnapshot> = _state.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        ioScope.launch {
            runCatching {
                _state.value = readSnapshotFromDisk(getPrefs())
            }
        }
    }

    init {
        ioScope.launch {
            runCatching {
                val p = getPrefs()
                _state.value = readSnapshotFromDisk(p)
                p.registerOnSharedPreferenceChangeListener(listener)
            }
        }
    }

    private fun getPrefs(): SharedPreferences {
        return prefsBacking ?: synchronized(this) {
            prefsBacking ?: appContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .also { prefsBacking = it }
        }
    }

    private fun readSnapshotFromDisk(prefs: SharedPreferences): AppPrefsSnapshot {
        val themeOrdinal = prefs.getInt(KEY_THEME_MODE, ThemeMode.SYSTEM.ordinal)
            .coerceIn(0, ThemeMode.entries.lastIndex)
        val triggerOrdinal = prefs.getInt(KEY_TRIGGER_POSITION, TriggerPosition.FULL.ordinal)
            .coerceIn(0, TriggerPosition.entries.lastIndex)
        val splashOrdinal = prefs.getInt(KEY_SPLASH_DURATION, SplashDurationOption.MEDIUM.ordinal)
            .coerceIn(0, SplashDurationOption.entries.lastIndex)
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
            splashDuration = SplashDurationOption.entries[splashOrdinal],
            lastWallpaperHex = if (hasHex) prefs.getInt(KEY_LAST_WALLPAPER_HEX, 0x7E8CE0) else null,
            lastColorUpdateMillis = prefs.getLong(KEY_LAST_COLOR_UPDATE, 0L),
            tileLayout = TileLayoutDefaults.deserialize(layoutRaw)
        )
    }

    private fun updateAsync(
        transform: (AppPrefsSnapshot) -> AppPrefsSnapshot,
        persist: SharedPreferences.Editor.() -> Unit
    ) {
        runCatching {
            _state.value = transform(_state.value)
        }
        ioScope.launch {
            runCatching {
                getPrefs().edit().apply {
                    persist()
                    apply()
                }
            }
        }
    }

    fun setActivePaletteId(id: String, extractedHex: Int? = null) {
        val now = System.currentTimeMillis()
        updateAsync(
            transform = {
                it.copy(
                    activePaletteId = id,
                    lastWallpaperHex = extractedHex ?: it.lastWallpaperHex,
                    lastColorUpdateMillis = now
                )
            },
            persist = {
                putString(KEY_PALETTE_ID, id)
                putLong(KEY_LAST_COLOR_UPDATE, now)
                if (extractedHex != null) putInt(KEY_LAST_WALLPAPER_HEX, extractedHex)
            }
        )
    }

    fun setDynamicWallpaperEnabled(enabled: Boolean) {
        updateAsync(
            transform = { it.copy(dynamicWallpaperEnabled = enabled) },
            persist = { putBoolean(KEY_DYNAMIC_WALLPAPER, enabled) }
        )
    }

    fun setPauseAtLowBatteryEnabled(enabled: Boolean) {
        updateAsync(
            transform = { it.copy(pauseAtLowBatteryEnabled = enabled) },
            persist = { putBoolean(KEY_PAUSE_LOW_BATTERY, enabled) }
        )
    }

    fun setGestureHeightDp(heightDp: Int) {
        val clamped = heightDp.coerceIn(28, 56)
        updateAsync(
            transform = { it.copy(gestureHeightDp = clamped) },
            persist = { putInt(KEY_GESTURE_HEIGHT_DP, clamped) }
        )
    }

    fun setTriggerPosition(position: TriggerPosition) {
        updateAsync(
            transform = { it.copy(triggerPosition = position) },
            persist = { putInt(KEY_TRIGGER_POSITION, position.ordinal) }
        )
    }

    fun setSplashDuration(option: SplashDurationOption) {
        updateAsync(
            transform = { it.copy(splashDuration = option) },
            persist = { putInt(KEY_SPLASH_DURATION, option.ordinal) }
        )
    }

    fun setServiceEnabled(enabled: Boolean) {
        updateAsync(
            transform = { it.copy(serviceEnabled = enabled) },
            persist = { putBoolean(KEY_SERVICE_ENABLED, enabled) }
        )
    }

    fun setThemeMode(mode: ThemeMode) {
        updateAsync(
            transform = { it.copy(themeMode = mode) },
            persist = { putInt(KEY_THEME_MODE, mode.ordinal) }
        )
    }

    fun setTileLayout(items: List<TilePlacement>) {
        runCatching {
            val normalized = normalizeOrders(items)
            val serialized = TileLayoutDefaults.serialize(normalized)
            updateAsync(
                transform = { it.copy(tileLayout = normalized) },
                persist = { putString(KEY_TILE_LAYOUT, serialized) }
            )
        }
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
        private const val KEY_SPLASH_DURATION = "splash_duration_option"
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
