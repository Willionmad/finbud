package app.finbud.data.database

import app.finbud.core.model.EtatEssaisCode
import app.finbud.core.model.ResultatCode
import app.finbud.data.crypto.CleIllisible
import app.finbud.data.crypto.CleNonProtegee
import app.finbud.data.crypto.CodeFinBud
import app.finbud.data.crypto.EssaiCode
import app.finbud.data.crypto.LimiteEssais
import app.finbud.data.crypto.Trousseau
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.ProviderException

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
     * Exécute [action] en tenant [verrou], **hors du fil de l'écran** (revue de sécurité S1, clôture de l'étape 3) :
     * le verrou est pris et rendu sur un fil de calcul. Au retour dans FinBud, le fil de l'écran attend ce verrou
     * (`MainActivity.onStart`) ; s'il fallait ce même fil pour le rendre, l'application gèlerait.
     */
    internal suspend fun <T> sousVerrou(action: suspend () -> T): T =
        withContext(Dispatchers.Default) { verrou.withLock { action() } }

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

/**
 * Résultat du trousseau → résultat vu par les écrans. La clé n'en sort jamais : si le code était juste, la clé de
 * la base rendue par le trousseau est **effacée** ici (revue de sécurité S6).
 */
internal fun EssaiCode.versEcran(): ResultatCode =
    when (this) {
        is EssaiCode.Ouvert -> {
            cleBase.fill(0)
            ResultatCode.Juste
        }

        is EssaiCode.MauvaisCode -> {
            ResultatCode.Faux(echecs, attente)
        }

        is EssaiCode.Attendre -> {
            ResultatCode.Attendre(restante)
        }

        is EssaiCode.Illisible -> {
            ResultatCode.Impossible
        }
    }

/**
 * Panne du disque (téléphone plein) ou du Keystore pendant une opération sur le code : un résultat que l'écran sait
 * afficher, au lieu d'un plantage (revue de sécurité S9). Rien n'est effacé.
 */
@Suppress("SwallowedException") // la panne devient un message à l'écran
internal inline fun <T> sansPlantage(
    siPanne: T,
    action: () -> T,
): T =
    try {
        action()
    } catch (_: IOException) {
        siPanne
    } catch (_: GeneralSecurityException) {
        siPanne
    } catch (_: ProviderException) {
        siPanne
    } catch (_: CleIllisible) {
        siPanne
    } catch (_: CleNonProtegee) {
        siPanne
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
