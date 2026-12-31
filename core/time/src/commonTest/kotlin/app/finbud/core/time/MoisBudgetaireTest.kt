package app.finbud.core.time

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Mois budgétaire (A4, A23 point 21, V2_13 §2 et §8 famille 2). */
class MoisBudgetaireTest {
    private fun date(
        annee: Int,
        mois: Int,
        jour: Int,
    ) = LocalDate(annee, mois, jour)

    @Test
    fun exempleDAlexNovembreDu1erAu30() {
        val novembre = MoisBudgetaire.contenant(date(2026, 11, 23), jourDebut = 1)
        assertEquals(date(2026, 11, 1), novembre.debut)
        assertEquals(date(2026, 11, 30), novembre.fin)
        assertEquals(30, novembre.nombreDeJours)
        assertEquals(8, novembre.joursRestants(date(2026, 11, 23)), "le 23/11, il reste 8 jours")
    }

    @Test
    fun decembreA31Jours() {
        val decembre = MoisBudgetaire.contenant(date(2026, 12, 1), 1)
        assertEquals(31, decembre.nombreDeJours, "décembre : 31 jours, plus jamais 30 par principe")
        assertEquals(31, decembre.joursRestants(date(2026, 12, 1)), "premier jour : le mois entier")
    }

    @Test
    fun dernierJourOnDiviseParUn() {
        val novembre = MoisBudgetaire.contenant(date(2026, 11, 1), 1)
        assertEquals(1, novembre.joursRestants(date(2026, 11, 30)))
    }

    @Test
    fun fevrierDe28EtDe29Jours() {
        assertEquals(28, MoisBudgetaire.contenant(date(2027, 2, 14), 1).nombreDeJours)
        assertEquals(29, MoisBudgetaire.contenant(date(2028, 2, 14), 1).nombreDeJours, "2028 est bissextile")
    }

    @Test
    fun salaireLe31EnNovembreLeMoisCommenceLe30() {
        // Le 31 n'existe pas en novembre : le mois commence le dernier jour (A23).
        val mois = MoisBudgetaire.contenant(date(2026, 11, 30), 31)
        assertEquals(date(2026, 11, 30), mois.debut)
        assertEquals(date(2026, 12, 30), mois.fin, "décembre a un 31 : le mois suivant commence le 31/12")
        assertEquals(31, mois.nombreDeJours)

        val avant = MoisBudgetaire.contenant(date(2026, 11, 15), 31)
        assertEquals(date(2026, 10, 31), avant.debut)
        assertEquals(date(2026, 11, 29), avant.fin)
        assertEquals(30, avant.nombreDeJours)
    }

    @Test
    fun salaireLe31AutourDeFevrier() {
        val janvier = MoisBudgetaire.contenant(date(2027, 2, 1), 31)
        assertEquals(date(2027, 1, 31), janvier.debut)
        assertEquals(date(2027, 2, 27), janvier.fin, "le mois suivant commence le 28/02, dernier jour de février")
        assertEquals(28, janvier.nombreDeJours)
        assertEquals(date(2027, 2, 28), janvier.suivant().debut)
        assertEquals(date(2027, 3, 30), janvier.suivant().fin)
    }

    @Test
    fun quinzaineDu16AChevalSurLAnnee() {
        val mois = MoisBudgetaire.contenant(date(2027, 1, 10), 16)
        assertEquals(date(2026, 12, 16), mois.debut)
        assertEquals(date(2027, 1, 15), mois.fin)
        assertEquals(31, mois.nombreDeJours)
        assertEquals(mois, MoisBudgetaire.contenant(date(2026, 12, 16), 16), "le jour de début est dans le mois")
    }

    @Test
    fun salaireLe28MoisDu28Au27() {
        // V2_13 §4 : « un salaire versé en avance reste rattaché au mois qui commence le 28 ».
        val mois = MoisBudgetaire.contenant(date(2026, 11, 28), 28)
        assertEquals(date(2026, 11, 28), mois.debut)
        assertEquals(date(2026, 12, 27), mois.fin)
        assertFalse(date(2026, 11, 27) in mois, "la veille appartient au mois précédent")
        assertTrue(date(2026, 12, 27) in mois)
    }

    @Test
    fun suivantEtPrecedentSEnchainent() {
        val novembre = MoisBudgetaire.contenant(date(2026, 11, 23), 1)
        assertEquals(date(2026, 12, 1), novembre.suivant().debut)
        assertEquals(date(2026, 10, 1), novembre.precedent().debut)
        assertEquals(novembre, novembre.suivant().precedent())
        assertEquals(date(2027, 1, 1), novembre.suivant().suivant().debut, "passage à l'année suivante")
    }

    @Test
    fun joursRestantsHorsDuMoisRefuses() {
        val novembre = MoisBudgetaire.contenant(date(2026, 11, 23), 1)
        assertFailsWith<IllegalArgumentException> { novembre.joursRestants(date(2026, 12, 1)) }
        assertFailsWith<IllegalArgumentException> { novembre.joursRestants(date(2026, 10, 31)) }
    }

    @Test
    fun jourDeDebutHorsLimitesRefuse() {
        assertFailsWith<IllegalArgumentException> { MoisBudgetaire.contenant(date(2026, 11, 23), 0) }
        assertFailsWith<IllegalArgumentException> { MoisBudgetaire.contenant(date(2026, 11, 23), 32) }
    }

    @Test
    fun premierMoisAuProrata() {
        val novembre = MoisBudgetaire.contenant(date(2026, 11, 23), 1)
        // Installation le 23/11 : 8 jours sur 30 (V2_13 §2 : 1 544,86 × 8 ÷ 30 = 411,96 €).
        assertEquals(8, novembre.joursDuProrata(date(2026, 11, 23)))
        assertEquals(30, novembre.joursDuProrata(date(2026, 11, 1)), "installé le 1er : mois entier")
        assertEquals(31, novembre.suivant().joursDuProrata(date(2026, 11, 23)), "mois suivants : entiers")
        assertFailsWith<IllegalArgumentException> { novembre.precedent().joursDuProrata(date(2026, 11, 23)) }
    }

    @Test
    fun nombreDeMoisJusquALaDateCible() {
        val novembre = MoisBudgetaire.contenant(date(2026, 11, 18), 1)
        // Projet Voiture, échéance octobre 2027 : 12 mois de novembre 2026 à octobre 2027 (V2_13 §3).
        assertEquals(12, novembre.nombreDeMoisJusqua(date(2027, 10, 1)))
        assertEquals(12, novembre.nombreDeMoisJusqua(date(2027, 10, 31)))
        assertEquals(11, novembre.suivant().nombreDeMoisJusqua(date(2027, 10, 1)), "en décembre : 11 mois")
        assertEquals(1, novembre.nombreDeMoisJusqua(date(2026, 11, 30)), "même mois : 1")
        assertEquals(0, novembre.nombreDeMoisJusqua(date(2026, 10, 31)), "date passée : 0")
    }

    @Test
    fun moisMisDeCoteAvantUnPrelevement() {
        // V2_13 §4 : assurance habitation ajoutée en novembre, prélevée le 15/03/2027 : 5 mois (nov. à mars).
        val novembre = MoisBudgetaire.contenant(date(2026, 11, 23), 1)
        assertEquals(5, novembre.nombreDeMoisJusqua(date(2027, 3, 15)))
        // Assurance auto prélevée le 25/01/2027 : 3 mois (nov., déc., janv.).
        assertEquals(3, novembre.nombreDeMoisJusqua(date(2027, 1, 25)))
    }

    @Test
    fun nombreDeMoisAvecUnDebutLe31() {
        // Les rangs se suivent même quand un mois civil commence le 30 au lieu du 31.
        val mois = MoisBudgetaire.contenant(date(2026, 11, 15), 31) // 31/10 → 29/11
        assertEquals(2, mois.nombreDeMoisJusqua(date(2026, 11, 30)))
        assertEquals(3, mois.nombreDeMoisJusqua(date(2026, 12, 31)))
    }

    /**
     * Propriété : pour chaque jour de début (1 à 31) et sur cinq ans, les mois se suivent sans trou ni chevauchement,
     * durent 28 à 31 jours, contiennent chaque jour une seule fois, et le compte des mois avance d'un à chaque mois.
     */
    @Test
    fun lesMoisPavantLeCalendrierSansTrou() {
        for (jourDebut in 1..MoisBudgetaire.JOUR_MAX) {
            val premier = MoisBudgetaire.contenant(date(2026, 1, 1), jourDebut)
            var mois = premier
            var rang = 1
            while (mois.debut < date(2031, 1, 1)) {
                assertTrue(mois.nombreDeJours in 28..31, "durée de $mois")
                assertTrue(mois.debut.day == jourDebut || mois.debut.day < jourDebut, "début de $mois")
                assertEquals(rang, premier.nombreDeMoisJusqua(mois.debut), "rang de $mois")
                assertEquals(rang, premier.nombreDeMoisJusqua(mois.fin))
                assertEquals(mois, MoisBudgetaire.contenant(mois.fin, jourDebut))
                val suivant = mois.suivant()
                assertEquals(mois.fin.plus(1, DateTimeUnit.DAY), suivant.debut, "pas de trou après $mois")
                assertEquals(mois, suivant.precedent())
                mois = suivant
                rang++
            }
        }
    }
}
