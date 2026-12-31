package app.finbud.data.database

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.finbud.core.model.EtatBase
import app.finbud.core.model.EtatEssaisCode
import app.finbud.core.model.ResultatCode
import app.finbud.core.model.ResultatEmpreinte
import app.finbud.data.crypto.DemandeEmpreinte
import app.finbud.data.crypto.HorlogeAndroid
import app.finbud.data.crypto.ReglagesArgon2id
import app.finbud.data.crypto.Trousseau
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import javax.crypto.Cipher
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Base verrouillée par le code FinBud (lot 5), SUR LE PIXEL : vrai SQLCipher, vrai Keystore. */
@RunWith(AndroidJUnit4::class)
class ServiceCoffreTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val dossier = File(context.noBackupFilesDir, "tests-service-coffre")
    private val fichier = File(dossier, "test.db")
    private val trousseau =
        Trousseau(
            dossier,
            prefixe = "test-service",
            horloge = HorlogeAndroid(context.contentResolver),
            reglages = ReglagesArgon2id.MINIMUM_OWASP,
        )
    private val sansEmpreinte =
        object : DemandeEmpreinte {
            override fun disponible() = false

            override suspend fun demander(outil: Cipher): Cipher? = null
        }
    private val sessions = mutableListOf<SessionBase>()

    private fun lancement(): Pair<ServiceBaseAndroid, ServiceSecuriteAndroid> {
        val session = SessionBase().also { sessions += it }
        return ServiceBaseAndroid(context, trousseau, sansEmpreinte, session, fichier) to
            ServiceSecuriteAndroid(trousseau, sansEmpreinte, session)
    }

    @Before
    fun preparer() {
        trousseau.effacer()
        dossier.deleteRecursively()
        dossier.mkdirs()
    }

    @After
    fun nettoyer() {
        sessions.forEach { it.ouverte?.close() }
        trousseau.effacer()
        dossier.deleteRecursively()
    }

    @Test
    fun codeActiveLaBaseEstVerrouilleeAuLancementSuivant() =
        runTest {
            val (base, securite) = lancement()
            assertEquals(EtatBase.Prete, base.ouvrir())
            val saisie = "123456".toCharArray()
            assertTrue(securite.activerCode(saisie))
            assertTrue(saisie.all { it == '0' }, "les chiffres saisis doivent être effacés")
            assertTrue(securite.codeActive())

            val (relance, _) = lancement()
            assertEquals(EtatBase.Verrouillee(empreinte = false), relance.ouvrir())
            assertIs<ResultatCode.Faux>(relance.deverrouillerAvecCode("000000".toCharArray()))
            assertEquals(EtatBase.Verrouillee(empreinte = false), relance.ouvrir())
            assertEquals(ResultatCode.Juste, relance.deverrouillerAvecCode("123456".toCharArray()))
            assertEquals(EtatBase.Prete, relance.ouvrir())
        }

    @Test
    fun codeDeMauvaiseFormeOuBaseFermeeRefuses() =
        runTest {
            val (base, securite) = lancement()
            assertFalse(securite.activerCode("123456".toCharArray()), "base pas encore ouverte")
            base.ouvrir()
            assertFalse(securite.activerCode("12345".toCharArray()))
            assertFalse(securite.activerCode("12a456".toCharArray()))
            assertFalse(securite.codeActive())
        }

    @Test
    fun desactivationRetourALOuvertureSansGeste() =
        runTest {
            val (base, securite) = lancement()
            base.ouvrir()
            securite.activerCode("1234".toCharArray())
            assertIs<ResultatCode.Faux>(securite.desactiverCode("0000".toCharArray()))
            assertEquals(ResultatCode.Juste, securite.desactiverCode("1234".toCharArray()))
            assertEquals(EtatBase.Prete, lancement().first.ouvrir())
        }

    @Test
    fun changementDeCode() =
        runTest {
            val (base, securite) = lancement()
            base.ouvrir()
            securite.activerCode("123456".toCharArray())
            assertIs<ResultatCode.Faux>(securite.verifierCode("000000".toCharArray()))
            assertEquals(ResultatCode.Juste, securite.verifierCode("123456".toCharArray()))
            assertEquals(ResultatCode.Juste, securite.changerCode("123456".toCharArray(), "654321".toCharArray()))
            val (relance, _) = lancement()
            relance.ouvrir()
            assertIs<ResultatCode.Faux>(relance.deverrouillerAvecCode("123456".toCharArray()))
            assertEquals(ResultatCode.Juste, relance.deverrouillerAvecCode("654321".toCharArray()))
        }

    @Test
    fun verrouillageFermeLaBaseEffaceLaCleEtSuitLEtat() =
        runTest {
            val (base, securite) = lancement()
            base.ouvrir()
            assertEquals(EtatBase.Prete, base.etat.value)
            base.verrouiller()
            assertEquals(EtatBase.Prete, base.etat.value, "niveau Appareil : rien à verrouiller")
            securite.activerCode("123456".toCharArray())
            val session = sessions.last()
            val cle = checkNotNull(session.cle)
            val brute = checkNotNull(session.cleBrute)
            base.verrouiller()
            assertEquals(EtatBase.Verrouillee(empreinte = false), base.etat.value)
            assertNull(session.ouverte)
            assertTrue(cle.all { it == 0.toByte() }, "la clé doit être effacée de la mémoire")
            assertTrue(brute.all { it == 0.toByte() }, "la copie donnée à SQLCipher aussi")
            assertFalse(securite.activerCode("1234".toCharArray()), "plus de clé : rien à sceller")
            assertEquals(ResultatCode.Juste, base.deverrouillerAvecCode("123456".toCharArray()))
            assertEquals(EtatBase.Prete, base.etat.value)
            assertNotNull(session.ouverte, "base rouverte")
        }

    @Test
    fun essaisEtLongueurPourLesEcrans() =
        runTest {
            val (base, securite) = lancement()
            base.ouvrir()
            assertEquals(EtatEssaisCode.AUCUN, securite.essais())
            securite.activerCode("1234".toCharArray())
            assertEquals(4, base.longueurCode())
            base.verrouiller()
            repeat(3) { base.deverrouillerAvecCode("0000".toCharArray()) }
            assertEquals(EtatEssaisCode(3, Duration.ZERO, 2, Duration.ZERO), base.essais())
            repeat(2) { base.deverrouillerAvecCode("0000".toCharArray()) }
            val essais = base.essais()
            assertEquals(5, essais.echecs)
            assertTrue(essais.attente > 25.seconds, "attente de 30 s en cours : ${essais.attente}")
            assertEquals(1.minutes, essais.prochaineAttente)
            assertIs<ResultatCode.Attendre>(base.deverrouillerAvecCode("1234".toCharArray()))
        }

    @Test
    fun empreinteIndisponibleSansCapteurNiCode() =
        runTest {
            val (base, securite) = lancement()
            base.ouvrir()
            assertEquals(ResultatEmpreinte.INDISPONIBLE, securite.activerEmpreinte())
            assertEquals(ResultatEmpreinte.INDISPONIBLE, base.deverrouillerAvecEmpreinte())
            assertFalse(securite.empreinteActivee())
        }
}
