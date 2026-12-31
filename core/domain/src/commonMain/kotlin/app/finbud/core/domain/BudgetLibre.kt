package app.finbud.core.domain

import app.finbud.core.model.Charge
import app.finbud.core.model.Revenu
import app.finbud.core.money.Montant
import app.finbud.core.time.MoisBudgetaire

/**
 * B0, le budget libre du mois (A23 ; V2_13 §0) : `B0 = RF − C − E`.
 *
 * - RF : revenus fixes du mois ([revenusFixes]) ;
 * - C : charges, équivalents mensuels + rattrapages ([totalCharges]) ;
 * - E : épargne prévue, **figée le premier jour** ([epargnePrevue]) : elle est donc passée en paramètre.
 *
 * B0 est recalculé à chaque fois (question 1 du 31/12) : une charge ajoutée en cours de mois a un effet immédiat.
 * Exemple d'Alex en novembre 2026 : 2 600,00 − 883,49 − 171,65 = 1 544,86 €.
 * Le prorata du premier mois s'applique ensuite, sur B0 entier (lot 4).
 */
fun budgetLibre(
    revenus: List<Revenu>,
    charges: List<Charge>,
    epargnePrevue: Montant,
    mois: MoisBudgetaire,
): Montant = revenusFixes(revenus, mois) - totalCharges(charges, mois) - epargnePrevue
