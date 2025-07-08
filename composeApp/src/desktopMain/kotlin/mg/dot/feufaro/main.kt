package mg.dot.feufaro

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import mg.dot.feufaro.di.commonModule
import mg.dot.feufaro.di.desktopModule
import org.koin.core.context.GlobalContext.startKoin
import org.koin.core.context.KoinContext
import org.koin.core.logger.Level
import org.koin.compose.KoinContext


fun main() = application {
    startKoin {
        printLogger(Level.INFO) // Mettez Level.INFO pour voir les logs de Koin
        modules(commonModule, desktopModule) // Incluez seulement le module commun
    }

    // Testez l'injection
    val fileRepository = org.koin.core.context.GlobalContext.get().get<FileRepository>()
    println("FileRepository initialized for Desktop: $fileRepository")

    Window(
        onCloseRequest = ::exitApplication,
        title = "Feufaro",
    ) {
        KoinContext {
            val sharedViewModel: SharedViewModel = SharedViewModel()
            App(sharedViewModel = sharedViewModel)
        }
    }
}