package app.finbud.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.time.Duration.Companion.seconds

class BaseTest {
    @Test
    fun unProblemeSeLitDansLEtat() {
        val etat: EtatBase = EtatBase.Impossible(ProblemeBase.PLACE_INSUFFISANTE)
        assertEquals(EtatBase.Impossible(ProblemeBase.PLACE_INSUFFISANTE), etat)
        assertNotEquals<EtatBase>(EtatBase.Prete, etat)
        assertNotEquals<EtatBase>(EtatBase.EnCours, EtatBase.Prete)
        assertEquals(EtatBase.Verrouillee(empreinte = true), EtatBase.Verrouillee(true))
        assertEquals(5, ProblemeBase.entries.size)
    }

    @Test
    fun resultatsDesEssais() {
        assertEquals(ResultatCode.Faux(5, 30.seconds), ResultatCode.Faux(5, 30.seconds))
        assertNotEquals<ResultatCode>(ResultatCode.Attendre(30.seconds), ResultatCode.Juste)
        assertNotEquals<ResultatCode>(ResultatCode.Impossible, ResultatCode.Juste)
        assertEquals(4, ResultatEmpreinte.entries.size)
    }
}
