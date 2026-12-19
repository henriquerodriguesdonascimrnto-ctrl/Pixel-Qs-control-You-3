package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Monitors battery percentage and charging status.
 * Triggers automatic resumption when exiting the <=20% non-charging state.
 */
object BatteryMonitor {

    private val _batteryState = MutableStateFlow(BatteryState())
    val batteryState: StateFlow<BatteryState> = _batteryState.asStateFlow()

    fun readCurrentBattery(context: Context): BatteryState {
        val intent = context.applicationContext.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val parsed = parseBatteryIntent(intent)
        _batteryState.value = parsed
        return parsed
    }

    fun parseBatteryIntent(intent: Intent?): BatteryState {
        if (intent == null) return BatteryState()
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 100
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return BatteryState(levelPercent = pct.coerceIn(0, 100), isCharging = charging)
    }

    fun createReceiver(onStateChanged: (previous: BatteryState, current: BatteryState) -> Unit): BroadcastReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                    val previous = _batteryState.value
                    val current = parseBatteryIntent(intent)
                    _batteryState.value = current
                    onStateChanged(previous, current)
                }
            }
        }
}
