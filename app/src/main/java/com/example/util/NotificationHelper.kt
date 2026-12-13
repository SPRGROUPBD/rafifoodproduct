package com.example.util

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
import com.example.model.PushNotificationItem

object NotificationHelper {
  const val CHANNEL_ID = "rafi_food_push"
  private const val CHANNEL_NAME = "RAFI FOOD Broadcasts"
  private const val CHANNEL_DESC = "Important announcements and push notifications from Admin"

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel =
          NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH).apply {
            description = CHANNEL_DESC
            enableVibration(true)
          }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
      PackageManager.PERMISSION_GRANTED
  }

  fun showPushNotification(context: Context, item: PushNotificationItem) {
    if (!hasNotificationPermission(context)) return
    ensureChannel(context)

    val intent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        item.id.hashCode(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val prefix = if (item.priority.equals("Urgent", ignoreCase = true)) "[URGENT] " else ""
    val builder =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle("$prefix${item.title.ifBlank { "RAFI FOOD Alert" }}")
        .setContentText(item.message)
        .setStyle(NotificationCompat.BigTextStyle().bigText(item.message))
        .setPriority(
          if (item.priority.equals("Urgent", ignoreCase = true)) {
            NotificationCompat.PRIORITY_HIGH
          } else {
            NotificationCompat.PRIORITY_DEFAULT
          }
        )
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)

    runCatching {
      NotificationManagerCompat.from(context).notify(item.id.hashCode(), builder.build())
    }
  }
}
