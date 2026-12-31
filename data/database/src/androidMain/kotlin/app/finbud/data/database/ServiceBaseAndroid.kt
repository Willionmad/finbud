package app.finbud.data.database

import android.content.Context
import app.finbud.core.model.EtatBase
import app.finbud.core.model.EtatEssaisCode
import app.finbud.core.model.ProblemeBase
import app.finbud.core.model.ResultatCode
import app.finbud.core.model.ResultatEmpreinte
import app.finbud.core.model.ServiceBase
import app.finbud.data.crypto.CleIllisible
import app.finbud.data.crypto.DemandeEmpreinte
import app.finbud.data.crypto.Empreinte
import app.finbud.data.crypto.EssaiCode
import app.finbud.data.crypto.Trousseau
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import javax.crypto.Cipher

/**
 * Ouverture de la base (étape 3, lots 4 à 6).
 *
 * - Premier lancement : une clé de base est tirée au hasard et rangée au niveau Appareil, puis la base est créée.
 * - Niveau Appareil : la clé sort de son enveloppe sans geste, la base s'ouvre.
 * - Niveau Coffre (code activé) : la base reste **verrouillée** jusqu'au bon code ou à l'empreinte ; elle se
 *   verrouille de nouveau après le délai choisi (DA-031), clé effacée de la mémoire.
 * - En cas de problème, **rien n'est effacé** ; une base présente sans clé lisible n'est jamais remplacée.
 */
class ServiceBaseAndroid(
    private val context: Context,
    private val trousseau: Trousseau,
    private val empreinte: DemandeEmpreinte,
    private val session: SessionBase = SessionBase(),
    private val fichier: File = context.getDatabasePath(BaseChiffree.NOM_FICHIER),
    private val horloge: () -> Long = System::currentTimeMillis,
) : ServiceBase {
    private val etatInterne = MutableStateFlow<EtatBase>(EtatBase.EnCours)

    override val etat: StateFlow<EtatBase> = etatInterne.asStateFlow()

    // Toute erreur devient un écran d'explication : l'application ne plante jamais au lancement à cause de la base.
    // Le verrou est toujours pris hors du fil de l'écran (SessionBase.sousVerrou, revue de sécurité S1).
    @Suppress("TooGenericExceptionCaught")
    override suspend fun ouvrir(): EtatBase =
        session
            .sousVerrou {
                if (session.base != null) return@sousVerrou EtatBase.Prete
                withContext(Dispatchers.IO) {
                    try {
                        when {
                            trousseau.codeActive() -> verrouillee()
                            trousseau.cleExiste() -> ouvrirAvec(trousseau.ouvrirSansGeste())
                            fichier.exists() -> throw CleIllisible("Base présente sans clé : rien n'est remplacé.")
                            else -> ouvrirAvec(trousseau.creerCleDeBase())
                        }
                    } catch (e: CancellationException) {
                        throw e // écran fermé pendant l'ouverture : ce n'est pas une panne (revue S13)
                    } catch (e: Exception) {
                        EtatBase.Impossible(probleme(e))
                    }
                }
            }.also { etatInterne.value = it }

    override suspend fun deverrouillerAvecCode(chiffres: CharArray): ResultatCode =
        avecCode(chiffres) { code ->
            session.sousVerrou {
                if (session.base != null) return@sousVerrou ResultatCode.Juste
                // Disque plein, Keystore en panne : un message plutôt qu'un plantage (revue S9).
                sansPlantage(ResultatCode.Impossible) {
                    val essai = trousseau.ouvrirAvecCode(code) // ≈ 1 s d'Argon2id, hors du fil de l'écran
                    if (essai is EssaiCode.Ouvert) ouvrirOuImpossible(essai.cleBase) else essai.versEcran()
                }
            }
        }.also { if (it == ResultatCode.Juste) etatInterne.value = EtatBase.Prete }

    override suspend fun deverrouillerAvecEmpreinte(): ResultatEmpreinte {
        val resultat =
            when (val preparation = withContext(Dispatchers.IO) { trousseau.empreinte.preparerOuverture() }) {
                Empreinte.Preparation.Invalidee -> {
                    ResultatEmpreinte.INVALIDEE
                }

                Empreinte.Preparation.NonActivee -> {
                    ResultatEmpreinte.INDISPONIBLE
                }

                is Empreinte.Preparation.Prete -> {
                    if (empreinte.disponible()) {
                        ouvrirParEmpreinte(
                            preparation.outil,
                        )
                    } else {
                        ResultatEmpreinte.INDISPONIBLE
                    }
                }
            }
        when (resultat) {
            ResultatEmpreinte.ACCEPTEE -> etatInterne.value = EtatBase.Prete

            // Nouvelle empreinte ajoutée au téléphone : le bouton d'empreinte disparaît, le code est redemandé.
            ResultatEmpreinte.INVALIDEE -> etatInterne.value = EtatBase.Verrouillee(empreinte = false)

            else -> Unit
        }
        return resultat
    }

    override suspend fun verrouiller() {
        session.sousVerrou {
            if (session.base == null || !trousseau.codeActive()) return@sousVerrou
            withContext(Dispatchers.IO) { session.fermer() }
            etatInterne.value = verrouillee()
        }
    }

    override suspend fun essais(): EtatEssaisCode = withContext(Dispatchers.IO) { trousseau.essaisPourEcran() }

    override suspend fun longueurCode(): Int = withContext(Dispatchers.IO) { trousseau.longueurPourEcran() }

    private fun verrouillee() = EtatBase.Verrouillee(trousseau.empreinte.activee() && empreinte.disponible())

    /**
     * Fenêtre d'empreinte ; l'outil autorisé par la puce sort la clé de son enveloppe. Enveloppe abîmée ou panne :
     * l'empreinte est mise de côté, le code reste possible (revue de sécurité S4).
     */
    private suspend fun ouvrirParEmpreinte(outil: Cipher): ResultatEmpreinte {
        val autorise = empreinte.demander(outil) ?: return ResultatEmpreinte.ANNULEE
        return session.sousVerrou {
            if (session.base != null) return@sousVerrou ResultatEmpreinte.ACCEPTEE
            val cle = trousseau.empreinte.terminerOuverture(autorise)
            val ouverte = cle != null && ouvrirOuImpossible(cle) == ResultatCode.Juste
            if (ouverte) ResultatEmpreinte.ACCEPTEE else ResultatEmpreinte.INDISPONIBLE
        }
    }

    @Suppress("TooGenericExceptionCaught") // la base ne s'ouvre pas malgré la bonne clé : jamais de plantage
    private suspend fun ouvrirOuImpossible(cle: ByteArray): ResultatCode =
        try {
            if (ouvrirAvec(cle) == EtatBase.Prete) ResultatCode.Juste else ResultatCode.Impossible
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            ResultatCode.Impossible // la clé et sa forme pour SQLCipher sont déjà effacées par ouvrirAvec
        }

    /**
     * Ouvre la base avec [cle] ; la session garde la clé et sa forme donnée à SQLCipher (effacées au verrouillage).
     * Échec : les deux sont **effacées** avant de laisser passer l'erreur (revue de sécurité S6).
     */
    private suspend fun ouvrirAvec(cle: ByteArray): EtatBase =
        withContext(Dispatchers.IO) {
            var brute: ByteArray? = null
            var ouverte = false
            try {
                val (base, _) = BaseChiffree.ouvrir(context, fichier, cle, horloge(), garderCleBrute = { brute = it })
                session.base = base
                ouverte = true
            } finally {
                if (!ouverte) {
                    cle.fill(0)
                    brute?.fill(0)
                }
            }
            session.cle = cle
            session.cleBrute = brute
            EtatBase.Prete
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
