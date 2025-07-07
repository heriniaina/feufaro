package mg.dot.feufaro.di

import mg.dot.feufaro.FileRepository
import mg.dot.feufaro.DisplayConfigManager // Importez DisplayConfigManager
import mg.dot.feufaro.config.AppConfig
import mg.dot.feufaro.musicXML.MusicXML
import org.koin.dsl.module
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.Module

val commonModule = module {
    // Déclarez FileRepository comme un singleton.
    // L'implémentation concrète (actual) sera résolue par Koin en fonction de la plateforme.
    // Pour Android, Koin injectera le Context que vous avez fourni via androidContext().
    singleOf(::MusicXML)
    single { DisplayConfigManager(fileRepository = get())}

}