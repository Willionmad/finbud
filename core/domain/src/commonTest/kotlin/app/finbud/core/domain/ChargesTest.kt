package app.finbud.core.domain

import app.finbud.core.domain.ExempleAlex.assuranceAuto
import app.finbud.core.domain.ExempleAlex.assuranceHabitation
import app.finbud.core.domain.ExempleAlex.charges
import app.finbud.core.domain.ExempleAlex.loyer
import app.finbud.core.domain.ExempleAlex.novembre
import app.finbud.core.model.Charge
import app.finbud.core.model.FrequenceCharge
import app.finbud.core.money.Montant
import app.finbud.core.time.MoisBudgetaire
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Famille 4 de V2_13 §8 : lissage, rattrapage, ajout et suppression en cours de mois, date à préciser. */
class ChargesTest {
    private fun mois(
        annee: Int,
        mois: Int,
    ) = MoisBudgetaire.contenant(date(annee, mois, 1), 1)

    @Test
    fun alexNovembre883Euros49() {
        assertEquals(centimes(88_349), totalCharges(charges, novembre))
        assertEquals(centimes(8_702), equivalentMensuel(assuranceAuto), "261,06 € ÷ 3")
        assertEquals(centimes(1_500), equivalentMensuel(assuranceHabitation), "180 € ÷ 12")
        assertEquals(loyer.montant, equivalentMensuel(loyer))
    }

    @Test
    fun loyerDeduitDesLe1erMaisAfficheLe5() {
        val ligne = chargeDuMois(loyer.copy(dateAjout = date(2026, 11, 1)), novembre)!!
        assertEquals(listOf(date(2026, 11, 5)), ligne.prelevements)
        assertEquals(centimes(65_000), ligne.total)
    }

    @Test
    fun assuranceAutoSansRattrapageEnJanvierTroisMoisMisDeCote() {
        val janvier = chargeDuMois(assuranceAuto, mois(2027, 1))!!
        assertEquals(listOf(date(2027, 1, 25)), janvier.prelevements)
        assertEquals(Montant.ZERO, janvier.rattrapage)
        assertEquals(centimes(8_702), janvier.total)
        assertEquals(Montant.ZERO, chargeDuMois(assuranceAuto, mois(2027, 4))!!.rattrapage, "cycle suivant complet")
    }

    @Test
    fun assuranceHabitationRattrapage105EurosEnMars() {
        val mars = chargeDuMois(assuranceHabitation, mois(2027, 3))!!
        assertEquals(centimes(10_500), mars.rattrapage, "180 − 5 mois × 15")
        assertEquals(centimes(12_000), mars.total)
        assertEquals(centimes(88_349 + 10_500), totalCharges(charges, mois(2027, 3)))
        assertEquals(Montant.ZERO, chargeDuMois(assuranceHabitation, mois(2028, 3))!!.rattrapage, "année suivante")
        assertEquals(centimes(10_500), rattrapageAnnonce(assuranceHabitation, 1), "annoncé dès la saisie (6.9)")
    }

    @Test
    fun assuranceAutoPreleveeTropTotRattrapage174Euros04() {
        // V2_13 §4 : ajoutée le 1/11, prélevée le 25/11 : un seul mois mis de côté.
        val auto = assuranceAuto.copy(datePrelevement = date(2026, 11, 25), dateAjout = date(2026, 11, 1))
        val ligne = chargeDuMois(auto, novembre)!!
        assertEquals(centimes(17_404), ligne.rattrapage)
        assertEquals(auto.montant, ligne.total, "tout le trimestre est déduit en novembre")
        assertEquals(centimes(17_404), rattrapageAnnonce(auto, 1))
        assertEquals(centimes(8_702), chargeDuMois(auto, novembre.suivant())!!.total, "décembre : lissage normal")
    }

    @Test
    fun rattrapageAnnonceAvecUneDateDejaPassee() {
        // L'utilisateur donne le dernier prélèvement (25/08) : le prochain est le 25/11.
        val auto = assuranceAuto.copy(datePrelevement = date(2026, 8, 25), dateAjout = date(2026, 11, 1))
        assertEquals(centimes(17_404), rattrapageAnnonce(auto, 1))
        assertEquals(Montant.ZERO, rattrapageAnnonce(loyer, 1), "mensuelle")
        assertEquals(Montant.ZERO, rattrapageAnnonce(auto.copy(datePrelevement = null), 1), "à préciser")
    }

    @Test
    fun centimesDuLissageRendusAuPrelevement() {
        // 100 € par trimestre = 33,33 € par mois : il manque 0,01 € le mois du prélèvement (question 5).
        val cent =
            Charge("c", "c", centimes(10_000), FrequenceCharge.TRIMESTRIELLE, null, date(2027, 1, 10), date(2026, 1, 1))
        assertEquals(centimes(3_333), equivalentMensuel(cent))
        assertEquals(centimes(1), chargeDuMois(cent, mois(2027, 1))!!.rattrapage)
        // 200 € par trimestre = 66,67 € par mois : 0,01 € de trop, rendu le mois du prélèvement.
        val deuxCents = cent.copy(montant = centimes(20_000))
        assertEquals(centimes(-1), chargeDuMois(deuxCents, mois(2027, 1))!!.rattrapage)
    }

    @Test
    fun prelevementLointainSansRattrapage() {
        // Annuelle dont le prochain prélèvement est 14 mois après l'ajout : 12 mois mis de côté, pas de rattrapage.
        val loin = assuranceHabitation.copy(datePrelevement = date(2028, 1, 15))
        assertEquals(Montant.ZERO, chargeDuMois(loin, mois(2028, 1))!!.rattrapage)
    }

    @Test
    fun aPreciserDeduiteSansDateNiRattrapage() {
        val sansDate = assuranceAuto.copy(datePrelevement = null)
        val ligne = chargeDuMois(sansDate, novembre)!!
        assertEquals(emptyList(), ligne.prelevements)
        assertEquals(centimes(8_702), ligne.total)
        assertEquals(centimes(65_000), chargeDuMois(loyer.copy(jourDuMois = null), novembre)!!.total)
    }

    @Test
    fun ajouteeEnCoursDeMoisEffetImmediat() {
        val gaz = loyer.copy(id = "Gaz", montant = centimes(4_000), dateAjout = date(2026, 11, 28))
        assertEquals(centimes(4_000), chargeDuMois(gaz, novembre)!!.total, "compte en entier dès son ajout")
        assertEquals(emptyList(), chargeDuMois(gaz, novembre)!!.prelevements, "le 5/11 était avant l'ajout")
        assertNull(chargeDuMois(gaz, novembre.precedent()), "pas avant son ajout")
    }

    @Test
    fun supprimeeApresSonPrelevementResteComptee() {
        val loyerSupprime = loyer.copy(dateAjout = date(2026, 11, 1), dateSuppression = date(2026, 11, 10))
        assertEquals(centimes(65_000), chargeDuMois(loyerSupprime, novembre)!!.total)
        assertNull(chargeDuMois(loyerSupprime, novembre.suivant()), "plus rien le mois suivant")
    }

    @Test
    fun supprimeeAvantSonPrelevementSortDuMois() {
        val loyerSupprime = loyer.copy(dateAjout = date(2026, 11, 1), dateSuppression = date(2026, 11, 3))
        assertNull(chargeDuMois(loyerSupprime, novembre))
        val sansDate = loyer.copy(jourDuMois = null, dateSuppression = date(2026, 11, 30))
        assertNull(chargeDuMois(sansDate, novembre), "sans date")
    }

    @Test
    fun supprimeeApresLaFinDuMoisCompteNormalement() {
        val loyerSupprime = loyer.copy(dateAjout = date(2026, 11, 1), dateSuppression = date(2026, 12, 2))
        assertEquals(centimes(65_000), chargeDuMois(loyerSupprime, novembre)!!.total)
    }

    @Test
    fun chargeLisseeSupprimee() {
        // Sortie d'un mois sans prélèvement ; gardée, rattrapage compris, si elle a été prélevée avant la suppression.
        assertNull(chargeDuMois(assuranceAuto.copy(dateSuppression = date(2026, 12, 10)), mois(2026, 12)))
        val preleveeAvant = assuranceAuto.copy(dateAjout = date(2026, 11, 1), datePrelevement = date(2026, 11, 25))
        val supprimeeLe26 = preleveeAvant.copy(dateSuppression = date(2026, 11, 26))
        assertEquals(assuranceAuto.montant, chargeDuMois(supprimeeLe26, novembre)!!.total)
        assertNull(chargeDuMois(preleveeAvant.copy(dateSuppression = date(2026, 11, 24)), novembre))
    }

    @Test
    fun deuxPrelevementsDansLeMoisMaisUneSeuleFoisDeduite() {
        val du30NovembreAu30Decembre = MoisBudgetaire.contenant(date(2026, 12, 1), 31)
        val ligne = chargeDuMois(loyer.copy(jourDuMois = 30), du30NovembreAu30Decembre)!!
        assertEquals(2, ligne.prelevements.size)
        assertEquals(centimes(65_000), ligne.total)
    }
}
