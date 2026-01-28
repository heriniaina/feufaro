package mg.dot.feufaro

import com.russhwolf.settings.Settings
import com.russhwolf.settings.set
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.WindowPosition

expect class SaveSettings() {
    val settings: Settings

    fun loadLastUsedDir(): String

    fun saveLastUsedDir(lastDir: String)

    fun loadWindowState(): WindowState
    fun saveWindowState(state: WindowState)
}