package app.finbud.feature.securite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import app.finbud.designsystem.composants.CadreMascotte
import app.finbud.designsystem.composants.PaveNumerique
import app.finbud.designsystem.composants.TailleMascotte
import app.finbud.designsystem.theme.FinBud
import app.finbud.feature.securite.ressources.Res
import app.finbud.feature.securite.ressources.empreinte_bouton
import app.finbud.feature.securite.ressources.prochaine_attente
import app.finbud.feature.securite.ressources.rien_efface
import app.finbud.feature.securite.ressources.verification
import app.finbud.feature.securite.ressources.verrouille_attente
import app.finbud.feature.securite.ressources.verrouille_saisir
import app.finbud.feature.securite.ressources.verrouille_titre
import org.jetbrains.compose.resources.stringResource

/** Hauteur réservée aux messages : le pavé ne saute pas quand un message apparaît (maquette L1). */
private val ZONE_MESSAGE = 96.dp

/**
 * 6.3b « Déverrouiller FinBud » (maquette L1, US-SEC-07) : Mascotte, titre, points du code, messages, pavé
 * numérique dans le tiers inférieur (une main) avec la touche d'empreinte. « Code oublié ? » arrive avec
 * l'effacement du téléphone (étape 10, point 72).
 *
 * @param demanderEmpreinteAuDebut ouvre la fenêtre d'empreinte dès l'arrivée sur l'écran (un geste de moins)
 * @param uneSeconde pause du compte à rebours pendant une attente
 */
@Composable
fun EcranDeverrouillage(
    modele: ModeleDeverrouillage,
    modifier: Modifier = Modifier,
    demanderEmpreinteAuDebut: Boolean = true,
    uneSeconde: suspend () -> Unit = UNE_SECONDE,
) {
    val c = FinBud.couleurs
    LaunchedEffect(modele) {
        modele.charger()
        if (demanderEmpreinteAuDebut) modele.demanderEmpreinte()
    }
    MinuterieAttente(modele.enAttente, modele::rafraichir, uneSeconde)
    DisposableEffect(modele) { onDispose { modele.oublier() } }
    // Hauteur minimale = l'écran : le pavé reste en bas ; avec un très grand texte, tout défile.
    BoxWithConstraints(modifier.fillMaxSize().background(c.fond).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CadreMascotte(TailleMascotte.S, Modifier.padding(top = 46.dp))
                Text(
                    stringResource(Res.string.verrouille_titre),
                    style = FinBud.typo.titreEcran,
                    color = c.texte,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 14.dp).semantics { heading() },
                )
                Text(
                    if (modele.enAttente) {
                        stringResource(Res.string.verrouille_attente)
                    } else {
                        stringResource(Res.string.verrouille_saisir, modele.saisie.longueur)
                    },
                    style = FinBud.typo.corps,
                    color = c.texte2,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp),
                )
                PointsCode(modele.saisie.nombre, modele.saisie.longueur, Modifier.padding(top = 22.dp, bottom = 8.dp))
                ZoneMessage(modele)
            }
            PaveNumerique(
                onChiffre = modele::chiffre,
                onEffacer = modele::effacer,
                modifier = Modifier.padding(top = 16.dp, bottom = 18.dp),
                onEmpreinte = if (modele.empreinte) modele::demanderEmpreinte else null,
                descriptionEmpreinte = stringResource(Res.string.empreinte_bouton),
                actif = modele.paveActif,
            )
        }
    }
}

/** Compte à rebours pendant une attente ; sinon « Vérification… » ou le message du dernier essai. */
@Composable
private fun ZoneMessage(modele: ModeleDeverrouillage) {
    val c = FinBud.couleurs
    Column(
        Modifier.fillMaxWidth().heightIn(min = ZONE_MESSAGE).annonceTalkBack(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val message = modele.message
        when {
            modele.enAttente -> {
                Text(chrono(modele.essais.attente), style = FinBud.typo.montantBandeau, color = c.texte)
                Text(
                    stringResource(Res.string.prochaine_attente, texteDuree(modele.essais.prochaineAttente)),
                    style = FinBud.typo.meta,
                    color = c.texte2,
                    textAlign = TextAlign.Center,
                )
                Text(stringResource(Res.string.rien_efface), style = FinBud.typo.meta, color = c.texte2)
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
}
