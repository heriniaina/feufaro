package mg.dot.feufaro.midi

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mg.dot.feufaro.FileRepository
import mg.dot.feufaro.solfa.Transpose
import mg.dot.feufaro.viewmodel.MidiMarkers

class MidiWriterforEXport  constructor(private val fileRepository: FileRepository) {
    private val sequence = MidiSequence(480)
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
    suspend fun save(filePath: String) = withContext(Dispatchers.Default) {
        sequence.write()
        fileRepository.saveLocalFile(filePath, sequence.out.toByteArray())
    }
    fun addMetaMessage(type: Int, tick: Int, nbData: Int, metaBytes: ByteArray) {
        sequence.addMetaFe(type, tick, nbData, metaBytes)
    }

    fun setTempoMeta(bpm: Float, tickPosition: Int = 0) {
        val mpqn = (60_000_000f / bpm.coerceAtLeast(1f)).toInt()
        val bytes = byteArrayOf(
            (mpqn shr 16 and 0xFF).toByte(),
            (mpqn shr 8 and 0xFF).toByte(),
            (mpqn and 0xFF).toByte()
        )
        addMetaMessage(0x51, tickPosition, 3, bytes)
    }
    fun setProgramChange(voiceNumber: Int, instrumentProgram: Int, tickPosition: Long = 0) {
        val channel = (voiceNumber - 1).coerceIn(0, 3)
        val program = instrumentProgram.coerceIn(0, 127)
        sequence.addSequence(channel, program, tickPosition, 0xC0, 0)
    }

    fun addControlChange(voiceNumber: Int, controller: Int, value: Int, tickPosition: Long) {
        val channel = (voiceNumber - 1).coerceIn(0, 3)
        val ctrl = controller.coerceIn(0, 127)
        val valByte = value.coerceIn(0, 127)
        sequence.addControlChange(channel, ctrl, valByte, tickPosition)
    }

//val dcGridIndex = (dcMarker.gridIndex ?: 0)+1
    //val endRepeatGridIndex = (fineMarker?.gridIndex ?: dcGridIndex)+1
    /**
     * Déplie séquentiellement tous les sauts (D.C. et D.S. / DSFin) dans l'ordre chronologique.
     */
    fun expandDaCapoAndSegno(
        initialPitches: List<MidiPitch>,
        initialMarkers: List<MidiMarkers>
    ): Pair<List<MidiPitch>, List<MidiMarkers>> {
        val isDC = Regex("""D\.?C\.?""", RegexOption.IGNORE_CASE)
        val isDS = Regex("""D\.?S\.?""", RegexOption.IGNORE_CASE)
        val isFine = Regex("""\b(fine|fin|farany|end)\b""", RegexOption.IGNORE_CASE)

        var currentPitches = initialPitches
        var currentMarkers = initialMarkers

        var maxIterations = 20

        while (maxIterations > 0) {
            maxIterations--

            val sortedMarkers = currentMarkers.sortedBy { it.gridIndex ?: 0 }
            val candidateJumpMarker = sortedMarkers.firstOrNull { m ->
                m.marker.any { text ->
                    val clean = text.trim()
                    isDC.containsMatchIn(clean) || isDS.containsMatchIn(clean)
                }
            } ?: break

            val candidateGridIdx = candidateJumpMarker.gridIndex ?: 0
            val jumpGridIndex = candidateGridIdx + 1
            val jumpRawTick = jumpGridIndex * 480L
            val isDsJump = candidateJumpMarker.marker.any { text -> isDS.containsMatchIn(text.trim()) }

            currentMarkers = currentMarkers.map { m ->
                if (m === candidateJumpMarker || (m.gridIndex == candidateGridIdx && m.marker == candidateJumpMarker.marker)) {
                    m.copy(marker = m.marker.map { text ->
                        text.replace(Regex("""D\.?C\.?""", RegexOption.IGNORE_CASE), "")
                            .replace(Regex("""D\.?S\.?""", RegexOption.IGNORE_CASE), "")
                    })
                } else {
                    m
                }
            }

            val startRepeatGridIndex = if (isDsJump) {
                val segnoMarker = currentMarkers.lastOrNull { m ->
                    (m.gridIndex ?: 0) <= jumpGridIndex && m.marker.any { it.contains("$") }
                }
                segnoMarker?.gridIndex ?: 0
            } else {
                0
            }
            val startRepeatRawTick = startRepeatGridIndex * 480L
            val fineMarker = currentMarkers.firstOrNull { m ->
                val gIdx = m.gridIndex ?: 0
                gIdx >= startRepeatGridIndex && gIdx <= jumpGridIndex && m.marker.any { text -> isFine.containsMatchIn(text.trim()) }
            }

            val endRepeatGridIndex = (fineMarker?.gridIndex ?: candidateGridIdx)
            val endRepeatRawTick = endRepeatGridIndex * 480L
            val shiftGridIndex = jumpGridIndex - startRepeatGridIndex
            val shiftInPitchTick: Int = shiftGridIndex * 60
            val pitchesBeforeJump = currentPitches.filter { (it.tick * 8L) <= jumpRawTick }

            val pitchesToRepeat = currentPitches.filter {
                val raw = it.tick * 8L
                raw >= startRepeatRawTick && raw <= endRepeatRawTick
            }
            val duplicatedPitches = pitchesToRepeat.map { pitch ->
                pitch.copy(tick = pitch.tick + shiftInPitchTick)
            }

            val repeatDurationGridIndex = endRepeatGridIndex - startRepeatGridIndex
            val durationShiftInPitchTick: Int = repeatDurationGridIndex * 60
            val shiftedPitchesAfterJump = currentPitches.filter { (it.tick * 8L) > jumpRawTick }.map { pitch ->
                pitch.copy(tick = pitch.tick + durationShiftInPitchTick)
            }

            currentPitches = pitchesBeforeJump + duplicatedPitches + shiftedPitchesAfterJump

            val markersBeforeJump = currentMarkers.filter { (it.gridIndex ?: 0) <= jumpGridIndex }
            val markersToRepeat = currentMarkers.filter {
                val gIdx = it.gridIndex ?: 0
                gIdx >= startRepeatGridIndex && gIdx <= endRepeatGridIndex
            }
            val duplicatedMarkers = markersToRepeat.map { m ->
                m.copy(gridIndex = (m.gridIndex ?: 0) + shiftGridIndex)
            }
            val shiftedMarkersAfterJump = currentMarkers.filter { (it.gridIndex ?: 0) > jumpGridIndex }.map { m ->
                m.copy(gridIndex = (m.gridIndex ?: 0) + repeatDurationGridIndex)
            }

            currentMarkers = markersBeforeJump + duplicatedMarkers + shiftedMarkersAfterJump
        }

        return Pair(currentPitches, currentMarkers)
    }

    fun process(
        pitches: List<MidiPitch>,
        markers: List<MidiMarkers> = emptyList(),
        initialBpm: Float = 120.0f,
        voiceInstruments: Map<Int, Int> = mapOf(1 to 0, 2 to 0, 3 to 0, 4 to 0),
        voiceVolumes: Map<Int, Int> = mapOf(1 to 127, 2 to 127, 3 to 127, 4 to 127),
        initialKey: String = "C",
        initialOffsetTicks: Long = 480L
    ) {
        val (effectivePitches, effectiveMarkers) = expandDaCapoAndSegno(pitches, markers)
        val lastTick = 0
        nextTick.clear()
        // addMetaMessage(0x59, 4, 2, 2,0)
        tick = 0
        setTempoMeta(initialBpm, 0)
        voiceInstruments.forEach { (voiceIndex, programNumber) ->
            setProgramChange(voiceNumber = voiceIndex, instrumentProgram = programNumber, tickPosition = 0L)
        }
        voiceVolumes.forEach { (voiceIndex, volumeValue) ->
            addControlChange(voiceNumber = voiceIndex, controller = 7, value = volumeValue, tickPosition = 0L)
        }
        var timeOffset = initialOffsetTicks
        val nuanceMap = mutableMapOf<Long, Int>()
        val fermataTicks = mutableSetOf<Long>()
        val textMetaMap = mutableMapOf<Long, MutableList<String>>()
        val keyChangeMap = mutableMapOf<Long, String>()
        val tempoChangeMap = mutableMapOf<Long, Float>()
        val hairpinMap = mutableMapOf<Long, Pair<String, Long>>()
        var pendingHairpinType: String? = null
        var pendingHairpinStartTick: Long? = null

        val markersByGrid = mutableMapOf<Long, MidiMarkers>()
        effectiveMarkers.forEach { m ->
            val gIdx = (m.gridIndex ?: 0) * 480L
            markersByGrid[gIdx] = m
        }

        val modulaRegex = Regex("""D(ô|o)?\s*dia\s*(C|Db|D|Eb|E|F|Gb|G|Ab|A|Bb|B)""", RegexOption.IGNORE_CASE)
        val tempoRegex = Regex("""^(?:♩|P)\s*[:=]\s*(\d+)""", RegexOption.IGNORE_CASE)

        effectiveMarkers.forEach { midiMarker ->
            val gridIdx = (midiMarker.gridIndex ?: 0) * 480L
            midiMarker.marker.forEach { text ->
                val cleanText = text.trim()
                val vel = getVelocityFromNuance(cleanText, -1)
                val tempoMatch = tempoRegex.find(cleanText)
                val modMatch = modulaRegex.find(cleanText)
                /* Les nuances */
                if (vel != -1) {
                    nuanceMap[gridIdx] = vel
                }

                /* tempo */
                if (tempoMatch != null) {
                    val bpmValue = tempoMatch.groupValues[1].toFloatOrNull()
                    if (bpmValue != null) tempoChangeMap[gridIdx] = bpmValue
                }
                if (text.contains("𝄐")) {
                    fermataTicks.add(gridIdx)
                }

                /* Modulation */
                if (modMatch != null) {
                    val targetKey = modMatch.groupValues[2]
                    keyChangeMap[gridIdx] = targetKey
                }

                /* Hairpins */
                val isCres = cleanText == "<" || cleanText.lowercase().startsWith("cres")
                val isDecres = cleanText == ">" || cleanText.lowercase().startsWith("decresc")

                if (isCres || isDecres) {
                    if (pendingHairpinStartTick != null && pendingHairpinType != null) {
                        val defaultEnd = pendingHairpinStartTick!! + (2 * 480L)
                        hairpinMap[pendingHairpinStartTick!!] = Pair(pendingHairpinType!!, defaultEnd)
                    }

                    pendingHairpinType = if (isCres) "<" else ">"
                    pendingHairpinStartTick = gridIdx
                } else if (cleanText == "=" && pendingHairpinStartTick != null && pendingHairpinType != null) {
                    hairpinMap[pendingHairpinStartTick!!] = Pair(pendingHairpinType!!, gridIdx)
                    pendingHairpinType = null
                    pendingHairpinStartTick = null
                }

                if (!isCres && !isDecres && cleanText != "<" && cleanText != ">" && cleanText != "=" && !cleanText.contains("𝄐") && vel == -1 && tempoMatch == null && modMatch == null) {
                    textMetaMap.getOrPut(gridIdx) { mutableListOf() }.add(text)
                }
            }
        }

        val processedFermataTicks = mutableSetOf<Long>()
        val pendingSustainOff = mutableListOf<Pair<Long, Int>>()



        val holdDuration = 480L *3 // 480L:2noire *2:3noir *4:ronde

        if (pendingHairpinStartTick != null && pendingHairpinType != null) {
            val defaultEnd = pendingHairpinStartTick!! + (2 * 480L)
            hairpinMap[pendingHairpinStartTick!!] = Pair(pendingHairpinType!!, defaultEnd)
        }
        var currentKey = initialKey
        var baseVelocity = Dynamic.MF.velocity
        var baseExpression = 64                // Expression MIDI standard (0 à 127)
        val stepExpressionDelta = 10
        val baseKeyIdx = Transpose.keyToNumber.indexOf(initialKey).coerceAtLeast(0)

        val stepDelta = 20
        val processedHairpins = mutableSetOf<Long>()

        val pitchesByTick = effectivePitches.groupBy { (it.tick) * 8L }.toSortedMap()
        var applyFermataOnNextTick = false

        pitchesByTick.forEach { (rawTick, eventsAtTick) ->

            /* Fermata CC*/
            val adjustedTickForRelease = rawTick + timeOffset
            var fermataStartTick: Long? = null
            val iterator = pendingSustainOff.iterator()
            while (iterator.hasNext()) {
                val (offTick, voiceNum) = iterator.next()
                if (offTick <= adjustedTickForRelease) {
                    addControlChange(voiceNumber = voiceNum, controller = 64, value = 0, tickPosition = offTick)
                    iterator.remove()
                }
            }

            // Gestion du point d'orgue "D.D"
            var isFermataAtThisTick = (fermataTicks.contains(rawTick) && !processedFermataTicks.contains(rawTick)) || applyFermataOnNextTick

            if (isFermataAtThisTick) {
                if (applyFermataOnNextTick) {
                    applyFermataOnNextTick = false
                } else {
                    processedFermataTicks.add(rawTick)
                    val gridIndexApprox = rawTick / 480L
                    val matchedMarker = markersByGrid[gridIndexApprox * 480L]
                    val templateInfo = matchedMarker?.template ?: ""

                    if (templateInfo.equals("D.D", ignoreCase = true)) {
                        applyFermataOnNextTick = true
                        isFermataAtThisTick = false
                    }
                }
            }


            /* Nuances */
            if (nuanceMap.containsKey(rawTick)) {
                baseVelocity = nuanceMap[rawTick] ?: Dynamic.MF.velocity
            }

            val adjustedTick = rawTick + timeOffset


            // hairpin
            hairpinMap.forEach { (startTick, pair) ->
                val (type, endTick) = pair
                if (rawTick >= endTick && !processedHairpins.contains(startTick)) {
                    if (type == "<") {
                        baseExpression = (baseExpression + stepDelta).coerceIn(0, 127)
                    } else if (type == ">") {
                        baseExpression = (baseExpression - stepDelta).coerceIn(0, 127)
                    }
                    processedHairpins.add(startTick)
                }
            }
            var currentExpression = baseExpression

            val activeHairpin = hairpinMap.entries.firstOrNull { (start, pair) ->
                rawTick >= start && rawTick < pair.second
            }

            if (activeHairpin != null) {
                val startTick = activeHairpin.key
                val (type, endTick) = activeHairpin.value

                if (endTick > startTick) {
                    val progress = (rawTick - startTick).toDouble() / (endTick - startTick).toDouble()

                    if (type == "<") {
                        currentExpression = (baseExpression + (stepExpressionDelta * progress)).toInt().coerceIn(0, 127)
                    } else if (type == ">") {
                        currentExpression = (baseExpression - (stepExpressionDelta * progress)).toInt().coerceIn(0, 127)
                    }

                    (1..4).forEach { voiceNum ->
                        addControlChange(voiceNumber = voiceNum, controller = 11, value = currentExpression, tickPosition = rawTick)
                    }
                }
            }

            val pendingTempoTicks = tempoChangeMap.keys.filter { it <= rawTick }.sorted()
            pendingTempoTicks.forEach { tempoRawTick ->
                val newBpm = tempoChangeMap[tempoRawTick] ?: initialBpm
                val tempoAdjustedTick = tempoRawTick + timeOffset

                setTempoMeta(newBpm, tempoAdjustedTick.toInt())
                tempoChangeMap.remove(tempoRawTick)
            }

            val pendingKeyTicks = keyChangeMap.keys.filter { it <= rawTick }.sorted()
            pendingKeyTicks.forEach { keyRawTick ->
                val targetKey = keyChangeMap[keyRawTick] ?: initialKey
                currentKey = targetKey

                val keyAdjustedTick = keyRawTick + timeOffset
                val keyIdx = Transpose.keyToNumber.indexOf(targetKey)

                if (keyIdx != -1) {
                    val sf = Transpose.keyToArmature[keyIdx]
                    val keyBytes = byteArrayOf(sf.toByte(), 0.toByte())

                    addMetaMessage(0x59, keyAdjustedTick.toInt(), 2, keyBytes)
                }
                keyChangeMap.remove(keyRawTick)
            }

            val pendingTextTicks = textMetaMap.keys.filter { it <= rawTick }.sorted()
            pendingTextTicks.forEach { textRawTick ->
                val textAdjustedTick = textRawTick + timeOffset

                textMetaMap[textRawTick]?.forEach { annotationText ->
                    addTextMeta(text = annotationText, tickPosition = textAdjustedTick, metaType = 0x06)
                }
                textMetaMap.remove(textRawTick)
            }

            eventsAtTick.forEach { noteEvent ->
                val currentKeyIdx = Transpose.keyToNumber.indexOf(currentKey).coerceAtLeast(0)
                val transpositionSemitones = currentKeyIdx - baseKeyIdx

                /*if (noteEvent.voiceNumber == 1) {
                    val gridIndexApprox = rawTick / 480L
                    val matchedMarker = markersByGrid[gridIndexApprox * 480L]
                    val templateInfo = matchedMarker?.template ?: "N/A"
                    val markersInfo = matchedMarker?.marker?.joinToString(", ") ?: "Aucun"

                    println(String.format("RawTick: %-6d | AdjTick: %-6d | Note(MIDI): %-4s | Template: %-10s | Markers: [%s]",
                        rawTick, adjustedTick, noteEvent.pitch, templateInfo, markersInfo))
                }*/

                if (noteEvent.metaType > 0) {
                    addMetaMessage(noteEvent.metaType, adjustedTick.toInt(), noteEvent.metaByteSize, noteEvent.metaBytes)
                } else if (noteEvent.pitch != "") {
                    val finalTransposedPitch = noteEvent.pitch.toInt() + transpositionSemitones
                    addNote(noteEvent.voiceNumber, finalTransposedPitch, baseVelocity, adjustedTick)
                }
            }

            fermataStartTick?.let { startTick ->
                val offTickTarget = startTick + holdDuration
                (1..4).forEach { v ->
                    addControlChange(voiceNumber = v, controller = 64, value = 127, tickPosition = startTick)
                    pendingSustainOff.add(Pair(offTickTarget, v))
                }
                timeOffset += holdDuration
            }
        }

        tempoChangeMap.forEach { (tempoRawTick, bpm) ->
            val tempoAdjustedTick = tempoRawTick + timeOffset
            setTempoMeta(bpm, tempoAdjustedTick.toInt())
        }
        tempoChangeMap.clear()


        pendingSustainOff.forEach { (offTick, voiceNum) ->
            addControlChange(voiceNumber = voiceNum, controller = 64, value = 0, tickPosition = offTick)
        }
        pendingSustainOff.clear()
    }

    fun getVelocityFromNuance(markerText: String, defaultVelocity: Int = -1): Int {
        val dynamic = Dynamic.fromLabel(markerText)
        if (dynamic != null) {
            return dynamic.velocity
        }
        return -1
    }
    fun addTextMeta(text: String, tickPosition: Long, metaType: Int = 0x01) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        addMetaMessage(
            type = metaType,
            tick = tickPosition.toInt(),
            nbData = bytes.size,
            metaBytes = bytes
        )
    }
}