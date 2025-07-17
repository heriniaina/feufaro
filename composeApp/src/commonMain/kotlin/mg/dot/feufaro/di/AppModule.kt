package mg.dot.feufaro.di

import SharedScreenModel
import mg.dot.feufaro.CommonFileRepository
import mg.dot.feufaro.FileRepository
import mg.dot.feufaro.DisplayConfigManager // Importez DisplayConfigManager
import mg.dot.feufaro.musicXML.MusicXML
import mg.dot.feufaro.musicXML.SolfaXML
import mg.dot.feufaro.solfa.Solfa
import mg.dot.feufaro.solfa.TimeUnitObject
import mg.dot.feufaro.viewmodel.SolfaScreenModel
import org.koin.dsl.module
import org.koin.core.module.dsl.singleOf

val commonModule = module {
    singleOf(::MusicXML)
    single<FileRepository> { CommonFileRepository() }
    single { DisplayConfigManager(fileRepository = get())}
    single { SharedScreenModel() }

    single { Solfa(get(), get()) }
    single { SolfaScreenModel(get()) }
    single { MusicXML(get()) }
}