package app.finbud.feature.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.finbud.core.model.ProblemeBase
import app.finbud.designsystem.composants.EtatVide
import app.finbud.designsystem.theme.FinBud
import app.finbud.feature.navigation.ressources.Res
import app.finbud.feature.navigation.ressources.base_impossible_cle
import app.finbud.feature.navigation.ressources.base_impossible_inconnu
import app.finbud.feature.navigation.ressources.base_impossible_mise_a_niveau
import app.finbud.feature.navigation.ressources.base_impossible_place
import app.finbud.feature.navigation.ressources.base_impossible_titre
import app.finbud.feature.navigation.ressources.base_impossible_trop_recente
import app.finbud.feature.navigation.ressources.reessayer
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Écran affiché si la base de données ne s'ouvre pas au lancement (étape 3, lot 4). Il explique la cause en mots
 * simples et propose seulement de réessayer : **rien n'est effacé** (l'effacement viendra plus tard, point 72).
 */
@Composable
fun EcranBaseImpossible(
    probleme: ProblemeBase,
    onReessayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxSize()
            .background(FinBud.couleurs.fond)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        EtatVide(
            titre = stringResource(Res.string.base_impossible_titre),
            explication = stringResource(explication(probleme)),
            action = stringResource(Res.string.reessayer),
            onAction = onReessayer,
        )
    }
}

/** Écran de lancement, le temps d'ouvrir la base (quelques dizaines de millisecondes) : le fond seul. */
@Composable
fun EcranOuverture(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(FinBud.couleurs.fond))
}

internal fun explication(probleme: ProblemeBase): StringResource =
    when (probleme) {
        ProblemeBase.CLE_ILLISIBLE -> Res.string.base_impossible_cle
        ProblemeBase.BASE_TROP_RECENTE -> Res.string.base_impossible_trop_recente
        ProblemeBase.PLACE_INSUFFISANTE -> Res.string.base_impossible_place
        ProblemeBase.MISE_A_NIVEAU_IMPOSSIBLE -> Res.string.base_impossible_mise_a_niveau
        ProblemeBase.INCONNU -> Res.string.base_impossible_inconnu
    }
