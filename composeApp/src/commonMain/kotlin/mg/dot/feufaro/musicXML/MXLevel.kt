package mg.dot.feufaro.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlSerialName
import nl.adaptivity.xmlutil.serialization.XmlValue

@Serializable
@XmlSerialName("level", "", "")
data class MXLevel (
    @Serializable
    @XmlSerialName("bracket", "", "")
    var bracket: String? = null,
    @Serializable
    var parentheses: String? = null,
    @Serializable
    var reference: String? = null,
    @Serializable
    var size: String? = null,
    @Serializable
    var type: String? = null,
    @Serializable
    @XmlValue
    @XmlSerialName("content", "", "")
    var content: String? = null
)
