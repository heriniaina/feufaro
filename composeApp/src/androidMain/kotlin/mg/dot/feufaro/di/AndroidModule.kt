package mg.dot.feufaro.di

import android.content.Context
import mg.dot.feufaro.AndroidFileRepository // Import the actual Android implementation
import org.koin.core.module.dsl.singleOf      // Import for Koin DSL
import org.koin.core.module.dsl.bind         // Import for Koin DSL
import org.koin.dsl.module
import org.koin.android.ext.koin.androidContext // Import for androidContext()

val androidModule = module {
    // Koin will automatically provide the Android Context because you called androidContext() in AndroidApp.
    // It then uses this Context to construct AndroidFileRepository.
    singleOf(::AndroidFileRepository) { bind<FileRepository>() }
}