package app.finbud.core.domain

import app.finbud.core.domain.ExempleAlex.ALEX
import app.finbud.core.domain.ExempleAlex.SAM
import app.finbud.core.domain.ExempleAlex.coursesCommunes
import app.finbud.core.domain.ExempleAlex.depenses
import app.finbud.core.model.Depense
import app.finbud.core.model.PaiementDiffere
import app.finbud.core.model.Partage
import app.finbud.core.model.Remboursement
import app.finbud.core.money.Montant
import app.finbud.core.money.somme
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/** Soldes du foyer en local (V2_13 §5 : la dette naît à l'achat ; question 8 du 31/12). */
class FoyerTest {
    private val partage = Partage("foyer", listOf(ALEX, SAM), listOf(1, 1), payeur = ALEX)
    private val chequePartage =
        Depense("cp", centimes(20_000), date(2026, 11, 20), PaiementDiffere(date(2026, 12, 5)), partage)

    @Test
    fun coursesCommunesSamDoit60EurosAAlex() {
        val soldes = soldesDuFoyer("foyer", depenses, emptyList(), date(2026, 11, 23))
        assertEquals(mapOf(ALEX to centimes(6_000), SAM to centimes(-6_000)), soldes)
        assertEquals(emptyMap(), soldesDuFoyer("foyer", depenses, emptyList(), date(2026, 11, 14)), "avant l'achat")
        assertEquals(emptyMap(), soldesDuFoyer("autre foyer", depenses, emptyList(), date(2026, 11, 23)))
    }

    @Test
    fun chequePartageDetteALAchatPasAuDebit() {
        val soldes = soldesDuFoyer("foyer", listOf(chequePartage), emptyList(), date(2026, 11, 21))
        assertEquals(centimes(-10_000), soldes[SAM], "le solde bouge à la date d'achat, avant le débit du 05/12")
    }

    @Test
    fun chequePartageAnnuleAucuneDette() {
        val soldes = soldesDuFoyer("foyer", listOf(chequePartage.annulerCheque()), emptyList(), date(2026, 12, 10))
        assertEquals(emptyMap(), soldes)
    }

    @Test
    fun remboursementEquilibreLesSoldes() {
        val remboursement =
            Remboursement("r", "foyer", de = SAM, a = ALEX, montant = centimes(6_000), date = date(2026, 11, 25))
        val avant = soldesDuFoyer("foyer", listOf(coursesCommunes), listOf(remboursement), date(2026, 11, 24))
        assertEquals(centimes(-6_000), avant[SAM])
        val apres = soldesDuFoyer("foyer", listOf(coursesCommunes), listOf(remboursement), date(2026, 11, 25))
        assertEquals(mapOf(ALEX to Montant.ZERO, SAM to Montant.ZERO), apres)
        val ailleurs = remboursement.copy(foyerId = "autre")
        assertEquals(
            centimes(-6_000),
            soldesDuFoyer("foyer", listOf(coursesCommunes), listOf(ailleurs), date(2026, 12, 1))[SAM],
        )
    }

    @Test
    fun laSommeDesSoldesVautToujoursZero() {
        val hasard = Random(20_261_231)
        val membres = listOf(ALEX, SAM, "lou", "noa")
        repeat(500) {
            val liste =
                List(hasard.nextInt(1, 15)) { i ->
                    val qui = membres.shuffled(hasard).take(hasard.nextInt(1, membres.size + 1))
                    val poids = qui.map { hasard.nextLong(0, 100) }.let { p -> if (p.sum() == 0L) p.map { 1L } else p }
                    Depense(
                        "d$i",
                        centimes(hasard.nextLong(1, 100_000)),
                        date(2026, 11, 1 + hasard.nextInt(28)),
                        partage = Partage("foyer", qui, poids, qui.random(hasard)),
                    )
                }
            val soldes = soldesDuFoyer("foyer", liste, emptyList(), date(2026, 11, 30))
            assertEquals(Montant.ZERO, soldes.values.somme())
        }
    }
}
