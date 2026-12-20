package app.finbud.core.money

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AffichageTest {
    private val f = ESPACE_MILLIERS
    private val e = ESPACE_EURO

    @Test fun zero() = assertEquals("0,00$e€", Montant(0).enTexteFrancais())

    @Test fun moinsDUnEuro() = assertEquals("0,05$e€", Montant(5).enTexteFrancais())

    @Test fun exempleDuJournal() = assertEquals("1${f}544,86$e€", Montant(154_486).enTexteFrancais())

    @Test fun exempleDeReference() = assertEquals("690,68$e€", Montant(69_068).enTexteFrancais())

    @Test fun toujoursDeuxDecimales() = assertEquals("12,50$e€", Montant(1_250).enTexteFrancais())

    @Test fun negatif() = assertEquals("-12,50$e€", Montant(-1_250).enTexteFrancais())

    @Test fun million() = assertEquals("1${f}000${f}000,00$e€", Montant(100_000_000).enTexteFrancais())

    @Test fun plusGrandMontant() =
        assertEquals("92${f}233${f}720${f}368${f}547${f}758,07$e€", Montant(Long.MAX_VALUE).enTexteFrancais())

    @Test fun horsLimitesRefuse() {
        assertFailsWith<ArithmeticException> { Montant(Long.MIN_VALUE).enTexteFrancais() }
    }
}
