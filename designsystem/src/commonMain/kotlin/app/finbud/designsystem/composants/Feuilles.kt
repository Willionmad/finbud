package app.finbud.designsystem.composants

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.finbud.designsystem.jetons.RayonsFinBud
import app.finbud.designsystem.theme.FinBud

/** Poignée en haut d'une feuille (décor : la feuille se ferme aussi par le bouton retour d'Android). */
@Composable
private fun Poignee() {
    Box(
        Modifier
            .padding(top = 10.dp, bottom = 6.dp)
            .size(width = 36.dp, height = 4.dp)
            .clip(CircleShape)
            .background(FinBud.couleurs.contour),
    )
}

/** Intérieur d'une feuille modale : poignée, titre (annoncé comme titre), contenu. */
@Composable
fun ContenuFeuille(
    titre: String,
    modifier: Modifier = Modifier,
    contenu: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = RayonsFinBud.bandeau, topEnd = RayonsFinBud.bandeau))
            .background(FinBud.couleurs.surface)
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Poignee()
        Text(
            titre,
            style = FinBud.typo.titreSection,
            color = FinBud.couleurs.texte,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().semantics { heading() },
        )
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp), content = contenu)
    }
}

/** Feuille modale du bas de l'écran (V2_03 §8), voile derrière ; [onFermer] au glissé ou au retour. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeuilleModale(
    titre: String,
    onFermer: () -> Unit,
    contenu: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onFermer,
        containerColor = FinBud.couleurs.surface,
        scrimColor = FinBud.couleurs.voile,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = RayonsFinBud.bandeau, topEnd = RayonsFinBud.bandeau),
    ) { ContenuFeuille(titre, contenu = contenu) }
}

/**
 * État vide avec la Mascotte (V2_03 §8) : cadre de taille M, titre, explication et, au besoin, une action.
 */
@Composable
fun EtatVide(
    titre: String,
    explication: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val c = FinBud.couleurs
    Column(
        modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CadreMascotte(TailleMascotte.M)
        Text(titre, style = FinBud.typo.titreSection, color = c.texte, textAlign = TextAlign.Center)
        Text(explication, style = FinBud.typo.corps, color = c.texte2, textAlign = TextAlign.Center)
        if (action != null) BoutonFinBud(action, onAction, Modifier.padding(top = 6.dp))
    }
}
