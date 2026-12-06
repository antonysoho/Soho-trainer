package com.example.services

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.WidgetSuiteRepository
import com.example.data.model.PokeGameCatalog
import com.example.widgets.WidgetUpdateCoordinator
import java.util.concurrent.TimeUnit

class WidgetTelemetrySyncWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
  override suspend fun doWork(): Result {
    val repo = WidgetSuiteRepository(applicationContext)
    val weatherService = WeatherService(applicationContext)

    val currentWeather = repo.getPokeGameState().weather
    val refreshedWeather = weatherService.refreshWeather(currentWeather)

    val beforeState = repo.getPokeGameState()
    val updatedPoke =
      repo.updatePokeGame { cur ->
        val withWeather = cur.copy(weather = refreshedWeather)
        PokeGameCatalog.maybeAutoSpawn(withWeather)
      }

    // Fire system notification for newly unlocked 24h evolutions!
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

    val spriteTarget = updatedPoke.wildSpawnDexNumber ?: updatedPoke.screensaverDexNumber
    val spriteService = PokemonSpriteService(applicationContext)
    spriteService.ensureSpriteCached(spriteTarget)
    updatedPoke.pendingEvolutionRevealDex?.let { spriteService.ensureSpriteCached(it) }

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
