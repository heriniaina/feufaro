package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("notations ", "", "")
data class MXNotations (
@Serializable
@XmlElement
@XmlSerialName("slur", "", "")
    var slur: MXSlur? = null
)
