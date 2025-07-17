package mg.dot.feufaro.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("typlet-portion ", "", "")
data class MXTupletPortion (
    @Serializable
    @XmlElement
    @XmlSerialName("tuplet-number")
    var tupletNumber: Int = 0,
    @Serializable
    @XmlElement
    @XmlSerialName("tuplet-type")
    var tupletType: String? = null,
    @Serializable
    @XmlElement
    @XmlSerialName("tuplet-dot")
    var tupletDot: String? = null
)
