package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName
import nl.adaptivity.xmlutil.serialization.XmlValue

@Serializable
@XmlSerialName("creator", "", "")
data class MXCreator(
@Serializable
@XmlSerialName("type", "", "")
    var type: String? = null,
@Serializable
@XmlValue
@XmlSerialName("content", "", "")
    var content: String? = null
)