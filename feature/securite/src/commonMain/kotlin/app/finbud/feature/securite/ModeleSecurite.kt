package app.finbud.feature.securite

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.finbud.core.model.EtatEssaisCode
import app.finbud.core.model.ResultatCode
import app.finbud.core.model.ResultatEmpreinte
import app.finbud.core.model.ServiceSecurite
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.time.Duration

/** Les étapes de la feuille de saisie du code (maquette F10). */
enum class EtapeCode {
    /** Nouveau code (choix de la longueur, 6 proposés). */
    NOUVEAU,

    /** Le nouveau code une seconde fois. */
    CONFIRMER,

    /** « Modifier mon code » : le code actuel d'abord. */
    ANCIEN,

    /** Retirer le code : le code actuel est exigé. */
    DESACTIVER,
}

/** La feuille ouverte par-dessus l'écran 6.3. */
sealed interface FeuilleSecurite {
    /** « Avant de choisir votre code » (US-SEC-06). */
    data object Avertissement : FeuilleSecurite

    data class Code(
        val etape: EtapeCode,
    ) : FeuilleSecurite
}

/** Petite annonce affichée quelques secondes après une action réussie. */
enum class Annonce { CODE_ENREGISTRE, CODE_MODIFIE, CODE_DESACTIVE, EMPREINTE_ACTIVEE }

/**
 * Logique de l'écran 6.3 « Sécurité » (maquette F10), sans dessin : testable sur le PC.
 *
 * - **Activer** : feuille d'avertissement, puis nouveau code et confirmation.
 * - **Modifier** : code actuel (vérifié tout de suite, essais limités), puis nouveau code et confirmation.
 * - **Désactiver** : code actuel exigé.
 * - **Biométrie** : seulement avec un code ; fenêtre d'Android.
 * Les chiffres ne quittent jamais leurs tableaux effaçables ; tout est effacé à la fermeture de la feuille.
 */
@Suppress("TooManyFunctions") // une fonction par geste de l'écran : découper cacherait le parcours
class ModeleSecurite(
    private val service: ServiceSecurite,
    private val portee: CoroutineScope,
) {
    val saisie = Saisie()

    /** Le nouveau code pendant la confirmation, et le code actuel pendant une modification. */
    private var premier: CharArray? = null
    private var ancien: CharArray? = null

    var codeActive by mutableStateOf(service.codeActive())
        private set

    var longueurCode by mutableStateOf(LONGUEUR_PROPOSEE)
        private set

    var empreinteActivee by mutableStateOf(service.empreinteActivee())
        private set

    var empreinteDisponible by mutableStateOf(service.empreinteDisponible())
        private set

    var feuille by mutableStateOf<FeuilleSecurite?>(null)
        private set

    var essais by mutableStateOf(EtatEssaisCode.AUCUN)
        private set

    var message by mutableStateOf<MessageCode?>(null)
        private set

    var occupe by mutableStateOf(false)
        private set

    var annonce by mutableStateOf<Annonce?>(null)
        private set

    /** Pendant une attente, le code actuel ne peut pas être saisi (le nouveau code, si). */
    val paveActif: Boolean
        get() {
            val etape = (feuille as? FeuilleSecurite.Code)?.etape
            val exigeLeCode = etape == EtapeCode.ANCIEN || etape == EtapeCode.DESACTIVER
            return !occupe && !(exigeLeCode && essais.attente > Duration.ZERO)
        }

    /** Relit l'état (au retour sur l'écran, après une fenêtre d'empreinte). */
    suspend fun actualiser() {
        codeActive = service.codeActive()
        empreinteActivee = service.empreinteActivee()
        empreinteDisponible = service.empreinteDisponible()
        if (codeActive) longueurCode = service.longueurCode()
        essais = service.essais()
    }

    /** Interrupteur « Code de sécurité ». */
    fun basculerCode() {
        if (codeActive) ouvrir(EtapeCode.DESACTIVER) else feuille = FeuilleSecurite.Avertissement
    }

    /** « J'ai compris, choisir mon code ». */
    fun choisirCode() = ouvrir(EtapeCode.NOUVEAU)

    fun modifierCode() = ouvrir(EtapeCode.ANCIEN)

    fun choisirLongueur(longueur: Int) {
        if ((feuille as? FeuilleSecurite.Code)?.etape == EtapeCode.NOUVEAU) saisie.changerLongueur(longueur)
    }

    fun chiffre(chiffre: Int) {
        val etape = (feuille as? FeuilleSecurite.Code)?.etape ?: return
        if (!paveActif) return
        message = null
        if (saisie.ajouter(chiffre)) terminer(etape)
    }

    fun effacer() {
        if (paveActif) saisie.retirer()
    }

    /** Relit les essais pendant une attente (compte à rebours). */
    suspend fun rafraichirEssais() {
        essais = service.essais()
    }

    /** Ferme la feuille : saisies effacées. */
    fun fermer() {
        feuille = null
        message = null
        oublier()
    }

    fun annonceVue() {
        annonce = null
    }

    /** Interrupteur « Biométrie ». */
    fun basculerEmpreinte() {
        if (!codeActive || occupe) return
        occupe = true
        portee.launch {
            try {
                if (empreinteActivee) {
                    service.desactiverEmpreinte()
                } else if (service.activerEmpreinte() == ResultatEmpreinte.ACCEPTEE) {
                    annonce = Annonce.EMPREINTE_ACTIVEE
                }
                actualiser()
            } finally {
                occupe = false
            }
        }
    }

    private fun ouvrir(etape: EtapeCode) {
        oublier()
        message = null
        saisie.changerLongueur(if (etape == EtapeCode.NOUVEAU) LONGUEUR_PROPOSEE else longueurCode)
        feuille = FeuilleSecurite.Code(etape)
        if (etape == EtapeCode.ANCIEN || etape == EtapeCode.DESACTIVER) portee.launch { essais = service.essais() }
    }

    private fun terminer(etape: EtapeCode) {
        val code = saisie.prendre()
        when (etape) {
            EtapeCode.NOUVEAU -> {
                premier = code
                feuille = FeuilleSecurite.Code(EtapeCode.CONFIRMER)
                saisie.changerLongueur(code.size)
            }

            EtapeCode.CONFIRMER -> {
                confirmer(code)
            }

            EtapeCode.ANCIEN -> {
                verifier(code) { ancien = it.copyOf() }
            }

            EtapeCode.DESACTIVER -> {
                lancer {
                    service.desactiverCode(code).also { if (it == ResultatCode.Juste) reussi(Annonce.CODE_DESACTIVE) }
                }
            }
        }
    }

    private fun confirmer(code: CharArray) {
        val attendu = premier
        if (attendu == null || !attendu.contentEquals(code)) {
            code.fill('0')
            premier?.fill('0')
            premier = null
            message = MessageCode.Discordants
            feuille = FeuilleSecurite.Code(EtapeCode.NOUVEAU)
            saisie.changerLongueur(attendu?.size ?: LONGUEUR_PROPOSEE)
            return
        }
        val avant = ancien
        if (avant == null) {
            occupe = true
            portee.launch {
                try {
                    if (service.activerCode(code)) reussi(Annonce.CODE_ENREGISTRE) else message = MessageCode.Impossible
                } finally {
                    code.fill('0')
                    occupe = false
                }
            }
        } else {
            lancer {
                service.changerCode(avant.copyOf(), code).also {
                    if (it == ResultatCode.Juste) {
                        reussi(Annonce.CODE_MODIFIE)
                    } else {
                        // Le code actuel n'est plus accepté (attente, enveloppe abîmée) : on repart du code actuel.
                        oublier()
                        feuille = FeuilleSecurite.Code(EtapeCode.ANCIEN)
                        saisie.changerLongueur(longueurCode)
                    }
                }
            }
        }
    }

    /** Vérifie le code actuel ; juste → [suite] (avec le code) puis nouveau code. */
    private fun verifier(
        code: CharArray,
        suite: (CharArray) -> Unit,
    ) {
        val copie = code.copyOf()
        lancer {
            service.verifierCode(code).also {
                if (it == ResultatCode.Juste) {
                    suite(copie)
                    feuille = FeuilleSecurite.Code(EtapeCode.NOUVEAU)
                    saisie.changerLongueur(LONGUEUR_PROPOSEE)
                }
                copie.fill('0')
            }
        }
    }

    /** Lance une vérification (≈ 1 s), puis relit les essais et choisit le message. */
    private fun lancer(action: suspend () -> ResultatCode) {
        occupe = true
        portee.launch {
            try {
                val resultat = action()
                essais = service.essais()
                if (feuille != null) message = messageApres(resultat, essais)
            } finally {
                occupe = false
            }
        }
    }

    private suspend fun reussi(quoi: Annonce) {
        feuille = null
        oublier()
        annonce = quoi
        actualiser()
    }

    private fun oublier() {
        saisie.vider()
        premier?.fill('0')
        premier = null
        ancien?.fill('0')
        ancien = null
    }
}
