package com.mcp.healthbridge

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.registerForActivityResult
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.net.InetAddress
import java.net.NetworkInterface

class MainActivity : ComponentActivity() {
    private lateinit var healthConnectManager: HealthConnectManager

    private val requestPermissionLauncher = registerForActivityResult(
        androidx.health.connect.client.PermissionController.createRequestPermissionResultContract()
    ) { granted: Set<String> ->
        if (granted.containsAll(healthConnectManager.permissions)) {
            startBridgeService()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        healthConnectManager = HealthConnectManager(this)

        setContent {
            var ipAddress by remember { mutableStateOf("Fetching...") }
            var permissionsGranted by remember { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                ipAddress = getLocalIpAddress() ?: "Unknown"
                permissionsGranted = healthConnectManager.hasAllPermissions()
                if (permissionsGranted) {
                    startBridgeService()
                }
            }

            Surface(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(text = "Health Connect MCP Bridge", style = MaterialTheme.typography.headlineMedium)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = "Status: ${if (permissionsGranted) "Running" else "Permissions Required"}")
                    Text(text = "Local IP: $ipAddress")
                    Text(text = "Port: 8080")
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    if (!permissionsGranted) {
                        Button(onClick = {
                            lifecycleScope.launch {
                                requestPermissionLauncher.launch(healthConnectManager.permissions)
                            }
                        }) {
                            Text("Grant Health Permissions")
                        }
                    } else {
                        Text("Bridge is active. Set ANDROID_BRIDGE_URL to http://$ipAddress:8080 in your MCP config.")
                    }
                }
            }
        }
    }

    private fun startBridgeService() {
        val intent = Intent(this, BridgeService::class.java)
        startForegroundService(intent)
    }

    private fun getLocalIpAddress(): String? {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces().toList()
            // Prioritize Wi-Fi (wlan0) then Ethernet (eth0)
            for (name in listOf("wlan0", "eth0", "en0")) {
                val intf = interfaces.find { it.name.contains(name, ignoreCase = true) }
                val address = intf?.inetAddresses?.asSequence()?.find { 
                    !it.isLoopbackAddress && it is java.net.Inet4Address 
                }
                if (address != null) return address.hostAddress
            }
            
            // Fallback to any valid IPv4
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
