package mg.dot.feufaro.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("system-layout ", "", "")
data class MXSystemLayout (
@Serializable
@XmlElement
@XmlSerialName("system-margins", "", "")
    var systemMargins: MXSystemMargins? = null,
@Serializable
@XmlElement
@XmlSerialName("top-system-distance", "", "")
    var topSystemDistance: Float? = null,
@Serializable
@XmlElement
@XmlSerialName("system-distance", "", "")
    var systemDistance: Float? = null,
)
