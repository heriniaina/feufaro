package mg.dot.feufaro

import SharedScreenModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mg.dot.feufaro.viewmodel.SolfaScreenModel
import java.util.zip.GZIPInputStream
import kotlin.io.encoding.Base64

object DeepLinkHandler {
    var hasConsumedDeepLink = false
    private var pendingData: Pair<String, String>? = null

    var onSongReceived: ((fileContent: String, filePath: String) -> Unit)? = null
        set(value) {
            field = value
            if (value != null) {
                consumePending()
            }
        }

    fun handleSongContent(fileContent: String, filePath: String) {
        hasConsumedDeepLink = true
        val callback = onSongReceived
        if (callback != null) {
            println("DeepLink: callback dispo → appel immédiat")
            callback(fileContent, filePath)
        } else {
            println("DeepLink: callback null → mise en attente de $filePath")
            pendingData = Pair(fileContent, filePath)
        }
    }

    private fun consumePending() {
        pendingData?.let { (content, path) ->
            println("DeepLink: consommation du contenu en attente pour $path")
            onSongReceived?.invoke(content, path)
            pendingData = null
        }
    }

    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    fun decodeAndDecompress(base64Data: String): String {
        return try {
            val cleanBase64 = base64Data
                .replace(" ", "+")
                .replace("-", "+")
                .replace("_", "/")
                .trim()
            val paddedBase64 = cleanBase64 + "=".repeat((4 - (cleanBase64.length % 4)) % 4)
            val compressedBytes = Base64.Default.decode(paddedBase64)
            GZIPInputStream(compressedBytes.inputStream()).bufferedReader(Charsets.UTF_8).use {
                it.readText()
            }
        } catch (e: Exception) {
            base64Data
        }
    }

    suspend fun processDeeplinkData(
        uriString: String,
        sharedScreenModel: SharedScreenModel,
        solfaScreenModel: SolfaScreenModel
    ) {
        if (!uriString.startsWith("feufaro://")) return

        val rawPath = uriString.removePrefix("feufaro://")
        println("Bien reçu ici DLHLR ! $rawPath")
        when {
            rawPath.startsWith("playlist?") -> {
                val query = rawPath.substringAfter("?")
                val params = parseQuery(query)
                val playlistName = params["name"] ?: "Playlist"
                val dataBase64 = params["data"] ?: return

                val rawText = decodeAndDecompress(dataBase64)
                if (rawText.isNotBlank()) {
                    val (alreadyExists, firstSongPath) = sharedScreenModel.loadPlaylistFromQrCode(playlistName, rawText)
                    withContext(Dispatchers.Main) {
                        if (alreadyExists) {
                            showPlatformToast("La playlist $playlistName existe déjà")
                        } else {
                            if (!firstSongPath.isNullOrEmpty()) {
                                sharedScreenModel.reset()
                                solfaScreenModel.loadFromFile(firstSongPath)
                                sharedScreenModel.loadNewSong("whawyd3.mid")
                            }
                            showPlatformToast("Playlist $playlistName importée avec succès")
                        }
                    }
                }
            }
            rawPath.startsWith("song?") -> {
                val query = rawPath.substringAfter("?")
                val params = parseQuery(query)
                val fileBase64 = params["file"] ?: return
                val fileName = params["name"] ?: "partition.txt"

                val rawContent = decodeAndDecompress(fileBase64)

                val savedPath = saveFileToPlatformStorage(fileName, rawContent)
                if (savedPath != null) {
                    withContext(Dispatchers.Main) {
                        handleSongContent(rawContent, savedPath)
                        showPlatformToast("Partition ${fileName.removeSuffix(".txt")} importée avec succès")
                    }
                }
            }
        }
    }

    private fun parseQuery(query: String): Map<String, String> {
        return query.split("&").associate {
            val parts = it.split("=", limit = 2)
            val key = parts.getOrNull(0) ?: ""
            val value = parts.getOrNull(1) ?: ""
            key to java.net.URLDecoder.decode(value, "UTF-8")
        }
    }
}

expect fun showPlatformToast(message: String)
expect suspend fun saveFileToPlatformStorage(fileName: String, content: String): String?
