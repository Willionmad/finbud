package app.finbud.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.finbud.designsystem.jetons.StyleTexteJeton
import app.finbud.designsystem.jetons.TextesFinBud
import app.finbud.designsystem.ressources.Res
import app.finbud.designsystem.ressources.inter_variable
import org.jetbrains.compose.resources.Font

/**
 * Chiffres tabulaires (OpenType « tnum ») : tous les chiffres ont la même largeur, donc « 1 111,11 € »
 * et « 8 888,88 € » occupent exactement la même place (V2_03 §3 et §10). Appliqués à TOUS les textes,
 * comme dans la maquette : aucun montant ne peut y échapper.
 */
const val CHIFFRES_TABULAIRES = "tnum"

/** Graisses d'Inter utilisées par FinBud (une seule police « variable » les contient toutes, DA-022). */
private val GRAISSES =
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold, FontWeight.ExtraBold)

/** Police Inter embarquée dans l'application (licence OFL, aucun téléchargement : A39, V2_03 §10). */
@Composable
fun familleInter(): FontFamily = FontFamily(GRAISSES.map { Font(Res.font.inter_variable, weight = it) })

/** Les styles de texte de FinBud, tirés des jetons (V2_03 §4.4), en Inter avec chiffres tabulaires. */
@Immutable
class TypoFinBud(
    private val famille: FontFamily,
) {
    private fun style(jeton: StyleTexteJeton) =
        TextStyle(
            fontFamily = famille,
            fontSize = jeton.taille,
            fontWeight = jeton.graisse,
            lineHeight = jeton.interligne,
            fontFeatureSettings = CHIFFRES_TABULAIRES,
        )

    val montantBandeau = style(TextesFinBud.montantBandeau)
    val montantCompact = style(TextesFinBud.montantCompact)
    val titreSplash = style(TextesFinBud.titreSplash)
    val titreCompte = style(TextesFinBud.titreCompte)
    val titreOnboarding = style(TextesFinBud.titreOnboarding)
    val titreEcran = style(TextesFinBud.titreEcran)
    val titreSection = style(TextesFinBud.titreSection)
    val bouton = style(TextesFinBud.bouton)
    val montantLigne = style(TextesFinBud.montantLigne)
    val corps = style(TextesFinBud.corps)
    val corpsFort = style(TextesFinBud.corpsFort)
    val meta = style(TextesFinBud.meta)
    val onglet = style(TextesFinBud.onglet)
    val ongletActif = style(TextesFinBud.ongletActif)
    val etiquette = style(TextesFinBud.etiquette)
    val touche = style(TextesFinBud.touche)

    /** Pour les éléments Material (feuilles, champs) : même police, mêmes tailles. */
    val material =
        Typography(
            displayLarge = montantBandeau,
            headlineSmall = titreCompte,
            titleLarge = titreEcran,
            titleMedium = titreSection,
            bodyLarge = corps,
            bodyMedium = corps,
            bodySmall = meta,
            labelLarge = bouton,
            labelMedium = meta,
            labelSmall = etiquette,
        )
}

@Composable
internal fun typoFinBud(): TypoFinBud {
    val famille = familleInter()
    return remember(famille) { TypoFinBud(famille) }
}
