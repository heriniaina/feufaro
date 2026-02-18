package mg.dot.feufaro.midi

import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream

private var androidMediaPlayer: MediaPlayer?= null

actual class FMediaPlayer actual constructor(val filename: String, onFinished: () -> Unit) {
    private var mediaPlayer: android.media.MediaPlayer? = android.media.MediaPlayer()
//    private val voiceStates = mutableListOf(true, true, true, true)
    private val midiFileName = filename
//    private var currentGlobalVolume: Float = 0.8f

    private var pointA: Long = -1L
    private var pointB: Long = -1L

    private val playerScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var abJob: Job? = null

    private var isLoopingAB: Boolean = false

    init {
        playerScope.launch {
            try {
                val file = File(midiFileName)
                if (file.exists()) {
                    val fis = FileInputStream(file)
                    mediaPlayer?.setDataSource(fis.fd)

                    mediaPlayer?.setOnCompletionListener {
                        onFinished()
                    }
                    mediaPlayer?.prepareAsync()
                    fis.close()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    actual fun play() {
        mediaPlayer?.let { mp ->
            if (!mp.isPlaying) {
                // Ici, le player est prêt sans avoir bloqué l'UI
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                     try {
                         val params = mp.playbackParams ?: android.media.PlaybackParams()
                         params.speed = 1.0f
                         mp.playbackParams = params
                     } catch (e: Exception) {
                         e.printStackTrace()
                     }
                }
                mp.start()
            }
        }
    }
    actual fun pause() {
        mediaPlayer?.pause()
    }
    actual fun stop() {
        try {
            val file = File(midiFileName)
            if (file.exists() &&
             (mediaPlayer?.isPlaying == true)) { // Vérifie l'état avant d'agir
                mediaPlayer?.stop()
                mediaPlayer?.reset()
                mediaPlayer?.prepare()
                mediaPlayer?.seekTo(0)
            }
            clearLoop()
        } catch(e: IllegalStateException) {
            //
        }
    }

    actual fun getDuration(): Long {
        return mediaPlayer?.duration?.toLong() ?: 0L
    }

    actual fun getCurrentPosition(): Long {
        return mediaPlayer?.currentPosition?.toLong() ?: 0L
    }

    actual fun seekTo(position: Long) {
        mediaPlayer?.seekTo(position.toInt())
    }
actual fun setVolume(level: Float) {
        mediaPlayer?.setVolume(level, level)
    }

    actual fun setPointA() {
        pointA = mediaPlayer?.currentPosition?.toLong() ?: 0L
    }

    actual fun setPointB() {
        pointB = mediaPlayer?.currentPosition?.toLong() ?: 0L
        if (pointB > pointA && pointA != -1L) {
            isLoopingAB = true
            startABMonitor()
        }
    }

    actual fun clearLoop() {
        isLoopingAB = false
        pointA = -1L
        pointB = -1L
        abJob?.cancel()
    }

    private fun startABMonitor() {
        abJob?.cancel()
        abJob = playerScope.launch {
            while (isLoopingAB) {
                val currentPos = mediaPlayer?.currentPosition?.toLong() ?: 0L
                if (currentPos >= pointB) {
                    mediaPlayer?.seekTo(pointA.toInt())
                }
                delay(50)
            }
        }
    }

    actual fun getLoopState() = Triple(pointA, pointB, isLoopingAB)
    actual fun toggleVoice(index: Int) {
//        voiceStates[index] = !voiceStates[index]
        println("Toggle voice $index (Limitation: Nécessite SoundFont/Fluidsynth sur Android)")
    }

//    actual fun getVoiceStates(): List<Boolean> = voiceStates
    actual fun getVoiceVolumes(): List<Float> = MutableList(4) { 127f }

    actual fun changeInstru(noInstru: Int) {
    }

    actual fun setTempo(factor: Float) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            mediaPlayer?.let {
                val params = it.playbackParams
                params.speed = factor
                it.playbackParams = params
            }
        }
    }

    actual fun getCurrentBPM(): Float {
        return 120f
    }

    actual fun updateVoiceVolume(voiceIndex: Int, newVolume: Float) {
        if (voiceIndex in 0..3) {
            //TODO: implements split voices & change volume per voices
        }
    }

    fun release() {
        mediaPlayer?.release()
        mediaPlayer = null
        playerScope.coroutineContext.cancel()
    }
}