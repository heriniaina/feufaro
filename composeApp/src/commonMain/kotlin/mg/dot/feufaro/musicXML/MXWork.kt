package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("work ", "", "")
data class MXWork (
@Serializable
@XmlElement
@XmlSerialName("work-title", "", "")
    var workTitle: String? = null,
@Serializable
@XmlElement
@XmlSerialName("work-number", "", "")
    var workNumber: String? = null,
)
