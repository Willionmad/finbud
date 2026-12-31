package app.finbud.data.database

import android.content.Context
import app.finbud.core.model.EtatBase
import app.finbud.core.model.ProblemeBase
import app.finbud.core.model.ResultatCode
import app.finbud.core.model.ResultatEmpreinte
import app.finbud.core.model.ServiceBase
import app.finbud.data.crypto.CleIllisible
import app.finbud.data.crypto.DemandeEmpreinte
import app.finbud.data.crypto.Empreinte
import app.finbud.data.crypto.EssaiCode
import app.finbud.data.crypto.Trousseau
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import javax.crypto.Cipher

/**
 * Ouverture de la base (étape 3, lots 4 et 5).
 *
 * - Premier lancement : une clé de base est tirée au hasard et rangée au niveau Appareil, puis la base est créée.
 * - Niveau Appareil : la clé sort de son enveloppe sans geste, la base s'ouvre.
 * - Niveau Coffre (code activé) : la base reste **verrouillée** jusqu'au bon code ou à l'empreinte.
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
    // Toute erreur devient un écran d'explication : l'application ne plante jamais au lancement à cause de la base.
    @Suppress("TooGenericExceptionCaught")
    override suspend fun ouvrir(): EtatBase =
        session.verrou.withLock {
            if (session.base != null) return@withLock EtatBase.Prete
            withContext(Dispatchers.IO) {
                try {
                    when {
                        trousseau.codeActive() -> {
                            EtatBase.Verrouillee(trousseau.empreinte.activee() && empreinte.disponible())
                        }

                        trousseau.cleExiste() -> {
                            ouvrirAvec(trousseau.ouvrirSansGeste())
                        }

                        fichier.exists() -> {
                            throw CleIllisible("Base présente mais aucune clé : rien n'est remplacé.")
                        }

                        else -> {
                            ouvrirAvec(trousseau.creerCleDeBase())
                        }
                    }
                } catch (e: Exception) {
                    EtatBase.Impossible(probleme(e))
                }
            }
        }

    override suspend fun deverrouillerAvecCode(chiffres: CharArray): ResultatCode =
        avecCode(chiffres) { code ->
            session.verrou.withLock {
                if (session.base != null) return@withLock ResultatCode.Juste
                withContext(Dispatchers.Default) {
                    val essai = trousseau.ouvrirAvecCode(code) // ≈ 1 s d'Argon2id, hors du fil de l'écran
                    if (essai is EssaiCode.Ouvert) ouvrirOuImpossible(essai.cleBase) else essai.versEcran()
                }
            }
        }

    override suspend fun deverrouillerAvecEmpreinte(): ResultatEmpreinte =
        when (val preparation = trousseau.empreinte.preparerOuverture()) {
            Empreinte.Preparation.Invalidee -> {
                ResultatEmpreinte.INVALIDEE
            }

            Empreinte.Preparation.NonActivee -> {
                ResultatEmpreinte.INDISPONIBLE
            }

            is Empreinte.Preparation.Prete -> {
                if (empreinte.disponible()) ouvrirParEmpreinte(preparation.outil) else ResultatEmpreinte.INDISPONIBLE
            }
        }

    /** Fenêtre d'empreinte ; l'outil autorisé par la puce sort la clé de son enveloppe. */
    private suspend fun ouvrirParEmpreinte(outil: Cipher): ResultatEmpreinte {
        val autorise = empreinte.demander(outil) ?: return ResultatEmpreinte.ANNULEE
        return session.verrou.withLock {
            val ouverte =
                session.base != null ||
                    ouvrirOuImpossible(trousseau.empreinte.terminerOuverture(autorise)) == ResultatCode.Juste
            if (ouverte) ResultatEmpreinte.ACCEPTEE else ResultatEmpreinte.INDISPONIBLE
        }
    }

    @Suppress("TooGenericExceptionCaught") // la base ne s'ouvre pas malgré la bonne clé : jamais de plantage
    private suspend fun ouvrirOuImpossible(cle: ByteArray): ResultatCode =
        try {
            if (ouvrirAvec(cle) == EtatBase.Prete) ResultatCode.Juste else ResultatCode.Impossible
        } catch (_: Exception) {
            ResultatCode.Impossible
        }

    /** Ouvre la base avec [cle] ; la clé est gardée par la session (effacée au verrouillage, lot 6). */
    private suspend fun ouvrirAvec(cle: ByteArray): EtatBase =
        withContext(Dispatchers.IO) {
            session.base = BaseChiffree.ouvrir(context, fichier, cle, horloge()).first
            session.cle = cle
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
