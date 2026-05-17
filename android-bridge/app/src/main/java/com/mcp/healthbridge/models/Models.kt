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
