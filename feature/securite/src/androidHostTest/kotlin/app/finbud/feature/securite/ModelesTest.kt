package app.finbud.feature.securite

import app.finbud.core.model.EtatBase
import app.finbud.core.model.EtatEssaisCode
import app.finbud.core.model.ResultatCode
import app.finbud.core.model.ResultatEmpreinte
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Logique des écrans 6.3 et 6.3b, avec de faux services (sans Keystore ni dessin). */
@OptIn(ExperimentalCoroutinesApi::class)
class ModelesTest {
    private fun ModeleDeverrouillage.taper(code: String) = code.forEach { chiffre(it.digitToInt()) }

    private fun ModeleSecurite.taper(code: String) = code.forEach { chiffre(it.digitToInt()) }

    private suspend fun TestScope.deverrouillage(
        service: FauxServiceBase,
        empreinte: Boolean = false,
    ) = ModeleDeverrouillage(service, this, empreinte).also {
        it.charger()
        advanceUntilIdle()
    }

    // --- 6.3b Déverrouiller FinBud ---

    @Test
    fun codeJusteDeverrouilleEtLesChiffresSontEffaces() =
        runTest {
            val service = FauxServiceBase()
            val modele = deverrouillage(service)
            assertEquals(6, modele.saisie.longueur)
            modele.taper("12345")
            assertEquals(5, modele.saisie.nombre)
            modele.taper("6")
            assertTrue(modele.occupe, "pavé bloqué pendant la vérification")
            advanceUntilIdle()
            assertEquals(EtatBase.Prete, service.etat.value)
            assertEquals(0, modele.saisie.nombre)
            assertTrue(
                service.faux.recus
                    .single()
                    .all { it == '0' },
                "le code saisi doit être effacé",
            )
        }

    @Test
    fun messagesApresChaqueCodeFauxPuisAttente() =
        runTest {
            val service = FauxServiceBase()
            val modele = deverrouillage(service)
            val messages =
                (1..4).map {
                    modele.taper("000000")
                    advanceUntilIdle()
                    modele.message
                }
            assertEquals(
                listOf(
                    MessageCode.Incorrect,
                    MessageCode.Incorrect,
                    MessageCode.IncorrectRestants(2),
                    MessageCode.IncorrectRestants(1),
                ),
                messages,
            )
            modele.taper("000000")
            advanceUntilIdle()
            assertTrue(modele.enAttente)
            assertFalse(modele.paveActif)
            modele.taper("123456") // ignoré pendant l'attente
            assertEquals(0, modele.saisie.nombre)
            assertEquals(5, service.faux.recus.size)
            assertEquals(EtatBase.Verrouillee(empreinte = true), service.etat.value, "rien n'est effacé ni ouvert")
        }

    @Test
    fun codeAQuatreChiffres() =
        runTest {
            val modele = deverrouillage(FauxServiceBase(FauxCode("1234")))
            assertEquals(4, modele.saisie.longueur)
            modele.taper("1234")
            advanceUntilIdle()
            assertNull(modele.message)
        }

    @Test
    fun empreinteAccepteeAnnuleeOuInvalidee() =
        runTest {
            val service = FauxServiceBase()
            val modele = deverrouillage(service, empreinte = true)
            modele.demanderEmpreinte()
            advanceUntilIdle()
            assertTrue(modele.empreinte, "annulée : la touche reste")
            service.reponseEmpreinte = ResultatEmpreinte.INVALIDEE
            modele.demanderEmpreinte()
            advanceUntilIdle()
            assertFalse(modele.empreinte)
            assertEquals(MessageCode.EmpreinteInvalidee, modele.message)
            modele.demanderEmpreinte() // touche disparue : plus de fenêtre
            advanceUntilIdle()
            assertEquals(2, service.demandesEmpreinte)
        }

    @Test
    fun effacerRetireLeDernierChiffre() =
        runTest {
            val modele = deverrouillage(FauxServiceBase())
            modele.taper("12")
            modele.effacer()
            assertEquals(1, modele.saisie.nombre)
            modele.oublier()
            assertEquals(0, modele.saisie.nombre)
        }

    // --- 6.3 Sécurité ---

    @Test
    fun activationAvertissementPuisCodeConfirme() =
        runTest {
            val service = FauxServiceSecurite()
            val modele = ModeleSecurite(service, this)
            assertFalse(modele.codeActive)
            modele.basculerCode()
            assertEquals(FeuilleSecurite.Avertissement, modele.feuille)
            modele.choisirCode()
            assertEquals(FeuilleSecurite.Code(EtapeCode.NOUVEAU), modele.feuille)
            assertEquals(6, modele.saisie.longueur, "6 chiffres proposés")
            modele.choisirLongueur(4)
            modele.taper("2468")
            assertEquals(FeuilleSecurite.Code(EtapeCode.CONFIRMER), modele.feuille)
            assertEquals(4, modele.saisie.longueur)
            modele.taper("2468")
            advanceUntilIdle()
            assertNull(modele.feuille)
            assertEquals(Annonce.CODE_ENREGISTRE, modele.annonce)
            assertTrue(modele.codeActive)
            assertEquals(4, modele.longueurCode)
            assertEquals("2468", service.faux.code)
            assertTrue(service.faux.recus.all { tableau -> tableau.all { it == '0' } })
        }

    @Test
    fun deuxCodesDifferentsOnRecommence() =
        runTest {
            val modele = ModeleSecurite(FauxServiceSecurite(), this)
            modele.basculerCode()
            modele.choisirCode()
            modele.taper("111111")
            modele.taper("222222")
            assertEquals(FeuilleSecurite.Code(EtapeCode.NOUVEAU), modele.feuille)
            assertEquals(MessageCode.Discordants, modele.message)
            assertFalse(modele.codeActive)
        }

    @Test
    fun modificationExigeLeCodeActuelDAbord() =
        runTest {
            val service = FauxServiceSecurite(FauxCode("123456"))
            val modele = ModeleSecurite(service, this)
            modele.actualiser()
            modele.modifierCode()
            advanceUntilIdle()
            assertEquals(FeuilleSecurite.Code(EtapeCode.ANCIEN), modele.feuille)
            modele.taper("000000")
            advanceUntilIdle()
            assertEquals(FeuilleSecurite.Code(EtapeCode.ANCIEN), modele.feuille, "code faux : on reste")
            assertEquals(MessageCode.Incorrect, modele.message)
            modele.taper("123456")
            advanceUntilIdle()
            assertEquals(FeuilleSecurite.Code(EtapeCode.NOUVEAU), modele.feuille)
            modele.taper("654321")
            modele.taper("654321")
            advanceUntilIdle()
            assertEquals(Annonce.CODE_MODIFIE, modele.annonce)
            assertEquals("654321", service.faux.code)
        }

    @Test
    fun desactivationAvecLeCodeActuel() =
        runTest {
            val service = FauxServiceSecurite(FauxCode("123456"), empreinte = true)
            val modele = ModeleSecurite(service, this)
            modele.actualiser()
            modele.basculerCode()
            advanceUntilIdle()
            assertEquals(FeuilleSecurite.Code(EtapeCode.DESACTIVER), modele.feuille)
            modele.taper("123456")
            advanceUntilIdle()
            assertEquals(Annonce.CODE_DESACTIVE, modele.annonce)
            assertFalse(modele.codeActive)
            assertFalse(modele.empreinteActivee, "l'empreinte part avec le code")
        }

    @Test
    fun pendantUneAttenteLeCodeActuelNePeutPasEtreSaisi() =
        runTest {
            val faux =
                FauxCode("123456").apply {
                    echecs = 5
                    attente = 30.seconds
                }
            val modele = ModeleSecurite(FauxServiceSecurite(faux), this)
            modele.actualiser()
            modele.basculerCode()
            advanceUntilIdle()
            assertFalse(modele.paveActif)
            modele.taper("123456")
            assertEquals(0, modele.saisie.nombre)
            assertTrue(faux.recus.isEmpty())
        }

    @Test
    fun fermerEffaceTout() =
        runTest {
            val modele = ModeleSecurite(FauxServiceSecurite(), this)
            modele.basculerCode()
            modele.choisirCode()
            modele.taper("123")
            modele.fermer()
            assertNull(modele.feuille)
            assertEquals(0, modele.saisie.nombre)
        }

    @Test
    fun biometrieSeulementAvecUnCode() =
        runTest {
            val service = FauxServiceSecurite()
            val modele = ModeleSecurite(service, this)
            modele.basculerEmpreinte()
            advanceUntilIdle()
            assertFalse(service.empreinte, "pas de code : rien ne se passe")
            service.faux.code = "123456"
            modele.actualiser()
            modele.basculerEmpreinte()
            advanceUntilIdle()
            assertTrue(modele.empreinteActivee)
            assertEquals(Annonce.EMPREINTE_ACTIVEE, modele.annonce)
            modele.basculerEmpreinte()
            advanceUntilIdle()
            assertFalse(modele.empreinteActivee)
        }

    // --- Textes et règles d'affichage ---

    @Test
    fun compteARebours() {
        assertEquals("0:30", chrono(30.seconds))
        assertEquals("0:27", chrono(26_400.milliseconds), "arrondi au-dessus")
        assertEquals("14:05", chrono(14.minutes + 5.seconds))
        assertEquals("1:00:00", chrono(60.minutes))
        assertEquals("0:00", chrono(Duration.ZERO))
    }

    @Test
    fun messageSelonLesEssais() {
        val faux = ResultatCode.Faux(3, Duration.ZERO)
        val deux = EtatEssaisCode(2, Duration.ZERO, 3, Duration.ZERO)
        assertEquals(MessageCode.Incorrect, messageApres(ResultatCode.Faux(2, Duration.ZERO), deux))
        assertEquals(
            MessageCode.IncorrectRestants(2),
            messageApres(faux, EtatEssaisCode(3, Duration.ZERO, 2, Duration.ZERO)),
        )
        assertEquals(MessageCode.Incorrect, messageApres(faux, EtatEssaisCode(5, 30.seconds, 0, 1.minutes)))
        assertNull(messageApres(ResultatCode.Juste, EtatEssaisCode.AUCUN))
        assertNull(messageApres(ResultatCode.Attendre(10.seconds), EtatEssaisCode.AUCUN))
        assertEquals(MessageCode.Impossible, messageApres(ResultatCode.Impossible, EtatEssaisCode.AUCUN))
    }
}
