package mg.dot.feufaro.di

import mg.dot.feufaroo.musicXML.MusicXML
import org.koin.dsl.module
import org.koin.core.module.dsl.singleOf

val commonModule = module {
    // Déclarez FileRepository comme un singleton.
    // L'implémentation concrète (actual) sera résolue par Koin en fonction de la plateforme.
    // Pour Android, Koin injectera le Context que vous avez fourni via androidContext().
    singleOf(::MusicXML)

}