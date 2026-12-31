package app.finbud.data.database

import app.finbud.core.model.EtatEssaisCode
import app.finbud.core.model.ResultatCode
import app.finbud.core.model.ResultatEmpreinte
import app.finbud.core.model.ServiceSecurite
import app.finbud.data.crypto.CodeFinBud
import app.finbud.data.crypto.DemandeEmpreinte
import app.finbud.data.crypto.Trousseau
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.crypto.Cipher

/**
 * Réglages de sécurité (lot 5 ; écran 6.3 au lot 6) : code FinBud et empreinte, dans l'ordre sûr du [Trousseau].
 * Le calcul d'Argon2id (≈ 1 s) se fait hors du fil de l'écran.
 */
class ServiceSecuriteAndroid(
    private val trousseau: Trousseau,
    private val empreinte: DemandeEmpreinte,
    private val session: SessionBase,
) : ServiceSecurite {
    override fun codeActive(): Boolean = trousseau.codeActive()

    override fun empreinteActivee(): Boolean = trousseau.empreinte.activee()

    override fun empreinteDisponible(): Boolean = empreinte.disponible()

    override suspend fun essais(): EtatEssaisCode = withContext(Dispatchers.IO) { trousseau.essaisPourEcran() }

    override suspend fun longueurCode(): Int = withContext(Dispatchers.IO) { trousseau.longueurPourEcran() }

    // Toutes les opérations : verrou pris hors du fil de l'écran (revue de sécurité S1) ; disque plein ou Keystore en
    // panne → un message, jamais un plantage (S9) ; la clé de la base rendue par le trousseau est effacée par
    // versEcran (S6).
    override suspend fun activerCode(chiffres: CharArray): Boolean =
        avecCode(chiffres) { code ->
            session.sousVerrou {
                val cle = session.cle
                if (cle == null || CodeFinBud.refus(code) != null || trousseau.codeActive()) return@sousVerrou false
                sansPlantage(false) {
                    trousseau.activerCode(code, cle)
                    true
                }
            }
        }

    override suspend fun verifierCode(chiffres: CharArray): ResultatCode =
        avecCode(chiffres) { code ->
            withContext(Dispatchers.Default) {
                sansPlantage(ResultatCode.Impossible) { trousseau.ouvrirAvecCode(code).versEcran() }
            }
        }

    override suspend fun changerCode(
        ancien: CharArray,
        nouveau: CharArray,
    ): ResultatCode =
        avecCode(ancien) { a ->
            avecCode(nouveau) { n ->
                if (CodeFinBud.refus(n) != null) return@avecCode ResultatCode.Impossible
                withContext(Dispatchers.Default) {
                    sansPlantage(ResultatCode.Impossible) { trousseau.changerCode(a, n).versEcran() }
                }
            }
        }

    override suspend fun desactiverCode(chiffres: CharArray): ResultatCode =
        avecCode(chiffres) { code ->
            withContext(Dispatchers.Default) {
                sansPlantage(ResultatCode.Impossible) { trousseau.desactiverCode(code).versEcran() }
            }
        }

    /**
     * La clé de la base est relue **après** la fenêtre d'empreinte, en tenant le verrou (revue de sécurité S7) : si
     * FinBud s'est verrouillé pendant la fenêtre, rien n'est activé (la clé, effacée, ne vaut plus rien).
     */
    override suspend fun activerEmpreinte(): ResultatEmpreinte {
        val possible = session.cle != null && trousseau.codeActive() && empreinte.disponible()
        val outil =
            if (possible) {
                sansPlantage(null) { withContext(Dispatchers.IO) { trousseau.empreinte.preparerActivation() } }
            } else {
                null
            }
        val autorise = outil?.let { empreinte.demander(it) }
        return when {
            outil == null -> ResultatEmpreinte.INDISPONIBLE
            autorise == null -> ResultatEmpreinte.ANNULEE
            else -> session.terminerActivationEmpreinte(trousseau, autorise)
        }
    }

    override suspend fun desactiverEmpreinte() = withContext(Dispatchers.IO) { trousseau.empreinte.desactiver() }
}

/** Fin de l'activation de l'empreinte, en tenant le verrou ; la clé de la base est relue maintenant (S7). */
private suspend fun SessionBase.terminerActivationEmpreinte(
    trousseau: Trousseau,
    autorise: Cipher,
): ResultatEmpreinte =
    sousVerrou {
        val actuelle = cle
        if (actuelle == null) {
            trousseau.empreinte.desactiver() // verrouillé pendant la fenêtre : clé du Keystore créée pour rien
            ResultatEmpreinte.INDISPONIBLE
        } else {
            sansPlantage(ResultatEmpreinte.INDISPONIBLE) {
                trousseau.empreinte.terminerActivation(autorise, actuelle)
                ResultatEmpreinte.ACCEPTEE
            }
        }
    }
