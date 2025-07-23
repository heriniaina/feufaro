package mg.dot.feufaro.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName
import nl.adaptivity.xmlutil.serialization.XmlValue

@Serializable
@XmlSerialName("credit-words ", "", "")
data class MXCreditWords (
@Serializable
@XmlSerialName("font-weight", "", "")
    var fontWeight: String? = null,
@Serializable
@XmlSerialName("font-size", "", "")
    var fontSize: Float? = null,
@Serializable
@XmlSerialName("font-family", "", "")
    var fontFamily: String? = null,
@Serializable
@XmlSerialName("default-y", "", "")
    var defaultY: Float? = null,
@Serializable
@XmlSerialName("default-x", "", "")
    var defaultX: Float? = null,
@Serializable
@XmlValue
@XmlSerialName("content", "", "")
    var content: String? = null
)