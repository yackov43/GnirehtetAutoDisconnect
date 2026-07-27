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
                // This command is sent through `adb -d`; receiving it is itself
                // proof of an authorized physical USB transport. Samsung's sticky
                // USB_STATE broadcast can lag behind ADB enumeration, so do not
                // reject the command based on that secondary signal.
                MonitorState.confirmUsbDataSession(context)
                GnirehtetController.start(context)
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
                GnirehtetController.stop(context)
                context.stopService(serviceIntent)
            }

            MonitorState.ACTION_QUERY_STATUS -> {
                val manuallyStopped = MonitorState.isManuallyStopped(context)
                resultCode = if (manuallyStopped) {
                    MonitorState.STATUS_MANUALLY_STOPPED
                } else {
                    MonitorState.STATUS_MONITORING_ALLOWED
                }
                resultData = if (manuallyStopped) "manual_stopped" else "monitoring_allowed"
            }
        }
    }
}
