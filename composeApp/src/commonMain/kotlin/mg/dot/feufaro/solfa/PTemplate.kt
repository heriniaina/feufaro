package mg.dot.feufaro.solfa

class PTemplate (val template: String, val separatorAfter: String, private val markers: MutableList<String> = mutableListOf("")){
    fun hasMarker(marker: String): Boolean {
        return markers.contains(marker)
    }
    fun markerToString(): String {
        if (markers.isEmpty()) {
            return ""
        }
        return markers.joinToString(separator = "") {
            it.replace(Regex("^\\$\\{([abd-z]:)?(.*)\\}"), "$2")
                .replace("\$Q", "\uD834\uDD10")
                .replace(Regex("^[<=>]$"), "")
                .replace($$"$T", "")
                .replace(Regex("^c:(.*)"), "Do dia $1")
        }
    }
    fun hasKeyChange(): String {
        var returnFun = ""
        markers.map {
            val regexFound = Regex("^\\$\\{c:(..?)\\}").find(it)
            if (regexFound != null) {
                returnFun = regexFound.groupValues[1]
            }
            true
        }
        return returnFun
    }

}