package app.finbud.data.crypto

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class EnveloppeCleTest {
    private val iv = ByteArray(12) { it.toByte() }
    private val chiffre = ByteArray(48) { (100 + it).toByte() }

    @Test
    fun formatVersion1De62Octets() {
        val octets = EnveloppeCle(iv, chiffre).enOctets()
        assertEquals(62, octets.size)
        assertEquals(1, octets[0])
        assertEquals(12, octets[1])
        val relue = EnveloppeCle.depuisOctets(octets)
        assertContentEquals(iv, relue.iv)
        assertContentEquals(chiffre, relue.chiffre)
    }

    @Test
    fun lEnveloppeNeSeModifiePasDeLExterieur() {
        val source = iv.copyOf()
        val enveloppe = EnveloppeCle(source, chiffre)
        source[0] = 99
        enveloppe.iv[1] = 99
        assertContentEquals(iv, enveloppe.iv)
    }

    @Test
    fun formatsInconnusOuAbimesRefuses() {
        val bonne = EnveloppeCle(iv, chiffre).enOctets()
        val cas =
            listOf(
                byteArrayOf(),
                byteArrayOf(1),
                bonne.copyOf().also { it[0] = 2 },
                bonne.copyOf().also { it[1] = 16 },
                bonne.copyOf(2 + 12 + 16),
            )
        cas.forEach { assertFailsWith<EnveloppeIllisible> { EnveloppeCle.depuisOctets(it) } }
    }

    @Test
    fun tailleDuNumeroUniqueEtDuSceauVerifiees() {
        assertFailsWith<IllegalArgumentException> { EnveloppeCle(ByteArray(16), chiffre) }
        assertFailsWith<IllegalArgumentException> { EnveloppeCle(iv, ByteArray(16)) }
    }
}
