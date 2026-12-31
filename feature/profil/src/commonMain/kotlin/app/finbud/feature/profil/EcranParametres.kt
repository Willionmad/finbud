package app.finbud.feature.profil

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.finbud.core.model.Langue
import app.finbud.core.model.ReglagesAffichage
import app.finbud.core.model.Theme
import app.finbud.designsystem.composants.LigneInterrupteur
import app.finbud.designsystem.composants.SelecteurSegmente
import app.finbud.designsystem.theme.FinBud
import app.finbud.feature.profil.ressources.Res
import app.finbud.feature.profil.ressources.affichage_note
import app.finbud.feature.profil.ressources.daltonien_detail
import app.finbud.feature.profil.ressources.daltonien_titre
import app.finbud.feature.profil.ressources.langue_anglais
import app.finbud.feature.profil.ressources.langue_detail_choisie
import app.finbud.feature.profil.ressources.langue_detail_telephone
import app.finbud.feature.profil.ressources.langue_francais
import app.finbud.feature.profil.ressources.langue_telephone
import app.finbud.feature.profil.ressources.langue_titre
import app.finbud.feature.profil.ressources.parametres_section_affichage
import app.finbud.feature.profil.ressources.parametres_section_langue
import app.finbud.feature.profil.ressources.parametres_titre
import app.finbud.feature.profil.ressources.theme_automatique
import app.finbud.feature.profil.ressources.theme_clair
import app.finbud.feature.profil.ressources.theme_detail_automatique
import app.finbud.feature.profil.ressources.theme_detail_clair
import app.finbud.feature.profil.ressources.theme_detail_sombre
import app.finbud.feature.profil.ressources.theme_sombre
import app.finbud.feature.profil.ressources.theme_titre
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Ordre des choix à l'écran (maquette F12 : « Clair · Sombre · Automatique »). */
private val THEMES = listOf(Theme.CLAIR, Theme.SOMBRE, Theme.AUTOMATIQUE)
private val LANGUES = listOf(Langue.TELEPHONE, Langue.FRANCAIS, Langue.ANGLAIS)

/**
 * Paramètres (6.13, maquette F12) au lot 3 : la section « Affichage et accessibilité » (thème, mode daltonien)
 * et la langue (A47). Chaque choix s'applique tout de suite. Devise, format de date et notifications arrivent
 * dans les lots suivants.
 */
@Composable
fun EcranParametres(
    reglages: ReglagesAffichage,
    langue: Langue,
    onTheme: (Theme) -> Unit,
    onDaltonien: (Boolean) -> Unit,
    onLangue: (Langue) -> Unit,
    onRetour: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = FinBud.couleurs
    PageProfil(stringResource(Res.string.parametres_titre), onRetour, modifier) {
        TitreSection(stringResource(Res.string.parametres_section_affichage))
        Carte {
            Choix(
                titre = stringResource(Res.string.theme_titre),
                detail = stringResource(detailTheme(reglages.theme)),
                options =
                    listOf(
                        stringResource(Res.string.theme_clair),
                        stringResource(Res.string.theme_sombre),
                        stringResource(Res.string.theme_automatique),
                    ),
                selection = THEMES.indexOf(reglages.theme),
                onSelection = { onTheme(THEMES[it]) },
            )
            HorizontalDivider(thickness = 1.dp, color = c.bordure)
            LigneInterrupteur(
                libelle = stringResource(Res.string.daltonien_titre),
                active = reglages.daltonien,
                onChange = onDaltonien,
                detail = stringResource(Res.string.daltonien_detail),
            )
        }
        Text(
            stringResource(Res.string.affichage_note),
            style = FinBud.typo.meta,
            color = c.texte2,
            modifier = Modifier.padding(top = 6.dp),
        )
        TitreSection(stringResource(Res.string.parametres_section_langue))
        Carte {
            Choix(
                titre = stringResource(Res.string.langue_titre),
                detail = stringResource(detailLangue(langue)),
                options =
                    listOf(
                        stringResource(Res.string.langue_telephone),
                        stringResource(Res.string.langue_francais),
                        stringResource(Res.string.langue_anglais),
                    ),
                selection = LANGUES.indexOf(langue),
                onSelection = { onLangue(LANGUES[it]) },
            )
        }
    }
}

/** Explication sous « Thème » : ce que fait le choix actuel. */
private fun detailTheme(theme: Theme): StringResource =
    when (theme) {
        Theme.CLAIR -> Res.string.theme_detail_clair
        Theme.SOMBRE -> Res.string.theme_detail_sombre
        Theme.AUTOMATIQUE -> Res.string.theme_detail_automatique
    }

private fun detailLangue(langue: Langue): StringResource =
    if (langue == Langue.TELEPHONE) Res.string.langue_detail_telephone else Res.string.langue_detail_choisie

/** Un réglage à choix : titre en gras, explication du choix actuel, puis les options côte à côte. */
@Composable
private fun Choix(
    titre: String,
    detail: String,
    options: List<String>,
    selection: Int,
    onSelection: (Int) -> Unit,
) {
    val c = FinBud.couleurs
    Column(Modifier.padding(vertical = 8.dp)) {
        Text(titre, style = FinBud.typo.corpsFort, color = c.texte)
        Text(detail, style = FinBud.typo.meta, color = c.texte2)
        SelecteurSegmente(options, selection, onSelection, Modifier.padding(top = 8.dp))
    }
}
