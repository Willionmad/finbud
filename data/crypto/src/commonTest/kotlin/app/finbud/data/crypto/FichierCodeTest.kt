package app.finbud.data.crypto

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** Fichier de l'enveloppe du code, version 2 (DA-033) et lecture de la version 1 du lot 5. */
class FichierCodeTest {
    private val enveloppe = EnveloppeCle(ByteArray(12) { it.toByte() }, ByteArray(40) { (it * 3).toByte() })

    @Test
    fun allerRetourVersion2() {
        val octets = FichierCode(2, 6, enveloppe).enOctets()
        assertEquals(listOf<Byte>(2, 2, 6), octets.take(3))
        val relu = FichierCode.depuisOctets(octets)
        assertEquals(2, relu.generation)
        assertEquals(6, relu.longueur)
        assertContentEquals(enveloppe.enOctets(), relu.enveloppe.enOctets())
    }

    @Test
    fun version1DuLot5LueCommeAncienneGeneration() {
        val relu = FichierCode.depuisOctets(enveloppe.enOctets())
        assertEquals(FichierCode.GENERATION_ANCIENNE, relu.generation)
        assertNull(relu.longueur)
        assertFailsWith<IllegalStateException> { relu.enOctets() } // jamais réécrit en version 1
    }

    @Test
    fun laGenerationAlterne() {
        assertEquals(1, FichierCode.suivante(null))
        assertEquals(1, FichierCode.suivante(FichierCode.GENERATION_ANCIENNE))
        assertEquals(2, FichierCode.suivante(1))
        assertEquals(1, FichierCode.suivante(2))
    }

    @Test
    fun fichiersAbimesRefuses() {
        val bon = FichierCode(1, 4, enveloppe).enOctets()
        listOf(
            ByteArray(0),
            byteArrayOf(2, 1, 4),
            bon.copyOf().also { it[1] = 3 },
            bon.copyOf().also { it[2] = 5 },
            bon.copyOf().also { it[0] = 9 },
            bon.copyOf(10),
        ).forEach { assertFailsWith<EnveloppeIllisible> { FichierCode.depuisOctets(it) } }
    }

    @Test
    fun valeursImpossiblesRefuseesALaCreation() {
        assertFailsWith<IllegalArgumentException> { FichierCode(3, 6, enveloppe) }
        assertFailsWith<IllegalArgumentException> { FichierCode(1, 5, enveloppe) }
        assertFailsWith<IllegalArgumentException> { FichierCode(FichierCode.GENERATION_ANCIENNE, 6, enveloppe) }
    }
}
