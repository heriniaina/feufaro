package mg.dot.feufaroo.musicXML

import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName

@Serializable
@XmlSerialName("part-list ", "", "")
data class MXPartList (
@Serializable
@XmlElement
@XmlSerialName("score-part", "", "")
    var scorePart: List<MXScorePart> = listOf()
)
