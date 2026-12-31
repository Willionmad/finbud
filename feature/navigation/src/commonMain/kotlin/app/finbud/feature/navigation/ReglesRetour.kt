package app.finbud.feature.navigation

import app.finbud.feature.navigation.Destination.ACCUEIL
import app.finbud.feature.navigation.Destination.CALENDRIER
import app.finbud.feature.navigation.Destination.CREER_FOYER
import app.finbud.feature.navigation.Destination.DEPENSES_COMMUNES
import app.finbud.feature.navigation.Destination.DETAIL_DEPENSE
import app.finbud.feature.navigation.Destination.FOYERS
import app.finbud.feature.navigation.Destination.HISTORIQUE_COMMUNES
import app.finbud.feature.navigation.Destination.LISTE_DEPENSES
import app.finbud.feature.navigation.Destination.NOTIFICATIONS
import app.finbud.feature.navigation.Destination.REGLER_SOLDE
import app.finbud.feature.navigation.Destination.REJOINDRE_FOYER
import app.finbud.feature.navigation.Destination.SAISIE_EXPRESS

/** Ce que fait le bouton retour. */
sealed interface Retour {
    /** À la racine de l'accueil : on quitte FinBud (Android reprend la main). */
    data object Quitter : Retour

    /** Racine d'un autre onglet : on revient à l'accueil. */
    data object VersAccueil : Retour

    /** On garde les [nombre] premiers écrans de la pile. */
    data class Garder(
        val nombre: Int,
    ) : Retour
}

/**
 * Règles du bouton retour (journal A7, A8, A9 ; US-NAV-06), sans rien d'Android : une fonction pure, testée.
 *
 * 1. Racine de l'accueil → on quitte. Racine d'un autre onglet → accueil.
 * 2. « Fil d'Ariane » (l'écran précédent est son parent naturel : calendrier → détail, foyers → dépenses communes,
 *    notification → écran ouvert…) → écran précédent.
 * 3. Sinon, tout ce qui a été ouvert depuis l'accueil revient à l'accueil (A7 : accueil → 6.7 → 6.8, ← = accueil).
 * 4. Hors de l'accueil → écran précédent.
 */
object ReglesRetour {
    /** Liens « fil d'Ariane » : (écran précédent, écran courant). */
    private val FILS: Map<Destination, Set<Destination>> =
        mapOf(
            CALENDRIER to setOf(DETAIL_DEPENSE),
            LISTE_DEPENSES to setOf(SAISIE_EXPRESS),
            FOYERS to setOf(DEPENSES_COMMUNES, CREER_FOYER, REJOINDRE_FOYER),
            DEPENSES_COMMUNES to setOf(REGLER_SOLDE, HISTORIQUE_COMMUNES, DETAIL_DEPENSE),
        )

    /** Vrai si revenir de [courant] doit ramener à [precedent] (fil d'Ariane). */
    fun estUnFil(
        precedent: Destination,
        courant: Destination,
    ): Boolean = precedent == NOTIFICATIONS || courant in FILS[precedent].orEmpty()

    fun retour(pile: List<Destination>): Retour {
        require(pile.isNotEmpty()) { "La pile de navigation n'est jamais vide." }
        return when {
            pile.size == 1 -> if (pile[0] == ACCUEIL) Retour.Quitter else Retour.VersAccueil
            estUnFil(pile[pile.size - 2], pile.last()) -> Retour.Garder(pile.size - 1)
            pile[0] == ACCUEIL -> Retour.Garder(1)
            else -> Retour.Garder(pile.size - 1)
        }
    }
}
