package app.finbud

import org.junit.Test
import java.io.File
import kotlin.test.assertEquals

/**
 * La couleur de la fenêtre au démarrage (res/values/couleurs.xml et res/values-night/couleurs.xml)
 * doit rester celle du jeton « fond » du design system,
 * sinon l'écran « clignote » d'une teinte à l'autre à l'ouverture.
 */
class CouleursFenetreTest {
    private val jetons = File("../designsystem/jetons/jetons-finbud.json").readText()

    private fun jetonFond(mode: String): String =
        Regex(""""fond"\s*:\s*\{[^}]*"$mode"\s*:\s*"(#[0-9A-Fa-f]{6})"""").find(jetons)?.groupValues?.get(1)
            ?: error("jeton « fond » ($mode) introuvable")

    private fun couleurFenetre(dossier: String): String =
        Regex("""<color name="fond">(#[0-9A-Fa-f]{6})</color>""")
            .find(File("src/main/res/$dossier/couleurs.xml").readText())
            ?.groupValues
            ?.get(1) ?: error("couleur « fond » introuvable dans $dossier")

    @Test fun fondClairIdentiqueAuJeton() =
        assertEquals(
            jetonFond("clair").uppercase(),
            couleurFenetre("values").uppercase(),
        )

    @Test fun fondSombreIdentiqueAuJeton() =
        assertEquals(jetonFond("sombre").uppercase(), couleurFenetre("values-night").uppercase())
}
