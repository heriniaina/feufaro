package mg.dot.feufaro.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XML
import nl.adaptivity.xmlutil.serialization.XmlSerialName
import nl.adaptivity.xmlutil.serialization.XmlValue

@Serializable
@XmlSerialName("repeat", "", "")
data class MXRepeat (
    @Serializable
    var direction: String? = null,
    @Serializable
    @XmlSerialName("after-jump", "", "")
    var afterJump: String? = null,
    @Serializable var times: String? = null,
    @Serializable var winged: String? = null
)
