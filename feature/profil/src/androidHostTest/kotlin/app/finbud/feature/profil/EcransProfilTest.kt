package app.finbud.feature.profil

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.finbud.core.model.Langue
import app.finbud.core.model.ReglagesAffichage
import app.finbud.core.model.Theme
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

/** Profil (6.1) et Paramètres (6.13) en images et au doigt (simulé). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [SDK_CAPTURES], qualifiers = QUALIFICATIFS_CAPTURES)
class EcransProfilTest {
    @get:Rule val compose = createComposeRule()

    @Test fun profil() = compose.capturerEcran("profil") { EcranProfil("0.1.0-dev", {}, {}) }

    @Test fun parametres() = compose.capturerEcran("parametres") { Parametres(ReglagesAffichage(), Langue.TELEPHONE) }

    @Test fun parametresChoisis() =
        compose.capturerEcran("parametres-choisis") {
            Parametres(ReglagesAffichage(Theme.SOMBRE, daltonien = true), Langue.ANGLAIS)
        }

    @Test
    fun lesLignesDuProfilOuvrentLeurEcran() {
        val ouvertes = mutableListOf<LigneProfil>()
        compose.setContent { FinBudTheme { EcranProfil("0.1.0", {}, { ouvertes += it }) } }
        listOf("Sécurité", "Mon abonnement", "Paramètres", "Paramètres avancés", "Sauvegarde et restauration", "Aide")
            .forEach { compose.onNodeWithText(it).performClick() }
        assertEquals(LigneProfil.entries.toList(), ouvertes)
        compose.onNodeWithText("Version 0.1.0").assertExists()
    }

    @Test
    fun chaqueChoixSAppliqueToutDeSuite() {
        compose.setContent {
            var reglages by remember { mutableStateOf(ReglagesAffichage()) }
            var langue by remember { mutableStateOf(Langue.TELEPHONE) }
            FinBudTheme {
                EcranParametres(
                    reglages,
                    langue,
                    onTheme = { reglages = reglages.copy(theme = it) },
                    onDaltonien = { reglages = reglages.copy(daltonien = it) },
                    onLangue = { langue = it },
                    onRetour = {},
                )
            }
        }
        compose.onNodeWithText("Sombre").performClick()
        compose.onNodeWithText("Toujours sombre").assertExists()
        compose.onNodeWithText("Mode daltonien").performClick()
        compose.onNodeWithText("Mode daltonien").assertIsOn()
        compose.onNodeWithText("English").performClick()
        compose.onNodeWithText("English").assertIsSelected()
    }

    @androidx.compose.runtime.Composable
    private fun Parametres(
        reglages: ReglagesAffichage,
        langue: Langue,
    ) = EcranParametres(reglages, langue, {}, {}, {}, {})
}

/** Les mêmes écrans, téléphone en anglais (A47). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [SDK_CAPTURES], qualifiers = QUALIFICATIFS_ANGLAIS)
class EcransProfilAnglaisTest {
    @get:Rule val compose = createComposeRule()

    @Test fun profil() = compose.capturerEcran("profil-en") { EcranProfil("0.1.0-dev", {}, {}) }

    @Test fun parametres() =
        compose.capturerEcran("parametres-en") {
            EcranParametres(ReglagesAffichage(), Langue.TELEPHONE, {}, {}, {}, {})
        }
}
