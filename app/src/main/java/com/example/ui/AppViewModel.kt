package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppPreferences
import com.example.data.AppPrefsSnapshot
import com.example.data.BatteryMonitor
import com.example.data.BatteryState
import com.example.data.ExtractionResult
import com.example.data.NotificationItem
import com.example.data.PermissionStatus
import com.example.data.SystemStatus
import com.example.data.ThemeMode
import com.example.data.TilePlacement
import com.example.data.TriggerPosition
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
    val serviceRunning: StateFlow<Boolean> = ControlCenterService.isRunning

    private val _permissions = MutableStateFlow(PermissionHelper.checkAll(appContext))
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _wallpaperAccessible = MutableStateFlow(true)
    val wallpaperAccessible: StateFlow<Boolean> = _wallpaperAccessible.asStateFlow()

    init {
        refreshAll()
        if (prefs.state.value.dynamicWallpaperEnabled) {
            extractWallpaperColors(ignoreBatteryRule = false, showToast = false)
        }
    }

    fun refreshAll() {
        _permissions.value = PermissionHelper.checkAll(appContext)
        BatteryMonitor.readCurrentBattery(appContext)
        controller.refreshStatus()
        PixelNotificationListener.instance?.refreshNotifications()
    }

    fun setServiceEnabled(enabled: Boolean): Boolean {
        if (enabled && !PermissionHelper.checkAll(appContext).overlayGranted) {
            _statusBanner.value = "Conceda \"Sobrepor a outros apps\" para ativar o serviço."
            PermissionHelper.openOverlaySettings(appContext)
            return false
        }
        prefs.setServiceEnabled(enabled)
        if (enabled) {
            ControlCenterService.start(appContext)
            _statusBanner.value = "Serviço persistente ativado!"
        } else {
            ControlCenterService.stop(appContext)
            _statusBanner.value = "Serviço desativado."
        }
        return true
    }

    fun setDynamicWallpaperEnabled(enabled: Boolean) {
        prefs.setDynamicWallpaperEnabled(enabled)
        if (enabled) {
            extractWallpaperColors(ignoreBatteryRule = false, showToast = true)
        }
    }

    fun setPauseAtLowBatteryEnabled(enabled: Boolean) {
        prefs.setPauseAtLowBatteryEnabled(enabled)
    }

    fun setGestureHeightDp(heightDp: Int) {
        prefs.setGestureHeightDp(heightDp)
    }

    fun setTriggerPosition(position: TriggerPosition) {
        prefs.setTriggerPosition(position)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.setThemeMode(mode)
    }

    fun setSplashDuration(option: com.example.data.SplashDurationOption) {
        prefs.setSplashDuration(option)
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
        ignoreBatteryRule: Boolean = true,
        showToast: Boolean = true,
        onBlockedNeedsPicker: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            val result = WallpaperColorExtractor.extractFromSystemWallpaper(
                context = appContext,
                ignoreBatteryRule = ignoreBatteryRule
            )
            when (result) {
                ExtractionResult.SUCCESS_WALLPAPER -> {
                    _wallpaperAccessible.value = true
                    if (showToast) _statusBanner.value = "Paleta atualizada pelo papel de parede!"
                }
                ExtractionResult.PAUSED_LOW_BATTERY -> {
                    if (showToast) {
                        _statusBanner.value = "Pausado: bateria ≤ 20% sem carregar."
                    }
                }
                ExtractionResult.BLOCKED_BY_OS -> {
                    _wallpaperAccessible.value = false
                    if (showToast) {
                        _statusBanner.value = "O sistema restringiu a leitura direta. Escolha uma imagem para extrair."
                    }
                    onBlockedNeedsPicker?.invoke()
                }
                ExtractionResult.SUCCESS_PICKER -> {
                    if (showToast) _statusBanner.value = "Cores aplicadas da imagem!"
                }
                ExtractionResult.FAILED -> {
                    if (showToast) _statusBanner.value = "Não foi possível ler o papel de parede agora."
                }
            }
        }
    }

    fun extractFromSelectedImage(uri: Uri) {
        viewModelScope.launch {
            val result = WallpaperColorExtractor.extractFromUri(appContext, uri)
            if (result == ExtractionResult.SUCCESS_PICKER) {
                _statusBanner.value = "Paleta extraída da imagem selecionada!"
            } else {
                _statusBanner.value = "Erro ao processar imagem."
            }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }
}
