package app.finbud.data.database

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Verrouillage après un délai (DA-031), sur le temps simulé des tests. */
@OptIn(ExperimentalCoroutinesApi::class)
class MinuterieVerrouillageTest {
    private var verrouillages = 0

    /** Horloge « depuis l'allumage » réglée à la main : elle continue quand le téléphone dort, pas la minuterie. */
    private var allumageMs = 0L

    private fun TestScope.minuterie(delai: Duration) =
        MinuterieVerrouillage(
            portee = backgroundScope,
            delai = { delai },
            verrouiller = { verrouillages++ },
            horlogeMs = { allumageMs },
        )

    @Test
    fun immediatementVerrouilleDesLeDepart() =
        runTest {
            minuterie(Duration.ZERO).enArrierePlan()
            runCurrent()
            assertEquals(1, verrouillages)
        }

    @Test
    fun laMinuterieVerrouilleAuBoutDuDelaiMemeSansRetour() =
        runTest {
            minuterie(1.minutes).enArrierePlan()
            advanceTimeBy(59.seconds)
            assertEquals(0, verrouillages)
            advanceTimeBy(2.seconds)
            assertEquals(1, verrouillages)
        }

    @Test
    fun retourAvantLeDelaiRienNeSeVerrouille() =
        runTest {
            val m = minuterie(5.minutes)
            m.enArrierePlan()
            advanceTimeBy(1.minutes)
            allumageMs += 60_000
            m.auPremierPlan()
            advanceTimeBy(10.minutes) // la minuterie est arrêtée
            assertEquals(0, verrouillages)
        }

    @Test
    fun telephoneEndormiLeRetourMesureLeVraiTemps() =
        runTest {
            val m = minuterie(1.minutes)
            m.enArrierePlan()
            // Le téléphone a dormi 10 minutes : la minuterie n'a pas avancé, l'horloge depuis l'allumage oui.
            allumageMs += 600_000
            m.auPremierPlan()
            assertEquals(1, verrouillages)
            advanceTimeBy(2.minutes)
            assertEquals(1, verrouillages, "une seule fois")
        }

    @Test
    fun retourSansDepartNeVerrouillePas() =
        runTest {
            minuterie(Duration.ZERO).auPremierPlan()
            assertEquals(0, verrouillages)
        }

    @Test
    fun deuxDepartsUneSeuleMinuterie() =
        runTest {
            val m = minuterie(1.minutes)
            m.enArrierePlan()
            advanceTimeBy(30.seconds)
            m.enArrierePlan()
            advanceTimeBy(45.seconds)
            assertEquals(0, verrouillages, "la première minuterie a été remplacée")
            advanceTimeBy(20.seconds)
            assertEquals(1, verrouillages)
        }
}
