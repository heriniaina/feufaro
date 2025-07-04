package mg.dot.feufaro.solfa

class Lyrics (val text: String, val stanza: Int, val refrain: Boolean = false, val stanzaDSIn: Int = -1){
    val stanzaDS = if (stanzaDSIn == -1) { stanza } else { stanzaDSIn }
}