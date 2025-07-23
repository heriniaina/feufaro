package mg.dot.feufaro.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("midi-instrument ", "", "")
data class MXMidiInstrument (
@Serializable
@XmlElement
@XmlSerialName("volume", "", "")
    var volume: Float? = null,
@Serializable
@XmlElement
@XmlSerialName("midi-channel", "", "")
    var midiChannel: Int? = null,
@Serializable
@XmlSerialName("id", "", "")
    var id: String? = null,
@Serializable
@XmlElement
@XmlSerialName("midi-program", "", "")
    var midiProgram: Int? = null
)
