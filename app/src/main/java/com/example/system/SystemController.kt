package com.example.system

import android.app.AlarmManager
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.telephony.TelephonyManager
import com.example.R
import com.example.data.BatteryMonitor
import com.example.data.RingerState
import com.example.data.SystemStatus
import com.example.service.PixelAccessibilityService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

/**
 * Real Android system hardware & settings controller for all 2-page Pixel QS tiles.
 */
class SystemController private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val notificationManager =
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager =
        appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val locationManager =
        appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private val telephonyManager =
        appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
    private val alarmManager =
        appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    private val _status = MutableStateFlow(SystemStatus())
    val status: StateFlow<SystemStatus> = _status.asStateFlow()

    private var torchCameraId: String? = findTorchCameraId()
    private var caffeineWakeLock: PowerManager.WakeLock? = null

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                _status.update { it.copy(flashlightEnabled = enabled) }
            }
        }
    }

    init {
        try {
            cameraManager.registerTorchCallback(torchCallback, null)
        } catch (_: Exception) {
        }
        refreshStatus()
    }

    private fun findTorchCameraId(): String? = try {
        cameraManager.cameraIdList.firstOrNull { id ->
            val chars = cameraManager.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        }
    } catch (_: Exception) {
        null
    }

    fun refreshStatus() {
        val battery = BatteryMonitor.readCurrentBattery(appContext)
        val wifiOn = isWifiEnabled()
        val mobileOn = isCellularConnected()
        val btOn = isBluetoothEnabled()
        val dndOn = isDndActive()
        val airplaneOn = Settings.Global.getInt(
            appContext.contentResolver,
            Settings.Global.AIRPLANE_MODE_ON,
            0
        ) == 1
        val autoRotate = try {
            Settings.System.getInt(
                appContext.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                1
            ) == 1
        } catch (_: Exception) {
            true
        }
        val brightness = readBrightnessNormalized()
        val ringer = when (audioManager.ringerMode) {
            AudioManager.RINGER_MODE_VIBRATE -> RingerState.VIBRATE
            AudioManager.RINGER_MODE_SILENT -> RingerState.SILENT
            else -> RingerState.NORMAL
        }
        val locationOn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            locationManager?.isLocationEnabled ?: false
        } else {
            @Suppress("DEPRECATION")
            Settings.Secure.getInt(
                appContext.contentResolver,
                Settings.Secure.LOCATION_MODE,
                Settings.Secure.LOCATION_MODE_OFF
            ) != Settings.Secure.LOCATION_MODE_OFF
        }
        val inversion = try {
            Settings.Secure.getInt(
                appContext.contentResolver,
                "accessibility_display_inversion_enabled",
                0
            ) == 1
        } catch (_: Exception) {
            false
        }
        val autoBrightnessOn = try {
            Settings.System.getInt(
                appContext.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        } catch (_: Exception) {
            false
        }
        val darkModeOn = (appContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val nfcAdapter = runCatching { NfcAdapter.getDefaultAdapter(appContext) }.getOrNull()
        val nfcAvail = nfcAdapter != null
        val nfcOn = runCatching { nfcAdapter?.isEnabled == true }.getOrDefault(false)
        val dataSaverOn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                connectivityManager.restrictBackgroundStatus == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED
            }.getOrDefault(false)
        } else {
            false
        }
        val carrier = try {
            telephonyManager?.networkOperatorName.orEmpty().trim()
        } catch (_: Exception) {
            ""
        }
        val wifiConnectedNow = isWifiConnected()
        val realSignal = if (airplaneOn) 0 else readCellularSignalLevel(mobileOn)
        val networkLabel = if (airplaneOn || !mobileOn) "" else readNetworkTypeLabel()
        val alarmActive = runCatching { alarmManager?.nextAlarmClock != null }.getOrDefault(false)

        _status.update { current ->
            current.copy(
                wifiEnabled = wifiOn,
                wifiConnected = wifiConnectedNow,
                mobileDataEnabled = mobileOn,
                carrierName = carrier,
                signalLevel = realSignal,
                networkType = networkLabel,
                alarmSet = alarmActive,
                bluetoothEnabled = btOn,
                dndEnabled = dndOn,
                airplaneModeEnabled = airplaneOn,
                autoRotateEnabled = autoRotate,
                ringerMode = ringer,
                locationEnabled = locationOn,
                batterySaverEnabled = powerManager.isPowerSaveMode,
                caffeineEnabled = caffeineWakeLock?.isHeld == true,
                colorInversionEnabled = inversion,
                autoBrightnessEnabled = autoBrightnessOn,
                darkModeEnabled = darkModeOn,
                nfcEnabled = nfcOn,
                nfcAvailable = nfcAvail,
                dataSaverEnabled = dataSaverOn,
                brightness = brightness,
                battery = battery
            )
        }
    }

    private fun isWifiConnected(): Boolean = try {
        val nw = connectivityManager.activeNetwork
        val caps = nw?.let { connectivityManager.getNetworkCapabilities(it) }
        caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    } catch (_: Exception) {
        false
    }

    private fun readCellularSignalLevel(mobileConnected: Boolean): Int {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val lvl = telephonyManager?.signalStrength?.level
                if (lvl != null && lvl in 0..4) return lvl
            }
            if (mobileConnected) 4 else 2
        } catch (_: Exception) {
            if (mobileConnected) 4 else 2
        }
    }

    @Suppress("DEPRECATION")
    private fun readNetworkTypeLabel(): String = try {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            telephonyManager?.dataNetworkType ?: TelephonyManager.NETWORK_TYPE_UNKNOWN
        } else {
            telephonyManager?.networkType ?: TelephonyManager.NETWORK_TYPE_UNKNOWN
        }
        when (type) {
            TelephonyManager.NETWORK_TYPE_NR -> "5G"
            TelephonyManager.NETWORK_TYPE_LTE -> "4G"
            TelephonyManager.NETWORK_TYPE_HSPAP,
            TelephonyManager.NETWORK_TYPE_HSPA,
            TelephonyManager.NETWORK_TYPE_HSDPA,
            TelephonyManager.NETWORK_TYPE_HSUPA,
            TelephonyManager.NETWORK_TYPE_UMTS,
            TelephonyManager.NETWORK_TYPE_EVDO_0,
            TelephonyManager.NETWORK_TYPE_EVDO_A,
            TelephonyManager.NETWORK_TYPE_EVDO_B -> "3G"
            TelephonyManager.NETWORK_TYPE_EDGE,
            TelephonyManager.NETWORK_TYPE_GPRS,
            TelephonyManager.NETWORK_TYPE_CDMA,
            TelephonyManager.NETWORK_TYPE_1xRTT -> "E"
            else -> ""
        }
    } catch (_: SecurityException) {
        ""
    } catch (_: Exception) {
        ""
    }

    private fun isWifiEnabled(): Boolean = try {
        val nw = connectivityManager.activeNetwork
        val caps = nw?.let { connectivityManager.getNetworkCapabilities(it) }
        if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
            true
        } else {
            wifiManager?.isWifiEnabled == true
        }
    } catch (_: Exception) {
        false
    }

    private fun isCellularConnected(): Boolean = try {
        val nw = connectivityManager.activeNetwork
        val caps = nw?.let { connectivityManager.getNetworkCapabilities(it) }
        caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
    } catch (_: Exception) {
        false
    }

    private fun isBluetoothEnabled(): Boolean = try {
        val bm = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        bm?.adapter?.isEnabled == true
    } catch (_: SecurityException) {
        false
    } catch (_: Exception) {
        false
    }

    private fun isDndActive(): Boolean = try {
        val filter = notificationManager.currentInterruptionFilter
        filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
    } catch (_: Exception) {
        false
    }

    private fun readBrightnessNormalized(): Float = try {
        val raw = Settings.System.getInt(
            appContext.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS,
            150
        )
        (raw / 255f).coerceIn(0.02f, 1f)
    } catch (_: Exception) {
        0.65f
    }

    fun setBrightness(normalized: Float): Boolean {
        val clamped = normalized.coerceIn(0.02f, 1f)
        _status.update { it.copy(brightness = clamped) }
        if (!Settings.System.canWrite(appContext)) return false
        return try {
            Settings.System.putInt(
                appContext.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                appContext.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                (clamped * 255f).roundToInt().coerceIn(5, 255)
            )
            true
        } catch (_: Exception) {
            false
        }
    }

    fun toggleFlashlight(): Int? {
        hapticTick()
        val id = torchCameraId ?: run {
            torchCameraId = findTorchCameraId()
            torchCameraId
        } ?: return R.string.msg_torch_unavailable

        return try {
            val next = !_status.value.flashlightEnabled
            cameraManager.setTorchMode(id, next)
            _status.update { it.copy(flashlightEnabled = next) }
            null
        } catch (_: Exception) {
            R.string.msg_torch_error
        }
    }

    fun toggleAutoRotate(): Boolean {
        hapticTick()
        if (!Settings.System.canWrite(appContext)) {
            PermissionHelper.openWriteSettings(appContext)
            return false
        }
        return try {
            val next = !_status.value.autoRotateEnabled
            Settings.System.putInt(
                appContext.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                if (next) 1 else 0
            )
            _status.update { it.copy(autoRotateEnabled = next) }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun toggleDnd(): Boolean {
        hapticTick()
        if (!notificationManager.isNotificationPolicyAccessGranted) {
            PermissionHelper.openDndPolicySettings(appContext)
            return false
        }
        return try {
            val next = !_status.value.dndEnabled
            notificationManager.setInterruptionFilter(
                if (next) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                else NotificationManager.INTERRUPTION_FILTER_ALL
            )
            _status.update { it.copy(dndEnabled = next) }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun cycleRingerMode(onRedirected: () -> Unit = {}): RingerState {
        hapticTick()
        val current = _status.value.ringerMode
        val next = when (current) {
            RingerState.NORMAL -> RingerState.VIBRATE
            RingerState.VIBRATE -> {
                if (notificationManager.isNotificationPolicyAccessGranted) RingerState.SILENT
                else RingerState.NORMAL
            }
            RingerState.SILENT -> RingerState.NORMAL
        }
        try {
            audioManager.ringerMode = when (next) {
                RingerState.NORMAL -> AudioManager.RINGER_MODE_NORMAL
                RingerState.VIBRATE -> AudioManager.RINGER_MODE_VIBRATE
                RingerState.SILENT -> AudioManager.RINGER_MODE_SILENT
            }
            _status.update { it.copy(ringerMode = next) }
        } catch (_: SecurityException) {
            PermissionHelper.openDndPolicySettings(appContext)
            onRedirected()
        } catch (_: Exception) {
        }
        return _status.value.ringerMode
    }

    @Suppress("DEPRECATION")
    fun toggleCaffeine(): Boolean {
        hapticTick()
        val currentlyActive = _status.value.caffeineEnabled
        if (currentlyActive) {
            try {
                if (caffeineWakeLock?.isHeld == true) caffeineWakeLock?.release()
            } catch (_: Exception) {
            }
            caffeineWakeLock = null
            _status.update { it.copy(caffeineEnabled = false) }
            return false
        } else {
            return try {
                val wl = powerManager.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ON_AFTER_RELEASE,
                    "pixelqs:caffeine"
                )
                wl.setReferenceCounted(false)
                wl.acquire(30 * 60 * 1000L) // Safety timeout: 30 min
                caffeineWakeLock = wl
                _status.update { it.copy(caffeineEnabled = true) }
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun openWifiPanel() {
        hapticTick()
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        } else {
            Intent(Settings.ACTION_WIFI_SETTINGS)
        }
        PermissionHelper.safeStart(appContext, intent)
    }

    fun toggleAutoBrightness(): Boolean {
        hapticTick()
        if (!Settings.System.canWrite(appContext)) {
            PermissionHelper.openWriteSettings(appContext)
            return false
        }
        return try {
            val next = !_status.value.autoBrightnessEnabled
            Settings.System.putInt(
                appContext.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                if (next) Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                else Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            _status.update { it.copy(autoBrightnessEnabled = next) }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openNfcSettings(): Boolean {
        hapticTick()
        val adapter = runCatching { NfcAdapter.getDefaultAdapter(appContext) }.getOrNull()
        if (adapter == null) return false
        return if (!PermissionHelper.safeStart(appContext, Intent(Settings.ACTION_NFC_SETTINGS))) {
            PermissionHelper.safeStart(appContext, Intent(Settings.ACTION_WIRELESS_SETTINGS))
        } else true
    }

    fun openDarkModeSettings() {
        hapticTick()
        if (!PermissionHelper.safeStart(appContext, Intent(Settings.ACTION_DISPLAY_SETTINGS))) {
            PermissionHelper.safeStart(appContext, Intent(Settings.ACTION_SETTINGS))
        }
    }

    fun openDataSaverSettings() {
        hapticTick()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            if (PermissionHelper.safeStart(appContext, Intent("android.settings.DATA_SAVER_SETTINGS"))) {
                return
            }
            val saverIntent = Intent(
                Settings.ACTION_IGNORE_BACKGROUND_DATA_RESTRICTIONS_SETTINGS,
                Uri.parse("package:${appContext.packageName}")
            )
            if (PermissionHelper.safeStart(appContext, saverIntent)) {
                return
            }
        }
        if (!PermissionHelper.safeStart(appContext, Intent(Settings.ACTION_DATA_USAGE_SETTINGS))) {
            PermissionHelper.safeStart(appContext, Intent(Settings.ACTION_WIRELESS_SETTINGS))
        }
    }

    @Suppress("DEPRECATION")
    fun toggleBluetooth(
        onNeedsPermission: () -> Unit,
        onFallbackSettings: () -> Unit
    ): Boolean? {
        hapticTick()
        if (!PermissionHelper.hasBluetoothConnectPermission(appContext)) {
            onNeedsPermission()
            return null
        }
        val bm = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = bm?.adapter ?: run {
            onFallbackSettings()
            openBluetoothSettings()
            return null
        }
        return try {
            val currentlyEnabled = adapter.isEnabled
            val nextEnabled = !currentlyEnabled
            val accepted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Android 13+ blocks third-party programmatic Bluetooth toggles.
                // Attempt once safely, then fall back to system Bluetooth settings.
                if (nextEnabled) adapter.enable() else adapter.disable()
            } else {
                if (nextEnabled) adapter.enable() else adapter.disable()
            }
            if (accepted) {
                _status.update { it.copy(bluetoothEnabled = nextEnabled) }
                nextEnabled
            } else {
                onFallbackSettings()
                openBluetoothSettings()
                null
            }
        } catch (_: SecurityException) {
            onFallbackSettings()
            openBluetoothSettings()
            null
        } catch (_: Exception) {
            onFallbackSettings()
            openBluetoothSettings()
            null
        }
    }

    fun openBluetoothSettings() {
        hapticTick()
        PermissionHelper.safeStart(appContext, Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    }

    fun openAirplaneSettings() {
        hapticTick()
        PermissionHelper.safeStart(appContext, Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
    }

    fun openLocationSettings() {
        hapticTick()
        PermissionHelper.safeStart(appContext, Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
    }

    fun openHotspotSettings() {
        hapticTick()
        val tetherIntent = Intent().setClassName(
            "com.android.settings",
            "com.android.settings.TetherSettings"
        )
        if (!PermissionHelper.safeStart(appContext, tetherIntent)) {
            PermissionHelper.safeStart(appContext, Intent(Settings.ACTION_WIRELESS_SETTINGS))
        }
    }

    fun openBatterySaverSettings() {
        hapticTick()
        if (!PermissionHelper.safeStart(appContext, Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))) {
            PermissionHelper.safeStart(appContext, Intent(Intent.ACTION_POWER_USAGE_SUMMARY))
        }
    }

    fun openPrivateDnsSettings() {
        hapticTick()
        if (!PermissionHelper.safeStart(appContext, Intent(Settings.ACTION_WIRELESS_SETTINGS))) {
            PermissionHelper.safeStart(appContext, Intent(Settings.ACTION_SETTINGS))
        }
    }

    fun openColorInversionSettings() {
        hapticTick()
        PermissionHelper.safeStart(appContext, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    fun openCalculator(): Boolean {
        hapticTick()
        val calcIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_CALCULATOR)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return PermissionHelper.safeStart(appContext, calcIntent)
    }

    fun triggerScreenshotDelayed(
        onMissingAccessibility: () -> Unit,
        delayMs: Long = 400L
    ) {
        hapticTick()
        val service = PixelAccessibilityService.instance
        if (service == null) {
            onMissingAccessibility()
            PermissionHelper.openAccessibilitySettings(appContext)
            return
        }
        Handler(Looper.getMainLooper()).postDelayed({
            runCatching { service.performScreenshot() }
        }, delayMs)
    }

    fun canTriggerPowerDialog(): Boolean = PixelAccessibilityService.instance != null

    fun triggerPowerDialog(): Boolean {
        hapticTick()
        val service = PixelAccessibilityService.instance
        if (service != null) {
            return service.performPowerDialog()
        }
        return false
    }

    fun triggerPowerDialogDelayed(delayMs: Long = 150L) {
        hapticTick()
        val service = PixelAccessibilityService.instance ?: return
        Handler(Looper.getMainLooper()).postDelayed({
            runCatching { service.performPowerDialog() }
        }, delayMs)
    }

    fun hapticTick() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = appContext.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v.vibrate(VibrationEffect.createOneShot(14, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(14)
                }
            }
        } catch (_: Exception) {
        }
    }

    fun dismissNativeShade() {
        try {
            @Suppress("DEPRECATION")
            appContext.sendBroadcast(Intent(Intent.ACTION_CLOSE_SYSTEM_DIALOGS))
        } catch (_: Exception) {
        }
        PixelAccessibilityService.instance?.dismissShade()
    }

    companion object {
        @Volatile
        private var instance: SystemController? = null

        fun getInstance(context: Context): SystemController =
            instance ?: synchronized(this) {
                instance ?: SystemController(context).also { instance = it }
            }
    }
}
