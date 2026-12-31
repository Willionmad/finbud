package app.finbud.feature.securite

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.finbud.core.model.EtatEssaisCode
import app.finbud.core.model.ResultatEmpreinte
import app.finbud.core.model.ServiceBase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.time.Duration

/**
 * Logique de l'écran 6.3b « Déverrouiller FinBud » (maquette L1), sans dessin : testable sur le PC.
 *
 * - Code complet → vérification (≈ 1 s), le pavé est bloqué pendant ce temps.
 * - Codes faux : « Code incorrect », puis dès le 3e « il vous reste N essais » ; après 5, compte à rebours et pavé
 *   grisé. **Rien n'est jamais effacé** (DA-008).
 * - Empreinte : touche en bas à gauche du pavé, si elle est activée et disponible.
 * Code juste ou empreinte reconnue : le service passe à « Prête », la coque affiche l'accueil.
 */
class ModeleDeverrouillage(
    private val service: ServiceBase,
    private val portee: CoroutineScope,
    empreinte: Boolean,
) {
    val saisie = Saisie()

    var essais by mutableStateOf(EtatEssaisCode.AUCUN)
        private set

    var message by mutableStateOf<MessageCode?>(null)
        private set

    /** Vérification en cours (code ou fenêtre d'empreinte) : le pavé ne répond pas. */
    var occupe by mutableStateOf(false)
        private set

    /** Touche d'empreinte affichée. */
    var empreinte by mutableStateOf(empreinte)
        private set

    val enAttente: Boolean get() = essais.attente > Duration.ZERO

    val paveActif: Boolean get() = !occupe && !enAttente

    /** Longueur du code et état des essais (compteur gardé après fermeture de l'application). */
    suspend fun charger() {
        saisie.changerLongueur(service.longueurCode())
        essais = service.essais()
    }

    /** Relit les essais : appelé chaque seconde pendant une attente, pour le compte à rebours. */
    suspend fun rafraichir() {
        essais = service.essais()
    }

    fun chiffre(chiffre: Int) {
        if (!paveActif) return
        message = null
        if (saisie.ajouter(chiffre)) {
            val code = saisie.prendre()
            occupe = true
            portee.launch {
                try {
                    val resultat = service.deverrouillerAvecCode(code) // efface le tableau
                    essais = service.essais()
                    message = messageApres(resultat, essais)
                } finally {
                    code.fill('0')
                    occupe = false
                }
            }
        }
    }

    fun effacer() {
        if (paveActif) saisie.retirer()
    }

    /** Fenêtre d'empreinte d'Android. Annulée : rien ne change, le code reste possible. */
    fun demanderEmpreinte() {
        if (!paveActif || !empreinte) return
        occupe = true
        portee.launch {
            try {
                when (service.deverrouillerAvecEmpreinte()) {
                    ResultatEmpreinte.INVALIDEE -> {
                        empreinte = false
                        message = MessageCode.EmpreinteInvalidee
                    }

                    ResultatEmpreinte.INDISPONIBLE -> {
                        empreinte = false
                    }

                    ResultatEmpreinte.ACCEPTEE, ResultatEmpreinte.ANNULEE -> {
                        Unit
                    }
                }
            } finally {
                occupe = false
            }
        }
    }

    /** L'écran disparaît : rien ne reste en mémoire. */
    fun oublier() = saisie.vider()
}
