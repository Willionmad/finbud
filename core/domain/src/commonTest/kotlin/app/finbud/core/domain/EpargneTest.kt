package app.finbud.core.domain

import app.finbud.core.domain.ExempleAlex.novembre
import app.finbud.core.domain.ExempleAlex.profil
import app.finbud.core.domain.ExempleAlex.projets
import app.finbud.core.model.Projet
import app.finbud.core.model.Versement
import app.finbud.core.money.Montant
import app.finbud.core.money.somme
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Famille 6 de V2_13 §8 : épargne prévue, dépassement, nouvelle mensualité, nouveau projet en cours de mois. */
class EpargneTest {
    /** Projet Voiture de V2_13 §3 : cible 6 000 €, 2 000 € épargnés, échéance octobre 2027. */
    private val voiture =
        Projet(
            "Voiture",
            "Voiture",
            priorite = 1,
            partEpargne = 100,
            cible = centimes(600_000),
            dateCible = date(2027, 10, 1),
            epargneDeDepart = centimes(200_000),
            dateCreation = date(2026, 10, 3),
        )
    private val versementsVoiture =
        listOf(
            Versement("1", "Voiture", centimes(33_333), date(2026, 11, 2)),
            Versement("2", "Voiture", centimes(100_000), date(2026, 11, 18)),
        )

    @Test
    fun epargneGlobaleDAlex85Euros82Puis51Euros50Puis34Euros33() {
        val parts = repartirEpargneGlobale(centimes(17_165), projets)
        assertEquals(centimes(8_582), parts["Voyage Japon"])
        assertEquals(centimes(5_150), parts["Fonds d'urgence"])
        assertEquals(centimes(3_433), parts["Achat immobilier"])
        assertEquals(parts, repartirEpargneGlobale(centimes(17_165), projets.reversed()), "l'ordre ne change rien")
        assertEquals(emptyMap(), repartirEpargneGlobale(centimes(17_165), emptyList()))
    }

    @Test
    fun epargnePrevueDAlex171Euros65() {
        assertEquals(centimes(17_165), epargnePrevue(profil, projets, emptyList(), novembre))
        val etats = mensualites(profil, projets, emptyList(), novembre).map { it.etat }.toSet()
        assertEquals(setOf(EtatMensualite.PART_EPARGNE_GLOBALE), etats)
    }

    @Test
    fun ecartPorteParLaPlusGrossePartSiLaPrioriteUneDevenaitNegative() {
        // 0,10 € en 1 / 9 / 45 / 45 % : 0 · 1 · 5 · 5 = 11 centimes, un de trop ; la priorité 1 a 0.
        val petits =
            listOf(1, 9, 45, 45).mapIndexed { i, part ->
                Projet("p$i", "p$i", priorite = i + 1, partEpargne = part, dateCreation = date(2026, 1, 1))
            }
        val parts = repartirEpargneGlobale(centimes(10), petits)
        assertEquals(listOf(0L, 1L, 4L, 5L), petits.map { parts.getValue(it.id).centimes })
    }

    @Test
    fun repartitionToujoursExacteEtPositive() {
        val hasard = Random(20_261_231)
        repeat(5_000) {
            val nombre = hasard.nextInt(1, Projet.PROJETS_MAX + 1)
            // Parts d'au moins 1 % qui font 100 % (A6).
            val coupures = (1 until 100).shuffled(hasard).take(nombre - 1).sorted()
            val bornes = listOf(0) + coupures + listOf(100)
            val liste =
                List(nombre) { i ->
                    Projet(
                        "p$i",
                        "p$i",
                        priorite = i + 1,
                        partEpargne = bornes[i + 1] - bornes[i],
                        dateCreation = date(2026, 1, 1),
                    )
                }
            val epargne = centimes(hasard.nextLong(0, 10_000_000))
            val parts = repartirEpargneGlobale(epargne, liste.shuffled(hasard))
            assertEquals(epargne, parts.values.somme(), "somme exacte")
            assertTrue(parts.values.all { !it.estNegatif }, "aucune part négative")
        }
    }

    @Test
    fun voiture333Euros33Puis242Euros42() {
        val avecVoiture = profil.copy(epargneGlobale = Montant.ZERO)
        val enNovembre = mensualites(avecVoiture, listOf(voiture), versementsVoiture, novembre).single()
        assertEquals(centimes(33_333), enNovembre.montant, "4 000 € ÷ 12 mois")
        assertEquals(EtatMensualite.CONSEILLEE, enNovembre.etat)

        val decembre = novembre.suivant()
        assertEquals(centimes(333_333), epargneAuDebutDuMois(voiture, versementsVoiture, decembre))
        val enDecembre = mensualites(avecVoiture, listOf(voiture), versementsVoiture, decembre).single()
        assertEquals(centimes(24_242), enDecembre.montant, "(6 000 − 3 333,33) ÷ 11")
        assertEquals(centimes(9_091), enNovembre.montant - enDecembre.montant, "90,91 € libérés par mois")

        // Les 1 000 € ajoutés le 18/11 sont déduits de novembre, une seule fois.
        val verse = versementsDuMois(versementsVoiture, novembre)
        assertEquals(centimes(100_000), depassementEpargne(verse, enNovembre.montant))
        assertEquals(
            Montant.ZERO,
            depassementEpargne(versementsDuMois(versementsVoiture, decembre), enDecembre.montant),
        )
    }

    @Test
    fun mensualiteArrondieAuPlusProche() {
        // 1 000 € en 6 mois (novembre à avril) = 166,666… → 166,67 € (question 7), pas 166,66 €.
        val tele = voiture.copy(cible = centimes(100_000), epargneDeDepart = Montant.ZERO, dateCible = date(2027, 4, 1))
        val mensualite = mensualites(profil.copy(epargneGlobale = Montant.ZERO), listOf(tele), emptyList(), novembre)
        assertEquals(centimes(16_667), mensualite.single().montant)
    }

    @Test
    fun versementsJusquAEpargnePrevueSansEffetAuDelaDeduits() {
        val e = centimes(17_165)
        assertEquals(Montant.ZERO, depassementEpargne(centimes(10_000), e), "moins que prévu")
        assertEquals(Montant.ZERO, depassementEpargne(e, e), "exactement le plan")
        assertEquals(centimes(10_000), depassementEpargne(centimes(27_165), e), "100 € ajoutés en plus")
    }

    @Test
    fun nouveauProjetEnCoursDeMoisCompteLeMoisSuivant() {
        val velo = Projet("Vélo", "Vélo", priorite = 4, partEpargne = 10, dateCreation = date(2026, 12, 10))
        val decembre = novembre.suivant()
        assertFalse(compteDansLEpargnePrevue(velo, profil, decembre))
        assertTrue(compteDansLEpargnePrevue(velo, profil, decembre.suivant()))
        assertTrue(mensualites(profil, projets + velo, emptyList(), decembre).none { it.projetId == "Vélo" })
        // Ses versements de décembre comptent comme un dépassement.
        val versementVelo = listOf(Versement("v", "Vélo", centimes(5_000), date(2026, 12, 12)))
        assertEquals(centimes(5_000), versementsDuMois(versementVelo, decembre))
    }

    @Test
    fun projetsDeLOnboardingCompteDesLePremierMois() {
        assertTrue(projets.all { compteDansLEpargnePrevue(it, profil, novembre) })
    }

    @Test
    fun cibleAtteinteOuEcheanceDepassee() {
        val avecVoiture = profil.copy(epargneGlobale = Montant.ZERO)
        val atteinte = voiture.copy(epargneDeDepart = centimes(600_000))
        assertEquals(
            Mensualite("Voiture", Montant.ZERO, EtatMensualite.CIBLE_ATTEINTE),
            mensualites(avecVoiture, listOf(atteinte), emptyList(), novembre).single(),
        )
        val depassee = voiture.copy(dateCible = date(2026, 10, 31))
        assertEquals(
            Mensualite("Voiture", Montant.ZERO, EtatMensualite.ECHEANCE_DEPASSEE),
            mensualites(avecVoiture, listOf(depassee), emptyList(), novembre).single(),
        )
        assertEquals(
            centimes(400_000),
            mensualites(
                avecVoiture,
                listOf(voiture.copy(dateCible = date(2026, 11, 30))),
                emptyList(),
                novembre,
            ).single().montant,
            "dernier mois : tout le reste",
        )
    }

    @Test
    fun cibleSansDateCibleRecoitSaPartDeLEpargneGlobale() {
        val sansDate = voiture.copy(dateCible = null)
        val mensualite = mensualites(profil, listOf(sansDate), emptyList(), novembre).single()
        assertEquals(EtatMensualite.PART_EPARGNE_GLOBALE, mensualite.etat)
        assertEquals(centimes(17_165), mensualite.montant, "100 % de l'épargne globale")
        assertEquals(
            EtatMensualite.PART_EPARGNE_GLOBALE,
            mensualites(profil, listOf(voiture.copy(cible = null)), emptyList(), novembre).single().etat,
        )
    }
}
