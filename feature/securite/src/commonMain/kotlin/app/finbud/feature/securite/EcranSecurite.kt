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
import androidx.compose.runtime.DisposableEffect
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

/** Ordre des délais à l'écran (maquette F10 : « Immédiatement · 1 min · 5 min · 15 min »). */
private val DELAIS = DelaiVerrouillage.entries

/** Durée d'affichage d'une annonce (« Code enregistré »). */
private val DUREE_ANNONCE = 2_200.milliseconds

/**
 * 6.3 « Sécurité » (maquette F10, US-SEC-01 à 06) : code FinBud, biométrie, délai de verrouillage, montants
 * masqués à l'ouverture, widget (bientôt). Les actions sur le code passent par des feuilles du bas de l'écran.
 *
 * @param onSauvegarde « Faire une sauvegarde d'abord » : ouvre 6.4
 */
@Composable
fun EcranSecurite(
    modele: ModeleSecurite,
    reglages: ReglagesSecurite,
    onDelai: (DelaiVerrouillage) -> Unit,
    onMasquerMontants: (Boolean) -> Unit,
    onSauvegarde: () -> Unit,
    onRetour: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = FinBud.couleurs
    LaunchedEffect(modele) { modele.actualiser() }
    // L'écran disparaît (verrouillage, retour) feuille ouverte : les codes déjà saisis sont effacés (revue S8).
    DisposableEffect(modele) { onDispose { modele.fermer() } }
    Box(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
        ) {
            EnTete(
                titre = stringResource(Res.string.securite_titre),
                modifier = Modifier.padding(top = 12.dp),
                onRetour = onRetour,
                descriptionRetour = stringResource(Res.string.retour),
            )
            Verrouillage(modele, reglages, onDelai)
            TitreSection(stringResource(Res.string.section_montants))
            Carte {
                LigneInterrupteur(
                    libelle = stringResource(Res.string.masquer_titre),
                    active = reglages.masquerMontants,
                    onChange = onMasquerMontants,
                    detail = stringResource(Res.string.masquer_detail),
                )
            }
            TitreSection(stringResource(Res.string.section_widget))
            Carte {
                // Le widget arrive avec l'accueil et ses montants : l'interrupteur est visible mais pas encore actif.
                LigneInterrupteur(
                    libelle = stringResource(Res.string.widget_titre),
                    active = false,
                    onChange = {},
                    detail = stringResource(Res.string.widget_detail),
                    actif = false,
                )
            }
            Note(stringResource(Res.string.widget_note))
            Text(
                stringResource(Res.string.pied_securite),
                style = FinBud.typo.meta,
                color = c.texte2,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            )
        }
        BulleAnnonce(modele)
    }
    when (val feuille = modele.feuille) {
        FeuilleSecurite.Avertissement -> FeuilleAvertissement(modele, onSauvegarde)
        is FeuilleSecurite.Code -> FeuilleCode(modele, feuille.etape)
        null -> Unit
    }
}

/** Section « Verrouillage de l'application » : code, biométrie, délai. */
@Composable
private fun Verrouillage(
    modele: ModeleSecurite,
    reglages: ReglagesSecurite,
    onDelai: (DelaiVerrouillage) -> Unit,
) {
    val c = FinBud.couleurs
    TitreSection(stringResource(Res.string.section_verrouillage))
    Carte {
        LigneInterrupteur(
            libelle = stringResource(Res.string.code_titre),
            active = modele.codeActive,
            onChange = { modele.basculerCode() },
            detail =
                if (modele.codeActive) {
                    stringResource(Res.string.code_active, modele.longueurCode)
                } else {
                    stringResource(Res.string.code_desactive)
                },
        )
        if (modele.codeActive) {
            HorizontalDivider(thickness = 1.dp, color = c.bordure)
            LigneNavigation(stringResource(Res.string.modifier_code), onClick = modele::modifierCode)
        }
        HorizontalDivider(thickness = 1.dp, color = c.bordure)
        LigneInterrupteur(
            libelle = stringResource(Res.string.biometrie_titre),
            active = modele.empreinteActivee,
            onChange = { modele.basculerEmpreinte() },
            detail = stringResource(detailBiometrie(modele)),
            actif = modele.codeActive && (modele.empreinteDisponible || modele.empreinteActivee) && !modele.occupe,
        )
        if (modele.codeActive) {
            HorizontalDivider(thickness = 1.dp, color = c.bordure)
            Column(Modifier.padding(vertical = 10.dp)) {
                Text(stringResource(Res.string.verrouiller_apres), style = FinBud.typo.corpsFort, color = c.texte)
                SelecteurSegmente(
                    options = DELAIS.map { stringResource(libelleDelai(it)) },
                    selection = DELAIS.indexOf(reglages.delai),
                    onSelection = { onDelai(DELAIS[it]) },
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
    if (modele.codeActive) Note(stringResource(Res.string.note_essais))
}

private fun detailBiometrie(modele: ModeleSecurite): StringResource =
    when {
        !modele.codeActive -> Res.string.biometrie_sans_code
        modele.empreinteActivee -> Res.string.biometrie_activee
        !modele.empreinteDisponible -> Res.string.biometrie_indisponible
        else -> Res.string.biometrie_possible
    }

private fun libelleDelai(delai: DelaiVerrouillage): StringResource =
    when (delai) {
        DelaiVerrouillage.IMMEDIAT -> Res.string.delai_immediat
        DelaiVerrouillage.UNE_MINUTE -> Res.string.delai_une_minute
        DelaiVerrouillage.CINQ_MINUTES -> Res.string.delai_cinq_minutes
        DelaiVerrouillage.QUINZE_MINUTES -> Res.string.delai_quinze_minutes
    }

/** Annonce en haut de l'écran pendant quelques secondes (« Code enregistré »), lue par TalkBack. */
@Composable
private fun BulleAnnonce(modele: ModeleSecurite) {
    val annonce = modele.annonce ?: return
    val c = FinBud.couleurs
    LaunchedEffect(annonce) {
        delay(DUREE_ANNONCE)
        modele.annonceVue()
    }
    Box(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 76.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Text(
            stringResource(texteAnnonce(annonce)),
            style = FinBud.typo.corpsFort,
            color = c.surMarque,
            textAlign = TextAlign.Center,
            modifier =
                Modifier
                    .annonceTalkBack()
                    .background(c.marque, CircleShape)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
        )
    }
}

private fun texteAnnonce(annonce: Annonce): StringResource =
    when (annonce) {
        Annonce.CODE_ENREGISTRE -> Res.string.annonce_code_enregistre
        Annonce.CODE_MODIFIE -> Res.string.annonce_code_modifie
        Annonce.CODE_DESACTIVE -> Res.string.annonce_code_desactive
        Annonce.EMPREINTE_ACTIVEE -> Res.string.annonce_empreinte_activee
    }

/** Titre de section en petites capitales, annoncé comme titre par TalkBack. */
@Composable
private fun TitreSection(texte: String) {
    Text(
        texte,
        style = FinBud.typo.titreSection,
        color = FinBud.couleurs.texte2,
        modifier = Modifier.padding(top = 16.dp, bottom = 6.dp).semantics { heading() },
    )
}

/** Petite explication sous une carte. */
@Composable
private fun Note(texte: String) {
    Text(texte, style = FinBud.typo.meta, color = FinBud.couleurs.texte2, modifier = Modifier.padding(top = 6.dp))
}

/** Carte bordée qui regroupe des lignes (même dessin que le Profil). */
@Composable
private fun Carte(contenu: @Composable ColumnScope.() -> Unit) {
    val c = FinBud.couleurs
    val forme = RoundedCornerShape(RayonsFinBud.carte)
    Column(
        Modifier
            .fillMaxWidth()
            .background(c.surface, forme)
            .border(1.dp, c.bordure, forme)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        content = contenu,
    )
}
