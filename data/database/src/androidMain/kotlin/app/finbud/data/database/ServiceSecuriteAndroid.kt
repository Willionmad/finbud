package app.finbud.data.database

import app.finbud.core.model.EtatEssaisCode
import app.finbud.core.model.ResultatCode
import app.finbud.core.model.ResultatEmpreinte
import app.finbud.core.model.ServiceSecurite
import app.finbud.data.crypto.CodeFinBud
import app.finbud.data.crypto.DemandeEmpreinte
import app.finbud.data.crypto.EssaiCode
import app.finbud.data.crypto.Trousseau
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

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

    override suspend fun activerCode(chiffres: CharArray): Boolean =
        avecCode(chiffres) { code ->
            session.verrou.withLock {
                val cle = session.cle
                if (cle == null || CodeFinBud.refus(code) != null || trousseau.codeActive()) return@withLock false
                withContext(Dispatchers.Default) { trousseau.activerCode(code, cle) }
                true
            }
        }

    override suspend fun verifierCode(chiffres: CharArray): ResultatCode =
        avecCode(chiffres) { code ->
            withContext(Dispatchers.Default) {
                trousseau.ouvrirAvecCode(code).also { if (it is EssaiCode.Ouvert) it.cleBase.fill(0) }.versEcran()
            }
        }

    override suspend fun changerCode(
        ancien: CharArray,
        nouveau: CharArray,
    ): ResultatCode =
        avecCode(ancien) { a ->
            avecCode(nouveau) { n ->
                if (CodeFinBud.refus(n) != null) return@avecCode ResultatCode.Impossible
                withContext(Dispatchers.Default) { trousseau.changerCode(a, n).versEcran() }
            }
        }

    override suspend fun desactiverCode(chiffres: CharArray): ResultatCode =
        avecCode(chiffres) { code -> withContext(Dispatchers.Default) { trousseau.desactiverCode(code).versEcran() } }

    override suspend fun activerEmpreinte(): ResultatEmpreinte {
        val cle = session.cle
        if (cle == null || !trousseau.codeActive() || !empreinte.disponible()) return ResultatEmpreinte.INDISPONIBLE
        val autorise = empreinte.demander(trousseau.empreinte.preparerActivation())
        if (autorise != null) trousseau.empreinte.terminerActivation(autorise, cle)
        return if (autorise != null) ResultatEmpreinte.ACCEPTEE else ResultatEmpreinte.ANNULEE
    }

    override suspend fun desactiverEmpreinte() = trousseau.empreinte.desactiver()
}
