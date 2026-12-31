package app.finbud.designsystem.composants

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.finbud.designsystem.jetons.RayonsFinBud
import app.finbud.designsystem.jetons.TaillesFinBud
import app.finbud.designsystem.ressources.Res
import app.finbud.designsystem.ressources.mascotte_description
import app.finbud.designsystem.ressources.mascotte_libelle
import app.finbud.designsystem.theme.FinBud
import org.jetbrains.compose.resources.stringResource

/**
 * Les 3 tailles de la Mascotte (V2_03 §7, A37) : S « elle accompagne », M « elle parle », L « moment fort ».
 * Le passage de S à 56 dp se décidera avec les vraies images (point 62).
 */
enum class TailleMascotte(
    val largeur: Dp,
    val hauteur: Dp,
) {
    S(TaillesFinBud.mascotteS, TaillesFinBud.mascotteS),
    M(TaillesFinBud.mascotteMLargeur, TaillesFinBud.mascotteMHauteur),
    L(TaillesFinBud.mascotteLLargeur, TaillesFinBud.mascotteLHauteur),
}

/** À partir de 70 dp de large, le cadre affiche aussi le mot « Mascotte » (V2_03 §7). */
private val LARGEUR_AVEC_LIBELLE = 70.dp

/** Part de la largeur du cadre occupée par l'icône. */
private const val PART_ICONE = 0.44f

/**
 * EMPLACEMENT RÉSERVÉ de la Mascotte (étape 3, lot 2) : cadre en pointillés avec une icône de chat,
 * comme dans la maquette couleur. Les vraies images (phase Mascotte, `V2_17`) prendront la place de ce cadre
 * sans changer les écrans qui l'utilisent : seule la taille est demandée ici.
 */
@Composable
fun CadreMascotte(
    taille: TailleMascotte,
    modifier: Modifier = Modifier,
) {
    val c = FinBud.couleurs
    val description = stringResource(Res.string.mascotte_description)
    Column(
        modifier =
            modifier
                .size(taille.largeur, taille.hauteur)
                .drawBehind {
                    val trait = 1.5.dp.toPx()
                    drawRoundRect(
                        color = c.texte2,
                        cornerRadius = CornerRadius(RayonsFinBud.champ.toPx()),
                        style =
                            Stroke(
                                width = trait,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
                            ),
                        topLeft = Offset(trait / 2, trait / 2),
                        size = Size(size.width - trait, size.height - trait),
                    )
                }.semantics {
                    contentDescription = description
                    role = Role.Image
                },
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconeFinBud(IconesFinBud.chat, null, c.texte2, taille = minOf(taille.largeur * PART_ICONE, 36.dp))
        if (taille.largeur >= LARGEUR_AVEC_LIBELLE) {
            // Un seul mot, jamais coupé : il rétrécit si le texte d'Android est très grand (vu au lot 3, texte ×2).
            BasicText(
                stringResource(Res.string.mascotte_libelle),
                style = FinBud.typo.etiquette.copy(color = c.texte2, textAlign = TextAlign.Center),
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = 7.sp, maxFontSize = FinBud.typo.etiquette.fontSize),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            )
        }
    }
}

/** Forme commune des cadres et tuiles arrondies. */
internal val FormeChamp = RoundedCornerShape(RayonsFinBud.champ)
