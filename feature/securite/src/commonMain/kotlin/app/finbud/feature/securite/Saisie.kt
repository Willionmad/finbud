package app.finbud.feature.securite

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import app.finbud.core.model.EtatEssaisCode
import app.finbud.core.model.ResultatCode

/** Le plus grand chiffre du pavé. */
private const val CHIFFRE_MAX = 9

/** Longueur proposée pour un nouveau code (V2_24 B.2 : 6 chiffres présélectionnés, 4 possibles). */
const val LONGUEUR_PROPOSEE = 6

/** Les deux longueurs possibles, dans l'ordre du sélecteur (« 4 chiffres · 6 chiffres »). */
val LONGUEURS = listOf(4, LONGUEUR_PROPOSEE)

/** À partir de combien de codes faux on prévient « il vous reste N essais » (journal, 6.3b). */
private const val PREVENIR_APRES = 3

/**
 * Les chiffres en cours de saisie, gardés dans un **tableau effaçable**, jamais dans un texte `String` (DA-008).
 * L'écran ne voit que leur nombre ([nombre]), pour dessiner les points.
 */
class Saisie(
    longueur: Int = LONGUEUR_PROPOSEE,
) {
    private val chiffres = CharArray(LONGUEUR_PROPOSEE)

    /** Nombre de chiffres attendus (4 ou 6). Changer la longueur vide la saisie. */
    var longueur by mutableIntStateOf(longueur)
        private set

    var nombre by mutableIntStateOf(0)
        private set

    val complete: Boolean get() = nombre == longueur

    fun changerLongueur(nouvelle: Int) {
        require(nouvelle in LONGUEURS) { "Longueur impossible : $nouvelle" }
        vider()
        longueur = nouvelle
    }

    /** Ajoute un chiffre ; vrai quand le code est complet. Sans effet une fois complet. */
    fun ajouter(chiffre: Int): Boolean {
        require(chiffre in 0..CHIFFRE_MAX) { "Un seul chiffre à la fois." }
        if (!complete) chiffres[nombre++] = '0' + chiffre
        return complete
    }

    fun retirer() {
        if (nombre > 0) chiffres[--nombre] = '0'
    }

    /** Le code saisi (copie à effacer par celui qui le reçoit) ; la saisie est vidée. */
    fun prendre(): CharArray = chiffres.copyOf(nombre).also { vider() }

    fun vider() {
        chiffres.fill('0')
        nombre = 0
    }
}

/** Ce que l'écran doit dire après un essai ; les textes eux-mêmes sont dans les ressources. */
sealed interface MessageCode {
    data object Incorrect : MessageCode

    /** Dès le 3e code faux : « il vous reste N essais avant une attente ». */
    data class IncorrectRestants(
        val essais: Int,
    ) : MessageCode

    /** Les deux saisies du nouveau code diffèrent. */
    data object Discordants : MessageCode

    /** Le code ne peut pas être vérifié sur ce téléphone (rien n'est effacé). */
    data object Impossible : MessageCode

    /** Une empreinte a été ajoutée au téléphone : l'empreinte FinBud est désactivée, le code est demandé. */
    data object EmpreinteInvalidee : MessageCode
}

/** Message à afficher après [resultat], d'après l'état des essais qui suit (DA-008, maquettes F10 et L1). */
fun messageApres(
    resultat: ResultatCode,
    essais: EtatEssaisCode,
): MessageCode? =
    when (resultat) {
        ResultatCode.Juste, is ResultatCode.Attendre -> {
            null
        }

        // Pendant une attente, le compte à rebours prend la place du message.
        is ResultatCode.Faux -> {
            if (essais.echecs >= PREVENIR_APRES && essais.essaisAvantAttente > 0) {
                MessageCode.IncorrectRestants(essais.essaisAvantAttente)
            } else {
                MessageCode.Incorrect
            }
        }

        ResultatCode.Impossible -> {
            MessageCode.Impossible
        }
    }
