package com.example.services

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import com.example.PixelWidgetsApp
import com.example.data.model.AppLanguage

data class MusicSnapshot(
  val isPlaying: Boolean,
  val trackTitle: String,
  val artistName: String,
  val hasKnownTrack: Boolean = false,
  val hasTrackAccess: Boolean = false,
)

object MusicPlayerHelper {
  private const val PREFS_NAME = "soho_music_cache"
  private const val KEY_TITLE = "last_track_title"
  private const val KEY_ARTIST = "last_artist_name"

  @Volatile
  private var lastTrackTitle: String = ""

  @Volatile
  private var lastArtistName: String = ""

  @Volatile
  private var lastReportedPlaying: Boolean? = null

  fun updateFromBroadcast(intent: Intent, context: Context? = null) {
    val track =
      intent.getStringExtra("track")
        ?: intent.getStringExtra("title")
        ?: intent.getStringExtra("android.media.metadata.TITLE")
    val artist =
      intent.getStringExtra("artist")
        ?: intent.getStringExtra("android.media.metadata.ARTIST")

    val playing =
      when {
        intent.hasExtra("playing") -> intent.getBooleanExtra("playing", false)
        intent.hasExtra("playstate") -> intent.getBooleanExtra("playstate", false)
        else -> null
      }

    if (!track.isNullOrBlank()) {
      lastTrackTitle = track.trim()
      context?.let { persistCache(it, lastTrackTitle, lastArtistName) }
    }
    if (!artist.isNullOrBlank()) {
      lastArtistName = artist.trim()
      context?.let { persistCache(it, lastTrackTitle, lastArtistName) }
    }
    if (playing != null) {
      lastReportedPlaying = playing
    }
  }

  fun updateTrackMetadata(
    context: Context,
    title: String,
    artist: String,
    isPlaying: Boolean,
  ) {
    if (title.isNotBlank()) {
      lastTrackTitle = title.trim()
    }
    if (artist.isNotBlank()) {
      lastArtistName = artist.trim()
    }
    lastReportedPlaying = isPlaying
    persistCache(context, lastTrackTitle, lastArtistName)
  }

  fun isTrackAccessGranted(context: Context): Boolean =
    runCatching {
      val component = ComponentName(context, SohoMediaListenerService::class.java)
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
      if (nm != null && nm.isNotificationListenerAccessGranted(component)) {
        return@runCatching true
      }
      val enabled =
        Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
          .orEmpty()
      enabled.contains(context.packageName)
    }.getOrDefault(false)

  fun isAudioActive(context: Context): Boolean =
    PixelWidgetsApp.isDeviceMusicPlaying(context)

  fun readSnapshot(context: Context, lang: AppLanguage = AppLanguage.RU): MusicSnapshot {
    loadCacheIfEmpty(context)
    val trackAccess = isTrackAccessGranted(context)
    var sessionPlaying = false

    if (trackAccess) {
      runCatching {
        val mgr = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        val component = ComponentName(context, SohoMediaListenerService::class.java)
        val sessions = mgr?.getActiveSessions(component).orEmpty()
        val best =
          sessions.firstOrNull {
            val st = it.playbackState?.state
            st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING
          } ?: sessions.firstOrNull { !SohoMediaListenerService.extractTitle(it.metadata).isNullOrBlank() }

        if (best != null) {
          val st = best.playbackState?.state
          sessionPlaying = st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING
          val metaTitle = SohoMediaListenerService.extractTitle(best.metadata)
          val metaArtist = SohoMediaListenerService.extractArtist(best.metadata)
          if (!metaTitle.isNullOrBlank()) {
            lastTrackTitle = metaTitle.trim()
            lastArtistName = metaArtist?.trim().orEmpty()
            persistCache(context, lastTrackTitle, lastArtistName)
          }
          lastReportedPlaying = sessionPlaying
        }
      }
    }

    val audioActive = isAudioActive(context)
    val active = sessionPlaying || audioActive
    val knownTrack = lastTrackTitle.isNotBlank()

    val title =
      when {
        knownTrack -> lastTrackTitle
        active -> if (lang == AppLanguage.RU) "Сейчас играет трек" else "Playing track"
        else -> if (lang == AppLanguage.RU) "Плеер на паузе" else "Player paused"
      }
    val artist =
      when {
        lastArtistName.isNotBlank() -> lastArtistName
        !trackAccess ->
          if (lang == AppLanguage.RU) "Вкл. названия треков →" else "Enable track titles →"
        active -> if (lang == AppLanguage.RU) "Напарник в ритме ♪" else "Partner in rhythm ♪"
        else -> if (lang == AppLanguage.RU) "Нажмите ▶ для музыки" else "Tap ▶ to play music"
      }

    return MusicSnapshot(
      isPlaying = active,
      trackTitle = title,
      artistName = artist,
      hasKnownTrack = knownTrack,
      hasTrackAccess = trackAccess,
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

  fun openTrackAccessSettings(context: Context) {
    val launched =
      runCatching {
        context.startActivity(
          Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
          }
        )
        true
      }.getOrDefault(false)
    if (!launched) {
      runCatching {
        context.startActivity(
          Intent(Settings.ACTION_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
          }
        )
      }
    }
  }

  private fun persistCache(context: Context, title: String, artist: String) {
    runCatching {
      context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_TITLE, title)
        .putString(KEY_ARTIST, artist)
        .apply()
    }
  }

  private fun loadCacheIfEmpty(context: Context) {
    if (lastTrackTitle.isNotBlank()) return
    runCatching {
      val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      val cachedTitle = prefs.getString(KEY_TITLE, "").orEmpty()
      val cachedArtist = prefs.getString(KEY_ARTIST, "").orEmpty()
      if (cachedTitle.isNotBlank()) lastTrackTitle = cachedTitle
      if (cachedArtist.isNotBlank() && lastArtistName.isBlank()) lastArtistName = cachedArtist
    }
  }
}
