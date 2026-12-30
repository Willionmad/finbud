package app.finbud.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.finbud.designsystem.theme.FinBud
import app.finbud.designsystem.theme.FinBudTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** Police Inter embarquée et chiffres tabulaires (A39, V2_03 §3 et §10 ; DA-022). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [SDK_CAPTURES], qualifiers = QUALIFICATIFS_CAPTURES)
class TypographieTest {
    @get:Rule val compose = createComposeRule()

    /** Le test de V2_03 : « 1 111,11 € » et « 8 888,88 € » ont la même largeur, à toutes les tailles. */
    @Test fun montantsDeMemeLargeur() {
        val largeurs = mutableMapOf<String, List<Int>>()
        compose.setContent {
            FinBudTheme {
                val mesure = rememberTextMeasurer()
                val styles: List<TextStyle> =
                    with(FinBud.typo) { listOf(montantBandeau, montantCompact, montantLigne, corps, meta, etiquette) }
                listOf("1 111,11 €", "8 888,88 €", "0 000,00 €").forEach { texte ->
                    largeurs[texte] = styles.map { mesure.measure(texte, it).size.width }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(largeurs.getValue("1 111,11 €"), largeurs.getValue("8 888,88 €"))
        assertEquals(largeurs.getValue("1 111,11 €"), largeurs.getValue("0 000,00 €"))
    }

    /** Preuve que la police embarquée est bien Inter (et pas la police du téléphone) et que « tnum » agit. */
    @Test fun sansChiffresTabulairesLesLargeursDifferent() {
        var avec = 0
        var sans = 0
        compose.setContent {
            FinBudTheme {
                val mesure = rememberTextMeasurer()
                val style = FinBud.typo.montantBandeau
                avec = mesure.measure("1 111,11 €", style).size.width - mesure.measure("8 888,88 €", style).size.width
                sans =
                    mesure.measure("1 111,11 €", style.copy(fontFeatureSettings = null)).size.width -
                    mesure.measure("8 888,88 €", style.copy(fontFeatureSettings = null)).size.width
            }
        }
        compose.waitForIdle()
        assertEquals(0, avec)
        assertNotEquals(0, sans)
    }

    @Test fun planche() =
        compose.capturerPlanche("typographie") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val t = FinBud.typo
                val c = FinBud.couleurs
                Text("1 544,86 €", style = t.montantBandeau, color = c.texte)
                Text("1 111,11 €", style = t.montantBandeau, color = c.texte)
                Text("8 888,88 €", style = t.montantBandeau, color = c.texte)
                Text("Titre d’écran 19", style = t.titreEcran, color = c.texte)
                Text("Titre de section 16", style = t.titreSection, color = c.texte)
                Text("Texte courant : 14 sp, Inter, chiffres 0123456789", style = t.corps, color = c.texte)
                Text("Méta : 23 nov. · Survie", style = t.meta, color = c.texte2)
                Text("ÉTIQUETTE 11", style = t.etiquette, color = c.texte2)
                Text("−385,00 €   +2 600,00 €", style = t.montantLigne, color = c.texte)
            }
        }
}
