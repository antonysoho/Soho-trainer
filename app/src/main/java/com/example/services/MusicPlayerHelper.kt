package com.example.services

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent
import com.example.PixelWidgetsApp

data class MusicSnapshot(
  val isPlaying: Boolean,
  val trackTitle: String,
  val artistName: String,
)

object MusicPlayerHelper {
  @Volatile
  private var lastTrackTitle: String = ""

  @Volatile
  private var lastArtistName: String = ""

  @Volatile
  private var lastReportedPlaying: Boolean? = null

  fun updateFromBroadcast(intent: Intent) {
    val track =
      intent.getStringExtra("track")
        ?: intent.getStringExtra("title")
        ?: intent.getStringExtra("android.media.metadata.TITLE")
    val artist =
      intent.getStringExtra("artist")
        ?: intent.getStringExtra("android.media.metadata.ARTIST")

    if (!track.isNullOrBlank()) {
      lastTrackTitle = track
    }
    if (!artist.isNullOrBlank()) {
      lastArtistName = artist
    }
    if (intent.hasExtra("playing")) {
      lastReportedPlaying = intent.getBooleanExtra("playing", false)
    } else if (intent.hasExtra("playstate")) {
      lastReportedPlaying = intent.getBooleanExtra("playstate", false)
    }
  }

  fun readSnapshot(context: Context): MusicSnapshot {
    val active = PixelWidgetsApp.isDeviceMusicPlaying(context) || (lastReportedPlaying == true && PixelWidgetsApp.isDeviceMusicPlaying(context))
    val title =
      when {
        lastTrackTitle.isNotBlank() -> lastTrackTitle
        active -> "Сейчас играет трек"
        else -> "Плеер на паузе"
      }
    val artist =
      when {
        lastArtistName.isNotBlank() -> lastArtistName
        active -> "Напарник в ритме ♪"
        else -> "Нажмите ▶ для музыки"
      }
    return MusicSnapshot(
      isPlaying = active,
      trackTitle = title,
      artistName = artist,
    )
  }

  fun sendMediaKey(context: Context, keyCode: Int) {
    runCatching {
      val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return@runCatching
      val eventTime = SystemClock.uptimeMillis()
      am.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0))
      am.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime + 20L, KeyEvent.ACTION_UP, keyCode, 0))
    }
  }

  fun openSystemMusicApp(context: Context) {
    runCatching {
      val intent =
        Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
      context.startActivity(intent)
    }
  }
}
