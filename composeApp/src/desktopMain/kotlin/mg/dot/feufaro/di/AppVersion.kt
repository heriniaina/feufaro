package mg.dot.feufaro.di

import androidx.compose.runtime.Composable

@Composable
actual fun rememberAppVersion(): String {
    val version = System.getProperty("app.version") ?: "0.0.0"
    val build = System.getProperty("app.build") ?: "0"

    return "$version (build $build)"
}