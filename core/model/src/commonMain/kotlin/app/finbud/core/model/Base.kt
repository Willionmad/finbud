package app.finbud.core.model

import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Duration

/** Pourquoi la base de données ne peut pas être ouverte au lancement (étape 3, lot 4). */
enum class ProblemeBase {
    /** La clé de la base ne peut pas être lue (clé du Keystore disparue, enveloppe abîmée…). */
    CLE_ILLISIBLE,

    /** La base vient d'une version plus récente de FinBud : il faut mettre l'application à jour. */
    BASE_TROP_RECENTE,

    /** Pas assez de place sur le téléphone pour faire la copie de sécurité avant la mise à niveau. */
    PLACE_INSUFFISANTE,

    /** La mise à niveau a échoué ; la base a été remise exactement comme avant. */
    MISE_A_NIVEAU_IMPOSSIBLE,

    /** Autre erreur inattendue (fichier abîmé…). Rien n'est effacé. */
    INCONNU,
}

/** État de la base de données, vu par l'application. */
sealed interface EtatBase {
    /** Ouverture en cours (quelques dizaines de millisecondes). */
    data object EnCours : EtatBase

    /** La base est ouverte et prête. */
    data object Prete : EtatBase

    /**
     * Code FinBud activé (niveau Coffre) : la base attend le code, ou l'empreinte si [empreinte] est vrai. Écran 6.3b.
     * Aussi après le verrouillage automatique (délai choisi dans 6.3, DA-031) : la clé a été effacée de la mémoire.
     */
    data class Verrouillee(
        val empreinte: Boolean,
    ) : EtatBase

    /** La base ne s'ouvre pas : rien n'est effacé, l'utilisateur peut réessayer. */
    data class Impossible(
        val probleme: ProblemeBase,
    ) : EtatBase
}

/** Résultat d'un essai de code FinBud (DA-008). */
sealed interface ResultatCode {
    /** Code juste. */
    data object Juste : ResultatCode

    /** Code faux ; [attente] = temps imposé avant le prochain essai (zéro pendant les 5 premiers). */
    data class Faux(
        val echecs: Int,
        val attente: Duration,
    ) : ResultatCode

    /** Trop de codes faux : essai refusé SANS vérifier le code ; réessayer dans [restante]. */
    data class Attendre(
        val restante: Duration,
    ) : ResultatCode

    /** Le code ne peut pas être vérifié (code non activé, enveloppe abîmée, clé du Keystore disparue). */
    data object Impossible : ResultatCode
}

/**
 * Où en sont les essais de code, pour les messages des écrans 6.3 et 6.3b (DA-008) : les écrans ne connaissent pas
 * la règle, ils affichent ce que le service leur donne.
 *
 * @param echecs codes faux d'affilée
 * @param attente temps qu'il reste à attendre avant le prochain essai (zéro = on peut essayer)
 * @param essaisAvantAttente essais encore libres avant la première attente (« il vous reste N essais »)
 * @param prochaineAttente attente imposée si le prochain code est faux aussi
 */
data class EtatEssaisCode(
    val echecs: Int,
    val attente: Duration,
    val essaisAvantAttente: Int,
    val prochaineAttente: Duration,
) {
    companion object {
        /** Aucun code faux : rien à afficher. */
        val AUCUN = EtatEssaisCode(0, Duration.ZERO, 5, Duration.ZERO)
    }
}

/** Résultat d'une demande d'empreinte. */
enum class ResultatEmpreinte {
    /** Empreinte reconnue : l'action est faite. */
    ACCEPTEE,

    /** Fenêtre annulée, ou trop d'essais : rien n'a changé. */
    ANNULEE,

    /** Une nouvelle empreinte a été ajoutée au téléphone : l'empreinte FinBud est désactivée, le code est redemandé. */
    INVALIDEE,

    /** Pas de capteur, pas d'empreinte enregistrée, ou empreinte FinBud non activée. */
    INDISPONIBLE,
}

/**
 * Les essais du code FinBud et sa longueur, lisibles même quand la base est verrouillée (écrans 6.3 et 6.3b).
 */
interface EssaisDuCode {
    /** Où en sont les essais (codes faux, attente en cours). */
    suspend fun essais(): EtatEssaisCode

    /** Longueur du code activé : 4 ou 6 (6, la longueur proposée, si elle n'est pas connue). */
    suspend fun longueurCode(): Int
}

/**
 * Ouvre la base chiffrée et dit où elle en est. Les écrans ne voient jamais la clé ni le fichier.
 * [etat] suit chaque changement : ouverture, déverrouillage, verrouillage automatique (DA-031).
 */
interface ServiceBase : EssaisDuCode {
    /** L'état actuel, puis chaque changement. */
    val etat: StateFlow<EtatBase>

    /** Ouvre la base (ou la crée au premier lancement) et rend le nouvel état. Sans effet si elle est déjà ouverte. */
    suspend fun ouvrir(): EtatBase

    /** Déverrouille avec le code FinBud ([chiffres] est effacé après usage). */
    suspend fun deverrouillerAvecCode(chiffres: CharArray): ResultatCode

    /** Déverrouille avec l'empreinte (fenêtre d'Android). */
    suspend fun deverrouillerAvecEmpreinte(): ResultatEmpreinte

    /**
     * Verrouille FinBud (délai écoulé, DA-031) : la base est fermée et sa clé **effacée de la mémoire** ; l'état
     * passe à [EtatBase.Verrouillee]. Sans effet si le code n'est pas activé (niveau Appareil : rien à protéger
     * de plus que le téléphone lui-même) ou si la base n'est pas ouverte.
     */
    suspend fun verrouiller()
}

/**
 * Réglages de sécurité (écran 6.3) : code FinBud et empreinte. Toutes les actions exigent la base ouverte ;
 * les tableaux de chiffres sont effacés après usage.
 */
interface ServiceSecurite : EssaisDuCode {
    fun codeActive(): Boolean

    fun empreinteActivee(): Boolean

    /** Vrai si le téléphone a un capteur et au moins une empreinte enregistrée. */
    fun empreinteDisponible(): Boolean

    /** Active le code (4 ou 6 chiffres). Faux si la forme est refusée ou si la base n'est pas ouverte. */
    suspend fun activerCode(chiffres: CharArray): Boolean

    /**
     * Vérifie le code actuel (compte comme un essai, attente respectée) : première étape de « Modifier mon code »,
     * pour ne pas demander le nouveau code à quelqu'un qui ne connaît pas l'ancien.
     */
    suspend fun verifierCode(chiffres: CharArray): ResultatCode

    /** Change le code : l'ancien est exigé de nouveau (et compte comme un essai). */
    suspend fun changerCode(
        ancien: CharArray,
        nouveau: CharArray,
    ): ResultatCode

    /** Désactive le code (retour au niveau Appareil) : le code actuel est exigé. */
    suspend fun desactiverCode(chiffres: CharArray): ResultatCode

    /** Active l'empreinte (fenêtre d'Android). Exige le code activé et la base ouverte. */
    suspend fun activerEmpreinte(): ResultatEmpreinte

    suspend fun desactiverEmpreinte()
}
