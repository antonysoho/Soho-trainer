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
      val published = publishFromControllers(current)
      if (!published) {
        scanActiveMediaNotifications()
      }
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
    if (!isMediaNotification(notif)) return

    // Prefer MediaSession metadata if available, fall back to notification extras
    val refreshed = refreshActiveMediaSessions()
    if (!refreshed) {
      publishFromNotification(notif)
    }
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    val notif = sbn?.notification ?: return
    if (isMediaNotification(notif)) {
      refreshActiveMediaSessions()
    }
  }

  private fun isMediaNotification(notif: Notification): Boolean {
    val template = notif.extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
    return notif.category == Notification.CATEGORY_TRANSPORT ||
      notif.extras.containsKey(Notification.EXTRA_MEDIA_SESSION) ||
      template.contains("MediaStyle", ignoreCase = true)
  }

  private fun scanActiveMediaNotifications() {
    val active = runCatching { activeNotifications }.getOrNull().orEmpty()
    for (sbn in active) {
      val notif = sbn.notification ?: continue
      if (isMediaNotification(notif) && publishFromNotification(notif)) {
        break
      }
    }
  }

  private fun publishFromNotification(notif: Notification): Boolean {
    val extras = notif.extras ?: return false
    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
    val artist = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
    if (title.isEmpty()) return false
    MusicPlayerHelper.updateTrackMetadata(
      context = applicationContext,
      title = title,
      artist = artist,
      isPlaying = MusicPlayerHelper.isAudioActive(applicationContext),
    )
    pushWidgets()
    return true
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
            val mgr = sessionManager ?: (getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager)
            val component = ComponentName(this@SohoMediaListenerService, SohoMediaListenerService::class.java)
            val latest = runCatching { mgr?.getActiveSessions(component) }.getOrNull().orEmpty().ifEmpty { listOf(controller) }
            if (!publishFromControllers(latest)) {
              scanActiveMediaNotifications()
            }
          }

          override fun onPlaybackStateChanged(state: PlaybackState?) {
            val mgr = sessionManager ?: (getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager)
            val component = ComponentName(this@SohoMediaListenerService, SohoMediaListenerService::class.java)
            val latest = runCatching { mgr?.getActiveSessions(component) }.getOrNull().orEmpty().ifEmpty { listOf(controller) }
            if (!publishFromControllers(latest)) {
              scanActiveMediaNotifications()
            }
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
      controllers.firstOrNull {
        val st = it.playbackState?.state
        st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING
      } ?: controllers.firstOrNull { !extractTitle(it.metadata).isNullOrBlank() }
        ?: return false

    val title = extractTitle(best.metadata).orEmpty()
    val artist = extractArtist(best.metadata).orEmpty()
    val st = best.playbackState?.state
    val playing = st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING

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
