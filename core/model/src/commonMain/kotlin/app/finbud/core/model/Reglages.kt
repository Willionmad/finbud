package app.finbud.core.model

import kotlinx.coroutines.flow.Flow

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
 * Où sont gardés les réglages d'affichage. Les écrans ne connaissent que cette interface :
 * l'enregistrement réel (fichier de réglages d'Android, DA-025) est fourni par la couche données.
 */
interface DepotReglages {
    /** Les réglages actuels, puis chaque changement. */
    val affichage: Flow<ReglagesAffichage>

    suspend fun choisirTheme(theme: Theme)

    suspend fun choisirDaltonien(actif: Boolean)
}

/**
 * Langue de l'application (DA-026) : gardée par Android lui-même, pour rester synchronisée avec le réglage
 * « Langue de l'application » d'Android 13 et plus.
 */
interface ServiceLangue {
    fun actuelle(): Langue

    fun choisir(langue: Langue)
}
