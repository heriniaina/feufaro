package mg.dot.feufaro.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("wedge ", "", "")
data class MXWedge (
    @Serializable
    @XmlElement
    var type: String = "",
    @Serializable
    @XmlElement
    @XmlSerialName("number", "", "")
    var number: Int? = null,
)
