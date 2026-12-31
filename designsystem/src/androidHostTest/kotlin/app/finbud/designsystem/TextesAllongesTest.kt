package app.finbud.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import app.finbud.designsystem.composants.BarreOnglets
import app.finbud.designsystem.composants.BoutonFinBud
import app.finbud.designsystem.composants.BoutonRond
import app.finbud.designsystem.composants.EnTete
import app.finbud.designsystem.composants.EtatVide
import app.finbud.designsystem.composants.IconesFinBud
import app.finbud.designsystem.composants.LigneInterrupteur
import app.finbud.designsystem.composants.LigneNavigation
import app.finbud.designsystem.composants.Onglet
import app.finbud.designsystem.composants.SelecteurSegmente
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Allonge un texte d'au moins 40 % : une traduction est souvent plus longue que le français (V2_24 C.7). */
internal fun allonger(texte: String): String = texte + " " + texte.take((texte.length * 2 + 4) / 5)

/**
 * Test « +40 % » : les composants avec des textes 40 % plus longs, sur le plus petit écran (360 dp),
 * texte ×1 et ×2. Rien ne doit déborder ni se chevaucher ; un mot trop long passe à la ligne ou rétrécit.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [SDK_CAPTURES], qualifiers = QUALIFICATIFS_CAPTURES)
class TextesAllongesTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun allongerAjouteAuMoinsQuarantePourCent() {
        listOf("Stats", "Paramètres", "Coach et bilan de santé").forEach {
            assertTrue(allonger(it).length >= it.length * 7 / 5, it)
        }
        assertEquals("Profil Pro", allonger("Profil"))
    }

    @Test fun planche() =
        compose.capturerPlanche(
            "textes-allonges",
            configs = ConfigCapture.TOUTES.filter { it.largeurDp == 360 && it.echelleTexte != 1.5f && !it.daltonien },
        ) { Planche() }
}

@Composable
private fun Planche() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        EnTete(allonger("Gestion des charges"), onRetour = {}, descriptionRetour = "Retour") {
            BoutonRond(IconesFinBud.cloche, "Notifications", {}, badge = 3)
        }
        LigneNavigation(allonger("Coach et bilan de santé"), {}, detail = allonger("Mars"))
        LigneNavigation(allonger("Portefeuilles et catégories"), {})
        SelecteurSegmente(listOf("Clair", "Sombre", "Automatique").map(::allonger), 2, {})
        LigneInterrupteur(
            allonger("Mode daltonien"),
            active = true,
            onChange = {},
            detail = allonger("Couleurs adaptées, motifs et repères renforcés"),
        )
        BoutonFinBud(allonger("Créer mon compte"), {})
        EtatVide(allonger("Bientôt ici"), allonger("Cet écran arrive dans une prochaine version de FinBud."))
        BarreOnglets(
            onglets =
                listOf(
                    Onglet(allonger("Accueil"), IconesFinBud.accueil),
                    Onglet(allonger("Projets"), IconesFinBud.projets),
                    Onglet(allonger("Stats"), IconesFinBud.stats),
                    Onglet(allonger("Profil"), IconesFinBud.profil),
                ),
            selection = 0,
            onSelection = {},
            libelleScan = allonger("Scan"),
            onScan = {},
        )
    }
}
