package com.example.services

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.WidgetSuiteRepository
import com.example.data.model.PokeGameCatalog
import com.example.data.model.RotationInterval
import com.example.widgets.WidgetUpdateCoordinator
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class PhotoRotationWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
  override suspend fun doWork(): Result {
    val repo = WidgetSuiteRepository(applicationContext)
    val syncService = PhotoCloudSyncService(applicationContext)
    val current = repo.getPhotoFrameState()
    if (current.photos.isEmpty()) return Result.success()

    // Refresh any cloud-linked images periodically
    val refreshedCount = syncService.refreshCloudPhotos(current.photos)

    repo.updatePhotoFrame { state ->
      if (state.photos.isEmpty()) return@updatePhotoFrame state
      val nextIdx =
        if (state.shuffle && state.photos.size > 1) {
          val candidates = state.photos.indices.filter { it != state.currentIndex }
          candidates[Random.nextInt(candidates.size)]
        } else {
          (state.currentIndex + 1) % state.photos.size
        }
      state.copy(
        currentIndex = nextIdx,
        lastRotatedAt = System.currentTimeMillis(),
        cloudSyncStatus = if (refreshedCount > 0) "Облако синхр. ($refreshedCount)" else state.cloudSyncStatus,
      )
    }
    WidgetUpdateCoordinator.updatePhotoFrameWidget(applicationContext)
    return Result.success()
  }
}

class WidgetTelemetrySyncWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
  override suspend fun doWork(): Result {
    val repo = WidgetSuiteRepository(applicationContext)

    // 1. Battery refresh
    val batterySnapshot = DeviceBatteryReader(applicationContext).readAllDevices()
    repo.mergeBatteryDevices(
      freshDevices = batterySnapshot.devices,
      bluetoothGranted = batterySnapshot.bluetoothGranted,
      phoneTempCelsius = batterySnapshot.phoneTempCelsius,
    )

    // 2. Health Connect refresh
    val healthSnapshot = HealthConnectBridge(applicationContext).readFitbitAndHealthMetrics()
    repo.updateHealthMetrics { healthSnapshot }

    // 3. Media session refresh
    MediaControlBridge(applicationContext).syncActiveMediaSession()

    // 4. Gentle Pokeball supply recharge every sync if running low
    val poke = repo.getPokeGameState()
    if (poke.pokeballs < 5) {
      repo.updatePokeGame { PokeGameCatalog.claimSupplyDrop(it) }
    }

    WidgetUpdateCoordinator.updateAllWidgets(applicationContext)
    return Result.success()
  }
}

object WidgetWorkScheduler {
  private const val PHOTO_ROTATION_WORK = "pixel_widgets_photo_rotation"
  private const val TELEMETRY_SYNC_WORK = "pixel_widgets_telemetry_sync"

  fun schedulePhotoRotation(context: Context, interval: RotationInterval) {
    val wm = WorkManager.getInstance(context)
    if (interval == RotationInterval.MANUAL || interval.minutes <= 0L) {
      wm.cancelUniqueWork(PHOTO_ROTATION_WORK)
      return
    }
    val minutes = interval.minutes.coerceAtLeast(15L)
    val request =
      PeriodicWorkRequestBuilder<PhotoRotationWorker>(minutes, TimeUnit.MINUTES)
        .build()
    wm.enqueueUniquePeriodicWork(
      PHOTO_ROTATION_WORK,
      ExistingPeriodicWorkPolicy.UPDATE,
      request,
    )
  }

  fun ensureTelemetrySync(context: Context) {
    val request =
      PeriodicWorkRequestBuilder<WidgetTelemetrySyncWorker>(30L, TimeUnit.MINUTES)
        .build()
    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
      TELEMETRY_SYNC_WORK,
      ExistingPeriodicWorkPolicy.KEEP,
      request,
    )
  }
}
