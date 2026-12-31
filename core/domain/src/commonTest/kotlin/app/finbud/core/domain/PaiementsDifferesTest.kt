package app.finbud.core.domain

import app.finbud.core.domain.ExempleAlex.chequeClub
import app.finbud.core.domain.ExempleAlex.chequePlombier
import app.finbud.core.domain.ExempleAlex.depenseDuJour
import app.finbud.core.model.PaiementDiffere
import app.finbud.core.model.RappelCheques
import app.finbud.core.model.StatutDebit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** Famille 7 de V2_13 §8 (statut, actions de 2.3, limites de date, rappel). */
class PaiementsDifferesTest {
    private val plombier = chequePlombier.paiementDiffere!!

    @Test
    fun debiteAutomatiquementLeJourPrevu() {
        assertEquals(StatutDebit.A_DEBITER, statutEffectif(plombier, date(2026, 11, 26)))
        assertEquals(StatutDebit.DEBITE, statutEffectif(plombier, date(2026, 11, 27)), "le jour prévu (Q3)")
        assertEquals(StatutDebit.DEBITE, statutEffectif(plombier, date(2026, 12, 15)))
        val annule = plombier.copy(statut = StatutDebit.ANNULE)
        assertEquals(StatutDebit.ANNULE, statutEffectif(annule, date(2026, 12, 15)), "un chèque annulé le reste")
    }

    @Test
    fun reporterDonneUneNouvelleDateEtRepasseADebiter() {
        val debite = chequePlombier.marquerDebite(date(2026, 11, 27))
        val reporte = debite.reporter(date(2026, 12, 2))
        assertEquals(PaiementDiffere(date(2026, 12, 2)), reporte.paiementDiffere)
        assertEquals(date(2026, 12, 2), reporte.dateDeRattachement, "le montant change de mois")
    }

    @Test
    fun encaissePlusTotPasseDansLeMoisDuVraiDebit() {
        val encaisse = chequeClub.marquerDebite(date(2026, 11, 28))
        assertEquals(StatutDebit.DEBITE, encaisse.paiementDiffere!!.statut)
        assertEquals(date(2026, 11, 28), encaisse.dateDeRattachement)
        assertEquals(date(2026, 12, 5), encaisse.paiementDiffere!!.dateDebitPrevue, "date prévue gardée")
    }

    @Test
    fun chequeNonEncaisse() {
        val annule = chequeClub.annulerCheque()
        assertEquals(StatutDebit.ANNULE, annule.paiementDiffere!!.statut)
        assertEquals(true, annule.estAnnulee)
        assertEquals(false, chequeClub.estAnnulee)
        assertEquals(false, depenseDuJour.estAnnulee, "paiement immédiat")
    }

    @Test
    fun actionsRefuseesSurUnPaiementImmediat() {
        assertFailsWith<IllegalArgumentException> { depenseDuJour.reporter(date(2026, 12, 1)) }
        assertFailsWith<IllegalArgumentException> { depenseDuJour.annulerCheque() }
    }

    @Test
    fun limitesDeLaDatePrevue() {
        val achat = date(2026, 11, 21)
        assertEquals(ErreurDateDebit.AVANT_L_ACHAT, verifierDateDebitPrevue(achat, date(2026, 11, 20)))
        assertEquals(ErreurDateDebit.AVANT_L_ACHAT, verifierDateDebitPrevue(achat, achat), "après l'achat")
        assertNull(verifierDateDebitPrevue(achat, date(2026, 11, 22)))
        assertNull(verifierDateDebitPrevue(achat, date(2027, 11, 21)), "12 mois tout juste")
        assertEquals(ErreurDateDebit.TROP_LOIN, verifierDateDebitPrevue(achat, date(2027, 11, 22)))
    }

    @Test
    fun limitesDeLaDateReelle() {
        val achat = date(2026, 11, 21)
        val aujourdhui = date(2026, 11, 23)
        assertNull(verifierDateDebitReelle(achat, achat, aujourdhui), "encaissé le jour même")
        assertNull(verifierDateDebitReelle(achat, aujourdhui, aujourdhui))
        assertEquals(ErreurDateDebit.AVANT_L_ACHAT, verifierDateDebitReelle(achat, date(2026, 11, 20), aujourdhui))
        assertEquals(ErreurDateDebit.DANS_LE_FUTUR, verifierDateDebitReelle(achat, date(2026, 11, 24), aujourdhui))
    }

    @Test
    fun rappelSeptJoursAvantParDefaut() {
        val club = chequeClub.paiementDiffere!!
        assertEquals(RappelCheques.SEPT_JOURS, RappelCheques.PAR_DEFAUT)
        val le20 = date(2026, 11, 20)
        assertEquals(date(2026, 11, 28), dateDuRappel(club, le20), "7 jours avant le 05/12")
        assertEquals(date(2026, 12, 4), dateDuRappel(club, le20, RappelCheques.UN_JOUR))
        assertEquals(le20, dateDuRappel(club, le20, RappelCheques.QUINZE_JOURS), "le jour même : encore utile")
        assertNull(dateDuRappel(club.copy(statut = StatutDebit.DEBITE), le20), "plus rien à rappeler")
        assertEquals(listOf(1, 3, 7, 15), RappelCheques.entries.map { it.jours })
    }

    @Test
    fun pasDeRappelDansLePasse() {
        // DA-042 (revue, point 9) : chèque saisi le 23/11 pour un débit le 26/11 : le rappel du 19/11 est passé.
        val proche = PaiementDiffere(date(2026, 11, 26))
        assertNull(dateDuRappel(proche, date(2026, 11, 23)))
        assertEquals(date(2026, 11, 25), dateDuRappel(proche, date(2026, 11, 23), RappelCheques.UN_JOUR))
        // Débité automatiquement le jour prévu : plus de rappel, même si le statut enregistré est « À débiter ».
        assertNull(dateDuRappel(proche, date(2026, 11, 26), RappelCheques.UN_JOUR))
    }

    @Test
    fun reporterAuPlusTotDemain() {
        val achat = date(2026, 11, 20)
        val aujourdhui = date(2026, 11, 27)
        assertEquals(ErreurDateDebit.DEJA_PASSEE, verifierDateReport(achat, aujourdhui, aujourdhui))
        assertEquals(ErreurDateDebit.DEJA_PASSEE, verifierDateReport(achat, date(2026, 11, 22), aujourdhui))
        assertNull(verifierDateReport(achat, date(2026, 11, 28), aujourdhui), "demain")
        assertEquals(ErreurDateDebit.TROP_LOIN, verifierDateReport(achat, date(2027, 11, 21), aujourdhui))
    }
}
