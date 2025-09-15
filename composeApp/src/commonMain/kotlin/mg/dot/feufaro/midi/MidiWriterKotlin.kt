package mg.dot.feufaro.midi

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import mg.dot.feufaro.FileRepository
import javax.sound.midi.*

class MidiWriterKotlin (private val fileRepository: FileRepository) {
    private val sequence = Sequence(Sequence.PPQ, 60)
    private val track    = sequence.createTrack()
    private var tick: Long = 0
    private var nextTick: MutableList<Int> = mutableListOf()
    private val noteOn   = ShortMessage()
    private val noteOff = ShortMessage()
    private val lastPitch : MutableList<Int> = mutableListOf()
    fun addNote( voiceNumber: Int, note: Int, velocity: Int, tick: Long) {
        var note = note
        if (voiceNumber == 3 || voiceNumber == 4) {
            note -= 12
        }
        if (lastPitch.size > voiceNumber && lastPitch[voiceNumber] > 0) {
            noteOff.setMessage(ShortMessage.NOTE_OFF, voiceNumber - 1, lastPitch[voiceNumber], 0)
            val n2 = noteOff.clone() as MidiMessage
            track.add(MidiEvent(n2, tick))
        }
        var velocity = velocity
        if (note <= 0) {
            note = 40
            velocity = 0
        }
        noteOn.setMessage(ShortMessage.NOTE_ON, voiceNumber - 1, note, velocity)
        val n1: MidiMessage = noteOn.clone() as MidiMessage
        track.add(MidiEvent(n1, tick))
        while(lastPitch.size <= voiceNumber) {
            lastPitch.add(0)
        }
        lastPitch[voiceNumber] = note
    }
    fun save(filePath: String) {
        val parseScope = CoroutineScope(Dispatchers.Default)
        parseScope.launch {
            val out = fileRepository.getOutputStream(filePath)
            MidiSystem.write(sequence, 1, out)
            out.close()
        }
    }
    fun process(pitches: List<MidiPitch>) {
        val lastTick = 0
        nextTick.clear()
        tick = 0
        pitches.forEach {
            addNote(it.voiceNumber, it.pitch.toInt(), 100, it.tick.toLong())
        }
    }
}