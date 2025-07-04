package mg.dot.feufaro

object CommonTools {
    //companion object {
        fun tonalityToNumber(tonality: String) : Int {
            val result: Map<String, Int> = mapOf(
                "C"  to 1,
                "C#" to 2,   "Db" to 2,
                "D"  to 3,
                "D#" to 4,   "Eb" to 4,
                "E"  to 5,
                "F"  to 6,
                "F#" to 7,   "Gb" to 7,
                "G"  to 8,
                "G#" to 9,   "Ab" to 9,
                "A"  to 10,
                "A#" to 11,  "Bb" to 11,
                "B"  to 12
            )
            if (result.containsKey(tonality)) {
                return result[tonality]!!
            }
            return -1
        }
        fun numberToTonality(number: Int): String {
            val result: Array<String> = arrayOf("", "C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
            return if (number in 1..12) {
                result[number]
            } else {
                ""
            }
        }
    }
