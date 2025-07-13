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