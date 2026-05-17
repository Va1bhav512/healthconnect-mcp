package com.mcp.healthbridge

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.mcp.healthbridge.models.HydrationPayload
import com.mcp.healthbridge.models.NutritionPayload
import com.mcp.healthbridge.models.SleepPayload
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import android.util.Log
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import java.time.Instant

class BridgeService : Service() {
    private val scope = CoroutineScope(Dispatchers.IO)
    private lateinit var healthConnectManager: HealthConnectManager
    private var server = embeddedServer(Netty, port = 8080, host = "0.0.0.0") {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
                encodeDefaults = true
            })
        }
        routing {
            post("/api/hydration") {
                try {
                    val payload = call.receive<HydrationPayload>()
                    Log.d("BridgeService", "Received hydration: $payload")
                    healthConnectManager.insertHydration(
                        payload.volume_liters,
                        parseInstant(payload.date)
                    )
                    call.respond(mapOf("status" to "ok"))
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error in hydration", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            post("/api/nutrition") {
                try {
                    val payload = call.receive<NutritionPayload>()
                    Log.d("BridgeService", "Received nutrition: $payload")
                    healthConnectManager.insertNutrition(
                        payload.calories_kcal,
                        payload.name,
                        parseInstant(payload.date)
                    )
                    call.respond(mapOf("status" to "ok"))
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error in nutrition", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            post("/api/sleep") {
                try {
                    val payload = call.receive<SleepPayload>()
                    Log.d("BridgeService", "Received sleep: $payload")
                    healthConnectManager.insertSleep(
                        parseInstant(payload.startDate),
                        parseInstant(payload.endDate),
                        payload.notes
                    )
                    call.respond(mapOf("status" to "ok"))
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error in sleep", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
        }
    }

    private fun parseInstant(dateStr: String): Instant {
        return try {
            if (dateStr.contains("Z") || dateStr.contains("+") || dateStr.contains("-", true) && dateStr.count { it == '-' } > 2) {
                Instant.parse(dateStr)
            } else {
                Instant.parse("${dateStr}Z")
            }
        } catch (e: Exception) {
            Instant.now()
        }
    }

    override fun onCreate() {
        super.onCreate()
        healthConnectManager = HealthConnectManager(this)
        startForeground(1, createNotification())
        scope.launch {
            try {
                server.start(wait = true)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        server.stop(1000, 2000)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotification(): Notification {
        val channelId = "health_bridge"
        val channel = NotificationChannel(channelId, "Health Bridge", NotificationManager.IMPORTANCE_LOW)
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
        
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("Health Bridge Active")
            .setContentText("Listening for data sync on port 8080")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()
    }
}
