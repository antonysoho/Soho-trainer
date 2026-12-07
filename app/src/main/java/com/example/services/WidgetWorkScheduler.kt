package com.example.services

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.PixelWidgetsApp
import com.example.data.local.WidgetSuiteRepository
import com.example.data.model.PokeGameCatalog
import com.example.data.model.WeatherCondition
import com.example.widgets.WidgetUpdateCoordinator
import java.util.concurrent.TimeUnit

class WidgetTelemetrySyncWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
  override suspend fun doWork(): Result {
    val repo = WidgetSuiteRepository(applicationContext)
    val weatherService = WeatherService(applicationContext)
    val spriteService = PokemonSpriteService(applicationContext)

    // Pre-cache a batch of wild stage-1 sprites so spawns never show fallback graphics
    spriteService.precacheStage1Batch(10)
    val cachedPool = spriteService.cachedStage1DexPool()

    val beforeState = repo.getPokeGameState()
    val refreshedWeather = weatherService.refreshWeather(beforeState.weather)
    val isMusicPlaying = PixelWidgetsApp.isDeviceMusicPlaying(applicationContext)
    val battery = DeviceBatteryReader(applicationContext).readPhoneBattery()

    val updatedPoke =
      repo.updatePokeGame { cur ->
        var next = cur.copy(weather = refreshedWeather)
        next = PokeGameCatalog.maybeAutoSpawn(next, cachedDexPool = cachedPool)

        val cond =
          PokeGameCatalog.evaluateCondition(
            state = next,
            batteryPercent = battery.percent,
            isCharging = battery.isCharging,
            phoneTempCelsius = battery.tempCelsius,
            isMusicPlaying = isMusicPlaying,
          )
        if (isMusicPlaying) {
          next = next.copy(musicDanceSeenCount = next.musicDanceSeenCount + 1)
        }
        if (cond.isNightSleep || cond.isColdWeather || refreshedWeather.condition != WeatherCondition.CLOUDY) {
          next = next.copy(weatherReactionSeenCount = next.weatherReactionSeenCount + 1)
        }
        PokeGameCatalog.evaluateAchievements(next)
      }

    // Guarantee active sprite is downloaded even if newly spawned
    val spriteTarget = updatedPoke.wildSpawnDexNumber ?: updatedPoke.screensaverDexNumber
    spriteService.ensureSpriteCached(spriteTarget)
    updatedPoke.pendingEvolutionRevealDex?.let { spriteService.ensureSpriteCached(it) }

    // Fire system notification for newly unlocked 24h evolutions
    val oldNotifIds = beforeState.notifications.map { it.id }.toSet()
    updatedPoke.notifications
      .filter { it.kind == "EVOLUTION" && !oldNotifIds.contains(it.id) }
      .forEach { note ->
        EvolutionNotificationHelper.postEvolutionUnlockedNotification(
          context = applicationContext,
          title = note.title,
          message = note.message,
          dexNumber = note.dexNumber,
        )
      }

    WidgetUpdateCoordinator.updatePokeWidget(applicationContext)
    return Result.success()
  }
}

object WidgetWorkScheduler {
  private const val TELEMETRY_SYNC_WORK = "soho_poke_telemetry_sync"

  fun ensureTelemetrySync(context: Context) {
    val request =
      PeriodicWorkRequestBuilder<WidgetTelemetrySyncWorker>(15L, TimeUnit.MINUTES)
        .build()
    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
      TELEMETRY_SYNC_WORK,
      ExistingPeriodicWorkPolicy.KEEP,
      request,
    )
  }
}
