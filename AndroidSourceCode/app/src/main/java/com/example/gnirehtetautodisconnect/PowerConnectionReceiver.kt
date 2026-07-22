package com.example.gnirehtetautodisconnect

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

class PowerConnectionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        Log.d("PowerConnectionReceiver", "Received broadcast action: $action")
        
        if (action == Intent.ACTION_POWER_CONNECTED) {
            Log.d("PowerConnectionReceiver", "USB Connected! Starting DisconnectService...")
            // A real reconnect starts a fresh automatic-monitoring cycle.
            MonitorState.setManuallyStopped(context, false)
            val serviceIntent = Intent(context, DisconnectService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            } catch (e: Exception) {
                Log.e("PowerConnectionReceiver", "Failed to start service on connection", e)
            }
        } else if (action == Intent.ACTION_POWER_DISCONNECTED) {
            // Clear the override for the next cable connection. The running service
            // handles stopping Gnirehtet and then stops itself.
            MonitorState.setManuallyStopped(context, false)
            context.stopService(Intent(context, DisconnectService::class.java))
        }
    }
}
