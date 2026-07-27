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

    // Listen for the earliest computer USB signal while the activity is alive.
    // Power broadcasts are deliberately not used: a wall charger emits those too.
    powerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action
            Log.d("MainActivity", "Dynamic USB receiver received action: $action")
            val computerAttached = MonitorState.isComputerUsbAttached(intent)
            if (computerAttached && MonitorState.updateUsbDataConnection(context, true)) {
                Log.d("MainActivity", "Early computer USB signal detected; starting VPN and monitor")
                GnirehtetController.start(context)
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
    
    val filter = IntentFilter(MonitorState.ACTION_USB_STATE)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        registerReceiver(powerReceiver, filter, Context.RECEIVER_EXPORTED)
    } else {
        registerReceiver(powerReceiver, filter)
    }

    // Initial check: start only if a computer USB host is attached and the user/desktop did not
    // explicitly stop monitoring during this cable session.
    try {
        val computerAttached = MonitorState.isComputerUsbAttached(this)
        if (computerAttached && MonitorState.updateUsbDataConnection(this, true)) {
            GnirehtetController.start(this)
            val serviceIntent = Intent(this, DisconnectService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(serviceIntent)
                } else {
                    startService(serviceIntent)
                }
                Log.d("MainActivity", "Computer USB already attached on startup; started VPN and monitor")
            } catch (e: Exception) {
                Log.w("MainActivity", "Failed to auto-start service on startup: ${e.message}")
            }
        } else if (!MonitorState.isUsbPhysicallyConnected(this)) {
            // Opening the app with no cable is a genuine end of the old session.
            MonitorState.updateUsbDataConnection(this, connected = false)
        }
    } catch (e: Exception) {
        Log.e("MainActivity", "Failed to check initial USB data state", e)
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
