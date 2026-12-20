package app.finbud.core.money

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MontantTest {
    @Test fun additionEtSoustraction() {
        assertEquals(Montant(300), Montant(100) + Montant(200))
        assertEquals(Montant(-100), Montant(100) - Montant(200))
        assertEquals(Montant(-5), -Montant(5))
    }

    @Test fun multiplicationParUnEntier() {
        // Une charge annuelle de 12 × 29,99 €.
        assertEquals(Montant(35_988), Montant(2_999) * 12)
        assertEquals(Montant.ZERO, Montant(2_999) * 0)
    }

    @Test fun proportionArrondieAuCentime() {
        // Exemple du journal (A6) : 10 % de 1 716,51 € = 171,65 € (171,651 arrondi).
        assertEquals(Montant(17_165), Montant(171_651).proportion(10, 100))
        // Moitié exacte : vers le haut (0,005 → 0,01).
        assertEquals(Montant(1), Montant(1).proportion(1, 2))
        // Moitié exacte d'un montant négatif : même règle en valeur absolue (DA-017 proposée).
        assertEquals(Montant(-1), Montant(-1).proportion(1, 2))
        assertEquals(Montant(0), Montant(1).proportion(1, 3))
    }

    @Test fun budgetParJourDuJournal() {
        // A6 : 1 544,86 € ÷ 30 = 51,50 € (51,4953… arrondi) ; 1 716,51 € ÷ 30 = 57,22 €.
        assertEquals(Montant(5_150), Montant(154_486).proportion(1, 30))
        assertEquals(Montant(5_722), Montant(171_651).proportion(1, 30))
    }

    @Test fun constructionEnEuros() {
        assertEquals(Montant(154_486), Montant.deEuros(1_544, 86))
        assertEquals(Montant(100), Montant.deEuros(1))
        assertFailsWith<IllegalArgumentException> { Montant.deEuros(-1) }
        assertFailsWith<IllegalArgumentException> { Montant.deEuros(1, 100) }
        assertFailsWith<IllegalArgumentException> { Montant.deEuros(1, -1) }
    }

    @Test fun comparaisonEtSigne() {
        assertTrue(Montant(5) > Montant(4))
        assertTrue(Montant(-1).estNegatif)
        assertFalse(Montant.ZERO.estNegatif)
        assertEquals("Montant(42 centimes)", Montant(42).toString())
    }

    @Test fun sommeDUneListe() {
        assertEquals(Montant(600), listOf(Montant(100), Montant(200), Montant(300)).somme())
        assertEquals(Montant.ZERO, emptyList<Montant>().somme())
    }

    @Test fun debordementsRefuses() {
        assertFailsWith<ArithmeticException> { Montant(Long.MAX_VALUE) + Montant(1) }
        assertFailsWith<ArithmeticException> { Montant(Long.MIN_VALUE) - Montant(1) }
        assertFailsWith<ArithmeticException> { -Montant(Long.MIN_VALUE) }
        assertFailsWith<ArithmeticException> { Montant(Long.MAX_VALUE) * 2 }
        assertFailsWith<ArithmeticException> { Montant(Long.MAX_VALUE).proportion(3, 2) }
    }
}
