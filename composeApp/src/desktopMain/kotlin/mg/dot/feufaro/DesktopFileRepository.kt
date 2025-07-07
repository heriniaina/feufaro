package mg.dot.feufaro

import feufaro.composeapp.generated.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
    private suspend fun readAssetFileLines(assetFileName: String): List<String> {
        return try {
            Res.readBytes("files/"+assetFileName.removePrefix("assets://")).decodeToString().split("\n")
        } catch (e: IOException) {
            println("Could not read /"+assetFileName.removePrefix("assets://"))
            throw IOException("Could not read asset file: $assetFileName", e)
        }

    }
}