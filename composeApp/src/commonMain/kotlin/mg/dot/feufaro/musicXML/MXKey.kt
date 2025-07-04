package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("key ", "", "")
data class MXKey (
@Serializable
@XmlElement
@XmlSerialName("fifths", "", "")
    var fifths: Int? = null
)
