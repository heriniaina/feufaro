package mg.dot.feufaro

import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.rickclephas.kmp.observableviewmodel.ViewModel
import com.rickclephas.kmp.observableviewmodel.MutableStateFlow
import mg.dot.feufaro.solfa.TimeUnitObject

open class SharedViewModel(): ViewModel() {
    private val _data = MutableStateFlow<String>(viewModelScope, "Next ...")
    val data: StateFlow<String> = _data.asStateFlow()
    private val _measure = MutableStateFlow<String>(viewModelScope, "")
    val measure: StateFlow<String> = _measure.asStateFlow()
    private val _songTitle = MutableStateFlow<String>(viewModelScope, "")
    val songTitle: StateFlow<String> = _songTitle.asStateFlow()
    private val _stanza = MutableStateFlow<Int>(viewModelScope, 0)
    val stanza: StateFlow<Int> = _stanza.asStateFlow()
    private val _songKey = MutableStateFlow<String>(viewModelScope, "")
    val songKey: StateFlow<String> = _songKey.asStateFlow()
    private val _songAuthor = MutableStateFlow<String>(viewModelScope,"")
    val songAuthor: StateFlow<String> = _songAuthor.asStateFlow()
    private val _songComposer = MutableStateFlow<String>(viewModelScope,"")
    val songComposer: StateFlow<String> = _songComposer.asStateFlow()
    private val _songRhythm = MutableStateFlow<String>(viewModelScope,"")
    val songRhythm: StateFlow<String> = _songRhythm.asStateFlow()
    private val _nbStanzas = MutableStateFlow<Int>(viewModelScope,0)
    val nbStanzas: StateFlow<Int> = _nbStanzas.asStateFlow()
    private var _tuoList = MutableStateFlow<List<TimeUnitObject>>(viewModelScope, emptyList())
    val tuoList: StateFlow<List<TimeUnitObject>> = _tuoList.asStateFlow()
    private var _playlist = MutableStateFlow<List<String>>(viewModelScope, emptyList())
    val playlist: StateFlow<List<String>> = _playlist.asStateFlow()
    private var _nextPlayed = MutableStateFlow(viewModelScope, -1)
    val nextPlayed: StateFlow<Int> = _nextPlayed.asStateFlow()
    private val tempTimeUnitObjectList = mutableListOf<TimeUnitObject>()
    var _hasMarker = MutableStateFlow<Boolean>(viewModelScope, false)
    val hasMarker: StateFlow<Boolean> = _hasMarker.asStateFlow()

    fun appendData(otherData: String) {
        _data.value += otherData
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
    fun setStanza(theStanza: String) {
        try {
            _stanza.value = theStanza.toInt()
        } catch(e: NumberFormatException) {
            _stanza.value = 0
        }
    }
    fun setSongKey(theSongKey: String) {
        _songKey.value = theSongKey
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
    }
    fun currentPlayed(): String {
        val playlistIndex = _nextPlayed.value
        return _playlist.value[playlistIndex]
    }
}
