package mg.dot.feufaro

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

    val initialWindowState: WindowState? = runBlocking {
            fileRepository.readWindowState()
        }
    val defaultWidth = 1200.dp
    val defaultHeight = 800.dp
    val windowState = rememberWindowState(
        size = DpSize(
            width = initialWindowState?.width?.dp ?: defaultWidth,
            height = initialWindowState?.height?.dp ?: defaultHeight,
            ),
        position = if (initialWindowState != null) {
            WindowPosition(initialWindowState.x.dp, initialWindowState.y.dp)
            } else {
                WindowPosition(Alignment.Center)
            }
    )

    Window(
        state = windowState,
        onCloseRequest = {
            val currentState = WindowState(
                width = windowState.size.width.value.toInt(),
                height = windowState.size.height.value.toInt(),
                x = windowState.position.x.value.toInt(),
                y = windowState.position.y.value.toInt()
            )
            CoroutineScope(Dispatchers.IO).launch {
                fileRepository.saveWindowState(currentState)
            }
            exitApplication();
        },
        title = "Feufaro",
    ) {
        KoinContext {
            App()
        }
    }
}