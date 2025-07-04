package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("miscellaneous ", "", "")
data class MXMiscellaneous (
@Serializable
@XmlElement
@XmlSerialName("miscellaneous-field", "", "")
    var miscellaneousField: List<MXMiscellaneousField> = listOf()
)
