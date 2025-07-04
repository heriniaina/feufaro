package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("page-layout ", "", "")
data class MXPageLayout (
@Serializable
@XmlElement
@XmlSerialName("page-margins", "", "")
    var pageMargins: MXPageMargins? = null,
@Serializable
@XmlElement
@XmlSerialName("page-height", "", "")
    var pageHeight: Int? = null,
@Serializable
@XmlElement
@XmlSerialName("page-width", "", "")
    var pageWidth: Int? = null
)
