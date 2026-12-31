package app.finbud.data.crypto

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Enveloppe intérieure du code (DA-008, format version 1). */
class EnveloppeCodeTest {
    private val cleBase = ByteArray(32) { (it + 1).toByte() }
    private val code = "123456".encodeToByteArray()
    private val reglages = ReglagesArgon2id.MINIMUM_OWASP
    private val argon = Argon2idBouncyCastle

    @Test
    fun bonCodeOuvreEtRendLaCle() {
        val octets = EnveloppeCode.sceller(code, cleBase, reglages, argon)
        assertEquals(83, octets.size)
        val ouverture = assertIs<EnveloppeCode.Ouverture.Ouverte>(EnveloppeCode.ouvrir(code, octets, argon))
        assertContentEquals(cleBase, ouverture.cleBase)
    }

    @Test
    fun mauvaisCodeRefuse() {
        val octets = EnveloppeCode.sceller(code, cleBase, reglages, argon)
        assertIs<EnveloppeCode.Ouverture.MauvaisCode>(EnveloppeCode.ouvrir("654321".encodeToByteArray(), octets, argon))
    }

    @Test
    fun panneTechniqueNestPasUnMauvaisCode() {
        // Revue de sécurité S5 : une panne (ici une clé tirée du code de 5 octets, que AES refuse) ne doit pas
        // répondre « code incorrect » au bon code.
        val octets = EnveloppeCode.sceller(code, cleBase, reglages, argon)
        val enPanne = DerivationCode { _, _, _ -> ByteArray(5) }
        assertIs<EnveloppeCode.Ouverture.Illisible>(EnveloppeCode.ouvrir(code, octets, enPanne))
    }

    @Test
    fun deuxScellementsDuMemeCodeSontDifferents() {
        val a = EnveloppeCode.sceller(code, cleBase, reglages, argon)
        val b = EnveloppeCode.sceller(code, cleBase, reglages, argon)
        assertFalse(a.contentEquals(b), "sel et numéro unique doivent être neufs à chaque fois")
        val clair = cleBase.toList()
        assertFalse(a.toList().windowed(32).any { it == clair }, "clé de base visible en clair")
    }

    @Test
    fun enTeteModifieRendLEnveloppeInutilisable() {
        val octets = EnveloppeCode.sceller(code, cleBase, reglages, argon)
        octets[10] = (octets[10].toInt() xor 1).toByte() // un bit du sel
        assertIs<EnveloppeCode.Ouverture.MauvaisCode>(EnveloppeCode.ouvrir(code, octets, argon))
    }

    @Test
    fun formeOuReglagesSuspectsRefusesSansCalcul() {
        var calculs = 0
        val espion =
            DerivationCode { s, sel, r ->
                calculs++
                argon.deriver(s, sel, r)
            }
        val bonne = EnveloppeCode.sceller(code, cleBase, reglages, argon)
        val affaiblie =
            bonne.copyOf().also {
                it[1] = 0
                it[2] = 0
                it[3] = 4
                it[4] = 0
            } // 1 Mio
        val version2 = bonne.copyOf().also { it[0] = 2 }
        listOf(affaiblie, version2, bonne.copyOf(40), byteArrayOf()).forEach {
            assertIs<EnveloppeCode.Ouverture.Illisible>(EnveloppeCode.ouvrir(code, it, espion))
        }
        assertEquals(0, calculs)
    }

    @Test
    fun reglagesDeFinBudEnregistresDansLEnTete() {
        val octets = EnveloppeCode.sceller(code, cleBase, ReglagesArgon2id.FINBUD, argon)
        assertEquals(1, octets[0])
        assertEquals(
            64 * 1024,
            ((octets[1].toInt() and 0xff) shl 24) or ((octets[2].toInt() and 0xff) shl 16) or
                ((octets[3].toInt() and 0xff) shl 8) or (octets[4].toInt() and 0xff),
        )
        assertEquals(3, octets[5].toInt())
        assertTrue(EnveloppeCode.ouvrir(code, octets, argon) is EnveloppeCode.Ouverture.Ouverte)
    }
}
