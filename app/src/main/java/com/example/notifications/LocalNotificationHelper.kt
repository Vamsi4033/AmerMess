package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.amarmess.app.R
import com.example.MainActivity

object LocalNotificationHelper {
  const val CHANNEL_ID = "amarmess_updates"
  const val CHANNEL_NAME = "AmarMess"
  private const val CHANNEL_DESCRIPTION = "মেসের বাজার, মিল, জমা, হিসাব ও নোটিশ আপডেট"
  private const val PREFS_NAME = "amarmess_notif_prefs"
  private const val KEY_ASKED_THIS_LOGIN = "notif_asked_this_login"

  fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      val existing = manager.getNotificationChannel(CHANNEL_ID)
      if (existing != null) return
      val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
      val channel = NotificationChannel(
        CHANNEL_ID,
        CHANNEL_NAME,
        NotificationManager.IMPORTANCE_DEFAULT,
      ).apply {
        description = CHANNEL_DESCRIPTION
        enableVibration(true)
        setSound(soundUri, null)
      }
      manager.createNotificationChannel(channel)
    }
  }

  fun hasPostNotificationPermission(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
  }

  fun shouldShowPermissionDialog(
    context: Context,
    isAuthenticated: Boolean,
  ): Boolean {
    if (!isAuthenticated) return false
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
    if (hasPostNotificationPermission(context)) return false
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return !prefs.getBoolean(KEY_ASKED_THIS_LOGIN, false)
  }

  fun markPermissionPromptShownForLogin(context: Context) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_ASKED_THIS_LOGIN, true)
      .apply()
  }

  fun resetPermissionPromptOnLogout(context: Context) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_ASKED_THIS_LOGIN, false)
      .apply()
  }

  private fun readKey(messId: String, uid: String): String =
    "read_ids_${messId.trim()}_${uid.trim()}"

  fun getReadNotificationIds(context: Context, messId: String, uid: String): Set<String> {
    if (messId.isBlank() || uid.isBlank()) return emptySet()
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs.getStringSet(readKey(messId, uid), emptySet())?.toSet().orEmpty()
  }

  fun saveReadNotificationIds(
    context: Context,
    messId: String,
    uid: String,
    ids: Set<String>,
  ) {
    if (messId.isBlank() || uid.isBlank()) return
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putStringSet(readKey(messId, uid), ids.take(500).toSet())
      .apply()
  }

  @SuppressLint("MissingPermission")
  fun showInAppBannerNotification(
    context: Context,
    notificationId: String,
    title: String,
    body: String,
  ) {
    createNotificationChannel(context)
    if (!hasPostNotificationPermission(context)) return

    val launchIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      notificationId.hashCode(),
      launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    val builder = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_notification_bell)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setSound(soundUri)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)

    try {
      NotificationManagerCompat.from(context).notify(notificationId.hashCode(), builder.build())
    } catch (_: SecurityException) {
      // Permission revoked concurrently — fail quietly without disrupting the app
    }
  }
}
