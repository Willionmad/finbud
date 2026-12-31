package app.finbud.data.crypto

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull

/** Argon2id (DA-007) : exemples officiels et garde-fous. Les mêmes exemples tournent sur le Pixel. */
class Argon2idTest {
    private val sel = ByteArray(16) { (it * 7).toByte() }

    @Test
    fun exempleOfficielRfc9106() = assertEquals(RFC_9106_ATTENDU, hex(rfc9106()))

    @Test
    fun exempleDeLImplementationDeReference() = assertEquals(REFERENCE_ATTENDU, hex(reference()))

    @Test
    fun memeCodeMemeSelMemeCleSinonDifferente() {
        val reglages = ReglagesArgon2id.MINIMUM_OWASP
        val code = "123456".encodeToByteArray()
        val a = Argon2idBouncyCastle.deriver(code, sel, reglages)
        assertContentEquals(a, Argon2idBouncyCastle.deriver(code, sel, reglages))
        assertEquals(32, a.size)
        assertFalse(a.contentEquals(Argon2idBouncyCastle.deriver("123457".encodeToByteArray(), sel, reglages)))
        assertFalse(a.contentEquals(Argon2idBouncyCastle.deriver(code, sel.reversedArray(), reglages)))
    }

    @Test
    fun reglagesFaiblesOuDemesuresEtSelCourtRefuses() {
        val code = "123456".encodeToByteArray()
        listOf(
            ReglagesArgon2id(memoireKio = 1024, iterations = 3),
            ReglagesArgon2id(memoireKio = 4 * 1024 * 1024, iterations = 3),
            ReglagesArgon2id(memoireKio = 64 * 1024, iterations = 1),
            ReglagesArgon2id(memoireKio = 64 * 1024, iterations = 11),
            ReglagesArgon2id(memoireKio = 64 * 1024, iterations = 3, parallelisme = 5),
        ).forEach { assertFailsWith<IllegalArgumentException> { Argon2idBouncyCastle.deriver(code, sel, it) } }
        assertFailsWith<IllegalArgumentException> {
            Argon2idBouncyCastle.deriver(code, ByteArray(8), ReglagesArgon2id.FINBUD)
        }
        assertNull(ReglagesArgon2id.FINBUD.refus())
    }

    companion object {
        const val RFC_9106_ATTENDU = "0d640df58d78766c08c037a34a8b53c9d01ef0452d75b65eb52520e96b01e659"
        const val REFERENCE_ATTENDU = "09316115d5cf24ed5a15a31a3ba326e5cf32edc24702987c02b6566f61913cf7"

        /** RFC 9106 §5.3 : exemple officiel d'Argon2id (avec clé secrète et donnée associée). */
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

        /** Implémentation de référence (test.c) : « password » / « somesalt », 64 Mio, t=2, p=1. */
        fun reference(): ByteArray =
            Argon2idBouncyCastle.calculer(
                secret = "password".encodeToByteArray(),
                sel = "somesalt".encodeToByteArray(),
                memoireKio = 65_536,
                iterations = 2,
                parallelisme = 1,
                tailleCle = 32,
            )

        fun hex(octets: ByteArray) = octets.joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }
    }
}
