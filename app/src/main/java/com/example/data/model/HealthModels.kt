package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class HealthConnectionStatus {
  AVAILABLE_UNCONNECTED,
  CONNECTED,
  SDK_UNAVAILABLE,
  UPDATE_REQUIRED,
}

@Serializable
data class HealthMetricsState(
  val status: HealthConnectionStatus = HealthConnectionStatus.AVAILABLE_UNCONNECTED,
  val stepsToday: Long = 0L,
  val stepsGoal: Long = 10000L,
  val latestHeartRateBpm: Long? = null,
  val restingHeartRateBpm: Long? = null,
  val sleepMinutesLastNight: Long = 0L,
  val activeCaloriesKcal: Long = 0L,
  val distanceMeters: Double = 0.0,
  val fitbitSourceDetected: Boolean = false,
  val sourceAppLabel: String = "Health Connect",
  val lastSyncedMillis: Long = 0L,
  val errorNote: String? = null,
)
