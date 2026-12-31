package app.finbud.data.crypto

import android.content.Context
import android.security.keystore.KeyProperties
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTimedValue

/**
 * Niveau Coffre et empreinte (DA-008, DA-001) SUR LE PIXEL : vrai Keystore. Réglages Argon2id minimum OWASP pour
 * aller vite, sauf dans le test de mesure (réglages de FinBud). Le geste du doigt se teste à la main (lot 6).
 */
@RunWith(AndroidJUnit4::class)
class CoffreTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val dossier = File(context.noBackupFilesDir, "tests-coffre")
    private var maintenant = 1_000_000L
    private val trousseau =
        Trousseau(dossier, prefixe = "test-coffre", horloge = { maintenant }, reglages = ReglagesArgon2id.MINIMUM_OWASP)
    private val code = "123456".encodeToByteArray()
    private val faux = "000000".encodeToByteArray()

    @Before
    fun preparer() {
        trousseau.effacer()
        dossier.deleteRecursively()
    }

    @After
    fun nettoyer() {
        trousseau.effacer()
        dossier.deleteRecursively()
    }

    private fun activer(): ByteArray = trousseau.creerCleDeBase().also { trousseau.activerCode(code, it) }

    @Test
    fun activationLeNiveauAppareilDisparaitLeCodeOuvre() {
        val cle = activer()
        assertTrue(trousseau.codeActive())
        assertFalse(trousseau.appareil.cleExiste(), "le niveau Appareil doit disparaître")
        assertFailsWith<CleIllisible> { trousseau.ouvrirSansGeste() }
        assertContentEquals(cle, assertIs<EssaiCode.Ouvert>(trousseau.ouvrirAvecCode(code)).cleBase)
    }

    @Test
    fun mauvaisCodeCompteEtCinqEssaisLibresPuisAttente() {
        activer()
        repeat(4) { assertEquals(EssaiCode.MauvaisCode(it + 1, Duration.ZERO), trousseau.ouvrirAvecCode(faux)) }
        assertEquals(EssaiCode.MauvaisCode(5, 30.seconds), trousseau.ouvrirAvecCode(faux))
        // Pendant l'attente, même le BON code est refusé sans être vérifié.
        assertIs<EssaiCode.Attendre>(trousseau.ouvrirAvecCode(code))
        maintenant += 30_000
        assertIs<EssaiCode.Ouvert>(trousseau.ouvrirAvecCode(code))
        assertEquals(0 to Duration.ZERO, trousseau.coffre.etatDesEssais())
    }

    @Test
    fun codeDeFormeImpossibleCompteCommeFaux() {
        activer()
        assertEquals(EssaiCode.MauvaisCode(1, Duration.ZERO), trousseau.ouvrirAvecCode("12345".encodeToByteArray()))
    }

    @Test
    fun compteurEffaceAttenteMaximale() {
        activer()
        File(dossier, "test-coffre-essais-code.txt").delete()
        assertEquals(EssaiCode.Attendre(LimiteEssais.PALIERS.last()), trousseau.ouvrirAvecCode(code))
    }

    @Test
    fun sansLaCleDuKeystoreMemeLeBonCodeEchoue() {
        activer()
        CleKeystore.detruire("test-coffre.coffre")
        assertIs<EssaiCode.Illisible>(trousseau.ouvrirAvecCode(code))
    }

    @Test
    fun enveloppeDuCodeJamaisEnClairEtModifieeRefusee() {
        val cle = activer()
        val fichier = File(dossier, "test-coffre-enveloppe-code.bin")
        val octets = fichier.readBytes()
        assertFalse(octets.toList().windowed(cle.size).any { it == cle.toList() })
        octets[octets.size - 20] = (octets[octets.size - 20].toInt() xor 1).toByte()
        fichier.writeBytes(octets)
        assertIs<EssaiCode.Illisible>(trousseau.ouvrirAvecCode(code))
    }

    @Test
    fun changementExigeLAncienCode() {
        val cle = activer()
        assertIs<EssaiCode.MauvaisCode>(trousseau.changerCode(faux, "654321".encodeToByteArray()))
        assertIs<EssaiCode.Ouvert>(trousseau.changerCode(code, "654321".encodeToByteArray()))
        assertIs<EssaiCode.MauvaisCode>(trousseau.ouvrirAvecCode(code))
        val ouvert = assertIs<EssaiCode.Ouvert>(trousseau.ouvrirAvecCode("654321".encodeToByteArray()))
        assertContentEquals(cle, ouvert.cleBase)
    }

    @Test
    fun desactivationRetourAuNiveauAppareilMemeCle() {
        val cle = activer()
        assertIs<EssaiCode.MauvaisCode>(trousseau.desactiverCode(faux))
        assertTrue(trousseau.codeActive())
        assertIs<EssaiCode.Ouvert>(trousseau.desactiverCode(code))
        assertFalse(trousseau.codeActive())
        assertContentEquals(cle, trousseau.ouvrirSansGeste())
    }

    @Test
    fun activationInterrompueLeCodeFaitFoi() {
        val cle = trousseau.creerCleDeBase()
        trousseau.coffre.sceller(code, cle) // téléphone éteint avant la suppression du niveau Appareil
        assertTrue(trousseau.appareil.cleExiste())
        assertFailsWith<CleIllisible> { trousseau.ouvrirSansGeste() }
        assertIs<EssaiCode.Ouvert>(trousseau.ouvrirAvecCode(code))
        assertFalse(trousseau.appareil.cleExiste(), "l'enveloppe Appareil restante doit être supprimée")
    }

    @Test
    fun cleEmpreinteRespecteLesReglesEtRefuseSansDoigt() {
        activer()
        val outil = trousseau.empreinte.preparerActivation()
        val fiche = assertNotNull(trousseau.empreinte.ficheCle())
        assertTrue(fiche.isUserAuthenticationRequired, "pas d'authentification exigée")
        assertEquals(0, fiche.userAuthenticationValidityDurationSeconds, "une empreinte pour CHAQUE usage")
        assertEquals(KeyProperties.AUTH_BIOMETRIC_STRONG, fiche.userAuthenticationType)
        assertTrue(fiche.isInvalidatedByBiometricEnrollment, "nouvelle empreinte ne détruit pas la clé")
        // Sans doigt posé, la puce refuse de chiffrer : impossible d'activer l'empreinte en trichant.
        assertFailsWith<Exception> { outil.doFinal(ByteArray(32)) }
        assertFalse(trousseau.empreinte.activee())
        assertEquals(Empreinte.Preparation.NonActivee, trousseau.empreinte.preparerOuverture())
    }

    @Test
    fun mesureAvecLesReglagesDeFinBud() {
        val vrai = Trousseau(dossier, prefixe = "test-coffre-vrai")
        try {
            val cle = vrai.creerCleDeBase()
            val activation = measureTimedValue { vrai.activerCode(code, cle) }.duration
            val (ouvert, ouverture) = measureTimedValue { vrai.ouvrirAvecCode(code) }
            assertIs<EssaiCode.Ouvert>(ouvert)
            val niveau = CleKeystore.obtenir("test-coffre-vrai.coffre")?.let { CleKeystore.fiche(it).securityLevel }
            println(
                "FinBud : code activé en ${activation.inWholeMilliseconds} ms, ouvert en " +
                    "${ouverture.inWholeMilliseconds} ms (64 Mio, t=3, p=1), clé du code au niveau $niveau",
            )
            assertTrue(ouverture < 3.seconds, "ouverture trop lente : $ouverture")
        } finally {
            vrai.effacer()
        }
    }

    @Test
    fun argon2idIdentiqueAuPc() {
        assertEquals(RFC_9106, hex(rfc9106()))
    }

    private companion object {
        const val RFC_9106 = "0d640df58d78766c08c037a34a8b53c9d01ef0452d75b65eb52520e96b01e659"

        fun rfc9106(): ByteArray =
            Argon2idBouncyCastle.calculer(
                secret = ByteArray(32) { 0x01 },
                sel = ByteArray(16) { 0x02 },
                memoireKio = 32,
                iterations = 3,
                parallelisme = 4,
                tailleCle = 32,
                cleSecrete = ByteArray(8) { 0x03 },
                donneeAssociee = ByteArray(12) { 0x04 },
            )

        fun hex(octets: ByteArray) = octets.joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
    }
}
