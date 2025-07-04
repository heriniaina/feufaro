package mg.dot.feufaro.solfa

class Markers {
    var marker: String = ""
    fun unMark(mark: Char) {
        marker.replace(mark.toString(), "", ignoreCase = false)
    }
}