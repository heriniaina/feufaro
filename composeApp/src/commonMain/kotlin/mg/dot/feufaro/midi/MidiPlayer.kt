package mg.dot.feufaro.midi

import SharedScreenModel
import mg.dot.feufaro.FileRepository
import mg.dot.feufaro.viewmodel.MidiMarkers

expect class FMediaPlayer(filename: String, sharedScreenModel: SharedScreenModel, onFinished: () -> Unit) {
    fun play()
    fun pause()
    fun stop()
    fun getDuration(): Long
    fun getLoopState(): Triple<Long, Long, Boolean>
    fun toggleVoice(index: Int)
    fun getVoiceVolumes(): List<Float>
    fun changeInstru(noInstru: Int)
    fun getCurrentPosition(): Long
    fun seekTo(position: Long)
    fun seekToGrid(gridIndex: Int)
    fun setVolume(level: Float)
    fun setPointA(grid: Int)
    fun setPointB(grid: Int)
    fun clearLoop()
    fun setTempo(bpm: Float)
    fun getCurrentBPM(): Float
    fun updateVoiceVolume(voiceIndex: Int, newVolume: Float)
    fun requestSync(sharedScreenModel: SharedScreenModel)
    fun syncNavigationMonitor(sharedScreenModel: SharedScreenModel)
    fun release()
    fun getAvalaibleInstruments(): List<MidiInstrument>
    fun saveVoiceInstrument(program: Int)
    fun getVoiceInstrument(): Int
}

data class MidiInstrument(val icon: String = "\uD83C\uDFB9", val program: Int, val name: String)