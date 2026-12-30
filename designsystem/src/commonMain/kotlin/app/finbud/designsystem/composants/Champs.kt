package app.finbud.designsystem.composants

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.finbud.designsystem.jetons.TaillesFinBud
import app.finbud.designsystem.theme.FinBud

/** Libellé au-dessus d'un champ (texte secondaire). */
@Composable
private fun LibelleChamp(texte: String) {
    Text(texte, style = FinBud.typo.meta, color = FinBud.couleurs.texte2, modifier = Modifier.padding(bottom = 6.dp))
}

/**
 * Champ de saisie (V2_03 §4.4) : contour `contour` (--off, 3:1 minimum), hauteur minimale de 48 dp.
 * Le [libelle] est toujours visible et lu par TalkBack, même quand le champ est rempli.
 * Le texte vit dans [etat] (`rememberTextFieldState()`), la forme recommandée par Compose.
 */
@Composable
fun ChampTexte(
    etat: TextFieldState,
    libelle: String,
    modifier: Modifier = Modifier,
    indication: String = "",
    clavier: KeyboardOptions = KeyboardOptions.Default,
) {
    val c = FinBud.couleurs
    Column(modifier.fillMaxWidth()) {
        LibelleChamp(libelle)
        BasicTextField(
            state = etat,
            lineLimits = TextFieldLineLimits.SingleLine,
            textStyle = FinBud.typo.corps.copy(color = c.texte),
            cursorBrush = SolidColor(c.marque),
            keyboardOptions = clavier,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = libelle },
            decorator = { champ ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = TaillesFinBud.champ)
                        .clip(FormeChamp)
                        .background(c.surface)
                        .border(BorderStroke(1.dp, c.contour), FormeChamp)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (etat.text.isEmpty() && indication.isNotEmpty()) {
                        Text(indication, style = FinBud.typo.corps, color = c.texte2)
                    }
                    champ()
                }
            },
        )
    }
}

/**
 * Sélecteur en forme de champ (« Choisir un type », « Montant ▾ », date, portefeuille… ; A38, A39) :
 * même contour que les champs, hauteur minimale de 48 dp, chevron ▾ en texte secondaire.
 * Ni segments, ni pastilles, ni boutons.
 */
@Composable
fun SelecteurChamp(
    valeur: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    libelle: String? = null,
) {
    val c = FinBud.couleurs
    Column(modifier.fillMaxWidth()) {
        if (libelle != null) LibelleChamp(libelle)
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = TaillesFinBud.champ)
                    .clip(FormeChamp)
                    .background(c.surface)
                    .border(BorderStroke(1.dp, c.contour), FormeChamp)
                    .clickable(role = Role.DropdownList, onClick = onClick)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(valeur, style = FinBud.typo.corps, color = c.texte, modifier = Modifier.weight(1f))
            IconeFinBud(IconesFinBud.chevronBas, null, c.texte2, taille = 18.dp)
        }
    }
}
