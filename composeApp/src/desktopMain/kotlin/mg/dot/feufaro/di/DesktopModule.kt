package mg.dot.feufaro.di

import mg.dot.feufaro.DesktopFileRepository // Import the actual desktop implementation
import org.koin.core.module.dsl.singleOf    // Import for Koin DSL
import org.koin.core.module.dsl.bind       // Import for Koin DSL
import org.koin.dsl.module
import mg.dot.feufaro.FileRepository
import mg.dot.feufaro.config.AppConfig

val desktopModule = module {
    // When Koin is initialized on Desktop, it will use DesktopFileRepository
    // as the implementation for the FileRepository interface.
    singleOf(::DesktopFileRepository) { bind<FileRepository>() }
    single<AppConfig> {
        AppConfig(
            transposeto = "C",
        transposeasif = "C"
        )
    }
}