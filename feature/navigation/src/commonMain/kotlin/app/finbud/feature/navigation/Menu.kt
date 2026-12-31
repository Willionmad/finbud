package app.finbud.feature.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import app.finbud.designsystem.composants.BoutonRond
import app.finbud.designsystem.composants.IconesFinBud
import app.finbud.designsystem.composants.LigneNavigation
import app.finbud.designsystem.theme.FinBud
import app.finbud.feature.navigation.ressources.Res
import app.finbud.feature.navigation.ressources.fermer_menu
import app.finbud.feature.navigation.ressources.menu_depenses_communes
import app.finbud.feature.navigation.ressources.menu_section_budget
import app.finbud.feature.navigation.ressources.menu_section_coach
import app.finbud.feature.navigation.ressources.menu_section_donnees
import app.finbud.feature.navigation.ressources.menu_section_projets
import app.finbud.feature.navigation.ressources.menu_titre
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Largeur du menu : 85 % de l'écran, au plus 320 dp. */
private const val PART_MENU = 0.85f
private val LARGEUR_MAX_MENU = 320.dp

/** Une section du menu ☰ (maquette D1) et ses entrées. */
private data class SectionMenu(
    val titre: StringResource,
    val entrees: List<Destination>,
)

private val SECTIONS =
    listOf(
        SectionMenu(Res.string.menu_section_coach, listOf(Destination.COACH)),
        SectionMenu(Res.string.menu_section_budget, listOf(Destination.CHARGES, Destination.REVENUS)),
        SectionMenu(Res.string.menu_section_projets, listOf(Destination.PROJETS, Destination.FOYERS)),
        SectionMenu(
            Res.string.menu_section_donnees,
            listOf(Destination.BILAN, Destination.PORTEFEUILLES, Destination.SAUVEGARDE),
        ),
    )

/**
 * Menu ☰ de l'accueil : un panneau qui glisse depuis la gauche, sur un voile. Le bouton retour d'Android,
 * la croix ou un appui sur le voile le ferment.
 */
@Composable
internal fun MenuPrincipal(
    ouvert: Boolean,
    onFermer: () -> Unit,
    onChoix: (Destination) -> Unit,
) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = ouvert,
        onBackCompleted = onFermer,
    )
    val c = FinBud.couleurs
    AnimatedVisibility(ouvert, enter = fadeIn(), exit = fadeOut()) {
        // Le voile n'est pas annoncé par TalkBack : la croix « Fermer le menu » suffit.
        Box(Modifier.fillMaxSize().background(c.voile).pointerInput(Unit) { detectTapGestures { onFermer() } })
    }
    AnimatedVisibility(ouvert, enter = slideInHorizontally { -it }, exit = slideOutHorizontally { -it }) {
        Column(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(PART_MENU)
                .widthIn(max = LARGEUR_MAX_MENU)
                .background(c.surface)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.menu_titre),
                    style = FinBud.typo.titreEcran,
                    color = c.texte,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                BoutonRond(IconesFinBud.fermer, stringResource(Res.string.fermer_menu), onFermer)
            }
            SECTIONS.forEach { section ->
                Spacer(Modifier.padding(top = 8.dp))
                Text(
                    stringResource(section.titre),
                    style = FinBud.typo.titreSection,
                    color = c.texte2,
                    modifier = Modifier.semantics { heading() },
                )
                section.entrees.forEach { destination ->
                    LigneNavigation(libelleMenu(destination), onClick = { onChoix(destination) })
                }
            }
        }
    }
}

/** Libellé d'une entrée du menu : le titre de l'écran, sauf « Dépenses communes » qui ouvre les foyers (6.2). */
@Composable
private fun libelleMenu(destination: Destination): String =
    if (destination == Destination.FOYERS) stringResource(Res.string.menu_depenses_communes) else destination.titre()
