package com.example.media

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.services.MediaControlBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PixelMediaNotificationListener : NotificationListenerService() {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var sessionManager: MediaSessionManager? = null
  private var currentController: MediaController? = null

  private val controllerCallback =
    object : MediaController.Callback() {
      override fun onMetadataChanged(metadata: MediaMetadata?) {
        scope.launch {
          MediaControlBridge(applicationContext).syncFromController(currentController)
        }
      }

      override fun onPlaybackStateChanged(state: PlaybackState?) {
        scope.launch {
          MediaControlBridge(applicationContext).syncFromController(currentController)
        }
      }

      override fun onSessionDestroyed() {
        currentController = null
        scope.launch {
          MediaControlBridge(applicationContext).syncActiveMediaSession()
        }
      }
    }

  private val activeSessionsListener =
    MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
      attachToBestController(controllers.orEmpty())
    }

  override fun onListenerConnected() {
    super.onListenerConnected()
    val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
    sessionManager = msm
    val component = ComponentName(this, PixelMediaNotificationListener::class.java)
    runCatching {
      msm?.addOnActiveSessionsChangedListener(activeSessionsListener, component)
      val initial = msm?.getActiveSessions(component).orEmpty()
      attachToBestController(initial)
    }
  }

  override fun onListenerDisconnected() {
    super.onListenerDisconnected()
    runCatching {
      currentController?.unregisterCallback(controllerCallback)
      sessionManager?.removeOnActiveSessionsChangedListener(activeSessionsListener)
    }
    currentController = null
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    super.onNotificationPosted(sbn)
    val pkg = sbn?.packageName ?: ""
    val isMedia =
      pkg == "com.spotify.music" ||
        sbn?.notification?.category == android.app.Notification.CATEGORY_TRANSPORT ||
        sbn?.notification?.extras?.containsKey("android.mediaSession") == true
    if (isMedia) {
      refreshSessionsNow()
    }
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    super.onNotificationRemoved(sbn)
    if (sbn?.packageName == "com.spotify.music" ||
      sbn?.notification?.category == android.app.Notification.CATEGORY_TRANSPORT
    ) {
      refreshSessionsNow()
    }
  }

  private fun refreshSessionsNow() {
    val component = ComponentName(this, PixelMediaNotificationListener::class.java)
    runCatching {
      val list = sessionManager?.getActiveSessions(component).orEmpty()
      attachToBestController(list)
    }
  }

  private fun attachToBestController(controllers: List<MediaController>) {
    val best =
      controllers.firstOrNull { it.packageName == "com.spotify.music" }
        ?: controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
        ?: controllers.firstOrNull()

    if (currentController?.sessionToken != best?.sessionToken) {
      runCatching { currentController?.unregisterCallback(controllerCallback) }
      currentController = best
      runCatching { best?.registerCallback(controllerCallback) }
    }

    scope.launch {
      MediaControlBridge(applicationContext).syncFromController(best)
    }
  }

  companion object {
    fun isEnabled(context: Context): Boolean {
      val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
      val component = ComponentName(context, PixelMediaNotificationListener::class.java).flattenToString()
      return flat?.contains(component) == true
    }
  }
}
