package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("slur ", "", "")
data class MXSlur (
@Serializable
@XmlSerialName("number", "", "")
    var number: Int? = null,
@Serializable
@XmlSerialName("bezier-y", "", "")
    var bezierY: Int? = null,
@Serializable
@XmlSerialName("bezier-x", "", "")
    var bezierX: Int? = null,
@Serializable
@XmlSerialName("default-y", "", "")
    var defaultY: Int? = null,
@Serializable
@XmlSerialName("default-x", "", "")
    var defaultX: Int? = null,
@Serializable
@XmlSerialName("placement", "", "")
    var placement: String? = null,
@Serializable
@XmlSerialName("type", "", "")
    var type: String? = null
)
