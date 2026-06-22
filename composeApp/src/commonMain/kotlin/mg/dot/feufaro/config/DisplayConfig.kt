package mg.dot.feufaro.config

import kotlinx.serialization.Serializable

@Serializable
data class DisplayConfig (
    val themeMode: String = "LIGHT",
    val fontSize: Float = 14f,
    val playlist: List<String> = emptyList(),
    val primaryBlueHex: String = "#5061FF",
    val accentYellowHex: String = "#FFFFFA54",
    val accentGreenHex: String = "#3EFF96",
    val accentPinkHex: String = "#FFFF4FA8",
    val buttonContainerColorHex: String = "#737EFC",
    val buttonContentColorHex: String = "#FFFFFF",
    val buttonDisabledContainerColorHex: String = "#CCCCCC",
    val buttonDisabledContentColorHex: String = "#888888"

    )