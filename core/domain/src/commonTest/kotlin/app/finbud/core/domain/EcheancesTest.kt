package app.finbud.core.domain

import app.finbud.core.time.MoisBudgetaire
import kotlin.test.Test
import kotlin.test.assertEquals

class EcheancesTest {
    private val fevrier = MoisBudgetaire.contenant(date(2027, 2, 10), 1)

    @Test
    fun le31TombeLeDernierJourDeFevrierPuisRevientLe31() {
        val ancre = date(2027, 1, 31)
        assertEquals(listOf(date(2027, 2, 28)), occurrencesDans(ancre, 1, fevrier))
        assertEquals(listOf(date(2027, 3, 31)), occurrencesDans(ancre, 1, fevrier.suivant()), "pas de glissement")
    }

    @Test
    fun rienAvantLAncre() {
        assertEquals(emptyList(), occurrencesDans(date(2027, 3, 5), 1, fevrier))
        assertEquals(listOf(date(2027, 2, 5)), occurrencesDans(date(2027, 2, 5), 1, fevrier), "l'ancre elle-même")
    }

    @Test
    fun trimestreEtAnnee() {
        val ancre = date(2027, 1, 25)
        assertEquals(emptyList(), occurrencesDans(ancre, 3, fevrier))
        assertEquals(
            listOf(date(2027, 4, 25)),
            occurrencesDans(ancre, 3, MoisBudgetaire.contenant(date(2027, 4, 1), 1)),
        )
        val dansDixAns = MoisBudgetaire.contenant(date(2037, 1, 1), 1)
        assertEquals(listOf(date(2037, 1, 25)), occurrencesDans(ancre, 12, dansDixAns))
    }

    @Test
    fun leJourDuMoisZeroOuDeuxFoisQuandLesMoisCommencentLe31() {
        val du31OctobreAu29Novembre = MoisBudgetaire.contenant(date(2026, 11, 15), 31)
        assertEquals(emptyList(), datesDuJour(30, du31OctobreAu29Novembre))
        val du30NovembreAu30Decembre = du31OctobreAu29Novembre.suivant()
        assertEquals(listOf(date(2026, 11, 30), date(2026, 12, 30)), datesDuJour(30, du30NovembreAu30Decembre))
        assertEquals(listOf(date(2026, 12, 5)), datesDuJour(5, du30NovembreAu30Decembre))
    }
}
