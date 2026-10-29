package mg.dot.feufaro.midi

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import mg.dot.feufaro.FileRepository
import mg.dot.feufaro.solfa.Transpose
import mg.dot.feufaro.viewmodel.MidiMarkers

class MidiWriterKotlin  constructor(private val fileRepository: FileRepository) {
    private val sequence = MidiSequence(60)
    private val track    = sequence.createTrack()
    private var tick: Long = 0
    private var nextTick: MutableList<MidiPitch> = mutableListOf()
    private val lastPitch : MutableList<Int> = mutableListOf()
    private val useChord : Boolean = true
    fun addNote( voiceNumber: Int, note: Int, velocity: Int, tick: Long) {
        val channel = (voiceNumber -1).coerceIn(0, 3)
        var finalNote = note

        if (voiceNumber == 3 || voiceNumber == 4) {
            finalNote -= 12
        }
        if (lastPitch.size > voiceNumber && lastPitch[voiceNumber] > 0) {
            sequence.addSequence(channel, lastPitch[voiceNumber], tick)
        }
        var finalVelocity = velocity
        var midiNote = finalNote
        if (finalNote <= 0) {
            midiNote = 40
            finalVelocity = 0
        }
        sequence.addSequence(channel, midiNote, tick, 90, finalVelocity)

        while(lastPitch.size <= voiceNumber) {
            lastPitch.add(0)
        }
        lastPitch[voiceNumber] = midiNote
    }
    fun save(filePath: String) {
        val parseScope = CoroutineScope(Dispatchers.Default)
        parseScope.launch {
            sequence.write()
            fileRepository.saveFile(filePath, sequence.out.toByteArray())
            //val fout = fileRepository.getOutputStream(filePath)
        }
    }
    fun addMetaMessage(type: Int, tick: Int, nbData: Int, metaByteString: String) {
        sequence.addMeta( type, tick, nbData, metaByteString)
    }
    fun process(
        pitches: List<MidiPitch>,
        markers: List<MidiMarkers> = emptyList(),
        initialKey: String = "C"
    ) {
        val lastTick = 0
        nextTick.clear()
        // addMetaMessage(0x59, 4, 2, 2,0)
        tick = 0
        val modulaRegex = Regex("""D(ô|o)?\s*dia\s*(C|Db|D|Eb|E|F|Gb|G|Ab|A|Bb|B)""", RegexOption.IGNORE_CASE)
        val keyChangeMap = mutableMapOf<Long, String>()

        markers.forEach { midiMarker ->
            val gridIdx = (midiMarker.gridIndex ?: 0) * 60L
            midiMarker.marker.forEach { text ->
                val cleanText = text.trim()
                val modMatch = modulaRegex.find(cleanText)
                if (modMatch != null) {
                    val targetKey = modMatch.groupValues[2]
                    keyChangeMap[gridIdx] = targetKey
                }
            }
        }

        var currentKey = initialKey
        val baseKeyIdx = Transpose.keyToNumber.indexOf(initialKey).coerceAtLeast(0)

        pitches.forEach { noteEvent ->
            val rawTick = noteEvent.tick.toLong()
            val pendingKeyTicks = keyChangeMap.keys.filter { it <= rawTick }.sorted()

            pendingKeyTicks.forEach { keyRawTick ->
                val targetKey = keyChangeMap[keyRawTick] ?: initialKey
                currentKey = targetKey
                val keyIdx = Transpose.keyToNumber.indexOf(targetKey)

                if (keyIdx != -1) {
                    val sf = Transpose.keyToArmature[keyIdx]
                    val keyBytes = byteArrayOf(sf.toByte(), 0.toByte())
                    addMetaMessage(0x59, keyRawTick.toInt(), 2, String(keyBytes, Charsets.ISO_8859_1))
                }
                keyChangeMap.remove(keyRawTick)
            }

            val currentKeyIdx = Transpose.keyToNumber.indexOf(currentKey).coerceAtLeast(0)
            val transpositionSemitones = currentKeyIdx - baseKeyIdx

            if (noteEvent.metaType > 0) {
                val metaDataString = String(noteEvent.metaBytes, Charsets.UTF_8)
                addMetaMessage(noteEvent.metaType, noteEvent.tick, noteEvent.metaByteSize, metaDataString)
            } else if (noteEvent.pitch != "") {
                val finalTransposedPitch = noteEvent.pitch.toInt() + transpositionSemitones
                addNote(noteEvent.voiceNumber, finalTransposedPitch, 100, noteEvent.tick.toLong())
            }
        }
    }
}