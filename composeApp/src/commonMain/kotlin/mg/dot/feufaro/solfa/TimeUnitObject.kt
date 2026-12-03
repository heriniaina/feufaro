package mg.dot.feufaro.solfa

import SharedScreenModel
import SharedScreenModel.ABModeState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Popup
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.core.annotation.InternalVoyagerApi
import cafe.adriel.voyager.navigator.internal.BackHandler
import com.russhwolf.settings.Settings
import feufaro.composeapp.generated.resources.Emmentaler
import feufaro.composeapp.generated.resources.PTSerif_Bold
import feufaro.composeapp.generated.resources.PT_Serif_Bold_Italic
import feufaro.composeapp.generated.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import mg.dot.feufaro.ContextualMenu
import mg.dot.feufaro.DisplayConfigManager
import mg.dot.feufaro.FileRepository
import mg.dot.feufaro.TUODetailDialog
import mg.dot.feufaro.data.GridTUOData
import mg.dot.feufaro.getPathValidator
import mg.dot.feufaro.getPlatform
import mg.dot.feufaro.provideSettings
import mg.dot.feufaro.ui.rememberFileSaveLauncher
import mg.dot.feufaro.viewmodel.MidiMarkers
import mg.dot.feufaro.viewmodel.SolfaScreenModel
import org.jetbrains.compose.resources.Font
import org.koin.compose.koinInject
import java.io.File
import kotlin.math.min
import kotlin.math.roundToInt

val FEUFAROO_TRIOLET_COLOR = Color.DarkGray
val FEUFAROO_KEY_CHANGE_COLOR = Color.Blue
@Stable
class TimeUnitObject (val pTemplate: PTemplate, val prevTUO: TimeUnitObject?, countOfN: Int) {
    var mutableNoteVersion: Int by mutableStateOf(0)
    private var lyrics: MutableList<POneStanzaLyrics> = mutableListOf()
    var sep0: String = ""
    val tuNotes: MutableList<TUNote> = mutableListOf()
    val numBlock: Int
    var markerBefore: String = ""
    private var annotated : Boolean
    var transposeNewKey: String = ""
    var transposeOldKey: String = ""
    var firstTuoIndex: Int = -1
    companion object {
        var nbBlock: Int = 0
        var sep1: String = ""
        var _hasMarker: Boolean by mutableStateOf(false)
        var nbStanzas: Int = 0
        fun hasMarker(yes: Boolean) {
            _hasMarker = yes
        }
        var lastHairPinStart: Int = -1
        var lastHairPinSymbol: Char? = null
        fun startHairPin(hairPinSymbol: Char, hairPinBlock: Int) {
            lastHairPinSymbol = hairPinSymbol
            lastHairPinStart = hairPinBlock
        }
        fun endHairPin() {
            lastHairPinStart = -1
            lastHairPinSymbol = null
        }
        var transposeAsIf: String = ""
        var transposeTo: String = ""
        fun changeTransposeAsIf(asIf: String) {
            transposeAsIf = asIf
        }
        fun changeTransposeTo(to: String) {
            transposeTo = to
        }
    }
    init {
        nbBlock++
        numBlock = nbBlock
        sep0 = sep1
        sep1 = pTemplate.separatorAfter
        nbStanzas = 0
        annotated = false
        if (pTemplate.template == "") {
            repeat(countOfN) {
                tuNotes.add(it, TUNote())
            }
        }
    }
    fun hasHairPin(): Char? {
        if (pTemplate.hasMarker($$"${<}")) {
            return '<'
        }
        if (pTemplate.hasMarker($$"${>}")) {
            return '>'
        }
        if (pTemplate.hasMarker($$"${=}")) {
            return '='
        }
        return null
    }
    fun isTriolet(): Boolean {
        return pTemplate.hasMarker($$"$T")
    }
    fun isLitany(): Boolean = pTemplate.hasMarker($$"${L}")

    fun litanyText(stanzaNumber: Int): String? {
        if (!isLitany()) return null
        return lyrics.firstNotNullOfOrNull { it.getLitany(stanzaNumber) }?.takeIf { it.isNotBlank() }
    }

    fun addLyrics(lyricsIn: POneStanzaLyrics) {
        lyrics.add(lyricsIn)
    }
    private fun addNote(voiceNumber: Int, noteString: String, nextMarker: Char) {
        val tuNote = tuNotes.getOrNull(voiceNumber)?.addNote(noteString)
        if (tuNote == null) {
            val prevTUNote: TUNote? = prevTUO?.tuNotes?.getOrNull(voiceNumber)
            val newNote = TUNote()
            newNote.prevTUNote = prevTUNote
            newNote.prevTUO = prevTUO
            newNote.addNote(noteString)
            newNote.addMarker('0', markerBefore)
            tuNotes.add(voiceNumber, newNote)
        }
        tuNotes[voiceNumber].addMarker(nextMarker)
    }
    fun addNote(voiceNumber: Int, oneVoiceNote: MutableList<PNotes>, nIndex: Int, nextMarker: Char) {
        val thisNote: Note? = oneVoiceNote.getOrNull(nIndex)?.toNote()
        val tuNote = tuNotes.getOrNull(voiceNumber)
        if (tuNote == null) {
            val newTUNote = newTUNote(voiceNumber, thisNote, nextMarker, markerBefore)
            tuNotes.add(voiceNumber, newTUNote)
        } else {
            tuNote.from(thisNote)
        }
    }

    val voiceMarkers: MutableMap<Int, String> = mutableMapOf()

    fun addVoiceMarker(voiceNumber: Int, markerText: String) {
        if (markerText.isNotBlank()) {
            voiceMarkers[voiceNumber] = markerText
        }
    }
    private fun newTUNote(voiceNumber: Int, thisNote: Note?, newMarker: Char, markerBefore: String): TUNote {
        val prevTUNote: TUNote? = prevTUO?.tuNotes?.getOrNull(voiceNumber)
        val newNote = TUNote()
        newNote.prevTUNote = prevTUNote
        newNote.prevTUO = prevTUO
        newNote.from(thisNote)
        if (newMarker != ' ') {
            newNote.addMarker(newMarker, markerBefore)
        }
        return newNote
    }
    fun markBefore(newMarker: Char) {
        markerBefore += newMarker
    }
    fun addMarkerForVoice(newMarker: Char, voiceNumber: Int) {
        tuNotes.getOrNull(voiceNumber)?.addMarker(newMarker)
    }
    fun addMarker(newMarker: Char) {
        if (tuNotes.isEmpty()) {
            markBefore(newMarker)
        }
        tuNotes.forEach {
            it.addMarker(newMarker)
        }
    }
    fun addBlank(voiceNumber: Int, blank: Char) {
        val blankString = if (blank == '-' || blank == 'w') "-" else ""
        addNote(voiceNumber, blankString, '0')
    }
    fun getNum(): Int {
        return numBlock
    }
    fun setOldKey(theOldKey: String) {
        transposeOldKey = theOldKey
    }
    fun noteAsMultiString(): String {
        val separatorBefore = when (sep0) {
            ":" -> sep0
            "!" -> "|"
            else -> ""
        }
        val markersBefore = ""
        val transposeFrom = pTemplate.hasKeyChange()
        val transposeTo = if (transposeFrom != "") {
            transposeOldKey = transposeFrom
            prevTUO?.transposeOldKey ?: "Bb"
        } else {
            if (transposeOldKey != prevTUO?.transposeOldKey) {
                transposeOldKey = prevTUO?.transposeOldKey ?: transposeOldKey
            }
            ""
        }
        if (pTemplate.template == "z") {
            return "$separatorBefore\n$separatorBefore\n$separatorBefore\n$separatorBefore"
        }
        val retour = tuNotes.drop(1).joinToString (separator = "\n"){
            separatorBefore + markersBefore + it.toString(transposeFrom, transposeTo).replace(BRACKETS_REGEX, "")
        }
        return retour
    }
    fun annotate() {
        // We must annotate once, because, annotations can be called asynchronously after first filling
        if (!annotated) {
            tuNotes.forEachIndexed { voiceNumber, tuNote ->
                tuNote.annotate(voiceNumber)
            }
            annotated = true
        }
    }
    fun annotations(): List<AnnotatedTUO> {
        val xreturn = tuNotes.mapNotNull {
            it.annotations
        }
        return xreturn
    }

    fun lyricsAsMultiString(stanzaNumber: Int): String {
        var result: MutableList<String> = emptyList<String>().toMutableList()
        lyrics.forEach {
            val byLines = it.toList(stanzaNumber)
            byLines.forEachIndexed { i, v ->
                while(result.size <= i) {
                    result.add(i, "")
                }
                result[i] += "\u00A0$v"
            }
        }
        return result.joinToString(separator = "\n") { it }
    }
            fun getSingleSyllable(stanzaNumber: Int): List<String> {
                val finalLines = mutableListOf<String>()

                lyrics.forEach { stanzaLyrics ->
                    val lines = stanzaLyrics.toList(stanzaNumber)
                    lines.forEachIndexed { index, text ->
                        val trimmed = text.trim()
                        if (index < finalLines.size) {
                            finalLines[index] = "${finalLines[index]} $trimmed".trim()
                        } else {
                            finalLines.add(trimmed)
                        }
                    }
                }

                return finalLines
            }
    private var cachedCumulativeMod: Int? = null

    fun getCumulativeModulationInterval(): Int {
        cachedCumulativeMod?.let { return it }
        val notes = noteAsMultiString()
        var modDelta = 0
        for (token in notes.split(MOD_TOKEN_SPLIT_REGEX)) {
            val modMatch = MODULATION_REGEX.matchEntire(token.trim()) ?: continue
            val oldIdx = Transpose.noteToNumber.indexOf(modMatch.groupValues[1])
            val newIdx = Transpose.noteToNumber.indexOf(modMatch.groupValues[3])
            if (oldIdx != -1 && newIdx != -1) {
                val oldTotal = oldIdx + Transpose.octaveToInt(modMatch.groupValues[2]) * 12
                val newTotal = newIdx + Transpose.octaveToInt(modMatch.groupValues[4]) * 12
                modDelta = oldTotal - newTotal
                break
            }
        }
        val result = (prevTUO?.getCumulativeModulationInterval() ?: 0) + modDelta
        cachedCumulativeMod = result
        return result
    }
}

private val REGEX_CLEAN_PREFIX = Regex("(\\d+\\.)+")
private val BRACKETS_REGEX = Regex("[\\(\\)\\[\\]]")
private val MODULATION_REGEX = Regex(">([drmfslt][ia]?)([₄₃₂₁¹²³⁴',]*)>([drmfslt][ia]?)([₄₃₂₁¹²³⁴',]*)")
private val MOD_TOKEN_SPLIT_REGEX = Regex("(?<=[:|•\\s])|(?=[:|•\\s])")
private val musicForPtSerifBIRegex = Regex("""^(Largh\.|Grave|Largo|Lento|Adagio|And\.|Andantino|Mod\.|Moderato|Alleg\.|All\.|Viv\.|Vivacissimo|Presto|Prestiss\.|accel\.|rit\.|rall\.|riten\.|string\.|allarg\.|a tempo|Tempo I|rubato|meno mosso|più mosso|cres\.|<|decresc\.|dim\.|>|rfz|fp|pf|sub\.p|sub\.f)""",RegexOption.IGNORE_CASE)
private val musicForEmmentRegex = Regex(
    """^(?:[mfp]+|sfz|sf|fz|rfz)$""",
    RegexOption.IGNORE_CASE
)


private val blankPrefixRegex =Regex("""z([0-9A-Z])[:]""")
private val noteRegex = Regex("([drmfsltDRFSTw][ia]?|―)[0-9'¹²³⁴₁₂₃₄,]*")
private val inclusionRegex = Regex("^I([0-9]):(.*)")

@Composable
fun TimeUnitComposable(
    tuo: TimeUnitObject,
    stanzaNumber: Int,
    gridColumnCount: Int,
    gridActive: Boolean,
    isCurrentBlock: Boolean = false,
    parentFocusRequester: FocusRequester? = null,
    transpositionInterval: Int,
    hairpinRange: HairpinRange? = null,
    isInABrange: Boolean = false,
    abModeState: ABModeState,
) {
    val col = if (tuo.getNum() % 2 == 0) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.05f) else MaterialTheme.colorScheme.error.copy(alpha = 0.05f)
    val currentDensity = LocalDensity.current
    val colorUnderline = MaterialTheme.colorScheme.onSecondary
    val targetColor = when {
        gridActive && abModeState != ABModeState.WAITING_FOR_A -> MaterialTheme.colorScheme.secondary
        isInABrange -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)
        else -> col
    }
    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 100)
    )

    val focusRequesters = remember { List(4) { FocusRequester() } }
    val isLitany = tuo.isLitany()
    val rawText = remember(tuo, transpositionInterval) {
        val notes = tuo.noteAsMultiString()
        val initialMod = tuo.prevTUO?.getCumulativeModulationInterval() ?: 0
        // Mettre en cache les annotations et les chaînes transposées
        Transpose.transposeText(text = notes, interval = transpositionInterval, initialModulationInterval = initialMod)
    }
    val rawLines = remember(rawText) { rawText.lines() }
    val multiLineText = remember(tuo, transpositionInterval, isLitany) {
        if (isLitany) SolfaLabels.toLabels(rawText) else rawText
    }

    val annotationsCache = remember(tuo, transpositionInterval) {
        tuo.annotate()
        tuo.annotations()
    }

    Column(
        modifier = Modifier
            .background(animatedColor)
    ) {
        Row (modifier = Modifier.height(IntrinsicSize.Min)){
            if (tuo.sep0 == "/" || tuo.sep0 == "|") {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(Color.Black)
                )
                if (tuo.sep0 == "/") {
                    Box(modifier = Modifier.width(2.dp))
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(Color.Black)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .fillMaxHeight()
                )
            }
            /*tuo.annotate()*/
            // Utile pour que Compose recalcule la cellule. La valeur sera toutefois toujours égale à ""
            val mutableNoteVersionX = if (tuo.mutableNoteVersion == -1) "7" else ""
            var textLayoutResult: TextLayoutResult? by remember { mutableStateOf(null) }
            Box (modifier = Modifier.fillMaxWidth()
                .drawBehind {
                    annotationsCache.map { ta ->
                        ta.underlineSpec.map { us ->
                            var xStart = 0f
                            val separatorLength = if (tuo.sep0 in listOf(":", "!")) 1 else 0
                            val leftMarginUnderlineDp = when (tuo.sep0) {
                                "!" -> 8.dp
                                ":" -> 3.dp
                                else -> 0.dp
                            }
                            val leftMarginUnderline = with(currentDensity) {
                                leftMarginUnderlineDp.toPx()
                            }
                            val rawLine = rawLines.getOrNull(ta.voiceNumber - 1).orEmpty()
                            fun shifted(idx: Int) = if (isLitany) idx + SolfaLabels.extraChars(rawLine, idx) else idx
                            val lineCount = textLayoutResult?.lineCount ?: 0
                            val targetLineIndex = ta.voiceNumber - 1

                            if (targetLineIndex >= 0 && targetLineIndex < lineCount) {
                                if (us.x > -1) {
                                    val lineGlobalStartOffset = textLayoutResult?.getLineStart(ta.voiceNumber - 1) ?: 0
                                    val globalStartIndex = lineGlobalStartOffset + shifted(us.x)
                                    xStart = textLayoutResult?.getCursorRect(globalStartIndex)?.left ?: 0f
                                    if (us.isNewParen) {
                                        xStart += leftMarginUnderline
                                    }
                                }
                                var xEnd = size.width
                                if (us.y > -1 ) {
                                    val lineGlobalStartOffset = textLayoutResult?.getLineStart(ta.voiceNumber - 1) ?: 0
                                    // don't ask me why + 1 here makes it work, but it works.
                                    val globalEndIndex = min(lineGlobalStartOffset + shifted(us.y + separatorLength + 1), multiLineText.length)

                                    xEnd = textLayoutResult?.getCursorRect(globalEndIndex)?.right ?: size.width
                                }
                            //if (it.underlineSpec.size > 0) {
                                val totalHeight = textLayoutResult?.size?.height ?: 0
                                // # FIX
                                val nbNotes = multiLineText.count { it == '\n' } +1
                                val yPos = ta.voiceNumber * totalHeight.toFloat() / nbNotes
                                drawLine(
                                    color = colorUnderline,
                                    start = Offset(xStart, yPos),
                                    end = Offset(xEnd, yPos)
                                )
                            }
                        }
                    }
                }
            ){
                val annotatedText = remember(multiLineText, MaterialTheme.colorScheme.primary) {
                    buildAnnotatedString {
                        val lines = multiLineText.lines()
                        lines.forEachIndexed { lineIndex, line ->
                            if (lineIndex > 0) {
                                append("\n")
                            }
                            line.split(">").mapIndexed { index, text ->
                                if (index % 2 == 0) {
                                    append(text)
                                } else {
                                    withStyle(
                                        style = SpanStyle(
                                            fontSize = 10.sp,
                                            baselineShift = BaselineShift.Superscript,
                                            //fontStyle = FontStyle.Italic,
                                            /*color = MaterialTheme.colorScheme.primary*/
                                        )) {
                                        append(text+" ")
                                    }
                                }
                            }
                        }
                    }
                }
                Text(
                    text = annotatedText,
                    style = MaterialTheme.typography.bodyLarge,
                    onTextLayout = { result ->
                        textLayoutResult = result
                    }
                 )
            }
        }
        /*AutoResizingText(
            text = tuo.lyricsAsMultiString(stanzaNumber),
            minFontSize = 16.sp,
            maxFontSize = 16.sp,
            maxLines = 2,
            modifier = Modifier.fillMaxWidth()
        )*/
    }
}

data class TUOWidthMeasure(val width: Dp, val isReady: Boolean)

data class HairpinRange(val startBlock: Int, val endBlock: Int, val symbol: Char)

@Composable
fun bestTUOWidth(
    items: List<TimeUnitObject>,
    stanzaNumber: Int = 1,
    transpositionInterval: Int = 0,
    noteStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    reducedLyricStyle: TextStyle = MaterialTheme.typography.labelLarge
): TUOWidthMeasure {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    var maxWidth by remember(items, noteStyle, transpositionInterval) {
        mutableStateOf(0.dp)
    }
    var isReady by remember(items, noteStyle, transpositionInterval) {
        mutableStateOf(false)
    }

    LaunchedEffect(items, noteStyle, transpositionInterval) {
        isReady = false
        val widthCache = HashMap<String, Int>()
        var maxPx = 0
        items.forEachIndexed { i, tuo ->
            val prevMod = tuo.prevTUO?.getCumulativeModulationInterval() ?: 0
            val rawNotes =  Transpose.transposeText(
                text = tuo.noteAsMultiString(),
                interval = transpositionInterval,
                initialModulationInterval = prevMod
            )
            val transposed = if (tuo.isLitany()) SolfaLabels.toLabels(rawNotes) else rawNotes
            transposed.lines().forEach { line ->
                val w = widthCache.getOrPut(line) {
                    textMeasurer.measure(
                        text = parseNoteToAnnotatedString(line),
                        style = noteStyle, maxLines = 1, softWrap = false
                    ).size.width
                }
                if (w > maxPx) maxPx = w
            }
            if (i % 8 == 7) yield()
        }
        maxWidth = with(density) { maxPx.toDp() } + 5.dp
        isReady = true
//        println("=== [DEBUG TUO] Largeur retenue (maxWidth finale) : $maxWidth ===")
    }

    return TUOWidthMeasure(maxWidth, isReady)
}


fun parseNoteToAnnotatedString(
    rawNote: String,
    superscriptStyle: SpanStyle = SpanStyle(
        fontSize = 10.sp,
        baselineShift = BaselineShift.Superscript
    )
): AnnotatedString {
    return buildAnnotatedString {
        val parts = rawNote.split(">")
        parts.forEachIndexed { index, text ->
            if (index % 2 == 1) {
                withStyle(superscriptStyle) {
                    append(text + " ")
                }
            } else {
                append(text)
            }
        }
    }
}

@Composable
fun AutoResizingText(
    text: String,
    modifier: Modifier = Modifier,
    maxFontSize: TextUnit = 24.sp, // Taille de police maximale de référence
    minFontSize: TextUnit = 10.sp, // Taille de police minimale autorisée
    textStyle: TextStyle = LocalTextStyle.current,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    maxLines: Int = 1 // Pour s'assurer que le texte ne déborde jamais sur deux lignes
) {
    var fontSize by remember { mutableStateOf(maxFontSize) }
    val textMeasurer = rememberTextMeasurer() // Mesure le texte hors de la composition
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier) {
        // La largeur disponible pour le texte
        val maxWidthPx = with(density) { maxWidth.toPx() }

        // Un Text() invisible ou non affiché pour mesurer le texte sans le dessiner directement
        // Vous pouvez aussi utiliser textMeasurer.measure() directement
        // On rend le texte visible une fois la taille ajustée pour éviter les clignotements.
        var readyToDraw by remember { mutableStateOf(false) }
        val textLinesCount = text.split("\n").size * maxLines

        Text(
            text = text,
            // Utiliser le même style que le Text final, mais ajuster la taille
            style = textStyle.copy(fontSize = fontSize),
            maxLines = textLinesCount, // Très important pour qu'il ne déborde pas en hauteur
            overflow = TextOverflow.Clip, // Masque si ça déborde encore (ne devrait pas si le calcul est bon)
            // onTextLayout est appelé après que le texte a été mesuré
            onTextLayout = { textLayoutResult: TextLayoutResult ->
                if (textLayoutResult.hasVisualOverflow && fontSize > minFontSize) {
                    // Si le texte déborde en largeur, réduisez la taille de la police
                    // Vous pouvez utiliser un pas plus fin ou une méthode de recherche binaire pour optimiser.
                    fontSize *= 0.9f // Réduire de 10% à chaque fois
                } else {
                    readyToDraw = true // La taille est stable ou min atteinte, on peut dessiner
                }
            },
            fontStyle  = fontStyle,
            fontWeight = fontWeight,
            // Le modificateur drawWithContent est utilisé pour retarder le dessin
            // jusqu'à ce que la taille de police finale soit déterminée.
            softWrap = false,
            modifier = Modifier.fillMaxWidth()
                .drawWithContent {
                    if (readyToDraw) {
                        drawContent()
                    }
                }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LazyVerticalGridTUO(
    viewModel: GridTUOData,
    gridWidthPx: Int,
    sharedScreenModel: SharedScreenModel,
    onGridWidthMeasured: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val displayConfigManager = koinInject<DisplayConfigManager>()
    val currentDisplayConfig by displayConfigManager.displayConfig.collectAsState()

    val tuoList  = viewModel.tuoList
    /*key(tuoList)*/ /*{*/

    var menuPosition by remember { mutableStateOf(Offset.Zero) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showDetailDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showContextualMenu by remember { mutableStateOf(false) }
    var selectedTUO by remember { mutableStateOf<TimeUnitObject?>(null) }
    var selectedIndex by remember { mutableStateOf(-1) }
    val regexMeasure = Regex("(\\d)/\\d").find(viewModel.measure)

    val focusRequester = remember { FocusRequester() }
    var selectedGridIndex by remember { mutableStateOf(0) }

    val colorUnderline = MaterialTheme.colorScheme.onSecondary
    LaunchedEffect(tuoList) {
        showContextualMenu = false
        showEditDialog = false
        showDetailDialog = false
        showAddDialog = false
        selectedIndex = -1
        selectedGridIndex = -1
        selectedTUO = null
    }

    val editMode by sharedScreenModel.modeEditor.collectAsState()
    val showFullChord by sharedScreenModel.harmonyView.collectAsState()
    var toggleWithDegreeAndChord by remember { mutableStateOf (false) }

    val focusManager = LocalFocusManager.current

    val platform = getPlatform()
    val isAndroid = platform.name.startsWith("Android")
    val activeIndex by sharedScreenModel.activeIndex.collectAsState()
    val loopState by produceState(Triple(-1L, -1L, false), sharedScreenModel.mediaPlayer) {
        while (true) {
            value = sharedScreenModel.mediaPlayer?.getLoopState() ?: Triple(-1L, -1L, false)
            kotlinx.coroutines.delay(250)
        }
    }
    val prefs: Settings = provideSettings()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { size ->
                onGridWidthMeasured(size.width)
            }
            .focusRequester(focusRequester)
            .focusable()
    ) {
        LaunchedEffect(editMode) {
            if (editMode) {
                focusRequester.requestFocus()
            }
        }
        val numerator = viewModel.measure.substringBefore("/").toIntOrNull() ?: 4
        val multiple = when (numerator) {
            2, 4, 8, 10 -> 4
            3, 6, 9, 12 -> 3
            else -> 4
        }
        val density = LocalDensity.current
        val horizontalArrangementSpacing: Dp = 0.dp
        val columnGroupString = regexMeasure?.groupValues?.get(1) ?: "1"
        val columnGroup = columnGroupString.toInt().coerceAtLeast(1)
        val customNoteStyle = MaterialTheme.typography.bodyLarge.copy(
            fontSize = currentDisplayConfig.fontSize.sp
        )
        val tuoWidthMeasure = bestTUOWidth(
            items = tuoList,
            noteStyle = customNoteStyle
        )
        val itemMinBaseWidth = tuoWidthMeasure.width
        val optimColGrid by sharedScreenModel.getOptimColGrid().collectAsState()
        val gridWidthDp = with(density) { gridWidthPx.toDp() }
        var initialWidthPx by remember { mutableStateOf<Int?>(null) }
        var hasResized by remember { mutableStateOf(false) }

        LaunchedEffect(gridWidthPx) {
            if (gridWidthPx > 0) {
                if (initialWidthPx == null) {
                    initialWidthPx = gridWidthPx
                } else if (gridWidthPx != initialWidthPx) {
                    hasResized = true
                }
            }
        }

        LaunchedEffect(optimColGrid, tuoList) {
            hasResized = false
            initialWidthPx = null
        }

        val isLayoutReady = if (optimColGrid > 0 && !hasResized) {
            true
        } else {
            tuoWidthMeasure.isReady && gridWidthDp > 0.dp
        }

        val gridCount by sharedScreenModel.gridCount.collectAsState()

        val baseGridColumnCount: Int = remember(
            gridWidthDp,
            tuoWidthMeasure.isReady,
            tuoWidthMeasure.width,
            multiple,
            optimColGrid,
            hasResized
        ) {
            if (optimColGrid > 0 && !hasResized) {
                optimColGrid
            } else {
                if (!tuoWidthMeasure.isReady || gridWidthDp <= 0.dp || tuoWidthMeasure.width <= 0.dp) {
                    multiple
                } else {
                    val horizontalPaddingDp = 64.dp
                    val rawCapacity = (gridWidthDp - horizontalPaddingDp) / tuoWidthMeasure.width
                    val rawColsInt = rawCapacity.toInt()
                    val roundedToMultiple = (rawColsInt / multiple) * multiple

//                    println("Largeur brute mesurée : $gridWidthDp")
//                    println("Largeur bloc TUO max : ${tuoWidthMeasure.width}")
//                    println("Capacité brute nette : $rawCapacity blocs (${rawCapacity.toInt()} entiers)")
//                    println("Nombre de colonnes retenu : $roundedToMultiple")
//                    println("=========================")
                    roundedToMultiple.coerceAtLeast(multiple)
                }
            }
        }

        val gridColumnCount = (baseGridColumnCount + gridCount).coerceAtLeast(multiple)
        val flowRowSize: Float = 0.98f / gridColumnCount

        val currentStanza = viewModel.stanza

        val tuoTimestamps by sharedScreenModel.tuoTimestamps.collectAsState()
        val activeRowIndex by sharedScreenModel.activeIndex.collectAsStateWithLifecycle()

        val abModeState by sharedScreenModel.abModeState.collectAsState()
        val hasVoiceLabels = tuoList.drop(1).any { it.voiceMarkers.isNotEmpty() }

        val maxLabelLength = remember(tuoList) {
            tuoList.drop(1).maxOfOrNull { tuo ->
                tuo.voiceMarkers.values.maxOfOrNull { it.length } ?: 0
            } ?: 0
        }

        val voiceLabelColumnWidth = remember(maxLabelLength) {
            println("→$maxLabelLength")
            when {
                maxLabelLength > 15 -> 130.dp
                maxLabelLength > 12 -> 115.dp
                maxLabelLength > 10 -> 100.dp
                else -> 65.dp
            }
        }

        val reductionCols = when {
            maxLabelLength > 12 -> 3
            maxLabelLength > 10 -> 2
            maxLabelLength > 0 -> 1
            else -> 0
        }
        val firstRowCols = if (hasVoiceLabels) (gridColumnCount - reductionCols).coerceAtLeast(1) else gridColumnCount


        val validTuosForVoice = tuoList.drop(1)
        val firstValidTuo = validTuosForVoice.firstOrNull()
        val measures = remember(tuoList, gridColumnCount, hasVoiceLabels, firstRowCols) {
            val allTuos = tuoList.drop(1)
            val result = mutableListOf<List<TimeUnitObject>>()
            if (allTuos.isEmpty()) return@remember result

            val firstChunkSize = minOf(allTuos.size, firstRowCols)
            result.add(allTuos.take(firstChunkSize))
            var currentIndex = firstChunkSize

            while (currentIndex < allTuos.size) {
                val nextChunkSize = minOf(allTuos.size - currentIndex, gridColumnCount)
                result.add(allTuos.subList(currentIndex, currentIndex + nextChunkSize))
                currentIndex += nextChunkSize
            }
            result
        }

       val hairpinByEndBlock: Map<Int, HairpinRange> = remember(tuoList) {
            val map = mutableMapOf<Int, HairpinRange>()
            var pendingStartBlock: Int? = null
            var pendingSymbol: Char? = null
            tuoList.drop(1).forEach { oneTUO ->
                when (oneTUO.hasHairPin()) {
                    '<', '>' -> {
                        pendingStartBlock = oneTUO.numBlock
                        pendingSymbol = oneTUO.hasHairPin()
                    }
                    '=' -> {
                        val startBlock = pendingStartBlock
                        val symbol = pendingSymbol
                        if (startBlock != null && symbol != null) {
                            map[oneTUO.numBlock] = HairpinRange(startBlock, oneTUO.numBlock, symbol)
                        }
                        pendingStartBlock = null
                        pendingSymbol = null
                    }
                    else -> Unit
                }
            }
            map
        }

    LaunchedEffect(measures, sharedScreenModel.stanza.value) {
        sharedScreenModel.updateSyllablesFromList(
            measures = measures,
            stanzaNumber = sharedScreenModel.stanza.value
        )

        val totalSyllables = sharedScreenModel.synchronizedSyllables.value.size
        //println("Sync complète effectuée SUR stz: ${sharedScreenModel.stanza.value}! Total colonnes : $totalSyllables")
    }
    var emmentaler = FontFamily(Font(Res.font.Emmentaler))
    var ptSerifBoldItalic = FontFamily(Font(Res.font.PT_Serif_Bold_Italic))
    var ptSerif = FontFamily(Font(Res.font.PTSerif_Bold))

    val textMeasurer = rememberTextMeasurer()
    val containerWidthDp = gridWidthDp / gridColumnCount
    /*val isAnySyllableTooLong = remember(currentStanza, gridWidthDp, gridColumnCount) {
        val allMeasuresSyllables = tuoList.drop(1).chunked(gridColumnCount).map { measureTUOss ->
            measureTUOss.map { it.getSingleSyllable(currentStanza) }.map { column ->
                column.map { syllable -> syllable.replace(REGEX_CLEAN_PREFIX, "").trim() }
            }
        }

        allMeasuresSyllables.any { measure ->
            measure.any { column ->
                column.any { syl ->
                    val textLayoutResult = textMeasurer.measure(
                        text = syl,
                        maxLines = 1,
                        softWrap = false
                    )
                    val textWidthDp = with(density) { textLayoutResult.size.width.toDp() }
                    textWidthDp > containerWidthDp
                }
            }
        }
    }*/

    val litanyLabels: Map<Int, Pair<String, String>> = remember(tuoList, currentStanza) {
        val map = LinkedHashMap<Int, Pair<String, String>>()
        tuoList.drop(1).forEach { litanyTuo ->
            val text = litanyTuo.litanyText(currentStanza)
            if (text != null) {
                map[litanyTuo.numBlock] = "⋆".repeat(map.size + 1) to text.trim()
            }
        }
        map
    }

    if (!isLayoutReady) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(64.dp),
                strokeWidth = 3.dp
            )
            Text(
                text = "𝄞 ♫",
                style = TextStyle(
                    fontSize = 28.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth()
        ){
            measures.forEachIndexed { measureIndex, measureTUOs ->
                key(measureIndex) {
                    val isFirstMeasureWithVoiceCol = (measureIndex == 0 && hasVoiceLabels)
                    val rowColumnCount = if (isFirstMeasureWithVoiceCol) firstRowCols else gridColumnCount
                    val rowCellWidth = if (isFirstMeasureWithVoiceCol) {
                        (gridWidthDp - voiceLabelColumnWidth).coerceAtLeast(0.dp) / rowColumnCount
                    } else {
                        gridWidthDp / gridColumnCount
                    }

                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isFirstMeasureWithVoiceCol) {
                            Spacer(modifier = Modifier.width(voiceLabelColumnWidth))
                        }
                        measureTUOs.forEachIndexed { indexInMeasure, tuo ->
                            Column(
                                modifier = Modifier
                                    .width(rowCellWidth)
                            ) {
                                if (TimeUnitObject._hasMarker) {
                                    val lineHeight = 20.sp
                                    val density = LocalDensity.current
                                    val lineHeightDp: Dp = with(density) {
                                        lineHeight.toDp()
                                    }
                                    var fontStyle = FontStyle.Normal
                                    var fontWeight = FontWeight.Normal
                                    val yHeight = with(density) { lineHeightDp.toPx() }

                                    TuoHeaderDecorations(
                                        tuo,
                                        colorUnderline,
                                        yHeight,
                                        hairpinByEndBlock,
                                        ptSerifBoldItalic,
                                        emmentaler,
                                        ptSerif,
                                        fontStyle
                                    )
                                }
                            }
                        }
                    }
                    if(showFullChord) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            measureTUOs.forEachIndexed { indexInMeasure, tuo ->
                                TuoChordRowItem(
                                    tuo,
                                    sharedScreenModel,
                                    rowCellWidth,
                                    gridColumnCount,
                                    toggleWithDegreeAndChord,
                                    onToggleChange = {
                                        toggleWithDegreeAndChord = it
                                    },
                                    modifier = Modifier.height(24.dp).fillMaxWidth()
                                )
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        if (isFirstMeasureWithVoiceCol && hasVoiceLabels) {
                            VoiceLabelCell(
                                tuoList = tuoList,
                                width = voiceLabelColumnWidth
                            )
                        }

                        measureTUOs.forEachIndexed { indexInMeasure, oneTUO ->
                            val globalIndex = (measureIndex * gridColumnCount) + indexInMeasure
                            val loopingState by sharedScreenModel.loopingState.collectAsState()
                            val pointA = loopingState.first
                            val pointB = loopingState.second

                            val isInABrange = if (pointA != -1 && pointB != -1) {
                                val min = minOf(pointA, pointB)
                                val max = maxOf(pointA, pointB)
                                globalIndex in min..max
                            } else {
                                false
                            }

                            val isActive = (globalIndex == activeRowIndex)
                            val isSelectedByKeyboard = (globalIndex == selectedGridIndex)

                            val isAbsoluteLastGrid = (globalIndex == tuoList.size - 2)
                            if (editMode && isAbsoluteLastGrid) {
                                val lastGridwidth = if(isAndroid) (rowCellWidth)*2 else ((rowCellWidth)*11)/10
                                Box(
                                    modifier = Modifier
                                        .width(lastGridwidth)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    GridActionMenu(
                                        onAddMeasureRight = {
                                            val state = TUOEditState(
                                                tuoIndex = 9999,
                                                templateFragment = "+"
                                            )
                                            sharedScreenModel.openTUOEditor(state)
                                        },
                                        onDeleteMeasure = {
                                            val state = TUOEditState(
                                                tuoIndex = 9999,
                                                templateFragment = "-"
                                            )
                                            sharedScreenModel.openTUOEditor(state)
                                        }
                                    )
                                }
                            } else {
                            val myTimestamp = sharedScreenModel.tuoTimestamps.value.getOrElse(globalIndex) { 0L }
                            var menuOffset by remember { mutableStateOf(Offset.Zero) }
                            val interactionSource = remember { MutableInteractionSource() }
                            val isHovered by interactionSource.collectIsHoveredAsState()

                            val hairPinState by sharedScreenModel.isPendingHairPinOnEdit.collectAsState()

                            val tooltipState = rememberTooltipState(isPersistent = true)

                            val showTooltipWarn = hairPinState.isPending && hairPinState.gridIndex == globalIndex
                            LaunchedEffect(hairPinState.isPending) {
                                if (showTooltipWarn) {
                                    tooltipState.show()
                                } else {
                                    tooltipState.dismiss()
                                }
                            }
                            key(oneTUO.numBlock) {
                                val content : @Composable () -> Unit = {
                                Box(modifier = Modifier
                                    .width(gridWidthDp / gridColumnCount)
                                    .then(
                                        if (hairPinState.isPending && hairPinState.gridIndex == globalIndex) {
                                            Modifier.background(
                                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f),
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .border(
                                        width = if (isSelectedByKeyboard && editMode) 2.dp else 0.dp,
                                        color = if (isSelectedByKeyboard && editMode) MaterialTheme.colorScheme.error else Color.Transparent,
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .background(
                                        if (isHovered) MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.05f) else Color.Transparent,
                                        RoundedCornerShape(4.dp)
                                    )
                                    .then(if (isSelectedByKeyboard && editMode)
                                        Modifier.border(2.dp, MaterialTheme.colorScheme.error, RoundedCornerShape(4.dp)) else Modifier)
                                    .then(if (isHovered)
                                        Modifier.background(MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.05f), RoundedCornerShape(4.dp)) else Modifier)
                                    .hoverable(interactionSource)
                                    /*.combinedClickable(
                                        interactionSource = interactionSource,
                                        indication = LocalIndication.current,
                                        onClick = { }
                                    )*/
                                    .pointerInput(globalIndex) {
                                        detectTapGestures(
                                            onTap = { offset ->
                                                if(editMode) {
                                                    selectedGridIndex = globalIndex
                                                    menuOffset = offset
                                                    selectedTUO = oneTUO
                                                    selectedIndex = globalIndex
                                                    showEditDialog = true
                                                } else {
                                                    val enableSmartP = prefs.getBoolean("smartBpoint", true)
                                                    when (abModeState) {
                                                        ABModeState.WAITING_FOR_A -> {
                                                            val smartIndexA = if (enableSmartP) {
                                                                sharedScreenModel.calculateSmartPointA(globalIndex)
                                                            } else {
                                                                globalIndex
                                                            }
                                                            sharedScreenModel.mediaPlayer?.setPointA(smartIndexA)
                                                            sharedScreenModel.setABModeState(ABModeState.WAITING_FOR_B)
                                                        }
                                                        ABModeState.WAITING_FOR_B -> {
                                                            val smartIndexB = if (enableSmartP) {
                                                                sharedScreenModel.calculateSmartPointB(globalIndex)
                                                            } else {
                                                                globalIndex
                                                            }
                                                            sharedScreenModel.mediaPlayer?.setPointB(smartIndexB)
                                                            sharedScreenModel.setABModeState(ABModeState.LOOP_ACTIVE)
                                                        }
                                                        ABModeState.IDLE, ABModeState.LOOP_ACTIVE -> {
                                                            sharedScreenModel.seekToGrid(globalIndex)
                                                            sharedScreenModel.updateActiveIndexByIndex(globalIndex)
                                                        }
                                                    }
                                                }
                                            },
                                            onDoubleTap = { offset ->
                                                if(editMode) {
                                                    selectedGridIndex = globalIndex
                                                    menuOffset = offset
                                                    selectedTUO = oneTUO
                                                    selectedIndex = globalIndex
                                                    showContextualMenu = true
                                                }
                                            }
                                        )
                                    }
                                ) {
                                    val currentInterval by sharedScreenModel.transpToCInt.collectAsState()
                                    TimeUnitComposable(
                                        tuo = oneTUO,
                                        stanzaNumber = currentStanza,
                                        gridColumnCount = gridColumnCount,
                                        gridActive = isActive,
                                        isCurrentBlock = isSelectedByKeyboard && editMode,
                                        parentFocusRequester = focusRequester,
                                        transpositionInterval = currentInterval,
                                        hairpinRange = hairpinByEndBlock[oneTUO.numBlock],
                                        isInABrange = isInABrange,
                                        abModeState = abModeState
                                    )

                                    if (showContextualMenu && selectedIndex == globalIndex) {
                                        Popup(
                                            alignment = Alignment.TopStart,
                                            offset = IntOffset(
                                                menuOffset.x.roundToInt(),
                                                menuOffset.y.roundToInt()
                                            ),
                                            onDismissRequest = { showContextualMenu = false }
                                        ) {
                                            ContextualMenu(onMenuItemClick = { item ->
                                                println("Clicked in TUO $globalIndex: $item")
                                                showContextualMenu = false
                                                when(item) {
                                                    "Modifier" -> {
                                                        showEditDialog = true
                                                    }
                                                    "Ajouter" -> {
                                                        showAddDialog = true
                                                    }
                                                    "Liste" -> {
                                                        showDetailDialog = true
                                                    }
                                                    else -> {
                                                        showDetailDialog = false
                                                    }
                                                }
                                            })
                                        }
                                    }

                                    val currentSelected = selectedTUO
                                    if ((showEditDialog || showDetailDialog) && currentSelected != null && selectedIndex == globalIndex) {
                                        val fileC = sharedScreenModel.fileContent.value ?: ""
                                        val lines = fileC.split("\n")
                                        TuoEditDialogWrapper(
                                            oneTUO = currentSelected,
                                            globalIndex = globalIndex,
                                            currentStanza = currentStanza,
                                            menuOffset = menuOffset,
                                            sharedScreenModel = sharedScreenModel,
                                            lines = lines,
                                            onDismiss = {
                                                showAddDialog = false
                                                showDetailDialog = false
                                                showEditDialog = false
                                            },
                                            onSaveSuccess = {
                                                showAddDialog    = false
                                                showEditDialog   = false
                                            },
                                            onIndexChanged = { newIndex ->
                                                selectedIndex = newIndex
                                                selectedGridIndex = newIndex
                                                val globalList = sharedScreenModel.tuoList.value
                                                val nextTUO = globalList.getOrNull(newIndex+1)

                                                if (nextTUO != null) {
                                                    selectedTUO = nextTUO
                                                }else {
                                                    showAddDialog = false
                                                    showDetailDialog = false
                                                    showEditDialog = false
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                                if (showTooltipWarn) {
                                    TooltipBox(
                                        state = tooltipState,
                                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                                        tooltip = {
                                            PlainTooltip {
                                                Text("Autre grille pour compléter")
                                            }
                                        }
                                    ) {
                                        content()
                                    }
                                } else {
                                    content()
                                }
                            }
                            }
                        }
                    }


                    val textMeasurer = rememberTextMeasurer()
                    val litanyStyle = MaterialTheme.typography.titleMedium
                    val litanyMaxWidthPx = with(density) { ((gridWidthDp / gridColumnCount) - 4.dp).toPx() }
                    val allTemps = measureTUOs.map { oneTUO ->
                        val litany = litanyLabels[oneTUO.numBlock]
                        if (litany != null) {
                            listOf(fitLitanyLabel(litany.first, litany.second, textMeasurer, litanyStyle, litanyMaxWidthPx))
                        } else {
                            oneTUO.getSingleSyllable(currentStanza)
                        }
                    }
                    val maxLines = allTemps.maxOfOrNull { it.size } ?: 0

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        val isFirstMeasureWithVoiceCol = (measureIndex == 0 && hasVoiceLabels)
                        if (isFirstMeasureWithVoiceCol) {
                            Spacer(modifier = Modifier.width(voiceLabelColumnWidth))
                        }
                        val columnWidthDp = gridWidthDp / gridColumnCount
                        val cleanAllTemps = allTemps.map { column ->
                            column.map { syllable ->
                                syllable.replace(REGEX_CLEAN_PREFIX, "").trim()
                            }
                        }
                        val isAnySyllableTooLong = remember(cleanAllTemps, columnWidthDp, density) {
                            cleanAllTemps.any { column ->
                                column.any { syl ->
                                    if (syl.isEmpty()) false
                                    else {
                                        val measuredDp = with(density) {
                                            textMeasurer.measure(
                                                text = syl,
                                                maxLines = 1,
                                                softWrap = false
                                            ).size.width.toDp()
                                        }
                                        measuredDp > columnWidthDp
                                    }
                                }
                            }
                        }
                        allTemps.forEachIndexed { syls_i, syllables ->
                            /*val fragmentU0 = measureTUOs[syls_i].pTemplate.template
                            println("Fragment=[$fragmentU0] -> Syllabes=$syllables")*/
                            Column(
                                modifier = Modifier
                                    .width(columnWidthDp)
                            ) {
                                val noteWidth = columnWidthDp
                                val density = LocalDensity.current
                                syllables.joinToString { " " }

                                val cleanSyllables = cleanAllTemps[syls_i]
                                cleanSyllables.forEachIndexed { index, syl ->
                                    var textWidth by remember { mutableStateOf(0.dp) }


                                    val textLayoutResult = textMeasurer.measure(
                                        text = syl,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    val textWidthDp = with(density) { textLayoutResult.size.width.toDp() }
                                    val containerWidthDp = gridWidthDp / gridColumnCount
                                    val isTooLong = textWidthDp > containerWidthDp

                                    val spacer = makeSpaceBetweenSyllables(textMeasurer, columnWidthDp)
                                    val (dynamicSpaceSyl, alignmentText) = spacer(syl, cleanAllTemps, syls_i, index)
                                    Text(
                                        text = dynamicSpaceSyl,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(end = 4.dp)
                                            .wrapContentSize(unbounded = true, align = alignmentText),
                                        softWrap = false,
                                        maxLines = 1,
                                        overflow = TextOverflow.Visible,
                                        style = TextStyle(
                                            color = when {
                                                litanyLabels.containsKey(measureTUOs[syls_i].numBlock) -> MaterialTheme.colorScheme.onBackground.copy(0.7f)
                                                (isTooLong) -> MaterialTheme.colorScheme.onBackground
                                                (index == 0) -> MaterialTheme.colorScheme.onBackground
                                                else -> MaterialTheme.colorScheme.onBackground
                                            },
                                            fontSize = if(isAnySyllableTooLong) MaterialTheme.typography.labelLarge.fontSize else MaterialTheme.typography.titleMedium.fontSize
                                        ),
                                        onTextLayout = { txtLayoutRes ->
                                            textWidth = with(density) { txtLayoutRes.size.width.toDp() }
                                            val textWidthPx = txtLayoutRes.size.width
                                            val noteWidthPx = with(density) { noteWidth.toPx() }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (litanyLabels.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 8.dp)
            ) {
                litanyLabels.values.forEach { (stars, fullText) ->
                    val cleanedFullText = fullText.replace(Regex("[_/]"), "")
                    Text(
                        text = "$stars$cleanedFullText",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(0.7f)
                    )
                }
            }
        }
        }
    }
    }
/*}*/
}

@Composable
private fun TuoChordRowItem(
    tuo: TimeUnitObject,
    sharedScreenModel: SharedScreenModel,
    gridWidthDp: Dp,
    gridColumnCount: Int,
    toggleWithDegreeAndChord: Boolean,
    onToggleChange: (Boolean) -> Unit,
    modifier: Modifier
) {
    val chordMap = (1..4).mapNotNull { voice ->
        val noteStr = tuo.tuNotes.getOrNull(voice)?.toString()
        if (noteStr != null) voice to noteStr else null
    }.toMap()

    val degreeName = remember(chordMap) {
        if (chordMap.isNotEmpty()) HarmonicAnalyzer.analyzeDegree(chordMap) else null
    }
    val appliedInterval by sharedScreenModel.transpositionInterval.collectAsState()
    val songKey = sharedScreenModel.songKey.value
    val chordName = remember(chordMap, songKey, appliedInterval) {
        if (chordMap.isNotEmpty()) HarmonicAnalyzer.analyzeChordName(chordMap, songKey, appliedInterval) else null
    }

    Column(
        modifier = Modifier
            .width(gridWidthDp)
    ) {
        val maxFontSize = 12.sp
        val minFontSize = 10.sp
        var currentFontSize by remember { mutableStateOf(maxFontSize) }

        TextButton(
            onClick = { onToggleChange(!toggleWithDegreeAndChord) },
            contentPadding = PaddingValues(0.dp),
            modifier = modifier
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val textToDisplay = if (toggleWithDegreeAndChord) (chordName ?: "") else (degreeName ?: "")

                Text(
                    text = textToDisplay,
                    onTextLayout = { textLayoutResult ->
                        if (textLayoutResult.hasVisualOverflow && currentFontSize > minFontSize) {
                            currentFontSize = (currentFontSize.value * 0.9f).sp
                        }
                    },
                    softWrap = false,
                    maxLines = 1,
                    overflow = TextOverflow.Visible,
                    style = TextStyle(
                        color = if (!toggleWithDegreeAndChord) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary.copy(
                            red = MaterialTheme.colorScheme.secondary.red * 0.4f,
                            green = MaterialTheme.colorScheme.secondary.green * 0.4f,
                            blue = MaterialTheme.colorScheme.secondary.blue * 0.4f
                        ),
                        fontWeight = FontWeight.Bold,
                        fontSize = currentFontSize
                    )
                )
            }
        }
    }
}

@Composable
private fun TuoHeaderDecorations(
    tuo: TimeUnitObject,
    colorUnderline: Color,
    yHeight: Float,
    hairpinByEndBlock: Map<Int, HairpinRange>,
    ptSerifBoldItalic: FontFamily,
    emmentaler: FontFamily,
    ptSerif: FontFamily,
    fontStyle: FontStyle
) {
    if (tuo.isTriolet()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val arcWidth = size.width * 0.65f
            drawArc(
                color = colorUnderline,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                //topLeft = Offset(0f, yHeight/* / 2*/),
                topLeft = Offset(size.width * 0.05f, -yHeight * 0.1f),
                size = Size(arcWidth, yHeight),
                style = Stroke(width = 2f)

            )
        }
    }

    val hairpinRange = hairpinByEndBlock[tuo.numBlock]
    if (hairpinRange != null) {
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val xStart =
                if (hairpinRange.symbol == '>') -size.width * (tuo.numBlock - hairpinRange.startBlock) else size.width / 2
            val xEnd =
                if (hairpinRange.symbol == '>') size.width / 2 else -size.width * (tuo.numBlock - hairpinRange.startBlock)
            val offsetUp = -yHeight * 0.30f
            val hairpinHeight = yHeight * 0.70f

            val yTop = 0f + offsetUp
            val yCenter = (hairpinHeight / 2) + offsetUp
            val yBottom = hairpinHeight + offsetUp

            drawLine(
                color = colorUnderline,
                start = Offset(x = xStart, y = yTop),
                end = Offset(xEnd, yCenter),
                strokeWidth = 0.5f
            )
            drawLine(
                color = colorUnderline,
                start = Offset(xStart, yBottom),
                end = Offset(xEnd, yCenter),
                strokeWidth = 0.5f
            )
        }
    }

    // problème si template = $QD:,-$QD
    tuo.pTemplate.resetCalledMarker()

    val markerList = tuo.pTemplate.markerToList()
    Row(
        modifier = Modifier.wrapContentSize(unbounded = true, align = Alignment.CenterStart),
        verticalAlignment = Alignment.CenterVertically
    ) {
        markerList.forEach { marker ->
            Column {
                var markerFontFamily: FontFamily = FontFamily.Default
                var markerFontSize: Float = MaterialTheme.typography.titleMedium.fontSize.value

                when {
                    musicForPtSerifBIRegex.matches(marker) -> {
                        markerFontSize = MaterialTheme.typography.titleMedium.fontSize.value
                        markerFontFamily = ptSerifBoldItalic
                    }

                    musicForEmmentRegex.containsMatchIn(marker) -> {
                        markerFontSize = MaterialTheme.typography.titleMedium.fontSize.value + 11
                        markerFontFamily = emmentaler
                    }

                    else -> {
                        markerFontFamily = ptSerif
                    }
                }
                Text(
                    text = marker,
                    modifier = Modifier
                        .wrapContentSize(unbounded = true, align = Alignment.CenterStart),
                    softWrap = false,
                    maxLines = 1,
                    fontStyle = fontStyle,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = MaterialTheme.colorScheme.onSecondary,
                        fontSize = markerFontSize.sp,
                        fontFamily = markerFontFamily
                    )
                )
                if (marker != markerList.last()) {
                    Spacer(modifier = Modifier.width(2.dp))
                }
            }
        }
    }
}

@Composable
private fun TuoEditDialogWrapper(
    oneTUO: TimeUnitObject,
    globalIndex: Int,
    currentStanza: Int,
    menuOffset: Offset,
    sharedScreenModel: SharedScreenModel,
    lines: List<String>,
    onDismiss: () -> Unit,
    onSaveSuccess: () -> Unit,
    onIndexChanged: (Int) -> Unit
) {
    val template = oneTUO.pTemplate.template

    val u0Idx = lines.indexOfFirst { it.startsWith("U0:") }
    val t0Idx = lines.indexOfFirst { it.startsWith("T0:") }

    val fullLine = when {
        t0Idx != -1 -> {
            lines[t0Idx]
        }

        u0Idx != -1 -> {
            lines[u0Idx]
        }

        else -> ""
    }
    val afterU0T0 = fullLine.substringAfter("0:")
    val match = blankPrefixRegex.find(afterU0T0)
    val blankPrefix = match?.groups?.get(1)?.value ?: ""

    val anchorsByVoice = (0..3).associate { voiceIdx ->
        val linePrefix = "N${voiceIdx + 1}:"
        val fullLine = lines.firstOrNull { it.startsWith(linePrefix) } ?: ""
        voiceIdx to extractAnchorFromNoteLine(fullLine)
    }
    val editState = TUOEditState(
        tuoIndex = oneTUO.firstTuoIndex,
        notesByVoice = (0..3).associate { i ->
            val rawNote = oneTUO.tuNotes.getOrNull(i + 1)?.toString() ?: ""
            val fixedNote = autoFixNote(rawNote, template)
            i to fixedNote
        },
        lyricsByStanza = (1..currentStanza).associate { s ->
            s to oneTUO.lyricsAsMultiString(currentStanza)
        }.toMutableMap(),
        templateFragment = oneTUO.pTemplate.template,
        marker = listOfNotNull(
            oneTUO.pTemplate.markerToString().takeIf { it.isNotBlank() },
            oneTUO.hasHairPin()?.toString()?.takeIf { it.isNotBlank() }
        ).joinToString(" "),
        silentDuration = blankPrefix,
        sep = oneTUO.sep0
    )
    TUODetailDialog(
        editState = editState,
        tuo = oneTUO,
        currentStanza = currentStanza,
        menuPosition = IntOffset(
            menuOffset.x.roundToInt(),
            menuOffset.y.roundToInt()
        ),
        globalIndex = globalIndex,
        isEditable = true,
        canAdd = false,
        sharedScreenModel = sharedScreenModel,
        anchorsByVoice = anchorsByVoice,
        onDismiss = onDismiss,
        onSave = { newState ->
            sharedScreenModel.openTUOEditor(newState)
            onSaveSuccess()
        },
        onIndexChanged = onIndexChanged
    )
}

fun fitLitanyLabel(
    stars: String,
    rawText: String,
    textMeasurer: TextMeasurer,
    style: TextStyle,
    maxWidthPx: Float
): String {
    fun widthOf(s: String): Int =
        textMeasurer.measure(text = s, style = style, maxLines = 1, softWrap = false).size.width

    val text = rawText.replace(Regex("[_/]"), "")
    val full = stars + text
    if (widthOf(full) <= maxWidthPx) return full
    var end = text.length
    while (end > 0) {
        val candidate = stars + text.substring(0, end).trimEnd() + "..."
        if (widthOf(candidate) <= maxWidthPx) return candidate
        end--
    }
    return stars
}

@Composable
fun makeSpaceBetweenSyllables(
    textMeasurer: TextMeasurer,
    noteWidthDp: Dp,
    fontSize: TextUnit = 16.sp
): (String, List<List<String>>, Int, Int) -> Pair<String,  Alignment> {
    val density = LocalDensity.current
    val noteWidthPx = remember(density, noteWidthDp) {
        with(density) { noteWidthDp.toPx() }
    }
    val style = remember(fontSize) {
        TextStyle(fontSize = fontSize)
    }
    val spaceWidthPx = remember(textMeasurer, style) {
        textMeasurer.measure(
            text = "\u00A0",
            style = style,
            maxLines = 1,
            softWrap = false
        ).size.width
    }

    return { currentSyl, allT, s_i, index ->
        val textAlign = Alignment.Center
        if (currentSyl.isEmpty() || noteWidthPx <= 0f || spaceWidthPx <= 0) {
            currentSyl to textAlign
        } else {
            val currentWidth = textMeasurer.measure(
                text = currentSyl,
                style = style,
                maxLines = 1,
                softWrap = false
            ).size.width
            val next_syl = allT.getOrNull(s_i + 1)?.getOrNull(index) ?: ""
            val prev_syl = if (s_i > 0) allT.getOrNull(s_i - 1)?.getOrNull(index) ?: "" else ""

            val excessPx = currentWidth - noteWidthPx
            val isExcess = excessPx > 0
            val neededSpaces = if (isExcess) (excessPx / spaceWidthPx).toInt() + 1 else 0

            var resultAlign = textAlign
            val resultText = when {
                !isExcess -> {
                    val totalSpacesPossible = (noteWidthPx / spaceWidthPx).toInt()
                    val paddingNeeded = totalSpacesPossible - (currentSyl.length + 4)
                    if (paddingNeeded > 0) {
                        resultAlign = Alignment.TopStart
                        currentSyl + "\u00A0".repeat(paddingNeeded)
                    } else {
                        currentSyl
                    }
                }
                next_syl.length < prev_syl.length -> {
                    "\u00A0".repeat(neededSpaces) + currentSyl
                }
                else -> {
                    currentSyl + "\u00A0".repeat(neededSpaces)
                }
            }
            resultText to resultAlign
        }
    }
}
private suspend fun expandInclusions(
    content: String,
    currentFilePath: String,
    fileRepository: FileRepository
): String {
    val lines = content.split("\n")
    val result = StringBuilder()
    val lastSlash = currentFilePath.lastIndexOf('/')
    val directory = if (lastSlash != -1) currentFilePath.substring(0, lastSlash + 1) else ""


    lines.forEach { line ->
        val match = inclusionRegex.find(line)

        if (match != null) {
            try {
                val body = match.groupValues[2]
                val parts = body.split(":")
                val fileName = parts[0]
                val ignorePattern = if (parts.size > 1) parts[1] else ""

                val fullPath = directory + fileName
                val includedLines = fileRepository.readFileLines(fullPath)

                val regexIgnore = if (ignorePattern.isNotEmpty()) Regex(ignorePattern) else null

                includedLines.forEach { incLine ->
                    if (regexIgnore == null || !regexIgnore.containsMatchIn(incLine)) {
                        result.append(incLine).append("\n")
                    }
                }
            } catch (e: Exception) {
                result.append("// Erreur inclusion sur ${line}: ${e.message}\n")
            }
        } else {
            result.append(line).append("\n")
        }
    }
    return result.toString().trimEnd()
}

@OptIn(InternalVoyagerApi::class)
@Composable
fun EditSourceCompose(
    sharedScreenModel: SharedScreenModel,
    solfaScreenModel: SolfaScreenModel
) {
    var isEditorVisible = sharedScreenModel.sourceModeState.value
    BackHandler(enabled = isEditorVisible) {
        sharedScreenModel.toggleSourceMode()
    }

    var sourcePath = sharedScreenModel.activeFilePath.value
    var sourceContent = sharedScreenModel.fileContent.value ?: ""
    var sourceTitle = sharedScreenModel.songTitle.value

//    println("path $sourcePath\n" +
//            "contenu $sourceContent")
    val fileNam = sourcePath.substringAfterLast('/').substringAfterLast(':')
    var originalPath by remember(fileNam) { mutableStateOf(sourcePath) }
    LaunchedEffect(sourcePath) {
        if (sourcePath.isNotEmpty() && !sourcePath.contains("/tmp/") && !sourcePath.contains("tmp") && !sourcePath.contains("_tmp")) {
            originalPath = sourcePath
        }
    }

    val fileName = originalPath.substringAfterLast('/').substringAfterLast(':')
    val scope = rememberCoroutineScope()

    var currentTempFile by remember { mutableStateOf<File?>(null) }

    var codeContent by remember { mutableStateOf(sourceContent?: "") }

    val pathValidator = remember { getPathValidator() }
    // restricted path pour les fichiers interne de l'app
    val isRestrictedPath = remember(originalPath) {
        pathValidator.isRestrictedPath(originalPath)
    }

    val isModified = remember(codeContent, sourceContent) { codeContent != sourceContent }

    var previousCodeContentBeforeBuild by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(sourceContent) {
        codeContent = sourceContent
        previousCodeContentBeforeBuild = null
    }
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }


    val saveLauncher = rememberFileSaveLauncher { chosenPath ->
        if (chosenPath != null) {
            val contentToSave = codeContent
            scope.launch(Dispatchers.IO) {
                try {
                    val data = codeContent.toByteArray(Charsets.UTF_8)
                    solfaScreenModel.fileRepository.saveLocalFile(chosenPath, data)
                    withContext(Dispatchers.Main) {
                        println("Fichier sauvegardé avec succès")
                        sharedScreenModel.setFileContent(codeContent, chosenPath)
                        solfaScreenModel.loadExternalFile(chosenPath)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        } else {
            println("Sauvegarde annulée par l'utilisateur")
        }
    }

    if(sourcePath.isNotEmpty() && sourceContent.isNotEmpty()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (isEditorVisible) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 460.dp)
                        .padding(4.dp),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column {
                        Row(
                            Modifier.fillMaxWidth().background(Color(0xFFF5F5F5)).padding(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Description, contentDescription = "new partition", modifier = Modifier.size(16.dp))
                            Text(
                                text = sourceTitle.ifEmpty { "nouveau_feufaro.txt" },
                                modifier = Modifier.padding(start = 8.dp).widthIn(max = 160.dp),
                                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            )
                            Spacer(modifier = Modifier.weight(1f))

                            EditorActionButtons(
                                isUndoVisible = isModified,
                                onUndo = {
                                    scope.launch {
                                        codeContent = sourceContent

                                        withContext(Dispatchers.Main) {
                                            solfaScreenModel.loadExternalFile(originalPath)
                                        }
                                        currentTempFile?.delete()
                                        currentTempFile = null
                                    }
                                },
                                onBuild = {
                                    scope.launch {
                                        try {
                                            val expandedContent = expandInclusions(
                                                codeContent,
                                                sourcePath,
                                                solfaScreenModel.fileRepository
                                            )

                                            if (currentTempFile == null || !currentTempFile!!.exists()) {
                                                val tempDir = System.getProperty("java.io.tmpdir")
                                                currentTempFile = File(tempDir, fileName)
                                                currentTempFile?.deleteOnExit()
                                            }

                                            withContext(Dispatchers.IO) {
                                                currentTempFile?.writeText(expandedContent)
                                            }

                                            withContext(Dispatchers.Main) {
                                                solfaScreenModel.justCompile(currentTempFile!!.absolutePath, expandedContent)

                                                println("Compilation  : ${currentTempFile?.absolutePath}")
                                                currentTempFile?.deleteOnExit()
                                            }

                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                        }
                                    }
                                },
                                onSave = {
                                    scope.launch {
                                        try {
                                            if (!isRestrictedPath) {
                                                val externalFile = File(originalPath)
                                                withContext(Dispatchers.IO) {
                                                    externalFile.writeText(codeContent)
                                                }

                                                withContext(Dispatchers.Main) {
                                                    sharedScreenModel.setFileContent(codeContent, originalPath)
                                                    solfaScreenModel.loadExternalFile(originalPath)
                                                }
                                                println("Source écrasé : $originalPath")
                                            } else {
                                                val initialDir = solfaScreenModel.fileRepository.getAppPublicFolder().absolutePath
                                                saveLauncher.launch(fileName, initialDir)
                                            }
                                            currentTempFile?.delete()
                                            currentTempFile = null
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                        }
                                    }
                                 },
                                onClose = { sharedScreenModel.toggleSourceMode() }
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth().weight(1f).background(Color.White)) {
                            BasicTextField(
                                value = codeContent,
                                onValueChange = { codeContent = it },
                                keyboardOptions = KeyboardOptions(
                                    autoCorrectEnabled = false,
                                    keyboardType = KeyboardType.Ascii
                                ),
                                modifier = Modifier.fillMaxSize().padding(start = 8.dp, top = 8.dp),
                                textStyle = TextStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp
                                ),
                                visualTransformation = SolfaVisualTransformation(),
                                cursorBrush = SolidColor(Color.Black)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditorActionButtons(isUndoVisible: Boolean, onUndo: () -> Unit, onBuild: () -> Unit, onSave: () -> Unit, onClose: () -> Unit) {
    Row(horizontalArrangement = Arrangement.SpaceBetween) {
        if(isUndoVisible) {
            IconButton(onClick = onUndo) { Icon(Icons.AutoMirrored.Filled.Undo, null, tint = Color.Gray) }
        }
        IconButton(onClick = onBuild) { Icon(Icons.Default.Build, null, tint = Color(0xFF2196F3)) }
        IconButton(onClick = onSave) { Icon(Icons.Default.Save, null, tint = Color(0xFF4CAF50)) }
        IconButton(onClick = onClose) { Icon(Icons.Default.Close, null, tint = Color.Red) }
    }
}

@Composable
fun VoiceLabelCell(
    tuoList: List<TimeUnitObject>,
    width: Dp,
    modifier: Modifier = Modifier
) {
    val aggregatedMarkers = remember(tuoList) {
        val map = mutableMapOf<Int, String>()
        tuoList.take(10).forEach { tuo ->
            tuo.voiceMarkers.forEach { (voiceNum, text) ->
                if (text.isNotBlank() && !map.containsKey(voiceNum)) {
                    map[voiceNum] = text
                }
            }
        }
        map.toSortedMap()
    }
    val maxVoiceNum = maxOf(aggregatedMarkers.keys.maxOrNull() ?: 4, 4)
    val voiceNumbers = (1..maxVoiceNum).toList()

    Column(
        modifier = modifier
            .width(width)
            .padding(end = 0.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        voiceNumbers.forEach { voiceNum ->
            val labelText = aggregatedMarkers[voiceNum]?.trim().orEmpty()
            Text(
                text = labelText,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSecondary
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

fun autoFixNote(rawNote: String, template: String): String {
//    println("\n==================================================")
//    println(" ENTRÉE autoFixNote")
//    println("  • Template : \"$template\"")
//    println("  • RawNote  : \"$rawNote\"")
//    println("==================================================")
    if (rawNote == "_") return rawNote

    val actualNotes = if (rawNote.isEmpty()) emptyList() else noteRegex.findAll(rawNote).map { it.value }.toList()
//    println("  • Notes détectées dans RawNote : $actualNotes (Taille: ${actualNotes.size})")
    /*if (rawNote.contains("•") || rawNote.contains("―") || rawNote.contains(",")) {
        val templateNotesCount = template.count { c ->
            c in 'A'..'Y' || c in 'a'..'y'
        }
        if (actualNotes.size >= templateNotesCount) return rawNote
    }*/
    val requiredNotesCount = template.count { it in 'A'..'Y' || it in 'a'..'y' }

    val shouldIncludeParentheses = actualNotes.size >= requiredNotesCount
//    println("  • Notes requises par le template : $requiredNotesCount")
//    println("  • Inclusion des parenthèses autorisée ? : $shouldIncludeParentheses")
//    println("--------------------------------------------------")
    val result = StringBuilder()
    var noteIdx = 0

    for (i in template.indices) {
        val char = template[i]
//        print("[Étape $i] Caractère template = '$char' | Index note actuel = $noteIdx -> ")
        when {
            (char in 'A'..'Y' || char in 'a'..'y') -> {
                if (noteIdx < actualNotes.size) {
                    val noteToAdd = actualNotes[noteIdx]
                    if (noteIdx > 0 && result.isNotEmpty()) {
                        val lastChar = result.last()
//                        println()
//                        println("    [INFO ESPACE] lastC '$lastChar' avant d'ajouter la note \"$noteToAdd\"")
                        /* if (lastChar != '•' && lastChar != ',' && lastChar != '(' && lastChar != ')') {
                            result.append(" ")
                        } */
//                        println("    [INFO ESPACE] Maintenant res est \"${result.toString()}\"")
//                        print("    -> Continuité Étape $i : ")
                    }

                    result.append(noteToAdd)
//                    println("Action : Ajout de la note utilisateur \"$noteToAdd\"")
                    noteIdx++
                } else {
                    /*if (rawNote.isEmpty()) {*/
                    result.append("z")
                    /*} else {
                        result.append("―")
                    }*/
//                    println("Action : Plus de notes utilisateur ! Ajout du silence par défaut \"z\"")
                }
            }
            char == '-' -> {
                if (noteIdx < actualNotes.size && actualNotes[noteIdx] == "―") {
                    result.append("―")
//                    println("Action : Consommation et ajout du tiret utilisateur \"―\"")
                    noteIdx++
                } else {
                    val prev = if (i > 0) template[i - 1] else null
                    val next = if (i < template.lastIndex) template[i + 1] else null
                    if (prev == '.' && next == ',') {
                        result.append(" ")
//                        println("Action : Structure .-, détectée -> Ajout d'un espace \" \"")
                    } else {
                        result.append("―")
//                        println("Action : Ajout du tiret automatique \"―\"")
                    }
                }
            }
            char == 'z' -> {
                result.append(" ")
//                println("Action : Caractère 'z' du template -> Ajout d'un espace \" \"")
            }
            char == '.' -> {
                val currentText = result.toString()
                if (!currentText.endsWith("•")) {
                    result.append("•")
//                    println("Action : Ajout du point musical \"•\"")
                } else {
//                    println("Action : Ignoré (se termine déjà par un point)")
                }
            }
            char == ',' -> {
                val currentText = result.toString()
                if (!currentText.endsWith(",")) {
                    result.append(",")
//                    println("Action : Ajout de la virgule \",\"")
                } else {
//                    println("Action : Ignoré (se termine déjà par une virgule)")
                }
            }
            char == '(' -> {
                if (shouldIncludeParentheses) {
                    result.append("(")
//                    println("Action : Ajout parenthèse ouvrante \"(\"")
                } else {
//                    println("Action : Ignoré (pas assez de notes)")
                }
            }
            char == ')' -> {
                if (shouldIncludeParentheses) {
                    result.append(")")
//                    println("Action : Ajout parenthèse fermante \")\"")
                } else {
//                    println("Action : Ignoré (pas assez de notes)")
                }
            }
            else -> {
//                println("Action : Aucun comportement défini pour '$char'")
            }
        }
//        println("    ↳ État actuel du buffer : \"${result.toString()}\"")
    }
    var finalResult = result.toString()
//    println("  • Avant formatage final : \"$finalResult\"")

    finalResult = finalResult
        .replace("( ", "(")
        .replace(" )", ")")
        .replace("•,", "• ,")

//    println("on a RES ${finalResult}")
    return finalResult
}
private fun transformMusicalInput(input: String): String {
    return input.lowercase()
        .replace(";", "• ,")
        .replace(".", "•")
        .replace("-", "―")
        .replace("(?<=[a-z])[']".toRegex(), "¹")
        .replace("(?<=[a-z])[,]".toRegex(), "₁")
        .replace("¹¹", "²")
        .replace("¹'", "²")
        .replace("²¹", "³")
        .replace("²'", "³")
        .replace("₁,", "₂")
        .replace("₁₁", "₂")
        .replace("₂,", "₃")
        .replace("₂₁", "₃")
        .replace("'", "¹")
}

fun extractAnchorFromNoteLine(noteLine: String): String? {
    val match = Regex("#[drmfsltDRFSTz][',]*").find(noteLine)
    return match?.value
}