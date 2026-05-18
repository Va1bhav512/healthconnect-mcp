package com.mcp.healthbridge

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeartRateRecord as HCHeartRateRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.SleepSessionRecord as HCSleepSessionRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Volume
import com.mcp.healthbridge.models.HeartRateRecord
import com.mcp.healthbridge.models.SleepSessionRecord
import com.mcp.healthbridge.models.StepRecord
import java.time.Instant
import java.time.ZoneOffset
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

class HealthConnectManager(private val context: Context) {
    private val healthConnectClient by lazy { HealthConnectClient.getOrCreate(context) }

    val permissions = setOf(
        HealthPermission.getWritePermission(HydrationRecord::class),
        HealthPermission.getWritePermission(NutritionRecord::class),
        HealthPermission.getWritePermission(HCSleepSessionRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(HCHeartRateRecord::class),
        HealthPermission.getReadPermission(HCSleepSessionRecord::class)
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
        val correctedEndTime = if (!endTime.isAfter(startTime)) {
            startTime.plusMillis(1)
        } else {
            endTime
        }
        
        val record = HCSleepSessionRecord(
            startTime = startTime,
            startZoneOffset = ZoneOffset.UTC,
            endTime = correctedEndTime,
            endZoneOffset = ZoneOffset.UTC,
            notes = notes
        )
        healthConnectClient.insertRecords(listOf(record))
    }

    suspend fun getSteps(startTime: Instant, endTime: Instant): List<StepRecord> {
        val response = healthConnectClient.readRecords(
            ReadRecordsRequest(
                recordType = StepsRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )
        
        return response.records
            .groupBy { it.startTime.atZone(ZoneOffset.UTC).toLocalDate() }
            .map { (date, records) ->
                StepRecord(
                    day = date.toString(),
                    total_steps = records.sumOf { it.count }
                )
            }
            .sortedBy { it.day }
    }

    suspend fun getHeartRate(startTime: Instant, endTime: Instant): List<HeartRateRecord> {
        val response = healthConnectClient.readRecords(
            ReadRecordsRequest(
                recordType = HCHeartRateRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )
        
        val samples = mutableListOf<HeartRateRecord>()
        for (record in response.records) {
            for (sample in record.samples) {
                samples.add(
                    HeartRateRecord(
                        time = sample.time.toString(),
                        beats_per_minute = sample.beatsPerMinute
                    )
                )
            }
        }
        return samples.sortedBy { it.time }
    }

    suspend fun getSleepSessions(startTime: Instant, endTime: Instant): List<SleepSessionRecord> {
        val response = healthConnectClient.readRecords(
            ReadRecordsRequest(
                recordType = HCSleepSessionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )
        
        return response.records.map {
            SleepSessionRecord(
                start = it.startTime.toString(),
                end = it.endTime.toString(),
                duration_minutes = ChronoUnit.MINUTES.between(it.startTime, it.endTime),
                notes = it.notes ?: ""
            )
        }.sortedBy { it.start }
    }
}
