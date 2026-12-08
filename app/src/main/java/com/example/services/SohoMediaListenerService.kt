package com.example.services

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.widgets.WidgetUpdateCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Listens to active Android MediaSessions and media transport notifications so the
 * Soho Music widget always broadcasts the currently playing song title & artist.
 */
class SohoMediaListenerService : NotificationListenerService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var sessionManager: MediaSessionManager? = null
  private val registeredControllers = mutableListOf<Pair<MediaController, MediaController.Callback>>()

  private val sessionsListener =
    MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
      bindControllers(controllers.orEmpty())
      publishFromControllers(controllers.orEmpty())
    }

  override fun onListenerConnected() {
    super.onListenerConnected()
    runCatching {
      val mgr = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return@runCatching
      sessionManager = mgr
      val component = ComponentName(this, SohoMediaListenerService::class.java)
      mgr.addOnActiveSessionsChangedListener(sessionsListener, component)
      val current = mgr.getActiveSessions(component)
      bindControllers(current)
      publishFromControllers(current)
    }
  }

  override fun onListenerDisconnected() {
    clearControllers()
    runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
    sessionManager = null
    super.onListenerDisconnected()
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    val notif = sbn?.notification ?: return
    val isTransport =
      notif.category == Notification.CATEGORY_TRANSPORT ||
        notif.extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
    if (!isTransport) return

    // Prefer MediaSession metadata if available, fall back to notification extras
    val refreshed = refreshActiveMediaSessions()
    if (!refreshed) {
      val extras = notif.extras
      val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
      val artist = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
      if (title.isNotEmpty()) {
        MusicPlayerHelper.updateTrackMetadata(
          context = applicationContext,
          title = title,
          artist = artist,
          isPlaying = MusicPlayerHelper.isAudioActive(applicationContext),
        )
        pushWidgets()
      }
    }
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    val notif = sbn?.notification ?: return
    if (notif.category == Notification.CATEGORY_TRANSPORT || notif.extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) {
      refreshActiveMediaSessions()
    }
  }

  private fun refreshActiveMediaSessions(): Boolean {
    val mgr = sessionManager ?: (getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager) ?: return false
    val component = ComponentName(this, SohoMediaListenerService::class.java)
    val list = runCatching { mgr.getActiveSessions(component) }.getOrNull().orEmpty()
    bindControllers(list)
    return publishFromControllers(list)
  }

  private fun bindControllers(controllers: List<MediaController>) {
    clearControllers()
    controllers.forEach { controller ->
      val cb =
        object : MediaController.Callback() {
          override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishFromControllers(controllers)
          }

          override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishFromControllers(controllers)
          }
        }
      runCatching {
        controller.registerCallback(cb)
        registeredControllers.add(controller to cb)
      }
    }
  }

  private fun clearControllers() {
    registeredControllers.forEach { (controller, cb) ->
      runCatching { controller.unregisterCallback(cb) }
    }
    registeredControllers.clear()
  }

  private fun publishFromControllers(controllers: List<MediaController>): Boolean {
    val best =
      controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
        ?: controllers.firstOrNull { !extractTitle(it.metadata).isNullOrBlank() }
        ?: return false

    val title = extractTitle(best.metadata).orEmpty()
    val artist = extractArtist(best.metadata).orEmpty()
    val playing = best.playbackState?.state == PlaybackState.STATE_PLAYING

    if (title.isNotBlank() || playing) {
      MusicPlayerHelper.updateTrackMetadata(
        context = applicationContext,
        title = title,
        artist = artist,
        isPlaying = playing,
      )
      pushWidgets()
      return title.isNotBlank()
    }
    return false
  }

  private fun pushWidgets() {
    serviceScope.launch {
      WidgetUpdateCoordinator.updateMusicWidget(applicationContext)
      WidgetUpdateCoordinator.updatePokeWidget(applicationContext)
    }
  }

  companion object {
    fun extractTitle(meta: MediaMetadata?): String? {
      if (meta == null) return null
      return meta.getString(MediaMetadata.METADATA_KEY_TITLE)
        ?: meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
    }

    fun extractArtist(meta: MediaMetadata?): String? {
      if (meta == null) return null
      return meta.getString(MediaMetadata.METADATA_KEY_ARTIST)
        ?: meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
        ?: meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
    }
  }
}
