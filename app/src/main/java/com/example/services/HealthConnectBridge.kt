package com.example.services

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.example.data.model.HealthConnectionStatus
import com.example.data.model.HealthMetricsState
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class HealthConnectBridge(private val context: Context) {

  val requiredPermissions: Set<String> =
    setOf(
      HealthPermission.getReadPermission(StepsRecord::class),
      HealthPermission.getReadPermission(HeartRateRecord::class),
      HealthPermission.getReadPermission(SleepSessionRecord::class),
      HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
      HealthPermission.getReadPermission(DistanceRecord::class),
    )

  fun sdkStatus(): HealthConnectionStatus {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
      return HealthConnectionStatus.SDK_UNAVAILABLE
    }
    return when (HealthConnectClient.getSdkStatus(context, "com.google.android.apps.healthdata")) {
      HealthConnectClient.SDK_AVAILABLE -> HealthConnectionStatus.AVAILABLE_UNCONNECTED
      HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
        HealthConnectionStatus.UPDATE_REQUIRED
      else -> HealthConnectionStatus.SDK_UNAVAILABLE
    }
  }

  suspend fun readFitbitAndHealthMetrics(): HealthMetricsState =
    withContext(Dispatchers.IO) {
      val baseStatus = sdkStatus()
      if (baseStatus == HealthConnectionStatus.SDK_UNAVAILABLE ||
        baseStatus == HealthConnectionStatus.UPDATE_REQUIRED
      ) {
        return@withContext HealthMetricsState(
          status = baseStatus,
          errorNote =
            if (baseStatus == HealthConnectionStatus.UPDATE_REQUIRED) {
              "Обновите Health Connect в Google Play"
            } else {
              "Health Connect недоступен на этом устройстве"
            },
        )
      }

      return@withContext runCatching {
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        if (!granted.containsAll(requiredPermissions)) {
          return@runCatching HealthMetricsState(
            status = HealthConnectionStatus.AVAILABLE_UNCONNECTED,
            errorNote = "Разрешите чтение шагов, пульса, сна и калорий из Health Connect",
          )
        }

        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        val startOfToday = LocalDate.now(zone).atStartOfDay(zone).toInstant()
        val sleepLookback = startOfToday.minus(Duration.ofHours(16))

        // 1. Steps today (aggregated)
        val stepsResponse =
          client.aggregate(
            AggregateRequest(
              metrics =
                setOf(
                  StepsRecord.COUNT_TOTAL,
                  ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL,
                  DistanceRecord.DISTANCE_TOTAL,
                ),
              timeRangeFilter = TimeRangeFilter.between(startOfToday, now),
            )
          )

        val stepsToday = stepsResponse[StepsRecord.COUNT_TOTAL] ?: 0L
        val activeKcal = stepsResponse[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories?.toLong() ?: 0L
        val distanceMeters = stepsResponse[DistanceRecord.DISTANCE_TOTAL]?.inMeters ?: 0.0

        // 2. Latest Heart Rate & Fitbit origin detection
        val hrRecords =
          client.readRecords(
            ReadRecordsRequest(
              recordType = HeartRateRecord::class,
              timeRangeFilter = TimeRangeFilter.between(startOfToday.minus(Duration.ofHours(24)), now),
            )
          ).records

        val allSamples = hrRecords.flatMap { it.samples }
        val latestHr = allSamples.maxByOrNull { it.time }?.beatsPerMinute
        val minHr = allSamples.minOfOrNull { it.beatsPerMinute }

        // 3. Sleep sessions from last night
        val sleepRecords =
          client.readRecords(
            ReadRecordsRequest(
              recordType = SleepSessionRecord::class,
              timeRangeFilter = TimeRangeFilter.between(sleepLookback, now),
            )
          ).records

        val sleepMinutes =
          sleepRecords.sumOf { Duration.between(it.startTime, it.endTime).toMinutes() }

        // Check if Fitbit wrote any of the records
        val origins =
          (hrRecords.map { it.metadata.dataOrigin.packageName } +
            sleepRecords.map { it.metadata.dataOrigin.packageName }) +
            stepsResponse.dataOrigins.map { it.packageName }

        val fitbitDetected = origins.any { it.contains("fitbit", ignoreCase = true) }
        val sourceLabel =
          if (fitbitDetected) "Fitbit · Health Connect" else "Google Health Connect"

        HealthMetricsState(
          status = HealthConnectionStatus.CONNECTED,
          stepsToday = stepsToday,
          stepsGoal = 10000L,
          latestHeartRateBpm = latestHr,
          restingHeartRateBpm = minHr,
          sleepMinutesLastNight = sleepMinutes,
          activeCaloriesKcal = activeKcal,
          distanceMeters = distanceMeters,
          fitbitSourceDetected = fitbitDetected,
          sourceAppLabel = sourceLabel,
          lastSyncedMillis = System.currentTimeMillis(),
          errorNote = null,
        )
      }.getOrElse { ex ->
        HealthMetricsState(
          status = HealthConnectionStatus.AVAILABLE_UNCONNECTED,
          errorNote = ex.localizedMessage ?: "Не удалось прочитать данные Health Connect",
        )
      }
    }

  fun openFitbitOrInstall() {
    val launch = context.packageManager.getLaunchIntentForPackage("com.fitbit.FitbitMobile")
    if (launch != null) {
      launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(launch)
    } else {
      val store =
        Intent(
          Intent.ACTION_VIEW,
          Uri.parse("https://play.google.com/store/apps/details?id=com.fitbit.FitbitMobile"),
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
      runCatching { context.startActivity(store) }
    }
  }

  fun openHealthConnectSettings() {
    val intent =
      Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    val opened = runCatching { context.startActivity(intent); true }.getOrDefault(false)
    if (!opened) {
      val fallback =
        Intent(
          Intent.ACTION_VIEW,
          Uri.parse("market://details?id=com.google.android.apps.healthdata"),
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
      runCatching { context.startActivity(fallback) }
    }
  }
}
