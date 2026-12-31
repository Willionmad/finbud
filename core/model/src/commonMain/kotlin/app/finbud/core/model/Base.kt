package app.finbud.core.model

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

    /** La base ne s'ouvre pas : rien n'est effacé, l'utilisateur peut réessayer. */
    data class Impossible(
        val probleme: ProblemeBase,
    ) : EtatBase
}

/** Ouvre la base chiffrée et dit où elle en est. Les écrans ne voient jamais la clé ni le fichier. */
interface ServiceBase {
    /** Ouvre la base (ou la crée au premier lancement) et rend le nouvel état. Sans effet si elle est déjà ouverte. */
    suspend fun ouvrir(): EtatBase
}
