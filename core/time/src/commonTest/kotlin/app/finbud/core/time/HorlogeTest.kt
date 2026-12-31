package app.finbud.core.time

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class HorlogeTest {
    /** 22/11/2026 à 23 h 30, heure de Paris (22 h 30 en temps universel). */
    private val instant = Instant.parse("2026-11-22T22:30:00Z")
    private val horlogeFixe =
        object : Clock {
            override fun now(): Instant = instant
        }

    @Test
    fun laDateDuJourSuitLeFuseauActuel() {
        var fuseau = TimeZone.of("Europe/Paris")
        val horloge = HorlogeDuTelephone(horlogeFixe) { fuseau }
        assertEquals(LocalDate(2026, 11, 22), horloge.aujourdhui(), "à Paris, encore le 22")

        // L'utilisateur arrive à Tokyo : le même instant tombe déjà le 23.
        fuseau = TimeZone.of("Asia/Tokyo")
        assertEquals(LocalDate(2026, 11, 23), horloge.aujourdhui(), "à Tokyo, déjà le 23")
    }

    @Test
    fun horlogeParDefautDuTelephone() {
        // Ne plante pas et donne une date plausible (l'horloge réelle n'est pas testable au jour près).
        assertEquals(true, HorlogeDuTelephone().aujourdhui().year >= 2026)
    }

    @Test
    fun horlogeDeTestFixe() {
        val horloge = Horloge { LocalDate(2026, 11, 23) }
        assertEquals(LocalDate(2026, 11, 23), horloge.aujourdhui())
    }
}
