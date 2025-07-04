package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("clef ", "", "")
data class MXClef (
@Serializable
@XmlElement
@XmlSerialName("line", "", "")
    var line: Int? = null,
@Serializable
@XmlElement
@XmlSerialName("sign", "", "")
    var sign: String? = null
)