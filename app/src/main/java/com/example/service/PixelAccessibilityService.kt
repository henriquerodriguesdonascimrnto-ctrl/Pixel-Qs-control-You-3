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

        // Never intercept on lock screen or while the screen is off (prevents lock-screen loops)
        if (ControlCenterService.isKeyguardLockedOrScreenOff(this)) return

        // Never re-open while closing or inside the post-close debounce cooldown
        if (ControlCenterService.isClosing || ControlCenterService.isInCloseCooldown()) return

        val pkg = event.packageName?.toString() ?: return
        if (pkg != SYSTEM_UI_PACKAGE) return

        // Only react to actual window state transitions (TYPE_WINDOWS_CHANGED fires on every clock/icon tick)
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val className = event.className?.toString().orEmpty().lowercase()
        val eventText = event.text.joinToString(" ").lowercase()
        val descText = event.contentDescription?.toString().orEmpty().lowercase()
        val combined = "$className $eventText $descText"

        // Ignore unrelated SystemUI windows (volume, lock screen, power menu, dialogs, nav bar, screenshot)
        if (combined.contains("volume") ||
            combined.contains("keyguard") ||
            combined.contains("bouncer") ||
            combined.contains("lockscreen") ||
            combined.contains("powerdialog") ||
            combined.contains("globalactions") ||
            combined.contains("screenshot") ||
            combined.contains("navigationbar") ||
            combined.contains("toast") ||
            combined.contains("pip") ||
            combined.contains("inputmethod") ||
            combined.contains("biometric")
        ) return

        val inTriggerGuard = ControlCenterService.isWithinTriggerGuardWindow()
        val looksLikeShade = className.contains("notificationshade") ||
            className.contains("notification_shade") ||
            className.contains("qspanel") ||
            className.contains("quicksettings") ||
            className.contains("notificationpanel") ||
            className.contains("statusbarwindow") ||
            (className.contains("shade") && !className.contains("scrim")) ||
            (inTriggerGuard && (className.contains("panel") || className.contains("statusbar"))) ||
            eventText.contains("notification shade") ||
            eventText.contains("quick settings") ||
            eventText.contains("configurações rápidas") ||
            eventText.contains("ajustes rápidos") ||
            descText.contains("notification shade") ||
            descText.contains("quick settings")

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
