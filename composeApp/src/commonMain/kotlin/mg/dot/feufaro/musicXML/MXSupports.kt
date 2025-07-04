package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("supports ", "", "")
data class MXSupports (
@Serializable
@XmlSerialName("attribute", "", "")
    var attribute: String? = null,
@Serializable
@XmlSerialName("type", "", "")
    var type: String? = null,
@Serializable
@XmlSerialName("value", "", "")
    var value: String? = null,
@Serializable
@XmlSerialName("element", "", "")
    var element: String? = null,
)
