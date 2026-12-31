package app.finbud.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class ReglagesTest {
    @Test
    fun defautsDeLaDecisionA39EtA47() {
        val reglages = ReglagesAffichage()
        assertEquals(Theme.AUTOMATIQUE, reglages.theme)
        assertFalse(reglages.daltonien)
        assertEquals(Langue.TELEPHONE, Langue.entries.first())
    }

    @Test
    fun troisChoixDeThemeEtDeLangue() {
        assertEquals(listOf("CLAIR", "SOMBRE", "AUTOMATIQUE"), Theme.entries.map { it.name })
        assertEquals(3, Langue.entries.size)
    }
}
