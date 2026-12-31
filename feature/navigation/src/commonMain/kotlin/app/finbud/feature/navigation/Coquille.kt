package app.finbud.feature.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import app.finbud.designsystem.composants.BarreOnglets
import app.finbud.designsystem.composants.IconesFinBud
import app.finbud.designsystem.composants.Onglet
import app.finbud.designsystem.theme.FinBud
import app.finbud.feature.navigation.ressources.Res
import app.finbud.feature.navigation.ressources.onglet_accueil
import app.finbud.feature.navigation.ressources.onglet_profil
import app.finbud.feature.navigation.ressources.onglet_projets
import app.finbud.feature.navigation.ressources.onglet_scan
import app.finbud.feature.navigation.ressources.onglet_stats
import org.jetbrains.compose.resources.stringResource

/** Ce qu'un écran peut demander à la navigation. */
interface Navigateur {
    /** Ouvre un écran par-dessus (un onglet, lui, repart de zéro). */
    fun ouvrir(destination: Destination)

    /** Comme le bouton retour d'Android (sans effet à la racine de l'accueil). */
    fun retour()
}

private val SAUVEGARDE_PILE: Saver<MutableState<PileNavigation>, String> =
    Saver(save = { it.value.enTexte() }, restore = { mutableStateOf(PileNavigation.depuisTexte(it)) })

/**
 * La coque de FinBud : les écrans (avec le geste retour prédictif d'Android), la barre d'onglets avec le Scan
 * au centre, et le menu ☰ de l'accueil.
 *
 * [contenu] dessine un écran ; pour un écran qu'il ne connaît pas, il appelle [EcranParDefaut].
 * La pile est gardée quand Android recrée l'écran (rotation, changement de langue).
 */
@Composable
fun CoquilleFinBud(
    modifier: Modifier = Modifier,
    pileDeDepart: PileNavigation = PileNavigation.depart(),
    contenu: @Composable (Destination, Navigateur) -> Unit = { d, n -> EcranParDefaut(d, n) },
) {
    var pile by rememberSaveable(saver = SAUVEGARDE_PILE) { mutableStateOf(pileDeDepart) }
    var menuOuvert by rememberSaveable { mutableStateOf(false) }
    val navigateur =
        remember {
            object : Navigateur {
                override fun ouvrir(destination: Destination) {
                    menuOuvert = false
                    pile = pile.ouvrir(destination)
                }

                override fun retour() {
                    pile.retour()?.let { pile = it }
                }
            }
        }
    val c = FinBud.couleurs
    Box(modifier.fillMaxSize().background(c.fond)) {
        Column(Modifier.fillMaxSize()) {
            NavDisplay(
                backStack = pile.pourAffichage(),
                onBack = navigateur::retour,
                modifier =
                    Modifier
                        .weight(1f)
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                        ),
                entryProvider = { entree: Entree ->
                    NavEntry(entree) {
                        if (entree.destination == Destination.ACCUEIL) {
                            EcranAccueil(navigateur, onMenu = { menuOuvert = true })
                        } else {
                            contenu(entree.destination, navigateur)
                        }
                    }
                },
            )
            // Le viseur du Scan occupe tout l'écran ; ailleurs, la barre reste visible (maquette F12).
            if (pile.courante.destination != Destination.VISEUR) {
                BarreDuBas(pile.onglet, navigateur)
            }
        }
        MenuPrincipal(ouvert = menuOuvert, onFermer = { menuOuvert = false }, onChoix = navigateur::ouvrir)
    }
}

/** Les écrans sans contenu propre au lot 3 : titre et « Bientôt ici ». */
@Composable
fun EcranParDefaut(
    destination: Destination,
    navigateur: Navigateur,
) {
    EcranVide(destination, navigateur)
}

@Composable
private fun BarreDuBas(
    onglet: Destination,
    navigateur: Navigateur,
) {
    val onglets =
        listOf(
            Onglet(stringResource(Res.string.onglet_accueil), IconesFinBud.accueil),
            Onglet(stringResource(Res.string.onglet_projets), IconesFinBud.projets),
            Onglet(stringResource(Res.string.onglet_stats), IconesFinBud.stats),
            Onglet(stringResource(Res.string.onglet_profil), IconesFinBud.profil),
        )
    Column(Modifier.fillMaxWidth().background(FinBud.couleurs.fondOnglets)) {
        BarreOnglets(
            onglets = onglets,
            selection = Destination.ONGLETS.indexOf(onglet),
            onSelection = { navigateur.ouvrir(Destination.ONGLETS[it]) },
            libelleScan = stringResource(Res.string.onglet_scan),
            onScan = { navigateur.ouvrir(Destination.VISEUR) },
        )
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}
