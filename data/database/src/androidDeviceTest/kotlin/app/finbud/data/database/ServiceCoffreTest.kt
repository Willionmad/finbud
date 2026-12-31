package app.finbud.data.database

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.finbud.core.model.EtatBase
import app.finbud.core.model.ResultatCode
import app.finbud.core.model.ResultatEmpreinte
import app.finbud.data.crypto.DemandeEmpreinte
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
import kotlin.test.assertTrue

/** Base verrouillée par le code FinBud (lot 5), SUR LE PIXEL : vrai SQLCipher, vrai Keystore. */
@RunWith(AndroidJUnit4::class)
class ServiceCoffreTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val dossier = File(context.noBackupFilesDir, "tests-service-coffre")
    private val fichier = File(dossier, "test.db")
    private val trousseau = Trousseau(dossier, prefixe = "test-service", reglages = ReglagesArgon2id.MINIMUM_OWASP)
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
            assertEquals(ResultatCode.Juste, securite.changerCode("123456".toCharArray(), "654321".toCharArray()))
            val (relance, _) = lancement()
            relance.ouvrir()
            assertIs<ResultatCode.Faux>(relance.deverrouillerAvecCode("123456".toCharArray()))
            assertEquals(ResultatCode.Juste, relance.deverrouillerAvecCode("654321".toCharArray()))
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
