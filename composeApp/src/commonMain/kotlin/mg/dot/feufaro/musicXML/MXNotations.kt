package mg.dot.feufaro.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("notations ", "", "")
data class MXNotations (
@Serializable
@XmlElement
@XmlSerialName("slur", "", "")
    var slur: List<MXSlur>? = null,
@Serializable
@XmlElement
    var articulation: List<MXOtherArticulation> = listOf()
)
