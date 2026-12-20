package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import com.example.data.AppPreferences

/**
 * AccessibilityService providing:
 * 1. WindowManager host for TYPE_ACCESSIBILITY_OVERLAY above the SystemUI status bar (Android 8–16)
 * 2. Instant interception of native SystemUI notification/QS shade: dismisses native shade AND
 *    immediately forces our Control Center (Stage 1) open with a 600ms cooldown
 * 3. Clean screenshot capture (GLOBAL_ACTION_TAKE_SCREENSHOT)
 * 4. System power dialog action (GLOBAL_ACTION_POWER_DIALOG)
 */
class PixelAccessibilityService : AccessibilityService() {

    @Volatile
    private var lastInterceptMillis: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        ControlCenterService.onAccessibilityStateChanged()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val prefs = AppPreferences.getInstance(this).state.value
        val serviceActive = prefs.serviceEnabled || ControlCenterService.isRunning.value
        if (!serviceActive || !prefs.blockSystemShade) return

        val pkg = event.packageName?.toString() ?: return
        if (pkg != SYSTEM_UI_PACKAGE) return

        val type = event.eventType
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            type != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) return

        val className = event.className?.toString().orEmpty().lowercase()
        val eventText = event.text.joinToString(" ").lowercase()
        val descText = event.contentDescription?.toString().orEmpty().lowercase()
        val combined = "$className $eventText $descText"

        // Ignore unrelated SystemUI overlays such as volume slider
        if (combined.contains("volume")) return

        val looksLikeShade = className.contains("shade") ||
            className.contains("statusbar") ||
            className.contains("notification") ||
            className.contains("panel") ||
            className.contains("quicksettings") ||
            className.contains("qspanel") ||
            eventText.contains("notification") ||
            eventText.contains("notifica") ||
            eventText.contains("quick settings") ||
            eventText.contains("configurações rápidas") ||
            eventText.contains("ajustes rápidos") ||
            (className.isEmpty() && ControlCenterService.isWithinTriggerGuardWindow())

        if (!looksLikeShade) return

        // Always collapse native shade if it tries to open over our active Control Center
        if (ControlCenterService.isPanelOpen) {
            dismissShade()
            return
        }

        // Enforce 600ms cooldown to avoid loops when replacing the native shade
        val now = System.currentTimeMillis()
        if (now - lastInterceptMillis < INTERCEPT_COOLDOWN_MS) return
        lastInterceptMillis = now

        // 1. Dismiss the native SystemUI shade immediately
        dismissShade()
        // 2. Force open Pixel Qs control You 3 (Stage 1) right away
        ControlCenterService.openPanelFromAccessibility(this)
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        ControlCenterService.onAccessibilityStateChanged()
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
        private const val INTERCEPT_COOLDOWN_MS = 600L

        @Volatile
        var instance: PixelAccessibilityService? = null
            private set
    }
}
