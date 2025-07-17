package mg.dot.feufaro.musicXML

class SolfaXML {
    private val metaC = listOf("Gb", "Db", "Ab", "Eb", "Bb", "F", "C", "G", "D", "A", "E", "B", "Gb", "Db")
    private var meta: MutableMap<String, String> = mutableMapOf()
    var tuo: MutableList<SolfaXMLTuo> = mutableListOf()
    var currentKey = "C"
    var curBeam: MXBeam? = null
    var curMarkers: MutableList<String> = mutableListOf()
    var startTuplet = false
    fun setMeta(key: String, value: String?) {
        if (value != null && value != "") {
            meta[key] = value
        }
    }
    fun setTuplet(seton: Boolean = true) {
        startTuplet = seton
    }
    fun setKeyFifths(keyFifths: Int) {
        currentKey = metaC.getOrElse(keyFifths+6) { "C" }
        if (!meta.containsKey("c")) {
            meta["c"] = currentKey
        }
    }
    fun setMeasure(numerator: Int?, denominator: Int?) {
        var measure1 = numerator ?: 4
        var measure2 = denominator ?: 4
        if (measure2 == 2) {
            measure1 *= 2
            measure2 *= 2
        }
        meta["m"] = "$measure1/$measure2"
    }
    fun newTuo(newTimeLapse: Int, newDuration: Int): SolfaXMLTuo {
        val new = SolfaXMLTuo().setTime(newTimeLapse, newDuration)
        addTuo(new)
        return new
    }
    fun addTuo(newTuo: SolfaXMLTuo) {
        if (curBeam != null) {
            if (curBeam?.content == "begin") {
                newTuo.addMarker("(")
            }
            if (curBeam?.content == "end") {
                newTuo.addMarker(")")
            }
            if (startTuplet) {
                newTuo.addMarker("t")
                startTuplet = false
            }
        }
        if (curMarkers.isNotEmpty()) {
            curMarkers.forEach {
                newTuo.addMarker("\\$\\{$it\\}")
            }
        }
        curBeam = null
        curMarkers = mutableListOf()
        tuo.add(newTuo)
    }
    fun addNote(voiceNumberIn: Int, timePointer: Int, duration: Int, note: String, numPart: Int? = 1, beam: MXBeam? = null, dollarMarkers: MutableList<String> = mutableListOf()) {
        curBeam = beam
        if (curBeam != null) {
            println(curBeam)
        }
        curMarkers = dollarMarkers
        val tuoEdit: SolfaXMLTuo = tuo.find { foundTuo ->
            timePointer >= foundTuo.timeLapse && timePointer < (foundTuo.timeLapse + foundTuo.duration)
        } ?: newTuo(timePointer, duration)
        val voiceNumber = 2 * ((numPart ?: 1) - 1) + (2 - (voiceNumberIn % 2))
        val lapse1 = tuoEdit.timeLapse
        val lapse2 = timePointer
        val lapse3 = timePointer + duration
        val lapse4 = tuoEdit.timeLapse + tuoEdit.duration
        val lapse5 = lapse3
        val duration1 = lapse2 - lapse1
        val duration2 = lapse3 - lapse2
        val duration3 = lapse4 - lapse3
        val duration4 = lapse5 - lapse4

        if (duration1 > 0) {
            val newTuo = tuoEdit.clone(lapse1, duration1)
            addTuo(newTuo)
        }
        if (duration3 > 0) {
            val newTuo = tuoEdit.clone(lapse3, duration3, newNote = "+")
            addTuo(newTuo)
        }
        if (duration2 > 0) {
            if (duration3 > 0) {
                tuoEdit.setTime(lapse2, duration2)
            }
            if (duration1 > 0) {
                tuoEdit.oneNote.forEachIndexed { itVoice, itNote ->
                    tuoEdit.setNote(itVoice, "+")
                }
            }
            tuoEdit.setNote(voiceNumber, note)
        }
        if (duration4 > 0) {
            addNote(voiceNumber, lapse4, duration4, "+", numPart)
        }
    }
    fun toSolfa(measureLength: Int, firstMeasureLength: Int) {
        val metaString = "M0:|" + meta.map { (key, value) ->
            "$key:" + value.replace('|', '!')
        }.joinToString(separator = "|")
        if (tuo.isEmpty()) {
            println("TUO Empty")
            return
        }
        var uString = "U0:z"
        val measure = meta.getOrElse("m") { "4/4"}
        val numerator = measure.replace(Regex("/.*"), "").toIntOrNull() ?: 0
        val multiplier = 4 * numerator / measureLength
        val blanksAtStart = 4 * numerator - (firstMeasureLength * multiplier)
        val letters = "0123456789ABCDEFGHIJKLMNOPQRSTUVW"
        if (blanksAtStart >= 0 && blanksAtStart < 32) {
            uString += letters[blanksAtStart]
        }
        uString += ":"

        println(metaString)
        println(uString)
    }
}