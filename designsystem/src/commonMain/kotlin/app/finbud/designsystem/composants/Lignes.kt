package app.finbud.designsystem.composants

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.finbud.core.money.Montant
import app.finbud.core.money.enTexteFrancais
import app.finbud.designsystem.jetons.RayonsFinBud
import app.finbud.designsystem.jetons.TaillesFinBud
import app.finbud.designsystem.ressources.Res
import app.finbud.designsystem.ressources.nature_charge
import app.finbud.designsystem.ressources.nature_depense
import app.finbud.designsystem.ressources.nature_revenu
import app.finbud.designsystem.theme.FinBud
import org.jetbrains.compose.resources.stringResource

/**
 * Nature d'une opération. Chacune a sa FORME, en plus de sa couleur (V2_03 §6, point 44) :
 * rond = dépense, triangle = revenu, carré = charge fixe ; les revenus portent aussi le signe « + ».
 */
enum class NatureOperation { DEPENSE, REVENU, CHARGE }

/** Signe moins typographique (−), plus lisible que le tiret. */
private const val MOINS = '\u2212'

/** « −45,50 € », « +2 600,00 € » ou « 780,00 € » selon la nature (toujours 2 décimales, `core:money`). */
fun texteMontant(
    montant: Montant,
    nature: NatureOperation,
): String {
    val absolu = if (montant.estNegatif) -montant else montant
    return when (nature) {
        NatureOperation.DEPENSE -> "$MOINS${absolu.enTexteFrancais()}"
        NatureOperation.REVENU -> "+${absolu.enTexteFrancais()}"
        NatureOperation.CHARGE -> absolu.enTexteFrancais()
    }
}

/**
 * Repère de forme d'une ligne : 10 dp, agrandi à 12 dp en mode daltonien
 * (comme les repères du calendrier, V2_03 §4.3).
 */
@Composable
fun RepereNature(
    nature: NatureOperation,
    modifier: Modifier = Modifier,
) {
    val c = FinBud.couleurs
    val taille: Dp = if (FinBud.mode.daltonien) 12.dp else 10.dp
    val couleur: Color =
        when (nature) {
            NatureOperation.DEPENSE -> c.depense
            NatureOperation.REVENU -> c.revenu
            NatureOperation.CHARGE -> c.charge
        }
    Canvas(modifier.size(taille)) {
        when (nature) {
            NatureOperation.DEPENSE -> {
                drawCircle(couleur)
            }

            NatureOperation.CHARGE -> {
                drawRect(couleur)
            }

            NatureOperation.REVENU -> {
                drawPath(
                    Path().apply {
                        moveTo(size.width / 2, 0f)
                        lineTo(size.width, size.height)
                        lineTo(0f, size.height)
                        close()
                    },
                    couleur,
                )
            }
        }
    }
}

@Composable
private fun nomNature(nature: NatureOperation): String =
    stringResource(
        when (nature) {
            NatureOperation.DEPENSE -> Res.string.nature_depense
            NatureOperation.REVENU -> Res.string.nature_revenu
            NatureOperation.CHARGE -> Res.string.nature_charge
        },
    )

/**
 * Ligne d'une dépense, d'un revenu ou d'une charge (V2_03 §8) : tuile avec le repère de forme, titre,
 * détail (date, pilier), montant et, au besoin, l'étiquette PARTAGÉ / PERSO. Toute la ligne se touche.
 */
@Composable
fun LigneOperation(
    nature: NatureOperation,
    titre: String,
    detail: String,
    montant: Montant,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    partage: Boolean? = null,
    regle: String? = null,
) {
    val c = FinBud.couleurs
    val nom = nomNature(nature)
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TaillesFinBud.cibleTactile)
                .clip(RoundedCornerShape(RayonsFinBud.carte))
                .background(c.surface)
                .border(BorderStroke(1.dp, c.bordure), RoundedCornerShape(RayonsFinBud.carte))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(RayonsFinBud.petit))
                .background(c.surface2)
                .semantics { contentDescription = nom },
            contentAlignment = Alignment.Center,
        ) { RepereNature(nature) }
        val montantTexte: @Composable () -> Unit = {
            Text(
                texteMontant(montant, nature),
                style = FinBud.typo.montantLigne,
                color = if (nature == NatureOperation.REVENU) c.revenu else c.texte,
                textAlign = TextAlign.End,
                softWrap = false,
            )
        }
        if (LocalDensity.current.fontScale >= ECHELLE_EMPILEE) {
            // Grand texte : le montant et l'étiquette passent sous le titre, pour ne jamais couper un mot.
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(titre, style = FinBud.typo.corpsFort, color = c.texte)
                Text(detail, style = FinBud.typo.meta, color = c.texte2)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    montantTexte()
                    if (partage != null) EtiquettePartage(partage, regle = regle)
                }
            }
        } else {
            Column(Modifier.weight(1f)) {
                Text(titre, style = FinBud.typo.corpsFort, color = c.texte)
                Text(detail, style = FinBud.typo.meta, color = c.texte2)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                montantTexte()
                if (partage != null) EtiquettePartage(partage, regle = regle)
            }
        }
    }
}

/** À partir de ce grossissement du texte (réglage d'Android), les lignes passent sur deux étages. */
private const val ECHELLE_EMPILEE = 1.3f

/** Ligne de menu ou de réglage (« Gestion des charges ▸ ») : libellé, détail facultatif, chevron. */
@Composable
fun LigneNavigation(
    libelle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    val c = FinBud.couleurs
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TaillesFinBud.cibleTactile)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(libelle, style = FinBud.typo.corpsFort, color = c.texte)
            if (detail != null) Text(detail, style = FinBud.typo.meta, color = c.texte2)
        }
        IconeFinBud(IconesFinBud.chevronDroite, null, c.texte2, taille = 18.dp)
    }
}
