package app.finbud.data.crypto

import app.finbud.data.crypto.InstantTelephone.Companion.DEMARRAGE_INCONNU
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * État des essais de code : nombre de codes faux d'affilée et instant du dernier (DA-008, DA-032), noté avec les
 * deux horloges du téléphone. Rangé sur le téléphone ; remis à zéro dès qu'un code juste est saisi.
 *
 * @param monotoneMs temps depuis l'allumage au dernier échec, ou [MONOTONE_INCONNU] (ancien compteur)
 */
data class EtatEssais(
    val echecs: Int = 0,
    val murMs: Long = 0,
    val demarrage: Int = DEMARRAGE_INCONNU,
    val monotoneMs: Long = MONOTONE_INCONNU,
) {
    /** Instant du dernier échec, vu par le téléphone. */
    constructor(echecs: Int, instant: InstantTelephone) :
        this(echecs, instant.murMs, instant.demarrage, instant.monotoneMs)

    fun enTexte(): String = "v2;$echecs;$murMs;$demarrage;$monotoneMs"

    companion object {
        /** Ancien compteur (version 1, lot 5) : on ne sait pas de quel allumage il date. */
        const val MONOTONE_INCONNU = -1L

        /**
         * Attente maximale, comptée à partir de [maintenant] : utilisée si le compteur est abîmé ou a disparu
         * alors que le code est activé (quelqu'un a pu l'effacer pour le remettre à zéro). On attend alors le
         * dernier palier (1 h), jamais plus : aucun blocage définitif.
         */
        fun penaliteMax(maintenant: InstantTelephone) =
            EtatEssais(LimiteEssais.ESSAIS_LIBRES + LimiteEssais.PALIERS.size, maintenant)

        /** Relit [enTexte] (versions 1 et 2) ; tout texte illisible donne [penaliteMax]. */
        fun depuisTexte(
            texte: String,
            maintenant: InstantTelephone,
        ): EtatEssais {
            val m = texte.trim().split(';')
            val echecs = m.getOrNull(1)?.toIntOrNull()?.takeIf { it >= 0 }
            val mur = m.getOrNull(2)?.toLongOrNull()
            val lu =
                when {
                    echecs == null || mur == null -> {
                        null
                    }

                    m.size == 3 && m[0] == "v1" -> {
                        EtatEssais(echecs, mur)
                    }

                    m.size == 5 && m[0] == "v2" -> {
                        val demarrage = m[3].toIntOrNull()
                        val monotone = m[4].toLongOrNull()
                        monotone?.let { mono -> demarrage?.let { EtatEssais(echecs, mur, it, mono) } }
                    }

                    else -> {
                        null
                    }
                }
            return lu ?: penaliteMax(maintenant)
        }
    }
}

/**
 * Règle des essais (DA-008, validée le 14/12) : 5 essais libres ; ensuite, attente imposée après chaque code
 * faux : 30 s, 1 min, 2 min, 5 min, 15 min, puis 1 h ; **aucun effacement automatique**. Avec en plus ≈ 1 s
 * d'Argon2id par essai, essayer le million de codes à 6 chiffres prendrait plus de 100 ans.
 *
 * **Horloge qui ne recule jamais** (DA-032) : le temps d'attente est compté avec l'horloge « depuis l'allumage »,
 * que l'utilisateur ne peut pas régler. Avancer l'heure du téléphone ne raccourcit donc pas l'attente. Après un
 * redémarrage, cette horloge repart de zéro : on retient alors le plus petit des deux temps (heure affichée,
 * temps depuis l'allumage). Au pire, une attente déjà commencée recommence après un redémarrage ; jamais plus
 * d'une heure.
 */
object LimiteEssais {
    const val ESSAIS_LIBRES = 5
    val PALIERS: List<Duration> = listOf(30.seconds, 1.minutes, 2.minutes, 5.minutes, 15.minutes, 1.hours)

    /** Attente imposée après [echecs] codes faux d'affilée. */
    fun attenteApres(echecs: Int): Duration =
        if (echecs < ESSAIS_LIBRES) Duration.ZERO else PALIERS[minOf(echecs - ESSAIS_LIBRES, PALIERS.lastIndex)]

    /** Essais encore possibles avant la première attente (« il vous reste N essais »). */
    fun essaisLibresRestants(echecs: Int): Int = (ESSAIS_LIBRES - echecs).coerceAtLeast(0)

    /** Temps écoulé depuis le dernier échec, compté sans pouvoir être avancé par l'heure du téléphone. */
    fun ecoule(
        etat: EtatEssais,
        maintenant: InstantTelephone,
    ): Duration {
        val mur = (maintenant.murMs - etat.murMs).coerceAtLeast(0)
        val monotoneValide = etat.monotoneMs >= 0 && maintenant.monotoneMs >= etat.monotoneMs
        val ms =
            when {
                // Même allumage : seule l'horloge qui ne recule jamais compte.
                monotoneValide && memeAllumage(etat, maintenant) -> {
                    maintenant.monotoneMs - etat.monotoneMs
                }

                // Numéro d'allumage illisible ou changé alors que l'horloge depuis l'allumage a continué d'avancer :
                // jamais plus que ce que cette horloge prouve. Le numéro d'allumage est un réglage du téléphone
                // qu'un PC branché pourrait modifier (revue de sécurité S2, clôture de l'étape 3).
                monotoneValide -> {
                    minOf(mur, maintenant.monotoneMs - etat.monotoneMs)
                }

                // Vrai redémarrage (l'horloge depuis l'allumage est repartie de zéro) ou ancien compteur : jamais
                // plus que le temps depuis l'allumage.
                else -> {
                    minOf(mur, maintenant.monotoneMs.coerceAtLeast(0))
                }
            }
        return ms.milliseconds
    }

    /**
     * Ramène l'état sur l'allumage en cours (après un redémarrage, un numéro d'allumage illisible ou un ancien
     * compteur), sans rien perdre du temps déjà écoulé. L'appelant enregistre l'état corrigé : sinon l'attente
     * repartirait à chaque lecture. Même allumage : l'état ne change pas.
     */
    fun rebaser(
        etat: EtatEssais,
        maintenant: InstantTelephone,
    ): EtatEssais {
        val dejaAJour =
            etat.monotoneMs in 0..maintenant.monotoneMs && memeAllumage(etat, maintenant)
        if (dejaAJour) return etat
        val ecoule = ecoule(etat, maintenant).inWholeMilliseconds
        return EtatEssais(etat.echecs, maintenant.murMs - ecoule, maintenant.demarrage, maintenant.monotoneMs - ecoule)
    }

    /** Temps qu'il reste à attendre avant le prochain essai (zéro = on peut essayer). */
    fun attenteRestante(
        etat: EtatEssais,
        maintenant: InstantTelephone,
    ): Duration = (attenteApres(etat.echecs) - ecoule(etat, maintenant)).coerceAtLeast(Duration.ZERO)

    private fun memeAllumage(
        etat: EtatEssais,
        maintenant: InstantTelephone,
    ) = etat.demarrage != DEMARRAGE_INCONNU && etat.demarrage == maintenant.demarrage
}
