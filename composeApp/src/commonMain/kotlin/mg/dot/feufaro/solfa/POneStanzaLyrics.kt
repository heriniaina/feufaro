package mg.dot.feufaro.solfa

class POneStanzaLyrics {
    private val lyrics: MutableList<String> = mutableListOf("")
    private val alternativeLyrics: MutableMap<Int, MutableMap<Int, String>> = mutableMapOf()
    fun getLyrics(stanzaNumber: Int) : String {
        return this.lyrics[stanzaNumber]
    }
    fun setLyrics(stanzaNumber: Int, lyrics: String) {
        while (this.lyrics.size <= stanzaNumber) {
            this.lyrics.add("")
        }
        this.lyrics[stanzaNumber] = lyrics
    }
    fun setAlternativeLyrics(stanzaNumber: Int, voiceNumber: Int, text: String) {
        alternativeLyrics
            .getOrPut(voiceNumber) { mutableMapOf() } [stanzaNumber] = text
    }
    override fun toString(): String {
        return lyrics[1]
    }
    fun appendDSLyrics(stanzaNumber: Int, lyrics: String) {
        if (this.lyrics.size > stanzaNumber) {
            this.lyrics[stanzaNumber] += "\n$lyrics"
        }
    }
    fun toList(stanzaNumber: Int): List<String> {
        return if (this.lyrics.size > stanzaNumber) {
            this.lyrics[stanzaNumber].split("\n")
        } else
            emptyList()
    }
}