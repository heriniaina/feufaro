package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("part ", "", "")
data class MXPart (
@Serializable
@XmlElement
@XmlSerialName("measure", "", "")
    var measure: List<MXMeasure> = listOf(),
@Serializable
@XmlSerialName("id", "", "")
    var id: String? = null
)
