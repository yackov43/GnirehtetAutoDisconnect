package com.example.gnirehtetautodisconnect

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

/** Receives explicit monitor commands from the Windows launcher. */
class MonitorCommandReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val serviceIntent = Intent(context, DisconnectService::class.java)

        when (intent.action) {
            MonitorState.ACTION_START -> {
                MonitorState.setManuallyStopped(context, false)
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(serviceIntent)
                    } else {
                        context.startService(serviceIntent)
                    }
                } catch (e: Exception) {
                    Log.e("MonitorCommandReceiver", "Failed to start monitor", e)
                }
            }

            MonitorState.ACTION_STOP -> {
                MonitorState.setManuallyStopped(context, true)
                context.stopService(serviceIntent)
            }
        }
    }
}
