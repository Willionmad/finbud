package app.finbud.designsystem.composants

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.finbud.designsystem.jetons.RayonsFinBud
import app.finbud.designsystem.jetons.TaillesFinBud
import app.finbud.designsystem.ressources.Res
import app.finbud.designsystem.ressources.pave_effacer
import app.finbud.designsystem.theme.FinBud
import org.jetbrains.compose.resources.stringResource

/**
 * Pavé numérique (V2_03 §8) : saisie d'un montant ([avecVirgule]) ou du code FinBud (sans virgule, écrans 6.3 et
 * 6.3b). Touches de 54 dp de haut ; la dernière efface le dernier chiffre.
 *
 * Code FinBud : [onEmpreinte] place une touche d'empreinte en bas à gauche (maquette L1), décrite par
 * [descriptionEmpreinte] pour TalkBack ; [actif] = faux grise et bloque tout le pavé (attente après trop d'essais).
 */
@Composable
fun PaveNumerique(
    onChiffre: (Int) -> Unit,
    onEffacer: () -> Unit,
    modifier: Modifier = Modifier,
    avecVirgule: Boolean = false,
    onVirgule: () -> Unit = {},
    onEmpreinte: (() -> Unit)? = null,
    descriptionEmpreinte: String = "",
    actif: Boolean = true,
) {
    val rangees = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9))
    val effacer = stringResource(Res.string.pave_effacer)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rangees.forEach { rangee ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rangee.forEach { chiffre -> Touche(chiffre.toString(), null, actif) { onChiffre(chiffre) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
                avecVirgule -> Touche(",", null, actif, onClick = onVirgule)
                onEmpreinte != null -> Touche(null, descriptionEmpreinte, actif, IconesFinBud.empreinte, onEmpreinte)
                else -> Box(Modifier.weight(1f))
            }
            Touche("0", null, actif) { onChiffre(0) }
            Touche(null, effacer, actif, onClick = onEffacer)
        }
    }
}

@Composable
private fun RowScope.Touche(
    texte: String?,
    description: String?,
    actif: Boolean,
    icone: ImageVector = IconesFinBud.effacer,
    onClick: () -> Unit,
) {
    val c = FinBud.couleurs
    val forme = RoundedCornerShape(RayonsFinBud.touche)
    Box(
        modifier =
            Modifier
                .weight(1f)
                .heightIn(min = TaillesFinBud.touche)
                .alpha(if (actif) 1f else OPACITE_DESACTIVE)
                .clip(forme)
                .background(c.surface)
                .border(BorderStroke(1.dp, c.bordure), forme)
                .clickable(enabled = actif, role = Role.Button, onClick = onClick)
                .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (texte != null) {
            Text(texte, style = FinBud.typo.touche, color = c.texte)
        } else {
            IconeFinBud(icone, null, c.texte)
        }
    }
}
