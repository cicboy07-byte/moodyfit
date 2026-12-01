package com.example.audio

import android.content.Context
import android.media.MediaPlayer
import com.example.data.model.MoodSong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MoodyAudioPlayer(context: Context) {
    private val appContext = context.applicationContext
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main.immediate)

    private val _activeSong = MutableStateFlow<MoodSong?>(null)
    val activeSong: StateFlow<MoodSong?> = _activeSong.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    fun playOrToggle(song: MoodSong) {
        val current = _activeSong.value
        if (current != null && current.id == song.id && mediaPlayer != null) {
            val player = mediaPlayer!!
            if (player.isPlaying) {
                player.pause()
                _isPlaying.value = false
                progressJob?.cancel()
            } else {
                player.start()
                _isPlaying.value = true
                startProgressLoop()
            }
            return
        }

        stop()
        try {
            val player = MediaPlayer.create(appContext, song.soundKeyEnum.rawResId)
            if (player != null) {
                player.isLooping = true
                player.start()
                mediaPlayer = player
                _activeSong.value = song
                _isPlaying.value = true
                _progress.value = 0f
                startProgressLoop()
            }
        } catch (_: Exception) {
            _isPlaying.value = false
        }
    }

    fun seekToFraction(fraction: Float) {
        val player = mediaPlayer ?: return
        val duration = player.duration
        if (duration > 0) {
            val targetMs = (duration * fraction.coerceIn(0f, 1f)).toInt()
            player.seekTo(targetMs)
            _progress.value = fraction.coerceIn(0f, 1f)
        }
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        _isPlaying.value = false
        _progress.value = 0f
    }

    fun release() {
        stop()
        _activeSong.value = null
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer
                if (player != null && player.isPlaying && player.duration > 0) {
                    _progress.value = (player.currentPosition.toFloat() / player.duration.toFloat()).coerceIn(0f, 1f)
                }
                delay(150L)
            }
        }
    }
}
