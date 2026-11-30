package com.seeless.ai.speech.clipboard

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.seeless.ai.speech.MainActivity

/**
 * User-mediated clipboard capture when background getPrimaryClip is blocked
 * (Android 10+ / 16: no input focus → null clip).
 */
object ClipboardCaptureNotifier {
    const val CHANNEL_ID = "seeless_clipboard"
    const val NOTIFICATION_ID = 71
    const val ACTION_CAPTURE_CLIPBOARD = "com.seeless.ai.speech.ACTION_CAPTURE_CLIPBOARD"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Clipboard",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Notify when new clipboard text is available for SeeLess"
            },
        )
    }

    fun showClipAvailable(context: Context) {
        ensureChannel(context)
        val app = context.applicationContext
        val intent = Intent(app, MainActivity::class.java).apply {
            action = ACTION_CAPTURE_CLIPBOARD
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            app,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(app, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setContentTitle("New clipboard text")
            .setContentText("Tap to use in SeeLess")
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            NotificationManagerCompat.from(app).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
        }
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context.applicationContext).cancel(NOTIFICATION_ID)
    }
}
