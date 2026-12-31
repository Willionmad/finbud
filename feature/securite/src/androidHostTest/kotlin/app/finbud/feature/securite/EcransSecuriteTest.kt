package app.finbud.feature.securite

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.finbud.core.model.DelaiVerrouillage
import app.finbud.core.model.EtatBase
import app.finbud.core.model.ReglagesSecurite
import app.finbud.designsystem.QUALIFICATIFS_ANGLAIS
import app.finbud.designsystem.QUALIFICATIFS_CAPTURES
import app.finbud.designsystem.SDK_CAPTURES
import app.finbud.designsystem.capturerEcran
import app.finbud.designsystem.theme.FinBudTheme
import kotlinx.coroutines.awaitCancellation
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

/** Un code avec 5 essais faux et 27 s d'attente restantes. */
private fun enAttente() =
    FauxCode("123456").apply {
        echecs = 5
        attente = 27.seconds
    }

@Composable
private fun Deverrouillage(service: FauxServiceBase) {
    val portee = rememberCoroutineScope()
    val modele = remember { ModeleDeverrouillage(service, portee, empreinte = true) }
    // Temps simulé : le compte à rebours reste figé pour les captures.
    EcranDeverrouillage(modele, demanderEmpreinteAuDebut = false, uneSeconde = { awaitCancellation() })
}

@Composable
private fun Securite(
    service: FauxServiceSecurite,
    reglages: ReglagesSecurite = ReglagesSecurite(),
) {
    val portee = rememberCoroutineScope()
    val modele = remember { ModeleSecurite(service, portee) }
    EcranSecurite(modele, reglages, {}, {}, {}, {})
}

/** Sécurité (6.3) et déverrouillage (6.3b) en images et au doigt (simulé). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [SDK_CAPTURES], qualifiers = QUALIFICATIFS_CAPTURES)
class EcransSecuriteTest {
    @get:Rule val compose = createComposeRule()

    @Test fun securiteSansCode() = compose.capturerEcran("securite") { Securite(FauxServiceSecurite()) }

    @Test fun securiteAvecCode() =
        compose.capturerEcran("securite-code") {
            Securite(
                FauxServiceSecurite(FauxCode("123456"), empreinte = true),
                ReglagesSecurite(DelaiVerrouillage.CINQ_MINUTES, masquerMontants = true),
            )
        }

    @Test fun deverrouillage() =
        compose.capturerEcran("deverrouillage") {
            Deverrouillage(FauxServiceBase())
        }

    @Test fun deverrouillageEnAttente() =
        compose.capturerEcran("deverrouillage-attente") { Deverrouillage(FauxServiceBase(enAttente())) }

    @Test
    fun leBonCodeDeverrouille() {
        val service = FauxServiceBase()
        compose.setContent { FinBudTheme { Deverrouillage(service) } }
        "123456".forEach { compose.onNodeWithText(it.toString()).performClick() }
        compose.waitForIdle()
        assertEquals(EtatBase.Prete, service.etat.value)
    }

    @Test
    fun pendantLAttenteLePaveEstBloque() {
        val service = FauxServiceBase(enAttente())
        compose.setContent { FinBudTheme { Deverrouillage(service) } }
        compose.onNodeWithText("Trop d’essais. Réessayez dans :").assertExists()
        compose.onNodeWithText("Rien n’est effacé.").assertExists()
        compose.onNodeWithText("5").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Déverrouiller avec l’empreinte").assertIsNotEnabled()
    }

    @Test
    fun activerLeCodePasseParLAvertissement() {
        val service = FauxServiceSecurite()
        compose.setContent { FinBudTheme { Securite(service) } }
        compose.onNodeWithText("Biométrie").assertIsNotEnabled()
        compose.onNodeWithText("Code de sécurité").performClick()
        compose.onNodeWithText("Avant de choisir votre code").assertExists()
        compose.onNodeWithText("J’ai compris, choisir mon code").performClick()
        compose.onNodeWithText("Choisissez votre code").assertExists()
        repeat(2) { "135791".forEach { compose.onNodeWithText(it.toString()).performClick() } }
        compose.waitForIdle()
        assertEquals("135791", service.faux.code)
        compose.onNodeWithText("Activé · 6 chiffres").assertExists()
        compose.onNodeWithText("Verrouiller après").assertExists()
    }

    @Test
    fun ecranQuitteFeuilleOuverteLesCodesSontEffaces() {
        // Revue de sécurité S8 : « Modifier mon code », code actuel déjà vérifié, puis l'écran disparaît
        // (verrouillage).
        val service = FauxServiceSecurite(FauxCode("123456"))
        var modele: ModeleSecurite? = null
        var affiche by mutableStateOf(true)
        compose.setContent {
            FinBudTheme {
                if (affiche) {
                    val portee = rememberCoroutineScope()
                    val m = remember { ModeleSecurite(service, portee).also { modele = it } }
                    EcranSecurite(m, ReglagesSecurite(), {}, {}, {}, {})
                }
            }
        }
        compose.onNodeWithText("Modifier mon code").performClick()
        "123456".forEach { compose.onNodeWithText(it.toString()).performClick() }
        compose.onNodeWithText("2").performClick()
        compose.waitForIdle()
        val m = checkNotNull(modele)
        assertEquals(1, m.saisie.nombre, "nouveau code en cours de saisie")
        affiche = false
        compose.waitForIdle()
        assertNull(m.feuille)
        assertEquals(0, m.saisie.nombre)
    }

    @Test
    fun leWidgetArriveBientot() {
        compose.setContent { FinBudTheme { Securite(FauxServiceSecurite()) } }
        compose.onNodeWithText("Afficher mon solde en widget").assertIsOff().assertIsNotEnabled()
    }
}

/** Les mêmes écrans, téléphone en anglais (A47). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [SDK_CAPTURES], qualifiers = QUALIFICATIFS_ANGLAIS)
class EcransSecuriteAnglaisTest {
    @get:Rule val compose = createComposeRule()

    @Test fun securite() =
        compose.capturerEcran("securite-code-en") {
            Securite(FauxServiceSecurite(FauxCode("1234"), empreinte = false, capteur = false))
        }

    @Test fun deverrouillageEnAttente() =
        compose.capturerEcran("deverrouillage-attente-en") { Deverrouillage(FauxServiceBase(enAttente())) }
}
