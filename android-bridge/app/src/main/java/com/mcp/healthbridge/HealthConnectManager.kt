package com.mcp.healthbridge

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeightRecord as HCHeightRecord
import androidx.health.connect.client.records.HeartRateRecord as HCHeartRateRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.SleepSessionRecord as HCSleepSessionRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord as HCWeightRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Length
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Volume
import com.mcp.healthbridge.models.DistanceDataRecord
import com.mcp.healthbridge.models.EnergyExpendedRecord
import com.mcp.healthbridge.models.HeartRateRecord
import com.mcp.healthbridge.models.HeartPointsRecord
import com.mcp.healthbridge.models.HeightDataRecord
import com.mcp.healthbridge.models.HydrationDataRecord
import com.mcp.healthbridge.models.MoveMinutesRecord
import com.mcp.healthbridge.models.NutritionDataRecord
import com.mcp.healthbridge.models.SleepSessionRecord
import com.mcp.healthbridge.models.SpeedDataRecord
import com.mcp.healthbridge.models.StepRecord
import com.mcp.healthbridge.models.WeightDataRecord
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

class HealthConnectManager(private val context: Context) {
    private val healthConnectClient by lazy { HealthConnectClient.getOrCreate(context) }

    val permissions = setOf(
        HealthPermission.getWritePermission(HydrationRecord::class),
        HealthPermission.getWritePermission(NutritionRecord::class),
        HealthPermission.getWritePermission(HCSleepSessionRecord::class),
        HealthPermission.getWritePermission(TotalCaloriesBurnedRecord::class),
        HealthPermission.getWritePermission(HCWeightRecord::class),
        HealthPermission.getWritePermission(HCHeightRecord::class),
        HealthPermission.getWritePermission(HCHeartRateRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(HCHeartRateRecord::class),
        HealthPermission.getReadPermission(HCSleepSessionRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(SpeedRecord::class),
        HealthPermission.getReadPermission(HCWeightRecord::class),
        HealthPermission.getReadPermission(HCHeightRecord::class),
        HealthPermission.getReadPermission(NutritionRecord::class),
        HealthPermission.getReadPermission(HydrationRecord::class)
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

    suspend fun insertEnergyExpended(caloriesKcal: Double, time: Instant) {
        val record = TotalCaloriesBurnedRecord(
            startTime = time,
            startZoneOffset = ZoneOffset.UTC,
            endTime = time.plusMillis(1),
            endZoneOffset = ZoneOffset.UTC,
            energy = Energy.kilocalories(caloriesKcal)
        )
        healthConnectClient.insertRecords(listOf(record))
    }

    suspend fun insertWeight(kilograms: Double, time: Instant) {
        val record = HCWeightRecord(
            time = time,
            zoneOffset = ZoneOffset.UTC,
            weight = Mass.kilograms(kilograms)
        )
        healthConnectClient.insertRecords(listOf(record))
    }

    suspend fun insertHeight(meters: Double, time: Instant) {
        val record = HCHeightRecord(
            time = time,
            zoneOffset = ZoneOffset.UTC,
            height = Length.meters(meters)
        )
        healthConnectClient.insertRecords(listOf(record))
    }

    suspend fun insertHeartRate(beatsPerMinute: Long, time: Instant) {
        val correctedBpm = beatsPerMinute.coerceAtLeast(1L)
        val record = HCHeartRateRecord(
            startTime = time,
            startZoneOffset = ZoneOffset.UTC,
            endTime = time.plusMillis(1),
            endZoneOffset = ZoneOffset.UTC,
            samples = listOf(
                HCHeartRateRecord.Sample(
                    time = time,
                    beatsPerMinute = correctedBpm
                )
            )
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

    suspend fun getEnergyExpended(startTime: Instant, endTime: Instant): List<EnergyExpendedRecord> {
        val response = healthConnectClient.readRecords(
            ReadRecordsRequest(
                recordType = TotalCaloriesBurnedRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )

        return response.records.map {
            EnergyExpendedRecord(
                start = it.startTime.toString(),
                end = it.endTime.toString(),
                calories_kcal = it.energy.inKilocalories
            )
        }.sortedBy { it.start }
    }

    suspend fun getDistance(startTime: Instant, endTime: Instant): List<DistanceDataRecord> {
        val response = healthConnectClient.readRecords(
            ReadRecordsRequest(
                recordType = DistanceRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )

        return response.records.map {
            DistanceDataRecord(
                start = it.startTime.toString(),
                end = it.endTime.toString(),
                meters = it.distance.inMeters
            )
        }.sortedBy { it.start }
    }

    suspend fun getMoveMinutes(startTime: Instant, endTime: Instant): List<MoveMinutesRecord> {
        val response = healthConnectClient.readRecords(
            ReadRecordsRequest(
                recordType = ExerciseSessionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )

        return response.records
            .groupBy { it.startTime.atZone(ZoneOffset.UTC).toLocalDate() }
            .map { (date, records) ->
                MoveMinutesRecord(
                    day = date.toString(),
                    minutes = records.sumOf { ChronoUnit.MINUTES.between(it.startTime, it.endTime) }
                )
            }
            .sortedBy { it.day }
    }

    suspend fun getSpeed(startTime: Instant, endTime: Instant): List<SpeedDataRecord> {
        val response = healthConnectClient.readRecords(
            ReadRecordsRequest(
                recordType = SpeedRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )

        val samples = mutableListOf<SpeedDataRecord>()
        for (record in response.records) {
            for (sample in record.samples) {
                samples.add(
                    SpeedDataRecord(
                        time = sample.time.toString(),
                        meters_per_second = sample.speed.inMetersPerSecond
                    )
                )
            }
        }
        return samples.sortedBy { it.time }
    }

    suspend fun getWeight(startTime: Instant, endTime: Instant): List<WeightDataRecord> {
        val response = healthConnectClient.readRecords(
            ReadRecordsRequest(
                recordType = HCWeightRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )

        return response.records.map {
            WeightDataRecord(
                time = it.time.toString(),
                kilograms = it.weight.inKilograms
            )
        }.sortedBy { it.time }
    }

    suspend fun getHeight(startTime: Instant, endTime: Instant): List<HeightDataRecord> {
        val response = healthConnectClient.readRecords(
            ReadRecordsRequest(
                recordType = HCHeightRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )

        return response.records.map {
            HeightDataRecord(
                time = it.time.toString(),
                meters = it.height.inMeters
            )
        }.sortedBy { it.time }
    }

    suspend fun getCaloriesConsumed(startTime: Instant, endTime: Instant): List<NutritionDataRecord> {
        val response = healthConnectClient.readRecords(
            ReadRecordsRequest(
                recordType = NutritionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )

        return response.records.map {
            NutritionDataRecord(
                start = it.startTime.toString(),
                end = it.endTime.toString(),
                calories_kcal = it.energy?.inKilocalories ?: 0.0,
                name = it.name ?: "Meal"
            )
        }.sortedBy { it.start }
    }

    suspend fun getHydration(startTime: Instant, endTime: Instant): List<HydrationDataRecord> {
        val response = healthConnectClient.readRecords(
            ReadRecordsRequest(
                recordType = HydrationRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startTime, endTime)
            )
        )

        return response.records.map {
            HydrationDataRecord(
                start = it.startTime.toString(),
                end = it.endTime.toString(),
                liters = it.volume.inLiters
            )
        }.sortedBy { it.start }
    }

    suspend fun getSleepDuration(startTime: Instant, endTime: Instant): List<SleepSessionRecord> {
        return getSleepSessions(startTime, endTime)
    }

    suspend fun getHeartPoints(startTime: Instant, endTime: Instant): List<HeartPointsRecord> {
        return getMoveMinutes(startTime, endTime).map {
            HeartPointsRecord(
                day = it.day,
                points = it.minutes,
                source = "estimated_from_move_minutes"
            )
        }
    }

    suspend fun insertBedtimeSchedule(startTime: Instant, endTime: Instant, notes: String) {
        insertSleep(startTime, endTime, notes)
    }

    suspend fun getBedtimeSchedule(startTime: Instant, endTime: Instant): List<SleepSessionRecord> {
        return getSleepSessions(startTime, endTime)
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
