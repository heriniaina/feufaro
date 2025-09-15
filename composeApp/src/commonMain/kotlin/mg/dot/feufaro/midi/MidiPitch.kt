package mg.dot.feufaro.midi

import mg.dot.feufaro.solfa.Transpose


data class MidiPitch (
    var voiceNumber: Int = 0,
    var octave: Int = 0,
    var pitch: String = "",
    var alter: String = "",
    var duration: Int = 0,
    var markers: List<String> = listOf(),
    var tick : Int = 0
) {
    var velocity: Int = 96
    companion object {
        var key: String = "C"
        var curVoiceNumber: Int = 0
        var nextTick : MutableList<Int> = mutableListOf()
    }
    fun setNote(note: String, theDuration: Int) {
        val midiPitch = Transpose.transposeToMidi(note, key, "C")
        if (midiPitch < 0) {
            velocity = 0
        } else {
            velocity = 99
        }
        pitch = midiPitch.toString()
        duration = theDuration
        tick = nextTick[voiceNumber]
        nextTick[voiceNumber] = theDuration + tick
        voiceNumber = curVoiceNumber
    }
    fun setMarker(theMarkers : MutableList<String>) {
        if (theMarkers.isNotEmpty()) {
            markers = theMarkers.toList()
        } else {
            markers = listOf()
        }
    }
    fun currentVoiceNumber(value: Int) {
        curVoiceNumber = value
        while (nextTick.size <= value) {
            nextTick.add(0)
        }
    }
    fun initKey(theKey: String) {
        key = theKey
    }
    fun reset() {
        tick = 0
        nextTick.clear()
    }
}