package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("harmonyRoot ", "", "")
data class MXHarmonyRoot (
@Serializable
@XmlElement
@XmlSerialName("root-step", "", "")
    var rootStep: String? = null
)
