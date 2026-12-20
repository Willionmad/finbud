package app.finbud.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** La règle maison « aucun nombre à virgule dans le noyau ». */
class ArgentSansVirguleTest {
    private fun extraits(code: String) = ArgentSansVirgule.analyser(code).map { it.extrait }

    @Test fun codeEnCentimesAccepte() {
        val code =
            """
            fun total(a: Long, b: Long): Long = a + b
            val taux = 1_000L
            val centimes = 154_486L
            val version = Int.MAX_VALUE
            """.trimIndent()
        assertTrue(ArgentSansVirgule.analyser(code).isEmpty())
    }

    @Test fun typesAVirguleRefuses() {
        assertEquals(listOf("Double"), extraits("val x: Double = y"))
        assertEquals(listOf("Float"), extraits("fun f(x: Float) {}"))
        assertEquals(listOf("toDouble"), extraits("val x = a.toDouble()"))
        assertEquals(listOf("toFloat"), extraits("val x = a.toFloat()"))
    }

    @Test fun nombresAVirguleRefuses() {
        assertEquals(listOf("1.5"), extraits("val x = 1.5"))
        assertEquals(listOf("2f"), extraits("val x = 2f"))
        assertEquals(listOf("2.0F"), extraits("val x = 2.0F"))
        assertEquals(listOf("1e3"), extraits("val x = 1e3"))
        assertEquals(listOf("1.5e-3"), extraits("val x = 1.5e-3"))
    }

    @Test fun lesAppelsDeMethodeNeSontPasDesNombres() {
        assertTrue(extraits("val x = liste.size.coerceAtLeast(1)").isEmpty())
        assertTrue(extraits("val x = a.b1.c2").isEmpty())
    }

    @Test fun commentairesEtTextesIgnores() {
        val code =
            """
            // Exemple : 1,5 € ou 1.5 en Double
            /* bloc : 2.5f, Float */
            val texte = "1.5 Double \" encore 2.5"
            val brut = ${"\"\"\""}3.5 Float${"\"\"\""}
            val c = '1'
            val ok = 12L
            """.trimIndent()
        assertTrue(ArgentSansVirgule.analyser(code).isEmpty(), ArgentSansVirgule.analyser(code).toString())
    }

    @Test fun numeroDeLigneJuste() {
        val code = "val a = 1L\n/* commentaire\nsur deux lignes */\nval b = 0.5"
        assertEquals(listOf(ArgentSansVirgule.Infraction(4, "0.5")), ArgentSansVirgule.analyser(code))
    }

    @Test fun commentaireNonFermeEtTexteNonFermeSansPlantage() {
        assertTrue(ArgentSansVirgule.analyser("val a = 1L /* jamais fermé 1.5").isEmpty())
        assertTrue(ArgentSansVirgule.analyser("val t = \"pas fermé 1.5").isEmpty())
    }
}
