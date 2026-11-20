package mg.dot.feufaro.data

import feufaro.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import mg.dot.feufaro.FileRepository
import java.io.File

fun String.normalizeForSearch(): String {
    return this.lowercase().filter { it.isLetterOrDigit() }
}

private val TITLE_COMPONENTS_REGEX = Regex("""^([a-zA-Z]+)[-_\s]*(\d+)(?:[-_\s]*(\d+))?""")
private val DIGIT_BLOCKS_REGEX = Regex("\\d+")

data class DrawerItem(
    val id: Int,
    val title: String,
    val contentTitle: String,
    val firstNotes: String = "",
    val path: String,
    val totalStanzas: Int = 1
) {
    private data class TitleComponents(
        val prefix: String,
        val number: String,
        val version: String?
    )

    private fun parseComponents(str: String): TitleComponents? {
        // préfixe (lettres), numéro (chiffres), version optionnelle
        val match = TITLE_COMPONENTS_REGEX.find(str.trim()) ?: return null
        val prefix = match.groupValues[1].lowercase()
        val number = match.groupValues[2]
        val version = match.groupValues[3].ifEmpty { null }
        return TitleComponents(prefix, number, version)
    }

    private val cleanTitle: String by lazy { title.normalizeForSearch() }
    private val cleanContent: String by lazy { contentTitle.normalizeForSearch() }
    private val titleComponents: TitleComponents? by lazy { parseComponents(title) }
    private val titleDigitBlocks: List<String> by lazy {
        DIGIT_BLOCKS_REGEX.findAll(title).map { it.value }.toList()
    }

    fun matchesQuery(query: String): Boolean {
        if (query.isBlank()) return true
        val cleanQuery = query.normalizeForSearch()


        if ((cleanTitle + cleanContent).contains(cleanQuery) || (cleanContent + cleanTitle).contains(cleanQuery)) {
            return true
        }

        val queryComponents = parseComponents(query)
        val cleanTitle = title.normalizeForSearch()
        val cleanContent = contentTitle.normalizeForSearch()
        val titleComponents = parseComponents(title)
        if (queryComponents != null && titleComponents != null) {
            if (queryComponents.prefix == titleComponents.prefix) {
                if (queryComponents.number == titleComponents.number || titleComponents.number.startsWith(queryComponents.number)) {
                    return true
                }
            }
        }

        val queryLetters = query.filter { it.isLetter() }.lowercase()
        val queryDigits = query.filter { it.isDigit() }

        if (queryLetters.isNotEmpty() && queryDigits.isNotEmpty()) {
            val lettersMatch = cleanContent.contains(queryLetters) || cleanTitle.contains(queryLetters)
            val digitsMatch = title.contains(queryDigits) || cleanTitle.contains(queryDigits) || cleanContent.contains(queryDigits)
            return lettersMatch && digitsMatch
        }

        return false
    }

    fun getSearchScore(query: String): Int {
        if (query.isBlank()) return 0

        val cleanQuery = query.normalizeForSearch()
        val queryComponents = parseComponents(query)

        val cleanTitle = title.normalizeForSearch()
        val cleanContent = contentTitle.normalizeForSearch()
        val titleComponents = parseComponents(title)
        val titleDigitBlocks = Regex("\\d+").findAll(title).map { it.value }.toList()

        if (queryComponents != null && titleComponents != null) {
            val samePrefix = queryComponents.prefix == titleComponents.prefix
            val sameNumber = queryComponents.number == titleComponents.number
            val sameVersion = queryComponents.version == titleComponents.version

            if (samePrefix && sameNumber && sameVersion) {
                return 3000
            }

            if (samePrefix && sameNumber) {
                return 2500
            }

            if (samePrefix && !sameNumber) {
                if (cleanTitle == cleanQuery) {
                    return 1200
                }
            }
        }

        if (title.equals(query, ignoreCase = true)) return 2000

        if (cleanTitle == cleanQuery) return 1000

        val queryDigits = query.filter { it.isDigit() }
        val queryLetters = query.filter { it.isLetter() }.lowercase()

        if (cleanTitle.startsWith(cleanQuery)) {
            if (queryDigits.isNotEmpty() && titleDigitBlocks.contains(queryDigits)) {
                return 950
            }
            return 800
        }

        if (queryLetters.isEmpty() && queryDigits.isNotEmpty()) {
            if (titleDigitBlocks.contains(queryDigits)) return 1100
            if (cleanTitle.contains(queryDigits)) return 400
            if (cleanContent.contains(queryDigits)) return 200
        }

        if (queryLetters.isNotEmpty() && queryDigits.isNotEmpty()) {
            val lettersInContent = cleanContent.contains(queryLetters)
            val lettersInTitle = cleanTitle.contains(queryLetters)
            val digitsInTitleBlock = titleDigitBlocks.contains(queryDigits)
            val digitsInTitle = cleanTitle.contains(queryDigits)

            if ((lettersInContent || lettersInTitle) && digitsInTitleBlock) {
                return 850
            }
            if ((lettersInContent || lettersInTitle) && digitsInTitle) {
                return 500
            }
        }

        if (cleanTitle.contains(cleanQuery)) return 600
        if (cleanContent.contains(cleanQuery)) return 100

        return 0
    }
}

@Serializable
data class FeuIndex(
    val internalFeu: List<FeuItem>
)

@Serializable
data class FeuItem(
    val id: Int,
    val fileName: String,
    val title: String,
    val path: String
)

@OptIn(ExperimentalResourceApi::class)
suspend fun getCombinedList(fileRepository: FileRepository): List<DrawerItem> {
    val finalList = mutableListOf<DrawerItem>()

    try {
        val bytes = Res.readBytes("files/feuList.json")
        val index = Json.decodeFromString<FeuIndex>(bytes.decodeToString())

        val internalFileNames = index.internalFeu.map { it.fileName }
        val internalBaseKeysWithAlt = getBaseKeysWithAlt(internalFileNames)
        val internalPathMap = index.internalFeu.associate { it.fileName.removeSuffix(".txt") to it.path }
        val resolveInternalContent: suspend (String) -> String? = { targetFileName ->
            val key = targetFileName.removeSuffix(".txt")
            val targetPath = internalPathMap[key]
            if (targetPath != null) {
                try { fileRepository.readFileContent(targetPath) } catch (e: Exception) { null }
            } else null
        }

        for (item in index.internalFeu) {
            val content = try { fileRepository.readFileContent(item.path) } catch (e: Exception) { "" }
            val notes = extractFirstNotes(
                fileName = item.fileName,
                content = content,
                baseKeysWithAlt = internalBaseKeysWithAlt,
                resolveContent = resolveInternalContent
            )

            val totalStanzas = extractTotalStanzas(content)
            finalList.add(
                DrawerItem(
                    id = item.id,
                    title = item.fileName.removeSuffix(".txt"),
                    contentTitle = item.title,
                    firstNotes = notes,
                    path = item.path,
                    totalStanzas = totalStanzas
                )
            )
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }

    try {
        val folderPath = fileRepository.getAppPublicFolder()
        val directory = File(folderPath.absolutePath)

        if (directory.exists() && directory.isDirectory) {
            val localFiles = directory.listFiles { f -> f.extension == "txt" } ?: arrayOf()

            val localFileNames = localFiles.map { it.name }
            val localBaseKeysWithAlt = getBaseKeysWithAlt(localFileNames)

            localFiles.forEachIndexed { i, file ->
                finalList.add(
                    DrawerItem(
                        id = 50000 + i,
                        title = file.nameWithoutExtension,
                        contentTitle = extractTitle(file),
                        firstNotes = extractFirstNotes(file, localBaseKeysWithAlt),
                        path = file.absolutePath,
                        totalStanzas = extractTotalStanzas(file)
                    )
                )
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }

    return finalList
}

private val stanzaRegex = Regex("""^[EY](\d+):""")

private fun extractTotalStanzas(content: String): Int {
    if (content.isBlank()) return 1
    val numbers = content.lines().mapNotNull { line ->
        stanzaRegex.find(line.trim())?.groupValues?.get(1)?.toIntOrNull()
    }
    return numbers.maxOrNull() ?: 1
}

private fun extractTotalStanzas(file: File): Int {
    return try {
        val numbers = file.useLines { lines ->
            lines.mapNotNull { line ->
                stanzaRegex.find(line.trim())?.groupValues?.get(1)?.toIntOrNull()
            }.toList()
        }
        numbers.maxOrNull() ?: 1
    } catch (e: Exception) {
        1
    }
}
private fun extractTitle(content: String): String? {
    val regex = Regex("""\|t:([^|]+)""")
    return regex.find(content)?.groupValues?.get(1)?.trim()
}
private fun extractTitle(file: File): String {
    return try {
        file.useLines { lines ->
            val titleLine = lines.find { it.contains("|t:") }

            if (titleLine != null) {
                titleLine.substringAfter("|t:")
                    .substringBefore("|")
                    .trim()
            } else {
                file.nameWithoutExtension
            }
        }
    } catch (e: Exception) {
        file.nameWithoutExtension
    }
}

private val noteFileNameRegex = Regex("""^([a-zA-Z0-9]+)-(\d+)(?:-(\d+))?$""")

private fun getBaseKeysWithAlt(fileNames: Iterable<String>): Set<String> {
    return fileNames.mapNotNull { name ->
        val match = noteFileNameRegex.matchEntire(name.removeSuffix(".txt")) ?: return@mapNotNull null
        val prefix = match.groupValues[1]
        val num = match.groupValues[2]
        val alt = match.groupValues[3]

        if (alt.isNotEmpty()) "$prefix-$num" else null
    }.toSet()
}

private fun shouldExtractNotes(fileName: String, baseKeysWithAlt: Set<String>): Boolean {
    val nameWithoutExt = fileName.removeSuffix(".txt")
    val match = noteFileNameRegex.matchEntire(nameWithoutExt) ?: return false
    val prefix = match.groupValues[1]
    val num = match.groupValues[2]
    val alt = match.groupValues[3]

    val baseKey = "$prefix-$num"
    return alt.isNotEmpty() || baseKey in baseKeysWithAlt
}

private fun extractFirstNotes(file: File, baseKeysWithAlt: Set<String>): String {
    if (!shouldExtractNotes(file.name, baseKeysWithAlt)) return ""

    return try {
        file.useLines { lines ->
            val n1Line = lines.find { it.trim().startsWith("N1:") }
            if (n1Line != null) parseN1Notes(n1Line) else ""
        }
    } catch (e: Exception) {
        ""
    }
}

private suspend fun extractFirstNotes(
    fileName: String,
    content: String,
    baseKeysWithAlt: Set<String>,
    resolveContent: (suspend (String) -> String?)? = null
): String {
    if (!shouldExtractNotes(fileName, baseKeysWithAlt)) return ""
    val visited = mutableSetOf(fileName.removeSuffix(".txt"))
    return extractNotesFromContent(content, resolveContent, visited)
}

private val inclusionRegex = Regex("""^I(\d+):([^:]+)(?::\^\(([^)]+)\))?""")

private data class InclusionInfo(
    val order: Int,
    val targetFileName: String,
    val exclusions: List<String>
)

private suspend fun extractNotesFromContent(
    content: String,
    resolveContent: (suspend (String) -> String?)?,
    visited: MutableSet<String>
): String {
    val lines = content.lines()
    val n1Line = lines.find { it.trim().startsWith("N1:") }
    if (n1Line != null) {
        return parseN1Notes(n1Line)
    }

    val inclusions = lines.mapNotNull { line ->
        val trimmed = line.trim()
        val match = inclusionRegex.find(trimmed) ?: return@mapNotNull null
        val order = match.groupValues[1].toIntOrNull() ?: 0
        val fileName = match.groupValues[2].trim()
        val exclusionsStr = match.groupValues[3]
        val exclusions = if (exclusionsStr.isNotEmpty()) {
            exclusionsStr.split("|").map { it.trim() }
        } else emptyList()

        InclusionInfo(order, fileName, exclusions)
    }.sortedBy { it.order }

    for (inc in inclusions) {
        val isN1Excluded = inc.exclusions.any { ex -> "N1" == ex || "N1".startsWith(ex) }
        if (isN1Excluded) continue

        val targetKey = inc.targetFileName.removeSuffix(".txt")
        if (!visited.add(targetKey)) continue

        val targetContent = resolveContent?.invoke(inc.targetFileName) ?: continue
        val notes = extractNotesFromContent(targetContent, resolveContent, visited)
        if (notes.isNotEmpty()) {
            return notes
        }
    }
    return ""
}

private val anchorRegex = Regex("""#\s*[drmfsltDRFSTz][ia]?[,'`]*""")
private val userNoteRegex = Regex("""([drmfsltDRFSTz][ia]?|[.,()\s-])""")
private val noteOnlyRegex = Regex("""[drmfsltDRFSTz][ia]?""")

private fun parseN1Notes(n1Content: String): String {
    val rawText = n1Content.substringAfter("N1:")
    val cleanedText = rawText.replace(anchorRegex, "")

    return userNoteRegex.findAll(cleanedText)
        .map { it.value }
        .filter { it.matches(noteOnlyRegex) }
        .joinToString("")
        .take(12)
}