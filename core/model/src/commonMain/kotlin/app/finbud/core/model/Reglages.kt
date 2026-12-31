package app.finbud.core.model

import kotlinx.coroutines.flow.Flow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** Thème choisi dans 6.13 (US-PAR-09) : libellés « Clair · Sombre · Automatique » (A39). */
enum class Theme {
    CLAIR,
    SOMBRE,

    /** Défaut : suit le réglage clair ou sombre d'Android. */
    AUTOMATIQUE,
}

/** Langue choisie dans 6.13 (US-PAR-11, A47). */
enum class Langue {
    /** Défaut : celle du téléphone si c'est le français ou l'anglais, sinon le français. */
    TELEPHONE,
    FRANCAIS,
    ANGLAIS,
}

/** Réglages de la section « Affichage et accessibilité » de 6.13. */
data class ReglagesAffichage(
    val theme: Theme = Theme.AUTOMATIQUE,
    /** Mode daltonien (US-PAR-10) : désactivé par défaut. */
    val daltonien: Boolean = false,
)

/**
 * Délai avant le verrouillage automatique (6.3 ; DA-031), compté dès que FinBud passe en arrière-plan.
 * Ne sert que si le code FinBud est activé.
 */
enum class DelaiVerrouillage(
    val duree: Duration,
) {
    IMMEDIAT(Duration.ZERO),

    /** Défaut (maquette F10). */
    UNE_MINUTE(1.minutes),
    CINQ_MINUTES(5.minutes),
    QUINZE_MINUTES(15.minutes),
}

/** Réglages de 6.3 gardés hors de la base : ils servent avant le déverrouillage ou pour le verrouiller (DA-031). */
data class ReglagesSecurite(
    val delai: DelaiVerrouillage = DelaiVerrouillage.UNE_MINUTE,
    /** « Masquer les montants à l'ouverture » : activé par défaut (journal, 6.3). L'accueil s'en servira. */
    val masquerMontants: Boolean = true,
)

/**
 * Où sont gardés les réglages d'affichage et de sécurité. Les écrans ne connaissent que cette interface :
 * l'enregistrement réel (fichier de réglages d'Android, DA-025) est fourni par la couche données.
 */
interface DepotReglages {
    /** Les réglages actuels, puis chaque changement. */
    val affichage: Flow<ReglagesAffichage>

    suspend fun choisirTheme(theme: Theme)

    suspend fun choisirDaltonien(actif: Boolean)

    /** Les réglages de sécurité de 6.3 (délai de verrouillage, montants masqués), puis chaque changement. */
    val securite: Flow<ReglagesSecurite>

    suspend fun choisirDelai(delai: DelaiVerrouillage)

    suspend fun choisirMasquerMontants(actif: Boolean)
}

/**
 * Langue de l'application (DA-026) : gardée par Android lui-même, pour rester synchronisée avec le réglage
 * « Langue de l'application » d'Android 13 et plus.
 */
interface ServiceLangue {
    fun actuelle(): Langue

    fun choisir(langue: Langue)
}
