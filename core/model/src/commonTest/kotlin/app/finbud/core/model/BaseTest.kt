package app.finbud.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class BaseTest {
    @Test
    fun unProblemeSeLitDansLEtat() {
        val etat: EtatBase = EtatBase.Impossible(ProblemeBase.PLACE_INSUFFISANTE)
        assertEquals(EtatBase.Impossible(ProblemeBase.PLACE_INSUFFISANTE), etat)
        assertNotEquals<EtatBase>(EtatBase.Prete, etat)
        assertNotEquals<EtatBase>(EtatBase.EnCours, EtatBase.Prete)
        assertEquals(5, ProblemeBase.entries.size)
    }
}
