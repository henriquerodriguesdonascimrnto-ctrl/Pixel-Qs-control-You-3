package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import com.example.data.AppPreferences

/**
 * AccessibilityService providing:
 * 1. Immediate native SystemUI notification shade blocking when blockSystemShade is active
 * 2. Clean screenshot capture (GLOBAL_ACTION_TAKE_SCREENSHOT)
 * 3. System power dialog action (GLOBAL_ACTION_POWER_DIALOG)
 */
class PixelAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val prefs = AppPreferences.getInstance(this).state.value
        if (!prefs.blockSystemShade) return

        val shouldGuard = ControlCenterService.isPanelOpen ||
            ControlCenterService.isWithinTriggerGuardWindow()
        if (!shouldGuard) return

        val pkg = event.packageName?.toString()
        val type = event.eventType
        val isSystemUiWindow = pkg == SYSTEM_UI_PACKAGE &&
            (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
                type == AccessibilityEvent.TYPE_WINDOWS_CHANGED)

        if (isSystemUiWindow) {
            val className = event.className?.toString().orEmpty().lowercase()
            val looksLikeShade = className.isEmpty() ||
                className.contains("shade") ||
                className.contains("statusbar") ||
                className.contains("notification") ||
                className.contains("panel") ||
                className.contains("quicksettings")
            if (looksLikeShade) {
                dismissShade()
            }
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun dismissShade(): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
        } else {
            @Suppress("DEPRECATION")
            sendBroadcast(Intent(Intent.ACTION_CLOSE_SYSTEM_DIALOGS))
            true
        }
    }.getOrDefault(false)

    fun performScreenshot(): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
        } else {
            false
        }
    }.getOrDefault(false)

    fun performPowerDialog(): Boolean = runCatching {
        performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)
    }.getOrDefault(false)

    companion object {
        private const val SYSTEM_UI_PACKAGE = "com.android.systemui"

        @Volatile
        var instance: PixelAccessibilityService? = null
            private set
    }
}
