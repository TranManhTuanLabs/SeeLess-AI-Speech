package com.seeless.ai.speech.playback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import com.seeless.ai.speech.core.SpeechSessionState

/**
 * Thin MediaSession bridge for system controls.
 * Does not synthesize audio; reflects PlaybackController state.
 */
class PlaybackMediaSession(
    context: Context,
    private val onPlayRequested: () -> Unit,
    private val onPauseRequested: () -> Unit,
    private val onStopRequested: () -> Unit,
) {
    private val appContext = context.applicationContext
    private val session = MediaSessionCompat(appContext, "SeeLessPlayback").apply {
        setFlags(
            MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
                MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS
        )
        setCallback(object : MediaSessionCompat.Callback() {
            override fun onPlay() = onPlayRequested()
            override fun onPause() = onPauseRequested()
            override fun onStop() = onStopRequested()
        })
        isActive = true
    }

    val sessionToken: MediaSessionCompat.Token get() = session.sessionToken

    fun updateMetadata(title: String) {
        session.setMetadata(
            MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
                .putString(MediaMetadataCompat.METADATA_KEY_DISPLAY_TITLE, title)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, "SeeLess AI Speech")
                .build()
        )
    }

    fun updateState(speech: SpeechSessionState) {
        val state = when (speech) {
            SpeechSessionState.Playing, SpeechSessionState.Preparing ->
                PlaybackStateCompat.STATE_PLAYING
            SpeechSessionState.Paused -> PlaybackStateCompat.STATE_PAUSED
            SpeechSessionState.Stopped -> PlaybackStateCompat.STATE_STOPPED
            SpeechSessionState.Completed, SpeechSessionState.Idle ->
                PlaybackStateCompat.STATE_STOPPED
            SpeechSessionState.Error -> PlaybackStateCompat.STATE_ERROR
        }
        val actions =
            PlaybackStateCompat.ACTION_PLAY or
                PlaybackStateCompat.ACTION_PAUSE or
                PlaybackStateCompat.ACTION_STOP or
                PlaybackStateCompat.ACTION_PLAY_PAUSE
        session.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(actions)
                .setState(state, PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN, 1.0f)
                .build()
        )
    }

    fun release() {
        session.isActive = false
        session.release()
    }
}

/**
 * Best-effort audio focus for speech (optional helper used by service).
 */
class SpeechAudioFocus(context: Context) {
    private val am = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null

    fun request(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setOnAudioFocusChangeListener { }
                .build()
            focusRequest = req
            am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                null,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    fun abandon() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { am.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(null)
        }
    }
}
