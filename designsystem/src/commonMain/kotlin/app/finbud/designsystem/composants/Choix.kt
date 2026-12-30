package app.finbud.designsystem.composants

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import app.finbud.designsystem.jetons.TaillesFinBud
import app.finbud.designsystem.theme.FinBud

private val LARGEUR_INTERRUPTEUR = 50.dp
private val HAUTEUR_INTERRUPTEUR = 30.dp
private val CURSEUR = 22.dp
private val DEPLACEMENT_CURSEUR = 22.dp

/**
 * Ligne de réglage avec interrupteur (« Mode daltonien », US-PAR-10). Toute la ligne se touche (≥ 48 dp).
 * L'état ne dépend pas de la couleur seule : le curseur change de côté et porte une coche quand c'est activé ;
 * TalkBack annonce « activé / désactivé ».
 */
@Composable
fun LigneInterrupteur(
    libelle: String,
    active: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    actif: Boolean = true,
) {
    val c = FinBud.couleurs
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TaillesFinBud.cibleTactile)
                .toggleable(value = active, enabled = actif, role = Role.Switch, onValueChange = onChange)
                .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                libelle,
                style = FinBud.typo.corpsFort,
                color = c.texte,
                modifier = Modifier.alpha(if (actif) 1f else OPACITE_DESACTIVE),
            )
            // Le texte d'explication reste à pleine opacité, même désactivé (V2_03 §4.4).
            if (detail != null) Text(detail, style = FinBud.typo.meta, color = c.texte2)
        }
        Box(
            Modifier
                .alpha(if (actif) 1f else OPACITE_DESACTIVE)
                .size(LARGEUR_INTERRUPTEUR, HAUTEUR_INTERRUPTEUR)
                .clip(CircleShape)
                .background(if (active) c.marque else c.surface)
                .border(BorderStroke(1.5.dp, if (active) c.marque else c.texte2), CircleShape),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                Modifier
                    .offset(x = if (active) DEPLACEMENT_CURSEUR else 4.dp)
                    .size(CURSEUR)
                    .clip(CircleShape)
                    .background(if (active) c.surMarque else c.texte2),
                contentAlignment = Alignment.Center,
            ) {
                if (active) IconeFinBud(IconesFinBud.coche, null, c.marque, taille = 16.dp)
            }
        }
    }
}

/**
 * Sélecteur segmenté (V2_03 §8) : quelques choix exclusifs côte à côte (ex. « Clair · Sombre · Automatique »).
 * Le choix actif est plein ET porte une coche ET est annoncé « sélectionné » : jamais la couleur seule.
 */
@Composable
fun SelecteurSegmente(
    options: List<String>,
    selection: Int,
    onSelection: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = FinBud.couleurs
    // Côte à côte si chaque choix tient sur une ligne ; sinon (petit écran, grand texte) les uns sous les autres,
    // plutôt que de couper un mot en deux.
    Layout(
        modifier = modifier.fillMaxWidth().selectableGroup(),
        content = {
            options.forEachIndexed { index, option ->
                val choisi = index == selection
                Row(
                    modifier =
                        Modifier
                            .heightIn(min = TaillesFinBud.cibleTactile)
                            .clip(CircleShape)
                            .background(if (choisi) c.marque else c.surface)
                            .border(BorderStroke(1.dp, if (choisi) c.marque else c.contour), CircleShape)
                            .selectable(selected = choisi, role = Role.RadioButton, onClick = { onSelection(index) })
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // La place de la coche est toujours réservée : la mise en page ne change pas avec la sélection.
                    Box(
                        Modifier.size(16.dp),
                    ) { if (choisi) IconeFinBud(IconesFinBud.coche, null, c.surMarque, taille = 16.dp) }
                    Text(
                        option,
                        style = FinBud.typo.corpsFort,
                        color = if (choisi) c.surMarque else c.texte,
                        textAlign = TextAlign.Center,
                    )
                    Box(Modifier.size(width = 4.dp, height = 1.dp))
                }
            }
        },
    ) { elements, contraintes ->
        val ecart = 8.dp.roundToPx()
        val largeur = contraintes.maxWidth
        val case = (largeur - ecart * (elements.size - 1)) / elements.size
        val coteACote = elements.all { it.maxIntrinsicWidth(Constraints.Infinity) <= case }
        if (coteACote) {
            val places = elements.map { it.measure(Constraints(minWidth = case, maxWidth = case)) }
            val hauteur = places.maxOf { it.height }
            layout(largeur, hauteur) {
                places.forEachIndexed { i, p -> p.place(i * (case + ecart), (hauteur - p.height) / 2) }
            }
        } else {
            val places = elements.map { it.measure(Constraints(minWidth = largeur, maxWidth = largeur)) }
            layout(largeur, places.sumOf { it.height } + ecart * (places.size - 1)) {
                var y = 0
                places.forEach {
                    it.place(0, y)
                    y += it.height + ecart
                }
            }
        }
    }
}
