package app.finbud.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReglagesTest {
    @Test
    fun defautsDeLaDecisionA39EtA47() {
        val reglages = ReglagesAffichage()
        assertEquals(Theme.AUTOMATIQUE, reglages.theme)
        assertFalse(reglages.daltonien)
        assertEquals(Langue.TELEPHONE, Langue.entries.first())
    }

    @Test
    fun defautsDeLaSecurite() {
        val securite = ReglagesSecurite()
        assertEquals(DelaiVerrouillage.UNE_MINUTE, securite.delai)
        assertTrue(securite.masquerMontants, "montants masqués à l'ouverture par défaut")
        assertEquals(listOf(0L, 1L, 5L, 15L), DelaiVerrouillage.entries.map { it.duree.inWholeMinutes })
    }

    @Test
    fun troisChoixDeThemeEtDeLangue() {
        assertEquals(listOf("CLAIR", "SOMBRE", "AUTOMATIQUE"), Theme.entries.map { it.name })
        assertEquals(3, Langue.entries.size)
    }
}
