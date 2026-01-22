package mg.dot.feufaro

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import mg.dot.feufaro.di.commonModule
import mg.dot.feufaro.di.desktopModule
import org.koin.compose.KoinContext
import org.koin.core.context.GlobalContext.startKoin
import org.koin.core.context.KoinContext
import org.koin.core.logger.Level


fun main() = application {
    startKoin {
        printLogger(Level.INFO) // Mettez Level.INFO pour voir les logs de Koin
        modules(commonModule, desktopModule) // Incluez seulement le module commun
    }

    // Testez l'injection
    val fileRepository = org.koin.core.context.GlobalContext.get().get<FileRepository>()
    println("FileRepository initialized for Desktop: $fileRepository")

    val stateManager = remember { SaveSettings() }
    val windowState = remember { stateManager.loadWindowState() }

    Window(
        state = windowState,
        onCloseRequest = {
            exitApplication();
        },
        title = "Feufaro",
    ) {
        KoinContext {
            App()
        }
        DisposableEffect(Unit){
            onDispose {
                stateManager.saveWindowState(windowState)
            }
        }
    }
}