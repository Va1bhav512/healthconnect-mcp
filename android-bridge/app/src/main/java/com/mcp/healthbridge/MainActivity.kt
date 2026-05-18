package com.mcp.healthbridge

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.net.Uri
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import kotlinx.coroutines.*
import java.net.NetworkInterface

class MainActivity : ComponentActivity() {
    private lateinit var healthConnectManager: HealthConnectManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        healthConnectManager = HealthConnectManager(this)

        setContent {
            var ipAddress by remember { mutableStateOf("Fetching...") }
            var permissionsGranted by remember { mutableStateOf(false) }
            var sdkStatus by remember { mutableStateOf(HealthConnectClient.getSdkStatus(this@MainActivity)) }
            var refreshTrigger by remember { mutableStateOf(0) }

            val requestPermissionLauncher = rememberLauncherForActivityResult(
                PermissionController.createRequestPermissionResultContract()
            ) { granted: Set<String> ->
                Log.i("PermissionsDebug", "Granted permissions: $granted")
                refreshTrigger++
            }

            LaunchedEffect(refreshTrigger) {
                ipAddress = getLocalIpAddress() ?: "0.0.0.0"
                sdkStatus = HealthConnectClient.getSdkStatus(this@MainActivity)
                permissionsGranted = withContext(Dispatchers.IO) { healthConnectManager.hasAllPermissions() }
                if (permissionsGranted) {
                    startBridgeService()
                }
            }

            val healthConnectAvailable = sdkStatus == HealthConnectClient.SDK_AVAILABLE

            Surface(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(text = "Health Connect MCP Bridge", style = MaterialTheme.typography.headlineMedium)
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(text = "Status: ${if (permissionsGranted) "ACTIVE" else "PERMISSIONS REQUIRED"}", 
                         color = if (permissionsGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                    
                    if (!healthConnectAvailable) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "Health Connect is not ready on this device.")
                        Text(text = "Install or update the Health Connect app, then come back here.")
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Bridge IP: $ipAddress")
                    Text(text = "Port: 8080")
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    if (!healthConnectAvailable) {
                        Button(onClick = { openHealthConnectAppStore() }) {
                            Text("Install/Update Health Connect")
                        }
                    } else if (!permissionsGranted) {
                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                Log.i("PermissionsDebugButton", "Requesting: ${healthConnectManager.permissions}")
                                requestPermissionLauncher.launch(healthConnectManager.permissions)
                            }
                        ) {
                            Text("Grant Health Permissions")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { refreshTrigger++ },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                        ) {
                            Text("Check Permissions Again")
                        }
                    } else {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Bridge is active!")
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Set ANDROID_BRIDGE_URL in your MCP config to:")
                                Text("http://$ipAddress:8080", style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { refreshTrigger++ }
                        ) {
                            Text("Refresh Status")
                        }
                    }
                }
            }
        }
    }

    private fun startBridgeService() {
        try {
            val intent = Intent(this, BridgeService::class.java)
            startForegroundService(intent)
        } catch (e: Exception) {
            Log.e("BridgeService", "Failed to start service", e)
        }
    }

    private fun openHealthConnectAppStore() {
        val packageName = "com.google.android.apps.healthdata"
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
            setPackage("com.android.vending")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            startActivity(marketIntent)
        } catch (_: ActivityNotFoundException) {
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun getLocalIpAddress(): String? {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces().toList()
            for (name in listOf("wlan0", "eth0", "en0")) {
                val intf = interfaces.find { it.name.contains(name, ignoreCase = true) }
                val address = intf?.inetAddresses?.asSequence()?.find { 
                    !it.isLoopbackAddress && it is java.net.Inet4Address 
                }
                if (address != null) return address.hostAddress
            }
            
            for (intf in interfaces) {
                val address = intf.inetAddresses.asSequence().find { 
                    !it.isLoopbackAddress && it is java.net.Inet4Address 
                }
                if (address != null) return address.hostAddress
            }
        } catch (ex: Exception) {
            ex.printStackTrace()
        }
        return null
    }
}
