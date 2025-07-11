package mg.dot.feufaro.solfa

class PTemplate (val template: String, val separatorAfter: String, private val markers: MutableList<String> = mutableListOf("")){
    fun hasMarker(marker: String): Boolean {
        return markers.contains(marker)
    }
    fun markerToString(): String {
        if (markers.size == 0) {
            return ""
        }
        return markers.joinToString(separator = "") {
            it.replace(Regex("^\\$\\{([a-z]:)?(.*)\\}"), "$2")
                .replace("\$Q", "\uD834\uDD10")
                .replace(Regex("^[<=>]$"), "")
                .replace($$"$T", "")
        }
    }

}