package app.finbud.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TextesTraduitsTest {
    @Test
    fun repereLesTextesEnDur() {
        val code =
            """
            Text("Bonjour")
            BoutonFinBud(texte = "Valider", onClick = {})
            EnTete(titre = stringResource(Res.string.titre))
            IconeFinBud(icone, contentDescription = "Retour")
            Text(
                "Version de FinBud",
                style = typo,
            )
            LigneNavigation("Aide", onClick = {})
            """.trimIndent()
        val problemes = TextesTraduits.textesEnDur("Ecran.kt", code)
        // Le texte écrit à la ligne sous « Text( » est trouvé à sa propre ligne (faute volontaire du lot 3).
        assertEquals(listOf(1, 2, 4, 6, 9), problemes.map { it.ligne })
        assertTrue(problemes[0].explication.contains("Bonjour"))
    }

    @Test
    fun ignoreLesChainesQuiNeSontPasDesTextesAffiches() {
        val code =
            """
            val r = Regex("[a-z]+")
            throw IllegalStateException("pile vide")
            error("état inconnu")
            @Suppress("MagicNumber")
            ECRAN("6.2b"),
            """.trimIndent()
        assertEquals(emptyList(), TextesTraduits.textesEnDur("Ecran.kt", code))
    }

    @Test
    fun ignoreCommentairesSymbolesEtChainesTechniques() {
        val code =
            """
            // Text("exemple dans un commentaire")
            /* libelle = "bloc
               de commentaire" */
            Text("•••• €")
            Text(texte)
            val cle = "theme"
            Modifier.testTag("planche")
            """.trimIndent()
        assertEquals(emptyList(), TextesTraduits.textesEnDur("Ecran.kt", code))
    }

    @Test
    fun litChainesEtPluriels() {
        val xml =
            """
            <resources>
                <string name="nom_app" translatable="false">FinBud</string>
                <string name="bonjour">Bonjour %1${'$'}s</string>
                <plurals name="non_lues">
                    <item quantity="one">%1${'$'}d non lue</item>
                    <item quantity="other">%1${'$'}d non lues</item>
                </plurals>
            </resources>
            """.trimIndent()
        val textes = TextesTraduits.lire(xml)
        assertEquals(listOf("bonjour", "non_lues"), textes.map { it.nom })
        assertEquals(setOf("%1\$s"), textes[0].parametres)
        assertEquals(setOf("one", "other"), textes[1].quantites)
    }

    @Test
    fun compareFrancaisEtAnglais() {
        val fr =
            listOf(
                TextesTraduits.Texte("a", emptySet()),
                TextesTraduits.Texte("b", setOf("%1\$s")),
                TextesTraduits.Texte("c", setOf("%1\$d"), setOf("one", "other")),
            )
        val en =
            listOf(
                TextesTraduits.Texte("b", setOf("%1\$d")),
                TextesTraduits.Texte("c", setOf("%1\$d"), setOf("other")),
                TextesTraduits.Texte("d", emptySet()),
            )
        val problemes = TextesTraduits.comparer("strings.xml", fr, en).map { it.explication }
        assertEquals(4, problemes.size, problemes.toString())
        assertTrue(problemes[0].contains("« a » existe en français"))
        assertTrue(problemes[1].contains("« d » existe en anglais"))
        assertTrue(problemes[2].contains("paramètres"))
        assertTrue(problemes[3].contains("one"))
    }

    @Test
    fun tousLesTextesDuProjetSontTraduits() {
        val racine = java.io.File("../..").canonicalFile
        val francais =
            racine.walkTopDown()
                .onEnter { it.name != "build" && it.name != "build-logic" && !it.name.startsWith(".") }
                .filter { it.name == "strings.xml" && it.parentFile.name == "values" }
                .toList()
        assertTrue(francais.size >= 2, "fichiers de textes introuvables depuis ${racine.absolutePath}")
        val problemes =
            francais.flatMap { fr ->
                val en = fr.parentFile.resolveSibling("values-en").resolve("strings.xml")
                TextesTraduits.comparer(fr.path, TextesTraduits.lire(fr.readText()), TextesTraduits.lire(en.readText()))
            }
        assertEquals(emptyList(), problemes)
    }
}
