package mg.dot.feufaro.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XML
import nl.adaptivity.xmlutil.serialization.XmlSerialName
import nl.adaptivity.xmlutil.serialization.XmlValue

@Serializable
@XmlSerialName("other-appearance", "", "")
data class MXOtherAppearance (
    @Serializable
    var type: String? = null,
    @Serializable
    @XmlValue
    @XmlSerialName("content", "", "")
    var content: String? = null
)
