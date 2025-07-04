package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("pitch ", "", "")
data class MXPitch (
@Serializable
@XmlElement
@XmlSerialName("octave", "", "")
    var octave: Int? = null,
@Serializable
@XmlElement
@XmlSerialName("step", "", "")
    var step: String? = null,
@Serializable
@XmlElement
@XmlSerialName("alter", "", "")
    var alter: Int? = null
)
