package com.example.gnirehtetautodisconnect

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager

object MonitorState {
    const val ACTION_START = "com.example.gnirehtetautodisconnect.START_MONITOR"
    const val ACTION_STOP = "com.example.gnirehtetautodisconnect.STOP_MONITOR"

    private const val PREFS = "monitor_state"
    private const val KEY_MANUALLY_STOPPED = "manually_stopped"

    fun isManuallyStopped(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_MANUALLY_STOPPED, false)

    fun setManuallyStopped(context: Context, stopped: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_MANUALLY_STOPPED, stopped)
            .apply()
    }

    fun isUsbConnected(context: Context): Boolean {
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val plugged = battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        return plugged and BatteryManager.BATTERY_PLUGGED_USB != 0
    }
}
