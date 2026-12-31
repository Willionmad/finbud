package app.finbud.feature.securite

import app.finbud.core.model.EtatBase
import app.finbud.core.model.EtatEssaisCode
import app.finbud.core.model.ResultatCode
import app.finbud.core.model.ResultatEmpreinte
import app.finbud.core.model.ServiceBase
import app.finbud.core.model.ServiceSecurite
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Le code et ses essais, en mémoire, avec une règle simplifiée (5 essais libres, puis 30 s) : assez pour tester
 * les écrans sans Keystore. Garde chaque tableau reçu pour vérifier qu'il a bien été effacé.
 */
class FauxCode(
    var code: String? = "123456",
) {
    var echecs = 0
    var attente: Duration = Duration.ZERO
    val recus = mutableListOf<CharArray>()

    fun essais() =
        EtatEssaisCode(
            echecs = echecs,
            attente = attente,
            essaisAvantAttente = (5 - echecs).coerceAtLeast(0),
            prochaineAttente = if (echecs + 1 >= 5) 1.minutes else Duration.ZERO,
        )

    fun essayer(chiffres: CharArray): ResultatCode {
        recus += chiffres
        val saisi = String(chiffres)
        chiffres.fill('0') // comme les vrais services
        return when {
            code == null -> {
                ResultatCode.Impossible
            }

            attente > Duration.ZERO -> {
                ResultatCode.Attendre(attente)
            }

            saisi == code -> {
                echecs = 0
                ResultatCode.Juste
            }

            else -> {
                echecs++
                if (echecs >= 5) attente = 30.seconds
                ResultatCode.Faux(echecs, attente)
            }
        }
    }
}

class FauxServiceBase(
    val faux: FauxCode = FauxCode(),
    var reponseEmpreinte: ResultatEmpreinte = ResultatEmpreinte.ANNULEE,
) : ServiceBase {
    override val etat = MutableStateFlow<EtatBase>(EtatBase.Verrouillee(empreinte = true))
    var demandesEmpreinte = 0

    override suspend fun ouvrir(): EtatBase = etat.value

    override suspend fun deverrouillerAvecCode(chiffres: CharArray): ResultatCode =
        faux.essayer(chiffres).also { if (it == ResultatCode.Juste) etat.value = EtatBase.Prete }

    override suspend fun deverrouillerAvecEmpreinte(): ResultatEmpreinte {
        demandesEmpreinte++
        if (reponseEmpreinte == ResultatEmpreinte.ACCEPTEE) etat.value = EtatBase.Prete
        return reponseEmpreinte
    }

    override suspend fun verrouiller() {
        etat.value = EtatBase.Verrouillee(empreinte = false)
    }

    override suspend fun essais(): EtatEssaisCode = faux.essais()

    override suspend fun longueurCode(): Int = faux.code?.length ?: LONGUEUR_PROPOSEE
}

class FauxServiceSecurite(
    val faux: FauxCode = FauxCode(code = null),
    var empreinte: Boolean = false,
    var capteur: Boolean = true,
    var reponseEmpreinte: ResultatEmpreinte = ResultatEmpreinte.ACCEPTEE,
) : ServiceSecurite {
    override fun codeActive() = faux.code != null

    override fun empreinteActivee() = empreinte

    override fun empreinteDisponible() = capteur

    override suspend fun essais(): EtatEssaisCode = faux.essais()

    override suspend fun longueurCode(): Int = faux.code?.length ?: LONGUEUR_PROPOSEE

    override suspend fun activerCode(chiffres: CharArray): Boolean {
        faux.recus += chiffres
        if (faux.code != null || chiffres.size !in LONGUEURS) return false
        faux.code = String(chiffres)
        chiffres.fill('0')
        return true
    }

    override suspend fun verifierCode(chiffres: CharArray): ResultatCode = faux.essayer(chiffres)

    override suspend fun changerCode(
        ancien: CharArray,
        nouveau: CharArray,
    ): ResultatCode {
        val nouveauCode = String(nouveau)
        nouveau.fill('0')
        faux.recus += nouveau
        return faux.essayer(ancien).also { if (it == ResultatCode.Juste) faux.code = nouveauCode }
    }

    override suspend fun desactiverCode(chiffres: CharArray): ResultatCode =
        faux.essayer(chiffres).also {
            if (it == ResultatCode.Juste) {
                faux.code = null
                empreinte = false
            }
        }

    override suspend fun activerEmpreinte(): ResultatEmpreinte =
        reponseEmpreinte.also { if (it == ResultatEmpreinte.ACCEPTEE) empreinte = true }

    override suspend fun desactiverEmpreinte() {
        empreinte = false
    }
}
