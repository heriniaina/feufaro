package mg.dot.feufaroo.musicXML

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.modules.SerializersModule
import mg.dot.feufaro.FileRepository
import nl.adaptivity.xmlutil.serialization.XML
import org.koin.compose.koinInject

class MusicXML(private val fileRepository: FileRepository) {
    val module = SerializersModule {
    }

    val xml = XML (module) {
        defaultPolicy {
            ignoreUnknownChildren()
        }
    }
    var xmlString = ""
    suspend fun load() {

        xmlString = fileRepository.readFileContent("assets://13.xml")
        try {
            val xmlObject = xml.decodeFromString<MXScorePartwise>(xmlString)
            var keyFifths = 0
            var timeIndex = 0
            xmlObject.part.forEach { partNode ->
                partNode.measure.forEach { measureNode ->
                    if (measureNode.backup?.duration != null) {
                        val backupDuration = measureNode.backup!!.duration!!
                        timeIndex -= backupDuration
                    }
                    if (measureNode.attributes?.key?.fifths != null) {
                        keyFifths = measureNode.attributes!!.key!!.fifths!!
                    }
                    val keySign = measureNode.attributes?.clef?.sign
                    val nominator = measureNode.attributes?.time?.beats
                    val denominator = measureNode.attributes?.time?.beatType
                    measureNode.note.forEach { noteNode ->
                        val voiceNumber = noteNode.voice
                        val duration = noteNode.duration
                        val chord = noteNode.chord
                    }
                }
            }
        } catch(e: Exception) {
            println("${e.message}")
        }
    }

    init {
        val parseScope = CoroutineScope(Dispatchers.Default)
        parseScope.launch {
            load()
        }
    }
}