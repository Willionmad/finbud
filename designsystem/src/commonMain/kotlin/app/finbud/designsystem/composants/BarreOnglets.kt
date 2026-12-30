package app.finbud.designsystem.composants

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.finbud.designsystem.jetons.TaillesFinBud
import app.finbud.designsystem.theme.FinBud

/** Un onglet de la barre du bas : libellé (toujours affiché) et icône. */
data class Onglet(
    val libelle: String,
    val icone: ImageVector,
)

private const val ONGLETS_DE_CHAQUE_COTE = 2

/**
 * Barre d'onglets à bouton Scan central (V2_03 §6 et §8) : 2 onglets, le Scan surélevé, 2 onglets.
 * L'onglet actif a une pastille, un libellé en gras et l'état « sélectionné » pour TalkBack (pas la couleur seule).
 * Le Scan est le seul bouton rond, surélevé et central, avec son libellé.
 */
@Composable
fun BarreOnglets(
    onglets: List<Onglet>,
    selection: Int,
    onSelection: (Int) -> Unit,
    libelleScan: String,
    onScan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    require(onglets.size == 2 * ONGLETS_DE_CHAQUE_COTE) { "La barre compte 4 onglets autour du Scan." }
    val c = FinBud.couleurs
    Column(modifier.fillMaxWidth().background(c.fondOnglets)) {
        HorizontalDivider(thickness = 1.dp, color = c.bordure)
        Row(
            Modifier.fillMaxWidth().heightIn(min = TaillesFinBud.barreOnglets).selectableGroup(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            onglets.take(ONGLETS_DE_CHAQUE_COTE).forEachIndexed {
                i,
                o,
                ->
                ElementOnglet(o, i == selection) { onSelection(i) }
            }
            BoutonScan(libelleScan, onScan)
            onglets.drop(ONGLETS_DE_CHAQUE_COTE).forEachIndexed { j, o ->
                val i = j + ONGLETS_DE_CHAQUE_COTE
                ElementOnglet(o, i == selection) { onSelection(i) }
            }
        }
    }
}

@Composable
private fun RowScope.ElementOnglet(
    onglet: Onglet,
    actif: Boolean,
    onClick: () -> Unit,
) {
    val c = FinBud.couleurs
    Column(
        modifier =
            Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(12.dp))
                .selectable(selected = actif, role = Role.Tab, onClick = onClick)
                .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(width = 52.dp, height = 30.dp)
                .clip(CircleShape)
                .background(if (actif) c.marqueDouce else c.fondOnglets),
            contentAlignment = Alignment.Center,
        ) { IconeFinBud(onglet.icone, null, if (actif) c.actif else c.texteOnglet) }
        LibelleOnglet(
            onglet.libelle,
            (if (actif) FinBud.typo.ongletActif else FinBud.typo.onglet).copy(
                color = if (actif) c.actif else c.texteOnglet,
            ),
            Modifier.padding(top = 3.dp).padding(horizontal = 3.dp),
        )
    }
}

/** Bouton Scan : rond cuivré de 64 dp, surélevé de 30 dp, entouré d'un anneau couleur du fond. */
@Composable
private fun BoutonScan(
    libelle: String,
    onClick: () -> Unit,
) {
    val c = FinBud.couleurs
    Column(
        modifier =
            Modifier
                .width(76.dp)
                .layout { mesurable, contraintes ->
                    // Dépasse au-dessus de la barre sans l'agrandir (comme « margin-top: -30px » de la maquette).
                    val element = mesurable.measure(contraintes)
                    val dessus = SURELEVATION.dp.roundToPx()
                    layout(element.width, element.height - dessus) { element.place(0, -dessus) }
                }.clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            Modifier
                .size(TaillesFinBud.boutonScan + 10.dp)
                .clip(CircleShape)
                .background(c.fond)
                .padding(5.dp)
                .clip(CircleShape)
                .background(c.scan),
            contentAlignment = Alignment.Center,
        ) { IconeFinBud(IconesFinBud.scan, null, c.surScan, taille = 28.dp) }
        LibelleOnglet(libelle, FinBud.typo.ongletActif.copy(color = c.texte))
    }
}

/** Hauteur dont le Scan dépasse au-dessus de la barre (V2_03 §2 : « bouton Scan central surélevé »). */
const val SURELEVATION = 30

/**
 * Libellé d'onglet sur une ligne : avec un très grand texte, il rétrécit pour tenir (jusqu'à 7 sp,
 * soit, à ×2, encore plus grand que le libellé à ×1) dans sa colonne, au lieu d'être coupé
 * ou de pousser les voisins hors de l'écran.
 */
@Composable
private fun LibelleOnglet(
    texte: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    BasicText(
        texte,
        style = style.copy(textAlign = TextAlign.Center),
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = style.fontSize),
        modifier = modifier,
    )
}
