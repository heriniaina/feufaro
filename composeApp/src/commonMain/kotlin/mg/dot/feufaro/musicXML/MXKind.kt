package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName
import nl.adaptivity.xmlutil.serialization.XmlValue

@Serializable
@XmlSerialName("kind ", "", "")
data class MXKind (
@Serializable
@XmlSerialName("text", "", "")
    var text: String? = null,
@Serializable
@XmlValue
@XmlSerialName("content", "", "")
    var content: String? = null
)