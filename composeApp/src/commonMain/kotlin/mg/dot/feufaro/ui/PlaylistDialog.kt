package mg.dot.feufaro.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import mg.dot.feufaro.data.DrawerItem
import mg.dot.feufaro.data.normalizeForSearch
import mg.dot.feufaro.getPlatform

private const val SHOW_LAST_FIRST = true

sealed interface PlaylistRowUi {
    val id: Long
    val raw: String
}

data class PlaylistSongRow(
    override val id: Long,
    override val raw: String,
    val songKey: String,
    val title: String,
    val totalVerses: Int,
    val selectedVerses: Set<Int>?,
) : PlaylistRowUi

data class PlaylistErrorRow(
    override val id: Long,
    override val raw: String,
    val message: String,
) : PlaylistRowUi

data class ParsedEntry(
    val query: String,
    val verseStr: String,
    val raw: String
)


fun parseVerses(versesStr: String): Set<Int>? {
    val clean = versesStr.trim()
    if (clean.isEmpty() || clean == "0") return null
    val result = mutableSetOf<Int>()
    val parts = clean.split(",")
    for (part in parts) {
        val p = part.trim()
        if (p.contains("-")) {
            val rangeParts = p.split("-")
            if (rangeParts.size == 2) {
                val start = rangeParts[0].trim().toIntOrNull()
                val end = rangeParts[1].trim().toIntOrNull()
                if (start != null && end != null && start <= end) {
                    for (v in start..end) result.add(v)
                }
            }
        } else {
            val v = p.toIntOrNull()
            if (v != null && v > 0) result.add(v)
        }
    }
    return if (result.isEmpty()) null else result
}

fun formatVerses(selectedVerses: Set<Int>?, totalVerses: Int): String {
    if (selectedVerses == null || selectedVerses.isEmpty() || selectedVerses.size == totalVerses) {
        return ""
    }
    return selectedVerses.sorted().joinToString(",")
}

fun summarizeVerses(verses: Set<Int>): String {
    val s = verses.sorted()
    if (s.isEmpty()) return ""
    val parts = mutableListOf<String>()
    var start = s[0]
    var prev = s[0]
    for (i in 1..s.size) {
        val cur = s.getOrNull(i)
        if (cur != null && cur == prev + 1) {
            prev = cur
            continue
        }
        parts += when {
            prev == start -> "$start"
            prev == start + 1 -> "$start,$prev"
            else -> "$start-$prev"
        }
        if (cur != null) {
            start = cur
            prev = cur
        }
    }
    return parts.joinToString(",")
}

fun parseRawTextToEntries(rawText: String): List<ParsedEntry> {
    if (rawText.isBlank()) return emptyList()

    return rawText.split(";").mapNotNull { chunk ->
        val rawItem = chunk.trim()
        if (rawItem.isEmpty()) return@mapNotNull null

        if (rawItem.contains(":")) {
            val parts = rawItem.split(":", limit = 2)
            val queryPart = parts[0].trim()
            val versePart = parts.getOrNull(1)?.trim() ?: ""
            ParsedEntry(query = queryPart, verseStr = versePart, raw = rawItem)
        } else {
            ParsedEntry(query = rawItem, verseStr = "", raw = rawItem)
        }
    }
}

fun findMatchingSong(query: String, drawerItems: List<DrawerItem>): DrawerItem? {
    val q = query.trim()
    if (q.isEmpty()) return null

    val matches = drawerItems.filter { it.matchesQuery(q) }
    if (matches.isNotEmpty()) {
        return matches.maxByOrNull { it.getSearchScore(q) }
    }

    val normQ = q.lowercase().replace(Regex("[^a-z0-9]"), "")
    return drawerItems.firstOrNull { item ->
        val normTitle = item.title.lowercase().replace(Regex("[^a-z0-9]"), "")
        val normPath = item.path.lowercase().replace(Regex("[^a-z0-9]"), "")
        normTitle.contains(normQ) || normPath.contains(normQ)
    }
}

fun parseRawTextToRows(rawText: String, drawerItems: List<DrawerItem> = emptyList()): List<PlaylistRowUi> {
    val entries = parseRawTextToEntries(rawText)
    val rows = mutableListOf<PlaylistRowUi>()
    val seen = mutableMapOf<String, Int>()

    for (entry in entries) {
        val matchedSong = findMatchingSong(entry.query, drawerItems)
        val selectedVerses = parseVerses(entry.verseStr)

        val baseKey = if (matchedSong != null) "s${matchedSong.id}" else "e${entry.query.normalizeForSearch()}"
        val occurrence = seen.getOrElse(baseKey) { 0 }
        seen[baseKey] = occurrence + 1
        val stableId = baseKey.hashCode().toLong() * 1000L + occurrence

        if (matchedSong != null) {
            rows.add(
                PlaylistSongRow(
                    id = stableId,
                    raw = entry.raw,
                    songKey = matchedSong.title.ifBlank { entry.query },
                    title = matchedSong.contentTitle.ifBlank { "Titre du chant" },
                    totalVerses = matchedSong.totalStanzas,
                    selectedVerses = selectedVerses
                )
            )
        } else {
            rows.add(PlaylistErrorRow(id = stableId, raw = entry.raw, message = "chant non trouvé"))
        }
    }
    return rows
}

fun buildRawTextFromRows(rows: List<PlaylistRowUi>): String {
    return rows.joinToString("; ") { row ->
        when (row) {
            is PlaylistSongRow -> {
                val verseStr = formatVerses(row.selectedVerses, row.totalVerses)
                if (verseStr.isEmpty()) row.songKey else "${row.songKey}:$verseStr"
            }
            is PlaylistErrorRow -> row.raw
        }
    }
}

fun computeSuggestions(rawText: String, drawerItems: List<DrawerItem>, limit: Int = 8): List<String> {
    val lastChunk = rawText.substringAfterLast(';').trim()
    if (lastChunk.length < 2 || lastChunk.contains(':')) return emptyList()

    val normChunk = lastChunk.normalizeForSearch()
    if (drawerItems.any { it.title.normalizeForSearch() == normChunk }) return emptyList()

    return drawerItems
        .filter { it.matchesQuery(lastChunk) }
        .sortedByDescending { it.getSearchScore(lastChunk) }
        .take(limit)
        .map { it.title }
}

private fun applySuggestion(rawText: String, suggestion: String): String {
    val prefix = if (rawText.contains(';')) rawText.substringBeforeLast(';').trimEnd() + "; " else ""
    return prefix + suggestion
}


@Composable
fun PlaylistDialog(
    playlistNames: List<String>,
    selectedPlaylist: String,
    onSelectPlaylist: (String) -> Unit,
    onNewPlaylist: (String) -> Unit = {},
    onRenamePlaylist: (oldName: String, newName: String) -> Unit = { _, _ -> },
    onDeletePlaylist: (String) -> Unit = {},
    initialRawText: String = "",
    drawerItems: List<DrawerItem> = emptyList(),
    onAddFromLibrary: () -> Unit = {},
    onSave: (rawText: String) -> Unit,
    onPlay: (rawText: String) -> Unit,
    onShare: (playlistName: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var rawText by rememberSaveable(initialRawText) { mutableStateOf(initialRawText) }
    var rows by remember { mutableStateOf<List<PlaylistRowUi>>(emptyList()) }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(rawText, drawerItems) {
        delay(100)
        val result = withContext(Dispatchers.Default) {
            parseRawTextToRows(rawText, drawerItems) to computeSuggestions(rawText, drawerItems)
        }
        rows = result.first
        suggestions = result.second
    }

    val isAndroid = remember { getPlatform().name.startsWith("Android") }
    val errorCount = rows.count { it is PlaylistErrorRow }
    val hasError = errorCount > 0
    val contentScroll = rememberScrollState()

    var playlistToRename by remember { mutableStateOf<String?>(null) }
    var renameText by remember { mutableStateOf("") }
    var showNewPlaylistDialog by remember { mutableStateOf(false) }
    var newPlaylistNameText by remember { mutableStateOf("") }
    var playlistToDelete by remember { mutableStateOf<String?>(null) }

    fun commit(newRows: List<PlaylistRowUi>) {
        rows = newRows
        rawText = buildRawTextFromRows(newRows)
    }

    fun toggleVerse(id: Long, v: Int) {
        commit(rows.map { r ->
            if (r is PlaylistSongRow && r.id == id) {
                val full = (1..r.totalVerses).toSet()
                val current = r.selectedVerses ?: full
                val next = if (v in current) current - v else current + v
                r.copy(selectedVerses = if (next.isEmpty() || next == full) null else next)
            } else r
        })
    }

    fun selectAllVerses(id: Long) {
        commit(rows.map { r ->
            if (r is PlaylistSongRow && r.id == id) r.copy(selectedVerses = null) else r
        })
    }

    fun moveRow(id: Long, delta: Int) {
        val i = rows.indexOfFirst { it.id == id }
        val j = i + delta
        if (i >= 0 && j in rows.indices) {
            commit(rows.toMutableList().also { it.add(j, it.removeAt(i)) })
        }
    }

    fun removeRow(id: Long) {
        commit(rows.filterNot { it.id == id })
    }

    if (playlistToDelete != null) {
        AlertDialog(
            onDismissRequest = { playlistToDelete = null },
            title = { Text("Supprimer la playlist \"$playlistToDelete\" ?", fontWeight = FontWeight.Bold) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val target = playlistToDelete!!
                        playlistToDelete = null
                        onDeletePlaylist(target)
                    }
                ) {
                    Text("Supprimer", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { playlistToDelete = null }) { Text("Annuler") } }
        )
    }

    if (playlistToRename != null) {
        AlertDialog(
            onDismissRequest = { playlistToRename = null },
            title = { Text("Modifier le nom de la playlist", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Nom de la playlist") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val old = playlistToRename!!
                        if (renameText.isNotBlank() && renameText != old) {
                            onRenamePlaylist(old, renameText.trim())
                        }
                        playlistToRename = null
                    }
                ) { Text("Enregistrer", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { playlistToRename = null }) { Text("Annuler") } }
        )
    }

    if (showNewPlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showNewPlaylistDialog = false },
            title = { Text("Nouvelle playlist", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newPlaylistNameText,
                    onValueChange = { newPlaylistNameText = it },
                    label = { Text("Nom de la playlist") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPlaylistNameText.isNotBlank()) {
                            onNewPlaylist(newPlaylistNameText.trim())
                            newPlaylistNameText = ""
                            showNewPlaylistDialog = false
                        }
                    }
                ) { Text("Créer", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showNewPlaylistDialog = false }) { Text("Annuler") } }
        )
    }

    AlertDialog(
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .widthIn(
                min = if (isAndroid) 300.dp else 600.dp,
                max = if (isAndroid) 600.dp else 900.dp
            )
            .fillMaxWidth(0.9f),
        onDismissRequest = {
            onDismiss;
            if (rawText != initialRawText) onSave(rawText);
       },
        title = {
            if (isAndroid) {
                Text(text = "Playlist", fontWeight = FontWeight.Black, fontSize = 22.sp)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedPlaylist,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSave(rawText)
                                onDismiss()
                                onShare(selectedPlaylist)
                            },
                            modifier = Modifier.height(36.dp),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(
                                Icons.Default.QrCode2,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Partager", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { playlistToDelete = selectedPlaylist },
                            modifier = Modifier.height(36.dp),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Supprimer", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        text = {
            if (isAndroid) {
                Box(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 11.dp)
                            .verticalScroll(contentScroll),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PlaylistSelector(
                            names = playlistNames,
                            selected = selectedPlaylist,
                            onSelect = onSelectPlaylist,
                            onNew = { showNewPlaylistDialog = true },
                            onRename = {
                                playlistToRename = selectedPlaylist
                                renameText = selectedPlaylist
                            },
                            onDelete = { playlistToDelete = selectedPlaylist },
                            onShare = {
                                onSave(rawText)
                                onDismiss()
                                onShare(selectedPlaylist)
                            }
                        )
                        PlaylistEditor(
                            isAndroid = true,
                            rawText = rawText,
                            onRawTextChange = { rawText = it },
                            rows = rows,
                            errorCount = errorCount,
                            suggestions = suggestions,
                            onToggleVerse = ::toggleVerse,
                            onSelectAllVerses = ::selectAllVerses,
                            onMove = ::moveRow,
                            onRemove = ::removeRow,
                            onAddFromLibrary = onAddFromLibrary,
                        )
                    }

                    MyVerticalScrollbar(
                        scrollState = contentScroll,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) { }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PlaylistSidebar(
                        names = playlistNames,
                        selected = selectedPlaylist,
                        onSelect = onSelectPlaylist,
                        onNew = { showNewPlaylistDialog = true },
                        onRename = { name ->
                            playlistToRename = name
                            renameText = name
                        },
                        modifier = Modifier.width(220.dp).fillMaxHeight()
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        MyVerticalScrollbar(
                            scrollState = contentScroll,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .width(8.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 11.dp)
                                    .verticalScroll(contentScroll),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PlaylistEditor(
                                    isAndroid = false,
                                    rawText = rawText,
                                    onRawTextChange = { rawText = it },
                                    rows = rows,
                                    errorCount = errorCount,
                                    suggestions = suggestions,
                                    onToggleVerse = ::toggleVerse,
                                    onSelectAllVerses = ::selectAllVerses,
                                    onMove = ::moveRow,
                                    onRemove = ::removeRow,
                                    onAddFromLibrary = onAddFromLibrary,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onSave(rawText) }, enabled = !hasError) {
                    Text("Enregistrer", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { onPlay(rawText) },
                    enabled = !hasError,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Lancer", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp)
    )
}


@Composable
private fun ColumnScope.PlaylistEditor(
    isAndroid: Boolean,
    rawText: String,
    onRawTextChange: (String) -> Unit,
    rows: List<PlaylistRowUi>,
    errorCount: Int,
    suggestions: List<String>,
    onToggleVerse: (Long, Int) -> Unit,
    onSelectAllVerses: (Long) -> Unit,
    onMove: (Long, Int) -> Unit,
    onRemove: (Long) -> Unit,
    onAddFromLibrary: () -> Unit,
) {
    val hasError = errorCount > 0
    var expandedId by remember { mutableStateOf<Long?>(null) }
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    var fieldValue by remember { mutableStateOf(TextFieldValue(rawText, TextRange(rawText.length))) }

    LaunchedEffect(rawText) {
        if (rawText != fieldValue.text) {
            fieldValue = TextFieldValue(rawText, TextRange(rawText.length))
        }
    }

    OutlinedTextField(
        value = fieldValue,
        onValueChange = { newValue: TextFieldValue ->
            fieldValue = newValue
            onRawTextChange(newValue.text)
        },
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
        label = { Text("Saisie rapide") },
        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
        minLines = 1,
        maxLines = 4,
        isError = hasError,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
        shape = RoundedCornerShape(12.dp),
        supportingText = if (hasError) {
            { Text(if (errorCount == 1) "1 entrée à corriger" else "$errorCount entrées à corriger") }
        } else null,
    )

    AnimatedVisibility(visible = suggestions.isNotEmpty()) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(suggestions) { s ->
                SuggestionChip(
                    onClick = {
                        val newText = applySuggestion(fieldValue.text, s)
                        fieldValue = TextFieldValue(newText, TextRange(newText.length))
                        onRawTextChange(newText)
                        focusRequester.requestFocus()
                        keyboard?.show()
                    },
                    label = { Text(s, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelLarge) },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                )
            }
        }
    }

    if (rows.isNotEmpty()) {
        Text(
            text = "${rows.size} chants" + if (hasError) " · $errorCount à corriger" else "",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp)
        )
    }

    val ordered = if (SHOW_LAST_FIRST) rows.asReversed() else rows
    val lastIndex = rows.lastIndex
    val upDelta = if (SHOW_LAST_FIRST) 1 else -1

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ordered.forEach { row ->
            val modelIndex = rows.indexOfFirst { it.id == row.id }
            key(row.id) {
                when (row) {
                    is PlaylistSongRow -> PlaylistSongCard(
                        row = row,
                        index = modelIndex + 1,
                        isAndroid = isAndroid,
                        expanded = expandedId == row.id,
                        canMoveUp = if (SHOW_LAST_FIRST) modelIndex < lastIndex else modelIndex > 0,
                        canMoveDown = if (SHOW_LAST_FIRST) modelIndex > 0 else modelIndex < lastIndex,
                        onToggleExpand = { expandedId = if (expandedId == row.id) null else row.id },
                        onToggleVerse = { onToggleVerse(row.id, it) },
                        onSelectAll = { onSelectAllVerses(row.id) },
                        onMoveUp = { onMove(row.id, upDelta) },
                        onMoveDown = { onMove(row.id, -upDelta) },
                        onRemove = { onRemove(row.id) },
                    )

                    is PlaylistErrorRow -> PlaylistErrorCard(
                        row = row,
                        onRemove = { onRemove(row.id) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistSelector(
    names: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onNew: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { open = true },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selected,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = "Changer de playlist",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            OutlinedIconButton(
                onClick = onShare,
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Icon(
                    Icons.Default.QrCode2,
                    contentDescription = "Partager la playlist via QR Code",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            OutlinedIconButton(
                onClick = onRename,
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Icon(Icons.Default.Edit, contentDescription = "Renommer la playlist", modifier = Modifier.size(20.dp))
            }

            OutlinedIconButton(
                onClick = onDelete,
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                colors = IconButtonDefaults.outlinedIconButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Supprimer la playlist", modifier = Modifier.size(20.dp))
            }
        }

        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            names.forEach { name ->
                DropdownMenuItem(
                    text = { Text(name, fontWeight = if (name == selected) FontWeight.Bold else FontWeight.Normal) },
                    modifier = Modifier.background(
                        if (name == selected) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                        else Color.Transparent
                    ),
                    onClick = { onSelect(name); open = false }
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Nouvelle playlist") },
                leadingIcon = { Icon(Icons.Default.Add, null) },
                onClick = { onNew(); open = false }
            )
        }
    }
}

@Composable
private fun PlaylistSidebar(
    names: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onNew: () -> Unit,
    onRename: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(12.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Playlists", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = onNew, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Add, contentDescription = "Nouvelle playlist", modifier = Modifier.size(18.dp))
            }
        }
        HorizontalDivider()
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(names) { name ->
                val isSelected = name == selected
                Surface(
                    onClick = { onSelect(name) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { onRename(name) }, modifier = Modifier.size(24.dp)) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Renommer",
                                modifier = Modifier.size(14.dp),
                                tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaylistSongCard(
    row: PlaylistSongRow,
    index: Int,
    isAndroid: Boolean,
    expanded: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggleExpand: () -> Unit,
    onToggleVerse: (Int) -> Unit,
    onSelectAll: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    val allSelected = row.selectedVerses == null
    val canExpand = row.totalVerses > 1
    val isOpen = expanded && canExpand

    var dragOffset by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var rowHeightPx by remember { mutableIntStateOf(0) }
    val gapPx = with(LocalDensity.current) { 6.dp.toPx() }
    val currentMoveUp by rememberUpdatedState(onMoveUp)
    val currentMoveDown by rememberUpdatedState(onMoveDown)
    val currentCanUp by rememberUpdatedState(canMoveUp)
    val currentCanDown by rememberUpdatedState(canMoveDown)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { rowHeightPx = it.height }
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer { translationY = dragOffset },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isOpen) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
        ),
        border = if (isOpen) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (dragging) 8.dp else 0.dp),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(enabled = canExpand, onClick = onToggleExpand)
                    .padding(start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .pointerInput(row.id) {
                            detectDragGestures(
                                onDragStart = { dragging = true },
                                onDragEnd = { dragging = false; dragOffset = 0f },
                                onDragCancel = { dragging = false; dragOffset = 0f },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragOffset += amount.y
                                    val step = rowHeightPx + gapPx
                                    if (dragOffset < -step * 0.6f && currentCanUp) {
                                        currentMoveUp()
                                        dragOffset += step
                                    } else if (dragOffset > step * 0.6f && currentCanDown) {
                                        currentMoveDown()
                                        dragOffset -= step
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.DragHandle,
                        contentDescription = "Déplacer",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "$index",
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(20.dp),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.width(6.dp))

                Column(modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
                    Text(
                        row.songKey.uppercase(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        row.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (canExpand) {
                    VersesBadge(allSelected = allSelected, verses = row.selectedVerses)
                    Icon(
                        imageVector = if (isOpen) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isOpen) "Replier" else "Choisir les versets",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp).size(20.dp)
                    )
                } else {
                    VersesBadge(allSelected = false, verses = setOf<Int>(1))
                }

                if (!isAndroid || !canExpand) {
                    IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Close, "Retirer ${row.songKey}", modifier = Modifier.size(20.dp))
                    }
                }
            }

            AnimatedVisibility(visible = isOpen) {
                Column(modifier = Modifier.padding(start = 30.dp, end = 8.dp, bottom = 8.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        FilterChip(
                            selected = allSelected,
                            onClick = onSelectAll,
                            label = { Text("Tous") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                            ),
                            shape = RoundedCornerShape(50),
                        )
                        for (v in 1..row.totalVerses) {
                            FilterChip(
                                selected = allSelected || row.selectedVerses?.contains(v) == true,
                                onClick = { onToggleVerse(v) },
                                label = {
                                    Text("$v", modifier = Modifier.widthIn(min = 14.dp), textAlign = TextAlign.Center)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                shape = RoundedCornerShape(50),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isAndroid) {
                            TextButton(
                                onClick = onRemove,
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("Retirer ce chant", fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.ArrowUpward, "Monter", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Default.ArrowDownward, "Descendre", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VersesBadge(allSelected: Boolean, verses: Set<Int>?) {
    val bg = if (allSelected) MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)
    else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
    val fg = if (allSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .padding(start = 6.dp)
            .heightIn(min = 24.dp)
            .widthIn(max = 96.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (allSelected || verses == null) "Tous" else summarizeVerses(verses),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}


@Composable
private fun PlaylistErrorCard(
    row: PlaylistErrorRow,
    onRemove: () -> Unit,
) {
    val err = MaterialTheme.colorScheme.error
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = err.copy(alpha = 0.12f)),
        border = BorderStroke(1.dp, err.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.ErrorOutline, contentDescription = "Erreur", tint = err, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                row.raw,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium,
                color = err,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                row.message.ifEmpty { "chant non trouvé" },
                style = MaterialTheme.typography.bodySmall,
                color = err,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Close, "Supprimer l'entrée ${row.raw}", tint = err, modifier = Modifier.size(20.dp))
            }
        }
    }
}