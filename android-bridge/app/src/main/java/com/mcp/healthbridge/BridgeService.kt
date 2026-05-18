package com.mcp.healthbridge

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.mcp.healthbridge.models.HydrationPayload
import com.mcp.healthbridge.models.EnergyExpendedPayload
import com.mcp.healthbridge.models.HeartRatePayload
import com.mcp.healthbridge.models.HeightPayload
import com.mcp.healthbridge.models.NutritionPayload
import com.mcp.healthbridge.models.SleepPayload
import com.mcp.healthbridge.models.WeightPayload
import com.mcp.healthbridge.models.BedtimeSchedulePayload
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import android.util.Log
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.temporal.ChronoUnit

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
            get("/api/steps") {
                try {
                    val startDate = call.request.queryParameters["startDate"] ?: return@get call.respond(io.ktor.http.HttpStatusCode.BadRequest, "Missing startDate")
                    val endDate = call.request.queryParameters["endDate"]
                    val start = parseInstant(startDate)
                    val end = if (endDate != null) parseInstant(endDate) else start.plus(1, ChronoUnit.DAYS)
                    
                    val steps = healthConnectManager.getSteps(start, end)
                    call.respond(steps)
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error getting steps", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            get("/api/heart_rate") {
                try {
                    val startDate = call.request.queryParameters["startDate"] ?: return@get call.respond(io.ktor.http.HttpStatusCode.BadRequest, "Missing startDate")
                    val endDate = call.request.queryParameters["endDate"]
                    val start = parseInstant(startDate)
                    val end = if (endDate != null) parseInstant(endDate) else start.plus(1, ChronoUnit.DAYS)
                    
                    val hr = healthConnectManager.getHeartRate(start, end)
                    call.respond(hr)
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error getting heart rate", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            get("/api/sleep") {
                try {
                    val startDate = call.request.queryParameters["startDate"] ?: return@get call.respond(io.ktor.http.HttpStatusCode.BadRequest, "Missing startDate")
                    val endDate = call.request.queryParameters["endDate"]
                    val start = parseInstant(startDate)
                    val end = if (endDate != null) parseInstant(endDate) else start.plus(1, ChronoUnit.DAYS)
                    
                    val sleep = healthConnectManager.getSleepSessions(start, end)
                    call.respond(sleep)
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error getting sleep", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            get("/api/heart_points") {
                try {
                    val startDate = call.request.queryParameters["startDate"] ?: return@get call.respond(io.ktor.http.HttpStatusCode.BadRequest, "Missing startDate")
                    val endDate = call.request.queryParameters["endDate"]
                    val start = parseInstant(startDate)
                    val end = if (endDate != null) parseInstant(endDate) else start.plus(1, ChronoUnit.DAYS)

                    val heartPoints = healthConnectManager.getHeartPoints(start, end)
                    call.respond(heartPoints)
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error getting heart points", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            get("/api/energy_expended") {
                try {
                    val startDate = call.request.queryParameters["startDate"] ?: return@get call.respond(io.ktor.http.HttpStatusCode.BadRequest, "Missing startDate")
                    val endDate = call.request.queryParameters["endDate"]
                    val start = parseInstant(startDate)
                    val end = if (endDate != null) parseInstant(endDate) else start.plus(1, ChronoUnit.DAYS)

                    val energy = healthConnectManager.getEnergyExpended(start, end)
                    call.respond(energy)
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error getting energy expended", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            get("/api/distance") {
                try {
                    val startDate = call.request.queryParameters["startDate"] ?: return@get call.respond(io.ktor.http.HttpStatusCode.BadRequest, "Missing startDate")
                    val endDate = call.request.queryParameters["endDate"]
                    val start = parseInstant(startDate)
                    val end = if (endDate != null) parseInstant(endDate) else start.plus(1, ChronoUnit.DAYS)

                    val distance = healthConnectManager.getDistance(start, end)
                    call.respond(distance)
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error getting distance", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            get("/api/move_minutes") {
                try {
                    val startDate = call.request.queryParameters["startDate"] ?: return@get call.respond(io.ktor.http.HttpStatusCode.BadRequest, "Missing startDate")
                    val endDate = call.request.queryParameters["endDate"]
                    val start = parseInstant(startDate)
                    val end = if (endDate != null) parseInstant(endDate) else start.plus(1, ChronoUnit.DAYS)

                    val moveMinutes = healthConnectManager.getMoveMinutes(start, end)
                    call.respond(moveMinutes)
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error getting move minutes", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            get("/api/speed") {
                try {
                    val startDate = call.request.queryParameters["startDate"] ?: return@get call.respond(io.ktor.http.HttpStatusCode.BadRequest, "Missing startDate")
                    val endDate = call.request.queryParameters["endDate"]
                    val start = parseInstant(startDate)
                    val end = if (endDate != null) parseInstant(endDate) else start.plus(1, ChronoUnit.DAYS)

                    val speed = healthConnectManager.getSpeed(start, end)
                    call.respond(speed)
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error getting speed", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            get("/api/weight") {
                try {
                    val startDate = call.request.queryParameters["startDate"] ?: return@get call.respond(io.ktor.http.HttpStatusCode.BadRequest, "Missing startDate")
                    val endDate = call.request.queryParameters["endDate"]
                    val start = parseInstant(startDate)
                    val end = if (endDate != null) parseInstant(endDate) else start.plus(1, ChronoUnit.DAYS)

                    val weight = healthConnectManager.getWeight(start, end)
                    call.respond(weight)
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error getting weight", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            get("/api/height") {
                try {
                    val startDate = call.request.queryParameters["startDate"] ?: return@get call.respond(io.ktor.http.HttpStatusCode.BadRequest, "Missing startDate")
                    val endDate = call.request.queryParameters["endDate"]
                    val start = parseInstant(startDate)
                    val end = if (endDate != null) parseInstant(endDate) else start.plus(1, ChronoUnit.DAYS)

                    val height = healthConnectManager.getHeight(start, end)
                    call.respond(height)
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error getting height", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            get("/api/calories_consumed") {
                try {
                    val startDate = call.request.queryParameters["startDate"] ?: return@get call.respond(io.ktor.http.HttpStatusCode.BadRequest, "Missing startDate")
                    val endDate = call.request.queryParameters["endDate"]
                    val start = parseInstant(startDate)
                    val end = if (endDate != null) parseInstant(endDate) else start.plus(1, ChronoUnit.DAYS)

                    val calories = healthConnectManager.getCaloriesConsumed(start, end)
                    call.respond(calories)
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error getting calories consumed", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            get("/api/hydration") {
                try {
                    val startDate = call.request.queryParameters["startDate"] ?: return@get call.respond(io.ktor.http.HttpStatusCode.BadRequest, "Missing startDate")
                    val endDate = call.request.queryParameters["endDate"]
                    val start = parseInstant(startDate)
                    val end = if (endDate != null) parseInstant(endDate) else start.plus(1, ChronoUnit.DAYS)

                    val hydration = healthConnectManager.getHydration(start, end)
                    call.respond(hydration)
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error getting hydration", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            get("/api/sleep_duration") {
                try {
                    val startDate = call.request.queryParameters["startDate"] ?: return@get call.respond(io.ktor.http.HttpStatusCode.BadRequest, "Missing startDate")
                    val endDate = call.request.queryParameters["endDate"]
                    val start = parseInstant(startDate)
                    val end = if (endDate != null) parseInstant(endDate) else start.plus(1, ChronoUnit.DAYS)

                    val sleepDuration = healthConnectManager.getSleepDuration(start, end)
                    call.respond(sleepDuration)
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error getting sleep duration", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            get("/api/bedtime_schedule") {
                try {
                    val startDate = call.request.queryParameters["startDate"] ?: return@get call.respond(io.ktor.http.HttpStatusCode.BadRequest, "Missing startDate")
                    val endDate = call.request.queryParameters["endDate"]
                    val start = parseInstant(startDate)
                    val end = if (endDate != null) parseInstant(endDate) else start.plus(1, ChronoUnit.DAYS)

                    val bedtime = healthConnectManager.getBedtimeSchedule(start, end)
                    call.respond(bedtime)
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error getting bedtime schedule", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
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
            post("/api/energy_expended") {
                try {
                    val payload = call.receive<EnergyExpendedPayload>()
                    Log.d("BridgeService", "Received energy expended: $payload")
                    healthConnectManager.insertEnergyExpended(
                        payload.calories_kcal,
                        parseInstant(payload.date)
                    )
                    call.respond(mapOf("status" to "ok"))
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error in energy expended", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            post("/api/weight") {
                try {
                    val payload = call.receive<WeightPayload>()
                    Log.d("BridgeService", "Received weight: $payload")
                    healthConnectManager.insertWeight(
                        payload.kilograms,
                        parseInstant(payload.date)
                    )
                    call.respond(mapOf("status" to "ok"))
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error in weight", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            post("/api/height") {
                try {
                    val payload = call.receive<HeightPayload>()
                    Log.d("BridgeService", "Received height: $payload")
                    healthConnectManager.insertHeight(
                        payload.meters,
                        parseInstant(payload.date)
                    )
                    call.respond(mapOf("status" to "ok"))
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error in height", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            post("/api/heart_rate") {
                try {
                    val payload = call.receive<HeartRatePayload>()
                    Log.d("BridgeService", "Received heart rate: $payload")
                    healthConnectManager.insertHeartRate(
                        payload.beats_per_minute,
                        parseInstant(payload.date)
                    )
                    call.respond(mapOf("status" to "ok"))
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error in heart rate", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            post("/api/sleep_duration") {
                try {
                    val payload = call.receive<SleepPayload>()
                    Log.d("BridgeService", "Received sleep duration: $payload")
                    healthConnectManager.insertSleep(
                        parseInstant(payload.startDate),
                        parseInstant(payload.endDate),
                        payload.notes
                    )
                    call.respond(mapOf("status" to "ok"))
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error in sleep duration", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
            post("/api/bedtime_schedule") {
                try {
                    val payload = call.receive<BedtimeSchedulePayload>()
                    Log.d("BridgeService", "Received bedtime schedule: $payload")
                    healthConnectManager.insertBedtimeSchedule(
                        parseInstant(payload.startDate),
                        parseInstant(payload.endDate),
                        payload.notes
                    )
                    call.respond(mapOf("status" to "ok"))
                } catch (e: Exception) {
                    Log.e("BridgeService", "Error in bedtime schedule", e)
                    call.respond(io.ktor.http.HttpStatusCode.InternalServerError, mapOf("error" to e.message))
                }
            }
        }
    }

    private fun parseInstant(dateStr: String): Instant {
        return try {
            if (dateStr.contains("Z") || dateStr.contains("+") || (dateStr.contains("-", true) && dateStr.count { it == '-' } > 2)) {
                Instant.parse(dateStr)
            } else if (dateStr.length == 10) { // YYYY-MM-DD
                Instant.parse("${dateStr}T00:00:00Z")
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
        
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            startForeground(
                1, 
                createNotification(), 
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(1, createNotification())
        }
        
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
