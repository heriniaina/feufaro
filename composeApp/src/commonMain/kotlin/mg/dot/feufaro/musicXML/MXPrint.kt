package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("print ", "", "")
data class MXPrint (
@Serializable
@XmlElement
@XmlSerialName("system-layout", "", "")
    var systemLayout: MXSystemLayout? = null,
@Serializable
@XmlElement
@XmlSerialName("measure-numbering", "", "")
    var measureNumbering: String? = null,
@Serializable
@XmlElement
@XmlSerialName("staff-layout", "", "")
    var staffLayout: MXStaffLayout? = null,
@Serializable
@XmlSerialName("new-system", "", "")
    var newSystem: String? = null
)
