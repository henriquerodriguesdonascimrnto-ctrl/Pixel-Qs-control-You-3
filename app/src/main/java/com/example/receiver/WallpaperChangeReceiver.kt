package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.AppPreferences
import com.example.data.BatteryMonitor
import com.example.data.WallpaperColorExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Listens for ACTION_WALLPAPER_CHANGED and refreshes the active pastel palette
 * while respecting the <=20% non-charging battery optimization rule.
 */
class WallpaperChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null) return
        if (intent?.action != Intent.ACTION_WALLPAPER_CHANGED) return

        val prefs = AppPreferences.getInstance(context)
        if (!prefs.state.value.dynamicWallpaperEnabled) return

        val battery = BatteryMonitor.readCurrentBattery(context)
        if (prefs.state.value.pauseAtLowBatteryEnabled && battery.isLowAndNotCharging) {
            return
        }

        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                WallpaperColorExtractor.extractFromSystemWallpaper(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
