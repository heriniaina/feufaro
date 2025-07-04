package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("page-margins ", "", "")
data class MXPageMargins (
@Serializable
@XmlElement
@XmlSerialName("right-margin", "", "")
    var rightMargin: Int? = null,
@Serializable
@XmlElement
@XmlSerialName("left-margin", "", "")
    var leftMargin: Int? = null,
@Serializable
@XmlElement
@XmlSerialName("bottom-margin", "", "")
    var bottomMargin: Int? = null,
@Serializable
@XmlSerialName("type", "", "")
    var type: String? = null,
@Serializable
@XmlElement
@XmlSerialName("top-margin", "", "")
    var topMargin: Int? = null
)
