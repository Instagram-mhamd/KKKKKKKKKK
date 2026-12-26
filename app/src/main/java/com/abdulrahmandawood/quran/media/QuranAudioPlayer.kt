package com.abdulrahmandawood.quran.media

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.abdulrahmandawood.quran.domain.model.AudioPlaybackState
import com.abdulrahmandawood.quran.domain.model.Reciter
import com.abdulrahmandawood.quran.domain.repository.QuranRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

class QuranAudioPlayer(
    context: Context,
    private val repository: QuranRepository
) {
    private val exoPlayer: ExoPlayer = ExoPlayer.Builder(context.applicationContext).build()
    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    init {
        exoPlayer.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> _state.update { it.copy(isBuffering = true, errorMessage = null) }
                    Player.STATE_READY -> _state.update { it.copy(isBuffering = false, errorMessage = null) }
                    Player.STATE_ENDED -> onAyahEnded()
                    Player.STATE_IDLE -> _state.update { it.copy(isBuffering = false) }
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
            }

            override fun onPlayerError(error: PlaybackException) {
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = "تعذر تشغيل التلاوة — تحقق من الاتصال أو حمّل السورة للاستماع بدون إنترنت"
                    )
                }
            }
        })
    }

    fun playAyah(
        surah: Int,
        ayah: Int,
        reciter: Reciter,
        rangeStart: Int = ayah,
        rangeEnd: Int = ayah,
        repeatTotal: Int = 1
    ) {
        _state.update {
            it.copy(
                currentSurah = surah,
                currentAyah = ayah,
                rangeStartAyah = rangeStart,
                rangeEndAyah = rangeEnd.coerceAtLeast(rangeStart),
                repeatTotal = repeatTotal.coerceIn(1, 20),
                repeatCompleted = 0,
                reciter = reciter,
                errorMessage = null
            )
        }
        startPlayback(surah, ayah, reciter)
    }

    private fun startPlayback(surah: Int, ayah: Int, reciter: Reciter) {
        val localPath = repository.getLocalAudioPathIfExists(reciter, surah, ayah)
        val uri = if (localPath != null) Uri.fromFile(File(localPath))
        else Uri.parse(reciter.ayahAudioUrl(surah, ayah))

        exoPlayer.setMediaItem(MediaItem.fromUri(uri))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    private fun onAyahEnded() {
        val s = _state.value
        val nextAyahInRange = if (s.currentAyah < s.rangeEndAyah) s.currentAyah + 1 else null
        if (nextAyahInRange != null) {
            _state.update { it.copy(currentAyah = nextAyahInRange) }
            startPlayback(s.currentSurah, nextAyahInRange, s.reciter)
        } else {
            val completed = s.repeatCompleted + 1
            if (completed < s.repeatTotal) {
                _state.update {
                    it.copy(
                        currentAyah = s.rangeStartAyah,
                        repeatCompleted = completed
                    )
                }
                startPlayback(s.currentSurah, s.rangeStartAyah, s.reciter)
            } else {
                _state.update { it.copy(isPlaying = false, repeatCompleted = completed) }
            }
        }
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
    }

    fun stop() {
        exoPlayer.stop()
        _state.update { it.copy(isPlaying = false, isBuffering = false) }
    }

    fun setReciter(reciter: Reciter) {
        _state.update { it.copy(reciter = reciter) }
    }

    fun setRepeatTotal(count: Int) {
        _state.update { it.copy(repeatTotal = count.coerceIn(1, 20)) }
    }

    fun release() {
        exoPlayer.release()
    }
}
