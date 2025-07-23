package mg.dot.feufaro.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("defaults ", "", "")
data class MXDefaults (
@Serializable
@XmlElement
@XmlSerialName("scaling", "", "")
    var scaling: MXScaling? = null,
@Serializable
@XmlElement
@XmlSerialName("page-layout", "", "")
    var pageLayout: MXPageLayout? = null,
@Serializable
@XmlElement
@XmlSerialName("lyric-font", "", "")
    var lyricFont: MXLyricFont? = null,
@Serializable
@XmlElement
var appearance: MXAppearance? = null,
)
