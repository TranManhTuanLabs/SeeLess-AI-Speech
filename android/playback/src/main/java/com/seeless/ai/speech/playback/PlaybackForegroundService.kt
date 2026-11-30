package com.seeless.ai.speech.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat.MediaStyle
import com.seeless.ai.speech.core.SpeechSessionState

/**
 * Foreground media-playback service for ongoing speech.
 * Started when playback becomes active; stopped when idle/completed/stopped.
 *
 * Bubble visibility is independent — this service does not control overlay.
 */
class PlaybackForegroundService : Service() {

    private var mediaSession: PlaybackMediaSession? = null
    private var audioFocus: SpeechAudioFocus? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        audioFocus = SpeechAudioFocus(this)
        mediaSession = PlaybackMediaSession(
            context = this,
            onPlayRequested = { sendBroadcast(Intent(ACTION_PLAY).setPackage(packageName)) },
            onPauseRequested = { sendBroadcast(Intent(ACTION_PAUSE).setPackage(packageName)) },
            onStopRequested = { sendBroadcast(Intent(ACTION_STOP).setPackage(packageName)) },
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val title = intent?.getStringExtra(EXTRA_TITLE) ?: "Speaking…"
        val stateName = intent?.getStringExtra(EXTRA_STATE) ?: SpeechSessionState.Playing.name
        val speech = runCatching { SpeechSessionState.valueOf(stateName) }
            .getOrDefault(SpeechSessionState.Playing)

        // Android 8+/15: after startForegroundService(), startForeground() must run immediately.
        // Never return from a FGS start path without promoting to foreground first.
        val notification = buildNotification(title, speech)
        startForeground(NOTIFICATION_ID, notification)

        mediaSession?.updateMetadata(title.take(80))
        mediaSession?.updateState(speech)

        when (speech) {
            SpeechSessionState.Preparing, SpeechSessionState.Playing -> {
                audioFocus?.request()
                return START_STICKY
            }
            SpeechSessionState.Paused -> {
                // Keep FGS while paused so system controls remain available.
                return START_STICKY
            }
            SpeechSessionState.Stopped,
            SpeechSessionState.Completed,
            SpeechSessionState.Idle,
            SpeechSessionState.Error,
            -> {
                audioFocus?.abandon()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }
    }

    override fun onDestroy() {
        audioFocus?.abandon()
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    private fun buildNotification(title: String, speech: SpeechSessionState): Notification {
        val isPlaying = speech == SpeechSessionState.Playing || speech == SpeechSessionState.Preparing
        val playPauseAction = if (isPlaying) {
            NotificationCompat.Action(
                android.R.drawable.ic_media_pause,
                "Pause",
                pendingBroadcast(ACTION_PAUSE, 2),
            )
        } else {
            NotificationCompat.Action(
                android.R.drawable.ic_media_play,
                "Play",
                pendingBroadcast(ACTION_PLAY, 1),
            )
        }
        // System playback capsule: Play/Pause + Stop only.
        // Seek ± intentionally omitted — PlaybackController has no chunk/seek API yet
        // (do not fake seek actions).
        val stopAction = NotificationCompat.Action(
            android.R.drawable.ic_media_pause,
            "Stop",
            pendingBroadcast(ACTION_STOP, 3),
        )
        val contentIntent = packageManager.getLaunchIntentForPackage(packageName)?.let {
            PendingIntent.getActivity(
                this, 0, it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("SeeLess AI Speech")
            .setContentText(title.take(80))
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(isPlaying)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent)
            .addAction(playPauseAction)
            .addAction(stopAction)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)

        mediaSession?.sessionToken?.let { token ->
            builder.setStyle(
                MediaStyle()
                    .setMediaSession(token)
                    // Compact capsule: [Play/Pause] [Stop]
                    .setShowActionsInCompactView(0, 1)
            )
        }
        return builder.build()
    }

    private fun pendingBroadcast(action: String, req: Int): PendingIntent {
        val i = Intent(action).setPackage(packageName)
        return PendingIntent.getBroadcast(
            this, req, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Speech playback",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Ongoing text-to-speech playback"
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "seeless_playback"
        const val NOTIFICATION_ID = 42
        const val EXTRA_TITLE = "title"
        const val EXTRA_STATE = "state"
        const val ACTION_PLAY = "com.seeless.ai.speech.playback.ACTION_PLAY"
        const val ACTION_PAUSE = "com.seeless.ai.speech.playback.ACTION_PAUSE"
        const val ACTION_STOP = "com.seeless.ai.speech.playback.ACTION_STOP"

        /**
         * Publish playback state to the FGS.
         *
         * - Active playback (Preparing/Playing/Paused): start or update foreground service.
         * - Terminal/idle: stop service if running — do NOT call startForegroundService
         *   (that would require startForeground and caused launch crash on targetSdk 35).
         */
        fun update(context: Context, title: String, state: SpeechSessionState) {
            when (state) {
                SpeechSessionState.Preparing,
                SpeechSessionState.Playing,
                SpeechSessionState.Paused,
                -> {
                    val intent = Intent(context, PlaybackForegroundService::class.java)
                        .putExtra(EXTRA_TITLE, title)
                        .putExtra(EXTRA_STATE, state.name)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(intent)
                    } else {
                        context.startService(intent)
                    }
                }
                SpeechSessionState.Idle,
                SpeechSessionState.Stopped,
                SpeechSessionState.Completed,
                SpeechSessionState.Error,
                -> {
                    // stopService does not require startForeground; safe when service is not running.
                    context.stopService(Intent(context, PlaybackForegroundService::class.java))
                }
            }
        }
    }
}
