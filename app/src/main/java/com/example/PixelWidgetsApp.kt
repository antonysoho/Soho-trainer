package com.example

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.core.content.ContextCompat
import androidx.work.Configuration
import androidx.work.WorkManager
import com.example.data.local.WidgetSuiteRepository
import com.example.data.model.PokeGameCatalog
import com.example.services.EvolutionNotificationHelper
import com.example.services.MusicPlayerHelper
import com.example.services.PokemonSpriteService
import com.example.services.WidgetWorkScheduler
import com.example.widgets.WidgetUpdateCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PixelWidgetsApp : Application(), Configuration.Provider {
  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val screenAndPowerReceiver =
    object : BroadcastReceiver() {
      override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action.contains("music", ignoreCase = true) ||
          action.contains("spotify", ignoreCase = true) ||
          action.contains("player", ignoreCase = true) ||
          action.contains("audio", ignoreCase = true)
        ) {
          MusicPlayerHelper.updateFromBroadcast(intent, context)
        }
        val pending = goAsync()
        appScope.launch {
          runCatching {
            val repo = WidgetSuiteRepository(context)
            val spriteService = PokemonSpriteService(context)
            when (action) {
              Intent.ACTION_SCREEN_OFF -> {
                repo.markScreenOff()
              }
              Intent.ACTION_USER_PRESENT, Intent.ACTION_SCREEN_ON -> {
                val beforeScreen = repo.getPokeGameState()
                val afterScreenOn = repo.markScreenOn()
                EvolutionNotificationHelper.dispatchPendingSystemNotifications(context, beforeScreen, afterScreenOn)
                val cachedPool = spriteService.cachedStage1DexPool()
                val updated =
                  repo.updatePokeGame { cur ->
                    PokeGameCatalog.maybeAutoSpawn(cur, cachedDexPool = cachedPool)
                  }
                EvolutionNotificationHelper.dispatchPendingSystemNotifications(context, afterScreenOn, updated)
                updated.wildSpawnDexNumber?.let { spriteService.ensureSpriteCached(it) }
                spriteService.ensureSpriteCached(updated.screensaverDexNumber)
                WidgetUpdateCoordinator.updateAllWidgets(context)
              }
              Intent.ACTION_POWER_CONNECTED, Intent.ACTION_POWER_DISCONNECTED -> {
                WidgetUpdateCoordinator.updateAllWidgets(context)
              }
              else -> {
                WidgetUpdateCoordinator.updateAllWidgets(context)
              }
            }
          }
          pending.finish()
        }
      }
    }

  override val workManagerConfiguration: Configuration
    get() = Configuration.Builder().build()

  override fun onCreate() {
    super.onCreate()
    registerSystemTelemetryReceiver()
    appScope.launch {
      runCatching {
        if (!WorkManager.isInitialized()) {
          WorkManager.initialize(this@PixelWidgetsApp, workManagerConfiguration)
        }
        val spriteService = PokemonSpriteService(this@PixelWidgetsApp)
        spriteService.ensureSpriteCached(1) // Guarantee Bulbasaur starter sprite is ready immediately
        spriteService.precacheStage1Batch(16)
        WidgetWorkScheduler.ensureTelemetrySync(this@PixelWidgetsApp)
      }
    }
  }

  private fun registerSystemTelemetryReceiver() {
    val filter =
      IntentFilter().apply {
        addAction(Intent.ACTION_SCREEN_OFF)
        addAction(Intent.ACTION_SCREEN_ON)
        addAction(Intent.ACTION_USER_PRESENT)
        addAction(Intent.ACTION_POWER_CONNECTED)
        addAction(Intent.ACTION_POWER_DISCONNECTED)
        addAction("com.android.music.metachanged")
        addAction("com.android.music.playstatechanged")
        addAction("com.spotify.music.metadatachanged")
        addAction("com.spotify.music.playbackstatechanged")
        addAction("com.miui.player.metachanged")
        addAction("com.miui.player.playstatechanged")
        addAction("com.samsung.android.app.music.metachanged")
        addAction("com.samsung.android.app.music.playstatechanged")
        addAction("ru.yandex.music.action.METADATA_CHANGED")
        addAction("com.apple.android.music.metachanged")
        addAction("com.maxmpz.audioplayer.TRACK_CHANGED")
        addAction("com.vkontakte.android.music.metachanged")
      }
    ContextCompat.registerReceiver(
      this,
      screenAndPowerReceiver,
      filter,
      ContextCompat.RECEIVER_EXPORTED,
    )
  }

  companion object {
    fun isDeviceMusicPlaying(context: Context): Boolean =
      runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        am?.isMusicActive == true
      }.getOrDefault(false)
  }
}
