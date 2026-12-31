package app.finbud.core.domain

import app.finbud.core.domain.ExempleAlex.ALEX
import app.finbud.core.domain.ExempleAlex.SAM
import app.finbud.core.domain.ExempleAlex.assuranceAuto
import app.finbud.core.domain.ExempleAlex.aujourdhui
import app.finbud.core.domain.ExempleAlex.charges
import app.finbud.core.domain.ExempleAlex.chequeClub
import app.finbud.core.domain.ExempleAlex.depenseDuJour
import app.finbud.core.domain.ExempleAlex.depenses
import app.finbud.core.domain.ExempleAlex.novembre
import app.finbud.core.domain.ExempleAlex.prime
import app.finbud.core.domain.ExempleAlex.profil
import app.finbud.core.domain.ExempleAlex.projets
import app.finbud.core.domain.ExempleAlex.revenus
import app.finbud.core.domain.ExempleAlex.versements
import app.finbud.core.model.Charge
import app.finbud.core.model.Depense
import app.finbud.core.model.FrequenceCharge
import app.finbud.core.model.PaiementDiffere
import app.finbud.core.model.Partage
import app.finbud.core.model.Projet
import app.finbud.core.model.Versement
import app.finbud.core.money.Montant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Familles 1 à 3 de V2_13 §8 : exemple d'Alex au centime, budget du jour, prorata, santé. */
class EtatDuBudgetTest {
    private val alex = DonneesDuBudget(profil, charges, revenus, projets, versements, depenses)
    private val fige = figerLeMois(alex, aujourdhui)

    private fun etat(
        donnees: DonneesDuBudget = alex,
        jour: kotlinx.datetime.LocalDate = aujourdhui,
        mois: app.finbud.core.model.MoisBudgetaireFige = figerLeMois(donnees, jour),
    ) = etatDuBudget(mois, donnees, jour, ALEX)

    @Test
    fun exempleDeReferenceAuCentime() {
        val e = etat()
        assertEquals(centimes(154_486), e.budgetLibre, "B0")
        assertEquals(e.budgetLibre, e.budgetLibreCompte, "installé le 1er : pas de prorata")
        assertEquals(centimes(17_165), e.epargnePrevue, "E")
        assertEquals(centimes(10_000), e.depassementEpargne, "les 100 € ajoutés le 18/11")
        assertEquals(centimes(69_068), e.resteAVivre, "690,68 €")
        assertEquals(8, e.joursRestants)
        assertEquals(centimes(8_958), e.budgetDuJour, "(690,68 + 25,95) ÷ 8 = 89,58 €")
        assertEquals(Sante(45, ZoneSante.SEREINE), e.sante, "690,68 ÷ 1 544,86 = 45 %")
        assertEquals(Montant.ZERO, e.budgetDepasseDe)
        assertFalse(e.estAuProrata)
        // Lignes en plus de l'accueil : « + 150 € de revenus à venir », « Déjà engagé pour décembre : 300 € ».
        assertEquals(centimes(15_000), e.revenus.variablesAVenir)
        assertEquals(listOf(Engagement(novembre.suivant(), centimes(30_000))), e.dejaEngage)
        assertEquals(centimes(2_595), e.depenses.duJour, "« Aujourd'hui 25,95 € / 89,58 € »")
    }

    @Test
    fun sansLeVersementEnPlusLeResteSerait790() {
        val sansAjout = alex.copy(versements = versements.dropLast(1))
        assertEquals(centimes(79_068), etat(sansAjout).resteAVivre, "V2_13 §3 : 790,68 € avant les 100 € ajoutés")
    }

    @Test
    fun primeRecueOuPasEncore() {
        assertEquals(Montant.ZERO, etat().revenus.variablesRecus)
        val le28 = etat(jour = date(2026, 11, 28), mois = fige)
        assertEquals(centimes(15_000), le28.revenus.variablesRecus)
        assertEquals(centimes(84_068), le28.resteAVivre, "la prime reçue s'ajoute au reste")
        assertEquals(Sante(50, ZoneSante.SEREINE), le28.sante, "840,68 ÷ 1 694,86 = 49,6 % → 50 %")
        assertEquals(prime.montant, le28.revenus.variablesRecus)
    }

    @Test
    fun budgetConseilleDeLOnboarding() {
        assertEquals(centimes(5_150), budgetConseilleParJour(fige.b0DuPremierJour, novembre), "1 544,86 ÷ 30")
        val decembre = figerLeMois(alex, date(2026, 12, 1))
        assertEquals(centimes(4_983), budgetConseilleParJour(decembre.b0DuPremierJour, decembre.mois), "÷ 31")
    }

    @Test
    fun premierJourDeDecembreLeChequeEstDejaDeduit() {
        val e = etat(jour = date(2026, 12, 1))
        assertEquals(centimes(154_486), e.budgetLibre)
        assertEquals(centimes(30_000), e.depenses.personnelles, "chèque club débité le 05/12, déduit dès le 1er")
        assertEquals(31, e.joursRestants)
        assertEquals(centimes(4_016), e.budgetDuJour, "(1 544,86 − 300) ÷ 31 = 40,16 €")
        assertEquals(emptyList(), e.dejaEngage)
    }

    @Test
    fun premierMoisAuProrata() {
        // Installé le 23/11 (2.1b) : « 1er mois · 8 jours », 411,96 €, 51,50 € par jour.
        val installe = DonneesDuBudget(profil.copy(dateInstallation = aujourdhui), charges, revenus, projets)
        val e = etat(installe)
        assertTrue(e.estAuProrata)
        assertEquals(8, figerLeMois(installe, aujourdhui).joursDuProrata)
        assertEquals(centimes(154_486), e.budgetLibre, "B0 du mois entier")
        assertEquals(centimes(41_196), e.budgetLibreCompte, "1 544,86 × 8 ÷ 30")
        assertEquals(centimes(41_196), e.resteAVivre)
        assertEquals(centimes(5_150), e.budgetDuJour)
        assertEquals(Sante(100, ZoneSante.SEREINE), e.sante, "santé sur le B0 au prorata (question 2)")
        // Le mois suivant est entier.
        assertFalse(etat(installe, date(2026, 12, 1)).estAuProrata)
    }

    @Test
    fun auProrataLesVersementsSeComparentAEEntier() {
        // Question 2 : suivre son plan (171,65 €) le jour de l'installation ne coûte rien, même au prorata.
        val plan = versements.dropLast(1).map { it.copy(date = aujourdhui) }
        val installe = DonneesDuBudget(profil.copy(dateInstallation = aujourdhui), charges, revenus, projets, plan)
        assertEquals(centimes(41_196), etat(installe).resteAVivre)
        val enPlus = installe.copy(versements = plan + Versement("v", "Voyage Japon", centimes(1_000), aujourdhui))
        assertEquals(centimes(40_196), etat(enPlus).resteAVivre)
    }

    @Test
    fun auProrataLesDepensesDAvantLInstallationNeComptentPas() {
        val installe = alex.copy(profil = profil.copy(dateInstallation = aujourdhui))
        val e = etat(installe)
        // Comptent : pharmacie 25,95 + chèque plombier 120 (débit le 27/11) ; pas les achats du 1er au 22/11.
        assertEquals(centimes(14_595), e.depenses.personnelles)
        assertEquals(Montant.ZERO, e.depenses.partPartagee, "courses communes du 15/11")
        assertEquals(centimes(26_601), e.resteAVivre, "411,96 − 145,95 ; versements des 2 et 18/11 ignorés (DA-042)")
    }

    @Test
    fun b0RecalculeMaisEFigeEnCoursDeMois() {
        // Question 1 : une charge ajoutée le 23/11 change B0 tout de suite ; un projet créé le 23/11 attend décembre.
        val gym = Charge("Salle", "Salle", centimes(3_000), FrequenceCharge.MENSUELLE, dateAjout = aujourdhui)
        val voiture =
            Projet("Voiture", "Voiture", 4, 10, centimes(600_000), date(2027, 10, 1), dateCreation = aujourdhui)
        val modifie = alex.copy(charges = charges + gym, projets = projets + voiture)
        val e = etatDuBudget(fige, modifie, aujourdhui, ALEX)
        assertEquals(centimes(151_486), e.budgetLibre)
        assertEquals(centimes(17_165), e.epargnePrevue, "E figé le 1er")
        assertEquals(centimes(154_486), fige.b0DuPremierJour, "gardé pour 1.6 et le bilan")
        assertTrue(figerLeMois(modifie, date(2026, 12, 1)).epargnePrevue > centimes(17_165), "décembre")
    }

    @Test
    fun budgetDepasse() {
        val grosAchat = Depense("TV", centimes(80_000), date(2026, 11, 22))
        val e = etat(alex.copy(depenses = depenses + grosAchat))
        assertEquals(centimes(-10_932), e.resteAVivre)
        assertEquals(centimes(10_932), e.budgetDepasseDe, "« Budget du mois dépassé de 109,32 € »")
        assertEquals(Montant.ZERO, e.budgetDuJour)
        assertEquals(Sante(0, ZoneSante.ALERTE), e.sante)
    }

    @Test
    fun budgetDuJourCasLimites() {
        assertEquals(centimes(5_000), budgetDuJour(centimes(5_000), Montant.ZERO, 1), "le dernier jour, ÷ 1")
        assertEquals(centimes(3_334), budgetDuJour(centimes(10_001), Montant.ZERO, 3), "33,337 → 33,34")
        assertEquals(centimes(1), budgetDuJour(centimes(-2_000), centimes(2_001), 1), "reste + Dj, pas reste seul")
        assertEquals(Montant.ZERO, budgetDuJour(centimes(-5_000), centimes(1_000), 4))
        assertFailsWith<IllegalArgumentException> { budgetDuJour(centimes(1), Montant.ZERO, 0) }
        assertEquals(
            centimes(84_068),
            etat(jour = date(2026, 11, 30), mois = fige).budgetDuJour,
            "dernier jour : tout le reste, prime reçue",
        )
    }

    @Test
    fun santeArrondiEtZones() {
        val base = centimes(100_000)

        fun zone(pourMille: Long) = sante(centimes(pourMille * 100), base)
        assertEquals(Sante(41, ZoneSante.SEREINE), zone(405), "40,5 % → 41 % : Sereine")
        assertEquals(Sante(40, ZoneSante.VIGILANTE), zone(404), "40,4 % → 40 % : Vigilante (lu sur l'affiché)")
        assertEquals(Sante(15, ZoneSante.VIGILANTE), zone(145), "14,5 % → 15 %")
        assertEquals(Sante(14, ZoneSante.ALERTE), zone(144))
        assertEquals(Sante(0, ZoneSante.ALERTE), sante(centimes(-1), base), "reste négatif → 0 %")
        assertEquals(Sante(100, ZoneSante.SEREINE), sante(centimes(200_000), base), "plafonné à 100 %")
        assertNull(sante(centimes(1_000), Montant.ZERO), "sans revenu : pas de pourcentage")
        assertNull(sante(centimes(1_000), centimes(-1)))
    }

    @Test
    fun sansRevenuPasDeSante() {
        val e = etat(alex.copy(revenus = emptyList(), depenses = emptyList(), versements = emptyList()))
        assertTrue(e.budgetLibre.estNegatif)
        assertNull(e.sante)
    }

    @Test
    fun jourHorsDuMoisFigeRefuse() {
        assertFailsWith<IllegalArgumentException> { etatDuBudget(fige, alex, date(2026, 12, 1), ALEX) }
    }

    @Test
    fun leBudgetDuJourNeBougePasDansLaJournee() {
        // Propriété (point 21) : tout achat fait aujourd'hui — immédiat, chèque de ce mois ou d'un autre, partagé
        // ou non — laisse le budget du jour inchangé ; seul le reste baisse.
        val hasard = Random(20_261_231)
        val reference = etat().budgetDuJour
        repeat(300) { n ->
            val achats =
                List(hasard.nextInt(1, 6)) { i ->
                    val debit =
                        when (hasard.nextInt(3)) {
                            0 -> null
                            1 -> PaiementDiffere(date(2026, 11, hasard.nextInt(24, 31)))
                            else -> PaiementDiffere(date(2026, 12, hasard.nextInt(1, 32)))
                        }
                    val partage =
                        Partage(
                            "foyer",
                            listOf(ALEX, SAM),
                            listOf(hasard.nextLong(0, 4), 1),
                            if (hasard.nextBoolean()) ALEX else SAM,
                        ).takeIf { hasard.nextBoolean() }
                    Depense("a$n-$i", centimes(hasard.nextLong(1, 50_000)), aujourdhui, debit, partage)
                }
            // Versements faits aujourd'hui (au-delà de E : déjà dépassé depuis le 18/11), revue point 8.
            val verses =
                List(
                    hasard.nextInt(0, 3),
                ) { i -> Versement("v$n-$i", "Voyage Japon", centimes(hasard.nextLong(1, 30_000)), aujourdhui) }
            assertEquals(
                reference,
                etat(alex.copy(depenses = depenses + achats, versements = versements + verses)).budgetDuJour,
            )
        }
    }

    @Test
    fun lOrdreDesDonneesNeChangeRien() {
        val hasard = Random(31_122_026)
        val reference = etat()
        repeat(100) {
            val melange =
                DonneesDuBudget(
                    profil,
                    charges.shuffled(hasard),
                    revenus.shuffled(hasard),
                    projets.shuffled(hasard),
                    versements.shuffled(hasard),
                    depenses.shuffled(hasard),
                )
            assertEquals(reference, etat(melange))
        }
    }

    @Test
    fun santeToujoursEntre0Et100() {
        val hasard = Random(7)
        repeat(5_000) {
            val base = hasard.nextLong(1, 10_000_000)
            val reste = hasard.nextLong(-10_000_000, 20_000_000)
            val s = sante(centimes(reste), centimes(base))!!
            // Calcul indépendant en entiers : arrondi demi vers le haut de reste × 100 ÷ base, borné à 0..100.
            val attendu = if (reste <= 0) 0L else minOf(100L, (reste * 200 + base) / (base * 2))
            assertEquals(attendu.toInt(), s.pourcentage, "reste $reste, base $base")
            assertEquals(
                when {
                    s.pourcentage > 40 -> ZoneSante.SEREINE
                    s.pourcentage >= 15 -> ZoneSante.VIGILANTE
                    else -> ZoneSante.ALERTE
                },
                s.zone,
            )
        }
    }

    @Test
    fun chequeClubAnnuleRienDEngage() {
        val annule = depenses.map { if (it == chequeClub) it.annulerCheque() else it }
        assertEquals(emptyList(), etat(alex.copy(depenses = annule)).dejaEngage)
        assertEquals(depenseDuJour.montant, etat().depenses.duJour)
    }

    // ---- Corrections de la revue de clôture (DA-042) ----

    @Test
    fun auProrataLeRattrapageCompteEnEntier() {
        // Installé le 23/11, assurance auto (261,06 € par trimestre) ajoutée le 23/11 et prélevée le 25/11 :
        // rattrapage 174,04 € (V2_13 §4) déduit en entier, le reste de B0 au prorata.
        val auto = assuranceAuto.copy(datePrelevement = date(2026, 11, 25), dateAjout = aujourdhui)
        val chargesAuto = charges.map { if (it.id == auto.id) auto else it }
        val installe = DonneesDuBudget(profil.copy(dateInstallation = aujourdhui), chargesAuto, revenus, projets)
        val e = etat(installe)
        assertEquals(centimes(137_082), e.budgetLibre, "1 544,86 − 174,04")
        assertEquals(centimes(23_792), e.budgetLibreCompte, "1 544,86 × 8 ÷ 30 − 174,04 = 411,96 − 174,04")
        assertEquals(centimes(2_974), e.budgetDuJour)
        // Hors du premier mois, rien ne change : (B0 + R) × N ÷ N − R = B0.
        val entier = alex.copy(charges = chargesAuto.map { it.copy(dateAjout = date(2026, 11, 1)) })
        assertEquals(etat(entier).budgetLibre, etat(entier).budgetLibreCompte)
    }

    @Test
    fun versementsDAvantLInstallationNeComptentPas() {
        val installe = DonneesDuBudget(profil.copy(dateInstallation = aujourdhui), charges, revenus, projets)
        val avant =
            installe.copy(
                versements = listOf(Versement("v", "Voyage Japon", centimes(50_000), date(2026, 11, 10))),
            )
        assertEquals(centimes(41_196), etat(avant).resteAVivre, "le 10/11 : avant l'installation")
        val apres = installe.copy(versements = listOf(Versement("v", "Voyage Japon", centimes(50_000), aujourdhui)))
        assertEquals(centimes(8_361), etat(apres).resteAVivre, "411,96 − (500 − 171,65)")
    }

    @Test
    fun unVersementEnPlusAujourdhuiNeChangePasLeBudgetDuJour() {
        // Les 100 € ajoutés le 23/11 au lieu du 18/11 : le matin, (790,68 + 25,95) ÷ 8 = 102,08 € ; après, pareil.
        val matin = alex.copy(versements = versements.dropLast(1))
        val apres = alex.copy(versements = versements.dropLast(1) + versements.last().copy(date = aujourdhui))
        assertEquals(centimes(10_208), etat(matin).budgetDuJour)
        assertEquals(centimes(10_208), etat(apres).budgetDuJour)
        assertEquals(centimes(10_000), etat(apres).depassementDuJour)
        assertEquals(centimes(69_068), etat(apres).resteAVivre, "le reste, lui, baisse tout de suite")
        assertEquals(Montant.ZERO, etat().depassementDuJour, "versé le 18/11 : rien aujourd'hui")
    }

    @Test
    fun jourDAvantLInstallationSansPlantage() {
        // Installé le 01/12, mais le téléphone affiche le 30/11 (fuseau changé) : on calcule au 01/12.
        val installe = alex.copy(profil = profil.copy(dateInstallation = date(2026, 12, 1)))
        val e = etat(installe, date(2026, 11, 30))
        assertEquals(date(2026, 12, 1), e.mois.debut)
        assertEquals(31, e.joursRestants)
        assertFalse(e.estAuProrata)
    }

    @Test
    fun budgetConseilleJamaisNegatif() {
        assertEquals(Montant.ZERO, budgetConseilleParJour(centimes(-30_000), novembre), "comme l'accueil")
    }

    @Test
    fun identifiantsEnDoubleRefuses() {
        assertFailsWith<IllegalArgumentException> { alex.copy(projets = projets + projets.first()) }
        assertFailsWith<IllegalArgumentException> { alex.copy(depenses = depenses + depenses.first()) }
        assertFailsWith<IllegalArgumentException> { alex.copy(charges = charges + charges.first()) }
        assertFailsWith<IllegalArgumentException> { alex.copy(revenus = revenus + revenus.first()) }
        assertFailsWith<IllegalArgumentException> { alex.copy(versements = versements + versements.first()) }
        assertFailsWith<IllegalArgumentException> {
            repartirEpargneGlobale(
                centimes(10_000),
                projets + projets.first(),
            )
        }
    }

    @Test
    fun moisDeFevrierSalaireLe31EtChangementDAnnee() {
        // Famille 2 de V2_13 §8 vue par le moteur : 3 100 € de salaire, rien d'autre.
        fun budget(
            jourDebut: Int,
            jour: kotlinx.datetime.LocalDate,
        ): EtatDuBudget {
            val salaire3100 = ExempleAlex.salaire.copy(montant = centimes(310_000))
            val p = profil.copy(jourDebutMois = jourDebut, epargneGlobale = Montant.ZERO)
            return etat(DonneesDuBudget(p, revenus = listOf(salaire3100)), jour)
        }
        assertEquals(centimes(11_071), budget(1, date(2027, 2, 1)).budgetDuJour, "÷ 28")
        assertEquals(centimes(10_690), budget(1, date(2028, 2, 1)).budgetDuJour, "÷ 29 (année bissextile)")
        // Salaire le 31 : le mois de janvier 2027 va du 31/01 au 27/02 ; le 27/02, on divise par 1.
        val fin = budget(31, date(2027, 2, 27))
        assertEquals(date(2027, 1, 31), fin.mois.debut)
        assertEquals(1, fin.joursRestants)
        assertEquals(centimes(310_000), fin.budgetDuJour)
        // Le 28/02 commence le mois suivant (jusqu'au 30/03, 31 jours).
        assertEquals(centimes(10_000), budget(31, date(2027, 2, 28)).budgetDuJour)
        // Mois du 15/12/2026 au 14/01/2027 : le 31/12, il reste 15 jours.
        val aCheval = budget(15, date(2026, 12, 31))
        assertEquals(15, aCheval.joursRestants)
        assertEquals(centimes(20_667), aCheval.budgetDuJour)
    }
}
