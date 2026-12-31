package app.finbud.core.model

import app.finbud.core.money.Montant
import app.finbud.core.time.MoisBudgetaire
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Types métier du budget (DA-038) : valeurs par défaut et valeurs impossibles refusées. */
class BudgetTest {
    private val le23 = LocalDate(2026, 11, 23)
    private val euros = { e: Long -> Montant.deEuros(e) }

    @Test
    fun profilParDefautMoisCalendaire() {
        val profil = ProfilBudget(dateInstallation = le23, epargneGlobale = Montant(17_165))
        assertEquals(1, profil.jourDebutMois)
        assertFailsWith<IllegalArgumentException> { profil.copy(jourDebutMois = 0) }
        assertFailsWith<IllegalArgumentException> { profil.copy(jourDebutMois = 32) }
        assertFailsWith<IllegalArgumentException> { profil.copy(epargneGlobale = Montant(-1)) }
    }

    @Test
    fun depenseImmediateRangeeASaDateDAchat() {
        val depense = Depense("d1", Montant(2_595), le23)
        assertEquals(le23, depense.dateDeRattachement)
        assertFailsWith<IllegalArgumentException> { depense.copy(montant = Montant.ZERO) }
        assertFailsWith<IllegalArgumentException> { depense.copy(montant = Montant(-1)) }
    }

    @Test
    fun chequeRangeASaDateDeDebitPrevuePuisReelle() {
        // Chèque club de sport : acheté le 21/11, débit prévu le 05/12 (V2_13 §1).
        val prevu = PaiementDiffere(dateDebitPrevue = LocalDate(2026, 12, 5))
        val cheque = Depense("c1", euros(300), LocalDate(2026, 11, 21), prevu)
        assertEquals(LocalDate(2026, 12, 5), cheque.dateDeRattachement)
        assertEquals(StatutDebit.A_DEBITER, prevu.statut)
        assertEquals(TypeDiffere.CHEQUE, prevu.type)

        // Encaissé plus tôt, le 28/11 : la vraie date l'emporte.
        val debite = prevu.copy(dateDebitReelle = le23.plusJours(5), statut = StatutDebit.DEBITE)
        val encaisse = cheque.copy(paiementDiffere = debite)
        assertEquals(LocalDate(2026, 11, 28), encaisse.dateDeRattachement)
        assertEquals(listOf("A_DEBITER", "DEBITE", "ANNULE"), StatutDebit.entries.map { it.name })

        // « Chèque non encaissé » : annulé ; un paiement immédiat ne l'est jamais.
        assertFalse(cheque.estAnnulee)
        assertTrue(cheque.copy(paiementDiffere = prevu.copy(statut = StatutDebit.ANNULE)).estAnnulee)
        assertFalse(Depense("d", euros(10), le23).estAnnulee)
    }

    @Test
    fun chargesMensuellesEtNonMensuelles() {
        val loyer = Charge("l", "Loyer", euros(650), FrequenceCharge.MENSUELLE, jourDuMois = 5, dateAjout = le23)
        assertEquals(1, loyer.frequence.moisParCycle)
        val assurance =
            Charge(
                "a",
                "Assurance auto",
                Montant(26_106),
                FrequenceCharge.TRIMESTRIELLE,
                datePrelevement = LocalDate(2027, 1, 25),
                dateAjout = le23,
            )
        assertEquals(3, assurance.frequence.moisParCycle)
        assertEquals(12, FrequenceCharge.ANNUELLE.moisParCycle)
        // « À préciser » : ni jour ni date.
        Charge("x", "À préciser", euros(10), FrequenceCharge.ANNUELLE, dateAjout = le23)

        assertFailsWith<IllegalArgumentException> { loyer.copy(jourDuMois = 0) }
        assertFailsWith<IllegalArgumentException> { loyer.copy(jourDuMois = 32) }
        assertFailsWith<IllegalArgumentException> { loyer.copy(montant = Montant.ZERO) }
        assertFailsWith<IllegalArgumentException> { loyer.copy(datePrelevement = le23) }
        assertFailsWith<IllegalArgumentException> { assurance.copy(jourDuMois = 25) }
        assertFailsWith<IllegalArgumentException> { loyer.copy(dateSuppression = le23.plusJours(-1)) }
        // Supprimée le jour même de son ajout : possible.
        assertEquals(le23, loyer.copy(dateSuppression = le23).dateSuppression)
    }

    @Test
    fun revenus() {
        val salaire =
            Revenu(
                "s",
                "Salaire",
                euros(2_600),
                NatureRevenu.FIXE,
                FrequenceRevenu.MENSUELLE,
                LocalDate(2026, 11, 1),
                le23,
            )
        assertEquals(1, salaire.frequence.moisParCycle)
        val prime =
            Revenu(
                "p",
                "Prime",
                euros(150),
                NatureRevenu.VARIABLE,
                FrequenceRevenu.UNE_FOIS,
                LocalDate(2026, 11, 28),
                le23,
            )
        assertEquals(null, prime.frequence.moisParCycle)
        assertEquals(listOf(null, 1, 3, 12), FrequenceRevenu.entries.map { it.moisParCycle })
        assertEquals(null, salaire.copy(datePrevue = null).datePrevue, "« Ajouter sans date »")
        assertFailsWith<IllegalArgumentException> { salaire.copy(montant = Montant.ZERO) }
        assertFailsWith<IllegalArgumentException> { salaire.copy(dateSuppression = le23.plusJours(-1)) }
        assertEquals(le23, salaire.copy(dateSuppression = le23).dateSuppression, "supprimé le jour de son ajout")
    }

    @Test
    fun projetsEtVersements() {
        val voiture =
            Projet(
                "v",
                "Voiture",
                priorite = 1,
                partEpargne = 50,
                cible = euros(6_000),
                dateCible = LocalDate(2027, 10, 1),
                epargneDeDepart = euros(2_000),
                dateCreation = le23,
            )
        assertEquals(Montant.ZERO, voiture.copy(epargneDeDepart = Montant.ZERO).epargneDeDepart)
        assertFailsWith<IllegalArgumentException> { voiture.copy(priorite = 0) }
        assertFailsWith<IllegalArgumentException> { voiture.copy(priorite = Projet.PROJETS_MAX + 1) }
        assertFailsWith<IllegalArgumentException> { voiture.copy(partEpargne = 0) }
        assertFailsWith<IllegalArgumentException> { voiture.copy(partEpargne = 101) }
        assertFailsWith<IllegalArgumentException> { voiture.copy(cible = Montant.ZERO) }
        assertEquals(null, voiture.copy(cible = null).cible, "projet sans cible : part de l'épargne globale")
        assertFailsWith<IllegalArgumentException> { voiture.copy(epargneDeDepart = Montant(-1)) }

        val versement = Versement("1", "v", euros(1_000), LocalDate(2026, 11, 18))
        assertEquals("v", versement.projetId)
        assertFailsWith<IllegalArgumentException> { versement.copy(montant = Montant.ZERO) }
    }

    @Test
    fun moisFigeAuProrataLePremierMois() {
        val novembre = MoisBudgetaire.contenant(le23, 1)
        val premier = MoisBudgetaireFige(novembre, Montant(17_165), novembre.joursDuProrata(le23), Montant(154_486))
        assertTrue(premier.estAuProrata, "installé le 23/11 : 8 jours sur 30")
        val decembre = MoisBudgetaireFige(novembre.suivant(), Montant(17_165), 31, Montant(154_486))
        assertFalse(decembre.estAuProrata)

        assertFailsWith<IllegalArgumentException> { premier.copy(joursDuProrata = 0) }
        assertFailsWith<IllegalArgumentException> { premier.copy(joursDuProrata = 31) }
        assertFailsWith<IllegalArgumentException> { premier.copy(epargnePrevue = Montant(-1)) }
    }

    @Test
    fun partageValide() {
        val partage = Partage("foyer", listOf("alex", "sam"), listOf(60, 40), payeur = "alex")
        val depense = Depense("d", euros(90), le23, partage = partage)
        assertEquals(partage, depense.partage)
        assertFailsWith<IllegalArgumentException> { partage.copy(foyerId = " ") }
        assertFailsWith<IllegalArgumentException> { partage.copy(membres = emptyList(), poids = emptyList()) }
        assertFailsWith<IllegalArgumentException> { partage.copy(poids = listOf(1)) }
        assertFailsWith<IllegalArgumentException> { partage.copy(membres = listOf("alex", "alex")) }
        assertFailsWith<IllegalArgumentException> { partage.copy(payeur = "lou") }
        assertFailsWith<IllegalArgumentException> { partage.copy(poids = listOf(-1, 2)) }
        assertFailsWith<IllegalArgumentException> { partage.copy(poids = listOf(0, 0)) }
    }

    @Test
    fun remboursementValide() {
        val remboursement = Remboursement("r", "foyer", de = "sam", a = "alex", montant = euros(60), date = le23)
        assertEquals("alex", remboursement.a)
        assertFailsWith<IllegalArgumentException> { remboursement.copy(montant = Montant.ZERO) }
        assertFailsWith<IllegalArgumentException> { remboursement.copy(a = "sam") }
    }

    @Test
    fun rappelDesChequesSeptJoursParDefaut() {
        assertEquals(RappelCheques.SEPT_JOURS, RappelCheques.PAR_DEFAUT)
        assertEquals(listOf(1, 3, 7, 15), RappelCheques.entries.map { it.jours })
    }

    @Test
    fun montantsPlafonnesAUnMilliard() {
        // DA-042 (revue, point 11) : un montant absurde est refusé à la saisie, avant tout calcul.
        val max = MONTANT_SAISI_MAX
        val trop = max + Montant(1)
        assertEquals(euros(1_000_000_000), max)
        assertTrue(max.estUneSaisieValide())
        assertFalse(trop.estUneSaisieValide())
        assertFalse(Montant.ZERO.estUneSaisieValide())
        val depense = Depense("d", max, le23)
        assertFailsWith<IllegalArgumentException> { depense.copy(montant = trop) }
        val charge = Charge("c", "c", max, FrequenceCharge.ANNUELLE, dateAjout = le23)
        assertFailsWith<IllegalArgumentException> { charge.copy(montant = trop) }
        val revenu = Revenu("r", "r", max, NatureRevenu.FIXE, FrequenceRevenu.MENSUELLE, dateAjout = le23)
        assertFailsWith<IllegalArgumentException> { revenu.copy(montant = trop) }
        val versement = Versement("v", "p", max, le23)
        assertFailsWith<IllegalArgumentException> { versement.copy(montant = trop) }
        val remboursement = Remboursement("r", "f", "a", "b", max, le23)
        assertFailsWith<IllegalArgumentException> { remboursement.copy(montant = trop) }
        val projet = Projet("p", "p", 1, 10, cible = max, epargneDeDepart = max, dateCreation = le23)
        assertFailsWith<IllegalArgumentException> { projet.copy(cible = trop) }
        assertFailsWith<IllegalArgumentException> { projet.copy(epargneDeDepart = trop) }
        val profil = ProfilBudget(dateInstallation = le23, epargneGlobale = max)
        assertFailsWith<IllegalArgumentException> { profil.copy(epargneGlobale = trop) }
    }

    private fun LocalDate.plusJours(jours: Int) = plus(jours, DateTimeUnit.DAY)
}
