package mg.dot.feufaro.di

import org.koin.dsl.module

val commonModule = module {
    // Déclarez FileRepository comme un singleton.
    // L'implémentation concrète (actual) sera résolue par Koin en fonction de la plateforme.
    // Pour Android, Koin injectera le Context que vous avez fourni via androidContext().

}