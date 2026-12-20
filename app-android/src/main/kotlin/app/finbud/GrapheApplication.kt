package app.finbud

import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides

/** Informations sur la version installée (affichées sur l'écran provisoire, plus tard dans 6.15b). */
data class InfosApplication(
    val version: String,
)

/**
 * Le « graphe » de FinBud (injection de dépendances avec Metro, V2_24 C.6) : la liste de ce que
 * l'application sait fabriquer. Metro le vérifie à la COMPILATION : un élément manquant = construction rouge,
 * jamais une erreur découverte sur le téléphone.
 */
@DependencyGraph
interface GrapheApplication {
    val infos: InfosApplication

    @Provides
    fun fournirInfos(): InfosApplication = InfosApplication(version = BuildConfig.VERSION_NAME)
}
