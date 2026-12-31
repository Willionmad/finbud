package app.finbud.core.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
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

    @Test
    fun aucunEssaiFauxCinqEssaisLibres() {
        val aucun = EtatEssaisCode.AUCUN
        assertEquals(0, aucun.echecs)
        assertEquals(Duration.ZERO, aucun.attente)
        assertEquals(5, aucun.essaisAvantAttente)
        assertEquals(Duration.ZERO, aucun.prochaineAttente)
        assertEquals(EtatEssaisCode(5, 30.seconds, 0, 1.minutes), aucun.copy(5, 30.seconds, 0, 1.minutes))
    }
}
