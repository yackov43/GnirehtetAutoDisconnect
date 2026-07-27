package com.example.gnirehtetautodisconnect

import android.content.Context
import android.content.Intent
import android.content.IntentFilter

object MonitorState {
    const val ACTION_START = "com.example.gnirehtetautodisconnect.START_MONITOR"
    const val ACTION_STOP = "com.example.gnirehtetautodisconnect.STOP_MONITOR"
    const val ACTION_QUERY_STATUS = "com.example.gnirehtetautodisconnect.QUERY_STATUS"

    const val STATUS_MONITORING_ALLOWED = 1
    const val STATUS_MANUALLY_STOPPED = 2

    // These constants are hidden from the public SDK, but they are the fields used by
    // Android's sticky USB device-mode broadcast. "connected" is emitted as soon as
    // a USB host answers the phone; "configured" may arrive tens of seconds later.
    const val ACTION_USB_STATE = "android.hardware.usb.action.USB_STATE"
    private const val EXTRA_USB_CONNECTED = "connected"
    private const val EXTRA_USB_CONFIGURED = "configured"
    private const val EXTRA_USB_FUNCTION_ADB = "adb"

    private const val PREFS = "monitor_state"
    private const val KEY_MANUALLY_STOPPED = "manually_stopped"
    private const val KEY_USB_DATA_CONNECTED = "usb_data_connected"

    fun isManuallyStopped(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_MANUALLY_STOPPED, false)

    fun setManuallyStopped(context: Context, stopped: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_MANUALLY_STOPPED, stopped)
            .apply()
    }

    /**
     * Records the physical USB data session and returns whether monitoring should run.
     * A manual Stop remains effective while the current cable session is attached.
     * A physical disconnect ends that session and clears the override, so the next
     * authorized computer connection starts monitoring automatically.
     */
    @Synchronized
    fun updateUsbDataConnection(context: Context, connected: Boolean): Boolean {
        val preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val wasConnected = preferences.getBoolean(KEY_USB_DATA_CONNECTED, false)
        val manuallyStopped = preferences.getBoolean(KEY_MANUALLY_STOPPED, false)
        val decision = decideUsbSessionState(wasConnected, manuallyStopped, connected)

        preferences.edit()
            .putBoolean(KEY_USB_DATA_CONNECTED, decision.connected)
            .putBoolean(KEY_MANUALLY_STOPPED, decision.manuallyStopped)
            .commit()

        return decision.shouldMonitor
    }

    /** Confirms a session proven by a USB-only (`adb -d`) command from Windows. */
    @Synchronized
    fun confirmUsbDataSession(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_USB_DATA_CONNECTED, true)
            .putBoolean(KEY_MANUALLY_STOPPED, false)
            .commit()
    }

    /**
     * Returns true only for an enumerated USB data connection that exposes ADB.
     * Requiring MTP here made connection startup slow and unreliable because changing
     * USB functions resets the gadget and forces Windows to enumerate it again. An
     * authorized ADB transport already proves that this is a computer data connection;
     * a wall charger or a power-only cable cannot expose ADB.
     */
    fun isUsbDataConnected(context: Context): Boolean {
        val usbState = context.registerReceiver(null, IntentFilter(ACTION_USB_STATE))
        return isUsbDataConnected(usbState)
    }

    /**
     * Returns true at the earliest computer-only USB signal. A wall charger may emit
     * ACTION_POWER_CONNECTED, but it cannot connect the phone's ADB USB function.
     * Deliberately do not wait for "configured": Samsung can delay it by ~30 seconds.
     */
    fun isComputerUsbAttached(context: Context): Boolean {
        val usbState = context.registerReceiver(null, IntentFilter(ACTION_USB_STATE))
        return isComputerUsbAttached(usbState)
    }

    fun isUsbPhysicallyConnected(context: Context): Boolean {
        val usbState = context.registerReceiver(null, IntentFilter(ACTION_USB_STATE))
        return isUsbPhysicallyConnected(usbState)
    }

    fun isUsbDataConnected(intent: Intent?): Boolean =
        intent?.action == ACTION_USB_STATE && isEligibleUsbDataConnection(
            connected = intent.getBooleanExtra(EXTRA_USB_CONNECTED, false),
            configured = intent.getBooleanExtra(EXTRA_USB_CONFIGURED, false),
            adbFunctionEnabled = intent.getBooleanExtra(EXTRA_USB_FUNCTION_ADB, false),
        )

    fun isComputerUsbAttached(intent: Intent?): Boolean =
        intent?.action == ACTION_USB_STATE && isEarlyComputerUsbConnection(
            connected = intent.getBooleanExtra(EXTRA_USB_CONNECTED, false),
            adbFunctionEnabled = intent.getBooleanExtra(EXTRA_USB_FUNCTION_ADB, false),
        )

    fun isUsbPhysicallyConnected(intent: Intent?): Boolean =
        intent?.action == ACTION_USB_STATE &&
            intent.getBooleanExtra(EXTRA_USB_CONNECTED, false)

    internal fun shouldStopForUsbEvent(action: String?, usbPhysicallyConnected: Boolean): Boolean =
        action == Intent.ACTION_POWER_DISCONNECTED ||
            (action == ACTION_USB_STATE && !usbPhysicallyConnected)

    internal fun isEligibleUsbDataConnection(
        connected: Boolean,
        configured: Boolean,
        adbFunctionEnabled: Boolean,
    ): Boolean = connected && configured && adbFunctionEnabled

    internal fun isEarlyComputerUsbConnection(
        connected: Boolean,
        adbFunctionEnabled: Boolean,
    ): Boolean = connected && adbFunctionEnabled

    internal data class UsbSessionDecision(
        val connected: Boolean,
        val manuallyStopped: Boolean,
        val shouldMonitor: Boolean,
    )

    internal fun decideUsbSessionState(
        wasConnected: Boolean,
        manuallyStopped: Boolean,
        connected: Boolean,
    ): UsbSessionDecision {
        if (!connected) {
            return UsbSessionDecision(
                connected = false,
                manuallyStopped = false,
                shouldMonitor = false,
            )
        }

        val effectiveManualStop = wasConnected && manuallyStopped
        return UsbSessionDecision(
            connected = true,
            manuallyStopped = effectiveManualStop,
            shouldMonitor = !effectiveManualStop,
        )
    }
}
