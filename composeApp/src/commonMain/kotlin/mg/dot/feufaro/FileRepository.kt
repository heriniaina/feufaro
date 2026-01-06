package mg.dot.feufaro

import java.io.IOException // Java.io.IOException est généralement partagée sur JVM/Android
import feufaro.composeapp.generated.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import java.io.FileOutputStream

// Définissez une expect interface. Elle spécifie le contrat de votre repository.
// Utilisez 'expect interface' car l'implémentation (actual) variera selon la plateforme.
interface FileRepository {
    // Lecture de fichier ligne par ligne
    suspend fun readFileLines(filePath: String): List<String>

    // Lecture de fichier entier en tant que String
    suspend fun readFileContent(filePath: String): String
    suspend fun getOutputStream(filePath: String): OutputStream
    //Lire le dernier dossier d'importation
    suspend fun readLastDirectoryPath(): String?

    //Enregistrer le dernier dossier d'importation
    suspend fun saveLastDirectoryPath(path: String)

    suspend fun readWindowState(): WindowState?
    suspend fun saveWindowState(state: WindowState)
}

// This is just a regular class that implements the common 'FileRepository' interface.
// It is NOT an 'actual' declaration of 'FileRepository'.
class CommonFileRepository : FileRepository { // IMPORTS AND IMPLEMENTS THE commonMain 'FileRepository' interface
    override suspend fun getOutputStream(filePath: String): OutputStream {
        val outputFile = File(filePath)
        return FileOutputStream(outputFile)
    }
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
    private val CONFIG_FILE_NAME = "feufaro.conf"
    private val configDir = getConfigDirectoryPath()
    private val configFile: File get() = File(System.getProperty("user.home"), CONFIG_FILE_NAME)

    override suspend fun readLastDirectoryPath(): String? {
        var file = configFile
        var lastPath: String? = null
        try {
            val fileContents = file.readText().trim()
            if(fileContents.startsWith("LAST_DIR: ")) {
                lastPath = fileContents.substringAfter("LAST_DIR: ").trim()
            }
        } catch (e: Exception) {
            System.err.println("Erreur de $CONFIG_FILE_NAME : ${e.message}")
        }
        return lastPath
    }

    override suspend fun saveLastDirectoryPath(path: String) {
        val pathDir = File(path).parent
        if (pathDir != null) {
            try {
                var file = configFile
                file.parentFile?.mkdirs()
                //file.writeText(pathDir)

                configFile.writeText("LAST_DIR: $pathDir/")
            } catch (e: Exception) {
                System.err.println("Erreur d'écriture de $CONFIG_FILE_NAME : ${e.message}")
            }
        }
    }

    override suspend fun saveWindowState(state: WindowState) = withContext(Dispatchers.IO) {
        val file = configFile

        val allLines: MutableList<String> = try {
            file.readLines().toMutableList()
        } catch (e: Exception) {
            mutableListOf()
        }

        while (allLines.size < 3) {
            allLines.add("")
        }

        val positionLine = "WINDOW_POS: ${state.x},${state.y}"
        val sizeLine = "WINDOW_SIZE: ${state.width},${state.height}"

        allLines[1] = positionLine
        allLines[2] = sizeLine

        try {
            file.parentFile?.mkdirs()

            file.writeText(allLines.joinToString("\n"))
        } catch (e: Exception) {
            System.err.println("Erreur d'écriture du fichier .conf : ${e.message}")
        }
    }


    override suspend fun readWindowState(): WindowState? = withContext(Dispatchers.IO) {
        val file = configFile
        if (!file.exists()) {
            return@withContext null
        }
        val lines = try {
            file.readLines()
        } catch (e: Exception) {
            System.err.println("Erreur de lecture : ${e.message}")
            return@withContext null
        }

        if (lines.size < 3) {
            System.err.println("Fichier de configuration  incomplet .")
            //return@withContext null
        }

        val posLine = lines[1].substringAfter("WINDOW_POS:", "").trim()
        val posParts = posLine.split(",")

        val x = posParts.getOrNull(0)?.toIntOrNull()
        val y = posParts.getOrNull(1)?.toIntOrNull()

        val sizeLine = lines[2].substringAfter("WINDOW_SIZE:", "").trim()
        val sizeParts = sizeLine.split(",")

        val width = sizeParts.getOrNull(0)?.toIntOrNull()
        val height = sizeParts.getOrNull(1)?.toIntOrNull()

        if (x != null && y != null && width != null && height != null) {
            return@withContext WindowState(width, height, x, y)
        }

        return@withContext null
    }

}