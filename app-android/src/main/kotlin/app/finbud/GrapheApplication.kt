package app.finbud

import android.content.Context
import app.finbud.core.model.DepotReglages
import app.finbud.core.model.ServiceBase
import app.finbud.core.model.ServiceLangue
import app.finbud.core.model.ServiceSecurite
import app.finbud.data.crypto.FenetreEmpreinte
import app.finbud.data.crypto.HorlogeAndroid
import app.finbud.data.crypto.TextesEmpreinte
import app.finbud.data.crypto.Trousseau
import app.finbud.data.database.ServiceBaseAndroid
import app.finbud.data.database.ServiceSecuriteAndroid
import app.finbud.data.database.SessionBase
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
    val securite: ServiceSecurite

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
     * Le trousseau des clés (lots 4 et 5) : rangé dans le dossier privé « sans sauvegarde » d'Android, chaque
     * enveloppe emballée par une clé du Keystore. Essais du code comptés avec l'horloge qui ne recule jamais (DA-032).
     */
    @SingleIn(AppScope::class)
    @Provides
    fun fournirTrousseau(contexte: Context): Trousseau =
        Trousseau(File(contexte.noBackupFilesDir, "cles"), horloge = HorlogeAndroid(contexte.contentResolver))

    /** Une seule session : la base ouverte et sa clé, partagées par l'ouverture et les réglages de sécurité. */
    @SingleIn(AppScope::class)
    @Provides
    fun fournirSession(): SessionBase = SessionBase()

    /** Fenêtre d'empreinte d'Android (DA-001), textes pris dans les ressources traduites. */
    @SingleIn(AppScope::class)
    @Provides
    fun fournirEmpreinte(contexte: Context): FenetreEmpreinte =
        FenetreEmpreinte(contexte) {
            TextesEmpreinte(
                titre = contexte.getString(R.string.empreinte_titre),
                sousTitre = contexte.getString(R.string.empreinte_sous_titre),
                annuler = contexte.getString(R.string.empreinte_annuler),
            )
        }

    /** Une seule base pour tout FinBud, ouverte au lancement (lot 4), verrouillée si le code est activé (lot 5). */
    @SingleIn(AppScope::class)
    @Provides
    fun fournirBase(
        contexte: Context,
        trousseau: Trousseau,
        empreinte: FenetreEmpreinte,
        session: SessionBase,
    ): ServiceBase = ServiceBaseAndroid(contexte, trousseau, empreinte, session)

    @SingleIn(AppScope::class)
    @Provides
    fun fournirSecurite(
        trousseau: Trousseau,
        empreinte: FenetreEmpreinte,
        session: SessionBase,
    ): ServiceSecurite = ServiceSecuriteAndroid(trousseau, empreinte, session)

    @DependencyGraph.Factory
    fun interface Fabrique {
        fun creer(
            @Provides dossier: DossierApplication,
            @Provides contexte: Context,
        ): GrapheApplication
    }
}
