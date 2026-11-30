package com.seeless.ai.speech.playback

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.seeless.ai.speech.SeeLessApp
import com.seeless.ai.speech.core.PlaybackCommand
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SystemPlaybackReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as? SeeLessApp ?: return
        val action = intent?.action ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.Main.immediate).launch {
            try {
                when (action) {
                    PlaybackForegroundService.ACTION_PLAY -> {
                        val r = app.playbackController.dispatchFully(PlaybackCommand.Resume)
                        if (r is com.seeless.ai.speech.core.DomainResult.Err) {
                            app.playbackController.replay()
                        }
                    }
                    PlaybackForegroundService.ACTION_PAUSE -> app.playbackController.pause()
                    PlaybackForegroundService.ACTION_STOP -> app.playbackController.stop()
                }
                app.smartBubbleController.refresh()
            } finally {
                pending.finish()
            }
        }
    }
}
