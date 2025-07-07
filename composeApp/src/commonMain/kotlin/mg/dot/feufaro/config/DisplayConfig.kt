package mg.dot.feufaro.config

import kotlinx.serialization.Serializable

@Serializable
data class DisplayConfig (
    val themeMode: String,
    val fontSize: Float,
    val playlist: List<String>,
    val buttonContainerColorHex: String,
    val buttonContentColorHex: String ,
    val buttonDisabledContainerColorHex: String,
    val buttonDisabledContentColorHex: String ,

    )