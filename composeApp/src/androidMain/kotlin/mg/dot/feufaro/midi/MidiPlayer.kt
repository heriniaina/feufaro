package mg.dot.feufaro.midi

import java.io.File
import android.media.MediaPlayer
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private var androidMediaPlayer: MediaPlayer?= null

actual class MediaPlayer actual constructor(filename: String, onFinished: () -> Unit) {
    private val player = androidMediaPlayer?.apply {
        setDataSource(filename)
        prepare()
        setOnCompletionListener {
            seekTo(0)
            onFinished()
        }
//        val file = File(android.app.Instrumentation().context.filesDir, filename)
//        if(file.exists()){
//            androidMediaPlayer?.setDataSource(file.path)
//            androidMediaPlayer?.prepare()
//            androidMediaPlayer?.setOnCompletionListener {
//                onFinished()
//            }
//        } else {
//            println("Fichier midi non trouvée")
//        }
    }
    private val voiceStates = mutableListOf(true, true, true, true)
    private var currentGlobalVolume: Float = 0.8f

    private var pointA: Long = -1L
    private var pointB: Long = -1L
    private var isLoopingAB: Boolean = false
    actual fun play() {
//        player?.start()
    }
    actual fun pause() {
//        player?.pause()
    }
    actual fun stop() {
//        player?.stop()
    }
    actual fun getDuration(): Long {
//        player!!.duration.toLong() ?: 0L
        return 4.toLong()
    }
    actual fun getCurrentPosition(): Long {
//        player!!.currentPosition.toLong()
        return 4.toLong()
    }
    actual fun seekTo(position: Long) {
//        player!!.seekTo(position.toInt())
    }

    actual fun setVolume(level: Float){
//        currentGlobalVolume =level
//        player?.setVolume(level, level)
    }

    actual fun getLoopState() = Triple(pointA, pointB, isLoopingAB)

    actual fun toggleVoice(index: Int): Unit{
        voiceStates[index] = !voiceStates[index]
    }

    actual fun getVoiceStates(): List<Boolean> = voiceStates

    actual fun changeInstru(noInstru: Int): Unit{

    }

    actual fun setPointA(): Unit{
//        pointA = getCurrentPosition()
    }

    actual fun setPointB(): Unit{
        pointB = getCurrentPosition()
        if(pointB > pointA) {
            isLoopingAB = true
            startABMonitor()
        }
    }

    actual fun clearLoop(): Unit{
        isLoopingAB = false
    }
    private fun startABMonitor(){
        GlobalScope.launch {
            while(isLoopingAB){
//                if ((player?.currentPosition ?: 0) >= pointB){
//                    player?.seekTo(pointA?.toInt())
//                }
                delay(50)
            }
        }
    }
    actual fun setTempo(factor: Float){

    }

    actual fun getCurrentBPM(): Float {
        return 120f
    }
}
/*
actual fun MidiPlayer(filename: String, onFinished: () -> Unit) {
    StopMidi()
    val file = File(android.app.Instrumentation().context.filesDir, filename)
    if(file.exists()){
        androidMediaPlayer?.setDataSource(file.path)
        androidMediaPlayer?.prepare()
        androidMediaPlayer?.setOnCompletionListener {
            onFinished()
        }
        androidMediaPlayer?.start()
    }
}

actual fun StopMidi() {
    androidMediaPlayer?.let {
        if (it.isPlaying) {
            it.stop()
            it.release()
        }
    }
    androidMediaPlayer = null
}*/
