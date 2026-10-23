package mg.dot.feufaro

import android.content.Context
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import java.io.File

object AppContext {
    lateinit var instance: Context
}

actual fun showPlatformToast(message: String) {
    Handler(Looper.getMainLooper()).post {
        try {
            Toast.makeText(AppContext.instance, message, Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

actual suspend fun saveFileToPlatformStorage(fileName: String, content: String): String? {
    return try {
        val docsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS)
        val appDir = File(docsDir, "Feufaro").apply { mkdirs() }
        val file = File(appDir, fileName)
        file.writeText(content)
        file.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}