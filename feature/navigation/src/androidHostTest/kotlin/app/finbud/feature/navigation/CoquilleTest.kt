package app.finbud.feature.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.finbud.designsystem.ConfigCapture
import app.finbud.designsystem.QUALIFICATIFS_ANGLAIS
import app.finbud.designsystem.QUALIFICATIFS_CAPTURES
import app.finbud.designsystem.SDK_CAPTURES
import app.finbud.designsystem.capturerEcran
import app.finbud.designsystem.theme.FinBudTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** La coque de navigation en images (comparées aux références) et au doigt (simulé). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [SDK_CAPTURES], qualifiers = QUALIFICATIFS_CAPTURES)
class CoquilleTest {
    @get:Rule val compose = createComposeRule()

    @Test fun accueil() = compose.capturerEcran("coquille-accueil") { CoquilleFinBud() }

    @Test fun menu() =
        compose.capturerEcran(
            "coquille-menu",
            avant = { onNodeWithContentDescription("Ouvrir le menu").performClick() },
        ) {
            CoquilleFinBud()
        }

    @Test fun ecranVide() =
        compose.capturerEcran("coquille-ecran-vide") {
            CoquilleFinBud(pileDeDepart = PileNavigation.depart().ouvrir(Destination.CHARGES))
        }

    @Test fun viseurSansBarre() =
        compose.capturerEcran("coquille-viseur", configs = ConfigCapture.TOUTES.take(1)) {
            CoquilleFinBud(pileDeDepart = PileNavigation.depart().ouvrir(Destination.VISEUR))
        }

    @Test
    fun leMenuOuvreLEcranChoisi() {
        compose.setContent { FinBudTheme { CoquilleFinBud() } }
        compose.onNodeWithContentDescription("Ouvrir le menu").performClick()
        compose.onNodeWithText("Gestion des charges").performClick()
        compose.onNodeWithText("Gestion des charges").assertIsDisplayed()
        compose.onNodeWithText("Bientôt ici").assertIsDisplayed()
        // ← depuis un écran ouvert de l'accueil : retour à l'accueil (A7).
        compose.onNodeWithContentDescription("Retour").performClick()
        compose.onNodeWithContentDescription("Ouvrir le menu").assertIsDisplayed()
    }

    @Test
    fun lesOngletsEtLeScanOuvrentLeurEcran() {
        compose.setContent { FinBudTheme { CoquilleFinBud() } }
        compose.onNodeWithText("Stats").performClick()
        compose.onNodeWithText("Statistiques").assertIsDisplayed()
        compose.onNodeWithText("Scan").performClick()
        compose.onNodeWithText("Scanner un ticket").assertIsDisplayed()
        compose.onNodeWithContentDescription("Retour").performClick()
        compose.onNodeWithText("Statistiques").assertIsDisplayed()
    }
}

/** Toute l'application bascule en anglais quand le téléphone (ou le choix 6.13) est en anglais (A47). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [SDK_CAPTURES], qualifiers = QUALIFICATIFS_ANGLAIS)
class CoquilleAnglaisTest {
    @get:Rule val compose = createComposeRule()

    @Test fun menu() =
        compose.capturerEcran(
            "coquille-menu-en",
            avant = { onNodeWithContentDescription("Open menu").performClick() },
        ) {
            CoquilleFinBud()
        }

    @Test fun ecranVide() =
        compose.capturerEcran("coquille-ecran-vide-en") {
            CoquilleFinBud(pileDeDepart = PileNavigation.depart().ouvrir(Destination.PORTEFEUILLES))
        }
}
