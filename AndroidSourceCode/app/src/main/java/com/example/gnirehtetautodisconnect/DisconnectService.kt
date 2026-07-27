package com.example.gnirehtetautodisconnect

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat

class DisconnectService : Service() {

    private val CHANNEL_ID = "DisconnectServiceChannel"
    private var receiver: PowerDisconnectReceiver? = null

    companion object {
        var isRunning = false
        var isUsbConnected = false
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        isUsbConnected = MonitorState.isComputerUsbAttached(this)
        Log.d("DisconnectService", "Service created")
        createNotificationChannel()
        
        // Listen for both loss of power and loss of USB enumeration. The latter also
        // catches switching from a data connection to charge-only without unplugging.
        receiver = PowerDisconnectReceiver()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(MonitorState.ACTION_USB_STATE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("DisconnectService", "Service started")
        
        val notification = createNotification()
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    1, 
                    notification, 
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(1, notification)
            }
        } else {
            startForeground(1, notification)
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        Log.d("DisconnectService", "Service destroyed")
        isRunning = false
        isUsbConnected = false
        receiver?.let {
            unregisterReceiver(it)
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Gnirehtet Auto Disconnect Monitor",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Monitors USB connection to disconnect Gnirehtet VPN"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notification_text))
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .build()
    }

    inner class PowerDisconnectReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val shouldStop = MonitorState.shouldStopForUsbEvent(
                action = intent.action,
                usbPhysicallyConnected = MonitorState.isUsbPhysicallyConnected(intent),
            )

            if (shouldStop) {
                isUsbConnected = false
                MonitorState.updateUsbDataConnection(context, connected = false)
                Log.d(
                    "DisconnectService",
                    "USB data connection lost (${intent.action}); sending STOP intent to Gnirehtet",
                )
                
                GnirehtetController.stop(context)
                
                // Shut down the service automatically on unplug
                stopSelf()
            }
        }
    }
}
