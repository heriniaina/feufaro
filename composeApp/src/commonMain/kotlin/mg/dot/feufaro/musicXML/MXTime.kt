package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("time ", "", "")
data class MXTime (
@Serializable
@XmlElement
@XmlSerialName("beats", "", "")
    var beats: Int? = null,
@Serializable
@XmlElement
@XmlSerialName("beat-type", "", "")
    var beatType: Int? = null,
)
