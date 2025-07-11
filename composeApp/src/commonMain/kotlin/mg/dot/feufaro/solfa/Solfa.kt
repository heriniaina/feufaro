package mg.dot.feufaro.solfa

import SharedScreenModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mg.dot.feufaro.FileRepository
import mg.dot.feufaro.CommonTools

class Solfa(val sharedScreenModel: SharedScreenModel, private val fileRepository: FileRepository) {
    private val T: MutableList<PTemplate> = mutableListOf()
    private val N: MutableList<POneVoiceNote> = mutableListOf()
    private val L: MutableList<POneStanzaLyrics> = mutableListOf()
    private val unparsedNote = mutableListOf<String>()
    private var refrainBeginsAt = -1
    companion object {
        val REGEX_SHIFT_PAREN_UPWARD    = Regex("([^a-yA-Y\\(\\[]+)([\\)\\]])")
        val REGEX_SHIFT_PAREN_DOWNWARD  = Regex("([\\(\\[])([^a-yA-y\\)\\]]+)")
        val REGEX_COLLAPSE_PARENS_OPEN  = Regex("([\\(\\[])[\\(\\[]+")
        val REGEX_COLLAPSE_PARENS_CLOSE = Regex("([\\)\\]])[\\)\\]]+")
        val REGEX_SINGLETON_PAREN       = Regex("[\\(\\[](.[¹²³₁₂₃]?)?[\\)\\]]") // @todo
        val REGEX_SHIFT_COMMA_UPWARD    = Regex("([^a-zA-Z]+)([',])")
        val REGEX_TEMPLATE_COMMENT      = Regex("(\\$[A-Z]|\\$\\{[^\\}]*\\})")
        val REGEX_REPETITION            = Regex("([zdrmfslt-](?>[',]*))([1-9][0-9]*)", RegexOption.IGNORE_CASE)
        val REGEX_PARSE_META            = Regex("\\|(?=[a-z]:)")
        val REGEX_LYRICS_COMMENT        = Regex("\\$\\{([^\\}]:[^\\}]*)\\}")
        val REGEX_LYRICS_REPETITION     = Regex("_(\\d)")
        val REGEX_VOWELS_STAGE1         = Regex("[aeiouyàéỳ,;\\.\\-:!\\)](?![ aeiouyàéỳ,;\\.\\-:!\\)])", RegexOption.IGNORE_CASE)
        val REGEX_VOWELS_STAGE2         = Regex("([aeiouyàéỳ,;\\.\\-:!])__", RegexOption.IGNORE_CASE)
        val REGEX_VOWELS_STAGE3         = Regex("_([\\?\\!:,;\\.»\\)]+)")
        val REGEX_MALAGASY_MN           = Regex("([aeio])_([nm])([tdjkbp])")
        val REGEX_MALAGASY_MN_DASHED    = Regex("([aeio][nm])\\-([tdjkbp])")
        val REGEX_MALAGASY_MN_STAGE2    = Regex("_([mn])-")
    }
    var nextTIndex: Int = -1
    var nextNIndex: Int = -1
    var nextLIndex: Int = -1
    var inGroup: Boolean = false
    var templateString: String = ""

    private val meta: MutableMap<String, String> = mutableMapOf()
    private val lyricsComment: MutableList<String> = mutableListOf()
    suspend fun nextTimeUnitObject() {
        val lastTUO = sharedScreenModel.lastTUO()
        nextTIndex++
        if (nextTIndex == 5) {
            sharedScreenModel.doneTUOList()
        }
        if (T.getOrNull(nextTIndex) == null) {
            sharedScreenModel.doneTUOList()
            return
        }
        val pTemplate = T[nextTIndex]
        val unitObject = TimeUnitObject(pTemplate, lastTUO)
        val templateCharArray = pTemplate.template.toCharArray()
        var nextMarker: Char = '0'
        templateCharArray.forEach {  // D.-R
            when (it) {
                'D', 'R', 'M', 'F', 'S', 'L', 'T',
                    'd', 'r', 'm', 'f', 's', 'l', 't', 'w' -> {
                    nextNIndex++
                    if (!inGroup) {
                        nextLIndex ++
                        if (L.size > nextLIndex) {
                            unitObject.addLyrics(L[nextLIndex])
                        }
                    }
                    N.forEachIndexed { voiceNumber, pOneVoiceNote ->  run {
                        unitObject.addNote(voiceNumber, pOneVoiceNote.oneVoiceNote, nextNIndex, nextMarker)
                        }
                    }
                    nextMarker = '0'
                }
                '.', ',', ->
                    unitObject.addMarker(it)
                '-', 'Z', 'z' ->
                    N.indices.forEach { voiceNumber ->
                        unitObject.addBlank(voiceNumber, it)
                    }
                '(', '[' -> {
                    nextLIndex++
                    if (L.size > nextLIndex) {
                        unitObject.addLyrics(L[nextLIndex])
                    }
                    inGroup = true
                }
                ')', ']' -> {
                    inGroup = false
                }
            }
        }
        withContext(Dispatchers.Main) {
            sharedScreenModel.addTUO(unitObject)
        }
        nextTimeUnitObject()
    }
    fun loadSolfa() {
        val sourceFileName: String = sharedScreenModel.currentPlayed()
        sharedScreenModel.reset()
        parse(sourceFileName)
    }
    fun loadNextInPlaylist() {
        val playlist = sharedScreenModel.playlist.value
        if (playlist.isNotEmpty()) {
            sharedScreenModel.playNext()
            loadSolfa()
        }
    }
    fun parse(sourceFile: String) {
        val parseScope = CoroutineScope(Dispatchers.Default)
        parseScope.launch {
            val lines = try {
                fileRepository.readFileLines(sourceFile)
            } catch (e: Exception) {
                println("Opening $sourceFile raised exception {${e.message}")
                emptyList()
            }
            T.clear()
            N.clear()
            L.clear()
            unparsedNote.clear()
            templateString = ""
            nextTIndex = -1
            nextNIndex = -1
            nextLIndex = -1
            lyricsComment.clear()
            if (sharedScreenModel.stanza.value == 0) {
                sharedScreenModel.setStanza(1)
            }
            sharedScreenModel.setNbStanzas(0)
            TimeUnitObject.hasMarker(false)
            lines.forEach { line ->
                run {
                    parseOneLine(line)
                }
            }
            unparsedNote.forEach {
                preloadN(it)
            }
            try {
                nextTimeUnitObject()
            } catch (e: Exception) {
                println("Erreur parseScope Solfa:150 : ${e.message} iter: ${TimeUnitObject.nbBlock}")
            }
        }
    }
    private fun rearrangeNote(noteString: String, infiniteIter: Int = 0): String {
        var result: String = noteString
        result = result    .replace(REGEX_SHIFT_PAREN_UPWARD, "$2$1")
        result = result    .replace(REGEX_SHIFT_PAREN_DOWNWARD, "$2$1")
        result = result    .replace(REGEX_COLLAPSE_PARENS_OPEN, "$1")
        result = result    .replace(REGEX_COLLAPSE_PARENS_CLOSE, "$1")
        result = result    .replace(REGEX_SINGLETON_PAREN, "$1")
        result = result    .replace(REGEX_SHIFT_COMMA_UPWARD, "$2$1")
        if (result != noteString && infiniteIter < 75) {
            result = rearrangeNote(result, infiniteIter+1)
        }
        if (infiniteIter >= 70) {
            println("$infiniteIter\n$noteString\n$result")
        }
        return result
    }
    private fun preloadN(noteLine: String) {
        val voiceNumber = noteLine.substring(0, 1).toInt()
        val templateStripped = REGEX_TEMPLATE_COMMENT.replace(templateString, "")
        val templateCharArray = templateStripped.toCharArray()
        val lineRepeated = REGEX_REPETITION.replace(noteLine.substring(1)) { matchResult ->
            val (charIterated, iteration) = matchResult.destructured
            val nTimes = iteration.toInt()
            charIterated.repeat(nTimes)
        }.replace(" ", "")
        var noteChar2 = ""
        var anchor = "d"
        var inAnchor = false
        var anchorNote = ' '
        lineRepeated.toCharArray().forEach {
            if (inAnchor) {
                if (anchor.isEmpty()) {
                    anchorNote = it
                }
                if (anchor.isNotEmpty() && it !in listOf(',', '\'')) {
                    inAnchor = false
                } else {
                    anchor += it
                    return@forEach
                }
            }
            if (it == '#') {
                inAnchor = true
                anchor = ""
                return@forEach
            }
            noteChar2 += it
            val anchorSuffix = anchor.replace(Regex("^[drmfslt]"), "")
            if (it in listOf('d', 'r', 'm', 'f', 's', 'l', 't', 'D', 'R', 'M', 'F', 'S', 'L', 'T')) {
                noteChar2 += anchorSuffix
                if (
                       (anchorNote == 'r' && it  in listOf('d', 'D'))
                    || (anchorNote == 'm' && it  in listOf('d', 'D', 'r', 'R'))
                    || (anchorNote == 'f' && it  in listOf('d', 'D', 'r', 'R', 'm', 'M'))
                    || (anchorNote == 's' && it !in listOf('s', 'S', 'l', 'L', 't', 'T'))
                    || (anchorNote == 'l' && it !in listOf(          'l', 'L', 't', 'T'))
                    || (anchorNote == 't' && it !in listOf(                    't', 'T'))
                ) {
                    noteChar2 += '\''
                }
            }
        }
        noteChar2 = noteChar2.replace(",'", "")
            .replace("',", "")
            .replace(",'", "")
            .replace("',", "")

        val noteCharIterator = noteChar2.toCharArray().iterator()
        var result = ""
        var firstInLoop = true
        var replacement : Char = 'x'
        templateCharArray.forEach {
            when (it) {
                'D', 'R', 'M', 'F', 'S', 'L', 'T',
                    'd', 'r', 'm', 'f', 's', 'l', 't', 'w' -> {
                        if (firstInLoop) {
                            replacement = if (noteCharIterator.hasNext()) noteCharIterator.next() else 'd'
                            firstInLoop = false
                        }
                        for (repetition in 0 until 6) {
                            result += replacement
                            replacement = if (noteCharIterator.hasNext()) noteCharIterator.next() else 'd'
                            if (replacement in setOf('d', 'r', 'm', 'f', 's', 'l', 't' , 'z',
                                    'D', 'R', 'M', 'F', 'S', 'L', 'T', '-', 'Z')) {
                                break
                            }
                        }
                }
                '/', '-', 'z', 'Z' -> {}
                ',' -> result += ";"
                else -> result += it
            }
        }
        result = rearrangeNote(result)
        loadN(voiceNumber, result)
    }
    private fun parseOneLine(line: String) {
        val index: Int
        val value: String
        val lineLength = line.trim().length
        if (lineLength <= 3) {
            return
        }
        val key : String = line.trim().substring(0, 1)
        if (lineLength > 4 && line.trim().substring(3, 4) == ":") {
            index = line.substring(1, 3).toIntOrNull() ?: 0
            value = line.trim().substring(4)
        } else {
            index = line.substring(1, 2).toIntOrNull() ?: 0
            value = line.trim().substring(3)
        }

        if (key != "") {
            if ((key == "T") && (index == 0)) {
                loadT(value)
            } else if (key == "N") {
                // Les lignes de type N seront parsées à la fin. preloadN() se chargera d'abord de réarranger la ligne
                // pour bien gérer les parenthèses.
                unparsedNote.add(index.toString()+value)
            } else if (key == "M") {
                val metaChunks: List<String> = value.split(REGEX_PARSE_META)
                metaChunks.forEach { parseMeta(it) }
                parseMeta(value)
                sharedScreenModel.setMeasure(meta["m"] ?: "")
                sharedScreenModel.setSongTitle(meta["t"] ?: "")
                sharedScreenModel.setSongAuthor(meta["a"] ?: "")
                sharedScreenModel.setSongComposer(meta["h"] ?: "")
                sharedScreenModel.setSongRhythm(meta["r"] ?: "")
            } else if (key == "L") {
                loadL(index, value)
            } else if (key == "Y") {
                loadY(index, value)
            } else if (key == "E") {
                loadE(index, value)
            } else if (key == "U") {
                loadU(value)
            } else {
                //setData(key, index, value)
            }
        }

    }
    private fun loadN(voiceNumber: Int, line: String) {
        val newN = POneVoiceNote()
        val lineRepeated = REGEX_REPETITION.replace(line) { matchResult ->
            val (charIterated, iteration) = matchResult.destructured
            val nTimes = iteration.toInt()
            charIterated.repeat(nTimes)
        }
        val lineChar = lineRepeated.toCharArray()
        lineChar.forEach {
            when (it) {
                '\'', ',' -> newN.appendLastNote(it)
                '(',  '[' -> newN.addNextMarker(it)
                ')', ']' -> newN.appendLastMarker(it)
                'd', 'r', 'm', 'f', 's', 'l', 't',
                'D', 'R', 'F', 'S', 'T',
                '-', 'Z', 'z'
                -> {
                    var noteString = it.toString().lowercase()
                    if (it == 'D' || it == 'R' || it == 'F' || it == 'S') {
                        noteString += "i"
                    }
                    if (it == 'T') {
                        noteString += "a"
                    }
                    newN.addItem(noteString)
                }
            }
        }
        if (voiceNumber == 1) {
            N.add(0, POneVoiceNote())
        }
        N.add(voiceNumber, newN)
    }
    private fun loadT(line: String) {
        templateString = line
        var nextTemplate = ""
        val nextMarker: MutableList<String> = mutableListOf()
        var tMarker = ""
        val lineChar = line.toCharArray()
        lineChar.forEach {
            if (tMarker != "") {
                tMarker += it
                if ((it == '}')
                    || (tMarker.length == 2 && it != '{')) {
                    TimeUnitObject.hasMarker(true)
                    nextMarker.add(tMarker)
                    tMarker = ""
                }
                return@forEach
            }
            if (it == '$') {
                tMarker = "$"
                return@forEach
            }
            if (it == ':' || it == '|' || it == '/' || it == '!') {
                val newTemplateItem =
                    PTemplate(nextTemplate, it.toString(), nextMarker.toMutableList())
                T.add(newTemplateItem)
                nextMarker.clear()
                nextTemplate = ""
            } else {
                nextTemplate += it
            }
        }
        val newTemplateItem = PTemplate(nextTemplate, "}", nextMarker)
        T.add(newTemplateItem)
    }

    fun loadU(line: String) {
        val measureLong = meta.getOrElse("m") { "4/4" }
        val measure = measureLong.split("/")[0].toIntOrNull() ?: 4
        val uObject = ParseULine(line, measure)
        val parsedULine = uObject.parsed()
        loadT(parsedULine)
    }
    fun parseMeta(line: String) {
        /* $_a_keyAbbrev = array(
  'a' => 'author',
  'c' => 'tonality',
  'h' => 'composer',
  'i' => 'interline',
  'l' => 'lyrics font size',
  'm' => 'measure',
  'n' => 'note font size',
  'r' => 'rhythm',
  't' => 'title',
);*/
        if (line.trim() == "") {
            return
        }
        val subKey: String = line.substring(0, 1).trim()
        if (subKey == "|") {
            return
        }
        if (subKey != "" && "M" != subKey) {
                meta[subKey] = line.substring(2)
        }
        if ("c" == subKey) {
            val tonality = line.uppercaseFirstMeta()
            meta["C"] = tonality
            sharedScreenModel.setSongKey(tonality)
            val keyOrigin = CommonTools.tonalityToNumber(tonality)
            val transposeTo = getOpt("transposeto")
            val transposeAsIf = getOpt("transposeasif")
            val keyDest = if (transposeTo != "") {
                CommonTools.tonalityToNumber(transposeTo)
            } else {
                keyOrigin
            }
            val keyAsIf = if (transposeAsIf != "") {
                if (transposeAsIf.toIntOrNull() != null) {
                    keyOrigin + transposeAsIf.toInt()
                } else {
                    CommonTools.tonalityToNumber(transposeAsIf)
                }
            } else {
                keyOrigin
            }
            if (!meta.containsKey("transposeValue")) {
                meta["transposeValue"] = (keyDest - keyAsIf).toString()
            }
            if (keyAsIf != keyOrigin) {
                meta["C"] = CommonTools.numberToTonality(keyAsIf)
            }
            if (keyDest != keyOrigin) {
                meta["C"] += " (" + CommonTools.numberToTonality(keyDest) + ")"
            }
        }
    }

    private fun String.uppercaseFirstMeta(): String {
        if (this.length < 2) {
            return ""
        }
        return get(2).uppercaseChar() + substring(3)
    }

    private fun String.addHyphens(): String {
        return this
            .replace("_/", "/")
            //.also { println ("1 $it")}
            .replace(Regex("(?<![\\?:,\\.;])_"), "-_")
            //.also { println ("2 $it")}
            .replace(Regex("_-(?=_)"), "_")
            //.also { println ("3 $it")}
            .replace(" -_", "_")
            //.also { println ("4 $it")}
            .replace(" _", "_")
            //.also { println ("5 $it")}
            .replace("--_", "-_")
            //.also { println ("6 $it")}
            .replace(Regex("_$"), "")
    }
    private fun loadL(stanzaNumber: Int, lyrics: String) {
        try {
            getLyricsComments(lyrics)
            var loadedLyrics = lyrics.replace(REGEX_LYRICS_COMMENT, "")
                .replace(REGEX_LYRICS_REPETITION) { matchResult ->
                    val repeating = matchResult.destructured.match.groupValues[1]
                    "_".repeat(repeating.toString().toInt())
                }
                //.replace("/", "_")
                .addHyphens()
            val arrayLyrics = loadedLyrics.split(Regex("[/_]"))
            arrayLyrics.forEachIndexed { i, lyricsItem ->
                addLyricsItem(stanzaNumber, i, lyricsItem)
            }
            if (refrainBeginsAt > 0 && stanzaNumber > 1) {
                copyRefrainToStanza(stanzaNumber)
            }

            if (lyricsComment.isNotEmpty()) {
                val lyricsIterator = lyricsComment.iterator()
                while (lyricsIterator.hasNext()) {
                    val item = lyricsIterator.next()
                    // ${D:xxx} lyrics of DC and DSs
                    if (item.substring(0, 4) == $$"${D:") {
                        item.replace(REGEX_LYRICS_COMMENT, "$1").addHyphens().split(Regex("[_/]")).drop(1).forEachIndexed { i, xval ->
                            appendLyricsItem(stanzaNumber, i, xval)
                        }
                        lyricsIterator.remove()
                    }
                }
            }
        } catch (e: Exception) {
            sharedScreenModel.appendData("\nErr: $e")
        }
        if (stanzaNumber > sharedScreenModel.nbStanzas.value) {
            sharedScreenModel.setNbStanzas(stanzaNumber)
        }
    }
    // loadY is a smart lyrics parser for Malagasy language
    private fun loadY(intKey: Int, lyrics: String) {
        val loadedLyrics = lyrics
            .replace(REGEX_MALAGASY_MN_DASHED, "$1-\\\\$2")
            .replace(REGEX_VOWELS_STAGE1, "$0_")
            .replace(REGEX_VOWELS_STAGE2,   "$1_")
            .replace(REGEX_VOWELS_STAGE3, "$1_")
            .replace(" ", " _")
            .replace("_\\ _", " ")
            .replace("_\\", "")
            .replace("_/", "/")
            .replace("_0", "")
            .replace(REGEX_MALAGASY_MN, "$1$2_$3")
            .replace(REGEX_MALAGASY_MN_STAGE2, "$1-_")
            .replace("_n'", "n'_")
        getLyricsComments(loadedLyrics)
        loadL(intKey, loadedLyrics.replace(REGEX_LYRICS_COMMENT, ""))
    }
    // loadE is a smart Lyrics parser for English language
    private fun loadE(intKey: Int, lyrics: String) {
        val loadedLyrics = lyrics
            .replace(" ", " _")
            .replace("\\ _", " ")
            .replace("_\\", "")
            .replace("_/", "/")
            .replace("_0", "")
        getLyricsComments(loadedLyrics)
        loadL(intKey, loadedLyrics.replace(REGEX_LYRICS_COMMENT, ""))
    }
    private fun getLyricsComments(lyrics: String) {
        val matchResult = REGEX_LYRICS_COMMENT.findAll(lyrics)
            .map { it.value }.toList()
        if (matchResult.isNotEmpty()) {
            lyricsComment.addAll(matchResult)
        }
    }
    private fun defineRefrainFrom(tuoNumber: Int) {
        refrainBeginsAt = tuoNumber
    }
    private fun copyRefrainToStanza(stanzaNumber: Int) {
        for (i in refrainBeginsAt..L.size-1) {
            L[i].setLyrics(stanzaNumber, L[i].getLyrics(1))
        }
    }
    private fun addLyricsItem(stanzaNumber: Int, i: Int, lyricsItem: String) {
        while (L.size <= i) {
            L.add(POneStanzaLyrics())
        }
        val strippedLyrics =
        if (lyricsItem.contains($$"${R=}")) {
            if (stanzaNumber == 1) {
                defineRefrainFrom(i)
            }
            lyricsItem.replace($$"${R=}", "")
        } else {
            lyricsItem
        }
        L[i].setLyrics(stanzaNumber, strippedLyrics)
    }
    private fun appendLyricsItem(stanzaNumber: Int, i: Int, lyricsItem: String) {
        if (L.size > i) {
            L[i].appendDSLyrics(stanzaNumber, lyricsItem)
        }
    }
}
fun getOpt(x: String) : String {
    return ""
}