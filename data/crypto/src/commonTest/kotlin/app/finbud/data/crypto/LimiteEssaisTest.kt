package app.finbud.data.crypto

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Règle des essais (DA-008) et forme du code. */
class LimiteEssaisTest {
    @Test
    fun cinqEssaisLibresPuisPaliers() {
        (0..4).forEach { assertEquals(Duration.ZERO, LimiteEssais.attenteApres(it)) }
        assertEquals(30.seconds, LimiteEssais.attenteApres(5))
        assertEquals(1.minutes, LimiteEssais.attenteApres(6))
        assertEquals(2.minutes, LimiteEssais.attenteApres(7))
        assertEquals(5.minutes, LimiteEssais.attenteApres(8))
        assertEquals(15.minutes, LimiteEssais.attenteApres(9))
        assertEquals(1.hours, LimiteEssais.attenteApres(10))
        assertEquals(1.hours, LimiteEssais.attenteApres(1_000))
    }

    @Test
    fun attenteRestanteDiminueAvecLeTemps() {
        val etat = EtatEssais(echecs = 5, dernierEchecMs = 10_000)
        assertEquals(30.seconds, LimiteEssais.attenteRestante(etat, 10_000))
        assertEquals(10.seconds, LimiteEssais.attenteRestante(etat, 30_000))
        assertEquals(Duration.ZERO, LimiteEssais.attenteRestante(etat, 50_000))
    }

    @Test
    fun heureReculeeLAttenteRepartDeMaintenant() {
        val etat = EtatEssais(echecs = 10, dernierEchecMs = 1_000_000)
        assertEquals(1.hours, LimiteEssais.attenteRestante(etat, 0))
        assertEquals(0, LimiteEssais.normaliser(etat, 0).dernierEchecMs)
    }

    @Test
    fun compteurLuEcritOuAbimeAttenteMaximale() {
        val etat = EtatEssais(3, 42)
        assertEquals(etat, EtatEssais.depuisTexte(etat.enTexte(), 0))
        listOf("", "v2;1;2", "v1;x;2", "v1;-1;2", "v1;1").forEach {
            assertEquals(EtatEssais.penaliteMax(99), EtatEssais.depuisTexte(it, 99))
        }
        assertEquals(1.hours, LimiteEssais.attenteRestante(EtatEssais.penaliteMax(99), 99))
    }

    @Test
    fun formeDuCode() {
        assertNull(CodeFinBud.refus("123456".encodeToByteArray()))
        assertNull(CodeFinBud.refus("1234".encodeToByteArray()))
        listOf("12345", "1234567", "12a456", "", "12 456").forEach {
            assertNotNull(CodeFinBud.refus(it.encodeToByteArray()), it)
        }
        assertContentEquals("0912".encodeToByteArray(), CodeFinBud.enOctets(charArrayOf('0', '9', '1', '2')))
    }
}
