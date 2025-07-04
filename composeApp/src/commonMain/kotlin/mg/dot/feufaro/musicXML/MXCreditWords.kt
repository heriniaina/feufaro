package mg.dot.feufaroo.musicXML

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
    var fontSize: Int? = null,
@Serializable
@XmlSerialName("font-family", "", "")
    var fontFamily: String? = null,
@Serializable
@XmlSerialName("default-y", "", "")
    var defaultY: Int? = null,
@Serializable
@XmlSerialName("default-x", "", "")
    var defaultX: Int? = null,
@Serializable
@XmlValue
@XmlSerialName("content", "", "")
    var content: String? = null
)