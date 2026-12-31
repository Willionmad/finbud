package app.finbud.core.domain

import app.finbud.core.domain.ExempleAlex.charges
import app.finbud.core.domain.ExempleAlex.loyer
import app.finbud.core.domain.ExempleAlex.novembre
import app.finbud.core.domain.ExempleAlex.profil
import app.finbud.core.domain.ExempleAlex.projets
import app.finbud.core.domain.ExempleAlex.revenus
import kotlin.test.Test
import kotlin.test.assertEquals

/** B0 = RF − C − E (V2_13 §0 et §1). */
class BudgetLibreTest {
    private val e = epargnePrevue(profil, projets, emptyList(), novembre)

    @Test
    fun b0DAlex1544Euros86() {
        assertEquals(centimes(154_486), budgetLibre(revenus, charges, e, novembre), "2 600 − 883,49 − 171,65")
    }

    @Test
    fun decembreMemeB0() {
        // V2_13 §2 : en décembre, 1.6 afficherait 1 544,86 ÷ 31 = 49,83 € (calcul du budget du jour au lot 4).
        val decembre = novembre.suivant()
        assertEquals(
            centimes(154_486),
            budgetLibre(revenus, charges, epargnePrevue(profil, projets, emptyList(), decembre), decembre),
        )
    }

    @Test
    fun chargeAjouteeEnCoursDeMoisBaisseB0ToutDeSuite() {
        val gaz = loyer.copy(id = "Gaz", montant = centimes(4_000), dateAjout = date(2026, 11, 25))
        assertEquals(centimes(150_486), budgetLibre(revenus, charges + gaz, e, novembre), "effet immédiat (question 1)")
    }
}
