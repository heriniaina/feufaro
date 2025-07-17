package mg.dot.feufaro.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("time-modification ", "", "")
data class MXTimeModification (
    @Serializable
    @XmlSerialName("actual-notes", "", "")
    var actualNotes: Int = 0,
    @Serializable
    @XmlSerialName("normal-notes", "", "")
    var normalNotes: Int = 0,
    @Serializable
    @XmlSerialName("normal-type", "", "")
    var normalType: String? = "",
    @Serializable
    @XmlSerialName("normal-dot", "", "")
    var normalDot: List<String>? = null
)