package mg.dot.feufaro.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("rest ", "", "")
data class MXRest (
@Serializable
@XmlElement
@XmlSerialName("display-step", "", "")
    var displayStep: String? = null,
@Serializable
@XmlElement
@XmlSerialName("display-octave", "", "")
    var displayOctave: Int? = null,
)
