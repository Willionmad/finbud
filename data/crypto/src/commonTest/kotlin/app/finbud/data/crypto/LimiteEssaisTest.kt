package app.finbud.data.crypto

import app.finbud.data.crypto.InstantTelephone.Companion.DEMARRAGE_INCONNU
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Règle des essais (DA-008), horloge qui ne recule jamais (DA-032) et forme du code. */
class LimiteEssaisTest {
    /** Allumage n° 7 du téléphone, 1 000 s après l'allumage, le 01/01/2027 à 0 h. */
    private val t0 = InstantTelephone(murMs = 1_798_761_600_000, demarrage = 7, monotoneMs = 1_000_000)

    private fun InstantTelephone.plus(
        murMs: Long = 0,
        monotoneMs: Long = 0,
    ) = copy(murMs = this.murMs + murMs, monotoneMs = this.monotoneMs + monotoneMs)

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
        assertEquals(listOf(5, 4, 3, 2, 1, 0, 0), (0..6).map { LimiteEssais.essaisLibresRestants(it) })
    }

    @Test
    fun attenteRestanteDiminueAvecLeTemps() {
        val etat = EtatEssais(5, t0)
        assertEquals(30.seconds, LimiteEssais.attenteRestante(etat, t0))
        assertEquals(10.seconds, LimiteEssais.attenteRestante(etat, t0.plus(20_000, 20_000)))
        assertEquals(Duration.ZERO, LimiteEssais.attenteRestante(etat, t0.plus(40_000, 40_000)))
    }

    @Test
    fun heureAvanceeLAttenteNeRaccourcitPas() {
        val etat = EtatEssais(10, t0)
        // L'utilisateur avance l'heure d'un jour, 5 s plus tard : seule l'horloge depuis l'allumage compte.
        val triche = t0.plus(murMs = 86_400_000, monotoneMs = 5_000)
        assertEquals(1.hours - 5.seconds, LimiteEssais.attenteRestante(etat, triche))
        assertEquals(etat, LimiteEssais.rebaser(etat, triche), "même allumage : rien à corriger")
    }

    @Test
    fun heureReculeeLAttenteNAugmentePas() {
        val etat = EtatEssais(5, t0)
        val recul = t0.plus(murMs = -86_400_000, monotoneMs = 10_000)
        assertEquals(20.seconds, LimiteEssais.attenteRestante(etat, recul))
    }

    @Test
    fun apresUnRedemarrageJamaisPlusQueLeTempsDepuisLAllumage() {
        val etat = EtatEssais(10, t0)
        // Redémarrage, heure avancée d'un jour, 2 min après le nouvel allumage : seules 2 min comptent.
        val apres = InstantTelephone(t0.murMs + 86_400_000, demarrage = 8, monotoneMs = 120_000)
        assertEquals(1.hours - 2.minutes, LimiteEssais.attenteRestante(etat, apres))
        // L'état est ramené sur le nouvel allumage, sans perdre les 2 min déjà écoulées…
        val rebase = LimiteEssais.rebaser(etat, apres)
        assertEquals(EtatEssais(10, apres.murMs - 120_000, 8, 0), rebase)
        // … puis l'horloge qui ne recule jamais reprend la main.
        val ensuite = apres.plus(murMs = 86_400_000, monotoneMs = 60_000)
        assertEquals(1.hours - 3.minutes, LimiteEssais.attenteRestante(rebase, ensuite))
    }

    @Test
    fun apresUnRedemarrageHonneteLeTempsReelCompte() {
        val etat = EtatEssais(5, t0)
        val apres = InstantTelephone(t0.murMs + 20_000, demarrage = 8, monotoneMs = 600_000)
        assertEquals(10.seconds, LimiteEssais.attenteRestante(etat, apres))
    }

    @Test
    fun numeroDAllumageChangeSansVraiRedemarrageNeRaccourcitPasLAttente() {
        // Revue de sécurité S2 : un PC branché change le numéro d'allumage et avance l'heure d'un jour, 5 s après
        // l'échec. L'horloge depuis l'allumage a continué d'avancer (pas de vrai redémarrage) : seules 5 s comptent.
        val etat = EtatEssais(10, t0)
        val triche = InstantTelephone(t0.murMs + 86_400_000, demarrage = 8, monotoneMs = t0.monotoneMs + 5_000)
        assertEquals(1.hours - 5.seconds, LimiteEssais.attenteRestante(etat, triche))
        val rebase = LimiteEssais.rebaser(etat, triche)
        assertEquals(1.hours - 5.seconds, LimiteEssais.attenteRestante(rebase, triche), "rien gagné en rebasant")
    }

    @Test
    fun numeroDAllumageIllisibleLesDeuxHorlogesDoiventEtreDAccord() {
        val inconnu = t0.copy(demarrage = DEMARRAGE_INCONNU)
        val etat = EtatEssais(5, inconnu)
        assertEquals(20.seconds, LimiteEssais.attenteRestante(etat, inconnu.plus(86_400_000, 10_000)))
        assertEquals(25.seconds, LimiteEssais.attenteRestante(etat, inconnu.plus(5_000, 86_400_000)))
        // Ramené à chaque lecture sans rien perdre du temps écoulé.
        val rebase = LimiteEssais.rebaser(etat, inconnu.plus(10_000, 10_000))
        assertEquals(10.seconds, LimiteEssais.ecoule(rebase, inconnu.plus(10_000, 10_000)))
    }

    @Test
    fun ancienCompteurCommeApresUnRedemarrage() {
        val ancien = EtatEssais.depuisTexte("v1;6;${t0.murMs}", t0)
        assertEquals(EtatEssais(6, t0.murMs, DEMARRAGE_INCONNU, EtatEssais.MONOTONE_INCONNU), ancien)
        // Heure avancée d'un jour : jamais plus que le temps depuis l'allumage (1 000 s, plus qu'une minute).
        assertEquals(Duration.ZERO, LimiteEssais.attenteRestante(ancien, t0.plus(murMs = 86_400_000)))
        assertEquals(1.minutes, LimiteEssais.attenteRestante(ancien, t0))
    }

    @Test
    fun compteurLuEcritOuAbimeAttenteMaximale() {
        val etat = EtatEssais(3, t0)
        assertEquals(etat, EtatEssais.depuisTexte(etat.enTexte(), t0))
        listOf("", "v2;1;2", "v1;x;2", "v1;-1;2", "v1;1", "v2;1;2;x;4", "v2;1;2;3;y", "v3;1;2;3;4").forEach {
            assertEquals(EtatEssais.penaliteMax(t0), EtatEssais.depuisTexte(it, t0), it)
        }
        assertEquals(1.hours, LimiteEssais.attenteRestante(EtatEssais.penaliteMax(t0), t0))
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
