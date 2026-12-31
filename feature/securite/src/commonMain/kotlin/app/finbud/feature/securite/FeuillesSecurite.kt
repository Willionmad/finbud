package app.finbud.feature.securite

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.finbud.core.model.DelaiVerrouillage
import app.finbud.core.model.ReglagesSecurite
import app.finbud.designsystem.composants.BoutonFinBud
import app.finbud.designsystem.composants.BoutonTexte
import app.finbud.designsystem.composants.EnTete
import app.finbud.designsystem.composants.FeuilleModale
import app.finbud.designsystem.composants.LigneInterrupteur
import app.finbud.designsystem.composants.LigneNavigation
import app.finbud.designsystem.composants.PaveNumerique
import app.finbud.designsystem.composants.SelecteurSegmente
import app.finbud.designsystem.composants.SorteBouton
import app.finbud.designsystem.jetons.RayonsFinBud
import app.finbud.designsystem.theme.FinBud
import app.finbud.feature.securite.ressources.Res
import app.finbud.feature.securite.ressources.annonce_code_desactive
import app.finbud.feature.securite.ressources.annonce_code_enregistre
import app.finbud.feature.securite.ressources.annonce_code_modifie
import app.finbud.feature.securite.ressources.annonce_empreinte_activee
import app.finbud.feature.securite.ressources.annuler
import app.finbud.feature.securite.ressources.attente_feuille
import app.finbud.feature.securite.ressources.avertissement_compris
import app.finbud.feature.securite.ressources.avertissement_oubli
import app.finbud.feature.securite.ressources.avertissement_sauvegarde
import app.finbud.feature.securite.ressources.avertissement_texte
import app.finbud.feature.securite.ressources.avertissement_titre
import app.finbud.feature.securite.ressources.biometrie_activee
import app.finbud.feature.securite.ressources.biometrie_indisponible
import app.finbud.feature.securite.ressources.biometrie_possible
import app.finbud.feature.securite.ressources.biometrie_sans_code
import app.finbud.feature.securite.ressources.biometrie_titre
import app.finbud.feature.securite.ressources.code_active
import app.finbud.feature.securite.ressources.code_desactive
import app.finbud.feature.securite.ressources.code_titre
import app.finbud.feature.securite.ressources.delai_cinq_minutes
import app.finbud.feature.securite.ressources.delai_immediat
import app.finbud.feature.securite.ressources.delai_quinze_minutes
import app.finbud.feature.securite.ressources.delai_une_minute
import app.finbud.feature.securite.ressources.longueur_quatre
import app.finbud.feature.securite.ressources.longueur_six
import app.finbud.feature.securite.ressources.masquer_detail
import app.finbud.feature.securite.ressources.masquer_titre
import app.finbud.feature.securite.ressources.modifier_code
import app.finbud.feature.securite.ressources.note_essais
import app.finbud.feature.securite.ressources.pied_securite
import app.finbud.feature.securite.ressources.retour
import app.finbud.feature.securite.ressources.saisie_ancien
import app.finbud.feature.securite.ressources.saisie_confirmer
import app.finbud.feature.securite.ressources.saisie_desactiver
import app.finbud.feature.securite.ressources.saisie_nouveau
import app.finbud.feature.securite.ressources.section_montants
import app.finbud.feature.securite.ressources.section_verrouillage
import app.finbud.feature.securite.ressources.section_widget
import app.finbud.feature.securite.ressources.securite_titre
import app.finbud.feature.securite.ressources.verification
import app.finbud.feature.securite.ressources.verrouiller_apres
import app.finbud.feature.securite.ressources.widget_detail
import app.finbud.feature.securite.ressources.widget_note
import app.finbud.feature.securite.ressources.widget_titre
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds

/** « Avant de choisir votre code » (US-SEC-06). */
@Composable
internal fun FeuilleAvertissement(
    modele: ModeleSecurite,
    onSauvegarde: () -> Unit,
) {
    val c = FinBud.couleurs
    FeuilleModale(stringResource(Res.string.avertissement_titre), onFermer = modele::fermer) {
        Text(stringResource(Res.string.avertissement_texte), style = FinBud.typo.corps, color = c.texte)
        Text(
            stringResource(Res.string.avertissement_oubli),
            style = FinBud.typo.corps,
            color = c.texte,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(c.surface2, RoundedCornerShape(RayonsFinBud.champ))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
        )
        BoutonFinBud(stringResource(Res.string.avertissement_compris), modele::choisirCode)
        BoutonFinBud(
            stringResource(Res.string.avertissement_sauvegarde),
            onClick = {
                modele.fermer()
                onSauvegarde()
            },
            sorte = SorteBouton.SECONDAIRE,
        )
        BoutonTexte(stringResource(Res.string.annuler), modele::fermer, Modifier.align(Alignment.CenterHorizontally))
    }
}

/** Saisie du code : titre de l'étape, longueur (nouveau code), points, message, pavé. */
@Composable
internal fun FeuilleCode(
    modele: ModeleSecurite,
    etape: EtapeCode,
) {
    val c = FinBud.couleurs
    MinuterieAttente(modele.essais.attente.isPositive(), modele::rafraichirEssais)
    FeuilleModale(stringResource(titreEtape(etape)), onFermer = modele::fermer) {
        if (etape == EtapeCode.NOUVEAU) {
            SelecteurSegmente(
                options = listOf(stringResource(Res.string.longueur_quatre), stringResource(Res.string.longueur_six)),
                selection = LONGUEURS.indexOf(modele.saisie.longueur),
                onSelection = { modele.choisirLongueur(LONGUEURS[it]) },
            )
        }
        PointsCode(modele.saisie.nombre, modele.saisie.longueur, Modifier.padding(top = 8.dp))
        val exigeLeCode = etape == EtapeCode.ANCIEN || etape == EtapeCode.DESACTIVER
        val message = modele.message
        Box(Modifier.fillMaxWidth().heightIn(min = 40.dp).annonceTalkBack(), contentAlignment = Alignment.Center) {
            when {
                exigeLeCode && modele.essais.attente.isPositive() -> {
                    Text(
                        stringResource(
                            Res.string.attente_feuille,
                            chrono(modele.essais.attente),
                            texteDuree(modele.essais.prochaineAttente),
                        ),
                        style = FinBud.typo.corpsFort,
                        color = c.texte,
                        textAlign = TextAlign.Center,
                    )
                }

                modele.occupe -> {
                    Text(stringResource(Res.string.verification), style = FinBud.typo.corps, color = c.texte2)
                }

                message != null -> {
                    Text(
                        texteMessage(message),
                        style = FinBud.typo.corpsFort,
                        color = c.texte,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        PaveNumerique(onChiffre = modele::chiffre, onEffacer = modele::effacer, actif = modele.paveActif)
    }
}

private fun titreEtape(etape: EtapeCode): StringResource =
    when (etape) {
        EtapeCode.NOUVEAU -> Res.string.saisie_nouveau
        EtapeCode.CONFIRMER -> Res.string.saisie_confirmer
        EtapeCode.ANCIEN -> Res.string.saisie_ancien
        EtapeCode.DESACTIVER -> Res.string.saisie_desactiver
    }
