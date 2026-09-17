package mg.dot.feufaro.midi

import SharedScreenModel
import com.russhwolf.settings.Settings
import kotlinx.coroutines.*
import mg.dot.feufaro.provideSettings
import mg.dot.feufaro.solfa.Transpose
import java.io.File
import javax.sound.midi.*
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.FloatControl

actual class FMediaPlayer actual constructor(
    private val filename: String,
    private val sharedScreenModel: SharedScreenModel,
    private val onFinished: () -> Unit
) {
    private var sequencer: Sequencer? = try {
        MidiSystem.getSequencer(false)
    } catch (e: Exception){

        println("Erreur impossible obtenir  ${e.message}")
        null
    }

    private val prefs: Settings = provideSettings()
    private var synthetizer = MidiSystem.getSynthesizer() as Synthesizer?

    private var pointA: Long = -1L
    private var pointB: Long = -1L
    private var isLoopingAB: Boolean = false

    private val voiceVolumes = FloatArray(4) { 127f }
    private var currentGlobalVolume: Float = 0.8f
    private var currentDynamicVelocity: Int = Dynamic.MF.velocity
    private var currentDynamicFactor: Float = Dynamic.MF.factor

    private var targetBpm: Float = sharedScreenModel.currentBpmFlow.value
    private var initialBpm: Float = sharedScreenModel.currentBpmFlow.value
    private val playerScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var abJob: Job? = null

    private var navigationJob: Job? = null

    private var isInTempoChange: Boolean = false
    private var tempoChangeJob: Job? = null
    private data class NavigationStep(
        val marker: String,
        val gridIndex: Int,          // L'ancre absolue
        val targetGrid: Int = 0,
        val isHold: Boolean = false, // point d'orgue
        var alreadyDone: Boolean = false, // done
        var beatInDC: Int = 1,  // temps note sur le marker
        val dynamic: Dynamic?= null, // velocité
        // hairpin
        val hairPin: Char? = null,
        val hairPinEndGrid: Int = -1,
        val hairPinFromFactor: Float = 1.0f,
        val hairPinToFactor: Float = 1.0f,
        val isFin: Boolean = false,  // Farany D.C.
        var finActive: Boolean =false,
        // rit & rall
        val isTempoChange: Boolean = false,
        val tempoType: String = "",
        val endGridForTempo: Int = -1,
        val targetTempoMultiplier: Float = 0.6f,
        val newBpm: Float? = null,
        val newKey: String? = null

    )
    private val navigationSteps = mutableListOf<NavigationStep>()

    private var boundModel: SharedScreenModel? = null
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
            stripTempoEvents(mySequence)
            sequencer?.tempoFactor = 1.0f
            loadVoiceVolumes()
            applyVoiceStates()
            loadSavedInstrumentsToPlayer(this)
            sequencer?.addMetaEventListener { meta ->
                if(meta.type == 47){
                    if (isLoopingAB) {
                        val resolution = sequencer?.sequence?.resolution?.toDouble() ?: 60.0
                        val gridA = (pointA / resolution).toInt()
                        seekToGrid(gridA)
                        if (sequencer?.isRunning == false) {
                            sequencer?.start()
                        }
                        return@addMetaEventListener
                    }
                    val totalGrids = (sequencer!!.sequence.tickLength / sequencer!!.sequence.resolution).toInt()
                    val currentGrid = (sequencer!!.tickPosition / sequencer!!.sequence.resolution).toInt()
                    val pendingDc = getPendingDcStep()

                    val isDcNearEnd = pendingDc != null && (totalGrids - pendingDc.gridIndex) <= 2

                    if (isDcNearEnd) {
                        println("onFinished : DC pending → saut direct vers ${pendingDc.targetGrid}")
                        pendingDc.alreadyDone = true
                        seekToGrid(pendingDc.targetGrid)
                        play()
                    } else {
                        onFinished()
                    }
                }
            }
        } else {
            // Créeons une fichier vide au 1er lancement de l'application, après MidiWriterKotlin l'écrasera
            val f0file = File(filename)
            f0file.createNewFile()
        }
    }

    private fun stripTempoEvents(sequence: Sequence) {
        for (track in sequence.tracks) {
            val eventsToRemove = mutableListOf<javax.sound.midi.MidiEvent>()
            for (i in 0 until track.size()) {
                val event = track.get(i)
                val message = event.message
                if (message is MetaMessage && message.type == 0x51) { // 0x51 = Set Tempo
                    eventsToRemove.add(event)
                }
            }
            eventsToRemove.forEach { track.remove(it) }
        }
    }
    private fun applyBpm() {
        sequencer?.tempoInBPM = targetBpm
        sequencer?.tempoFactor = 1.0f
    }
    private fun forceTempo(bpm: Double) {
        sequencer?.tempoInBPM = bpm.toFloat()
        sequencer?.tempoFactor = 1.0f
    }
    private fun resetNavigationFlags() {
        navigationSteps.forEach { it.alreadyDone = false }
    }

    private var dynamicJob: Job? = null

    private fun applyDynamicSmooth(targetFactor: Float, durationMs: Long = 300L) {
        dynamicJob?.cancel()
        dynamicJob = playerScope.launch {
            val startFactor = currentDynamicFactor
            val steps = 30
            val stepMs = durationMs / steps

            for (i in 1..steps) {
                val progress = i.toFloat() / steps
                val smooth = progress * progress * (3f - 2f * progress)

                currentDynamicFactor = startFactor + (targetFactor - startFactor) * smooth
                applyVoiceStates()
                delay(stepMs)
            }
            currentDynamicFactor = targetFactor
            applyVoiceStates()
        }
    }
    private fun applyDynamic(dynamic: Dynamic) {
        val targetFactor = when (dynamic) {
            Dynamic.MF -> 1.0f
            else       -> dynamic.factor
        }
        println("applyDynamic → ${dynamic.label} | ${currentDynamicFactor} → $targetFactor")
        applyDynamicSmooth(targetFactor, durationMs = 300L)
    }
    private fun extractDynamic(marker: String): Dynamic? {
        val clean = marker.trim().removeSuffix("=").trim()
        return Dynamic.entries.firstOrNull { it.label == clean }
    }
    fun factorToDynamic(factor: Float): Dynamic = Dynamic.entries.minByOrNull { kotlin.math.abs(it.factor - factor) } ?: Dynamic.MF
    fun nextDynamic(currentFactor: Float, symbol: Char): Float {
        val current = factorToDynamic(currentFactor)
        val index   = Dynamic.entries.indexOf(current)
        return if (symbol == '<') {
            Dynamic.entries.getOrElse(index + 1) { Dynamic.FFF }.factor
        } else {
            Dynamic.entries.getOrElse(index - 1) { Dynamic.PPP }.factor
        }
    }
    private fun applyCrescendo(fromFactor: Float, toFactor: Float, durationMs: Long) {
        dynamicJob?.cancel()
        dynamicJob = playerScope.launch {
            val steps  = 40
            val stepMs = (durationMs / steps).coerceAtLeast(10L)

            for (i in 1..steps) {
                val progress = i.toFloat() / steps
                val smooth   = progress * progress * (3f - 2f * progress) // ease in-out
                currentDynamicFactor = fromFactor + (toFactor - fromFactor) * smooth
                applyVoiceStates()
                delay(stepMs)
            }
            currentDynamicFactor = toFactor
            applyVoiceStates()
            println("applyCrescendo terminé → factor=$currentDynamicFactor")
        }
    }
    private fun applyTempoChange(
        startBpm: Float,
        endBpm: Float,
        durationMs: Long,
        tempoType: String
    ) {
        tempoChangeJob?.cancel()
        isInTempoChange = true
        tempoChangeJob = playerScope.launch {
            val steps = 50
            val stepMs = (durationMs / steps).coerceAtLeast(20L)
            val startTime = System.currentTimeMillis()

            for (i in 1..steps) {
                val elapsed = System.currentTimeMillis() - startTime
                val progress = (elapsed.toFloat() / durationMs).coerceIn(0f, 1f)
                val smooth = progress * progress * (3f - 2f * progress)  // ease-in-out
                val currentBpm = startBpm + (endBpm - startBpm) * smooth

                sequencer?.tempoInBPM = currentBpm

                delay(stepMs)
                if (!isActive) break
            }

            sequencer?.tempoInBPM = endBpm
            isInTempoChange = false
        }
    }

    private fun resetTempoToNormal() {
        if (sequencer?.tempoInBPM != targetBpm) {
//            println("Retour au tempo normal: ${sequencer?.tempoInBPM} → $targetBpm BPM")
            applyTempoChange(
                startBpm = sequencer?.tempoInBPM ?: targetBpm,
                endBpm = targetBpm,
                durationMs = 800L,
                tempoType = "Retour tempo"
            )
        }
    }
    private fun prepareNavigation(sharedScreenModel: SharedScreenModel) {
        val metadataList = sharedScreenModel.getFullMarkers()
        navigationSteps.clear()
        var lastSegno = 0
        var lastFactor = Dynamic.MF.factor
        val ritRegex = Regex("""rit\.?|ritard\.?|ritenuto\.?|ritardando""", RegexOption.IGNORE_CASE)
        val rallRegex = Regex("""rall\.?|rallent\.?|rallentando""", RegexOption.IGNORE_CASE)
        val modulaRegex = Regex("""D(ô|o)?\s*dia\s*(C|Db|D|Eb|E|F|Gb|G|Ab|A|Bb|B)""", RegexOption.IGNORE_CASE)
        val tempoRegex = Regex("""^(?:♩|P)\s*[:=]\s*(\d+)""", RegexOption.IGNORE_CASE)

        metadataList.forEach { midiMarker ->
            val currentIndex = midiMarker.gridIndex ?: 0
            val markerList = midiMarker.marker
            val last_grid = sharedScreenModel.getTotalGridCount()
            val hairPins = sharedScreenModel.getHairPins()

            val dsRegex = Regex("""D\.?S\.?""")
            val dcRegex = Regex("""D\.?C\.?""")
            val dsGPattern = Regex("""D\.?S\.?_GROUP_PART""")
            val dcGPattern = Regex("""D\.?C\.?_GROUP_PART""")
            val finReg    = Regex("""(fine|fin|farany|end)""", RegexOption.IGNORE_CASE)

           var i = 0
            while(i < markerList.size) {
                val marker = markerList[i]
                val mTrim = marker.trim()
                val nextTrim = markerList.getOrNull(i + 1)?.trim() ?: ""

                val hasDs = dsRegex.containsMatchIn(mTrim)
                val hasDc = dcRegex.containsMatchIn(mTrim)
                val hasFin = finReg.containsMatchIn(mTrim) || finReg.containsMatchIn(nextTrim)
                val isDcFin = hasDc && hasFin
                val isDsFin = hasDs && hasFin

                // Changement de Tempo ♩=
                val tempoMatch = tempoRegex.find(mTrim)
                if (tempoMatch != null) {
                    val bpmVal = tempoMatch.groupValues[1].toFloatOrNull()
                    if (bpmVal != null) {
                        navigationSteps.add(
                            NavigationStep(
                                marker = mTrim,
                                gridIndex = currentIndex,
                                newBpm = bpmVal
                            )
                        )
                        println("Changement de BPM mémorisé à la grille $currentIndex -> $bpmVal BPM")
                    }
                }

                // ModulationDo dia C
                val modMatch = modulaRegex.find(mTrim)
                if (modMatch != null) {
                    val targetKey = modMatch.groupValues[2]
                    navigationSteps.add(
                        NavigationStep(
                            marker = mTrim,
                            gridIndex = currentIndex,
                            newKey = targetKey
                        )
                    )
                    println("Modulation mémorisée à la grille $currentIndex -> $targetKey")
                }

                when {
                    //DSFin
                    isDsFin || isDcFin -> {
                        val target = if (lastSegno > 0) lastSegno else 0
                        val combinedMarker = "$mTrim$nextTrim"

                        navigationSteps.add(
                            NavigationStep(
                                marker = combinedMarker,
                                gridIndex = currentIndex,
                                targetGrid = target
                            )
                        )
                        println("Lien $combinedMarker créé : Saut à $currentIndex vers Segno $target")

                        i += 2
                        continue
                    }
                    // segno
                    marker.contains("$") -> {
                        lastSegno = currentIndex
                        println("Cible ($) mémorisée au $lastSegno")
                    }
                    // Point d'orgue
                    marker.contains("\uD834\uDD10") -> {
                        val beat = if (midiMarker.note.contains('•')) 2 else 1 // demi-ton sur .) ou non
                        navigationSteps.add(
                            FMediaPlayer.NavigationStep(
                                marker,
                                currentIndex,
                                isHold = true,
                                beatInDC = beat
                            )
                        )
                        println("Point d'orgue (\uD834\uDD10) mémorisée au grille n° ${midiMarker.gridIndex}")
                    }
                    // Rit ...
                    ritRegex.containsMatchIn(marker) -> {
                        val endGrid = if (midiMarker.lastCallerMarker == 0) last_grid else midiMarker.lastCallerMarker

                        navigationSteps.add(
                            NavigationStep(
                                marker = marker,
                                gridIndex = currentIndex,
                                isTempoChange = true,
                                tempoType = "rit",
                                endGridForTempo = endGrid,
                                targetTempoMultiplier = 0.55f // 55% du tempo initial
                            )
                        )
                        println("Ritardando mémorisé à grille $currentIndex jusqu'à $endGrid")
                    }
                    //Rall
                    rallRegex.containsMatchIn(marker) -> {
                        val endGrid = last_grid

                        navigationSteps.add(
                            NavigationStep(
                                marker = marker,
                                gridIndex = currentIndex,
                                isTempoChange = true,
                                tempoType = "rall",
                                endGridForTempo = endGrid,
                                targetTempoMultiplier = 0.50f // 50% du tempo initial
                            )
                        )
                        println("Rallentando mémorisé à grille $currentIndex jusqu'à $endGrid")
                    }
                    //DS
                    dsRegex.matches(mTrim) -> {
                        val target = if (lastSegno > 0) lastSegno else 0

                        navigationSteps.add(
                            NavigationStep(
                                marker,
                                currentIndex,
                                targetGrid = target
                            )
                        )
                        println("Lien DS créé : Saut immédiat à ${midiMarker.gridIndex} vers Segno $target")
                    }
                    //DC
                    dcRegex.matches(mTrim) -> {
                        println("dernier grille $last_grid")
                        var indx = if ((last_grid - currentIndex) <= 0) {
                            currentIndex /*- 1*/
                        } else currentIndex
                        navigationSteps.add(
                            NavigationStep(
                                marker,
                                indx,
                                targetGrid = 0
                            )
                        )
                        println("Lien DC créé : $marker à $indx vers le début")
                    }
                    // Farany
                    finReg.containsMatchIn(mTrim) -> {
                        val hasDcOrDsAfter = metadataList.any { m ->
                            val after = (m.gridIndex ?: 0) > currentIndex

                            println(
                                "grid=${m.gridIndex}, current=$currentIndex, after=$after"
                            )

                            val hasMarker = m.marker.any { mk ->
                                dcRegex.containsMatchIn(mk) || dsRegex.containsMatchIn(mk)
                            }

                            println("after=$after, hasMarker=$hasMarker, result=${after && hasMarker}")

                            after && hasMarker
                        }

                        if (hasDcOrDsAfter) {
                            navigationSteps.add(
                                NavigationStep(
                                    marker = marker,
                                    gridIndex = currentIndex,
                                    targetGrid = last_grid,
                                    isFin = true,
                                    finActive = false
                                )
                            )
                            println("Farany mémorisé à la grille $currentIndex")
                        } else {
                            val verse = sharedScreenModel.stanza.value
                            val verses = sharedScreenModel.nbStanzas.value
                            println("$verse == $verses")
                            navigationSteps.add(
                                NavigationStep(
                                    marker="${marker}_STZ",
                                    gridIndex = currentIndex,
                                    isFin = true,
                                    finActive = if(verse == verses) false else true
                                )
                            )
                        }
                    }
                    // velocité
                    extractDynamic(marker) != null && mTrim != "=" -> {
                        val dyn = extractDynamic(marker) ?: return@forEach
                        lastFactor = when (dyn) {
                            Dynamic.MF -> 1.0f
                            else -> dyn.factor
                        }
                        navigationSteps.add(
                            NavigationStep(
                                marker = marker,
                                gridIndex = currentIndex,
                                dynamic = dyn
                            )
                        )
                        println("Dynamique '${dyn.label}' (vel=${dyn.velocity}) mémorisée à la grille $currentIndex")
                    }
                    // Soufflet
                    mTrim == "<" || mTrim == ">" ||
                            mTrim.contains("cres", ignoreCase = true) ||
                            mTrim.contains("dim", ignoreCase = true) -> {
                        val symbol = when {
                            mTrim == "<" -> '<'
                            mTrim == ">" -> '>'
                            mTrim.contains("cres", ignoreCase = true) -> '<'
                            mTrim.contains("dim", ignoreCase = true) -> '>'
                            else -> return@forEach
                        }
                        val pair = hairPins.find { it.startGrid == currentIndex } ?: return@forEach

                        val dynBefore = navigationSteps
                            .filter { it.dynamic != null && it.gridIndex <= currentIndex }
                            .maxByOrNull { it.gridIndex }?.dynamic ?: Dynamic.MF

                        val dynAfter = metadataList
                            .filter { m -> (m.gridIndex ?: 0) >= pair.endGrid }
                            .mapNotNull { m ->
                                val label = m.marker.firstOrNull { mk -> Dynamic.entries.any { d -> d.label == mk.trim() } }
                                val dynamic = label?.let { l -> Dynamic.entries.find { d -> d.label == l.trim() } }
                                if (dynamic != null) (m.gridIndex ?: 0) to dynamic else null
                            }
                            .minByOrNull { it.first }
                            ?.second


                        val explicitDynAfter = metadataList
                            .filter { m -> (m.gridIndex ?: 0) >= pair.endGrid }
                            .mapNotNull { m ->
                                val dynamic = m.marker.firstNotNullOfOrNull { mk -> extractDynamic(mk) }
                                if (dynamic != null) (m.gridIndex ?: 0) to dynamic else null
                            }
                            .minByOrNull { it.first }
                            ?.second


                        val fromFactor = lastFactor
                        val toFactor = when {
                            explicitDynAfter != null && symbol == '<' && explicitDynAfter.factor > fromFactor -> {
                                explicitDynAfter.factor
                            }

                            explicitDynAfter != null && symbol == '>' && explicitDynAfter.factor < fromFactor -> {
                                explicitDynAfter.factor
                            }

                            else -> nextDynamic(fromFactor, symbol)
                        }
                        lastFactor = toFactor

                        navigationSteps.add(
                            NavigationStep(
                                marker = mTrim,
                                gridIndex = currentIndex,
                                hairPin = symbol,
                                hairPinEndGrid = pair.endGrid,
                                hairPinFromFactor = fromFactor,
                                hairPinToFactor = toFactor
                            )
                        )
                        println("NavigationStep HairPin '$symbol' : $currentIndex→${pair.endGrid} | ${fromFactor})→${toFactor})")
                    }
                }
                i++
            }
        }
    }
    private fun getPendingDcStep(): NavigationStep? {
        return navigationSteps.firstOrNull { step ->
            !step.alreadyDone &&
                    step.hairPin == null &&
                    step.dynamic == null &&
                    !step.isHold
                    && !step.isFin
        }
    }
    private fun startNavigationMonitor(sharedScreenModel: SharedScreenModel) {
        var dcDone = sharedScreenModel.getDcDone()
        val dsDone = sharedScreenModel.getDsDone()

        navigationJob?.cancel()
        navigationJob = playerScope.launch(Dispatchers.Default) {
            sharedScreenModel.activeIndex.collect { currentIndex ->
//                println("bpm:$targetBpm _ ${sequencer?.tempoInBPM}| Index en mémoire : $availableIndices")
//                println("i $currentIndex  ")

                if (sequencer?.isRunning == true) {
                    if (Math.abs(sequencer!!.tempoInBPM - targetBpm) > 0.1) {
                        forceTempo(targetBpm.toDouble())
                    }
                    if (currentIndex < 0) return@collect

                    val currentSteps = navigationSteps.filter {
                        it.gridIndex == currentIndex && !it.alreadyDone
                    }.sortedBy { step ->
                        when {
                            step.isHold -> 0
                            step.newBpm != null || step.newKey != null || step.isFin -> 1
                            step.isTempoChange || step.hairPin != null || step.dynamic != null -> 2
                            else -> 3
                        }
                    }
                    for (step in currentSteps) {
                        if (Math.abs(sequencer!!.tempoInBPM - targetBpm) > 0.1 && !isInTempoChange) {
                            forceTempo(targetBpm.toDouble())
                        }
                        when {
                            //♩
                            step.newBpm != null -> {
                                step.alreadyDone = true
                                println("Exécution changement de tempo : ${step.newBpm} BPM à la grille $currentIndex")
                                targetBpm = step.newBpm
                                forceTempo(targetBpm.toDouble())
                                sharedScreenModel.setBpmFlow(step.newBpm)
                            }

                            // Modulation
                            step.newKey != null -> {
                                step.alreadyDone = true
                                //println("Exécution modulation vers tonalité ${step.newKey} à la grille $currentIndex")
                                val baseKeyIdx = Transpose.keyToNumber.indexOf("C").coerceAtLeast(0)
                                val targetKeyIdx = Transpose.keyToNumber.indexOf(step.newKey).coerceAtLeast(0)
                                val semitonesShift = targetKeyIdx - baseKeyIdx

                                val pitchBendValue = (8192 + (semitonesShift * 2048)).coerceIn(0, 16383)

                                try {
                                    val synth = synthetizer
                                    if (synth != null) {
                                        val channels = synth.channels
                                        if (channels != null) {
                                            val count = if (channels.size < 4) channels.size else 4
                                            for (i in 0 until count) {
                                                val channel: MidiChannel? = channels[i]
                                                channel?.setPitchBend(pitchBendValue)
                                            }
                                        }
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                            step.isFin -> {
                                if(step.finActive) {
                                    step.alreadyDone = true
//                                    println("Farany passage → FIN à grille $currentIndex")
                                    sequencer?.stop()
                                    sequencer?.tempoFactor = 1f
                                    synthetizer?.channels?.forEach {
                                        it?.controlChange(64, 0)
                                        it?.controlChange(123, 0)
                                    }
                                    onFinished()
                                }
                            }
                            // Point d'orgue
                            step.isHold -> {
                                val currentBpm = sequencer?.tempoInBPM ?: targetBpm
                                val beatMs = (60_000 / currentBpm).toLong()
                                val holdDuration = if (step.beatInDC == 2) beatMs / 2 else beatMs * 2

                                println("POINT D'ORGUE sur Grille $currentIndex | Durée: ${holdDuration}ms")

                                synthetizer?.channels?.forEach { it?.controlChange(64, 127) }
                                val previousFactor = sequencer?.tempoFactor ?: 1.0f
                                sequencer?.tempoFactor = 0.0001f

                                delay(holdDuration)

                                sequencer?.tempoFactor = previousFactor
                                synthetizer?.channels?.forEach { it?.controlChange(64, 0) }
                            }

                            //Soufflet
                            step.hairPin != null -> {
                                val resolution = sequencer?.sequence?.resolution?.toLong() ?: 60L
                                val gridDistance = (step.hairPinEndGrid - step.gridIndex).coerceAtLeast(1)
                                val beatDurationMs = (60_000L / targetBpm).toLong()
                                val durationMs = (gridDistance * beatDurationMs).coerceIn(200L, 5000L)

                                println("HairPin '${step.hairPin}' grille ${step.gridIndex}→${step.hairPinEndGrid} | ${step.hairPinFromFactor}→${step.hairPinToFactor} | durée=${durationMs}ms")

                                applyCrescendo(
                                    fromFactor = step.hairPinFromFactor,
                                    toFactor   = step.hairPinToFactor,
                                    durationMs = durationMs
                                )
                            }

                            //Rit | Rall
                            step.isTempoChange -> {
                                step.alreadyDone = true
                                val currentBpm = sequencer?.tempoInBPM ?: targetBpm
                                val endBpm = targetBpm * step.targetTempoMultiplier
                                val gridDistance = (step.endGridForTempo - step.gridIndex).coerceAtLeast(1)
                                val beatDurationMs = (60_000L / targetBpm).toLong()
                                val durationMs = (gridDistance * beatDurationMs).coerceIn(1000L, 8000L)

//                                println("${step.tempoType.uppercase()} : Grille ${step.gridIndex} → ${step.endGridForTempo}")
//                                println("  ${currentBpm} BPM → $endBpm BPM sur ${durationMs}ms")

                                applyTempoChange(
                                    startBpm = currentBpm,
                                    endBpm = endBpm,
                                    durationMs = durationMs,
                                    tempoType = step.tempoType
                                )
                            }
                            //velocity
                            step.dynamic != null -> {
                                applyDynamic(step.dynamic)
                            }
                            else -> {
                                // $ dc ds ...
                                step.alreadyDone = true

                                val currentBpm = targetBpm
                                val beatDuration = (60_000 / currentBpm).toLong()
                                println("avant de sauter bpm=$targetBpm")

                                synthetizer?.channels?.forEach { it?.controlChange(64, 127) }
                                sequencer?.tempoFactor = 0.0001f
                                delay(beatDuration)

                                //                            println("et là je saut vers ${step.targetGrid}")
                                seekToGrid(step.targetGrid)
                                synthetizer?.channels?.forEach { it?.controlChange(64, 0) }
                                sequencer?.tempoFactor = 1f

                                navigationSteps.filter { it.isFin && step.gridIndex > it.gridIndex }
                                    .forEach {
                                        it.finActive = true
                                        it.alreadyDone  = false
                                    }
                                if (sequencer?.isRunning == false) {
                                    sequencer?.tempoInBPM = targetBpm
                                    sequencer?.start()
                                }
                                //                            println("Après de sauter bpm=$targetBpm")
                            }
                        }
                    }
                }
            }
        }
    }
    private var syncJob: Job? = null

    private fun startSyncLoop(sharedScreenModel: SharedScreenModel) {
        syncJob?.cancel()
        syncJob = playerScope.launch(Dispatchers.Default) {
            while (isActive) {
                if (sequencer?.isRunning == true) {
                    val gridStep = 60L
                    val gridIndex = (sequencer!!.tickPosition / gridStep).toInt()
                    sharedScreenModel.updateActiveIndexByIndex(gridIndex)
                }
                delay(20)
            }
        }
    }
    actual fun seekToGrid(gridIndex: Int) {
        val gridStep = 60.0
        val tick = (gridIndex.toDouble() * gridStep).toLong()
        sequencer?.tickPosition = tick

        applyBpm()
        // Voir les velocity avant
        val lastDynamic = navigationSteps
            .filter { it.dynamic != null && it.gridIndex <= gridIndex }
            .maxByOrNull { it.gridIndex }
            ?.dynamic ?: Dynamic.MF
        currentDynamicFactor = lastDynamic.factor
        applyVoiceStates()
    }

    private fun getCountInBeats(measureStr: String): Int {
        val firstNumeratorChar = measureStr.substringBefore('/').trim()
        return firstNumeratorChar.toIntOrNull() ?: 4
    }
    actual fun play(){
        if (sequencer?.isOpen == true) {
            var currentTick = sequencer?.tickPosition ?: 0L

            if (isLoopingAB && pointA != -1L) {
                if (currentTick < pointA || currentTick >= pointB) {
                    val gridStep = 60.0
                    val gridIndexA = (pointA / gridStep).toInt()
                    seekToGrid(gridIndexA)
                    currentTick = sequencer?.tickPosition ?: pointA
                }
            }

            if (currentTick == 0L) {
                resetNavigationFlags()
                /*targetBpm = initialBpm
                forceTempo(initialBpm.toDouble())
                boundModel?.setBpmFlow(initialBpm)*/
            }
            val countInEnable = prefs.getBoolean("isCountIn", true)

            val isStartingFromBeginning = (currentTick == 0L)
            val isStartingFromLoopA = (isLoopingAB && currentTick == pointA)

            if ((isStartingFromBeginning || isStartingFromLoopA) && countInEnable) {
                playCountIn()
            } else {
                startMidiPlayback()
            }
        }
    }
    private var countInJob: Job? = null

    private fun playCountIn() {
        val nbMeasure = sharedScreenModel.measureInt.value
        val nbSilent = sharedScreenModel.silentDurationBefore.value
        countInJob?.cancel()
        countInJob = playerScope.launch(Dispatchers.Default) {
            if (sequencer?.isOpen == true && synthetizer?.isOpen == true) {
                val bpm = targetBpm
                val beatDurationMs = (60_000L / bpm).toLong()

                val metronomeChannel = synthetizer?.channels?.getOrNull(9)
                val noteEvent = 42
                val velocity = 100

                val originalMeasure = sharedScreenModel.measureInt.value
                val nbSilent = sharedScreenModel.silentDurationBefore.value

                val adjustedMeasure = when {
                    originalMeasure == 6 -> 3
                    originalMeasure % 2 != 0 && originalMeasure > 3 -> 3
                    originalMeasure % 2 == 0 && originalMeasure > 4 -> 4
                    else -> originalMeasure
                }

                val anacrouseBeats = nbSilent / 4
                val totalBeats = if(anacrouseBeats > 5) anacrouseBeats else adjustedMeasure + anacrouseBeats
                println("Décompte total : $totalBeats bips ($adjustedMeasure de préparation + $anacrouseBeats d'anacrouse [$nbSilent / $4 ]) à $bpm BPM")

                val isEvenMeasure = adjustedMeasure in setOf(2, 4, 8)

                if (isEvenMeasure) {
                    for (i in 1..2) {
                        metronomeChannel?.noteOn(noteEvent, velocity)
                        delay(100)
                        metronomeChannel?.noteOff(noteEvent)

                        val slowDuration = beatDurationMs * 2
                        delay((slowDuration - 100).coerceAtLeast(0L))
                    }

                    val remainingBeats = if(anacrouseBeats == 0) 4 else anacrouseBeats
                    for (i in 1..remainingBeats) {
                        val currentNote = if (i == remainingBeats) 38 else noteEvent

                        metronomeChannel?.noteOn(currentNote, velocity)
                        delay(100)
                        metronomeChannel?.noteOff(currentNote)

                        delay((beatDurationMs - 100).coerceAtLeast(0L))
                    }

                } else {
                    for (i in 1..totalBeats) {
                        val currentNote = if (i == adjustedMeasure) 38 else noteEvent

                        metronomeChannel?.noteOn(currentNote, velocity)
                        delay(100)
                        metronomeChannel?.noteOff(currentNote)

                        delay((beatDurationMs - 100).coerceAtLeast(0L))
                    }
                }

                withContext(Dispatchers.Main) {
                    startMidiPlayback()
                }
            }
        }
    }
    private fun startMidiPlayback() {
        if (sequencer?.isOpen == true){
            applyBpm()
            sequencer?.start()
            println("La sequence vient d etre lancé ${sequencer?.isRunning}")
//            sequencer!!.open()
        }
    }
    actual fun pause(){
        countInJob?.cancel()
        sequencer?.stop()
    }
    actual fun requestSync(sharedScreenModel: SharedScreenModel) {
        val seq = sequencer?.sequence
        if (seq != null) {
            syncTuoWithMidi(seq, sharedScreenModel)
        }
    }

    actual fun syncNavigationMonitor(sharedScreenModel: SharedScreenModel) {
        this.boundModel = sharedScreenModel
        prepareNavigation(sharedScreenModel)
        startNavigationMonitor(sharedScreenModel)
        startSyncLoop(sharedScreenModel)
    }

    fun syncTuoWithMidi(sequence: Sequence, sharedScreenModel: SharedScreenModel) {
        val timestamps = mutableListOf<Long>()
        val resolution = sequence.resolution.toDouble()
        val bpm = targetBpm/*sequencer?.tempoInBPM?.toDouble() ?: 120.0*/
        val usPerTick = (60_000_000.0 / bpm) / resolution

        // détecter par 60 ticks càd par un temp (noir)
        val totalTicks = sequence.tickLength
        val step = 60L
        for (tick in 0..totalTicks step step) {
            val microsecond = (tick * usPerTick).toLong()
            timestamps.add(microsecond)
//            println("Note detectée au grille: ${tick/60} -> Temps: ${microsecond / 1000} ms")
        }

        val sortedList = timestamps.sorted()
        sharedScreenModel.updateTimestamps(sortedList)
//        println("SUR tempo $targetBpm Synchronization terminer et mis à jour")
    }

    actual fun stop(){
        //        sequencer?.stop()
        countInJob?.cancel()
        sequencer?.microsecondPosition = 0
        navigationJob?.cancel()
        resetNavigationFlags()
        navigationSteps.clear()
        targetBpm = initialBpm
        sequencer?.tempoInBPM = initialBpm
        boundModel?.setBpmFlow(initialBpm)
        clearLoop()
        currentDynamicFactor = Dynamic.MF.factor
        resetTempoToNormal()
//        release()
    }
    actual fun getDuration(): Long {
        return (sequencer?.microsecondLength ?: 0L) / 1000
    }
    actual fun getCurrentPosition(): Long {
        return (sequencer?.microsecondPosition ?: 0L) / 1000
    }
    actual fun seekTo(position: Long) {
        sequencer?.microsecondPosition = position * 1000
        applyBpm()
    }
    actual fun release() {
        sequencer?.close()
        synthetizer?.close()
        playerScope.cancel()
    }
    actual fun setVolume(level: Float) {
        try {
            this.currentGlobalVolume = level
            applyVoiceStates()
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
//        println("la volume $level")
    }

    actual fun setPointA(grid: Int) {
        val gridStep = 60.0
        val tick = (grid.toDouble() * gridStep).toLong()
        pointA = tick

        val currentB = sharedScreenModel.loopingState.value.second
        sharedScreenModel.updateLoopingState(grid, currentB)
   }

    actual fun setPointB(grid: Int) {
        val gridStep = 60.0
        val tick = (((grid + 1).toDouble() * gridStep) - 1.0).toLong()
        pointB = tick.coerceAtLeast(0L)

        val currentA = sharedScreenModel.loopingState.value.first
        sharedScreenModel.updateLoopingState(currentA, grid)
        seekToGrid(currentA)

        if (pointB > pointA && pointA != -1L) {
            isLoopingAB = true
            startABMonitor()
        }
    }

    actual fun clearLoop() {
        isLoopingAB = false
        abJob?.cancel()
        sharedScreenModel.updateLoopingState(-1, -1)
        pointA = -1L
        pointB = -1L
    }
    private fun startABMonitor() {
        abJob?.cancel()
        abJob = playerScope.launch {
            while(isLoopingAB) {
                val currentTick = sequencer?.tickPosition?: 0L
                if (currentTick >= pointB) {
                    val resolution = sequencer?.sequence?.resolution?.toDouble() ?: 60.0
                    val gridA = (pointA / resolution).toInt()
                    seekToGrid(gridA)
                    if (sequencer?.isRunning == false) {
                        sequencer?.start()
                    }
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
                        val userVol = voiceVolumes[i] / 127f
                        val globalVol = currentGlobalVolume

                        val finalVol = (127f * userVol * globalVol * currentDynamicFactor).toInt().coerceIn(0, 127)

//                    println("Voice[$i] user=${voiceVolumes[i]} global=$currentGlobalVolume dynFactor=$currentDynamicFactor → finalVol=$finalVol")

                        channels[i].controlChange(7, finalVol)
                        channels[i].controlChange(11, finalVol)

                        if (finalVol == 0) channels[i].controlChange(123, 0)
                    }
//                    println("SATB $i Volumes: ${voiceVolumes[i]}")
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
        return targetBpm
    }

    actual fun setTempo(bpm: Float){
        this.targetBpm = bpm
        this.initialBpm = bpm
        sequencer?.tempoInBPM = bpm
        boundModel?.let { modele ->
            val seq = sequencer?.sequence
            if (seq != null) {
                syncTuoWithMidi(seq, modele)
            }
            modele.setBpmFlow(bpm)
            prepareNavigation(modele)
        }
        println("Tempo réglé à : $bpm BPM")
    }
    actual fun getAvalaibleInstruments(): List<MidiInstrument> {
        return try {
            val synthesizer = MidiSystem.getSynthesizer()
            if (!synthesizer.isOpen) {
                synthesizer.open()
            }
            synthesizer.availableInstruments.map { instrument ->
                MidiInstrument(
                    icon = "\uD83C\uDFB9",
                    program = instrument.patch.program,
                    name = instrument.name.trim()
                )
            }.sortedBy { it.program }
        } catch (e: Exception) {
            listOf(MidiInstrument("🎹", 0, "Acoustic Grand Piano"), MidiInstrument("🎹", 19, "Church Organ"))
        }
    }

    actual fun saveVoiceInstrument(program: Int) {
        prefs.putInt("voice_instrument", program)
    }

    actual fun getVoiceInstrument(): Int {
        val defaultProgram = 0
        return prefs.getInt("voice_instrument", defaultProgram)
    }

    fun loadSavedInstrumentsToPlayer(mediaPlayer: FMediaPlayer) {
        for (i in 0 until 4) {
            val savedProgram = getVoiceInstrument()
            mediaPlayer.changeInstru(savedProgram)
        }
    }


    private fun saveVoicesVolumes() {
        val data = voiceVolumes.joinToString(",")
        prefs.putString("voices_volumes", data)
    }

    private fun loadVoiceVolumes() {
        val data = prefs.getString("voices_volumes", "127,127,127,127")
        val volumesArray = data.split(",")

        if (volumesArray.size == 4) {
            for (i in 0 until 4) {
                voiceVolumes[i] = volumesArray[i].toFloatOrNull() ?: 127f
            }
        }
    }
}