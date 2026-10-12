package mg.dot.feufaro.data

import kotlinx.serialization.Serializable

@Serializable
data class PlaylistsFile(
    val playlist: List<Map<String, List<PlaylistSongEntry>>>
)

@Serializable
data class PlaylistSongEntry(
    val id: Int,
    val chant: String,
    val path: String,
    val stanzas: List<Int>
)

data class PlaylistWithSongs(val name: String, val entries: List<PlaylistSongEntry>)

data class PlaylistSongUi(val entry: PlaylistSongEntry, val item: DrawerItem?)

data class PlaylistUi(val name: String, val songs: List<PlaylistSongUi>)

data class ActivePlaylistSong(val path: String, val stanzas: List<Int>)