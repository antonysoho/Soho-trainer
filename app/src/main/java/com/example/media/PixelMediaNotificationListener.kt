package com.example.media

import android.content.ComponentName
import android.content.Context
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

  override fun onListenerConnected() {
    super.onListenerConnected()
    scope.launch {
      MediaControlBridge(applicationContext).syncActiveMediaSession()
    }
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    super.onNotificationPosted(sbn)
    if (sbn?.packageName == "com.spotify.music" || sbn?.notification?.extras?.containsKey("android.mediaSession") == true) {
      scope.launch {
        MediaControlBridge(applicationContext).syncActiveMediaSession()
      }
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
