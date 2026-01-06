package mg.dot.feufaro

import android.content.Context
import org.koin.core.context.GlobalContext

actual fun getConfigDirectoryPath(): String {
    val context = GlobalContext.get().get<Context>()
    return context.filesDir.absolutePath
}