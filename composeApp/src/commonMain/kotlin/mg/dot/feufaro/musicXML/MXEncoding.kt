package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("encoding ", "", "")
data class MXEncoding (
@Serializable
@XmlElement
@XmlSerialName("software", "", "")
    var software: List<String> = listOf(),
@Serializable
@XmlElement
@XmlSerialName("encoding-date", "", "")
    var encodingDate: String? = null,
@Serializable
@XmlElement
@XmlSerialName("supports", "", "")
    var supports: List<MXSupports> = listOf()
    )
