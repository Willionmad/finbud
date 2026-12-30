package app.finbud.buildlogic

import app.finbud.buildlogic.jetons.Contrastes
import app.finbud.buildlogic.jetons.Couleur
import app.finbud.buildlogic.jetons.ErreurJetons
import app.finbud.buildlogic.jetons.GenerateurKotlin
import app.finbud.buildlogic.jetons.Jetons
import app.finbud.buildlogic.jetons.Mode
import java.io.File
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Les jetons de design : lecture, contrastes (WCAG) et code fabriqué (DA-021). */
class JetonsTest {
    private fun json(
        couleurs: String =
            """
            "texte": { "role": "Texte", "clair": "#1C1917", "sombre": "#F0ECE4" },
            "fond": { "role": "Fond", "clair": "#FAF8F5", "sombre": "#0E1513" },
            "alerte": { "role": "Alerte", "clair": "#FB7185", "sombre": "#FB7185" }
            """,
        daltonien: String = """"alerte": { "clair": "#E69F00", "sombre": "#E69F00" }""",
        contrastes: String = """{ "devant": "texte", "derriere": "fond", "minimum": 4.5, "usage": "texte" }""",
    ) = """
        {
          "couleurs": { $couleurs },
          "daltonien": { $daltonien },
          "contrastes": [ $contrastes ],
          "textes": { "corps": { "role": "Corps", "taille": 14, "graisse": 400, "interligne": 20 } },
          "rayons": { "carte": { "role": "Carte", "dp": 16 } },
          "tailles": { "cibleTactile": { "role": "Cible", "dp": 48 } }
        }
    """

    private fun proche(
        attendu: Double,
        obtenu: Double,
    ) = assertTrue(abs(attendu - obtenu) < 0.01, "attendu ≈ $attendu, obtenu $obtenu")

    @Test fun contrastesDeReferenceWcag() {
        proche(21.0, Couleur.contraste(Couleur.lire("#000000"), Couleur.lire("#FFFFFF")))
        proche(1.0, Couleur.contraste(Couleur.lire("#777777"), Couleur.lire("#777777")))
        // Valeurs annoncées par V2_03 : texte sur l'ivoire 16,5:1 (arrondi), blanc sur le cuivré 5,2:1.
        proche(16.50, Couleur.contraste(Couleur.lire("#1C1917"), Couleur.lire("#FAF8F5")))
        proche(5.18, Couleur.contraste(Couleur.lire("#FFFFFF"), Couleur.lire("#C2410C")))
    }

    @Test fun lectureDesCouleurs() {
        assertEquals(Couleur(0xFA, 0xF8, 0xF5), Couleur.lire("#FAF8F5"))
        assertEquals(Couleur(0, 0, 0, 0x73), Couleur.lire("#00000073"))
        assertEquals("Color(0xFFFAF8F5)", Couleur.lire("#faf8f5").enKotlin())
        assertFailsWith<ErreurJetons> { Couleur.lire("FAF8F5") }
        assertFailsWith<ErreurJetons> { Couleur.lire("#FAF") }
    }

    @Test fun lesQuatreModes() {
        val alerte = Jetons.lire(json()).couleur("alerte")
        assertEquals(Couleur.lire("#FB7185"), alerte.dans(Mode.CLAIR))
        assertEquals(Couleur.lire("#E69F00"), alerte.dans(Mode.CLAIR_DALTONIEN))
        assertEquals(Couleur.lire("#E69F00"), alerte.dans(Mode.SOMBRE_DALTONIEN))
        // Une couleur sans valeur daltonienne reste la même.
        val texte = Jetons.lire(json()).couleur("texte")
        assertEquals(texte.dans(Mode.SOMBRE), texte.dans(Mode.SOMBRE_DALTONIEN))
    }

    @Test fun contrasteInsuffisantDetecteDansLeBonMode() {
        // Gris clair sur ivoire : correct nulle part en clair, correct en sombre.
        val j =
            Jetons.lire(
                json(
                    couleurs =
                        """
                        "texte": { "role": "Texte", "clair": "#B0AAA0", "sombre": "#F0ECE4" },
                        "fond": { "role": "Fond", "clair": "#FAF8F5", "sombre": "#0E1513" },
                        "alerte": { "role": "Alerte", "clair": "#FB7185", "sombre": "#FB7185" }
                        """,
                ),
            )
        val echecs = Contrastes.mesurer(j).filterNot { it.conforme }
        assertEquals(setOf(Mode.CLAIR, Mode.CLAIR_DALTONIEN), echecs.map { it.mode }.toSet())
        val rapport = Contrastes.rapport(Contrastes.mesurer(j))
        assertTrue(rapport.startsWith("ROUGE : 2 contraste(s)"))
        assertTrue("ÉCHEC" in rapport.lines()[2])
    }

    @Test fun rapportTronqueSansArrondirVersLeHaut() {
        // #767676 sur blanc fait 4,54:1 ; #777777 fait 4,47:1 : il doit s'afficher 4,47, jamais 4,50.
        val j =
            Jetons.lire(
                json(
                    couleurs =
                        """
                        "texte": { "role": "T", "clair": "#777777", "sombre": "#777777" },
                        "fond": { "role": "F", "clair": "#FFFFFF", "sombre": "#FFFFFF" },
                        "alerte": { "role": "A", "clair": "#000000", "sombre": "#000000" }
                        """,
                ),
            )
        val ligne = Contrastes.mesurer(j).first().enTexte()
        assertTrue("4,47:1" in ligne, ligne)
    }

    @Test fun couleurTransparenteRefuseeDansUnContraste() {
        val j =
            Jetons.lire(
                json(
                    couleurs =
                        """
                        "texte": { "role": "T", "clair": "#00000073", "sombre": "#000000" },
                        "fond": { "role": "F", "clair": "#FFFFFF", "sombre": "#FFFFFF" },
                        "alerte": { "role": "A", "clair": "#000000", "sombre": "#000000" }
                        """,
                ),
            )
        assertFailsWith<ErreurJetons> { Contrastes.mesurer(j) }
    }

    @Test fun incoherencesRefusees() {
        assertFailsWith<ErreurJetons> {
            Jetons.lire(json(contrastes = """{ "devant": "inconnue", "derriere": "fond", "minimum": 3, "usage": "x" }"""))
        }
        assertFailsWith<ErreurJetons> { Jetons.lire(json(daltonien = """"rouge": { "clair": "#000000", "sombre": "#000000" }""")) }
        assertFailsWith<ErreurJetons> {
            Jetons.lire(json(couleurs = """"Fond-2": { "role": "x", "clair": "#000000", "sombre": "#000000" }""", contrastes = ""))
        }
        assertFailsWith<ErreurJetons> { Jetons.lire("""{ "couleurs": {} }""") }
    }

    @Test fun codeFabrique() {
        val code = GenerateurKotlin.generer(Jetons.lire(json()))
        assertTrue("package app.finbud.designsystem.jetons" in code)
        assertTrue("val clairDaltonien: CouleursFinBud =" in code)
        assertTrue("alerte = Color(0xFFE69F00)," in code)
        assertTrue("val corps: StyleTexteJeton = StyleTexteJeton(14.sp, FontWeight(400), 20.sp)" in code)
        assertTrue("val cibleTactile: Dp = 48.dp" in code)
    }

    /** Le vrai fichier du projet : lisible, et tous ses contrastes sont conformes dans les 4 modes. */
    @Test fun fichierDuProjetConforme() {
        val fichier = File("../../designsystem/jetons/jetons-finbud.json")
        val jetons = Jetons.lire(fichier.readText())
        val mesures = Contrastes.mesurer(jetons)
        assertEquals(emptyList(), mesures.filterNot { it.conforme }.map { it.enTexte() })
        assertTrue(mesures.size >= 4 * 30)
    }
}
