package com.example.services

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.PokeGameState
import com.example.data.model.TrainerNotification

object EvolutionNotificationHelper {
  private const val EVOLUTION_CHANNEL_ID = "soho_poke_evolution"
  private const val ACHIEVEMENT_CHANNEL_ID = "soho_poke_achievements"

  fun hasNotificationPermission(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }

  /**
   * Dispatches real Android push notifications for any newly created Evolution or Achievement notifications
   * between [previous] and [updated] states.
   */
  fun dispatchPendingSystemNotifications(
    context: Context,
    previous: PokeGameState,
    updated: PokeGameState,
  ) {
    val oldNotifIds = previous.notifications.asSequence().map { it.id }.toSet()
    val fresh = updated.notifications.filterNot { oldNotifIds.contains(it.id) }
    fresh.forEach { note ->
      when (note.kind) {
        "EVOLUTION" ->
          postEvolutionUnlockedNotification(
            context = context,
            title = note.title,
            message = note.message,
            dexNumber = note.dexNumber,
          )
        "ACHIEVEMENT" ->
          postAchievementUnlockedNotification(
            context = context,
            note = note,
          )
      }
    }
  }

  fun postEvolutionUnlockedNotification(
    context: Context,
    title: String,
    message: String,
    dexNumber: Int,
  ) {
    if (!hasNotificationPermission(context)) return
    postNotificationInternal(
      context = context,
      channelId = EVOLUTION_CHANNEL_ID,
      channelName = "Evolution Alerts",
      channelDesc = "24-hour companion evolution updates in Soho trainer",
      notificationId = 1000 + dexNumber,
      title = title,
      message = message,
      openTab = "evolution",
      requestCode = 1000 + dexNumber,
    )
  }

  fun postAchievementUnlockedNotification(
    context: Context,
    note: TrainerNotification,
  ) {
    if (!hasNotificationPermission(context)) return
    postNotificationInternal(
      context = context,
      channelId = ACHIEVEMENT_CHANNEL_ID,
      channelName = "Achievements & Rewards",
      channelDesc = "Push alerts for unlocked achievements, hats & Lv.99 in Soho trainer",
      notificationId = 2000 + (note.id.hashCode() and 0x7FFF),
      title = note.title,
      message = note.message,
      openTab = "activity",
      requestCode = 2000 + (note.id.hashCode() and 0x7FFF),
    )
  }

  private fun postNotificationInternal(
    context: Context,
    channelId: String,
    channelName: String,
    channelDesc: String,
    notificationId: Int,
    title: String,
    message: String,
    openTab: String,
    requestCode: Int,
  ) {
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val channel =
          NotificationChannel(
            channelId,
            channelName,
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description = channelDesc
          }
        nm?.createNotificationChannel(channel)
      }

      val tapIntent =
        Intent(context, MainActivity::class.java).apply {
          putExtra("open_tab", openTab)
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
      val pending =
        PendingIntent.getActivity(
          context,
          requestCode,
          tapIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

      val notification =
        NotificationCompat.Builder(context, channelId)
          .setSmallIcon(R.mipmap.ic_launcher)
          .setContentTitle(title)
          .setContentText(message)
          .setStyle(NotificationCompat.BigTextStyle().bigText(message))
          .setPriority(NotificationCompat.PRIORITY_HIGH)
          .setAutoCancel(true)
          .setContentIntent(pending)
          .build()

      NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
  }
}
