package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("staff-details ", "", "")
data class MXStaffDetails (
@Serializable
@XmlSerialName("print-object", "", "")
    var printObject: String? = null,
)
