package mg.dot.feufaro

import com.russhwolf.settings.Settings
import com.russhwolf.settings.set

actual class SaveSettings actual constructor() {
    actual val settings: Settings = Settings()

    actual fun loadLastUsedDir(): String = settings.getString("last_dir", "/")
    actual fun saveLastUsedDir(lastDir: String) { settings["last_dir"] = lastDir }

    actual fun saveWindowBounds(width: Int, height: Int, x: Int, y: Int) {}
    actual fun loadWindowBounds(): List<Int> = listOf(0, 0, 0, 0)
}