package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("system-margins ", "", "")
data class MXSystemMargins (
@Serializable
@XmlElement
@XmlSerialName("right-margin", "", "")
    var rightMargin: Int? = null,
@Serializable
@XmlElement
@XmlSerialName("left-margin", "", "")
    var leftMargin: Int? = null,
)
