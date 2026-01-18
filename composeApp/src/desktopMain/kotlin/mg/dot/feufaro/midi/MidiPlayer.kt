package mg.dot.feufaro.midi

import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mg.dot.feufaro.FileRepository
import java.io.ByteArrayInputStream
import java.io.File
import javax.sound.midi.MidiSystem
import javax.sound.midi.Sequencer
import javax.sound.midi.ShortMessage
import javax.sound.midi.Synthesizer
import javax.sound.sampled.*

//private var sequencer: javax.sound.midi.Sequencer?= null
actual class MediaPlayer actual constructor(
    private val filename: String,
    private val onFinished: () -> Unit
) {
    private var sequencer: Sequencer? = try {
        MidiSystem.getSequencer(false)
    } catch (e: Exception){
        println("Erreur impossible obtenir  ${e.message}")
        null
    }

    private var synthetizer: Synthesizer? = MidiSystem.getSynthesizer()

    private var pointA: Long = -1L
    private var pointB: Long = -1L
    private var isLoopingAB: Boolean = false

    private val voiceStates = mutableListOf(true, true, true, true)

    private var currentGlobalVolume: Float = 0.8f

    private var currentTempo: Float = 1.0f

    init {
        sequencer?.open()
        synthetizer?.open()

        val transmitter = sequencer?.transmitter
        val synthReceiver = synthetizer?.receiver
        transmitter?.receiver = synthReceiver

            val file = File(filename)
            if (file.exists()){
                sequencer?.sequence = MidiSystem.getSequence(file)
                applyVoiceStates()
                sequencer?.addMetaEventListener { meta ->
                    if(meta.type == 47){
                        onFinished()
                    }
                }
            }
    }
    actual fun play(){
        if (sequencer!!.isOpen){
            sequencer?.start()
            println("La sequence vient d etre lancé ${sequencer?.isRunning}")
        }
    }
    actual fun pause(){
        sequencer?.stop()
    }
    actual fun stop(){
        sequencer?.stop()
        sequencer?.microsecondPosition = 0
//        disableLoop()
    }
    actual fun getDuration(): Long {
        return (sequencer?.microsecondLength ?: 0L) / 1000
    }
    actual fun getCurrentPosition(): Long {
        return (sequencer?.microsecondPosition ?: 0L) / 1000
    }
    actual fun seekTo(position: Long) {
        sequencer?.microsecondPosition = position * 1000
    }
    fun release() {
        sequencer?.close()
//        synthetizer?.close()
    }
    actual fun setVolume(level: Float) {
        try {
            this.currentGlobalVolume = level
            val volumeInt = (level * 127).toInt().coerceIn(0, 127)

            synthetizer?.channels?.forEachIndexed { index, channel ->
                if (index < 4) {
                    val vol = if (voiceStates[index]) volumeInt else 0
                    channel?.controlChange(7, vol)
                } else {
                    channel?.controlChange(7, volumeInt)
                }
            }
            /*val logVolume = if (level > 0 ){
                (Math.log10(level.toDouble() * 9 + 1) / Math.log10(10.0)).toFloat()
            } else {
                0f
            }
            val volumeInt = (logVolume * 127).toInt().coerceIn(0, 127)

            synthetizer?.channels?.forEach { it?.controlChange(7, volumeInt) }
            synthetizer?.channels?.forEach { it?.controlChange(11, volumeInt) }
*/
            val mixer = AudioSystem.getMixer(null)
            val lines = mixer.sourceLines
            for (line in lines) {
                if(line.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                    val gainControl = line.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl

                    val dB = (Math.log10(level.toDouble().coerceAtLeast(0.0001)) * 20).toFloat()
                    gainControl.value = dB.coerceIn(gainControl.minimum, gainControl.maximum)
                }
            }

//            val msg = ShortMessage()
//            val receiver = sequencer?.receiver
//            for (i in 0 until 16) {
//                val msg = ShortMessage()
//                msg.setMessage(ShortMessage.CONTROL_CHANGE, i, 7, volumeInt)
//                receiver?.send(msg, -1)
//            }

        } catch (e: Exception){
            e.printStackTrace()
        }
        println("la volume $level")
    }

    actual fun setPointA() {
        pointA = sequencer?.tickPosition ?: 0L
    }

    actual fun setPointB() {
        pointB = sequencer?.tickPosition ?: 0L
        if (pointB > pointA && pointA != -1L) {
            isLoopingAB = true
            startABMonitor()
        }
    }

    actual fun clearLoop() {
        isLoopingAB = false
        pointA = -1L
        pointB = -1L
    }
    private fun startABMonitor() {
        GlobalScope.launch {
            while(isLoopingAB) {
                val currentTick = sequencer?.tickPosition?: 0L
                if (currentTick >= pointB) {
                    sequencer?.tickPosition = pointA
                }
                delay(50)
            }
        }
    }
    actual fun getLoopState() = Triple(pointA, pointB, isLoopingAB)

    actual fun toggleVoice(index: Int) {
        voiceStates[index] = !voiceStates[index]
        applyVoiceStates()
    }

    private fun applyVoiceStates() {
        try {
            synthetizer?.channels?.let { channels ->
                for (i in 0 until 4) {
                    if (i < channels.size) {
                        val isVoiceActive = voiceStates[i]
                        val volume = if (voiceStates[i]) 127 else 0
                        channels[i].controlChange(7, volume)
                        channels[i].controlChange(11, volume)
                        if(!isVoiceActive) {
                            channels[i].controlChange(123, 0)
                        }
                    }
                }
                println("STAB màj: $voiceStates")
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    actual fun getVoiceStates(): List<Boolean> = voiceStates

    actual fun changeInstru(noInstru: Int) {
        val pgm = noInstru
        synthetizer?.channels?.let {
            channels ->
            for (i in 0 until 4) {
                channels[i].programChange(pgm)
            }
        }
    }
    actual fun getCurrentBPM(): Float {
//        return sequencer?.tempoInBPM?.toInt() ?: 0
        val currentFactor = sequencer?.tempoFactor ?: 1.0f
//        val currentBPM = sequencer?.tempoInBPM ?: 120.0f
        val currentBPM = (120f * currentFactor)
//        println("202: ${sequencer?.tempoInBPM} ${sequencer?.tempoFactor} ${sequencer?.tempoInMPQ}")
        return currentBPM
    }

    actual fun setTempo(factor: Float){
        currentTempo = factor
        sequencer?.tempoFactor = factor
    }
    fun getTempo(): Float = currentTempo
}


/*

private var sequencer: javax.sound.midi.Sequencer?= null
actual fun MidiPlayer(filename: String, onFinished: () -> Unit) {
    val file = File(filename)
    if (file.exists()){
        StopMidi()
        sequencer = MidiSystem.getSequencer().apply {
            open()
            sequence = MidiSystem.getSequence(file)
            addMetaEventListener { meta ->
                if(meta.type == 47){
                    onFinished()
                }
            }
            start()
        }
    }
}

actual fun StopMidi() {
    if(sequencer?.isRunning == true){
        sequencer?.stop()
        sequencer?.close()
    }
}*/
