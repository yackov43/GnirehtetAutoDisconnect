package com.example.gnirehtetautodisconnect

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

class PowerConnectionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Log.d("PowerConnectionReceiver", "Received connection event: ${intent.action}")

        val shouldStop = MonitorState.shouldStopForUsbEvent(
            action = intent.action,
            usbPhysicallyConnected = MonitorState.isUsbPhysicallyConnected(intent),
        )
        if (shouldStop) {
            Log.d("PowerConnectionReceiver", "Physical USB disconnect detected; stopping Gnirehtet")
            MonitorState.updateUsbDataConnection(context, connected = false)
            GnirehtetController.stop(context)
            context.stopService(Intent(context, DisconnectService::class.java))
            return
        }

        val computerAttached = if (intent.action == MonitorState.ACTION_USB_STATE) {
            MonitorState.isComputerUsbAttached(intent)
        } else {
            MonitorState.isComputerUsbAttached(context)
        }

        // Do not use a power broadcast by itself: a wall charger emits it too.
        // The ADB-capable USB host signal identifies the computer before enumeration.
        if (!computerAttached) {
            Log.d(
                "PowerConnectionReceiver",
                "No ADB-capable USB host signal; wall charger/power-only connection ignored",
            )
            return
        }

        val shouldMonitor = MonitorState.updateUsbDataConnection(context, connected = true)

        if (shouldMonitor) {
            Log.d("PowerConnectionReceiver", "Early computer USB signal detected; starting VPN immediately")
            GnirehtetController.start(context)
            val serviceIntent = Intent(context, DisconnectService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            } catch (e: Exception) {
                Log.e("PowerConnectionReceiver", "Failed to start service on computer USB connection", e)
            }
        } else {
            Log.d(
                "PowerConnectionReceiver",
                "Monitoring was manually stopped for this cable session",
            )
        }
    }
}
