package app.finbud.feature.profil

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.finbud.designsystem.composants.EnTete
import app.finbud.designsystem.jetons.RayonsFinBud
import app.finbud.designsystem.theme.FinBud
import app.finbud.feature.profil.ressources.Res
import app.finbud.feature.profil.ressources.retour
import org.jetbrains.compose.resources.stringResource

/** Cadre d'un écran du Profil : en-tête avec flèche retour, puis contenu qui défile (marges de la maquette). */
@Composable
internal fun PageProfil(
    titre: String,
    onRetour: () -> Unit,
    modifier: Modifier = Modifier,
    contenu: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
    ) {
        EnTete(
            titre = titre,
            modifier = Modifier.padding(top = 12.dp),
            onRetour = onRetour,
            descriptionRetour = stringResource(Res.string.retour),
        )
        contenu()
    }
}

/** Titre de section en petites capitales (« PRÉFÉRENCES »), annoncé comme titre par TalkBack. */
@Composable
internal fun TitreSection(texte: String) {
    Text(
        texte,
        style = FinBud.typo.titreSection,
        color = FinBud.couleurs.texte2,
        modifier = Modifier.padding(top = 16.dp, bottom = 6.dp).semantics { heading() },
    )
}

/** Carte blanche bordée qui regroupe des lignes (maquette : rayon 16, bordure fine). */
@Composable
internal fun Carte(
    modifier: Modifier = Modifier,
    contenu: @Composable ColumnScope.() -> Unit,
) {
    val c = FinBud.couleurs
    val forme = RoundedCornerShape(RayonsFinBud.carte)
    Column(
        modifier
            .fillMaxWidth()
            .background(c.surface, forme)
            .border(1.dp, c.bordure, forme)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        content = contenu,
    )
}
