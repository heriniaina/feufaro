package mg.dot.feufaro.midi

import com.russhwolf.settings.Settings
import mg.dot.feufaro.provideSettings
import java.util.prefs.Preferences

enum class Dynamic(val velocity: Int, val label: String, val defaultFactor: Float) {
    PPP(16,  "ppp", 0.60f),
    PP (32,  "pp",  0.70f),
    P  (48,  "p",   0.80f),
    MP (64,  "mp",  0.90f),
    ZERO(72,  "z",  1.00f),
    MF (80,  "mf",  1.10f),
    F  (96,  "f",   1.20f),
    FF (112, "ff",  1.30f),
    FFF(127, "fff", 1.40f);
    private val prefs: Settings = provideSettings()
    var savedFactor: Float = prefs.getFloat("dynamic_${name.lowercase()}", defaultFactor)
        set(value) {
            field = value
            prefs.putFloat("dynamic_${name.lowercase()}", value)
        }

    val factor: Float
        get() = if (isGloballyEnabled) savedFactor else 1.00f

    companion object {
        private val prefs: Settings = provideSettings()
        var isGloballyEnabled: Boolean = prefs.getBoolean("dynamics_enabled", true)
            set(value) {
                field = value
                prefs.putBoolean("dynamics_enabled", value)
            }

        fun fromVelocity(v: Int): Dynamic =
            entries.minByOrNull { kotlin.math.abs(it.velocity - v) } ?: MF

        fun resetToDefaults() {
            entries.forEach { it.savedFactor = it.defaultFactor }
        }
        fun fromLabel(label: String): Dynamic? {
            val cleanedLabel = label.trim().lowercase()
            return entries.find { it.label == cleanedLabel }
        }
    }
}