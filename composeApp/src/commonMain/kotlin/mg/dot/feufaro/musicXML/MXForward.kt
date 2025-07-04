package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("forward ", "", "")
data class MXForward (
@Serializable
@XmlElement
@XmlSerialName("duration", "", "")
    var duration: Int? = null,
@Serializable
@XmlElement
@XmlSerialName("voice", "", "")
    var voice: Int? = null
)