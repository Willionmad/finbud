package app.finbud.data.database

import android.content.Context
import app.finbud.core.model.EtatBase
import app.finbud.core.model.ProblemeBase
import app.finbud.core.model.ServiceBase
import app.finbud.data.crypto.CleIllisible
import app.finbud.data.crypto.TrousseauAppareil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Ouverture de la base au niveau Appareil (étape 3, lot 4).
 *
 * - Premier lancement : une clé de base est tirée au hasard et rangée par le trousseau, puis la base est créée.
 * - Lancements suivants : la clé est sortie de son enveloppe, puis la base est ouverte (et mise à niveau si besoin).
 * - En cas de problème, **rien n'est effacé** : l'écran propose de réessayer (l'effacement viendra plus tard).
 *   En particulier, une base présente sans clé lisible n'est jamais remplacée par une base neuve.
 */
class ServiceBaseAndroid(
    private val context: Context,
    private val trousseau: TrousseauAppareil,
    private val fichier: File = context.getDatabasePath(BaseChiffree.NOM_FICHIER),
    private val horloge: () -> Long = System::currentTimeMillis,
) : ServiceBase {
    private val verrou = Mutex()
    private var base: FinBudBase? = null

    /** La base ouverte (null tant qu'elle ne l'est pas). Pour les futurs dépôts de données. */
    val ouverte: FinBudBase? get() = base

    // Toute erreur devient un écran d'explication : l'application ne plante jamais au lancement à cause de la base.
    @Suppress("TooGenericExceptionCaught")
    override suspend fun ouvrir(): EtatBase =
        verrou.withLock {
            if (base != null) return@withLock EtatBase.Prete
            withContext(Dispatchers.IO) {
                try {
                    val cle = cleDeLaBase()
                    try {
                        base = BaseChiffree.ouvrir(context, fichier, cle, horloge()).first
                    } finally {
                        cle.fill(0) // la clé ne reste pas en mémoire plus que nécessaire
                    }
                    EtatBase.Prete
                } catch (e: Exception) {
                    EtatBase.Impossible(probleme(e))
                }
            }
        }

    private fun cleDeLaBase(): ByteArray =
        when {
            trousseau.cleExiste() -> trousseau.ouvrirCleDeBase()
            fichier.exists() -> throw CleIllisible("Base présente mais aucune clé : rien n'est remplacé.")
            else -> trousseau.creerCleDeBase()
        }

    internal companion object {
        fun probleme(e: Exception): ProblemeBase =
            when (e) {
                is CleIllisible -> ProblemeBase.CLE_ILLISIBLE
                is BaseTropRecente -> ProblemeBase.BASE_TROP_RECENTE
                is PlaceInsuffisante -> ProblemeBase.PLACE_INSUFFISANTE
                is MiseANiveauImpossible -> ProblemeBase.MISE_A_NIVEAU_IMPOSSIBLE
                else -> ProblemeBase.INCONNU
            }
    }
}
