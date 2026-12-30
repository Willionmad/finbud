package app.finbud.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import app.finbud.core.money.Montant
import app.finbud.designsystem.composants.BandeauResteAVivre
import app.finbud.designsystem.composants.BarreOnglets
import app.finbud.designsystem.composants.BoutonFinBud
import app.finbud.designsystem.composants.BoutonRond
import app.finbud.designsystem.composants.BoutonTexte
import app.finbud.designsystem.composants.CadreMascotte
import app.finbud.designsystem.composants.ChampTexte
import app.finbud.designsystem.composants.ContenuFeuille
import app.finbud.designsystem.composants.EnTete
import app.finbud.designsystem.composants.EtatVide
import app.finbud.designsystem.composants.EtiquettePartage
import app.finbud.designsystem.composants.IconesFinBud
import app.finbud.designsystem.composants.LigneInterrupteur
import app.finbud.designsystem.composants.LigneNavigation
import app.finbud.designsystem.composants.LigneOperation
import app.finbud.designsystem.composants.NatureOperation
import app.finbud.designsystem.composants.Onglet
import app.finbud.designsystem.composants.PaveNumerique
import app.finbud.designsystem.composants.SelecteurChamp
import app.finbud.designsystem.composants.SelecteurSegmente
import app.finbud.designsystem.composants.SorteBouton
import app.finbud.designsystem.composants.TailleMascotte
import app.finbud.designsystem.composants.ZoneSante
import app.finbud.designsystem.jetons.CouleursFinBud
import app.finbud.designsystem.theme.FinBud
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Les planches du design system (V2_03 §8), chacune capturée dans les 4 modes, à 360 et 412 dp,
 * texte ×1, ×1,5 et ×2 (24 images par planche, comparées aux références de `captures-de-reference/`).
 * Les textes d'exemple viennent de la maquette couleur.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [SDK_CAPTURES], qualifiers = QUALIFICATIFS_CAPTURES)
class PlanchesTest {
    @get:Rule val compose = createComposeRule()

    @Test fun palette() = compose.capturerPlanche("palette") { Palette() }

    @Test fun boutons() =
        compose.capturerPlanche("boutons") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EnTete("Détail de la charge", onRetour = {}, descriptionRetour = "Retour") {
                    BoutonRond(IconesFinBud.oeil, "Afficher ou masquer les montants", {})
                }
                BoutonFinBud("Créer mon compte", {})
                BoutonFinBud("J’ai déjà un compte", {}, sorte = SorteBouton.SECONDAIRE)
                BoutonFinBud("Supprimer cette charge", {}, sorte = SorteBouton.DESTRUCTIF)
                BoutonFinBud("Enregistrer", {}, actif = false)
                BoutonFinBud("Saisie express", {}, sorte = SorteBouton.SECONDAIRE, icone = IconesFinBud.plus)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BoutonRond(IconesFinBud.cloche, "Notifications", {}, badge = 3)
                    BoutonRond(IconesFinBud.oeilBarre, "Afficher les montants", {})
                    BoutonTexte("Tout voir", {})
                    BoutonTexte("Supprimer", {}, destructif = true)
                }
            }
        }

    @Test fun champs() =
        compose.capturerPlanche("champs") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ChampTexte(rememberTextFieldState(), "Nom de la charge", indication = "Ex. : Loyer")
                ChampTexte(rememberTextFieldState("Électricité"), "Nom de la charge")
                SelecteurChamp("Choisir un type", {}, libelle = "Type")
                SelecteurChamp("Montant", {})
                SelecteurSegmente(listOf("Clair", "Sombre", "Automatique"), 2, {})
                LigneInterrupteur(
                    "Mode daltonien",
                    active = true,
                    onChange = {},
                    detail = "Couleurs adaptées aux daltonismes",
                )
                LigneInterrupteur("Masquer les montants", active = false, onChange = {})
                LigneInterrupteur(
                    "Empreinte",
                    active = false,
                    onChange = {},
                    detail = "Activez d’abord un code FinBud",
                    actif = false,
                )
            }
        }

    @Test fun lignes() =
        compose.capturerPlanche("lignes") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LigneOperation(NatureOperation.DEPENSE, "Carrefour", "Aujourd’hui · Survie", Montant(4_550), {
                }, partage = true, regle = "50/50")
                LigneOperation(
                    NatureOperation.DEPENSE,
                    "Garage Norauto",
                    "Hier · Extra",
                    Montant(38_500),
                    {},
                    partage = false,
                )
                LigneOperation(NatureOperation.REVENU, "Salaire", "1er déc. · mensuel", Montant(260_000), {})
                LigneOperation(NatureOperation.CHARGE, "Loyer", "5 déc. · prélèvement", Montant(78_000), {})
                LigneNavigation("Gestion des charges", {}, detail = "3 charges · 973,48 € par mois")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EtiquettePartage(true, regle = "PARTS ÉGALES")
                    EtiquettePartage(false)
                }
            }
        }

    @Test fun bandeau() =
        compose.capturerPlanche("bandeau") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BandeauResteAVivre(
                    Montant(154_486),
                    ZoneSante.SEREINE,
                    45,
                    masque = false,
                    sousTitre = "Soit 89,58 € / jour · 8 jours restants",
                    depenseDuJour = Montant(2_595),
                    budgetDuJour = Montant(8_958),
                )
                BandeauResteAVivre(Montant(41_220), ZoneSante.VIGILANTE, 27, masque = false)
                BandeauResteAVivre(Montant(8_888_888), ZoneSante.ALERTE, 8, masque = false)
                BandeauResteAVivre(
                    Montant(154_486),
                    ZoneSante.SEREINE,
                    45,
                    masque = true,
                    depenseDuJour = Montant(2_595),
                    budgetDuJour = Montant(8_958),
                )
            }
        }

    @Test fun navigation() =
        compose.capturerPlanche("navigation") {
            Column(Modifier.padding(top = 36.dp)) {
                BarreOnglets(
                    onglets =
                        listOf(
                            Onglet("Accueil", IconesFinBud.accueil),
                            Onglet("Projets", IconesFinBud.projets),
                            Onglet("Stats", IconesFinBud.stats),
                            Onglet("Profil", IconesFinBud.profil),
                        ),
                    selection = 0,
                    onSelection = {},
                    libelleScan = "Scan",
                    onScan = {},
                )
            }
        }

    @Test fun pave() =
        compose.capturerPlanche("pave") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                PaveNumerique({}, {}, avecVirgule = true)
                PaveNumerique({}, {})
            }
        }

    @Test fun mascotte() =
        compose.capturerPlanche("mascotte") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CadreMascotte(TailleMascotte.S)
                    CadreMascotte(TailleMascotte.M)
                    CadreMascotte(TailleMascotte.L)
                }
                EtatVide(
                    "Aucun projet pour l’instant",
                    "Un voyage, un fonds d’urgence ? Créez votre premier projet.",
                    action = "Créer un projet",
                )
            }
        }

    @Test fun feuille() =
        compose.capturerPlanche("feuille") {
            Box(Modifier.background(FinBud.couleurs.voile).padding(top = 40.dp)) {
                ContenuFeuille("Choisir un type") {
                    LigneNavigation("Abonnement", {})
                    LigneNavigation("Énergie", {})
                    LigneNavigation("Logement", {})
                    BoutonFinBud("Valider", {})
                }
            }
        }
}

/** Nuancier : chaque jeton de couleur avec son nom, pour relire la palette des 4 modes d'un coup d'œil. */
@Composable
private fun Palette() {
    val c = FinBud.couleurs
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        nuancier(c).forEach { (nom, couleur) ->
            Column(Modifier.width(76.dp)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .size(width = 76.dp, height = 28.dp)
                        .background(couleur, RoundedCornerShape(6.dp))
                        .border(1.dp, c.bordure, RoundedCornerShape(6.dp)),
                )
                Text(nom, style = FinBud.typo.etiquette, color = c.texte2, maxLines = 1)
            }
        }
    }
}

private fun nuancier(c: CouleursFinBud): List<Pair<String, Color>> =
    listOf(
        "fond" to c.fond,
        "surface" to c.surface,
        "surface2" to c.surface2,
        "bordure" to c.bordure,
        "contour" to c.contour,
        "texte" to c.texte,
        "texte2" to c.texte2,
        "marque" to c.marque,
        "surMarque" to c.surMarque,
        "marqueDouce" to c.marqueDouce,
        "actif" to c.actif,
        "bandeau" to c.bandeau,
        "bandProfond" to c.bandeauProfond,
        "bandTexte2" to c.bandeauTexte2,
        "scan" to c.scan,
        "surScan" to c.surScan,
        "partage" to c.partage,
        "partageFond" to c.partageFond,
        "depense" to c.depense,
        "revenu" to c.revenu,
        "charge" to c.charge,
        "sereine" to c.sereine,
        "vigilante" to c.vigilante,
        "alerte" to c.alerte,
        "erreur" to c.erreur,
        "erreurFond" to c.erreurFond,
    )
