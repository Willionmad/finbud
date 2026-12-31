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
import kotlin.concurrent.thread
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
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

    // Même allumage tout au long du test : l'heure et le temps depuis l'allumage avancent ensemble.
    private val horloge = HorlogeTelephone { InstantTelephone(maintenant, demarrage = 1, monotoneMs = maintenant) }
    private val trousseau =
        Trousseau(dossier, prefixe = "test-coffre", horloge = horloge, reglages = ReglagesArgon2id.MINIMUM_OWASP)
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
        CleKeystore.detruire(checkNotNull(trousseau.coffre.rangement.aliasActuel()))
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
    fun changementAlterneLaCleDuKeystoreEtRetientLaLongueur() {
        activer()
        assertEquals(6, trousseau.longueurCode())
        val premiere = checkNotNull(trousseau.coffre.rangement.aliasActuel())
        assertIs<EssaiCode.Ouvert>(trousseau.changerCode(code, "4321".encodeToByteArray()))
        val seconde = checkNotNull(trousseau.coffre.rangement.aliasActuel())
        assertNotEquals(premiere, seconde, "le nouveau code doit avoir sa propre clé du Keystore")
        assertFalse(CleKeystore.existe(premiere), "l'ancienne clé doit être détruite APRÈS l'écriture")
        assertTrue(CleKeystore.existe(seconde))
        assertEquals(4, trousseau.longueurCode())
        assertIs<EssaiCode.Ouvert>(trousseau.ouvrirAvecCode("4321".encodeToByteArray()))
    }

    @Test
    fun changementInterrompuLeFichierDesigneToujoursUneClePresente() {
        activer()
        val actuelle = checkNotNull(trousseau.coffre.rangement.aliasActuel())
        // Reste d'un changement coupé avant l'écriture : une clé de l'autre génération traîne.
        val autre = if (actuelle.endsWith(".1")) "test-coffre.coffre.2" else "test-coffre.coffre.1"
        CleKeystore.creer(autre)
        assertIs<EssaiCode.Ouvert>(trousseau.ouvrirAvecCode(code), "la clé restante ne gêne pas")
        assertIs<EssaiCode.Ouvert>(trousseau.changerCode(code, "654321".encodeToByteArray()))
        assertEquals(autre, trousseau.coffre.rangement.aliasActuel())
        assertFalse(CleKeystore.existe(actuelle))
        trousseau.effacer()
        assertFalse(CleKeystore.existe(autre), "effacer détruit toutes les clés du code")
    }

    @Test
    fun horlogeDuTelephoneLisible() {
        val instant = HorlogeAndroid(context.contentResolver).maintenant()
        assertTrue(instant.demarrage >= 1, "numéro d'allumage illisible : ${instant.demarrage}")
        assertTrue(instant.monotoneMs > 0)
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
    fun enveloppeDEmpreinteAbimeeLeCodeResteSeulPossible() {
        // Revue de sécurité S4 : fichier de l'empreinte vide (coupure, disque abîmé). Avant : exception, donc plantage
        // de 6.3b avant que le pavé soit utilisable. Maintenant : l'empreinte est mise de côté, le code ouvre.
        activer()
        trousseau.empreinte.preparerActivation() // clé de l'empreinte créée (sans doigt, pas d'enveloppe)
        File(dossier, "test-coffre-enveloppe-empreinte.bin").writeBytes(ByteArray(0))
        assertTrue(trousseau.empreinte.activee())
        assertEquals(Empreinte.Preparation.NonActivee, trousseau.empreinte.preparerOuverture())
        assertFalse(trousseau.empreinte.activee(), "l'empreinte abîmée doit être mise de côté")
        assertIs<EssaiCode.Ouvert>(trousseau.ouvrirAvecCode(code))
    }

    @Test
    fun panneTechniqueNiCodeFauxNiEssaiCompte() {
        // Revue de sécurité S5 : chiffrement en panne (clé tirée du code de 5 octets) avec le BON code.
        activer()
        val enPanne =
            CoffreCode(dossier, "test-coffre", horloge, { _, _, _ -> ByteArray(5) }, ReglagesArgon2id.MINIMUM_OWASP)
        assertIs<EssaiCode.Illisible>(enPanne.essayer(code))
        assertEquals(0 to Duration.ZERO, trousseau.coffre.etatDesEssais(), "une panne ne compte pas comme un essai")
    }

    @Test
    fun deuxEssaisEnMemeTempsComptentDeuxEchecs() {
        // Revue de sécurité S10 : le compteur est lu, augmenté et réécrit sans qu'un autre essai s'intercale.
        activer()
        List(2) { thread { trousseau.ouvrirAvecCode(faux) } }.forEach { it.join() }
        assertEquals(2, trousseau.coffre.etatDesEssais().first)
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
        val vrai = Trousseau(dossier, prefixe = "test-coffre-vrai", horloge = HorlogeAndroid(context.contentResolver))
        try {
            val cle = vrai.creerCleDeBase()
            val activation = measureTimedValue { vrai.activerCode(code, cle) }.duration
            val (ouvert, ouverture) = measureTimedValue { vrai.ouvrirAvecCode(code) }
            assertIs<EssaiCode.Ouvert>(ouvert)
            val cleDuCode =
                vrai.coffre.rangement
                    .aliasActuel()
                    ?.let { CleKeystore.obtenir(it) }
            val niveau = cleDuCode?.let { CleKeystore.fiche(it).securityLevel }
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
