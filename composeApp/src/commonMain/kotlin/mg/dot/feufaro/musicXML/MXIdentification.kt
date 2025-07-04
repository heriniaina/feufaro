package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("identification ", "", "")
data class MXIdentification (
@Serializable
@XmlElement
@XmlSerialName("creator", "", "")
    var creator: List<MXCreator> = listOf(),
@Serializable
@XmlElement
@XmlSerialName("miscellaneous", "", "")
    var miscellaneous: MXMiscellaneous? = null,
@Serializable
@XmlElement
@XmlSerialName("source", "", "")
    var source: String? = null,
@Serializable
@XmlElement
@XmlSerialName("encoding", "", "")
    var encoding: MXEncoding? = null
)