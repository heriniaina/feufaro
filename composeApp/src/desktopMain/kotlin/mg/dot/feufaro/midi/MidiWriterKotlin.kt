package mg.dot.feufaro.midi

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import mg.dot.feufaro.FileRepository
import javax.sound.midi.*

actual class MidiWriterKotlin actual constructor(private val fileRepository: FileRepository) {
    private val sequence = Sequence(Sequence.PPQ, 60)
    private val track    = sequence.createTrack()
    private var tick: Long = 0
    //private var nextTick: MidiPitch<Int> = mutableListOf()
    private var nextTick: MutableList<MidiPitch> = mutableListOf()
    private val noteOn   = ShortMessage()
    private val noteOff = ShortMessage()
    private val lastPitch : MutableList<Int> = mutableListOf()
    private val useChord : Boolean = true
    actual fun addNote( voiceNumber: Int, note: Int, velocity: Int, tick: Long) {
        var channel: Int = voiceNumber - 1
        if (useChord) {
            channel = channel / 2
        }
        var note = note
        if (voiceNumber == 3 || voiceNumber == 4) {
            note -= 12
        }
        if (lastPitch.size > voiceNumber && lastPitch[voiceNumber] > 0) {
            noteOff.setMessage(ShortMessage.NOTE_OFF, channel, lastPitch[voiceNumber], 0)
            val n2 = noteOff.clone() as MidiMessage
            track.add(MidiEvent(n2, tick))
        }
        var velocity = velocity
        if (note <= 0) {
            note = 40
            velocity = 0
        }
        noteOn.setMessage(ShortMessage.NOTE_ON, channel, note, velocity)
        val n1: MidiMessage = noteOn.clone() as MidiMessage
        track.add(MidiEvent(n1, tick))
        while(lastPitch.size <= voiceNumber) {
            lastPitch.add(0)
        }
        lastPitch[voiceNumber] = note
    }
    actual fun save(filePath: String) {
        val parseScope = CoroutineScope(Dispatchers.Default)
        parseScope.launch {
            val out = fileRepository.getOutputStream(filePath)
            MidiSystem.write(sequence, 1, out)
            out.close()
        }
    }
    actual fun addMetaMessage(type: Int, tick: Int, nbData: Int, metaByteString: String) {
        val byteArray = metaByteString.toByteArray()
        val metaMessage = MetaMessage(type, byteArray, nbData)
        track.add(MidiEvent(metaMessage, tick.toLong()))
    }
    actual fun process(pitches: List<MidiPitch>) {
        val lastTick = 0
        nextTick.clear()
        // addMetaMessage(0x59, 4, 2, 2,0)
        tick = 0
        pitches.forEach {
            if (it.metaType > 0) {
                addMetaMessage(it.metaType, it.tick, it.metaByteSize, it.metaBytes)
            } else if (it.pitch != "") {
                addNote(it.voiceNumber, it.pitch.toInt(), 100, it.tick.toLong())
            }
        }
    }
}