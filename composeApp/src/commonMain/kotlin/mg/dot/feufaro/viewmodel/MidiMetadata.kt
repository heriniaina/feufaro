package mg.dot.feufaro.viewmodel

data class MidiMarkers(
    val timestamp: Long,
    val gridIndex: Int? = 0,
    val template: String,
    val lastCallerMarker: Int,
    val marker: List<String>,
    val noteBefore: String,
    val separat: String,
    val note: String
)