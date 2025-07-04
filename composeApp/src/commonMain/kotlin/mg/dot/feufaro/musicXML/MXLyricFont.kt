package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("lyric-font ", "", "")
data class MXLyricFont (
@Serializable
@XmlSerialName("font-size", "", "")
    var fontSize: Int? = null,
@Serializable
@XmlSerialName("font-family", "", "")
    var fontFamily: String? = null
)