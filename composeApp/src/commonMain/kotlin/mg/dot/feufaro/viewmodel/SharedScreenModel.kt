// commonMain/kotlin/mg/dot/feufaro/viewmodel/SharedScreenModel.kt
import cafe.adriel.voyager.core.model.ScreenModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import mg.dot.feufaro.solfa.TimeUnitObject

// Supposons que vous ayez une autre dépendance, par exemple pour gérer les données de la playlist
class PlaylistRepository {
    private val _playlists = MutableStateFlow(listOf("Playlist par défaut 1", "Playlist par défaut 2"))
    val playlists: StateFlow<List<String>> = _playlists.asStateFlow()

    fun addPlaylist(name: String) {
        _playlists.value = _playlists.value + name
    }
}

class SharedScreenModel(
    private val playlistRepository: PlaylistRepository // Exemple de dépendance partagée
) : ScreenModel {
    private val _data = MutableStateFlow<String>("Next ...")
    val data: StateFlow<String> = _data.asStateFlow()
    private val _measure = MutableStateFlow<String>("")
    val measure: StateFlow<String> = _measure.asStateFlow()
    private val _songTitle = MutableStateFlow<String>("")
    val songTitle: StateFlow<String> = _songTitle.asStateFlow()
    private val _stanza = MutableStateFlow<Int>( 0)
    val stanza: StateFlow<Int> = _stanza.asStateFlow()
    private val _songKey = MutableStateFlow<String>("")
    val songKey: StateFlow<String> = _songKey.asStateFlow()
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
    private var _nextPlayed = MutableStateFlow(-1)
    val nextPlayed: StateFlow<Int> = _nextPlayed.asStateFlow()
    private val tempTimeUnitObjectList = mutableListOf<TimeUnitObject>()
    var _hasMarker = MutableStateFlow<Boolean>( false)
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
    private val _sharedData = MutableStateFlow("Donnée partagée initiale")
    val sharedData: StateFlow<String> = _sharedData.asStateFlow()

    val playlists: StateFlow<List<String>> = playlistRepository.playlists

    fun updateSharedData(newData: String) {
        _sharedData.value = newData
    }

    fun addNewPlaylist(name: String) {
        playlistRepository.addPlaylist(name)
    }

    // Vous pouvez ajouter d'autres fonctions pour interagir avec les données partagées
}