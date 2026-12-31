package app.finbud.data.database

import app.finbud.core.model.EtatEssaisCode
import app.finbud.core.model.ResultatCode
import app.finbud.data.crypto.CodeFinBud
import app.finbud.data.crypto.EssaiCode
import app.finbud.data.crypto.LimiteEssais
import app.finbud.data.crypto.Trousseau
import kotlinx.coroutines.sync.Mutex

/**
 * La base ouverte et sa clé, partagées par [ServiceBaseAndroid] et [ServiceSecuriteAndroid]. La clé reste en
 * mémoire tant que la base est ouverte (elle sert à activer le code ou l'empreinte) ; [fermer] l'efface au
 * verrouillage (DA-031).
 */
class SessionBase {
    internal val verrou = Mutex()
    internal var base: FinBudBase? = null
    internal var cle: ByteArray? = null

    /** La forme hexadécimale de la clé donnée à SQLCipher : effacée elle aussi au verrouillage. */
    internal var cleBrute: ByteArray? = null

    /** La base ouverte (null tant qu'elle ne l'est pas). Pour les futurs dépôts de données. */
    val ouverte: FinBudBase? get() = base

    /**
     * Ferme la base et **efface** les copies de sa clé gardées par FinBud (mise à zéro des octets, pas seulement
     * oubli). À appeler en tenant [verrou].
     */
    internal fun fermer() {
        base?.close()
        base = null
        cle?.fill(0)
        cle = null
        cleBrute?.fill(0)
        cleBrute = null
    }
}

/** Chiffres saisis → octets, passés à [action], puis effacés (avec les chiffres) quoi qu'il arrive. */
internal inline fun <T> avecCode(
    chiffres: CharArray,
    action: (ByteArray) -> T,
): T {
    val octets = CodeFinBud.enOctets(chiffres)
    try {
        return action(octets)
    } finally {
        octets.fill(0)
        chiffres.fill('0')
    }
}

/** Résultat du trousseau → résultat vu par les écrans (la clé n'en sort jamais). */
internal fun EssaiCode.versEcran(): ResultatCode =
    when (this) {
        is EssaiCode.Ouvert -> ResultatCode.Juste
        is EssaiCode.MauvaisCode -> ResultatCode.Faux(echecs, attente)
        is EssaiCode.Attendre -> ResultatCode.Attendre(restante)
        is EssaiCode.Illisible -> ResultatCode.Impossible
    }

/** Essais du code tels que les écrans les affichent (la règle reste dans [LimiteEssais]). */
internal fun Trousseau.essaisPourEcran(): EtatEssaisCode {
    val (echecs, attente) = coffre.etatDesEssais()
    return EtatEssaisCode(
        echecs = echecs,
        attente = attente,
        essaisAvantAttente = LimiteEssais.essaisLibresRestants(echecs),
        prochaineAttente = LimiteEssais.attenteApres(echecs + 1),
    )
}

/** Longueur du code pour l'écran : celle du fichier, sinon la longueur proposée (6). */
internal fun Trousseau.longueurPourEcran(): Int = longueurCode() ?: CodeFinBud.LONGUEUR_PAR_DEFAUT
