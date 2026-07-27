package com.example.gnirehtetautodisconnect.ui.main

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation3.runtime.NavKey
import com.example.gnirehtetautodisconnect.DisconnectService
import com.example.gnirehtetautodisconnect.GnirehtetController
import com.example.gnirehtetautodisconnect.MonitorState
import com.example.gnirehtetautodisconnect.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
  onItemClick: (NavKey) -> Unit,
  modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    
    // Check permission state
    var hasOverlayPermission by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }
    
    var serviceRunning by remember { mutableStateOf(DisconnectService.isRunning) }
    var isUsbConnected by remember { mutableStateOf(DisconnectService.isUsbConnected) }
    var isUsbDataConnected by remember { mutableStateOf(false) }

    // Update cable availability immediately from Android's sticky USB state broadcast.
    // The short foreground-only poll below remains as a fallback for service lifecycle
    // changes, which are not USB broadcasts themselves.
    DisposableEffect(context) {
        val usbReceiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context, intent: Intent) {
                isUsbDataConnected = MonitorState.isComputerUsbAttached(intent)
                serviceRunning = DisconnectService.isRunning
                isUsbConnected = DisconnectService.isUsbConnected
            }
        }
        val usbFilter = IntentFilter(MonitorState.ACTION_USB_STATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(usbReceiver, usbFilter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(usbReceiver, usbFilter)
        }
        onDispose {
            try {
                context.unregisterReceiver(usbReceiver)
            } catch (_: IllegalArgumentException) {
                // Already unregistered by the framework during teardown.
            }
        }
    }

    // Launcher for notification permission
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
    }

    // Refresh state when app gains focus
    LaunchedEffect(Unit) {
        while (true) {
            hasOverlayPermission = Settings.canDrawOverlays(context)
            serviceRunning = DisconnectService.isRunning
            isUsbConnected = DisconnectService.isUsbConnected
            
            // Query the USB device-mode state, not merely whether the phone is charging.
            try {
                isUsbDataConnected = MonitorState.isComputerUsbAttached(context)
            } catch (e: Exception) {
                isUsbDataConnected = false
            }
            
            kotlinx.coroutines.delay(250)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        stringResource(R.string.app_name), 
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    ) 
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Service Status Card
            val cardColor = if (!serviceRunning) {
                Color(0xFFFFEBEE) // Soft Red
            } else if (isUsbConnected) {
                Color(0xFFE8F5E9) // Soft Green
            } else {
                Color(0xFFE3F2FD) // Soft Blue
            }
            
            val statusText = if (!serviceRunning) {
                stringResource(R.string.status_inactive)
            } else if (isUsbConnected) {
                stringResource(R.string.status_active)
            } else {
                stringResource(R.string.status_waiting)
            }
            
            val descText = if (!serviceRunning) {
                stringResource(R.string.desc_inactive)
            } else if (isUsbConnected) {
                stringResource(R.string.desc_active)
            } else {
                stringResource(R.string.desc_waiting)
            }
            
            val statusColor = if (!serviceRunning) {
                Color(0xFFC62828) // Dark Red
            } else if (isUsbConnected) {
                Color(0xFF2E7D32) // Dark Green
            } else {
                Color(0xFF1565C0) // Dark Blue
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = cardColor)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = statusText,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = descText,
                        fontSize = 14.sp,
                        color = Color.DarkGray,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Permissions Status Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        stringResource(R.string.required_permissions),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Overlay permission row
                    PermissionRow(
                        title = stringResource(R.string.permission_overlay),
                        isGranted = hasOverlayPermission,
                        onClickRequest = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        }
                    )

                    // Notification permission row (Android 13+)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        PermissionRow(
                            title = stringResource(R.string.permission_notifications),
                            isGranted = hasNotificationPermission,
                            onClickRequest = {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Start/Stop Toggle Button
            val allPermissionsGranted = hasOverlayPermission && hasNotificationPermission
            
            Button(
                onClick = {
                    if (serviceRunning) {
                        MonitorState.setManuallyStopped(context, true)
                        GnirehtetController.stop(context)
                        val intent = Intent(context, DisconnectService::class.java)
                        context.stopService(intent)
                        serviceRunning = false
                    } else {
                        MonitorState.setManuallyStopped(context, false)
                        GnirehtetController.start(context)
                        val intent = Intent(context, DisconnectService::class.java)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            context.startForegroundService(intent)
                        } else {
                            context.startService(intent)
                        }
                        serviceRunning = true
                    }
                },
                // A running monitor must always remain stoppable. USB eligibility is
                // required only when starting a stopped monitor.
                enabled = serviceRunning || (allPermissionsGranted && isUsbDataConnected),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (serviceRunning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    text = if (serviceRunning) stringResource(R.string.btn_stop) else stringResource(R.string.btn_start),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (!allPermissionsGranted && !serviceRunning) {
                Text(
                    stringResource(R.string.warning_permissions),
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
fun PermissionRow(
    title: String,
    isGranted: Boolean,
    onClickRequest: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Text(
                text = if (isGranted) stringResource(R.string.status_approved) else stringResource(R.string.status_missing),
                color = if (isGranted) Color(0xFF2E7D32) else Color(0xFFC62828),
                fontSize = 12.sp
            )
        }
        
        if (!isGranted) {
            Button(
                onClick = onClickRequest,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Text(stringResource(R.string.btn_approve), fontSize = 12.sp)
            }
        } else {
            Text(
                text = "✓",
                color = Color(0xFF2E7D32),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}
