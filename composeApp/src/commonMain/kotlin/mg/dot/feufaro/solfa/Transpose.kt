package mg.dot.feufaro.solfa

class Transpose {
    companion object {
        val noteToNumber = listOf("d", "di", "r", "ri", "m", "f", "fi", "s", "si", "l", "ta", "t")
        val keyToNumber = listOf("C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B" )
        fun transpose(note: String, fromKey: String, toKey: String): String {
            val regexFound = Regex("^([drmfslt][ia]?)([¹²³₁₂₃]?)(.*)").find(note)
            if (regexFound == null) {
                return note
            }
            val noteNaked = regexFound.groupValues[1]
            val noteNum = noteToNumber.indexOf(noteNaked)
            val oldKey = keyToNumber.indexOf(fromKey)
            val newKey = keyToNumber.indexOf(toKey)
            var newNoteNum = noteNum - newKey + oldKey
            var suffix = ""
            val noteSize = noteToNumber.size
            if (newNoteNum < 0) {
               newNoteNum += noteSize
               suffix = ","
            }
            if (newNoteNum >= noteSize) {
                newNoteNum -= noteSize
                suffix = "'"
            }
            val newNote = noteToNumber[newNoteNum] + regexFound.groupValues[2] + suffix
            return newNote.replace("¹,", "")
                .replace("¹'", "²")
                .replace("²,", "¹")
                .replace("²'", "³")
                .replace("³,", "²")
                .replace("₁'", "")
                .replace("₁,", "₂")
                .replace("₂'", "₁")
                .replace("₂,", "₃")
                .replace("₃'", "₂")
                .replace(",", "₁")
                .replace("'", "¹")  + regexFound.groupValues[3]
        }
    }
}