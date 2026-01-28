package mg.dot.feufaro

import com.russhwolf.settings.Settings
import com.russhwolf.settings.set
import androidx.compose.ui.window.WindowState
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

actual class SaveSettings actual constructor() {
    actual val settings: Settings = Settings()

    actual fun loadLastUsedDir(): String = settings.getString("last_dir", "/")
    actual fun saveLastUsedDir(lastDir: String) { settings["last_dir"] = lastDir }

    fun saveWindowBounds(width: Int, height: Int, x: Int, y: Int) {
        settings["window_width"] = width
        settings["window_height"] = height
        settings["window_x"] = x
        settings["window_y"] = y
    }

    fun loadWindowBounds(): List<Int> = listOf(
        settings.getInt("window_width", 800),
        settings.getInt("window_height", 600),
        settings.getInt("window_x", 100),
        settings.getInt("window_y", 100)
    )

    actual fun loadWindowState(): WindowState {
        val bounds = loadWindowBounds()
        return WindowState(
            size = DpSize(bounds[0].dp, bounds[1].dp),
            position = WindowPosition(bounds[2].dp, bounds[3].dp)
        )
    }

    actual fun saveWindowState(state: WindowState) {
        saveWindowBounds(
            state.size.width.value.toInt(),
            state.size.height.value.toInt(),
            state.position.x.value.toInt(),
            state.position.y.value.toInt()
        )
    }
}