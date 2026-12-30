package app.finbud.designsystem.composants

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.finbud.core.money.Montant
import app.finbud.core.money.enTexteFrancais
import app.finbud.designsystem.jetons.CouleursFinBud
import app.finbud.designsystem.jetons.RayonsFinBud
import app.finbud.designsystem.jetons.TaillesFinBud
import app.finbud.designsystem.ressources.Res
import app.finbud.designsystem.ressources.bandeau_afficher
import app.finbud.designsystem.ressources.bandeau_aujourdhui
import app.finbud.designsystem.ressources.bandeau_description_sante
import app.finbud.designsystem.ressources.bandeau_montant_masque
import app.finbud.designsystem.ressources.bandeau_pourcentage
import app.finbud.designsystem.ressources.bandeau_sante
import app.finbud.designsystem.ressources.bandeau_titre
import app.finbud.designsystem.ressources.zone_alerte
import app.finbud.designsystem.ressources.zone_sereine
import app.finbud.designsystem.ressources.zone_vigilante
import app.finbud.designsystem.theme.FinBud
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Zone de santé du budget (A25, US-ACC-27). Le calcul de la zone appartient au noyau (étape 4) : le bandeau
 * ne fait que l'AFFICHER, toujours écrite, doublée d'une icône, d'un motif et d'une position (V2_03 §6).
 */
enum class ZoneSante(
    internal val nom: StringResource,
    internal val icone: ImageVector,
) {
    ALERTE(Res.string.zone_alerte, IconesFinBud.triangleAlerte),
    VIGILANTE(Res.string.zone_vigilante, IconesFinBud.cercleMoins),
    SEREINE(Res.string.zone_sereine, IconesFinBud.cercleCoche),
    ;

    internal fun couleur(c: CouleursFinBud): Color =
        when (this) {
            ALERTE -> c.alerte
            VIGILANTE -> c.vigilante
            SEREINE -> c.sereine
        }
}

/** Largeur des 3 zones sur la règle (repères à 15 % et 40 %, maquette A1). */
private const val PART_ALERTE = 15f
private const val PART_VIGILANTE = 25f
private const val PART_SEREINE = 60f
private const val CENT = 100

/** Points masqués à la place du montant (mode discret, V2_03 §2 point 5). */
private const val MONTANT_MASQUE = "•••• €"

/** « 45 % » avec l'espace fine insécable française. */
fun textePourcentage(pourcentage: Int): String = "$pourcentage\u202F%"

/**
 * Bandeau Reste à vivre, dérivée A1 « Carnet émeraude » (V2_03 §4.2), dans ses 3 états de santé et masqué.
 *
 * - Montant en 40 / 800 ; s'il ne tient pas (grands textes de l'accessibilité), il rétrécit au lieu d'être coupé.
 * - [masque] : montants remplacés par « •••• € », la zone de santé reste visible (US-ACC-27).
 * - [sousTitre] : par exemple « Soit 89,58 € / jour · 8 jours restants » (préparé par l'écran).
 * - [depenseDuJour] et [budgetDuJour] : ligne « Aujourd'hui » et sa jauge, si l'écran les donne.
 */
@Composable
fun BandeauResteAVivre(
    montant: Montant,
    zone: ZoneSante,
    pourcentage: Int,
    masque: Boolean,
    modifier: Modifier = Modifier,
    sousTitre: String? = null,
    depenseDuJour: Montant? = null,
    budgetDuJour: Montant? = null,
) {
    val c = FinBud.couleurs
    val t = FinBud.typo
    val forme = RoundedCornerShape(RayonsFinBud.bandeau)
    val pct = pourcentage.coerceIn(0, CENT)
    Column(
        modifier
            .fillMaxWidth()
            .clip(forme)
            .background(c.bandeau)
            .border(BorderStroke(1.dp, c.bandeauBordure), forme)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(stringResource(Res.string.bandeau_titre), style = t.meta, color = c.bandeauTexte2)
        if (masque) {
            val masqueLu = stringResource(Res.string.bandeau_montant_masque)
            Text(
                MONTANT_MASQUE,
                style = t.montantBandeau,
                color = c.bandeauTexte,
                modifier = Modifier.clearAndSetSemantics { contentDescription = masqueLu },
            )
            Text(stringResource(Res.string.bandeau_afficher), style = t.meta, color = c.bandeauTexte2)
        } else {
            BasicText(
                montant.enTexteFrancais(),
                style = t.montantBandeau.copy(color = c.bandeauTexte),
                maxLines = 1,
                autoSize =
                    TextAutoSize.StepBased(
                        minFontSize = TAILLE_MIN_MONTANT.sp,
                        maxFontSize = t.montantBandeau.fontSize,
                    ),
            )
            if (sousTitre != null) Text(sousTitre, style = t.meta, color = c.bandeauTexte)
        }
        RegleSante(pct, Modifier.padding(top = 14.dp))
        LigneSante(zone, pct, Modifier.padding(top = 6.dp))
        if (depenseDuJour != null && budgetDuJour != null) {
            HorizontalDivider(
                Modifier.padding(top = 10.dp, bottom = 8.dp),
                thickness = 1.dp,
                color = c.bandeauSeparateur,
            )
            LigneDuJour(depenseDuJour, budgetDuJour, masque)
        }
    }
}

private const val TAILLE_MIN_MONTANT = 20

/**
 * Règle à 3 zones (hachures, pointillés, plein) et galet blanc à la position du pourcentage.
 * Décor pour TalkBack : le sens est dit par [LigneSante].
 */
@Composable
private fun RegleSante(
    pourcentage: Int,
    modifier: Modifier = Modifier,
) {
    val c = FinBud.couleurs
    val daltonien = FinBud.mode.daltonien
    val galet = TaillesFinBud.galet
    Column(modifier.fillMaxWidth().clearAndSetSemantics { }) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(galet)) {
            Row(
                Modifier.fillMaxWidth().height(TaillesFinBud.regle).align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                ZoneMotif(Modifier.weight(PART_ALERTE), c.alerte, c.bandeauProfond) { hachures(c.alerte, daltonien) }
                ZoneMotif(
                    Modifier.weight(PART_VIGILANTE),
                    c.vigilante,
                    c.bandeauProfond,
                ) { pointilles(c.vigilante, daltonien) }
                Box(
                    Modifier
                        .weight(
                            PART_SEREINE,
                        ).height(TaillesFinBud.regle)
                        .clip(RoundedCornerShape(2.dp))
                        .background(c.sereine),
                )
            }
            val position = (maxWidth - galet) * (pourcentage / CENT.toFloat())
            Box(
                Modifier
                    .offset(x = position)
                    .size(galet)
                    .clip(CircleShape)
                    .background(c.bandeau)
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(c.bandeauTexte),
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            ZoneSante.entries.forEach {
                Text(
                    stringResource(it.nom),
                    style = FinBud.typo.etiquette,
                    color = c.bandeauTexte2,
                )
            }
        }
    }
}

@Composable
private fun ZoneMotif(
    modifier: Modifier,
    bord: Color,
    fond: Color,
    motif: DrawScope.() -> Unit,
) {
    val forme = RoundedCornerShape(2.dp)
    Canvas(
        modifier
            .height(TaillesFinBud.regle)
            .clip(forme)
            .background(fond)
            .border(BorderStroke(1.dp, bord), forme),
    ) { clipRect { motif() } }
}

/** Hachures à 45° : trait de 2 (2,5 en mode daltonien, V2_03 §4.3), tous les 6. */
private fun DrawScope.hachures(
    couleur: Color,
    daltonien: Boolean,
) {
    val pas = 6.dp.toPx()
    val trait = (if (daltonien) 2.5f else 2f).dp.toPx()
    var x = -size.height
    while (x < size.width) {
        drawLine(couleur, Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = trait)
        x += pas
    }
}

/** Pointillés : points de rayon 1,3 (1,7 en mode daltonien), tous les 5. */
private fun DrawScope.pointilles(
    couleur: Color,
    daltonien: Boolean,
) {
    val pas = 5.dp.toPx()
    val rayon = (if (daltonien) 1.7f else 1.3f).dp.toPx()
    var y = pas / 2
    while (y < size.height) {
        var x = pas / 2
        while (x < size.width) {
            drawCircle(couleur, rayon, Offset(x, y))
            x += pas
        }
        y += pas
    }
}

/** « ✓ Santé : Sereine · 45 % du budget restant » : le mot, l'icône et le chiffre portent le sens. */
@Composable
private fun LigneSante(
    zone: ZoneSante,
    pourcentage: Int,
    modifier: Modifier = Modifier,
) {
    val c = FinBud.couleurs
    val nomZone = stringResource(zone.nom)
    val pct = textePourcentage(pourcentage)
    val lu = stringResource(Res.string.bandeau_description_sante, nomZone, pct)
    Row(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = lu },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconeFinBud(zone.icone, null, zone.couleur(c), taille = 16.dp)
        Text(
            buildAnnotatedString {
                withStyle(
                    SpanStyle(fontWeight = FontWeight.Bold),
                ) { append(stringResource(Res.string.bandeau_sante, nomZone)) }
                append(" ")
                append(stringResource(Res.string.bandeau_pourcentage, pct))
            },
            style = FinBud.typo.meta,
            color = c.bandeauTexte,
        )
    }
}

/** « Aujourd'hui  25,95 € / 89,58 € » et sa jauge blanche. */
@Composable
private fun LigneDuJour(
    depense: Montant,
    budget: Montant,
    masque: Boolean,
) {
    val c = FinBud.couleurs
    // Côte à côte s'il y a la place ; sinon le montant passe à la ligne, sans couper « Aujourd'hui ».
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            stringResource(Res.string.bandeau_aujourdhui),
            style = FinBud.typo.meta,
            color = c.bandeauTexte,
            softWrap = false,
            modifier = Modifier.padding(end = 12.dp),
        )
        Text(
            if (masque) MONTANT_MASQUE else "${depense.enTexteFrancais()} / ${budget.enTexteFrancais()}",
            style = FinBud.typo.meta.copy(fontWeight = FontWeight.Bold),
            color = c.bandeauTexte,
            textAlign = TextAlign.End,
        )
    }
    val part = if (budget.centimes > 0) (depense.centimes.toFloat() / budget.centimes).coerceIn(0f, 1f) else 0f
    Canvas(
        Modifier
            .fillMaxWidth()
            .padding(top = 5.dp)
            .height(5.dp)
            .clip(CircleShape)
            .background(c.bandeauProfond)
            .clearAndSetSemantics { },
    ) {
        drawRect(c.bandeauTexte, size = size.copy(width = size.width * part))
    }
}
