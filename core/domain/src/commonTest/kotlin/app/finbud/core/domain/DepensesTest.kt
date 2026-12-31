package app.finbud.core.domain

import app.finbud.core.domain.ExempleAlex.ALEX
import app.finbud.core.domain.ExempleAlex.SAM
import app.finbud.core.domain.ExempleAlex.aujourdhui
import app.finbud.core.domain.ExempleAlex.chequeClub
import app.finbud.core.domain.ExempleAlex.chequePlombier
import app.finbud.core.domain.ExempleAlex.coursesCommunes
import app.finbud.core.domain.ExempleAlex.depenses
import app.finbud.core.domain.ExempleAlex.installation
import app.finbud.core.domain.ExempleAlex.novembre
import app.finbud.core.model.Depense
import app.finbud.core.model.PaiementDiffere
import app.finbud.core.model.Partage
import app.finbud.core.money.Montant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/** Famille 7 de V2_13 §8 (où compte chaque dépense) et dépenses d'Alex au 23/11. */
class DepensesTest {
    private fun vues(
        liste: List<Depense>,
        jour: kotlinx.datetime.LocalDate = aujourdhui,
    ) = depensesDuMois(liste, novembre, jour, installation, ALEX)

    @Test
    fun alexLe23() {
        val vus = vues(depenses)
        assertEquals(centimes(69_418), vus.personnelles, "548,23 + 25,95 + chèque plombier 120")
        assertEquals(centimes(6_000), vus.partPartagee, "sa part des courses communes")
        assertEquals(centimes(2_595), vus.duJour, "« Aujourd'hui 25,95 € »")
        assertEquals(centimes(75_418), vus.total)
    }

    @Test
    fun chequeDuMoisSuivantDejaEngagePourDecembre() {
        assertEquals(listOf(Engagement(novembre.suivant(), centimes(30_000))), dejaEngage(depenses, novembre, ALEX))
        val decembre = depensesDuMois(depenses, novembre.suivant(), date(2026, 12, 1), installation, ALEX)
        assertEquals(centimes(30_000), decembre.personnelles, "compté dès le 1er décembre")
        assertEquals(emptyList(), dejaEngage(depenses.filter { it != chequeClub }, novembre, ALEX), "rien à afficher")
    }

    @Test
    fun reportQuiChangeDeMois() {
        val reporte = depenses.map { if (it == chequePlombier) it.reporter(date(2026, 12, 2)) else it }
        assertEquals(centimes(57_418), vues(reporte).personnelles, "les 120 € quittent novembre")
        assertEquals(centimes(42_000), dejaEngage(reporte, novembre, ALEX).single().montant)
        // Un report d'un mois futur vers le mois courant rend le montant au mois courant.
        val ramene = depenses.map { if (it == chequeClub) it.reporter(date(2026, 11, 29)) else it }
        assertEquals(centimes(99_418), vues(ramene).personnelles)
    }

    @Test
    fun encaissePlusTot() {
        val encaisse = depenses.map { if (it == chequeClub) it.marquerDebite(date(2026, 11, 22)) else it }
        assertEquals(centimes(99_418), vues(encaisse).personnelles, "les 300 € passent en novembre")
        assertEquals(emptyList(), dejaEngage(encaisse, novembre, ALEX))
    }

    @Test
    fun annulationSortDesTotaux() {
        val annules = depenses.map { if (it.paiementDiffere != null) it.annulerCheque() else it }
        assertEquals(centimes(57_418), vues(annules).personnelles)
        assertEquals(emptyList(), dejaEngage(annules, novembre, ALEX))
    }

    @Test
    fun montantCorrigeToutEstRecalcule() {
        val corrige = depenses.map { if (it == chequePlombier) it.copy(montant = centimes(11_500)) else it }
        assertEquals(centimes(68_918), vues(corrige).personnelles)
    }

    @Test
    fun achatDuJourAvecUnChequeQuiCompteCeMois() {
        val chequeDuJour = Depense("c", centimes(4_000), aujourdhui, PaiementDiffere(date(2026, 11, 28)))
        assertEquals(centimes(4_000), vues(listOf(chequeDuJour)).duJour, "compte dans le mois courant")
        val chequeDecembre = chequeDuJour.copy(paiementDiffere = PaiementDiffere(date(2026, 12, 3)))
        assertEquals(Montant.ZERO, vues(listOf(chequeDecembre)).duJour, "compte en décembre : pas « aujourd'hui »")
    }

    @Test
    fun chequePartagePartDeChacunAuDebit() {
        // Chèque partagé de 200 € à 50/50, acheté le 20/11, débité le 05/12 : 100 € comptent en décembre pour chacun.
        val partage = Partage("foyer", listOf(ALEX, SAM), listOf(1, 1), payeur = ALEX)
        val cheque = Depense("cp", centimes(20_000), date(2026, 11, 20), PaiementDiffere(date(2026, 12, 5)), partage)
        assertEquals(Montant.ZERO, vues(listOf(cheque)).partPartagee)
        assertEquals(centimes(10_000), dejaEngage(listOf(cheque), novembre, ALEX).single().montant)
        assertEquals(centimes(10_000), dejaEngage(listOf(cheque), novembre, SAM).single().montant)
        val decembre = depensesDuMois(listOf(cheque), novembre.suivant(), date(2026, 12, 6), installation, SAM)
        assertEquals(centimes(10_000), decembre.partPartagee)
    }

    @Test
    fun maPartSelonLePartage() {
        assertEquals(chequePlombier.montant, maPart(chequePlombier, ALEX), "dépense personnelle")
        assertEquals(centimes(6_000), maPart(coursesCommunes, SAM))
        assertEquals(Montant.ZERO, maPart(coursesCommunes, "quelqu'un d'autre"))
        // 100 % pour le proche, payé par Alex : rien pour Alex.
        val pourSam = coursesCommunes.copy(partage = Partage("foyer", listOf(ALEX, SAM), listOf(0, 1), ALEX))
        assertEquals(Montant.ZERO, maPart(pourSam, ALEX))
        assertEquals(centimes(12_000), maPart(pourSam, SAM))
        // 10,00 € en trois, payé par Alex : 3,34 € pour Alex, 3,33 € pour les autres (DA-017).
        val trois =
            Depense(
                "t",
                centimes(1_000),
                aujourdhui,
                partage = Partage("f", listOf(ALEX, SAM, "lou"), listOf(1, 1, 1), ALEX),
            )
        assertEquals(listOf(334L, 333L, 333L), listOf(ALEX, SAM, "lou").map { maPart(trois, it).centimes })
    }

    @Test
    fun partageSansMoiNeCompteNiNEngage() {
        val entreAutres = Partage("foyer", listOf(SAM, "lou"), listOf(1, 1), payeur = SAM)
        val cheque = Depense("x", centimes(5_000), date(2026, 11, 20), PaiementDiffere(date(2026, 12, 5)), entreAutres)
        assertEquals(emptyList(), dejaEngage(listOf(cheque), novembre, ALEX))
    }

    @Test
    fun avantLInstallationNeComptePas() {
        // Installé le 23/11 (prorata) : une dépense saisie avec la date du 20/11 reste visible mais ne compte pas.
        val avant = Depense("a", centimes(5_000), date(2026, 11, 20))
        val vus = depensesDuMois(listOf(avant), novembre, aujourdhui, date(2026, 11, 23), ALEX)
        assertEquals(Montant.ZERO, vus.personnelles)
        assertEquals(
            Montant.ZERO,
            depensesDuMois(listOf(avant), novembre.precedent(), date(2026, 10, 31), installation, ALEX).total,
        )
    }

    @Test
    fun lOrdreDeSaisieNeChangeRien() {
        val hasard = Random(20_261_231)
        val reference = vues(depenses)
        repeat(200) {
            val melange = depenses.shuffled(hasard)
            assertEquals(reference, vues(melange))
            assertEquals(dejaEngage(depenses, novembre, ALEX), dejaEngage(melange, novembre, ALEX))
        }
    }

    @Test
    fun plusieursMoisEngagesDansLOrdre() {
        val fevrier = Depense("f", centimes(1_000), date(2026, 11, 21), PaiementDiffere(date(2027, 2, 3)))
        val janvier = Depense("j", centimes(2_000), date(2026, 11, 21), PaiementDiffere(date(2027, 1, 3)))
        val engages = dejaEngage(listOf(fevrier, janvier, chequeClub), novembre, ALEX)
        assertEquals(listOf(date(2026, 12, 1), date(2027, 1, 1), date(2027, 2, 1)), engages.map { it.mois.debut })
    }
}
