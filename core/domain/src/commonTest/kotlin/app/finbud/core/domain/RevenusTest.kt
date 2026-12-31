package app.finbud.core.domain

import app.finbud.core.domain.ExempleAlex.installation
import app.finbud.core.domain.ExempleAlex.novembre
import app.finbud.core.domain.ExempleAlex.prime
import app.finbud.core.domain.ExempleAlex.revenus
import app.finbud.core.domain.ExempleAlex.salaire
import app.finbud.core.model.FrequenceRevenu
import app.finbud.core.model.NatureRevenu
import app.finbud.core.model.Revenu
import app.finbud.core.money.Montant
import app.finbud.core.time.MoisBudgetaire
import kotlin.test.Test
import kotlin.test.assertEquals

/** Famille 5 de V2_13 §8 : fixe compté dès le premier jour, variable à réception, salaire versé en avance. */
class RevenusTest {
    private fun revenu(
        nature: NatureRevenu,
        frequence: FrequenceRevenu,
        date: kotlinx.datetime.LocalDate?,
        montant: Long = 10_000,
    ) = Revenu("r", "r", centimes(montant), nature, frequence, date)

    @Test
    fun alexLe23SalaireCompteEtPrimeAVenir() {
        val vus = revenusDuMois(revenus, novembre, date(2026, 11, 23), installation)
        assertEquals(centimes(260_000), vus.fixes)
        assertEquals(Montant.ZERO, vus.variablesRecus)
        assertEquals(centimes(15_000), vus.variablesAVenir, "« + 150 € de revenus à venir »")
    }

    @Test
    fun primeRecueLe28() {
        val vus = revenusDuMois(revenus, novembre, date(2026, 11, 28), installation)
        assertEquals(centimes(15_000), vus.variablesRecus, "reçue automatiquement à sa date (A13)")
        assertEquals(Montant.ZERO, vus.variablesAVenir)
    }

    @Test
    fun salaireCompteDesLe1erMemeSIlArrivePlusTard() {
        val salaireLe5 = salaire.copy(datePrevue = date(2026, 11, 5))
        assertEquals(
            centimes(260_000),
            revenusDuMois(listOf(salaireLe5), novembre, date(2026, 11, 1), installation).fixes,
        )
    }

    @Test
    fun salaireVerseEnAvanceResteDansLeMoisDu28() {
        // Salaire prévu le 28 : compté dans le mois du 28/11 au 27/12, même s'il arrive le vendredi 27.
        val salaireLe28 = salaire.copy(datePrevue = date(2026, 11, 28))
        val moisDu28 = MoisBudgetaire.contenant(date(2026, 11, 28), 28)
        assertEquals(centimes(260_000), revenusFixes(listOf(salaireLe28), moisDu28))
        assertEquals(
            Montant.ZERO,
            revenusFixes(listOf(salaireLe28), moisDu28.precedent()),
            "pas avant sa première date",
        )
        assertEquals(centimes(260_000), revenusFixes(listOf(salaireLe28), moisDu28.suivant()))
    }

    @Test
    fun fixeMensuelSansDateCompteChaqueMois() {
        val pension = revenu(NatureRevenu.FIXE, FrequenceRevenu.MENSUELLE, null)
        assertEquals(centimes(10_000), revenusFixes(listOf(pension), novembre))
        assertEquals(centimes(10_000), revenusFixes(listOf(pension), novembre.suivant()))
    }

    @Test
    fun fixesNonMensuelsEnEntierDansLeMoisDeLeurDate() {
        val annuel = revenu(NatureRevenu.FIXE, FrequenceRevenu.ANNUELLE, date(2026, 12, 15), montant = 120_000)
        assertEquals(Montant.ZERO, revenusFixes(listOf(annuel), novembre), "pas de lissage")
        assertEquals(centimes(120_000), revenusFixes(listOf(annuel), novembre.suivant()))
        val trimestriel = revenu(NatureRevenu.FIXE, FrequenceRevenu.TRIMESTRIELLE, date(2026, 11, 10))
        assertEquals(centimes(10_000), revenusFixes(listOf(trimestriel), novembre))
        assertEquals(Montant.ZERO, revenusFixes(listOf(trimestriel), novembre.suivant()))
        val uneFois = revenu(NatureRevenu.FIXE, FrequenceRevenu.UNE_FOIS, date(2026, 11, 30))
        assertEquals(centimes(10_000), revenusFixes(listOf(uneFois), novembre))
        assertEquals(Montant.ZERO, revenusFixes(listOf(uneFois), novembre.suivant()))
    }

    @Test
    fun fixeNonMensuelSansDatePasCompte() {
        val sansDate = revenu(NatureRevenu.FIXE, FrequenceRevenu.ANNUELLE, null)
        assertEquals(Montant.ZERO, revenusFixes(listOf(sansDate), novembre))
        val uneFoisSansDate = revenu(NatureRevenu.FIXE, FrequenceRevenu.UNE_FOIS, null)
        assertEquals(Montant.ZERO, revenusFixes(listOf(uneFoisSansDate), novembre))
    }

    @Test
    fun variableAvantLInstallationNeComptePas() {
        // Installation le 23/11 (premier mois au prorata, écran 2.1b).
        val installeLe23 = date(2026, 11, 23)
        val cadeau = revenu(NatureRevenu.VARIABLE, FrequenceRevenu.UNE_FOIS, date(2026, 11, 20))
        val vus = revenusDuMois(listOf(cadeau), novembre, installeLe23, installeLe23)
        assertEquals(Montant.ZERO, vus.variablesRecus, "déjà couvert par le prorata (question 2)")
        val leJourMeme = cadeau.copy(datePrevue = installeLe23)
        assertEquals(
            centimes(10_000),
            revenusDuMois(listOf(leJourMeme), novembre, installeLe23, installeLe23).variablesRecus,
        )
    }

    @Test
    fun variableMensuelChaqueMoisAReception() {
        val virement = revenu(NatureRevenu.VARIABLE, FrequenceRevenu.MENSUELLE, date(2026, 11, 25))
        val decembre = novembre.suivant()
        assertEquals(
            centimes(10_000),
            revenusDuMois(listOf(virement), decembre, date(2026, 12, 10), installation).variablesAVenir,
        )
        assertEquals(
            centimes(10_000),
            revenusDuMois(listOf(virement), decembre, date(2026, 12, 25), installation).variablesRecus,
        )
        assertEquals(Montant.ZERO, revenusFixes(listOf(virement), decembre), "un variable n'est jamais fixe")
    }

    @Test
    fun variableSansDateJamaisCompte() {
        val sansDate = revenu(NatureRevenu.VARIABLE, FrequenceRevenu.UNE_FOIS, null)
        val vus = revenusDuMois(listOf(sansDate, prime), novembre, date(2026, 11, 30), installation)
        assertEquals(centimes(15_000), vus.variablesRecus)
        assertEquals(Montant.ZERO, vus.variablesAVenir)
    }
}
