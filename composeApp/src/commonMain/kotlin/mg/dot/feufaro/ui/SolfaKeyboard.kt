package mg.dot.feufaro.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardBackspace
import androidx.compose.material.icons.automirrored.filled.KeyboardTab
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mg.dot.feufaro.provideSettings
import mg.dot.feufaro.solfa.Transpose

enum class OctaveMode {
    LOWER, NORMAL, UPPER
}
val SOLFA_NOTES = Transpose.noteToNumber

@Composable
fun SolfaKeyboard(
    isAndroidLandscape: Boolean,
    currentVoiceIndex: Int,
    currentValue: String = "",
    onNoteClick: (String) -> Unit,
    onTabClick: () -> Unit,
    onBackspaceClick: () -> Unit,
    onBuildClick: () -> Unit,
    onCloseClick: () -> Unit,
    onCustomSymbolClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedOctave by remember { mutableStateOf("") }
    val voiceLabels = listOf("S", "A", "T", "B")

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF232323)),
        color = Color(0xFF232323),
        tonalElevation = 8.dp
    ) {
        val firstLineKeyboardheight = if(isAndroidLandscape) 25.dp else 36.dp
        Row(
            modifier = Modifier
                .padding(6.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onTabClick,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.height(firstLineKeyboardheight)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Default.KeyboardTab,
                            contentDescription = "Solfakey tab",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = voiceLabels.getOrElse(currentVoiceIndex) { "S" },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    BasicTextField(
                        value = currentValue,
                        onValueChange = {},
                        readOnly = true,
                        textStyle = TextStyle(
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        modifier = Modifier
                            .weight(1.5f)
                            .height(firstLineKeyboardheight)
                            .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    )

                    OutlinedButton(
                        onClick = { onNoteClick(",") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF383838)),
                        modifier = Modifier.height(firstLineKeyboardheight).weight(0.7f)
                    ) {
                        Text(",", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onNoteClick("'") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF383838)),
                        modifier = Modifier.height(firstLineKeyboardheight)
                    ) {
                        Text("'", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Spacer(modifier = Modifier.weight(0.5f))
                    KeyButton("di", Modifier.weight(1f), isAndroidLandscape = isAndroidLandscape) { onNoteClick("di") }
                    KeyButton("ri", Modifier.weight(1f), isAndroidLandscape = isAndroidLandscape) { onNoteClick("ri") }
                    Spacer(modifier = Modifier.weight(1.3f))
                    KeyButton("fi", Modifier.weight(1f), isAndroidLandscape = isAndroidLandscape) { onNoteClick("fi") }
                    KeyButton("si", Modifier.weight(1f), isAndroidLandscape = isAndroidLandscape) { onNoteClick("si") }
                    KeyButton("ta", Modifier.weight(1f), isAndroidLandscape = isAndroidLandscape) { onNoteClick("ta") }
                    Spacer(modifier = Modifier.weight(0.5f))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val diatonicNotes = listOf("d", "r", "m", "f", "s", "l", "t")
                    for (note in diatonicNotes) {
                        KeyButton(note, Modifier.weight(1f), isAndroidLandscape = isAndroidLandscape) { onNoteClick(note) }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    KeyButton("―", Modifier.weight(1f), isAndroidLandscape = isAndroidLandscape) { onCustomSymbolClick("-") }
                    KeyButton("• ，", Modifier.weight(1f), isAndroidLandscape = isAndroidLandscape) { onCustomSymbolClick(";") }
                    KeyButton("•", Modifier.weight(0.5f), isAndroidLandscape = isAndroidLandscape) { onCustomSymbolClick(".") }
                    KeyButton("，", Modifier.weight(0.5f), isAndroidLandscape = isAndroidLandscape) { onCustomSymbolClick(" ,") }
                    KeyButton("Espace", Modifier.weight(1.6f), isAndroidLandscape = isAndroidLandscape) { onCustomSymbolClick(" ") }
                    KeyButton("(", Modifier.weight(0.6f), isAndroidLandscape = isAndroidLandscape) { onCustomSymbolClick("(") }
                    KeyButton(")", Modifier.weight(0.6f), isAndroidLandscape = isAndroidLandscape) { onCustomSymbolClick(")") }
                    KeyButton("<", Modifier.weight(0.5f), isAndroidLandscape = isAndroidLandscape) { onCustomSymbolClick("<") }
                    KeyButton(">", Modifier.weight(0.5f), isAndroidLandscape = isAndroidLandscape) { onCustomSymbolClick(">") }
                    KeyButton("z", Modifier.weight(1f), isAndroidLandscape = isAndroidLandscape) { onNoteClick("z") }
                }
            }

            Column(
                modifier = Modifier.width(48.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Button(
                    onClick = onCloseClick,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Solfakey close", tint = MaterialTheme.colorScheme.onErrorContainer)
                }

                Button(
                    onClick = onBackspaceClick,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A4A4A)),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Default.KeyboardBackspace, contentDescription = "Solfakey backspace", tint = Color.White)
                }

                Button(
                    onClick = onBuildClick,
                    modifier = Modifier.fillMaxWidth().weight(1.2f),
                    shape = RoundedCornerShape(4.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(imageVector = Icons.Default.Save, contentDescription = "Solfakey save", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun KeyButton(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xFF383838),
    isAndroidLandscape: Boolean,
    onClick: () -> Unit
) {
    val keyboardHeight = if(isAndroidLandscape) 30.dp else 49.dp
    Button(
        onClick = onClick,
        modifier = modifier.height(keyboardHeight),
        shape = RoundedCornerShape(4.dp),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor),
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = MaterialTheme.typography.labelMedium.fontSize,
            fontWeight = FontWeight.Bold
        )
    }
}

class SolfaKeyboardState {
    var isVisible by mutableStateOf(false)
        private set

    var isDialogActive by mutableStateOf(false)
    var activeVoiceIndex by mutableStateOf(0)
        private set

    var currentText by mutableStateOf("")
    var onNoteInput: ((String) -> Unit)? = null
    var onBackspace: (() -> Unit)? = null
    var onCloseDialog: (() -> Unit)? = null
    var onBuildEdit: (() -> Unit)? = null
    var onCustomSymbol: ((String) -> Unit)? = null
    var onTabNextVoice: (() -> Unit)? = null
    var onMarker: (() -> Unit)? = null
    var dialogPosition by mutableStateOf(IntOffset.Max)

    var customOffset by mutableStateOf<androidx.compose.ui.unit.DpOffset?>(null)
    private val prefs = provideSettings()

    init {
        val savedX = prefs.getFloat("solfa_keyboard_x", -1f)
        val savedY = prefs.getFloat("solfa_keyboard_y", -1f)
        if (savedX != -1f && savedY != -1f) {
            customOffset = androidx.compose.ui.unit.DpOffset(savedX.dp, savedY.dp)
        }
    }

    fun updateCustomOffset(newOffset: androidx.compose.ui.unit.DpOffset) {
        customOffset = newOffset
        prefs.putFloat("solfa_keyboard_x", newOffset.x.value)
        prefs.putFloat("solfa_keyboard_y", newOffset.y.value)
    }

    fun show(
        initialVoice: Int = 0,
        initialValue: String = "",
        onNote: (String) -> Unit,
        onDelete: () -> Unit,
        onSymbol: (String) -> Unit,
        onBuild: () -> Unit,
        onClose: () -> Unit,
        onTab: () -> Unit
    ) {
        if (!isDialogActive) return
        activeVoiceIndex = initialVoice
        onNoteInput = onNote
        onBackspace = onDelete
        onCustomSymbol = onSymbol
        onCloseDialog = onClose
        onBuildEdit = onBuild
        onTabNextVoice = onTab
        isVisible = true
    }

    fun hide() {
        isVisible = false
    }
}

@Composable
fun rememberSolfaKeyboardState() = remember { SolfaKeyboardState() }

val LocalSolfaKeyboardState = staticCompositionLocalOf <SolfaKeyboardState> {
    error("Aucun SolfaKeyboardState fourni")
}