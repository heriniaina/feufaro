package mg.dot.feufaro.musicXML

data class SolfaXMLTuo (
    var timeLapse: Int = 0,
    var duration: Int = 0,
    var markers: MutableList<String> = mutableListOf(),
    var oneNote: MutableList<String> = mutableListOf(),
    val lyrics: MutableList<String> = mutableListOf()
) {
    fun addMarker(marker: String) {
        markers += marker
    }
    fun setTime(newTimeLapse: Int?, newDuration: Int?): SolfaXMLTuo {
        if (newTimeLapse != null) timeLapse = newTimeLapse
        if (newDuration != null) duration = newDuration
        return this
    }
    fun setNote(voiceNumber: Int, note: String)  {
        while (oneNote.size <= voiceNumber) {
            if (oneNote.isEmpty()) {
                oneNote.add("")
            } else {
                oneNote.add(note)
            }
        }
        oneNote[voiceNumber] = note
    }
    fun clone(
        timeLapse: Int = this.timeLapse,
        duration: Int = this.duration,
        markers: MutableList<String> = this.markers.toMutableList(),
        oneNote: MutableList<String> = this.oneNote.toMutableList(),
        newNote: String? = null
    ): SolfaXMLTuo {
        val cloned = SolfaXMLTuo(timeLapse, duration, markers, oneNote)
        if (newNote != null) {
            cloned.oneNote.forEachIndexed { itVoice, itNote ->
                cloned.setNote(itVoice, newNote)
            }
        }
        return cloned
    }
    fun addLyrics(mxLyrics: MXLyric) {
        val number = mxLyrics.number ?: -1
        val text = mxLyrics.text ?: ""
        while(lyrics.size <= number) {
            lyrics.add(lyrics.size, "")
        }
        lyrics[number] = text
    }
}