package app.finbud.core.money

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Tests « par propriétés » : des milliers de cas tirés au hasard (graine fixe, donc rejouables),
 * comparés à un calcul de référence en précision illimitée (BigDecimal de Java, réservé aux tests).
 */
class ProprietesTest {
    private val hasard = Random(20_261_221)
    private val essais = 20_000

    @Test fun divisionArrondieIdentiqueALaReference() {
        repeat(essais) {
            val a = hasard.nextLong(-1_000_000_000_000L, 1_000_000_000_000L)
            val b = hasard.nextLong(1, 1_000_000L) * (if (hasard.nextBoolean()) 1 else -1)
            val reference = BigDecimal(a).divide(BigDecimal(b), 0, RoundingMode.HALF_UP).toLong()
            assertEquals(reference, CalculVerifie.diviserArrondi(a, b), "$a / $b")
        }
    }

    @Test fun additionEtMultiplicationIdentiquesOuRefusees() {
        repeat(essais) {
            val a = hasard.nextLong()
            val b = hasard.nextLong(-10_000_000_000L, 10_000_000_000L)
            val somme = BigInteger.valueOf(a).add(BigInteger.valueOf(b))
            val produit = BigInteger.valueOf(a).multiply(BigInteger.valueOf(b))
            verifier(somme) { CalculVerifie.additionner(a, b) }
            verifier(produit) { CalculVerifie.multiplier(a, b) }
            verifier(BigInteger.valueOf(a).subtract(BigInteger.valueOf(b))) { CalculVerifie.soustraire(a, b) }
        }
    }

    @Test fun repartitionToujoursExacteEtJuste() {
        repeat(essais) {
            val total = Montant(hasard.nextLong(-10_000_000L, 10_000_000L))
            val nombre = hasard.nextInt(1, 7)
            val poids = List(nombre) { hasard.nextLong(0, 300_000L) }.let { if (it.sum() == 0L) it.map { 1L } else it }
            val payeur = hasard.nextInt(nombre)
            val parts = repartir(total, poids, payeur)

            assertEquals(total, parts.somme(), "la somme des parts vaut le total")
            parts.forEachIndexed { i, part ->
                if (i != payeur) {
                    val exact =
                        BigDecimal(total.centimes)
                            .multiply(BigDecimal(poids[i]))
                            .divide(BigDecimal(poids.sum()), 10, RoundingMode.HALF_UP)
                    val ecart = exact.subtract(BigDecimal(part.centimes)).abs()
                    assertTrue(ecart < BigDecimal.ONE, "part $i à moins d'un centime de l'exact")
                    assertTrue(BigDecimal(part.centimes).abs() <= exact.abs(), "jamais plus que sa part exacte")
                }
            }
        }
    }

    private fun verifier(
        reference: BigInteger,
        calcul: () -> Long,
    ) {
        val tientDansUnLong = reference.bitLength() < Long.SIZE_BITS
        if (tientDansUnLong) {
            assertEquals(reference.toLong(), calcul())
        } else {
            val refuse = runCatching(calcul).exceptionOrNull() is ArithmeticException
            assertTrue(refuse, "débordement refusé pour $reference")
        }
    }
}
