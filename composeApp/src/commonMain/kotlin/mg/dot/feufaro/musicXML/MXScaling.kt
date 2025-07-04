package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("scaling ", "", "")
data class MXScaling (
@Serializable
@XmlElement
@XmlSerialName("millimeters", "", "")
    var millimeters: Double? = null,
@Serializable
@XmlElement
@XmlSerialName("tenths", "", "")
    var tenths: Int? = null
)
