package app.finbud.feature.profil

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.finbud.designsystem.composants.LigneNavigation
import app.finbud.designsystem.theme.FinBud
import app.finbud.feature.profil.ressources.Res
import app.finbud.feature.profil.ressources.profil_abonnement
import app.finbud.feature.profil.ressources.profil_aide
import app.finbud.feature.profil.ressources.profil_parametres
import app.finbud.feature.profil.ressources.profil_parametres_avances
import app.finbud.feature.profil.ressources.profil_sauvegarde
import app.finbud.feature.profil.ressources.profil_section_donnees
import app.finbud.feature.profil.ressources.profil_section_preferences
import app.finbud.feature.profil.ressources.profil_section_securite
import app.finbud.feature.profil.ressources.profil_securite
import app.finbud.feature.profil.ressources.profil_titre
import app.finbud.feature.profil.ressources.profil_version
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Les lignes du Profil qui ouvrent un écran (la coque choisit lequel). */
enum class LigneProfil {
    SECURITE,
    ABONNEMENT,
    PARAMETRES,
    PARAMETRES_AVANCES,
    SAUVEGARDE,
    AIDE,
}

private val SECTIONS: List<Pair<StringResource, List<Pair<LigneProfil, StringResource>>>> =
    listOf(
        Res.string.profil_section_securite to
            listOf(
                LigneProfil.SECURITE to Res.string.profil_securite,
                LigneProfil.ABONNEMENT to Res.string.profil_abonnement,
            ),
        Res.string.profil_section_preferences to
            listOf(
                LigneProfil.PARAMETRES to Res.string.profil_parametres,
                LigneProfil.PARAMETRES_AVANCES to Res.string.profil_parametres_avances,
            ),
        Res.string.profil_section_donnees to listOf(LigneProfil.SAUVEGARDE to Res.string.profil_sauvegarde),
    )

/**
 * Profil (6.1, maquette F1) au lot 3 : les lignes qui mènent aux sous-écrans. L'identité, les sous-titres
 * et « Se déconnecter » arrivent avec les comptes et les données.
 */
@Composable
fun EcranProfil(
    version: String,
    onRetour: () -> Unit,
    onLigne: (LigneProfil) -> Unit,
    modifier: Modifier = Modifier,
) {
    PageProfil(stringResource(Res.string.profil_titre), onRetour, modifier) {
        SECTIONS.forEach { (titre, lignes) ->
            TitreSection(stringResource(titre))
            Carte {
                lignes.forEachIndexed { index, (ligne, libelle) ->
                    if (index > 0) HorizontalDivider(thickness = 1.dp, color = FinBud.couleurs.bordure)
                    LigneNavigation(stringResource(libelle), onClick = { onLigne(ligne) })
                }
            }
        }
        Carte(modifier = Modifier.padding(top = 16.dp)) {
            LigneNavigation(stringResource(Res.string.profil_aide), onClick = { onLigne(LigneProfil.AIDE) })
        }
        Text(
            stringResource(Res.string.profil_version, version),
            style = FinBud.typo.meta,
            color = FinBud.couleurs.texte2,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
        )
    }
}
