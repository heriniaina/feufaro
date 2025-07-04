package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("score-instrument", "", "")
data class MXScoreInstrument (
@Serializable
@XmlElement
@XmlSerialName("instrument-name", "", "")
    var instrumentName: String? = null,
@Serializable
@XmlSerialName("id", "", "")
    var id: String? = null
)
