package mg.dot.feufaro

import android.app.Activity
import android.content.pm.ActivityInfo
import com.russhwolf.settings.Settings
import com.russhwolf.settings.set

actual class SaveSettings actual constructor() {
    actual val settings: Settings = Settings()

    actual fun loadLastUsedDir(): String = settings.getString("last_dir", "/")
    actual fun saveLastUsedDir(lastDir: String) { settings["last_dir"] = lastDir }

    actual fun saveWindowState(state: WindowState) {}
    actual fun loadWindowState(): WindowState {
        return WindowState(0, 0, 0, 0)
    }

    actual fun setScreenOrientation(key: String) {
        val activity = ActivityProvider.currentActivity as? Activity
        activity?.requestedOrientation = when (key) {
            "PORTRAIT" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            "AUTO" -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            else -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
    }
}

object ActivityProvider {
    var currentActivity: Activity? = null
}