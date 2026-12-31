package app.finbud.data.crypto

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * État des essais de code : nombre de codes faux d'affilée et heure du dernier (DA-008). Rangé sur le
 * téléphone ; remis à zéro dès qu'un code juste est saisi.
 */
data class EtatEssais(
    val echecs: Int = 0,
    val dernierEchecMs: Long = 0,
) {
    fun enTexte(): String = "v1;$echecs;$dernierEchecMs"

    companion object {
        /**
         * Attente maximale, comptée à partir de [maintenantMs] : utilisée si le compteur est abîmé ou a disparu
         * alors que le code est activé (quelqu'un a pu l'effacer pour le remettre à zéro). On attend alors le
         * dernier palier (1 h), jamais plus : aucun blocage définitif.
         */
        fun penaliteMax(maintenantMs: Long) =
            EtatEssais(echecs = LimiteEssais.ESSAIS_LIBRES + LimiteEssais.PALIERS.size, dernierEchecMs = maintenantMs)

        fun depuisTexte(
            texte: String,
            maintenantMs: Long,
        ): EtatEssais {
            val morceaux = texte.trim().split(';')
            val echecs = morceaux.getOrNull(1)?.toIntOrNull()
            val instant = morceaux.getOrNull(2)?.toLongOrNull()
            val lisible = morceaux.size == 3 && morceaux[0] == "v1" && echecs != null && instant != null && echecs >= 0
            return if (lisible) EtatEssais(checkNotNull(echecs), checkNotNull(instant)) else penaliteMax(maintenantMs)
        }
    }
}

/**
 * Règle des essais (DA-008, validée le 14/12) : 5 essais libres ; ensuite, attente imposée après chaque code
 * faux : 30 s, 1 min, 2 min, 5 min, 15 min, puis 1 h ; **aucun effacement automatique**. Avec en plus ≈ 1 s
 * d'Argon2id par essai, essayer le million de codes à 6 chiffres prendrait plus de 100 ans.
 */
object LimiteEssais {
    const val ESSAIS_LIBRES = 5
    val PALIERS: List<Duration> = listOf(30.seconds, 1.minutes, 2.minutes, 5.minutes, 15.minutes, 1.hours)

    /** Attente imposée après [echecs] codes faux d'affilée. */
    fun attenteApres(echecs: Int): Duration =
        if (echecs < ESSAIS_LIBRES) Duration.ZERO else PALIERS[minOf(echecs - ESSAIS_LIBRES, PALIERS.lastIndex)]

    /**
     * Heure du téléphone reculée (dernier échec « dans le futur ») : l'attente recommence à partir de maintenant,
     * sans jamais bloquer pour toujours. L'appelant enregistre l'état corrigé. (Horloge qui ne recule jamais :
     * lot 6.)
     */
    fun normaliser(
        etat: EtatEssais,
        maintenantMs: Long,
    ): EtatEssais = if (maintenantMs < etat.dernierEchecMs) etat.copy(dernierEchecMs = maintenantMs) else etat

    /** Temps qu'il reste à attendre avant le prochain essai (zéro = on peut essayer). */
    fun attenteRestante(
        etat: EtatEssais,
        maintenantMs: Long,
    ): Duration {
        val ecoule = (maintenantMs - normaliser(etat, maintenantMs).dernierEchecMs).milliseconds
        return (attenteApres(etat.echecs) - ecoule).coerceAtLeast(Duration.ZERO)
    }
}
