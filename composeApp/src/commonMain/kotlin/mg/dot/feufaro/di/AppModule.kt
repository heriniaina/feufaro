package mg.dot.feufaro.di

import PlaylistRepository
import SharedScreenModel
import mg.dot.feufaro.CommonFileRepository
import mg.dot.feufaro.FileRepository
import mg.dot.feufaro.DisplayConfigManager // Importez DisplayConfigManager
import mg.dot.feufaro.config.AppConfig
import mg.dot.feufaro.musicXML.MusicXML
import mg.dot.feufaro.solfa.Solfa
import mg.dot.feufaro.viewmodel.SolfaScreenModel
import org.koin.dsl.module
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel

val commonModule = module {
    // Déclarez FileRepository comme un singleton.
    // L'implémentation concrète (actual) sera résolue par Koin en fonction de la plateforme.
    // Pour Android, Koin injectera le Context que vous avez fourni via androidContext().
    singleOf(::MusicXML)
    single<FileRepository> { CommonFileRepository() }
    single { DisplayConfigManager(fileRepository = get())}
    single { SharedScreenModel(get()) }
    //viewModel { SharedViewModel() }
    single { PlaylistRepository() }
    single { Solfa(get(), get()) }
    single { SolfaScreenModel(get()) }
}