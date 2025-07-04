package mg.dot.feufaro


import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.IOException
import java.io.InputStreamReader

// This is just a regular class that implements the common 'FileRepository' interface.
// It is NOT an 'actual' declaration of 'FileRepository'.
class AndroidFileRepository(private val context: Context) : FileRepository { // IMPORTS AND IMPLEMENTS THE commonMain 'FileRepository' interface
    override suspend fun readFileLines(filePath: String): List<String> = withContext(Dispatchers.IO) {
        try {
            when {
                filePath.startsWith("assets://") -> {
                    readAssetFileLines(filePath)
                }

                else -> {
                    File(filePath).readLines()
                }
            }
        } catch (e: IOException) {
            throw IOException("Failed to read file or asset '$filePath'")
        }

    }
    override suspend fun readFileContent(filePath: String): String = withContext(Dispatchers.IO) { "" }
    private fun readAssetFileLines(assetFileName: String): List<String> {
        return context.assets.open(assetFileName).use { inputStream ->
            BufferedReader(InputStreamReader(inputStream)).useLines { it.toList() }
        }
    }
    private fun readAssetFileContent(assetFileName: String): String {

        return context.assets.open(assetFileName).use { inputStream ->
            // BufferedReader(InputStreamReader(inputStream)) permet de lire le texte ligne par ligne.
            BufferedReader(InputStreamReader(inputStream)).use { reader ->
                reader.readText() // Lit tout le contenu en une seule chaîne.
            }
        }
    }
}
