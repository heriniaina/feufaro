package mg.dot.feufaro.midi

import android.media.midi.*
import mg.dot.feufaro.FileRepository

actual class MidiWriterKotlin actual constructor(private val fileRepository: FileRepository) {
    private val midiEvents = mutableListOf<String>()
    actual fun addNote( voiceNumber: Int, note: Int, velocity: Int, tick: Long) {
        // TODO: Implémentation Android pour ajouter des notes
        midiEvents.add("Note: $note on tick $tick")
    }

    actual fun save(filePath: String) {
        // TODO: Implémentation Android pour écrire le fichier MIDI
        println("Sauvegarde MIDI sur Android (Non implémenté complètement)")
    }

    actual fun addMetaMessage(type: Int, tick: Int, nbData: Int, metaByteString: String) {
        // TODO: Implémentation Android pour ajouter des Meta Messages
    }

    actual fun process(pitches: List<MidiPitch>) {
        // TODO: Implémentation Android pour traiter les pitches
    }
}