package app.finbud.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.finbud.core.money.Montant
import app.finbud.designsystem.composants.BandeauResteAVivre
import app.finbud.designsystem.composants.BarreOnglets
import app.finbud.designsystem.composants.BoutonFinBud
import app.finbud.designsystem.composants.BoutonRond
import app.finbud.designsystem.composants.BoutonTexte
import app.finbud.designsystem.composants.ChampTexte
import app.finbud.designsystem.composants.EnTete
import app.finbud.designsystem.composants.EtiquettePartage
import app.finbud.designsystem.composants.IconesFinBud
import app.finbud.designsystem.composants.LigneInterrupteur
import app.finbud.designsystem.composants.LigneNavigation
import app.finbud.designsystem.composants.LigneOperation
import app.finbud.designsystem.composants.NatureOperation
import app.finbud.designsystem.composants.Onglet
import app.finbud.designsystem.composants.PaveNumerique
import app.finbud.designsystem.composants.SelecteurChamp
import app.finbud.designsystem.composants.SelecteurSegmente
import app.finbud.designsystem.composants.ZoneSante
import app.finbud.designsystem.jetons.TaillesFinBud
import app.finbud.designsystem.theme.FinBudTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Accessibilité (US-TRV-04, US-ACC-27, V2_03 §2 et §6) : cibles tactiles de 48 dp minimum,
 * sens jamais porté par la couleur seule, montants masqués mais zone de santé lisible.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [SDK_CAPTURES], qualifiers = QUALIFICATIFS_CAPTURES)
class AccessibiliteTest {
    @get:Rule val compose = createComposeRule()

    /** Tous les composants touchables, à 360 dp et texte ×1 (le cas le plus serré pour la hauteur). */
    @Composable
    private fun TousLesComposants() {
        Column(Modifier.width(360.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            EnTete("Titre", onRetour = {}, descriptionRetour = "Retour") {
                BoutonRond(IconesFinBud.cloche, "Notifications", {}, badge = 2)
            }
            BoutonFinBud("Valider", {})
            Row { BoutonTexte("Tout voir", {}) }
            ChampTexte(rememberTextFieldState(), "Nom")
            SelecteurChamp("Choisir un type", {})
            SelecteurSegmente(listOf("Clair", "Sombre", "Automatique"), 0, {})
            LigneInterrupteur("Mode daltonien", active = true, onChange = {})
            LigneOperation(NatureOperation.DEPENSE, "Café", "Aujourd’hui", Montant(320), {}, partage = false)
            LigneNavigation("Mes revenus", {})
            PaveNumerique({}, {}, avecVirgule = true)
            BarreOnglets(
                listOf(
                    Onglet("Accueil", IconesFinBud.accueil),
                    Onglet("Projets", IconesFinBud.projets),
                    Onglet("Stats", IconesFinBud.stats),
                    Onglet("Profil", IconesFinBud.profil),
                ),
                selection = 1,
                onSelection = {},
                libelleScan = "Scan",
                onScan = {},
            )
        }
    }

    /**
     * Mesure la taille DESSINÉE (boundsInRoot), pas la zone de toucher (touchBoundsInRoot) : Compose agrandit
     * d'office cette dernière à 48 dp, ce qui rendrait le test incapable d'échouer (vu avec un bouton de 47 dp).
     */
    @Test fun ciblesTactilesDe48dpMinimum() {
        var densite = 1f
        compose.setContent {
            densite = LocalDensity.current.density
            FinBudTheme { TousLesComposants() }
        }
        val minimum = TaillesFinBud.cibleTactile.value * densite
        val touchables =
            compose
                .onRoot()
                .fetchSemanticsNode()
                .let { racine ->
                    toutLeSousArbre(racine)
                }.filter { hasClickAction().matches(it) }
        assertTrue(touchables.size >= 25, "trop peu d'éléments touchables trouvés : ${touchables.size}")
        val tropPetits =
            touchables
                .filter {
                    it.boundsInRoot.width < minimum - 0.5f ||
                        it.boundsInRoot.height < minimum - 0.5f
                }.map {
                    val nom =
                        it.config.getOrNull(SemanticsProperties.ContentDescription)
                            ?: it.config.getOrNull(SemanticsProperties.Text)
                    "$nom : ${it.boundsInRoot.width / densite} × ${it.boundsInRoot.height / densite} dp"
                }
        assertEquals(emptyList(), tropPetits, "cibles de moins de 48 dp")
    }

    private fun toutLeSousArbre(n: SemanticsNode): List<SemanticsNode> =
        listOf(n) + n.children.flatMap { toutLeSousArbre(it) }

    @Test fun santeLisibleSansCouleur() {
        compose.setContent {
            FinBudTheme {
                BandeauResteAVivre(
                    Montant(154_486),
                    ZoneSante.SEREINE,
                    45,
                    masque = false,
                )
            }
        }
        compose.onNodeWithText("Santé : Sereine", substring = true).assertExists()
        compose.onNodeWithContentDescription("Santé du budget : Sereine, 45\u202F% du budget restant").assertExists()
        compose.onNodeWithText("1\u202F544,86\u00A0€").assertExists()
    }

    @Test fun montantMasqueMaisZoneVisible() {
        compose.setContent { FinBudTheme { BandeauResteAVivre(Montant(154_486), ZoneSante.ALERTE, 8, masque = true) } }
        compose.onAllNodesWithText("1\u202F544,86\u00A0€").assertCountEquals(0)
        compose.onNodeWithContentDescription("Montant masqué").assertExists()
        compose.onNodeWithText("Santé : Alerte", substring = true).assertExists()
    }

    @Test fun etatsDitsAvecDesMotsEtDesFormes() {
        compose.setContent {
            FinBudTheme {
                Column {
                    SelecteurSegmente(listOf("Clair", "Sombre", "Automatique"), 1, {})
                    LigneInterrupteur("Mode daltonien", active = true, onChange = {})
                    LigneInterrupteur("Masquer les montants", active = false, onChange = {})
                    EtiquettePartage(true, regle = "50/50")
                    LigneOperation(NatureOperation.REVENU, "Salaire", "1er déc.", Montant(260_000), {})
                }
            }
        }
        compose.onNodeWithText("Sombre").assertIsSelected()
        compose.onNodeWithText("Mode daltonien").assertIsOn()
        compose.onNodeWithText("Masquer les montants").assertIsOff()
        compose.onNodeWithText("PARTAGÉ 50/50").assertExists()
        // Un revenu porte le signe « + » et sa nature est dite à TalkBack (en plus du triangle et de la couleur).
        compose.onNodeWithText("+2\u202F600,00\u00A0€").assertExists()
        compose.onNodeWithContentDescription("Revenu").assertExists()
    }

    @Test fun badgeLuAvecLaCloche() {
        compose.setContent { FinBudTheme { BoutonRond(IconesFinBud.cloche, "Notifications", {}, badge = 3) } }
        compose
            .onNode(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ContentDescription,
                    listOf("Notifications, 3 non lues"),
                ),
            ).assertExists()
    }

    /** Pluriel : « 1 non lue » au singulier (lot 3). */
    @Test fun badgeAuSingulier() {
        compose.setContent { FinBudTheme { BoutonRond(IconesFinBud.cloche, "Notifications", {}, badge = 1) } }
        compose
            .onNode(
                SemanticsMatcher.expectValue(
                    SemanticsProperties.ContentDescription,
                    listOf("Notifications, 1 non lue"),
                ),
            ).assertExists()
    }

    /** Le texte agrandi ×2 ne fait pas déborder le montant du bandeau : il rétrécit pour tenir. */
    @Test fun montantTientATexteDouble() {
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                FinBudTheme {
                    Column(
                        Modifier.width(360.dp),
                    ) { BandeauResteAVivre(Montant(8_888_888), ZoneSante.SEREINE, 60, masque = false) }
                }
            }
        }
        compose.onNodeWithText("88\u202F888,88\u00A0€").assertExists()
        val noeud = compose.onNodeWithText("88\u202F888,88\u00A0€").fetchSemanticsNode()
        val racine = compose.onRoot().fetchSemanticsNode()
        assertTrue(noeud.boundsInRoot.right <= racine.boundsInRoot.right, "le montant dépasse du bandeau")
    }
}
