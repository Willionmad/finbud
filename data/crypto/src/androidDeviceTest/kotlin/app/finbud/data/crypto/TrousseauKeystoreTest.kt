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
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Tests SUR LE PIXEL (vrai Keystore). Les clés de test ont leur propre préfixe et vivent dans l'application
 * de test : celles de FinBud ne sont pas touchées.
 */
@RunWith(AndroidJUnit4::class)
class TrousseauKeystoreTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val dossier = File(context.noBackupFilesDir, "tests-trousseau")
    private val trousseau = TrousseauKeystore(dossier, prefixe = "test")
    private val fichier = File(dossier, "test-enveloppe-appareil.bin")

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

    @Test
    fun cleRangeePuisRelueALIdentique() {
        assertFalse(trousseau.cleExiste())
        val creee = trousseau.creerCleDeBase()
        assertEquals(TAILLE_CLE_BASE, creee.size)
        assertTrue(trousseau.cleExiste())
        assertContentEquals(creee, trousseau.ouvrirCleDeBase())
    }

    @Test
    fun deuxClesDeBaseSontDifferentes() {
        val premiere = trousseau.creerCleDeBase()
        trousseau.effacer()
        assertFalse(premiere.contentEquals(trousseau.creerCleDeBase()))
    }

    @Test
    fun laCleNEstJamaisEcriteEnClair() {
        val cle = trousseau.creerCleDeBase()
        val octets = fichier.readBytes()
        assertEquals(62, octets.size)
        assertFalse(octets.toList().windowed(cle.size).any { it == cle.toList() }, "clé visible en clair")
    }

    @Test
    fun uneCleExistanteNEstJamaisRemplacee() {
        trousseau.creerCleDeBase()
        assertFailsWith<IllegalStateException> { trousseau.creerCleDeBase() }
    }

    @Test
    fun enveloppeModifieeDUnBitRefusee() {
        trousseau.creerCleDeBase()
        val octets = fichier.readBytes()
        octets[octets.size - 20] = (octets[octets.size - 20].toInt() xor 1).toByte()
        fichier.writeBytes(octets)
        assertFailsWith<CleIllisible> { trousseau.ouvrirCleDeBase() }
    }

    @Test
    fun enveloppeCoupeeRefusee() {
        trousseau.creerCleDeBase()
        fichier.writeBytes(fichier.readBytes().copyOf(20))
        assertFailsWith<CleIllisible> { trousseau.ouvrirCleDeBase() }
    }

    @Test
    fun cleMaterielleNonExtractibleEtTelephoneDeverrouilleExige() {
        trousseau.creerCleDeBase()
        val fiche = assertNotNull(trousseau.ficheCle())
        assertTrue(
            fiche.securityLevel == KeyProperties.SECURITY_LEVEL_STRONGBOX ||
                fiche.securityLevel == KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT,
            "clé non protégée par le matériel (niveau ${fiche.securityLevel})",
        )
        assertTrue(fiche.isUnlockedDeviceRequired, "la clé n'exige pas un téléphone déverrouillé")
        assertFalse(fiche.isUserAuthenticationRequired, "niveau Appareil : aucun geste demandé")
        // Le Pixel 10 Pro a une puce StrongBox (Titan M2) : la clé doit y être.
        println("FinBud : clé Appareil rangée au niveau ${fiche.securityLevel} (2 = StrongBox, 1 = TEE)")
    }

    @Test
    fun cryptoEffacementRendLaCleIllisible() {
        trousseau.creerCleDeBase()
        val enveloppe = fichier.readBytes()
        trousseau.effacer()
        assertFalse(trousseau.cleExiste())
        // Même en remettant l'ancienne enveloppe, la clé du Keystore a disparu : plus rien ne s'ouvre.
        dossier.mkdirs()
        fichier.writeBytes(enveloppe)
        assertFailsWith<CleIllisible> { trousseau.ouvrirCleDeBase() }
    }

    @Test
    fun sansEnveloppeRienNeSOuvre() {
        assertFailsWith<CleIllisible> { trousseau.ouvrirCleDeBase() }
    }
}
