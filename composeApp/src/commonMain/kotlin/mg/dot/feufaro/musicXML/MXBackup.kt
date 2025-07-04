package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("backup ", "", "")
data class MXBackup (
@Serializable
@XmlElement
@XmlSerialName("duration", "", "")
    var duration: Int? = null
)
