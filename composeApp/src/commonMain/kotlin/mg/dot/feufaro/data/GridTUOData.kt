package mg.dot.feufaro.data

import mg.dot.feufaro.solfa.TimeUnitObject

data class GridTUOData (
    val measure: String,
    val tuoList: List<TimeUnitObject>,
    val stanza: Int
)
