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

object EvolutionNotificationHelper {
  private const val CHANNEL_ID = "soho_poke_evolution"

  fun hasNotificationPermission(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }

  fun postEvolutionUnlockedNotification(
    context: Context,
    title: String,
    message: String,
    dexNumber: Int,
  ) {
    if (!hasNotificationPermission(context)) return
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            "Эволюция покемонов",
            NotificationManager.IMPORTANCE_DEFAULT,
          ).apply {
            description = "Уведомления о завершении 24-часовой эволюции в Soho pokemon trainer"
          }
        nm?.createNotificationChannel(channel)
      }

      val tapIntent =
        Intent(context, MainActivity::class.java).apply {
          putExtra("open_tab", "evolution")
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
      val pending =
        PendingIntent.getActivity(
          context,
          dexNumber,
          tapIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

      val notification =
        NotificationCompat.Builder(context, CHANNEL_ID)
          .setSmallIcon(R.mipmap.ic_launcher)
          .setContentTitle(title)
          .setContentText(message)
          .setStyle(NotificationCompat.BigTextStyle().bigText(message))
          .setAutoCancel(true)
          .setContentIntent(pending)
          .build()

      NotificationManagerCompat.from(context).notify(1000 + dexNumber, notification)
    }
  }
}
