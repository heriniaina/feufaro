package mg.dot.feufaro.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("lyric ", "", "")
data class MXLyric (
@Serializable
@XmlSerialName("number", "", "")
    var number: Int? = null,
@Serializable
@XmlElement
@XmlSerialName("syllabic", "", "")
    var syllabic: String? = null,
@Serializable
@XmlSerialName("default-y", "", "")
    var defaultY: Float? = null,
@Serializable
@XmlSerialName("default-x", "", "")
var defaultX: Float? = null,
@Serializable
@XmlSerialName("placement", "", "")
    var placement: String? = null,
@Serializable
@XmlElement
@XmlSerialName("text", "", "")
    var text: String? = null,
)
