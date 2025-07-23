package mg.dot.feufaro.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("page-margins ", "", "")
data class MXPageMargins (
@Serializable
@XmlElement
@XmlSerialName("right-margin", "", "")
    var rightMargin: Float? = null,
@Serializable
@XmlElement
@XmlSerialName("left-margin", "", "")
    var leftMargin: Float? = null,
@Serializable
@XmlElement
@XmlSerialName("bottom-margin", "", "")
    var bottomMargin: Float? = null,
@Serializable
@XmlSerialName("type", "", "")
    var type: String? = null,
@Serializable
@XmlElement
@XmlSerialName("top-margin", "", "")
    var topMargin: Float? = null
)
