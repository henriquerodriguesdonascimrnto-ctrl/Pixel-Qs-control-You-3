package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AnimationSpeed
import com.example.data.AppLanguage
import com.example.data.AppPreferences
import com.example.data.AppPrefsSnapshot
import com.example.data.BackupManager
import com.example.data.BatteryMonitor
import com.example.data.BatteryState
import com.example.data.ExtractionResult
import com.example.data.MediaPlaybackState
import com.example.data.NotificationItem
import com.example.data.PermissionStatus
import com.example.data.SystemStatus
import com.example.data.ThemeMode
import com.example.data.TilePlacement
import com.example.data.TriggerPosition
import com.example.data.WallpaperBlurHelper
import com.example.data.WallpaperColorExtractor
import com.example.service.ControlCenterService
import com.example.service.PixelNotificationListener
import com.example.system.PermissionHelper
import com.example.system.SystemController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefs = AppPreferences.getInstance(appContext)
    val controller: SystemController = SystemController.getInstance(appContext)

    val prefsState: StateFlow<AppPrefsSnapshot> = prefs.state
    val systemStatus: StateFlow<SystemStatus> = controller.status
    val batteryState: StateFlow<BatteryState> = BatteryMonitor.batteryState
    val notifications: StateFlow<List<NotificationItem>> = PixelNotificationListener.notifications
    val mediaState: StateFlow<MediaPlaybackState> = PixelNotificationListener.mediaState
    val serviceRunning: StateFlow<Boolean> = ControlCenterService.isRunning
    val usingAccessibilityOverlay: StateFlow<Boolean> = ControlCenterService.usingAccessibilityOverlay

    private val _permissions = MutableStateFlow(PermissionHelper.checkAll(appContext))
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    private val _statusBannerRes = MutableStateFlow<Int?>(null)
    val statusBannerRes: StateFlow<Int?> = _statusBannerRes.asStateFlow()

    private val _wallpaperAccessible = MutableStateFlow(true)
    val wallpaperAccessible: StateFlow<Boolean> = _wallpaperAccessible.asStateFlow()

    init {
        refreshAll()
        viewModelScope.launch {
            WallpaperBlurHelper.refreshFromSystemWallpaper(appContext, force = false)
        }
        if (prefs.state.value.dynamicWallpaperEnabled) {
            extractWallpaperColors(showToast = false)
        }
    }

    fun refreshAll() {
        _permissions.value = PermissionHelper.checkAll(appContext)
        BatteryMonitor.readCurrentBattery(appContext)
        controller.refreshStatus()
        PixelNotificationListener.instance?.refreshNotifications()
    }

    fun setServiceEnabled(enabled: Boolean): Boolean {
        val perms = PermissionHelper.checkAll(appContext)
        if (enabled && !perms.overlayGranted && !perms.accessibilityGranted) {
            _statusBannerRes.value = R.string.msg_grant_overlay
            PermissionHelper.openOverlaySettings(appContext)
            return false
        }
        prefs.setServiceEnabled(enabled)
        if (enabled) {
            ControlCenterService.start(appContext)
            _statusBannerRes.value = R.string.msg_service_started
        } else {
            ControlCenterService.stop(appContext)
            _statusBannerRes.value = R.string.msg_service_stopped
        }
        return true
    }

    fun setDynamicWallpaperEnabled(enabled: Boolean) {
        prefs.setDynamicWallpaperEnabled(enabled)
        if (enabled) {
            extractWallpaperColors(showToast = true)
        }
    }

    fun setAmoledDeepBlack(enabled: Boolean) {
        prefs.setAmoledDeepBlack(enabled)
    }

    fun setBlockSystemShade(enabled: Boolean) {
        prefs.setBlockSystemShade(enabled)
    }

    fun completeFirstLaunchLanguage(language: AppLanguage) {
        prefs.completeFirstLaunchLanguage(language)
    }

    fun completeNameOnboarding(name: String) {
        prefs.completeNameOnboarding(name)
    }

    fun setHolidayDecorationsEnabled(enabled: Boolean) {
        prefs.setHolidayDecorationsEnabled(enabled)
    }

    fun setAppLanguage(language: AppLanguage) {
        prefs.setAppLanguage(language)
    }

    fun setTriggerPosition(position: TriggerPosition) {
        prefs.setTriggerPosition(position)
        if (prefs.state.value.showTriggerGuide) {
            ControlCenterService.flashTriggerGuide()
        }
    }

    fun setTriggerHeightDp(heightDp: Int) {
        prefs.setTriggerHeightDp(heightDp)
        if (prefs.state.value.showTriggerGuide) {
            ControlCenterService.flashTriggerGuide()
        }
    }

    fun setShowTriggerGuide(enabled: Boolean) {
        prefs.setShowTriggerGuide(enabled)
        if (enabled) {
            ControlCenterService.flashTriggerGuide()
        }
    }

    fun setTileHeightDp(heightDp: Int) {
        prefs.setTileHeightDp(heightDp)
    }

    fun setBrightnessHeightDp(heightDp: Int) {
        prefs.setBrightnessHeightDp(heightDp)
    }

    fun setPanelOpacity(opacity: Float) {
        prefs.setPanelOpacity(opacity)
    }

    fun resetPanelOpacity() {
        prefs.resetPanelOpacity()
    }

    fun setTileInactiveOpacity(opacity: Float) {
        prefs.setTileInactiveOpacity(opacity)
    }

    fun resetTileInactiveOpacity() {
        prefs.resetTileInactiveOpacity()
    }

    fun setAnimationSpeed(speed: AnimationSpeed) {
        prefs.setAnimationSpeed(speed)
    }

    fun resetDimensions() {
        prefs.resetDimensions()
    }

    fun resetAllSettings() {
        prefs.resetAllSettings()
        _statusBannerRes.value = R.string.msg_settings_reset_ok
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val ok = BackupManager.exportToUri(appContext, uri, prefs.state.value)
            _statusBannerRes.value = if (ok) {
                R.string.msg_backup_export_ok
            } else {
                R.string.msg_backup_export_err
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            when (val outcome = BackupManager.importFromUri(appContext, uri, prefs.state.value)) {
                is BackupManager.ImportOutcome.Success -> {
                    prefs.applyBackup(outcome.snapshot)
                    _statusBannerRes.value = R.string.msg_backup_import_ok
                }
                BackupManager.ImportOutcome.InvalidFormat -> {
                    _statusBannerRes.value = R.string.msg_backup_import_invalid
                }
                BackupManager.ImportOutcome.ReadError -> {
                    _statusBannerRes.value = R.string.msg_backup_import_err
                }
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.setThemeMode(mode)
    }

    fun updateTileLayout(items: List<TilePlacement>) {
        prefs.setTileLayout(items)
    }

    fun resetTileLayout() {
        prefs.resetTileLayout()
    }

    fun selectPaletteManually(paletteId: String) {
        prefs.setActivePaletteId(paletteId)
        controller.hapticTick()
    }

    fun extractWallpaperColors(
        showToast: Boolean = true,
        onBlockedNeedsPicker: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            val result = WallpaperColorExtractor.extractFromSystemWallpaper(
                context = appContext
            )
            WallpaperBlurHelper.refreshFromSystemWallpaper(appContext, force = true)
            when (result) {
                ExtractionResult.SUCCESS_WALLPAPER -> {
                    _wallpaperAccessible.value = true
                    if (showToast) _statusBannerRes.value = R.string.msg_wp_updated
                }
                ExtractionResult.BLOCKED_BY_OS -> {
                    _wallpaperAccessible.value = false
                    if (showToast) {
                        _statusBannerRes.value = R.string.msg_wp_blocked
                    }
                    onBlockedNeedsPicker?.invoke()
                }
                ExtractionResult.SUCCESS_PICKER -> {
                    if (showToast) _statusBannerRes.value = R.string.msg_wp_picker_ok
                }
                ExtractionResult.FAILED -> {
                    if (showToast) _statusBannerRes.value = R.string.msg_wp_failed
                }
            }
        }
    }

    fun extractFromSelectedImage(uri: Uri) {
        viewModelScope.launch {
            val result = WallpaperColorExtractor.extractFromUri(appContext, uri)
            WallpaperBlurHelper.refreshFromUri(appContext, uri)
            _statusBannerRes.value = if (result == ExtractionResult.SUCCESS_PICKER) {
                R.string.msg_wp_picker_ok
            } else {
                R.string.msg_wp_picker_err
            }
        }
    }

    fun clearBanner() {
        _statusBannerRes.value = null
    }

    @Suppress("unused")
    fun postBanner(@StringRes resId: Int) {
        _statusBannerRes.value = resId
    }
}
