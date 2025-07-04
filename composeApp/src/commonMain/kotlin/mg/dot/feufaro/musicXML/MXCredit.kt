package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("credit ", "", "")
data class MXCredit (
@Serializable
@XmlElement
@XmlSerialName("credit-type", "", "")
    var creditType: String? = null,
@Serializable
@XmlSerialName("page", "", "")
    var page: Int? = null,
@Serializable
@XmlElement
@XmlSerialName("credit-words", "", "")
    var creditWords: MXCreditWords? = null
)
