package mg.dot.feufaro.solfa

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.ExperimentalMaterial3Api // Nécessaire pour ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.ui.unit.dp

class Transpose {
    companion object {
        val REGEX_ONE_NOTE = Regex("^([drmfslt][ia]?)([₄₃₂₁¹²³⁴',]*)(.*)")
        private val MODULATION_REGEX = Regex(">([drmfslt][ia]?)([₄₃₂₁¹²³⁴',]*)>([drmfslt][ia]?)([₄₃₂₁¹²³⁴',]*)")
        private val NOTE_UNIT_REGEX = Regex("([drmfslt][ia]?)([₄₃₂₁¹²³⁴]*)")
        private val TOKEN_SPLIT_REGEX = Regex("(?<=[:|•\\s])|(?=[:|•\\s])")
        val octaveSigns = listOf("₄", "₃", "₂", "₁", "", "¹", "²", "³", "⁴")
        val noteToNumber = listOf("d", "di", "r", "ri", "m", "f", "fi", "s", "si", "l", "ta", "t")
        val keyToNumber = listOf("C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B" )
        val keyToArmature = listOf(0,   -5,   2,  -3,   4,   -1,  -6,   1,    -4,  3,   -2,   5  )
        fun transposeText(text: String, interval: Int, initialModulationInterval: Int = 0): String {
            if (text.isEmpty()) return text

            var currentModulationInterval = initialModulationInterval
            val tokens = text.split(TOKEN_SPLIT_REGEX)

            val finalResult = tokens.joinToString("") { token ->
                val trimmed = token.trim()

                if (trimmed.isEmpty() || trimmed.all { it == ':' || it == '|' || it == '•' || it.isWhitespace() }) {
                    token
                } else {
                    val modMatch = MODULATION_REGEX.matchEntire(trimmed)
                    if (modMatch != null) {
                        val oldNoteCore = modMatch.groupValues[1]
                        val oldOctave = modMatch.groupValues[2]
                        val newNoteCore = modMatch.groupValues[3]
                        val newOctave = modMatch.groupValues[4]

                        val oldIdx = noteToNumber.indexOf(oldNoteCore)
                        val newIdx = noteToNumber.indexOf(newNoteCore)

                        val oldOctaveVal = octaveToInt(oldOctave)
                        val newOctaveVal = octaveToInt(newOctave)

                        val oldTotal = if (oldIdx != -1) oldIdx + (oldOctaveVal * 12) else 0
                        val newTotal = if (newIdx != -1) newIdx + (newOctaveVal * 12) else 0

                        if (oldIdx != -1 && newIdx != -1) {
                            val modDelta = oldTotal - newTotal
                            currentModulationInterval += modDelta
                        }

                        val transposedOld = transpose(note = oldNoteCore + oldOctave, fromKey = "C", toKey = "C", alter = interval)
                        val transposedNew = transpose(note = newNoteCore + newOctave, fromKey = "C", toKey = "C", alter = interval)

                        val modResult = ">$transposedOld>$transposedNew"
                        modResult
                    } else {
                        val separators = token.takeWhile { it == ',' || it == '.' }
                        val remaining = token.drop(separators.length)

                        val totalAlter = interval + currentModulationInterval
                        val rawIndex = (0 + totalAlter) % 12
                        val targetKeyIndex = if (rawIndex < 0) rawIndex + 12 else rawIndex
                        val calculatedToKey = keyToNumber[targetKeyIndex]
                        val transposedBody = NOTE_UNIT_REGEX.replace(remaining) { matchResult ->
                            val fullNote = matchResult.value
                            transpose(note = fullNote, fromKey = calculatedToKey, toKey = "C")
                        }

                        val result = separators + transposedBody
                        result
                    }
                }
            }
//                println("--- [DEBUG transposeText] Résultat final : \"$finalResult\" (Modulation finale : $currentModulationInterval) ---")
            return finalResult
        }

        fun compareNotes(note1: String, note2: String): Int {
            val found1 = REGEX_ONE_NOTE.find(note1)
            val found2 = REGEX_ONE_NOTE.find(note2)
            if (found1 == null || found2 == null) {
                return 0
            }
            val octave1 = octaveSigns.indexOf(found1.groupValues[2])
            val octave2 = octaveSigns.indexOf(found2.groupValues[2])
            return when {
                octave1 < octave2 -> -1
                octave1 > octave2 -> 1
                else -> {
                    val noteNum1 = noteToNumber.indexOf(found1.groupValues[1])
                    val noteNum2 = noteToNumber.indexOf(found2.groupValues[1])
                    when {
                        noteNum1 > noteNum2 -> 1
                        noteNum1 < noteNum2 -> -1
                        else -> 0
                    }
                }
            }
        }
        fun toArmature(note: String): Int {
            val cleanKey = note.trim()
            val isMinor = cleanKey.endsWith("m", ignoreCase = true) && !cleanKey.lowercase().endsWith("dim")
            val rootNote = if (isMinor) cleanKey.dropLast(1) else cleanKey
            if (isMinor) {
                val relativeMajor = when (rootNote.uppercase()) {
                    "AB" -> "CB"
                    "EB" -> "GB"
                    "BB" -> "DB"
                    "F"  -> "AB"
                    "C"  -> "EB"
                    "G"  -> "BB"
                    "D"  -> "F"
                    "A"  -> "C"
                    "E"  -> "G"
                    "B"  -> "D"
                    "F#" -> "A"
                    "C#" -> "E"
                    "G#" -> "B"
                    "D#" -> "F#"
                    "A#" -> "C#"
                    else -> rootNote
                }
                return toArmature(relativeMajor)
            }

            return when (rootNote.uppercase()) {
                "C"  -> 0
                "G"  -> 1
                "D"  -> 2
                "A"  -> 3
                "E"  -> 4
                "B"  -> 5
                "F#" -> 6
                "C#" -> 7
                "F"  -> -1
                "BB" -> -2
                "EB" -> -3
                "AB" -> -4
                "DB" -> -5
                "GB" -> -6
                "CB" -> -7
                else -> 0
            }
        }

        fun transposeMidi(note: String, fromKey: String) : Pair<String, Int> {
            return Pair(note, 4)
        }
        fun simplifyNoteMidi(note: String): Pair<String, Int> {
            var octaveFin = 4
            val indexOctave = octaveSigns.mapIndexed { index, sign -> sign to index}.toMap()
            val outputBuilder = StringBuilder()
            for (char in note) {
                when (char) {
                    ',' -> octaveFin--
                    '\'' -> octaveFin++
                    else -> {
                        val octaveNum = indexOctave[char.toString()]
                        if (octaveNum != null) {
                            octaveFin += octaveNum - 4
                        } else {
                            outputBuilder.append(char)
                        }
                    }
                }
            }
            return Pair(outputBuilder.toString(), octaveFin)
        }
        fun simplifyNote(note: String): String {
            val simplifiedMidi = simplifyNoteMidi(note)
            return simplifiedMidi.first + octaveSigns[simplifiedMidi.second]
        }
        fun transposeToSolfa(note: String, fromKey: String, toKey: String, alter: Int = 0): String {
            val transposed = transpose(note, fromKey, toKey, alter)
            return transposed
                .replace("di", "D")
                .replace("ri", "R")
                .replace("fi", "F")
                .replace("si", "S")
                .replace("ta", "T")
        }
        fun transposeToMidi(note: String, fromKey: String, toKey: String, alter:Int = 0): Int {
            val transposed = transpose(note, fromKey, toKey, alter)
            val noteNaked = REGEX_ONE_NOTE.find(transposed)
            val noteNum = noteToNumber.indexOf(noteNaked?.groupValues[1])
            val octave =  octaveSigns.indexOf(noteNaked?.groupValues[2])
            //val returnValue = midiKeys.getOrNull(noteNum)  + octave.toString()
            val returnValue = 12*octave + noteNum + 12
            return returnValue
        }
        fun transposeToFeufaroo(note: String, fromKey: String, toKey: String, alter: Int = 0): Pair<String, Int> {
            val transposed = transpose(note, fromKey, toKey, alter)
            return simplifyNoteMidi(transposed)
        }
        fun transpose(note: String, fromKey: String, toKey: String, alter: Int = 0, toSolfaCode: Boolean = false): String {
            val regexFound = REGEX_ONE_NOTE.find(note)
            if (regexFound == null) {
                return note
            }
            val noteNaked = regexFound.groupValues[1]
            val originalOctaveStr = regexFound.groupValues[2]
            val rest = regexFound.groupValues[3]
            val noteNum = noteToNumber.indexOf(noteNaked)
            val oldKey = keyToNumber.indexOf(fromKey)
            val newKey = keyToNumber.indexOf(toKey)
            if (oldKey == -1 || newKey == -1) return note

            var keyShift = oldKey - newKey

            var newNoteNum = noteNum + keyShift + alter
            var octaveShift = 0
            val noteSize = noteToNumber.size

            while (newNoteNum < 0) {
                newNoteNum += noteSize
                octaveShift -= 1
            }
            while (newNoteNum >= noteSize) {
                newNoteNum -= noteSize
                octaveShift += 1
            }

            val originalOctaveVal = octaveToInt(originalOctaveStr)
            val finalOctaveVal = originalOctaveVal + octaveShift
            val finalOctaveStr = intToOctave(finalOctaveVal)

            val transposedNote = noteToNumber[newNoteNum]
            return transposedNote + finalOctaveStr + rest
        }
        fun octaveToInt(octaveStr: String): Int {
            var valOctave = 0
            for (char in octaveStr) {
                when (char) {
                    '\'', '¹' -> valOctave += 1
                    ',', '₁' -> valOctave -= 1
                    '²' -> valOctave += 2
                    '₂' -> valOctave -= 2
                    '³' -> valOctave += 3
                    '₃' -> valOctave -= 3
                    '⁴' -> valOctave += 4
                    '₄' -> valOctave -= 4
                }
            }
            return valOctave
        }

        fun intToOctave(octaveVal: Int): String {
            val index = octaveVal + 4
            return if (index in octaveSigns.indices) {
                octaveSigns[index]
            } else if (octaveVal > 0) {
                "'".repeat(octaveVal)
            } else if (octaveVal < 0) {
                ",".repeat(-octaveVal)
            } else {
                ""
            }
        }

        fun transposeKey(baseKey: String, interval: Int): String {
            if (baseKey.isBlank()) return "C"

            val isMinor = baseKey.endsWith("m", ignoreCase = true)
            val rootKey = if (isMinor) baseKey.dropLast(1) else baseKey
            val baseIndex = keyToNumber.indexOfFirst { it.equals(rootKey, ignoreCase = true) }
            if (baseIndex == -1) return baseKey
            val newIndex = (baseIndex + interval).mod(12)
            val newRootKey = keyToNumber[newIndex]

            return if (isMinor) "${newRootKey}m" else newRootKey
        }
        @OptIn(ExperimentalMaterial3Api::class) // Ajoutez cette annotation pour utiliser ExposedDropdownMenuBox
        @Composable
        fun chooseKey(
            modifier: Modifier = Modifier,
            label: String = "Choose a key",
            menuItemData: List<String> = keyToNumber,
            onOptionSelected: (String) -> Unit
        ) {
            var expanded by remember { mutableStateOf(false) }
            Box(
                modifier = modifier
                    .padding(0.dp)
            ) {
                IconButton(onClick = {expanded = !expanded}) {
                    Icon(Icons.Default.ArrowDropDown, contentDescription = label)
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false}
                ) {
                    menuItemData.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option)},
                            onClick = {
                                onOptionSelected(option)
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}