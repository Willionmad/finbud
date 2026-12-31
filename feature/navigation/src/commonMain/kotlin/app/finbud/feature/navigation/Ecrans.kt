package app.finbud.feature.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.finbud.designsystem.composants.BoutonRond
import app.finbud.designsystem.composants.EnTete
import app.finbud.designsystem.composants.EtatVide
import app.finbud.designsystem.composants.IconesFinBud
import app.finbud.feature.navigation.ressources.Res
import app.finbud.feature.navigation.ressources.bientot_explication
import app.finbud.feature.navigation.ressources.bientot_titre
import app.finbud.feature.navigation.ressources.ouvrir_menu
import app.finbud.feature.navigation.ressources.ouvrir_notifications
import app.finbud.feature.navigation.ressources.retour
import org.jetbrains.compose.resources.stringResource

/** Marge des écrans sur les côtés (maquette : 20 dp). */
private val MARGE = 20.dp

/**
 * Écran d'une page dont le contenu arrive dans un lot suivant : son titre, la flèche retour (sauf sur
 * l'accueil) et un message « Bientôt ici ».
 */
@Composable
fun EcranVide(
    destination: Destination,
    navigateur: Navigateur,
    modifier: Modifier = Modifier,
) {
    Page(destination, navigateur, modifier) {
        EtatVide(
            titre = stringResource(Res.string.bientot_titre),
            explication = stringResource(Res.string.bientot_explication),
        )
    }
}

/**
 * Cadre commun d'une page : en-tête (titre, flèche retour sauf sur l'accueil), puis [contenu]
 * qui défile.
 */
@Composable
fun Page(
    destination: Destination,
    navigateur: Navigateur,
    modifier: Modifier = Modifier,
    contenu: @Composable () -> Unit,
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = MARGE)) {
        EnTete(
            titre = destination.titre(),
            modifier = Modifier.padding(top = 12.dp),
            // Racine d'un onglet : la flèche ramène à l'accueil (maquette F1) ; seul l'accueil n'en a pas.
            onRetour = if (destination == Destination.ACCUEIL) null else navigateur::retour,
            descriptionRetour = stringResource(Res.string.retour),
        )
        contenu()
    }
}

/**
 * Accueil (2.1) au lot 3 : sa barre du haut (menu ☰ à gauche, cloche à droite, A25) ; le bandeau et la liste
 * arriveront avec les données.
 */
@Composable
fun EcranAccueil(
    navigateur: Navigateur,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().padding(horizontal = MARGE), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            BoutonRond(IconesFinBud.menu, stringResource(Res.string.ouvrir_menu), onMenu)
            Spacer(Modifier.weight(1f))
            BoutonRond(
                IconesFinBud.cloche,
                stringResource(Res.string.ouvrir_notifications),
                { navigateur.ouvrir(Destination.NOTIFICATIONS) },
            )
        }
        EtatVide(
            titre = stringResource(Res.string.bientot_titre),
            explication = stringResource(Res.string.bientot_explication),
        )
    }
}
