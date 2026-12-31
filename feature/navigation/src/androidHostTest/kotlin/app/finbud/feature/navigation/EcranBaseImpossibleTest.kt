package app.finbud.feature.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.finbud.core.model.ProblemeBase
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
import kotlin.test.assertEquals

/** Écran « données impossibles à ouvrir » (étape 3, lot 4). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [SDK_CAPTURES], qualifiers = QUALIFICATIFS_CAPTURES)
class EcranBaseImpossibleTest {
    @get:Rule val compose = createComposeRule()

    @Test fun cleIllisible() =
        compose.capturerEcran("base-impossible-cle") { EcranBaseImpossible(ProblemeBase.CLE_ILLISIBLE, {}) }

    @Test fun ouverture() = compose.capturerEcran("base-ouverture") { EcranOuverture() }

    @Test
    fun chaqueProblemeASonExplicationEtReessayerRappelle() {
        var essais = 0
        compose.setContent {
            FinBudTheme { EcranBaseImpossible(ProblemeBase.CLE_ILLISIBLE, onReessayer = { essais++ }) }
        }
        compose.onNodeWithText("Vos données ne peuvent pas être ouvertes").assertIsDisplayed()
        compose.onNodeWithText("Réessayer").performClick()
        assertEquals(1, essais)
        assertEquals(
            ProblemeBase.entries.size,
            ProblemeBase.entries
                .map { explication(it) }
                .toSet()
                .size,
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [SDK_CAPTURES], qualifiers = QUALIFICATIFS_ANGLAIS)
class EcranBaseImpossibleAnglaisTest {
    @get:Rule val compose = createComposeRule()

    @Test fun miseANiveauImpossible() =
        compose.capturerEcran("base-impossible-mise-a-niveau-en") {
            EcranBaseImpossible(ProblemeBase.MISE_A_NIVEAU_IMPOSSIBLE, {})
        }
}
