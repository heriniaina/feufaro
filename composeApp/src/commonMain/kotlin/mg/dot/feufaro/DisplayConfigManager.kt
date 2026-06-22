package mg.dot.feufaro

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import mg.dot.feufaro.config.AppConfigJson
import mg.dot.feufaro.config.DisplayConfig
import java.util.prefs.Preferences

@Serializable
data class AppConfigJson(
    val themeMode: String? = null,
    val fontSize: Float? = null,
    val playlist: List<String>? = null,
    val buttonContainerColorHex: String? = null,
    val buttonContentColorHex: String? = null,
    val buttonDisabledContainerColorHex: String? = null,
    val buttonDisabledContentColorHex: String? = null
)

fun AppConfigJson.toDisplayConfig(defaultConfig: DisplayConfig): DisplayConfig {
    return DisplayConfig(
        themeMode = this.themeMode,
        fontSize = this.fontSize,
        playlist = this.playlist,
        buttonContainerColorHex = this.buttonContainerColorHex,
        buttonContentColorHex = this.buttonContentColorHex,
        buttonDisabledContainerColorHex = this.buttonDisabledContainerColorHex,
        buttonDisabledContentColorHex = this.buttonDisabledContentColorHex
    )
}
class DisplayConfigManager(
    private val fileRepository: FileRepository
)
{
    private val prefs = Preferences.userRoot().node("mg.dot.feufaro")
    private val _displayConfig = MutableStateFlow(DisplayConfig())
    val displayConfig: StateFlow<DisplayConfig> = _displayConfig.asStateFlow()
    private val configScope = CoroutineScope(Dispatchers.Default)

    init {
        loadInitialConfig()
    }

    private fun loadInitialConfig() {
        configScope.launch {
            loadConfigFromFile("assets://config.json")

            val jsonConfig = _displayConfig.value
            val finalTheme = prefs.get("themeMode", jsonConfig.themeMode)
            val finalFontSize = prefs.getFloat("fontSize", jsonConfig.fontSize)

            _displayConfig.value = jsonConfig.copy(
                themeMode = finalTheme,
                fontSize = finalFontSize
            )
        }
    }
    suspend fun loadConfigFromFile(filePath: String) {
        try {
            val jsonString = fileRepository.readFileContent(filePath)
            val appConfigJson = Json.decodeFromString<AppConfigJson>(jsonString)
            _displayConfig.value = appConfigJson.toDisplayConfig(_displayConfig.value)

        } catch (e: Exception) {
            println("DisplayConfigManager Error 22: ${e.message}")
            e.printStackTrace()
        }
    }

    fun updateThemeMode(themeMode: String) {
        prefs.put("themeMode", themeMode)
        prefs.flush()
        _displayConfig.value = _displayConfig.value.copy(themeMode = themeMode)
    }

    fun updateFontSize(fontSize: Float) {
        prefs.putFloat("fontSize", fontSize)
        prefs.flush()
        _displayConfig.value = _displayConfig.value.copy(fontSize = fontSize)
    }

    fun resetToDefault() {
        try {
            prefs.remove("themeMode")
            prefs.remove("fontSize")
            prefs.flush()

            loadInitialConfig()
        } catch (e: Exception) {
            println("Erreur lors de la réinitialisation : ${e.message}")
        }
    }
    // NOUVELLE MÉTHODE : Pour basculer le mode débogage
}