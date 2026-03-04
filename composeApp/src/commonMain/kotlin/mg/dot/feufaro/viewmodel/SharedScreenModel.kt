import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import cafe.adriel.voyager.core.model.ScreenModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import mg.dot.feufaro.FileRepository
import mg.dot.feufaro.data.DrawerItem
import mg.dot.feufaro.data.getDrawerItems
import mg.dot.feufaro.solfa.TimeUnitObject
import mg.dot.feufaro.midi.FMediaPlayer
import mg.dot.feufaro.viewmodel.MidiMarkers

class SharedScreenModel(private val fileRepository: FileRepository) : ScreenModel {
    private val _nextLabel = MutableStateFlow<String>("Next ...")
    val nextLabel: StateFlow<String> = _nextLabel.asStateFlow()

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

    private val _searchTitle = MutableStateFlow<String>("")
    val searchTitle: StateFlow<String> = _searchTitle.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredSongs: StateFlow<List<DrawerItem>> = searchTitle
        .mapLatest { currentTitle ->
            val searchTxt = if (currentTitle == "") "" else currentTitle.trim()
            return@mapLatest if(searchTxt.isEmpty()) {
                emptyList()
            } else {
                getDrawerItems().filter { item ->
                    item.contentTitle.contains(searchTxt, ignoreCase = true)
                }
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

    private val _activeFilePath = mutableStateOf("")
    val activeFilePath: State<String> = _activeFilePath

    fun setFileContent(content: String?, path: String) {
        _fileContent.value = content
        _activeFilePath.value = path
    }
    fun toggleQRCodeVisibility() {
        _isQRCodeVisible.value = !_isQRCodeVisible.value
    }
    fun updateSearchTxt(searchValue: String) {
        _searchTitle.value = searchValue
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

    private val _midiMarkersList = MutableStateFlow<List<MidiMarkers>>(emptyList())
    val midiMarkersList: StateFlow<List<MidiMarkers>> = _midiMarkersList

    fun updateMidiData(newList: List<MidiMarkers>) {
        _midiMarkersList.value = newList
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

    fun finalizeMarkers() {
        val timestamps = _tuoTimestamps.value
        val tuos = _tuoList.value.drop(1)
        val newMtdList = mutableListOf<MidiMarkers>()

        tuos.forEachIndexed { index, tuo ->
            val markerText = tuo.pTemplate.markerToString()
            if (markerText.isNotEmpty()) {
                val ts = timestamps.getOrNull(index) ?: 0L
                newMtdList.add(
                    MidiMarkers(
                        timestamp = ts,
                        template = tuo.pTemplate.template,
                        lastCallerMarker = tuo.pTemplate.lastCalledMarker,
                        marker = markerText,
                        noteBefore = tuo.prevTUO!!.pTemplate!!.template,
                        separat = tuo.sep0,
                        note = tuo.tuNotes.getOrNull(1).toString()
                    )
                )
                if(markerText.contains("DC")){  // marquer la fin de mesure après un D.C.
                    var internIn = index +1
                    while (internIn < tuos.size) {
                        val currentTuo = tuos[internIn]
                        val currentNote = currentTuo.tuNotes.getOrNull(1)?.toString() ?: ""
                        val currentSep = currentTuo.sep0 ?: ""

                        // On se position sur la note apres les tiret "-" ou sur /
                        if ((currentNote != "―" && currentNote.isNotBlank()) || (currentSep == "/")) {
                            val currentTs = timestamps.getOrNull(internIn) ?: 0L
                            println("Dernier '-' passé. Nouvelle note '$currentNote' trouvée à l'index $internIn (Position du saut)")
                            newMtdList.clear()
                            newMtdList.add(
                                MidiMarkers(
                                    timestamp = currentTs,
                                    template = currentTuo.pTemplate.template,
                                    lastCallerMarker = currentTuo.pTemplate.lastCalledMarker,
                                    marker = "DC_GROUP_PART",
                                    noteBefore = currentTuo.prevTUO!!.pTemplate!!.template,
                                    separat = currentTuo.sep0,
                                    note = currentNote
                                )
                            )
                            break
                        }
                        internIn++
                    }
                }
            }
        }
        updateMidiData(newMtdList)
        println("Markers loaded >> ok")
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
        try {
            val midiFileName = fileRepository.getFileName(newMidiFile)
            println("Opening xx129 $midiFileName")
            _mediaPlayer = FMediaPlayer(filename = midiFileName, onFinished = {
//            _isPos.value = true
//            _isPlay.value = false
                _currentPos.value = 0f
                seekTo(0f)
                _mediaPlayer?.stop()
                setDcDone(false)
                setDsDone(false)
                println("fin de lecture du Midi $newMidiFile")
                _mediaPlayer?.syncNavigationMonitor(this)
            })
//            synchro
            _mediaPlayer?.requestSync(this)
            finalizeMarkers()
            _mediaPlayer?.syncNavigationMonitor(this)
        } catch(e: Exception) {
            println("Erreur d'ouverture de mediaPlayer / ")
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
                if(currentPos.value == 0f) {
                    player.seekTo(0)
                }
            }
            println("128: Status de isPlay ${_isPlay.value} \nisPos ${_isPos.value} \ncurrentPos ${_currentPos.value} \n volume ${_volumeLevel.value}")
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
    fun updateProgress(){
        _mediaPlayer?.let { player->
            if (_isPlay.value) {
                val p = player.getCurrentPosition().toFloat()
                val d = player.getDuration().toFloat()

                if (p >= 0) _currentPos.value = p
                if ((d > 0) && _duration.value != d) _duration.value = d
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
        tempTimeUnitObjectList.clear()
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

    fun setStanza(theStanza: Int) {
        try {
            _stanza.value = theStanza
        } catch (e: NumberFormatException) {
            _stanza.value = 0
        }
        loadNewSong("whawyd3.mid")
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

    fun playNext() {
        val nextIndex = (_nextPlayed.value + 1) % _playlist.value.size
        _nextPlayed.value = nextIndex
        setStanza(1)
    }

    fun currentPlayed(): String {
        val playlistIndex = _nextPlayed.value
        return _playlist.value[playlistIndex]
    }

}