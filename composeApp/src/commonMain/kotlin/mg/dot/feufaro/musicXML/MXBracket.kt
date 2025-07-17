package mg.dot.feufaro.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XML
import nl.adaptivity.xmlutil.serialization.XmlSerialName
import nl.adaptivity.xmlutil.serialization.XmlValue

@Serializable
@XmlSerialName("bracket ", "", "")
data class MXBracket (
    @Serializable
    @XmlSerialName("number", "", "")
    var number: Int? = null,
    @Serializable
    @XmlValue
    @XmlSerialName("content", "", "")
    var type: String = ""
)
