package mg.dot.feufaro

import java.io.File

actual fun showPlatformToast(message: String) {
    println("PC Notification: $message")
}

actual suspend fun saveFileToPlatformStorage(fileName: String, content: String): String? {
    return try {
        val userHome = System.getProperty("user.home")
        val appDir = File(userHome, "Feufaro").apply { mkdirs() }
        val file = File(appDir, fileName)
        file.writeText(content)
        file.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}