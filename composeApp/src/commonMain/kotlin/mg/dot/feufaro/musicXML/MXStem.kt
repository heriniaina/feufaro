package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName
import nl.adaptivity.xmlutil.serialization.XmlValue

@Serializable
@XmlSerialName("stem ", "", "")
data class MXStem (
@Serializable
@XmlSerialName("default-y", "", "")
    var defaultY: Int? = null,
@Serializable
@XmlValue
@XmlSerialName("content", "", "")
    var content: String? = null,
)
