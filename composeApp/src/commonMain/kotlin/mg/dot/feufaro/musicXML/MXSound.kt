package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("sound ", "", "")
data class MXSound (
@Serializable
@XmlSerialName("tempo", "", "")
    var tempo: Int? = null,
)
