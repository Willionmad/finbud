package app.finbud.core.money

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CalculVerifieTest {
    @Test fun additionAuxLimites() {
        assertEquals(Long.MAX_VALUE, CalculVerifie.additionner(Long.MAX_VALUE - 1, 1))
        assertEquals(Long.MIN_VALUE, CalculVerifie.additionner(Long.MIN_VALUE + 1, -1))
        assertFailsWith<ArithmeticException> { CalculVerifie.additionner(Long.MAX_VALUE, 1) }
        assertFailsWith<ArithmeticException> { CalculVerifie.additionner(Long.MIN_VALUE, -1) }
    }

    @Test fun soustractionAuxLimites() {
        assertEquals(Long.MIN_VALUE, CalculVerifie.soustraire(Long.MIN_VALUE + 1, 1))
        assertFailsWith<ArithmeticException> { CalculVerifie.soustraire(Long.MIN_VALUE, 1) }
        assertFailsWith<ArithmeticException> { CalculVerifie.soustraire(Long.MAX_VALUE, -1) }
        assertEquals(0, CalculVerifie.soustraire(-5, -5))
    }

    @Test fun multiplicationAuxLimites() {
        assertEquals(0, CalculVerifie.multiplier(0, Long.MAX_VALUE))
        assertEquals(0, CalculVerifie.multiplier(Long.MAX_VALUE, 0))
        assertEquals(-Long.MAX_VALUE, CalculVerifie.multiplier(Long.MAX_VALUE, -1))
        assertFailsWith<ArithmeticException> { CalculVerifie.multiplier(-1, Long.MIN_VALUE) }
        assertFailsWith<ArithmeticException> { CalculVerifie.multiplier(Long.MIN_VALUE, -1) }
        assertFailsWith<ArithmeticException> { CalculVerifie.multiplier(Long.MAX_VALUE / 2 + 1, 2) }
        assertEquals(Long.MIN_VALUE, CalculVerifie.multiplier(Long.MIN_VALUE / 2, 2))
    }

    @Test fun oppose() {
        assertEquals(-Long.MAX_VALUE, CalculVerifie.opposer(Long.MAX_VALUE))
        assertFailsWith<ArithmeticException> { CalculVerifie.opposer(Long.MIN_VALUE) }
    }

    @Test fun divisionArrondieMoitieVersLeHaut() {
        assertEquals(1001, CalculVerifie.diviserArrondi(10_005, 10)) // 10,005 → 10,01
        assertEquals(1000, CalculVerifie.diviserArrondi(10_004, 10))
        assertEquals(-1001, CalculVerifie.diviserArrondi(-10_005, 10))
        assertEquals(-1000, CalculVerifie.diviserArrondi(-10_004, 10))
        assertEquals(-1001, CalculVerifie.diviserArrondi(10_005, -10)) // diviseur négatif
        assertEquals(1001, CalculVerifie.diviserArrondi(-10_005, -10))
        assertEquals(3, CalculVerifie.diviserArrondi(9, 3))
        assertEquals(Long.MAX_VALUE, CalculVerifie.diviserArrondi(Long.MAX_VALUE, 1))
        // Aux limites : le calcul de la moitié ne déborde pas.
        assertEquals(1, CalculVerifie.diviserArrondi(Long.MAX_VALUE / 2 + 1, Long.MAX_VALUE))
        assertEquals(0, CalculVerifie.diviserArrondi(Long.MAX_VALUE / 2, Long.MAX_VALUE))
        assertFailsWith<IllegalArgumentException> { CalculVerifie.diviserArrondi(1, 0) }
        assertFailsWith<ArithmeticException> { CalculVerifie.diviserArrondi(1, Long.MIN_VALUE) }
    }

    @Test fun divisionTronquee() {
        assertEquals(333, CalculVerifie.diviserTronque(1_000, 3))
        assertEquals(-333, CalculVerifie.diviserTronque(-1_000, 3))
        assertFailsWith<IllegalArgumentException> { CalculVerifie.diviserTronque(1, 0) }
        assertFailsWith<ArithmeticException> { CalculVerifie.diviserTronque(Long.MIN_VALUE, -1) }
    }
}
