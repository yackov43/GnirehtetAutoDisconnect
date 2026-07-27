package com.example.gnirehtetautodisconnect

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val computerAttached = MonitorState.isComputerUsbAttached(context)
            if (!MonitorState.updateUsbDataConnection(context, computerAttached)) {
                Log.d("BootReceiver", "Phone booted without an eligible USB connection; monitor remains stopped")
                return
            }

            Log.d("BootReceiver", "Phone booted with a computer USB host attached. Starting VPN and monitor...")
            GnirehtetController.start(context)
            val serviceIntent = Intent(context, DisconnectService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            } catch (e: Exception) {
                Log.e("BootReceiver", "Failed to start service on boot", e)
            }
        }
    }
}
