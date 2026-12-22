package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.AppPreferences
import com.example.data.WallpaperBlurHelper
import com.example.data.WallpaperColorExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Listens for ACTION_WALLPAPER_CHANGED and refreshes the active pastel palette at any battery level.
 */
class WallpaperChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null) return
        if (intent?.action != Intent.ACTION_WALLPAPER_CHANGED) return

        val prefs = AppPreferences.getInstance(context)
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                WallpaperBlurHelper.refreshFromSystemWallpaper(context, force = true)
                if (prefs.state.value.dynamicWallpaperEnabled) {
                    WallpaperColorExtractor.extractFromSystemWallpaper(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
