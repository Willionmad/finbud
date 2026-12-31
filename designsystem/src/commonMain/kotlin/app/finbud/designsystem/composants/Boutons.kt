package app.finbud.designsystem.composants

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.finbud.designsystem.jetons.TaillesFinBud
import app.finbud.designsystem.ressources.Res
import app.finbud.designsystem.ressources.badge_non_lues
import app.finbud.designsystem.theme.FinBud
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Opacité d'un élément désactivé (V2_03 §4.4). */
const val OPACITE_DESACTIVE = 0.45f

/** Les 3 sortes de boutons pleins (V2_03 §8 ; boutons en pilule, §4.4). */
enum class SorteBouton {
    /** Action principale : aplat de la marque. */
    PRINCIPAL,

    /** Action secondaire : carte bordée. */
    SECONDAIRE,

    /** Suppression, quitter le foyer : aplat d'erreur, jamais le vert de marque (A37). */
    DESTRUCTIF,
}

/** Bouton en pilule, hauteur 54 dp, sur toute la largeur. */
@Composable
fun BoutonFinBud(
    texte: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sorte: SorteBouton = SorteBouton.PRINCIPAL,
    actif: Boolean = true,
    icone: ImageVector? = null,
) {
    val c = FinBud.couleurs
    val (fond, encre) =
        when (sorte) {
            SorteBouton.PRINCIPAL -> c.marque to c.surMarque
            SorteBouton.SECONDAIRE -> c.surface to c.texte
            SorteBouton.DESTRUCTIF -> c.erreur to c.erreurFond
        }
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TaillesFinBud.boutonPrincipal)
                .alpha(if (actif) 1f else OPACITE_DESACTIVE)
                .clip(CircleShape)
                .background(fond)
                .then(
                    if (sorte ==
                        SorteBouton.SECONDAIRE
                    ) {
                        Modifier.border(BorderStroke(1.dp, c.bordure), CircleShape)
                    } else {
                        Modifier
                    },
                ).clickable(enabled = actif, role = Role.Button, onClick = onClick)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icone != null) IconeFinBud(icone, null, encre)
        Text(texte, style = FinBud.typo.bouton, color = encre, textAlign = TextAlign.Center)
    }
}

/** Lien d'action (« Tout voir », « Supprimer cette charge ») : souligné, cible de 48 dp. */
@Composable
fun BoutonTexte(
    texte: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    destructif: Boolean = false,
) {
    val c = FinBud.couleurs
    Box(
        modifier =
            modifier
                .defaultMinSize(minWidth = TaillesFinBud.cibleTactile, minHeight = TaillesFinBud.cibleTactile)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            texte,
            style = FinBud.typo.corpsFort,
            color = if (destructif) c.erreur else c.marque,
            textDecoration = TextDecoration.Underline,
        )
    }
}

/**
 * Bouton rond de 48 dp (menu, cloche, œil, retour) : une icône seule, donc une [description] obligatoire
 * pour TalkBack. [badge] : nombre d'éléments en attente (cloche), affiché en cuivré et lu avec la description.
 */
@Composable
fun BoutonRond(
    icone: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: Int = 0,
) {
    val c = FinBud.couleurs
    val nonLues = if (badge > 0) pluralStringResource(Res.plurals.badge_non_lues, badge, badge) else null
    Box(modifier = modifier.size(TaillesFinBud.boutonRond)) {
        Box(
            modifier =
                Modifier
                    .size(TaillesFinBud.boutonRond)
                    .clip(CircleShape)
                    .background(c.surface)
                    .border(BorderStroke(1.dp, c.bordure), CircleShape)
                    .clickable(role = Role.Button, onClick = onClick)
                    .semantics { contentDescription = listOfNotNull(description, nonLues).joinToString(", ") },
            contentAlignment = Alignment.Center,
        ) { IconeFinBud(icone, null, c.texte) }
        if (badge > 0) PastilleBadge(badge, Modifier.align(Alignment.TopEnd).offset(x = 3.dp, y = (-3).dp))
    }
}

/**
 * Pastille cuivrée du nombre en attente (« ce qui attend une action », V2_03 §3).
 * Toujours un chiffre, jamais la couleur seule.
 */
@Composable
fun PastilleBadge(
    nombre: Int,
    modifier: Modifier = Modifier,
) {
    val c = FinBud.couleurs
    Box(
        modifier =
            modifier
                .sizeIn(minWidth = 18.dp, minHeight = 18.dp)
                .clip(CircleShape)
                .background(c.fond)
                .padding(1.5.dp)
                .clip(CircleShape)
                .background(c.scan)
                .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (nombre >
                MAX_BADGE
            ) {
                "$MAX_BADGE+"
            } else {
                nombre.toString()
            },
            style = FinBud.typo.etiquette,
            color = c.surScan,
        )
    }
}

private const val MAX_BADGE = 99
