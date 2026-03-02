package mg.dot.feufaro.midi

import SharedScreenModel
import kotlinx.coroutines.*
import mg.dot.feufaro.getConfigDirectoryPath
import java.io.File
import java.util.prefs.Preferences
import javax.sound.midi.MidiSystem
import javax.sound.midi.Sequence
import javax.sound.midi.Sequencer
import javax.sound.midi.ShortMessage
import javax.sound.midi.Synthesizer
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.FloatControl

actual class FMediaPlayer actual constructor(
    private val filename: String,
    private val onFinished: () -> Unit
) {
    private var sequencer: Sequencer? = try {
        MidiSystem.getSequencer(false)
    } catch (e: Exception){

        println("Erreur impossible obtenir  ${e.message}")
        null
    }

    private val prefs = Preferences.userRoot().node("mg.dot.feufaro")
    private var synthetizer = MidiSystem.getSynthesizer() as Synthesizer?

    private var pointA: Long = -1L
    private var pointB: Long = -1L
    private var isLoopingAB: Boolean = false

    private val voiceVolumes = FloatArray(4) { 127f }
    private var currentGlobalVolume: Float = 0.8f

    private var currentTempo: Float = 1.0f
    private val playerScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var abJob: Job? = null

    init {
        try {
            sequencer?.open()
            synthetizer?.open()
            val transmitter = sequencer?.transmitter
            val synthReceiver = synthetizer?.receiver
            transmitter?.receiver = synthReceiver
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val file = File(filename)
        if (file.exists()) {
            val mySequence = MidiSystem.getSequence(file)
            sequencer?.sequence = mySequence
            loadVoiceVolumes()
            applyVoiceStates()
            sequencer?.addMetaEventListener { meta ->
                if(meta.type == 47){
                    onFinished()
                }
            }
        } else {
            // Créeons une fichier vide au 1er lancement de l'application, après MidiWriterKotlin l'écrasera
            val f0file = File("${getConfigDirectoryPath()}whawyd3.mid")
            f0file.createNewFile()
        }
    }

    actual fun play(){
        if (!sequencer!!.isOpen){
            sequencer!!.open()
        }
        sequencer?.start()
        println("La sequence vient d etre lancé ${sequencer?.isRunning}")
    }
    actual fun pause(){
        sequencer?.stop()
    }
    actual fun requestSync(sharedScreenModel: SharedScreenModel) {
        val seq = sequencer?.sequence
        if (seq != null) {
            syncTuoWithMidi(seq, sharedScreenModel)
        }
    }

    fun syncTuoWithMidi(sequence: Sequence, sharedScreenModel: SharedScreenModel) {
        val timestamps = mutableListOf<Long>()
        val resolution = sequence.resolution.toDouble()
        val bpm = sequencer?.tempoInBPM?.toDouble() ?: 120.0
        val usPerTick = (60_000_000.0 / bpm) / resolution

        // détecter par 60 ticks càd par un temp (noir)
        val totalTicks = sequence.tickLength
        val step = 60L
        for (tick in 0..totalTicks step step) {
            val microsecond = (tick * usPerTick).toLong()
            timestamps.add(microsecond)
//            println("Note detectée au Tick: ${tick} -> Temps: ${microsecond / 1000} ms")
        }

        // Détection de tous les note y compris les /2 /4 temps
        /*val processedTicks = mutableSetOf<Long>()

        for (track in sequence.tracks) {
            for (i in 0 until track.size()) {
                val event = track.get(i)
                val message = event.message
                if (message is ShortMessage *//*&& message.command == ShortMessage.NOTE_ON *//*&& message.data2 > 0) {
                    if (!processedTicks.contains(event.tick)) {
                        val microsecond = (event.tick * usPerTick).toLong()
                        timestamps.add(microsecond)
                        processedTicks.add(event.tick)
                        println("Note detectée au Tick: ${event.tick} -> Temps: ${microsecond / 1000} ms")
                    }
                }
            }
        }*/
        val sortedList = timestamps.sorted()
        sharedScreenModel.updateTimestamps(sortedList)
    }

    actual fun stop(){
        sequencer?.stop()
        sequencer?.microsecondPosition = 0
        clearLoop()
        release()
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
        synthetizer?.close()
        playerScope.cancel()
    }
    actual fun setVolume(level: Float) {
        try {
            this.currentGlobalVolume = level
            val volumeInt = (level * 127).toInt().coerceIn(0, 127)

            synthetizer?.channels?.forEachIndexed { index, channel ->
                if (index < 4) {
                    val vol = if (voiceVolumes[index] != 0f) volumeInt else 0
                    channel?.controlChange(7, vol)
                } else {
                    channel?.controlChange(7, volumeInt)
                }
            }
            val mixer = AudioSystem.getMixer(null)
            val lines = mixer.sourceLines
            for (line in lines) {
                if(line.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                    val gainControl = line.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl

                    val dB = (Math.log10(level.toDouble().coerceAtLeast(0.0001)) * 20).toFloat()
                    gainControl.value = dB.coerceIn(gainControl.minimum, gainControl.maximum)
                }
            }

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
        abJob?.cancel()
        abJob = playerScope.launch {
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
        saveVoicesVolumes()
        applyVoiceStates()
    }
    actual fun updateVoiceVolume(voiceIndex: Int, newVolume: Float) {
        if (voiceIndex in 0..3) {
            voiceVolumes[voiceIndex] = newVolume
            saveVoicesVolumes()
            applyVoiceStates()
        }
    }

    private fun applyVoiceStates() {
        try {
            synthetizer?.channels?.let { channels ->
                for (i in 0 until 4) {
                    if (i < channels.size) {
                        val targetVolume = voiceVolumes[i].toInt()

                        channels[i].controlChange(7, targetVolume)
                        channels[i].controlChange(11, targetVolume)

                        if (targetVolume == 0) {
                            channels[i].controlChange(123, 0)
                        }
                    }
                    println("SATB $i Volumes: ${voiceVolumes[i]}")
                }
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    actual fun getVoiceVolumes(): List<Float> = voiceVolumes.toList()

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
        val currentFactor = sequencer?.tempoFactor ?: 1.0f
        val currentBPM = (120f * currentFactor)
        return currentBPM
    }

    actual fun setTempo(factor: Float){
        currentTempo = factor
        sequencer?.tempoFactor = factor
    }
    fun getTempo(): Float = currentTempo
    private val MS8PER_NOTE = 500L

    fun seekToNote(index: Int) {
        try {
            sequencer?.let { sequencer ->
                if (sequencer.isOpen) {
                    val targetPos = index * MS8PER_NOTE * 1000
                    sequencer.microsecondPosition = targetPos
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun saveVoicesVolumes() {
        val data = voiceVolumes.joinToString(",")
        prefs.put("voices_volumes", data)
    }

    private fun loadVoiceVolumes() {
        val data = prefs.get("voices_volumes", "127,127,127,127")
        val volumesArray = data.split(",")

        if (volumesArray.size == 4) {
            for (i in 0 until 4) {
                voiceVolumes[i] = volumesArray[i].toFloatOrNull() ?: 127f
            }
        }
    }
}