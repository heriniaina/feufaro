package mg.dot.feufaro

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mg.dot.feufaro.FileRepository
import java.io.File
import java.io.IOException

// This is just a regular class that implements the common 'FileRepository' interface.
// It is NOT an 'actual' declaration of 'FileRepository'.
class DesktopFileRepository : FileRepository { // IMPORTS AND IMPLEMENTS THE commonMain 'FileRepository' interface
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
     override suspend fun readFileContent(filePath: String): String = withContext(Dispatchers.IO) {
         val lines = readFileLines(filePath)
         lines.joinToString("\n") { it }
     }
    private fun readAssetFileLines(assetFileName: String): List<String> {
        return try {
            //myApplicationContext.assets.open(filename.removePrefix("assets://")).bufferedReader().use {
            object {}.javaClass.getResource("/"+assetFileName.removePrefix("assets://")).readText().split("\n")

        } catch (e: IOException) {
            throw IOException("Could not read asset file: $assetFileName", e)
        }

    }
    private fun readAssetFileContent(assetFileName: String): String {
        return try {
            //myApplicationContext.assets.open(filename.removePrefix("assets://")).bufferedReader().use {
            object {}.javaClass.getResource("/"+assetFileName.removePrefix("assets://")).readText()
        } catch (e: IOException) {
            throw IOException("Could not read asset file: $assetFileName", e)
        }
    }
}