package com.mcp.healthbridge

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Volume
import java.time.Instant
import java.time.ZoneOffset

class HealthConnectManager(private val context: Context) {
    private val healthConnectClient by lazy { HealthConnectClient.getOrCreate(context) }

    val permissions = setOf(
        HealthPermission.getWritePermission(HydrationRecord::class),
        HealthPermission.getWritePermission(NutritionRecord::class),
        HealthPermission.getWritePermission(SleepSessionRecord::class)
    )

    suspend fun hasAllPermissions(): Boolean {
        val granted = healthConnectClient.permissionController.getGrantedPermissions()
        return granted.containsAll(permissions)
    }

    suspend fun insertHydration(volumeLiters: Double, time: Instant) {
        val record = HydrationRecord(
            startTime = time,
            startZoneOffset = ZoneOffset.UTC,
            endTime = time.plusMillis(1),
            endZoneOffset = ZoneOffset.UTC,
            volume = Volume.liters(volumeLiters)
        )
        healthConnectClient.insertRecords(listOf(record))
    }

    suspend fun insertNutrition(caloriesKcal: Double, name: String, time: Instant) {
        val record = NutritionRecord(
            startTime = time,
            startZoneOffset = ZoneOffset.UTC,
            endTime = time.plusMillis(1),
            endZoneOffset = ZoneOffset.UTC,
            energy = Energy.kilocalories(caloriesKcal),
            name = name
        )
        healthConnectClient.insertRecords(listOf(record))
    }

    suspend fun insertSleep(startTime: Instant, endTime: Instant, notes: String) {
        // Ensure startTime is before endTime
        val correctedEndTime = if (!endTime.isAfter(startTime)) {
            startTime.plusMillis(1)
        } else {
            endTime
        }
        
        val record = SleepSessionRecord(
            startTime = startTime,
            startZoneOffset = ZoneOffset.UTC,
            endTime = correctedEndTime,
            endZoneOffset = ZoneOffset.UTC,
            notes = notes
        )
        healthConnectClient.insertRecords(listOf(record))
    }
}
