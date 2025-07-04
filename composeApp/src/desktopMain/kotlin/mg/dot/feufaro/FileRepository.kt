package mg.dot.feufaro

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mg.dot.feufaro.FileRepository


actual interface FileRepository {
    actual suspend fun readFileLines(filePath: String): List<String>
    actual suspend fun readFileContent(filePath: String): String
}