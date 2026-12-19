package com.example.service

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent

/**
 * Optional accessibility service enabling reliable native shade dismissal,
 * screenshot capture, and system power dialog actions.
 */
class PixelAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Minimal overhead: no event scraping performed.
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun dismissShade(): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
        } else {
            false
        }
    } catch (_: Exception) {
        false
    }

    fun performScreenshot(): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
        } else {
            false
        }
    } catch (_: Exception) {
        false
    }

    fun performPowerDialog(): Boolean = try {
        performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)
    } catch (_: Exception) {
        false
    }

    companion object {
        @Volatile
        var instance: PixelAccessibilityService? = null
            private set
    }
}
