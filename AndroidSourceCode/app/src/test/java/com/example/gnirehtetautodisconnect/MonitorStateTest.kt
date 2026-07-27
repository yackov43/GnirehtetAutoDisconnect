package com.example.gnirehtetautodisconnect

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonitorStateTest {
    @Test
    fun physicalPowerDisconnectAlwaysStopsVpn() {
        assertTrue(
            MonitorState.shouldStopForUsbEvent(
                action = "android.intent.action.ACTION_POWER_DISCONNECTED",
                usbPhysicallyConnected = false,
            ),
        )
    }

    @Test
    fun usbStateWithCableRemovedStopsVpn() {
        assertTrue(
            MonitorState.shouldStopForUsbEvent(
                action = MonitorState.ACTION_USB_STATE,
                usbPhysicallyConnected = false,
            ),
        )
    }

    @Test
    fun temporaryUsbReconfigurationWhileAttachedDoesNotStopVpn() {
        assertFalse(
            MonitorState.shouldStopForUsbEvent(
                action = MonitorState.ACTION_USB_STATE,
                usbPhysicallyConnected = true,
            ),
        )
    }

    @Test
    fun wallChargerIsNotEligibleUsbDataConnection() {
        assertFalse(
            MonitorState.isEligibleUsbDataConnection(
                connected = true,
                configured = false,
                adbFunctionEnabled = false,
            ),
        )
    }

    @Test
    fun earlyComputerSignalDoesNotWaitForUsbConfiguration() {
        assertTrue(
            MonitorState.isEarlyComputerUsbConnection(
                connected = true,
                adbFunctionEnabled = true,
            ),
        )
    }

    @Test
    fun wallChargerCannotTriggerEarlyComputerSignal() {
        assertFalse(
            MonitorState.isEarlyComputerUsbConnection(
                connected = true,
                adbFunctionEnabled = false,
            ),
        )
    }

    @Test
    fun enabledAdbFunctionWithoutHostCannotTriggerEarlySignal() {
        assertFalse(
            MonitorState.isEarlyComputerUsbConnection(
                connected = false,
                adbFunctionEnabled = true,
            ),
        )
    }

    @Test
    fun adbConnectionDoesNotNeedMtpToBeEligible() {
        assertTrue(
            MonitorState.isEligibleUsbDataConnection(
                connected = true,
                configured = true,
                adbFunctionEnabled = true,
            ),
        )
    }

    @Test
    fun configuredAdbCableIsEligibleUsbDataConnection() {
        assertTrue(
            MonitorState.isEligibleUsbDataConnection(
                connected = true,
                configured = true,
                adbFunctionEnabled = true,
            ),
        )
    }

    @Test
    fun enabledAdbFunctionWithoutUsbHostIsNotEligible() {
        assertFalse(
            MonitorState.isEligibleUsbDataConnection(
                connected = false,
                configured = false,
                adbFunctionEnabled = true,
            ),
        )
    }

    @Test
    fun mtpWithoutAdbIsNotEligible() {
        assertFalse(
            MonitorState.isEligibleUsbDataConnection(
                connected = true,
                configured = true,
                adbFunctionEnabled = false,
            ),
        )
    }

    @Test
    fun freshComputerConnectionClearsOldManualStopAndStartsMonitoring() {
        val decision = MonitorState.decideUsbSessionState(
            wasConnected = false,
            manuallyStopped = true,
            connected = true,
        )

        assertTrue(decision.connected)
        assertFalse(decision.manuallyStopped)
        assertTrue(decision.shouldMonitor)
    }

    @Test
    fun manualStopRemainsStickyDuringSameCableSession() {
        val decision = MonitorState.decideUsbSessionState(
            wasConnected = true,
            manuallyStopped = true,
            connected = true,
        )

        assertTrue(decision.connected)
        assertTrue(decision.manuallyStopped)
        assertFalse(decision.shouldMonitor)
    }

    @Test
    fun disconnectTurnsMonitoringOffAndClearsManualOverride() {
        val decision = MonitorState.decideUsbSessionState(
            wasConnected = true,
            manuallyStopped = true,
            connected = false,
        )

        assertFalse(decision.connected)
        assertFalse(decision.manuallyStopped)
        assertFalse(decision.shouldMonitor)
    }

    @Test
    fun reconnectAfterManualStopStartsMonitoringAgain() {
        val disconnected = MonitorState.decideUsbSessionState(
            wasConnected = true,
            manuallyStopped = true,
            connected = false,
        )
        val reconnected = MonitorState.decideUsbSessionState(
            wasConnected = disconnected.connected,
            manuallyStopped = disconnected.manuallyStopped,
            connected = true,
        )

        assertTrue(reconnected.shouldMonitor)
        assertFalse(reconnected.manuallyStopped)
    }
}
