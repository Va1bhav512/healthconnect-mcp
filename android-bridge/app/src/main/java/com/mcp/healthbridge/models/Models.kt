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
