package app.finbud.core.money

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RepartitionTest {
    private fun centimes(liste: List<Montant>) = liste.map { it.centimes }

    @Test fun cinquanteCinquante() {
        assertEquals(listOf(4_500L, 4_500L), centimes(repartir(Montant(9_000), listOf(1, 1), 0)))
    }

    @Test fun leCentimeRestantVaAuPayeur() {
        // 10,00 € en trois : le payeur (0) prend 3,34 €, les autres 3,33 €.
        assertEquals(listOf(334L, 333L, 333L), centimes(repartir(Montant(1_000), listOf(1, 1, 1), 0)))
        // Même partage, payé par la personne 2.
        assertEquals(listOf(333L, 333L, 334L), centimes(repartir(Montant(1_000), listOf(1, 1, 1), 2)))
        // 0,05 € à deux : l'autre doit 0,02 €, jamais plus que sa part exacte (2,5 centimes).
        assertEquals(listOf(3L, 2L), centimes(repartir(Montant(5), listOf(1, 1), 0)))
    }

    @Test fun soixanteQuarante() {
        // Exemple du journal : Plomberie 90 € en 60/40.
        assertEquals(listOf(5_400L, 3_600L), centimes(repartir(Montant(9_000), listOf(60, 40), 0)))
    }

    @Test fun unTiersExempleStreaming() {
        // Exemple du journal : Streaming 39,99 € à 1/3 pour le proche.
        assertEquals(listOf(2_666L, 1_333L), centimes(repartir(Montant(3_999), listOf(2, 1), 0)))
    }

    @Test fun centPourCentProche() {
        assertEquals(listOf(0L, 9_000L), centimes(repartir(Montant(9_000), listOf(0, 1), 0)))
    }

    @Test fun prorataDesRevenus() {
        // Revenus 2 600 € et 1 300 € : 2/3 et 1/3 de 100,00 €.
        val parts = repartir(Montant(10_000), listOf(260_000, 130_000), 1)
        assertEquals(listOf(6_666L, 3_334L), centimes(parts))
    }

    @Test fun remboursementNegatif() {
        assertEquals(listOf(-334L, -333L, -333L), centimes(repartir(Montant(-1_000), listOf(1, 1, 1), 0)))
    }

    @Test fun entreesInvalidesRefusees() {
        assertFailsWith<IllegalArgumentException> { repartir(Montant(1), emptyList(), 0) }
        assertFailsWith<IllegalArgumentException> { repartir(Montant(1), listOf(1), 1) }
        assertFailsWith<IllegalArgumentException> { repartir(Montant(1), listOf(1), -1) }
        assertFailsWith<IllegalArgumentException> { repartir(Montant(1), listOf(1, -1), 0) }
        assertFailsWith<IllegalArgumentException> { repartir(Montant(1), listOf(0, 0), 0) }
    }
}
