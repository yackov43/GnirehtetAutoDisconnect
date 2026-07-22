package com.example.gnirehtetautodisconnect

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.gnirehtetautodisconnect.theme.GnirehtetAutoDisconnectTheme

class MainActivity : ComponentActivity() {
  
  private var powerReceiver: BroadcastReceiver? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    enableEdgeToEdge()
    setContent {
      GnirehtetAutoDisconnectTheme { Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { MainNavigation() } }
    }

    // Try to auto-enable USB Debugging if WRITE_SECURE_SETTINGS is granted
    try {
        if (Settings.Global.getInt(contentResolver, Settings.Global.ADB_ENABLED, 0) == 0) {
            Settings.Global.putInt(contentResolver, Settings.Global.ADB_ENABLED, 1)
            Log.d("AutoADB", "USB Debugging auto-enabled via WRITE_SECURE_SETTINGS")
            Toast.makeText(this, "חיבור USB Debugging הופעל אוטומטית!", Toast.LENGTH_LONG).show()
        }
    } catch (e: Exception) {
        Log.e("AutoADB", "Failed to auto-enable USB Debugging directly", e)
        // If it failed and adb is still disabled, launch Developer Settings to assist the user
        try {
            Toast.makeText(this, "נא להפעיל את האפשרות 'ניפוי באגים ב-USB' (USB Debugging) במסך זה", Toast.LENGTH_LONG).show()
            val devIntent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(devIntent)
        } catch (ex: Exception) {
            Toast.makeText(this, "נא ללחוץ 7 פעמים על 'מספר גרסה' (Build number) כדי להפעיל מצב מפתח", Toast.LENGTH_LONG).show()
            try {
                // Fallback to Device Info to enable Developer Mode
                val infoIntent = Intent(Settings.ACTION_DEVICE_INFO_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(infoIntent)
            } catch (anyEx: Exception) {
                Log.e("AutoADB", "Could not launch settings screens", anyEx)
            }
        }
    }

    // Register dynamic receiver to listen for power connection changes while the activity is alive
    powerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action
            Log.d("MainActivity", "Dynamic powerReceiver received action: $action")
            if (action == Intent.ACTION_POWER_CONNECTED) {
                Log.d("MainActivity", "USB Connected! Starting DisconnectService...")
                MonitorState.setManuallyStopped(context, false)
                val serviceIntent = Intent(context, DisconnectService::class.java)
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        startForegroundService(serviceIntent)
                    } else {
                        startService(serviceIntent)
                    }
                } catch (e: Exception) {
                    Log.w("MainActivity", "Foreground service start blocked from receiver: ${e.message}")
                }
            }
        }
    }
    
    val filter = IntentFilter(Intent.ACTION_POWER_CONNECTED)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        registerReceiver(powerReceiver, filter, Context.RECEIVER_EXPORTED)
    } else {
        registerReceiver(powerReceiver, filter)
    }

    // Initial check: start only if USB is connected and the user/desktop did not
    // explicitly stop monitoring during this cable session.
    try {
        if (MonitorState.isUsbConnected(this) && !MonitorState.isManuallyStopped(this)) {
            val serviceIntent = Intent(this, DisconnectService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(serviceIntent)
                } else {
                    startService(serviceIntent)
                }
                Log.d("MainActivity", "USB already connected on startup - Started DisconnectService")
            } catch (e: Exception) {
                Log.w("MainActivity", "Failed to auto-start service on startup: ${e.message}")
            }
        }
    } catch (e: Exception) {
        Log.e("MainActivity", "Failed to check initial charging state", e)
    }
  }

  override fun onDestroy() {
    super.onDestroy()
    powerReceiver?.let {
        try {
            unregisterReceiver(it)
        } catch (e: Exception) {
            Log.e("MainActivity", "Failed to unregister powerReceiver", e)
        }
    }
  }
}
