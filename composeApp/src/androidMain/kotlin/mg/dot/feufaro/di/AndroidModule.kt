package mg.dot.feufaro.di

import android.content.Context
import mg.dot.feufaro.AndroidFileRepository // Import the actual Android implementation
import mg.dot.feufaro.config.AppConfig
import org.koin.core.module.dsl.singleOf      // Import for Koin DSL
import org.koin.core.module.dsl.bind         // Import for Koin DSL
import org.koin.dsl.module
import mg.dot.feufaro.FileRepository
import org.koin.android.ext.koin.androidContext // Import for androidContext()

val androidModule = module {
    // Koin will automatically provide the Android Context because you called androidContext() in AndroidApp.
    // It then uses this Context to construct AndroidFileRepository.
    singleOf(::AndroidFileRepository) { bind<FileRepository>() }
    single<AppConfig> {
        AppConfig(
            transposeto = "C",
            transposeasif = "C",
            buttonContainerColorHex = "#ff00f0",
            buttonContentColorHex = "#ffffff",
            buttonDisabledContainerColorHex = "#999999",
            buttonDisabledContentColorHex = "#ffffff",
        )
    }

}