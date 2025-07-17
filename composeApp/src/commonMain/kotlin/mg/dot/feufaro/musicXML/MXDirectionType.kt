package mg.dot.feufaro.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("direction-type ", "", "")
data class MXDirectionType (
@Serializable
@XmlElement
@XmlSerialName("words", "", "")
    var words: String? = null,
@Serializable
@XmlElement
    var segno: String? = null,
@Serializable
@XmlElement
var wedge: MXWedge? = null,
@Serializable
@XmlElement
    var dynamics: List<MXDynamics> = listOf(),
    @Serializable
    @XmlElement
    var bracket: MXBracket? = null
)
