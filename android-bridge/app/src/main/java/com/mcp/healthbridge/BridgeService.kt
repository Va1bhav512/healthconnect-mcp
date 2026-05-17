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
import java.time.Instant

class BridgeService : Service() {
    private val scope = CoroutineScope(Dispatchers.IO)
    private lateinit var healthConnectManager: HealthConnectManager
    private var server = embeddedServer(Netty, port = 8080) {
        install(ContentNegotiation) {
            json()
        }
        routing {
            post("/api/hydration") {
                val payload = call.receive<HydrationPayload>()
                healthConnectManager.insertHydration(
                    payload.volume_liters,
                    Instant.parse(payload.date)
                )
                call.respond(mapOf("status" to "ok"))
            }
            post("/api/nutrition") {
                val payload = call.receive<NutritionPayload>()
                healthConnectManager.insertNutrition(
                    payload.calories_kcal,
                    payload.name,
                    Instant.parse(payload.date)
                )
                call.respond(mapOf("status" to "ok"))
            }
            post("/api/sleep") {
                val payload = call.receive<SleepPayload>()
                healthConnectManager.insertSleep(
                    Instant.parse(payload.startDate),
                    Instant.parse(payload.endDate),
                    payload.notes
                )
                call.respond(mapOf("status" to "ok"))
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        healthConnectManager = HealthConnectManager(this)
        startForeground(1, createNotification())
        scope.launch {
            server.start(wait = true)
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
