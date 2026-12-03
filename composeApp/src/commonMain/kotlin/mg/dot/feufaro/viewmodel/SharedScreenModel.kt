import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.model.ScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import com.russhwolf.settings.Settings
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.Json
import mg.dot.feufaro.FileRepository
import mg.dot.feufaro.data.*
import mg.dot.feufaro.midi.FMediaPlayer
import mg.dot.feufaro.provideSettings
import mg.dot.feufaro.solfa.TUOEditState
import mg.dot.feufaro.solfa.TimeUnitObject
import mg.dot.feufaro.ui.ThemeDefaults
import mg.dot.feufaro.ui.findMatchingSong
import mg.dot.feufaro.ui.parseRawTextToEntries
import mg.dot.feufaro.ui.parseVerses
import mg.dot.feufaro.ui.toColorOrDefault
import mg.dot.feufaro.viewmodel.MidiMarkers
import mg.dot.feufaro.viewmodel.SolfaScreenModel
import java.io.File

class SharedScreenModel(private val fileRepository: FileRepository) : ScreenModel {
    private val _nextLabel = MutableStateFlow<String>("Next ...")
    val nextLabel: StateFlow<String> = _nextLabel.asStateFlow()
    private val _prevLabel = MutableStateFlow<String>("Prev ...")
    val prevLabel: StateFlow<String> = _prevLabel.asStateFlow()

    private val _loadFile = MutableStateFlow<String>("Load ...")

    val loadFile: StateFlow<String> = _loadFile.asStateFlow()
    private val _measure = MutableStateFlow<String>("")
    val measure: StateFlow<String> = _measure.asStateFlow()
    private val _songTitle = MutableStateFlow<String>("")
    val songTitle: StateFlow<String> = _songTitle.asStateFlow()
    private val _stanza = MutableStateFlow<Int>(0)
    val stanza: StateFlow<Int> = _stanza.asStateFlow()
    private val _songKey = MutableStateFlow<String>("")
    val songKey: StateFlow<String> = _songKey.asStateFlow()
    private val _transposeTo = MutableStateFlow("")
    val transposeTo: StateFlow<String> = _transposeTo.asStateFlow()
    private val _transposeAsIf = MutableStateFlow("")
    val transposeAsIf: StateFlow<String> = _transposeAsIf.asStateFlow()
    private val _songAuthor = MutableStateFlow<String>("")
    val songAuthor: StateFlow<String> = _songAuthor.asStateFlow()
    private val _songComposer = MutableStateFlow<String>("")
    val songComposer: StateFlow<String> = _songComposer.asStateFlow()
    private val _songRhythm = MutableStateFlow<String>("")
    val songRhythm: StateFlow<String> = _songRhythm.asStateFlow()
    private val _nbStanzas = MutableStateFlow<Int>(0)
    val nbStanzas: StateFlow<Int> = _nbStanzas.asStateFlow()
    private var _tuoList =
        MutableStateFlow<List<TimeUnitObject>>(emptyList())
    val tuoList: StateFlow<List<TimeUnitObject>> = _tuoList.asStateFlow()
    private var _playlist =
        MutableStateFlow<List<String>>(emptyList())
    val playlist: StateFlow<List<String>> = _playlist.asStateFlow()
    private var _nextPlayed = MutableStateFlow(0)
    val nextPlayed: StateFlow<Int> = _nextPlayed.asStateFlow()
    private val tempTimeUnitObjectList = mutableListOf<TimeUnitObject>()
    var _hasMarker = MutableStateFlow<Boolean>(false)
    val hasMarker: StateFlow<Boolean> = _hasMarker.asStateFlow()

    private val _songBorderColor = MutableStateFlow<Color>(Color.Transparent)
    val songBorderColor: StateFlow<Color> = _songBorderColor.asStateFlow()

    private val _hasSongBorder = MutableStateFlow(false)
    val hasSongBorder: StateFlow<Boolean> = _hasSongBorder.asStateFlow()


    private val _playlistActive = MutableStateFlow<String?>(null)
    val playlistActive: StateFlow<String?> = _playlistActive.asStateFlow()

    fun setPlaylistActive(playlistName: String?) {
        _playlistActive.value = playlistName
        if (playlistName != null) {
            _hasSongBorder.value = true
        } else {
            _hasSongBorder.value = false
        }
    }

    private val _searchTitle = MutableStateFlow<String>("")
    val searchTitle: StateFlow<String> = _searchTitle.asStateFlow()

    private val _drawerItems = MutableStateFlow<List<DrawerItem>>(emptyList())
    val drawerItems: StateFlow<List<DrawerItem>> = _drawerItems.asStateFlow()

    private val prefs: Settings = provideSettings()

    private val _currentBpmFlow = MutableStateFlow(120f)
    val currentBpmFlow: StateFlow<Float> = _currentBpmFlow.asStateFlow()

    fun setBpmFlow(newBpm: Float) {
        _currentBpmFlow.value = newBpm
    }
    fun getBpmFlow(): StateFlow<Float> {
        return currentBpmFlow
    }

    private val _optimColGrid = MutableStateFlow(0)
    val optimColNbGrid: StateFlow<Int> = _optimColGrid.asStateFlow()

    fun setOptimColGrid(nbGrid: Int) {
        _optimColGrid.value = nbGrid
    }
    fun getOptimColGrid(): StateFlow<Int> {
        return optimColNbGrid
    }
    val internalItems: StateFlow<List<DrawerItem>> = _drawerItems
        .map { list -> list.filter { it.path.startsWith("assets://") } }
        .stateIn(screenModelScope, SharingStarted.Lazily, emptyList())

    val externalItems: StateFlow<List<DrawerItem>> = _drawerItems
        .map { list ->
            list.filter { !it.path.startsWith("assets://") }
                .sortedByDescending { item: DrawerItem ->
                try {
                    File(item.path).lastModified()
                } catch (e: Exception) {
                    0L
                }
            }
        }
        .stateIn(screenModelScope, SharingStarted.Lazily, emptyList())


    private val _measureInt = MutableStateFlow<Int>(4)
    val measureInt: StateFlow<Int> = _measureInt.asStateFlow()
    fun setMeasureInt(measure: Int) {
        _measureInt.value = measure
    }

    private val _silentDurationBefore = MutableStateFlow<Int>(0)
    val silentDurationBefore: StateFlow<Int> = _silentDurationBefore.asStateFlow()
    fun setSilentDurBefr(silent: Int) {
        _silentDurationBefore.value = silent
    }

    private val playlistFilename = "playlists.json"
    private val _playlistPaths = MutableStateFlow<List<String>>(emptyList())
    val playlistItems: StateFlow<List<DrawerItem>> = combine(_playlistPaths, _drawerItems) { paths, allItems ->
        paths.mapNotNull { path -> allItems.find { it.path == path } }
    }.stateIn(screenModelScope, SharingStarted.Lazily, emptyList())

    private val favoriteFilename = "favoris.json"
    private val _favoritePaths = MutableStateFlow<List<String>>(emptyList())
    val favItems: StateFlow<List<DrawerItem>> = combine(_favoritePaths, _drawerItems) { paths, allItems ->
        paths.mapNotNull { path -> allItems.find { it.path == path } }
    }.stateIn(screenModelScope, SharingStarted.Lazily, emptyList())


    val playlistNames = MutableStateFlow<List<String>>(emptyList())
    val selectedPlaylist = MutableStateFlow<String>("Dimanche Matin")
    val currentPlaylistRawText = MutableStateFlow<String>("")

    val playlistSectionExpanded = MutableStateFlow(false)
    val expandedPlaylistNames = MutableStateFlow<Set<String>>(emptySet())
    fun togglePlaylistSection() {
        playlistSectionExpanded.value = !playlistSectionExpanded.value
    }
    fun togglePlaylistExpanded(name: String) {
        val current = expandedPlaylistNames.value
        expandedPlaylistNames.value = if (name in current) current - name else current + name
    }

    private val _playlistsRaw = MutableStateFlow<List<PlaylistWithSongs>>(emptyList())
    val playlistsUi: StateFlow<List<PlaylistUi>> = combine(_playlistsRaw, _drawerItems) { raw, all ->
        raw.map { p ->
            PlaylistUi(
                name = p.name,
                songs = p.entries.map { e ->
                    val item = all.find { it.path == e.path }
                        ?: all.find { it.title.normalizeForSearch() == e.chant.normalizeForSearch() }
                    PlaylistSongUi(entry = e, item = item)
                }
            )
        }
    }.stateIn(screenModelScope, SharingStarted.Lazily, emptyList())

    private suspend fun refreshAllPlaylists() = withContext(Dispatchers.IO) {
        try {
            val folder = fileRepository.getAppPublicFolder()
            val file = File(folder, playlistFilename)
            if (!file.exists() || file.readText().isBlank()) {
                _playlistsRaw.value = emptyList()
                return@withContext
            }
            val data = jsonFormat.decodeFromString<PlaylistsFile>(file.readText())
            _playlistsRaw.value = data.playlist.flatMap { map ->
                map.map { (name, songs) -> PlaylistWithSongs(name, songs) }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private val _activePlaylist = MutableStateFlow<List<ActivePlaylistSong>>(emptyList())
    private val _activeFilePathFlow = MutableStateFlow("")

    fun startPlaylist(songs: List<ActivePlaylistSong>): String? {
        val valid = songs.filter { it.path.isNotBlank() }
        _activePlaylist.value = valid

        val first = valid.firstOrNull()
        if (first != null) {
            if (first.stanzas.isNotEmpty()) {
                _stanza.value = first.stanzas.sorted().first()
            } else {
                _stanza.value = 1
            }
        }

        return first?.path
    }

    fun clearActivePlaylist() {
        _activePlaylist.value = emptyList()
    }

    private fun samePath(a: String, b: String): Boolean =
        a.isNotBlank() && b.isNotBlank() && (a == b || a.endsWith(b) || b.endsWith(a))
    val playlistStanzas: StateFlow<List<Int>> =
        combine(_activePlaylist, _activeFilePathFlow, _nbStanzas) { active, path, nb ->
            val entry = active.find { samePath(it.path, path) }
            entry?.stanzas?.filter { it in 1..nb }?.distinct()?.sorted().orEmpty()
        }.stateIn(screenModelScope, SharingStarted.Eagerly, emptyList())

    val allowedStanzas: StateFlow<List<Int>> =
        combine(playlistStanzas, _nbStanzas) { restricted, nb ->
            if (restricted.isEmpty()) (1..nb).toList() else restricted
        }.stateIn(screenModelScope, SharingStarted.Eagerly, emptyList())

    fun nextAllowedStanza(current: Int): Int? = allowedStanzas.value.firstOrNull { it > current }
    fun prevAllowedStanza(current: Int): Int? = allowedStanzas.value.lastOrNull { it < current }

    private val jsonFormat = Json { prettyPrint = true; ignoreUnknownKeys = true }
    suspend fun loadPlaylists() {
        try {
            val folder = fileRepository.getAppPublicFolder()
            val file = File(folder, playlistFilename)

            if (!file.exists() || file.readText().isNotBlank() == false) {
                val defaultData = PlaylistsFile(
                    playlist = listOf(
                        mapOf(
                            "Dimanche Matin" to listOf(
                                PlaylistSongEntry(1, "ews77", "assets://ews-77.txt", emptyList()),
                                PlaylistSongEntry(2, "ffpm77", "assets://ffpm-77.txt", listOf(1, 2, 3, 4)),
                                PlaylistSongEntry(2, "ffpm78", "assets://ffpm-78.txt", listOf(2))
                            )
                        )
                    )
                )
                file.writeText(jsonFormat.encodeToString(defaultData))
            }

            val jsonString = file.readText()
            if (jsonString.isNotBlank()) {
                val playlistsFile = jsonFormat.decodeFromString<PlaylistsFile>(jsonString)

                val names = playlistsFile.playlist.flatMap { it.keys }
                playlistNames.value = names
                refreshAllPlaylists()

                if (names.isNotEmpty()) {
                    val currentSel = if (selectedPlaylist.value in names) selectedPlaylist.value else names.first()
                    selectPlaylist(currentSel)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun selectPlaylist(name: String) {
        selectedPlaylist.value = name
        try {
            val folder = fileRepository.getAppPublicFolder()
            val file = File(folder, playlistFilename)
            if (file.exists()) {
                val playlistsFile = jsonFormat.decodeFromString<PlaylistsFile>(file.readText())
                val playlistMap = playlistsFile.playlist.find { it.containsKey(name) }
                val songs = playlistMap?.get(name) ?: emptyList()

                currentPlaylistRawText.value = songs.joinToString("; ") { song ->
                    val stanzasStr = if (song.stanzas.isNotEmpty()) song.stanzas.joinToString(",") else ""
                    if (stanzasStr.isNotBlank()) "${song.chant}:$stanzasStr" else song.chant
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    suspend fun createPlaylist(newName: String) {
        try {
            val folder = fileRepository.getAppPublicFolder()
            val file = File(folder, playlistFilename)
            val currentData = if (file.exists() && file.readText().isNotBlank()) {
                jsonFormat.decodeFromString<PlaylistsFile>(file.readText())
            } else {
                PlaylistsFile(emptyList())
            }

            if (currentData.playlist.any { it.containsKey(newName) }) return

            val updatedList = currentData.playlist + mapOf(newName to emptyList<PlaylistSongEntry>())
            file.writeText(jsonFormat.encodeToString(PlaylistsFile(updatedList)))

            loadPlaylists()
            selectPlaylist(newName)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun deletePlaylist(playlistName: String) {
        screenModelScope.launch(Dispatchers.IO) {
            try {
                val folder = fileRepository.getAppPublicFolder()
                val file = File(folder, playlistFilename)

                if (file.exists() && file.readText().isNotBlank()) {
                    val currentData = jsonFormat.decodeFromString<PlaylistsFile>(file.readText())
                    val updatedList = currentData.playlist.filterNot { it.containsKey(playlistName) }

                    file.writeText(jsonFormat.encodeToString(PlaylistsFile(updatedList)))
                    expandedPlaylistNames.value = expandedPlaylistNames.value - playlistName

                    if (updatedList.isEmpty()) {
                        playlistNames.value = emptyList()
                        selectedPlaylist.value = ""
                        currentPlaylistRawText.value = ""
                        refreshAllPlaylists()
                    } else {
                        loadPlaylists()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    suspend fun renamePlaylist(oldName: String, newName: String) {
        try {
            val folder = fileRepository.getAppPublicFolder()
            val file = File(folder, playlistFilename)
            if (!file.exists() || file.readText().isBlank()) return

            val currentData = jsonFormat.decodeFromString<PlaylistsFile>(file.readText())
            val updatedList = currentData.playlist.map { map ->
                if (map.containsKey(oldName)) {
                    mapOf(newName to (map[oldName] ?: emptyList()))
                } else {
                    map
                }
            }

            file.writeText(jsonFormat.encodeToString(PlaylistsFile(updatedList)))
            expandedPlaylistNames.value = expandedPlaylistNames.value
                .map { if (it == oldName) newName else it }.toSet()
            loadPlaylists()
            selectPlaylist(newName)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun savePlaylist(playlistName: String, rawText: String)= withContext(Dispatchers.IO) {
        try {

            val entries = parseRawTextToEntries(rawText)
            val songEntries = entries.mapIndexed { index, entry ->
                val stanzas = parseVerses(entry.verseStr)?.toList() ?: emptyList()

                val matchedItem = findMatchingSong(entry.query, drawerItems.value)

                PlaylistSongEntry(
                    id = index + 1,
                    chant = entry.query,
                    path = matchedItem?.path ?: "assets://${entry.query}.txt",
                    stanzas = stanzas
                )
            }

            val folder = fileRepository.getAppPublicFolder()
            val file = File(folder, playlistFilename)
            val currentData = if (file.exists() && file.readText().isNotBlank()) {
                jsonFormat.decodeFromString<PlaylistsFile>(file.readText())
            } else {
                PlaylistsFile(emptyList())
            }

            val exists = currentData.playlist.any { it.containsKey(playlistName) }
            val updatedList = if (exists) {
                currentData.playlist.map { map ->
                    if (map.containsKey(playlistName)) {
                        mapOf(playlistName to songEntries)
                    } else {
                        map
                    }
                }
            } else {
                currentData.playlist + mapOf(playlistName to songEntries)
            }

            file.writeText(jsonFormat.encodeToString(PlaylistsFile(updatedList)))
            playlistNames.value = updatedList.flatMap { it.keys }
            refreshAllPlaylists()
            currentPlaylistRawText.value = rawText
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    data class AddToPlaylistResult(val playlistName: String, val alreadyPresent: Boolean)

    suspend fun addSongToPlaylist(
        songTitle: String,
        path: String,
        stanzas: List<Int> = emptyList(),
    ): AddToPlaylistResult? = withContext(Dispatchers.IO) {
        try {
            val folder = fileRepository.getAppPublicFolder()
            val file = File(folder, playlistFilename)
            val currentData = if (file.exists() && file.readText().isNotBlank()) {
                jsonFormat.decodeFromString<PlaylistsFile>(file.readText())
            } else {
                PlaylistsFile(emptyList())
            }

            // CORRECTION : Utiliser la playlist actuellement sélectionnée au lieu de la dernière du fichier
            val targetName = selectedPlaylist.value.ifBlank {
                currentData.playlist.firstNotNullOfOrNull { it.keys.firstOrNull() } ?: "Ma playlist"
            }

            // Rechercher l'index de la playlist ciblée dans la liste
            val mapIndex = currentData.playlist.indexOfFirst { it.containsKey(targetName) }
            val songs = if (mapIndex != -1) {
                currentData.playlist[mapIndex][targetName] ?: emptyList()
            } else {
                emptyList()
            }

            // Vérifier si le chant est déjà présent dans cette playlist
            if (songs.any { it.path == path }) {
                return@withContext AddToPlaylistResult(targetName, alreadyPresent = true)
            }

            val chantKey = drawerItems.value.find { it.path == path }?.title ?: songTitle

            val newSongs = songs + PlaylistSongEntry(
                id = songs.size + 1,
                chant = chantKey,
                path = path,
                stanzas = stanzas
            )

            val updatedMap = mapOf(targetName to newSongs)
            val updatedList = if (mapIndex >= 0) {
                currentData.playlist.toMutableList().also { it[mapIndex] = updatedMap }
            } else {
                currentData.playlist.toMutableList() + updatedMap
            }

            file.writeText(jsonFormat.encodeToString(PlaylistsFile(updatedList)))
            playlistNames.value = updatedList.flatMap { it.keys }
            selectPlaylist(targetName)

            refreshAllPlaylists()
            AddToPlaylistResult(targetName, alreadyPresent = false)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun isSongInSelectedPlaylist(path: String): Boolean {
        val currentName = selectedPlaylist.value
        val pl = playlistsUi.value.find { it.name == currentName }
        return pl?.songs?.any { it.entry.path == path || it.item?.path == path } == true
    }

    suspend fun removeSongFromPlaylist(playlistName: String, path: String) = withContext(Dispatchers.IO) {
        try {
            val folder = fileRepository.getAppPublicFolder()
            val file = File(folder, playlistFilename)
            if (!file.exists()) return@withContext
            val currentData = jsonFormat.decodeFromString<PlaylistsFile>(file.readText())
            val updatedList = currentData.playlist.map { map ->
                if (map.containsKey(playlistName)) {
                    val songs = map[playlistName] ?: emptyList()
                    val filteredSongs = songs.filterNot { it.path == path }
                    mapOf(playlistName to filteredSongs)
                } else {
                    map
                }
            }
            file.writeText(jsonFormat.encodeToString(PlaylistsFile(updatedList)))
            refreshAllPlaylists()
            selectPlaylist(playlistName)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    fun saveItToDisk(list: List<String>, name: String) {
        screenModelScope.launch {
            try {
                val itemsJson = list.joinToString(
                    separator = "\",\"",
                    prefix = "[\"",
                    postfix = "\"]"
                ).replace("[\"\"]", "[]")

                val finalJson = "{\"$name\": $itemsJson}"
                val data = finalJson.encodeToByteArray()

                fileRepository.saveLocalFile("${name}.json", data)

                println("${name.replaceFirstChar { it.uppercaseChar() }} sauvegardée avec succès !")
            } catch (e: Exception) {
                println("Erreur lors de la sauvegarde : ${e.message}")
            }
        }
    }
    fun toPlaylist(path: String) {
        val current = _playlistPaths.value.toMutableList()
        if (current.contains(path)) {
            current.remove(path)
        } else {
            current.add(path)
        }
        _playlistPaths.value = current
        saveItToDisk(current, "playlist")
    }

    fun moveUp(index: Int) {
        if (index > 0) {
            val current = _playlistPaths.value.toMutableList()
            val item = current.removeAt(index)
            current.add(index - 1, item)
            _playlistPaths.value = current
            saveItToDisk(current, "playlist")
        }
    }
    fun moveToTop(index: Int) {
        val current = _playlistPaths.value.toMutableList()
        val item = current.removeAt(index)
        current.add(0, item)
        _playlistPaths.value = current
        saveItToDisk(current, "playlist")
    }

    fun moveDown(index: Int) {
        val current = _playlistPaths.value.toMutableList()
        if (index < current.size - 1) {
            val item = current.removeAt(index)
            current.add(index + 1, item)
            _playlistPaths.value = current
            saveItToDisk(current, "playlist")
        }
    }

    fun isInPlaylist(path: String): Boolean {
        return _playlistPaths.value.contains(path)
    }

    fun toFavorite(path: String) {
        val current = _favoritePaths.value.toMutableList()
        if (current.contains(path)) {
            current.remove(path)
        } else {
            current.add(path)
        }
        _favoritePaths.value = current
        saveItToDisk(current, "favoris")
    }

    init {
        loadItems()
    }

    fun loadItems() {
        screenModelScope.launch {
            _drawerItems.value = getCombinedList(fileRepository)
        }
        loadPlaylistFromDisk("favoris")
        loadPlaylistFromDisk("playlist")
    }

    private fun loadPlaylistFromDisk(name: String) {
        screenModelScope.launch {
            try {
                val publicFolder = fileRepository.getAppPublicFolder()
                val tFilePath = "$publicFolder/${name}.json"
                val jsonString = fileRepository.readFileContent(tFilePath)

                if (jsonString.isNotBlank()) {
                    val paths = jsonString
                        .replace("{\"$name\":", "")
                        .replace("}", "")
                        .replace("[", "")
                        .replace("]", "")
                        .replace("\"", "")
                        .split(",")
                        .map { it.trim() }
                        .filter { it.isNotBlank() }

                    when(name)  {
                        "playlist" -> { _playlistPaths.value = paths }
                        "favoris" -> { _favoritePaths.value = paths }
                        else -> { }
                    }

                    println("${name.replaceFirstChar { it.uppercase() }} chargée : ${paths.size} chants")
                }
            } catch (e: Exception) {
                println("Erreur lors du chargement de la $name : ${e.message}")
            }
        }
    }

    suspend fun loadPlaylistFromQrCode(playlistName: String, rawText: String): Pair<Boolean, String?> = withContext(Dispatchers.IO) {
        try {
            val alreadyExists = playlistNames.value.any { it.equals(playlistName, ignoreCase = true) }

            if (alreadyExists) {
                return@withContext Pair(true, null)
            }
            savePlaylist(playlistName, rawText)

            selectPlaylist(playlistName)

            val songs = parseRawTextToEntries(rawText).mapNotNull { entry ->
                val song = findMatchingSong(entry.query, drawerItems.value) ?: return@mapNotNull null
                ActivePlaylistSong(
                    path = song.path,
                    stanzas = parseVerses(entry.verseStr)?.sorted() ?: emptyList()
                )
            }

            val firstPath = startPlaylist(songs)
            Pair(false, firstPath)
        } catch (e: Exception) {
            e.printStackTrace()
            Pair(false, null)
        }
    }
    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredSongs: StateFlow<List<DrawerItem>> = combine(drawerItems, searchTitle) { items, query ->
        if (query.isBlank()) {
            items
            } else {
                items.filter { it.matchesQuery(query) }
                    .map { it to it.getSearchScore(query) }
                    .sortedByDescending { it.second }
                    .map { it.first }
            }
        }.stateIn (
            scope = CoroutineScope(Dispatchers.Default),
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    private val _fileContent = mutableStateOf<String?>(null)
    val fileContent: State<String?> = _fileContent

    private val _isQRCodeVisible = mutableStateOf(false)
    val isQRCodeVisible: State<Boolean> = _isQRCodeVisible

    data class QRData(val playlistName: String? = null, val rawText: String? = null)

    private val _qrData = mutableStateOf<QRData?>(null)
    val qrData: State<QRData?> = _qrData

    fun toggleQRCodeVisibility() {
        _isQRCodeVisible.value = !_isQRCodeVisible.value
        if (!_isQRCodeVisible.value) {
            _qrData.value = null
        }
    }

    fun showPlaylistQRCode(playlistName: String, rawText: String) {
        _qrData.value = QRData(playlistName = playlistName, rawText = rawText)
        _isQRCodeVisible.value = true
        _showMidiCtrl.value = false
    }

    fun hideQRCode() {
        _isQRCodeVisible.value = false
        _qrData.value = null
    }

    private val _sourceModeState = mutableStateOf(false)
    val sourceModeState: State<Boolean> = _sourceModeState

    data class HairPinEditState(
        val isPending: Boolean = false,
        val gridIndex: Int = 0
    )
    private val _isPendingHairPinOnEdit = MutableStateFlow(HairPinEditState())
    val isPendingHairPinOnEdit: StateFlow<HairPinEditState> = _isPendingHairPinOnEdit.asStateFlow()
    fun setPendingHairPin(isPending: Boolean, gridIdx: Int = 0) {
        _isPendingHairPinOnEdit.value = HairPinEditState(isPending, gridIdx)
    }

    private val _modeEditor = MutableStateFlow(false)
    val modeEditor: StateFlow<Boolean> = _modeEditor

    fun toggleEditorMode(enabled: Boolean) {
        _modeEditor.value = enabled
    }

    private val _createMode = MutableStateFlow(false)
    val createMode: StateFlow<Boolean> = _createMode

    fun toggleCreateMode(state: Boolean) {
        _createMode.value = state
    }

    private val _harmonyView = MutableStateFlow(false)
    val harmonyView: StateFlow<Boolean> = _harmonyView
    fun toggleHarmonyMode(enabled: Boolean) {
        _harmonyView.value = enabled
    }

        val isFullScreenV = prefs.getBoolean("isFullScreen", false)
        private val _isFullScreen = MutableStateFlow(isFullScreenV)
        val isFullScreen = _isFullScreen.asStateFlow()

        fun toggleFullScreen(enabled: Boolean) {
            _isFullScreen.value = enabled
            prefs.putBoolean("isFullScreen", enabled)
        }
    val transpositionInterval = MutableStateFlow(0)

    fun setTranspositionInterval(interval: Int) {
        transpositionInterval.value = interval
    }

    val transpToCInt = MutableStateFlow(0)
    fun setTranspToC(count: Int) {
        transpToCInt.value = count
    }

    private val _synchronizedSYllables = MutableStateFlow<List<String>>(emptyList())
    val synchronizedSyllables: StateFlow<List<String>> = _synchronizedSYllables.asStateFlow()

    fun updateSyllablesFromList(measures: List<List<TimeUnitObject>>, stanzaNumber: Int) {
        val REGEX_CLEAN_PREFIX = Regex("(\\d+\\.)+")

//        println("\n--- DEBUG updateSyllablesFromList (Strophe $stanzaNumber) ---")

        var absoluteIndex = 0
        _synchronizedSYllables.value = measures.flatten().map { tuo ->
            val rawSyllablesList = tuo.getSingleSyllable(stanzaNumber)

            val processedSyllable = rawSyllablesList.joinToString(" ") { syllable ->
                val cleaned = syllable.replace(REGEX_CLEAN_PREFIX, "").trim()
                cleaned
            }

//            println("TUO #$absoluteIndex | Template: ${tuo.pTemplate.template} | Raw: $rawSyllablesList | Final: [$processedSyllable]")

            absoluteIndex++
            processedSyllable
        }

//        println("--- FIN DEBUG (Total TUOs: $absoluteIndex) ---\n")
    }
    private val _activeFilePath = mutableStateOf("")
    val activeFilePath: State<String> = _activeFilePath

    fun setFileContent(content: String?, path: String) {
        val isNewSong = !samePath(_activeFilePathFlow.value, path)
        _fileContent.value = content
        _activeFilePath.value = path
        _activeFilePathFlow.value = path

        val active = _activePlaylist.value
        val entry = active.find { samePath(it.path, path) }
        if (isNewSong) {
            _nbStanzas.value = 0
        }
        if (entry != null && entry.stanzas.isNotEmpty()) {
            _stanza.value = entry.stanzas.sorted().first()
        } else if (isNewSong || _stanza.value <= 0) {
            _stanza.value = 1
        }

        val availableColors = ThemeDefaults.availableColors

        availableColors.forEach { colorHex ->
            colorHex.toColorOrDefault(Color.Gray)
        }

        if (_playlistActive.value != null && active.any { samePath(it.path, path) }) {
            val playlistColors = ThemeDefaults.availableColors.map { hex ->
                hex.toColorOrDefault(Color.Gray)
            }
            _songBorderColor.value = playlistColors.random().copy(alpha = 0.6f)
            _hasSongBorder.value = true
        }
    }
    fun toggleSourceMode() {
        _sourceModeState.value = !_sourceModeState.value
    }
    val qrCodeContent: State<String?>
        get() = mutableStateOf(
            _activeFilePath.value.takeIf { it.isNotBlank() }?.let { path ->
                val fileName = path.substringAfterLast("/").substringAfterLast("\\")
                "feufaro://song?file=${fileName}"
            }
        )

    fun updateSearchTxt(searchValue: String) {
        _searchTitle.value = searchValue
    }
    private val _showMidiCtrl = MutableStateFlow<Boolean>(false)
    val showMidiCtrl: StateFlow<Boolean> = _showMidiCtrl.asStateFlow()
    fun setMidiCtrl(value: Boolean) {
        _showMidiCtrl.value = value
    }

    private val _expandedFAB = MutableStateFlow<Boolean>(false)
    val expandedFAB: StateFlow<Boolean> = _expandedFAB.asStateFlow()

    fun setExpandedFAB(value: Boolean) {
        _expandedFAB.value = value
    }

    private val _showSearchMenu = MutableStateFlow<Boolean>(false)
    val showSearchMenu: StateFlow<Boolean> = _showSearchMenu.asStateFlow()
    // --- Remplacer la fonction showSearchMenu ---
    fun showSearchMenu(value: Boolean) {
        _showSearchMenu.value = value
        if (value) {
            setPlaylistActive(null) // Réinitialise la playlist active et la bordure lors de l'ouverture de la recherche
        }
    }

    private val _missingMetadataModalMessage = MutableStateFlow<String?>(null)
    val missingMetadataModalMessage: StateFlow<String?> = _missingMetadataModalMessage.asStateFlow()

    fun showMissingMetadataModal(message: String) {
        _missingMetadataModalMessage.value = message
    }

    fun dismissMissingMetadataModal() {
        _missingMetadataModalMessage.value = null
    }

    private var _mediaPlayer by mutableStateOf<FMediaPlayer?>(null)
    val mediaPlayer: FMediaPlayer? get() = _mediaPlayer

    private val _isPlay = MutableStateFlow(false)
    val isPlay = _isPlay.asStateFlow()

    private val _isPos = MutableStateFlow(true)
    val isPos = _isPos.asStateFlow()

    private val _isDragging = MutableStateFlow(true)
    val isDragging = _isDragging.asStateFlow()

    private val _currentPos = MutableStateFlow(0f)
    val currentPos = _currentPos.asStateFlow()
    private val _duration = MutableStateFlow(0f)
    val duration = _duration.asStateFlow()

    private val _volumeLevel = MutableStateFlow(0.8f)
    val volumeLevel = _volumeLevel.asStateFlow()

    private val _isPlayMid = MutableStateFlow(false)
    val isPlayMid = _isPlayMid.asStateFlow()

    private val _canUpdPositionFromPartition = MutableStateFlow(false)
    val canUpdPositionFromPartition = _canUpdPositionFromPartition.asStateFlow()

    private val _dcDone = MutableStateFlow(false)
    val dcDone = _dcDone.asStateFlow()

    private val _dsDone = MutableStateFlow(false)
    val dsDone = _dsDone.asStateFlow()

    private val _tuoTimestamps = MutableStateFlow<List<Long>>(emptyList())
    val tuoTimestamps: StateFlow<List<Long>> = _tuoTimestamps

    fun updateTimestamps(list: List<Long>) {
        _tuoTimestamps.value = list
    }

    fun seekToTimestamp(micros: Long) {
        _mediaPlayer?.seekTo(micros / 1000)
    }

    fun getPlaylistItemByOffset(offset: Int): DrawerItem? {
        val active = _activePlaylist.value
        val all = _drawerItems.value
        val items = if (active.isNotEmpty()) {
            active.mapNotNull { s -> all.find { it.path == s.path } }
        } else {
            playlistItems.value
        }
        val currentPath = _activeFilePathFlow.value

        if (items.isEmpty()) return null

        val currentIndex = items.indexOfFirst { item ->
            item.path == currentPath || (currentPath.isNotBlank() && (item.path.endsWith(currentPath) || currentPath.endsWith(item.path)))
        }

        return if (currentIndex != -1) {
            val targetIndex = (currentIndex + offset).mod(items.size)
            items[targetIndex]
        } else {
            items.firstOrNull()
        }
    }

    fun getNextPlaylistItemPath(): String? {
        return getPlaylistItemByOffset(1)?.path
    }

    fun getPrevPlaylistItemPath(): String? {
        return getPlaylistItemByOffset(-1)?.path
    }

    private val _midiMarkersList = MutableStateFlow<List<MidiMarkers>>(emptyList())
    val midiMarkersList: StateFlow<List<MidiMarkers>> = _midiMarkersList
    private val _activeIndex = MutableStateFlow(-1)
    val activeIndex: StateFlow<Int> = _activeIndex.asStateFlow()

    val currentGridData: GridTUOData
        get() = GridTUOData(
            tuoList = _tuoList.value,
            measure = _measure.value,
            stanza = _stanza.value
        )
    fun updateActiveIndex(currentPosMs: Long) {
        val currentPosMicros = currentPosMs * 1000
        val index = _tuoTimestamps.value.indexOfLast { it <= currentPosMicros }
        if (_activeIndex.value != index) {
            _activeIndex.value = index.coerceAtLeast(0)
        }
    }
    fun updateActiveIndexByIndex(index: Int) {
        val clamped = index.coerceAtLeast(-1)
        if (_activeIndex.value != clamped) {
            _activeIndex.value = clamped
        }
    }

    data class LoopRange(val first: Int = -1, val second: Int = -1)

    private val _loopingState = MutableStateFlow(LoopRange())
    val loopingState: StateFlow<LoopRange> = _loopingState.asStateFlow()

    fun updateLoopingState(a: Int, b: Int) {
        updateActiveIndexByIndex(a)
        _loopingState.value = LoopRange(a, b)
    }

    enum class ABModeState {
        IDLE,
        WAITING_FOR_A,
        WAITING_FOR_B,
        LOOP_ACTIVE
    }

    private val _abModeState = MutableStateFlow(ABModeState.IDLE)
    val abModeState: StateFlow<ABModeState> = _abModeState.asStateFlow()

    fun toggleABSelectionMode() {
        if(_isPlay.value) {
            togglePlayPause()
        }
        _abModeState.value = when (_abModeState.value) {
            ABModeState.IDLE -> ABModeState.WAITING_FOR_A
            ABModeState.WAITING_FOR_A, ABModeState.WAITING_FOR_B -> ABModeState.IDLE
            ABModeState.LOOP_ACTIVE -> {
                mediaPlayer?.clearLoop()
                ABModeState.IDLE
            }
        }
    }

    fun setABModeState(state: ABModeState) {
        _abModeState.value = state
    }

    fun calculateSmartPointA(rawPointA: Int): Int {
        val currentMeasure = _measure.value
        val numerator = currentMeasure.substringBefore("/").toIntOrNull() ?: 4

        val multiple = when (numerator) {
            2, 4, 8, 10 -> 4
            3, 6, 9, 12 -> 3
            else -> 2
        }

        val remainder = rawPointA % multiple
        return rawPointA - remainder
    }

    fun calculateSmartPointB(rawPointB: Int): Int {
        val currentMeasure = _measure.value
        val numerator = currentMeasure.substringBefore("/").toIntOrNull() ?: 4

        val multiple = when (numerator) {
            2, 4, 8, 10 -> 4
            3, 6, 9, 12 -> 3
            else -> 2
        }

        val offset = rawPointB % multiple
        val distToPrev = offset + 1
        val distToCurr = multiple - 1 - offset

        return if (distToPrev <= distToCurr) {
            (rawPointB - offset - 1).coerceAtLeast(0)
        } else {
            rawPointB + (multiple - 1 - offset)
        }
    }

    private val _gridCount = MutableStateFlow(0)
    val gridCount: StateFlow<Int> = _gridCount.asStateFlow()

    fun addGridCount(nbGrid: Int) {
        _gridCount.value += nbGrid
    }
    fun descGridCount(nbGrid: Int) {
        _gridCount.value -= nbGrid
    }
    fun resetGridCount() {
        _gridCount.value = 0
    }
    fun seekToGrid(gridIndex: Int) {
        _mediaPlayer?.seekToGrid(gridIndex)
    }

    fun getFullMarkers(): List<MidiMarkers> {
        return _midiMarkersList.value
    }

    fun setDcDone(state: Boolean) {
        _dcDone.value = state
    }
    fun setDsDone(state: Boolean) {
        _dsDone.value = state
    }
    fun getDcDone(): Boolean {
        return _dcDone.value
    }
    fun getDsDone(): Boolean {
        return _dsDone.value
    }

    fun getTotalGridCount(): Int {
        return _tuoList.value.drop(1).size - 1
    }

    fun parseMarkers(rawText: String): List<String> = mg.dot.feufaro.solfa.parseMarkers(rawText)


    fun updateAndFinalizeMidiData(rawList: List<MidiMarkers>) {
//        val timestamps = _tuoTimestamps.value
        val tuos = _tuoList.value.drop(1)

        val hasDCDS = rawList.any { midiMarker ->
            midiMarker.marker.any { text ->
                text.contains(Regex("""D\.?C\.?|D\.?S\.?""", RegexOption.IGNORE_CASE))
            }
        }
        val finalizedList = rawList.map { marker ->
            val originalMarker = marker.marker
            var currentMarker = marker

            var newGridIndex = marker.gridIndex ?: 0
            val newMarkerList = mutableListOf<String>()

            originalMarker.forEach { markerText ->
                val index = marker.gridIndex ?: 0 // On utilise l'index passé par l'UI
                val isNearEnd = index >= (tuos.size - 2)
//                println("MARKERS:> $markerText\n")

                val isDC = markerText.trim().matches(Regex("""D\.?C\.?"""))
                val isDS = markerText.trim().matches(Regex("""D\.?S\.?"""))
                val isFarany = markerText.trim().matches(Regex("""^(fine|fin|farany|end)$""", RegexOption.IGNORE_CASE))
                val isDSFin = markerText.trim().contains(Regex("""D\.?S\.?""", RegexOption.IGNORE_CASE)) && markerText.trim().contains(Regex("""(fine|fin|farany|end)""", RegexOption.IGNORE_CASE))
                val isRit = Regex("""rit\.?|ritard\.?|ritenuto\.?|ritardando""", RegexOption.IGNORE_CASE)
                val isRall = Regex("""rall\.?|rallent\.?|rallentando""", RegexOption.IGNORE_CASE)
                val isMeasure = markerText.trim().matches(Regex("""^(\d+/\d+)""", RegexOption.IGNORE_CASE))

                var searchIndex = index + 1
                var lastValidIndex = index

                while (searchIndex < tuos.size && tuos.getOrNull(searchIndex)?.tuNotes?.getOrNull(1)?.toString() == "―") {
                    lastValidIndex = searchIndex
                    searchIndex++
                }

                val targetIndex = if (lastValidIndex > index) lastValidIndex else index

                when {
                    isDSFin -> {
                        newGridIndex = targetIndex
                        newMarkerList.add("${markerText.trim()}")
                    }
                    isFarany -> {
                        newGridIndex = if(hasDCDS) {
                            targetIndex
                        } else {
                            index
                        }
                        newMarkerList.add("Farany")
                    }
                    isDC -> {
                        newGridIndex = targetIndex
                        newMarkerList.add("${markerText.trim()}")
                    }
                    isDS -> {
                        newGridIndex = targetIndex
                        newMarkerList.add("${markerText.trim()}")
                    }
                    isRit.containsMatchIn(markerText) -> {
                        currentMarker = currentMarker.copy(lastCallerMarker = targetIndex)
                        newMarkerList.add("Ritenuto")
                    }
                    isRall.containsMatchIn(markerText) -> {
                        currentMarker = currentMarker.copy(lastCallerMarker = targetIndex)
                        newMarkerList.add("Rallentando")
                    }
                    isMeasure -> {
                        newGridIndex = targetIndex
                        newMarkerList.add("${markerText.trim()}")
                    }
                    else -> {
                        newMarkerList.add(markerText)
                    }
                }
            }
            currentMarker.copy(
                gridIndex = newGridIndex,
                marker = newMarkerList
            )
        }

        _midiMarkersList.value = finalizedList
        println("Markers finalisés et mis à jour : ${finalizedList.size} ${finalizedList.joinToString(", ")}")
    }

    private val _tuoEditState = MutableStateFlow<TUOEditState?>(null)
    val tuoEditState: StateFlow<TUOEditState?> = _tuoEditState.asStateFlow()

    fun openTUOEditor(editState: TUOEditState) {
        _tuoEditState.value = editState
        println("nMrk = [${editState.marker}] template [${editState.templateFragment}]")
    }

    fun closeTUOEditor() {
        _tuoEditState.value = null
    }

    fun updateTUOEdit(new: TUOEditState) {
        _tuoEditState.value = new
    }

    fun updateFullTUOList(newList: List<TimeUnitObject>) {
        _tuoList.value = newList
    }
    fun loadNewSong(newMidiFile: String) {
        _mediaPlayer?.stop()
        _mediaPlayer?.release()
        _mediaPlayer = null
        _isPos.value = true
        _isPlay.value = false
        _currentPos.value = 0f
        _dcDone.value = false
        _dsDone.value = false
        _sourceModeState.value = false
        updateActiveIndexByIndex(-1)
        try {
            val midiFileName = fileRepository.getFileName(newMidiFile)
            println("Opening xx129 $midiFileName")
            _mediaPlayer = FMediaPlayer(filename = midiFileName, sharedScreenModel = this, onFinished = {
                togglePlayPause()
                _currentPos.value = 0f
                seekToGrid(0)
                _mediaPlayer?.stop()
                setDcDone(false)
                setDsDone(false)
                println("fin de lecture du Midi $newMidiFile")
                _mediaPlayer?.syncNavigationMonitor(this)
            })
//            synchro
            _mediaPlayer?.requestSync(this)
            syncDurationFromPlayer()
            //finalizeMarkers()
            _mediaPlayer?.syncNavigationMonitor(this)
        } catch(e: Exception) {
            println("Erreur d'ouverture de mediaPlayer : ${e.message} ")
        }
        println("New media Player crée $newMidiFile")
    }

    fun togglePlayPause() {
        _canUpdPositionFromPartition.value=true
        _mediaPlayer?.let { player ->
            if (_isPlay.value) {
                _isPlay.value = false
                _isPos.value = true
                player.pause()
            } else {
                _isPlay.value = true
                _isPos.value = false
                player.play()
                player.setVolume(_volumeLevel.value)
                if (currentPos.value == 0f && _loopingState.value.first == -1) {
                    player.seekTo(0)
                }
            }
//            println("128: Status de isPlay ${_isPlay.value} \nisPos ${_isPos.value} \ncurrentPos ${_currentPos.value} \n volume ${_volumeLevel.value}")
        }
    }
    fun stopMidi() {
        _mediaPlayer?.let { player ->
            _isPlay.value = false
            _isPos.value = true
            player.pause()
        }
    }
    fun seekTo(pos: Float) {
        _currentPos.value = pos
        _mediaPlayer?.let { player ->
            player.seekTo(pos.toLong())
        }
    }

    fun setDragging(dragState: Boolean) {
        _isDragging.value = dragState
    }
    fun setVolume(level: Float) {
        _volumeLevel.value = level
        _mediaPlayer?.let { player ->
            player.setVolume(level) }
    }
    fun syncDurationFromPlayer() {
        _mediaPlayer?.let { player ->
            val d = player.getDuration().toFloat()
            if (d > 0f && _duration.value != d) {
                _duration.value = d
            }
        }
    }
    fun updateProgress(){
        _mediaPlayer?.let { player->
            val d = player.getDuration().toFloat()
            if ((d > 0f) && _duration.value != d) _duration.value = d
            if (_isPlay.value) {
                val p = player.getCurrentPosition().toFloat()
                if (p >= 0f) _currentPos.value = p
            }
        }
    }
    var currentNoteIndex by mutableStateOf(0f)

    fun updatePositionFromPartition(index: Int, totalRow: Int) {
        if(_canUpdPositionFromPartition.value) {     /*upd pos part only if midi on playing*/
            val duration = _duration.value
            if(totalRow > 0) {
                currentNoteIndex = index.toFloat()
                val newPos = (currentNoteIndex / totalRow.toFloat()) * duration
                seekTo(newPos)
                println("Shared:196 currentNoteIndex $currentNoteIndex, Index $index et curret = ${_currentPos.value}")
            }
        }
    }

    fun appendData(otherData: String) {
        _nextLabel.value += otherData
    }

    fun reset() {
        // Close other menus
        _showMidiCtrl.value = false
        _expandedFAB.value = false
        _showSearchMenu.value = false
        _sourceModeState.value = false
        _harmonyView.value = false
        _stanza.value = 0
        setTranspositionInterval(0)
        setTranspToC(0)
        setSilentDurBefr(0)
        updateLoopingState(0, 0)
        _abModeState.value = ABModeState.IDLE
        _midiMarkersList.value = emptyList()
        _tuoTimestamps.value   = emptyList()
        _searchTitle.value = ""
        _isPendingHairPinOnEdit.value = HairPinEditState(false, 0)
        _activeIndex.value = -1
        tempTimeUnitObjectList.clear()
        resetGridCount()
    }

    fun lastTUO(): TimeUnitObject? {
        return tempTimeUnitObjectList.lastOrNull()
    }

    fun addTUO(newTUO: TimeUnitObject) {
        tempTimeUnitObjectList.add(newTUO)
    }

    fun doneTUOList() {
        _tuoList.value = tempTimeUnitObjectList.toList()
    }

    fun setMeasure(theMeasure: String) {
        _measure.value = theMeasure
    }

    fun setSongTitle(theTitle: String) {
        _songTitle.value = theTitle
    }

    private val _isParsing = MutableStateFlow(false)
    val isParsing: StateFlow<Boolean> = _isParsing.asStateFlow()

    fun setParsing(parsing: Boolean) {
        _isParsing.value = parsing
    }
    fun setStanza(theStanza: Int) {
        try {
            _stanza.value = theStanza
            _mediaPlayer?.syncNavigationMonitor(this)
        } catch (e: NumberFormatException) {
            _stanza.value = 0
        }
    }

    fun setSongKey(theSongKey: String) {
        _songKey.value = theSongKey
    }

    fun setTransposeTo(key: String) {
        _transposeTo.value = key
    }

    fun setTransposeAsIf(key: String) {
        _transposeAsIf.value = key
    }

    fun setSongAuthor(theSongAuthor: String) {
        _songAuthor.value = theSongAuthor
    }

    fun setSongComposer(theSongComposer: String) {
        _songComposer.value = theSongComposer
    }

    fun setSongRhythm(theSongRhythm: String) {
        _songRhythm.value = theSongRhythm
    }

    fun setNbStanzas(nbStanzas: Int) {
        _nbStanzas.value = nbStanzas
    }

    fun setPlaylist(thePlaylist: List<String>) {
        _playlist.value = thePlaylist
    }

    fun setHasMarker(theHasMarker: Boolean) {
        _hasMarker.value = theHasMarker

    }
    data class HairPinData(
        val symbol: Char,
        val startGrid: Int,
        val endGrid: Int,
    )

    fun getHairPins(): List<HairPinData> {
        val allMarkers = _midiMarkersList.value

        fun isStartToken(s: String): Boolean {
            val m = s.trim()
            return m == "<" ||
                    m == ">" ||
                    m.contains("cres", ignoreCase = true) ||
                    m.contains("dim", ignoreCase = true)
        }
        val starts = allMarkers
            .filter { markerObj ->
                markerObj.marker.any { isStartToken(it) }
            }
            .sortedBy { it.gridIndex }
        val ends = allMarkers
            .filter { markerObjt ->
                markerObjt.marker.any { it.trim().endsWith("=") }
            }
            .sortedBy { it.gridIndex }
            .toMutableList()

//        println("HairPins starts: ${starts.size} | ends: ${ends.size}")
        return starts.mapNotNull { start ->
            val startGrid = start.gridIndex ?: return@mapNotNull null
            val startString = start.marker.firstOrNull { isStartToken(it) } ?: return@mapNotNull null
            val symbol = when {
                startString.contains("<") || startString.contains("cres", ignoreCase = true) -> '<'
                startString.contains(">") || startString.contains("dim", ignoreCase = true) -> '>'
                else -> return@mapNotNull null
            }

            val matchingEnd = ends.firstOrNull { (it.gridIndex ?: 0) > startGrid }
            if (matchingEnd != null) ends.remove(matchingEnd)
            val endGrid = matchingEnd?.gridIndex ?: (startGrid + 4)
//            println("HairPin '$symbol' : $startGrid → $endGrid")
            HairPinData(symbol, startGrid, endGrid)
        }
    }

    fun playNext() {
        val nextIndex = (_nextPlayed.value + 1) % _playlist.value.size
        _nextPlayed.value = nextIndex
        setStanza(1)
    }

    fun currentPlayed(): String {
        val playlistIndex = _nextPlayed.value
        return _playlist.value[playlistIndex]
    }

    fun getVoiceInstrument(): Int {
        val defaultProgram = 0
        return prefs.getInt("voice_instrument", defaultProgram)
    }
    fun saveVoiceInstrument(program: Int) {
        prefs.putInt("voice_instrument", program)
        _mediaPlayer?.changeInstru(program)
    }

    data class PlaylistPage(
        val path: String,
        val songTitle: String = "",
        val stanzas: List<Int> = emptyList()
    )

    val playlistPages: StateFlow<List<PlaylistPage>> = combine(_activePlaylist, _drawerItems) { activeSongs, allItems ->
        activeSongs.map { activeSong ->
            val matchedItem = allItems.find { samePath(it.path, activeSong.path) }
            val title = matchedItem?.title ?: activeSong.path
            val stzs = if (activeSong.stanzas.isEmpty()) {
                val nb = _nbStanzas.value.takeIf { it > 0 } ?: 1
                (1..nb).toList()
            } else {
                activeSong.stanzas.sorted()
            }
            PlaylistPage(path = activeSong.path, songTitle = title, stanzas = stzs)
        }
    }.stateIn(screenModelScope, SharingStarted.Eagerly, emptyList())

    private val _activePageIndex = MutableStateFlow(0)
    val activePageIndex: StateFlow<Int> = _activePageIndex.asStateFlow()

    fun setActivePageIndex(index: Int) {
        _activePageIndex.value = index
    }

    fun nextStanzaOrSong(solfaScreenModel: SolfaScreenModel, coroutineScope: CoroutineScope, scrollState: androidx.compose.foundation.ScrollState?) {
        val currentStanza = stanza.value
        val nextStz = nextAllowedStanza(currentStanza)
        if (nextStz != null) {
            setStanza(nextStz)
            coroutineScope.launch {
                scrollState?.animateScrollTo(0)
            }
        } else {
            val nextPath = getNextPlaylistItemPath()
            if (!nextPath.isNullOrBlank()) {
                reset()
                solfaScreenModel.loadFromFile(nextPath)
            }
        }
    }

    fun prevStanzaOrSong(solfaScreenModel: SolfaScreenModel, coroutineScope: CoroutineScope, scrollState: androidx.compose.foundation.ScrollState?) {
        val currentStanza = stanza.value
        val prevStz = prevAllowedStanza(currentStanza)
        if (prevStz != null) {
            setStanza(prevStz)
            coroutineScope.launch {
                scrollState?.animateScrollTo(0)
            }
        } else {
            val prevPath = getPrevPlaylistItemPath()
            if (!prevPath.isNullOrBlank()) {
                reset()
                solfaScreenModel.loadFromFile(prevPath)
            }
        }
    }
}