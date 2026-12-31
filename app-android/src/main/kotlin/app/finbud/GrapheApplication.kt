package app.finbud

import android.content.Context
import app.finbud.core.model.DepotReglages
import app.finbud.core.model.ServiceBase
import app.finbud.core.model.ServiceLangue
import app.finbud.data.crypto.TrousseauKeystore
import app.finbud.data.database.ServiceBaseAndroid
import app.finbud.data.settings.FICHIER_REGLAGES
import app.finbud.data.settings.creerDepotReglages
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import java.io.File

/** Informations sur la version installée (affichées dans le Profil, plus tard dans 6.15b). */
data class InfosApplication(
    val version: String,
)

/** Dossier privé de FinBud sur le téléphone (fourni par Android au lancement). */
data class DossierApplication(
    val chemin: String,
)

/**
 * Le « graphe » de FinBud (injection de dépendances avec Metro, V2_24 C.6) : la liste de ce que
 * l'application sait fabriquer. Metro le vérifie à la COMPILATION : un élément manquant = construction rouge,
 * jamais une erreur découverte sur le téléphone.
 */
@DependencyGraph(AppScope::class)
interface GrapheApplication {
    val infos: InfosApplication
    val reglages: DepotReglages
    val langue: ServiceLangue
    val base: ServiceBase

    @Provides
    fun fournirInfos(): InfosApplication = InfosApplication(version = BuildConfig.VERSION_NAME)

    /** Un seul dépôt pour tout FinBud : deux lecteurs du même fichier de réglages sont interdits (DA-025). */
    @SingleIn(AppScope::class)
    @Provides
    fun fournirReglages(dossier: DossierApplication): DepotReglages =
        creerDepotReglages(File(dossier.chemin, "datastore/$FICHIER_REGLAGES").absolutePath)

    @Provides
    fun fournirLangue(): ServiceLangue = ServiceLangueAndroid()

    /**
     * Une seule base pour tout FinBud, ouverte au lancement (étape 3, lot 4). La clé de la base est rangée dans
     * le dossier privé « sans sauvegarde » d'Android, emballée par une clé du Keystore (niveau Appareil).
     */
    @SingleIn(AppScope::class)
    @Provides
    fun fournirBase(contexte: Context): ServiceBase =
        ServiceBaseAndroid(contexte, TrousseauKeystore(File(contexte.noBackupFilesDir, "cles")))

    @DependencyGraph.Factory
    fun interface Fabrique {
        fun creer(
            @Provides dossier: DossierApplication,
            @Provides contexte: Context,
        ): GrapheApplication
    }
}
