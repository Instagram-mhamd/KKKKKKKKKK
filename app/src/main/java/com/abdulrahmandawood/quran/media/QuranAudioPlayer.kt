package com.abdulrahmandawood.quran.media

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.abdulrahmandawood.quran.domain.model.AudioPlaybackState
import com.abdulrahmandawood.quran.domain.model.Ayah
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

    // Ordered queue of (surah, ayah) pairs so full pages spanning multiple surahs play smoothly
    private var playbackQueue: List<Pair<Int, Int>> = emptyList()
    private var queueIndex: Int = 0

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
                        errorMessage = "تعذر تشغيل التلاوة حالياً — تحقق من اتصال الإنترنت أو حمّل السورة للاستماع بدون اتصال"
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
        val safeEnd = rangeEnd.coerceAtLeast(rangeStart)
        playbackQueue = (rangeStart..safeEnd).map { surah to it }
        queueIndex = 0
        _state.update {
            it.copy(
                currentSurah = surah,
                currentAyah = rangeStart,
                rangeStartAyah = rangeStart,
                rangeEndAyah = safeEnd,
                repeatTotal = repeatTotal.coerceIn(1, 20),
                repeatCompleted = 0,
                reciter = reciter,
                errorMessage = null
            )
        }
        startPlayback(surah, rangeStart, reciter)
    }

    fun playPageQueue(ayahs: List<Ayah>, reciter: Reciter, repeatTotal: Int = 1) {
        if (ayahs.isEmpty()) return
        playbackQueue = ayahs.map { it.surah to it.ayah }
        queueIndex = 0
        val first = playbackQueue.first()
        val last = playbackQueue.last()
        _state.update {
            it.copy(
                currentSurah = first.first,
                currentAyah = first.second,
                rangeStartAyah = first.second,
                rangeEndAyah = last.second,
                repeatTotal = repeatTotal.coerceIn(1, 20),
                repeatCompleted = 0,
                reciter = reciter,
                errorMessage = null
            )
        }
        startPlayback(first.first, first.second, reciter)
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
        if (queueIndex + 1 < playbackQueue.size) {
            queueIndex++
            val (nextSurah, nextAyah) = playbackQueue[queueIndex]
            _state.update { it.copy(currentSurah = nextSurah, currentAyah = nextAyah) }
            startPlayback(nextSurah, nextAyah, s.reciter)
        } else {
            val completed = s.repeatCompleted + 1
            if (completed < s.repeatTotal && playbackQueue.isNotEmpty()) {
                queueIndex = 0
                val (startSurah, startAyah) = playbackQueue[0]
                _state.update {
                    it.copy(
                        currentSurah = startSurah,
                        currentAyah = startAyah,
                        repeatCompleted = completed
                    )
                }
                startPlayback(startSurah, startAyah, s.reciter)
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
