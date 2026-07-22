package com.example.gnirehtetautodisconnect

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            if (!MonitorState.isUsbConnected(context) || MonitorState.isManuallyStopped(context)) {
                Log.d("BootReceiver", "Phone booted without an eligible USB connection; monitor remains stopped")
                return
            }

            Log.d("BootReceiver", "Phone booted with USB connected. Starting monitor...")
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
