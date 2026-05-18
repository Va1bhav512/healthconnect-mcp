package com.mcp.healthbridge.models

import kotlinx.serialization.Serializable

@Serializable
data class HydrationPayload(
    val date: String,
    val volume_liters: Double
)

@Serializable
data class NutritionPayload(
    val date: String,
    val name: String,
    val calories_kcal: Double
)

@Serializable
data class SleepPayload(
    val startDate: String,
    val endDate: String,
    val notes: String
)

@Serializable
data class EnergyExpendedPayload(
    val date: String,
    val calories_kcal: Double
)

@Serializable
data class WeightPayload(
    val date: String,
    val kilograms: Double
)

@Serializable
data class HeightPayload(
    val date: String,
    val meters: Double
)

@Serializable
data class HeartRatePayload(
    val date: String,
    val beats_per_minute: Long
)

@Serializable
data class BedtimeSchedulePayload(
    val startDate: String,
    val endDate: String,
    val notes: String
)

@Serializable
data class StepRecord(
    val day: String,
    val total_steps: Long
)

@Serializable
data class HeartRateRecord(
    val time: String,
    val beats_per_minute: Long
)

@Serializable
data class SleepSessionRecord(
    val start: String,
    val end: String,
    val duration_minutes: Long,
    val notes: String
)

@Serializable
data class EnergyExpendedRecord(
    val start: String,
    val end: String,
    val calories_kcal: Double
)

@Serializable
data class DistanceDataRecord(
    val start: String,
    val end: String,
    val meters: Double
)

@Serializable
data class MoveMinutesRecord(
    val day: String,
    val minutes: Long
)

@Serializable
data class SpeedDataRecord(
    val time: String,
    val meters_per_second: Double
)

@Serializable
data class WeightDataRecord(
    val time: String,
    val kilograms: Double
)

@Serializable
data class HeightDataRecord(
    val time: String,
    val meters: Double
)

@Serializable
data class NutritionDataRecord(
    val start: String,
    val end: String,
    val calories_kcal: Double,
    val name: String
)

@Serializable
data class HydrationDataRecord(
    val start: String,
    val end: String,
    val liters: Double
)

@Serializable
data class HeartPointsRecord(
    val day: String,
    val points: Long,
    val source: String
)
