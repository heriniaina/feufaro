package mg.dot.feufaro

import com.russhwolf.settings.Settings
import com.russhwolf.settings.set
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.WindowPosition

class SaveSettings {

    private val settings: Settings = Settings()

    fun loadLastUsedDir(): String {
        val lastDirectory = settings.getString("last_dir", "/")

        return lastDirectory
    }

    fun saveLastUsedDir(lastDir: String) {
        settings["last_dir"] = lastDir
    }

    fun loadWindowState(): WindowState {
        val width = settings.getInt("window_width", 800)
        val height = settings.getInt("window_height", 600)
        val x = settings.getInt("window_x", 100)
        val y = settings.getInt("window_y", 100)

        return WindowState(
            size = DpSize(width.dp, height.dp),
            position = WindowPosition(x.dp, y.dp)
        )
    }

    fun saveWindowState(state: WindowState) {
        settings["window_width"] = state.size.width.value.toInt()
        settings["window_height"] = state.size.height.value.toInt()
        settings["window_x"] = state.position.x.value.toInt()
        settings["window_y"] = state.position.y.value.toInt()
    }
}