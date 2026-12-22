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
 * All disk reads/writes execute safely on Dispatchers.IO inside runCatching.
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
        // Synchronously hydrate tiny boolean/language fields once to prevent onboarding/locale flicker
        runCatching {
            val p = getPrefs()
            _state.value = readSnapshotFromDisk(p)
            p.registerOnSharedPreferenceChangeListener(listener)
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
        val langOrdinal = prefs.getInt(KEY_APP_LANGUAGE, AppLanguage.SYSTEM.ordinal)
            .coerceIn(0, AppLanguage.entries.lastIndex)
        val animSpeedOrdinal = prefs.getInt(KEY_ANIMATION_SPEED, AnimationSpeed.STANDARD.ordinal)
            .coerceIn(0, AnimationSpeed.entries.lastIndex)
        val hasHex = prefs.contains(KEY_LAST_WALLPAPER_HEX)
        val layoutRaw = prefs.getString(KEY_TILE_LAYOUT, null)
        return AppPrefsSnapshot(
            activePaletteId = prefs.getString(KEY_PALETTE_ID, "lavanda_pixel") ?: "lavanda_pixel",
            dynamicWallpaperEnabled = prefs.getBoolean(KEY_DYNAMIC_WALLPAPER, true),
            amoledDeepBlack = prefs.getBoolean(KEY_AMOLED_DEEP_BLACK, false),
            blockSystemShade = prefs.getBoolean(KEY_BLOCK_SYSTEM_SHADE, true),
            isFirstLaunch = prefs.getBoolean(KEY_IS_FIRST_LAUNCH, true),
            hasCompletedNameOnboarding = prefs.getBoolean(KEY_NAME_ONBOARDING_DONE, false),
            userName = prefs.getString(KEY_USER_NAME, "") ?: "",
            holidayDecorationsEnabled = prefs.getBoolean(KEY_HOLIDAY_DECORATIONS, true),
            appLanguage = AppLanguage.entries[langOrdinal],
            triggerPosition = TriggerPosition.entries[triggerOrdinal],
            triggerHeightDp = prefs.getInt(KEY_TRIGGER_HEIGHT_DP, 40).coerceIn(24, 64),
            tileHeightDp = prefs.getInt(KEY_TILE_HEIGHT_DP, DEFAULT_TILE_HEIGHT_DP).coerceIn(MIN_TILE_HEIGHT_DP, MAX_TILE_HEIGHT_DP),
            brightnessHeightDp = prefs.getInt(KEY_BRIGHTNESS_HEIGHT_DP, DEFAULT_BRIGHTNESS_HEIGHT_DP).coerceIn(MIN_BRIGHTNESS_HEIGHT_DP, MAX_BRIGHTNESS_HEIGHT_DP),
            panelOpacity = prefs.getFloat(KEY_PANEL_OPACITY, DEFAULT_PANEL_OPACITY).coerceIn(MIN_PANEL_OPACITY, MAX_PANEL_OPACITY),
            tileInactiveOpacity = prefs.getFloat(KEY_TILE_INACTIVE_OPACITY, DEFAULT_TILE_INACTIVE_OPACITY)
                .coerceIn(MIN_TILE_INACTIVE_OPACITY, MAX_TILE_INACTIVE_OPACITY),
            animationSpeed = AnimationSpeed.entries[animSpeedOrdinal],
            showTriggerGuide = prefs.getBoolean(KEY_SHOW_TRIGGER_GUIDE, false),
            serviceEnabled = prefs.getBoolean(KEY_SERVICE_ENABLED, false),
            themeMode = ThemeMode.entries[themeOrdinal],
            lastWallpaperHex = if (hasHex) prefs.getInt(KEY_LAST_WALLPAPER_HEX, 0x7E8CE0) else null,
            lastColorUpdateMillis = prefs.getLong(KEY_LAST_COLOR_UPDATE, 0L),
            tileLayout = TileLayoutDefaults.deserialize(layoutRaw),
            prefsLoaded = true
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

    fun setAmoledDeepBlack(enabled: Boolean) {
        updateAsync(
            transform = { it.copy(amoledDeepBlack = enabled) },
            persist = { putBoolean(KEY_AMOLED_DEEP_BLACK, enabled) }
        )
    }

    fun setBlockSystemShade(enabled: Boolean) {
        updateAsync(
            transform = { it.copy(blockSystemShade = enabled) },
            persist = { putBoolean(KEY_BLOCK_SYSTEM_SHADE, enabled) }
        )
    }

    fun completeFirstLaunchLanguage(language: AppLanguage) {
        updateAsync(
            transform = { it.copy(appLanguage = language, isFirstLaunch = false) },
            persist = {
                putInt(KEY_APP_LANGUAGE, language.ordinal)
                putBoolean(KEY_IS_FIRST_LAUNCH, false)
            }
        )
    }

    fun completeNameOnboarding(name: String) {
        val cleaned = name.trim().take(28)
        updateAsync(
            transform = { it.copy(userName = cleaned, hasCompletedNameOnboarding = true) },
            persist = {
                putString(KEY_USER_NAME, cleaned)
                putBoolean(KEY_NAME_ONBOARDING_DONE, true)
            }
        )
    }

    fun setUserName(name: String) {
        val cleaned = name.trim().take(28)
        updateAsync(
            transform = { it.copy(userName = cleaned) },
            persist = { putString(KEY_USER_NAME, cleaned) }
        )
    }

    fun setHolidayDecorationsEnabled(enabled: Boolean) {
        updateAsync(
            transform = { it.copy(holidayDecorationsEnabled = enabled) },
            persist = { putBoolean(KEY_HOLIDAY_DECORATIONS, enabled) }
        )
    }

    fun setAppLanguage(language: AppLanguage) {
        updateAsync(
            transform = { it.copy(appLanguage = language) },
            persist = { putInt(KEY_APP_LANGUAGE, language.ordinal) }
        )
    }

    fun setTriggerPosition(position: TriggerPosition) {
        updateAsync(
            transform = { it.copy(triggerPosition = position) },
            persist = { putInt(KEY_TRIGGER_POSITION, position.ordinal) }
        )
    }

    fun setTriggerHeightDp(heightDp: Int) {
        val clamped = heightDp.coerceIn(24, 64)
        updateAsync(
            transform = { it.copy(triggerHeightDp = clamped) },
            persist = { putInt(KEY_TRIGGER_HEIGHT_DP, clamped) }
        )
    }

    fun setTileHeightDp(heightDp: Int) {
        val clamped = heightDp.coerceIn(MIN_TILE_HEIGHT_DP, MAX_TILE_HEIGHT_DP)
        updateAsync(
            transform = { it.copy(tileHeightDp = clamped) },
            persist = { putInt(KEY_TILE_HEIGHT_DP, clamped) }
        )
    }

    fun setBrightnessHeightDp(heightDp: Int) {
        val clamped = heightDp.coerceIn(MIN_BRIGHTNESS_HEIGHT_DP, MAX_BRIGHTNESS_HEIGHT_DP)
        updateAsync(
            transform = { it.copy(brightnessHeightDp = clamped) },
            persist = { putInt(KEY_BRIGHTNESS_HEIGHT_DP, clamped) }
        )
    }

    fun setPanelOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(MIN_PANEL_OPACITY, MAX_PANEL_OPACITY)
        updateAsync(
            transform = { it.copy(panelOpacity = clamped) },
            persist = { putFloat(KEY_PANEL_OPACITY, clamped) }
        )
    }

    fun resetPanelOpacity() {
        setPanelOpacity(DEFAULT_PANEL_OPACITY)
    }

    fun setTileInactiveOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(MIN_TILE_INACTIVE_OPACITY, MAX_TILE_INACTIVE_OPACITY)
        updateAsync(
            transform = { it.copy(tileInactiveOpacity = clamped) },
            persist = { putFloat(KEY_TILE_INACTIVE_OPACITY, clamped) }
        )
    }

    fun resetTileInactiveOpacity() {
        setTileInactiveOpacity(DEFAULT_TILE_INACTIVE_OPACITY)
    }

    fun setAnimationSpeed(speed: AnimationSpeed) {
        updateAsync(
            transform = { it.copy(animationSpeed = speed) },
            persist = { putInt(KEY_ANIMATION_SPEED, speed.ordinal) }
        )
    }

    fun resetDimensions() {
        updateAsync(
            transform = {
                it.copy(
                    tileHeightDp = DEFAULT_TILE_HEIGHT_DP,
                    brightnessHeightDp = DEFAULT_BRIGHTNESS_HEIGHT_DP
                )
            },
            persist = {
                putInt(KEY_TILE_HEIGHT_DP, DEFAULT_TILE_HEIGHT_DP)
                putInt(KEY_BRIGHTNESS_HEIGHT_DP, DEFAULT_BRIGHTNESS_HEIGHT_DP)
            }
        )
    }

    fun resetAllSettings() {
        val defaultLayout = TileLayoutDefaults.defaultPlacements()
        val serializedLayout = TileLayoutDefaults.serialize(defaultLayout)
        updateAsync(
            transform = { current ->
                current.copy(
                    activePaletteId = "lavanda_pixel",
                    dynamicWallpaperEnabled = true,
                    amoledDeepBlack = false,
                    blockSystemShade = true,
                    triggerPosition = TriggerPosition.FULL,
                    triggerHeightDp = 40,
                    tileHeightDp = DEFAULT_TILE_HEIGHT_DP,
                    brightnessHeightDp = DEFAULT_BRIGHTNESS_HEIGHT_DP,
                    panelOpacity = DEFAULT_PANEL_OPACITY,
                    tileInactiveOpacity = DEFAULT_TILE_INACTIVE_OPACITY,
                    animationSpeed = AnimationSpeed.STANDARD,
                    showTriggerGuide = false,
                    holidayDecorationsEnabled = true,
                    themeMode = ThemeMode.SYSTEM,
                    tileLayout = defaultLayout,
                    prefsLoaded = true
                )
            },
            persist = {
                putString(KEY_PALETTE_ID, "lavanda_pixel")
                putBoolean(KEY_DYNAMIC_WALLPAPER, true)
                putBoolean(KEY_AMOLED_DEEP_BLACK, false)
                putBoolean(KEY_BLOCK_SYSTEM_SHADE, true)
                putInt(KEY_TRIGGER_POSITION, TriggerPosition.FULL.ordinal)
                putInt(KEY_TRIGGER_HEIGHT_DP, 40)
                putInt(KEY_TILE_HEIGHT_DP, DEFAULT_TILE_HEIGHT_DP)
                putInt(KEY_BRIGHTNESS_HEIGHT_DP, DEFAULT_BRIGHTNESS_HEIGHT_DP)
                putFloat(KEY_PANEL_OPACITY, DEFAULT_PANEL_OPACITY)
                putFloat(KEY_TILE_INACTIVE_OPACITY, DEFAULT_TILE_INACTIVE_OPACITY)
                putInt(KEY_ANIMATION_SPEED, AnimationSpeed.STANDARD.ordinal)
                putBoolean(KEY_SHOW_TRIGGER_GUIDE, false)
                putBoolean(KEY_HOLIDAY_DECORATIONS, true)
                putInt(KEY_THEME_MODE, ThemeMode.SYSTEM.ordinal)
                putString(KEY_TILE_LAYOUT, serializedLayout)
            }
        )
    }

    /**
     * Atomically applies a validated backup snapshot in memory and persists all fields
     * in a single batched SharedPreferences write on Dispatchers.IO.
     */
    fun applyBackup(restored: AppPrefsSnapshot) {
        val normalizedLayout = normalizeOrders(restored.tileLayout)
        val serializedLayout = TileLayoutDefaults.serialize(normalizedLayout)
        val safeTileH = restored.tileHeightDp.coerceIn(MIN_TILE_HEIGHT_DP, MAX_TILE_HEIGHT_DP)
        val safeBrightH = restored.brightnessHeightDp.coerceIn(MIN_BRIGHTNESS_HEIGHT_DP, MAX_BRIGHTNESS_HEIGHT_DP)
        val safeOpacity = restored.panelOpacity.coerceIn(MIN_PANEL_OPACITY, MAX_PANEL_OPACITY)
        val safeTileOpacity = restored.tileInactiveOpacity.coerceIn(MIN_TILE_INACTIVE_OPACITY, MAX_TILE_INACTIVE_OPACITY)
        val safeTriggerH = restored.triggerHeightDp.coerceIn(24, 64)

        updateAsync(
            transform = { current ->
                current.copy(
                    activePaletteId = restored.activePaletteId,
                    dynamicWallpaperEnabled = restored.dynamicWallpaperEnabled,
                    amoledDeepBlack = restored.amoledDeepBlack,
                    blockSystemShade = restored.blockSystemShade,
                    appLanguage = restored.appLanguage,
                    triggerPosition = restored.triggerPosition,
                    triggerHeightDp = safeTriggerH,
                    tileHeightDp = safeTileH,
                    brightnessHeightDp = safeBrightH,
                    panelOpacity = safeOpacity,
                    tileInactiveOpacity = safeTileOpacity,
                    animationSpeed = restored.animationSpeed,
                    showTriggerGuide = restored.showTriggerGuide,
                    holidayDecorationsEnabled = restored.holidayDecorationsEnabled,
                    userName = restored.userName.ifBlank { current.userName },
                    themeMode = restored.themeMode,
                    tileLayout = normalizedLayout,
                    prefsLoaded = true
                )
            },
            persist = {
                putString(KEY_PALETTE_ID, restored.activePaletteId)
                putBoolean(KEY_DYNAMIC_WALLPAPER, restored.dynamicWallpaperEnabled)
                putBoolean(KEY_AMOLED_DEEP_BLACK, restored.amoledDeepBlack)
                putBoolean(KEY_BLOCK_SYSTEM_SHADE, restored.blockSystemShade)
                putInt(KEY_APP_LANGUAGE, restored.appLanguage.ordinal)
                putInt(KEY_TRIGGER_POSITION, restored.triggerPosition.ordinal)
                putInt(KEY_TRIGGER_HEIGHT_DP, safeTriggerH)
                putInt(KEY_TILE_HEIGHT_DP, safeTileH)
                putInt(KEY_BRIGHTNESS_HEIGHT_DP, safeBrightH)
                putFloat(KEY_PANEL_OPACITY, safeOpacity)
                putFloat(KEY_TILE_INACTIVE_OPACITY, safeTileOpacity)
                putInt(KEY_ANIMATION_SPEED, restored.animationSpeed.ordinal)
                putBoolean(KEY_SHOW_TRIGGER_GUIDE, restored.showTriggerGuide)
                putBoolean(KEY_HOLIDAY_DECORATIONS, restored.holidayDecorationsEnabled)
                if (restored.userName.isNotBlank()) putString(KEY_USER_NAME, restored.userName.trim().take(28))
                putInt(KEY_THEME_MODE, restored.themeMode.ordinal)
                putString(KEY_TILE_LAYOUT, serializedLayout)
            }
        )
    }

    fun setShowTriggerGuide(enabled: Boolean) {
        updateAsync(
            transform = { it.copy(showTriggerGuide = enabled) },
            persist = { putBoolean(KEY_SHOW_TRIGGER_GUIDE, enabled) }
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
        private const val KEY_AMOLED_DEEP_BLACK = "amoled_deep_black_manual"
        private const val KEY_BLOCK_SYSTEM_SHADE = "block_system_shade"
        private const val KEY_IS_FIRST_LAUNCH = "is_first_launch_v3"
        private const val KEY_NAME_ONBOARDING_DONE = "name_onboarding_done_v4"
        private const val KEY_USER_NAME = "user_name_v4"
        private const val KEY_HOLIDAY_DECORATIONS = "holiday_decorations_v4"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_TRIGGER_POSITION = "trigger_position"
        private const val KEY_TRIGGER_HEIGHT_DP = "trigger_height_dp_v3"
        private const val KEY_TILE_HEIGHT_DP = "tile_height_dp_v31"
        private const val KEY_BRIGHTNESS_HEIGHT_DP = "brightness_height_dp_v4"
        private const val KEY_PANEL_OPACITY = "panel_opacity_v325"
        private const val KEY_TILE_INACTIVE_OPACITY = "tile_inactive_opacity_v4"
        private const val KEY_ANIMATION_SPEED = "animation_speed_v325"
        private const val KEY_SHOW_TRIGGER_GUIDE = "show_trigger_guide"
        private const val KEY_SERVICE_ENABLED = "service_enabled"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LAST_WALLPAPER_HEX = "last_wallpaper_hex"
        private const val KEY_LAST_COLOR_UPDATE = "last_color_update_ms"
        private const val KEY_TILE_LAYOUT = "tile_layout_v3_4x4"

        const val DEFAULT_TILE_HEIGHT_DP = 64
        const val MIN_TILE_HEIGHT_DP = 48
        const val MAX_TILE_HEIGHT_DP = 84

        const val DEFAULT_BRIGHTNESS_HEIGHT_DP = 40
        const val MIN_BRIGHTNESS_HEIGHT_DP = 28
        const val MAX_BRIGHTNESS_HEIGHT_DP = 60

        const val DEFAULT_PANEL_OPACITY = 0.88f
        const val MIN_PANEL_OPACITY = 0.60f
        const val MAX_PANEL_OPACITY = 1.0f

        const val DEFAULT_TILE_INACTIVE_OPACITY = 0.70f
        const val MIN_TILE_INACTIVE_OPACITY = 0.20f
        const val MAX_TILE_INACTIVE_OPACITY = 1.0f

        @Volatile
        private var instance: AppPreferences? = null

        fun getInstance(context: Context): AppPreferences =
            instance ?: synchronized(this) {
                instance ?: AppPreferences(context).also { instance = it }
            }
    }
}
