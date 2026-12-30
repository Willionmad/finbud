package app.finbud.designsystem.composants

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.finbud.designsystem.jetons.TaillesFinBud
import app.finbud.designsystem.theme.FinBud

/**
 * Barre du haut d'un écran : bouton retour rond de 48 dp (si [onRetour]), titre de 19 (A39), actions à droite.
 * Le titre est annoncé comme titre par TalkBack.
 */
@Composable
fun EnTete(
    titre: String,
    modifier: Modifier = Modifier,
    onRetour: (() -> Unit)? = null,
    descriptionRetour: String = "",
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = TaillesFinBud.boutonRond).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onRetour != null) {
            require(descriptionRetour.isNotBlank()) { "Le bouton retour doit avoir une description (TalkBack)." }
            BoutonRond(IconesFinBud.retour, descriptionRetour, onRetour)
        }
        Text(
            titre,
            style = FinBud.typo.titreEcran,
            color = FinBud.couleurs.texte,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), content = actions)
    }
}
