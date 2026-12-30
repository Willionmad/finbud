package app.finbud.designsystem.composants

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import app.finbud.designsystem.ressources.Res
import app.finbud.designsystem.ressources.etiquette_partage
import app.finbud.designsystem.ressources.etiquette_perso
import app.finbud.designsystem.theme.FinBud
import org.jetbrains.compose.resources.stringResource

/**
 * Étiquette d'une dépense (V2_03 §6) : « PARTAGÉ » avec l'icône des personnes (et la règle, ex. « 50/50 »),
 * ou « PERSO » avec un cadenas. Le mot et l'icône portent le sens ; la couleur ne fait que l'accompagner.
 */
@Composable
fun EtiquettePartage(
    partage: Boolean,
    modifier: Modifier = Modifier,
    regle: String? = null,
) {
    val c = FinBud.couleurs
    val fond = if (partage) c.partageFond else c.surface2
    val encre = if (partage) c.partage else c.texte2
    val mot = stringResource(if (partage) Res.string.etiquette_partage else Res.string.etiquette_perso)
    Row(
        modifier = modifier.clip(CircleShape).background(fond).padding(horizontal = 8.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconeFinBud(if (partage) IconesFinBud.personnes else IconesFinBud.cadenas, null, encre, taille = 13.dp)
        Text(listOfNotNull(mot, regle).joinToString(" "), style = FinBud.typo.etiquette, color = encre, maxLines = 1)
    }
}
