package mg.dot.feufaro.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("staff-layout ", "", "")
data class MXStaffLayout (
@Serializable
@XmlSerialName("number", "", "")
    var number: Int? = null,
@Serializable
@XmlElement
@XmlSerialName("staff-distance", "", "")
    var staffDistance: Float? = null,
)
