package mg.dot.feufaro.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("direction ", "", "")
data class MXDirection (
@Serializable
@XmlElement
@XmlSerialName("sound", "", "")
    var sound: MXSound? = null,
@Serializable
@XmlSerialName("placement", "", "")
    var placement: String? = null,
@Serializable
@XmlElement
@XmlSerialName("direction-type", "", "")
    var directionType: List<MXDirectionType> = listOf()
)