package app.finbud.feature.navigation

import androidx.compose.runtime.Composable
import app.finbud.feature.navigation.ressources.Res
import app.finbud.feature.navigation.ressources.ecran_abonnement
import app.finbud.feature.navigation.ressources.ecran_accueil
import app.finbud.feature.navigation.ressources.ecran_aide
import app.finbud.feature.navigation.ressources.ecran_bilan
import app.finbud.feature.navigation.ressources.ecran_calendrier
import app.finbud.feature.navigation.ressources.ecran_charges
import app.finbud.feature.navigation.ressources.ecran_coach
import app.finbud.feature.navigation.ressources.ecran_creer_foyer
import app.finbud.feature.navigation.ressources.ecran_depenses_communes
import app.finbud.feature.navigation.ressources.ecran_detail_charge
import app.finbud.feature.navigation.ressources.ecran_detail_depense
import app.finbud.feature.navigation.ressources.ecran_foyers
import app.finbud.feature.navigation.ressources.ecran_historique_communes
import app.finbud.feature.navigation.ressources.ecran_liste_depenses
import app.finbud.feature.navigation.ressources.ecran_notifications
import app.finbud.feature.navigation.ressources.ecran_parametres
import app.finbud.feature.navigation.ressources.ecran_parametres_avances
import app.finbud.feature.navigation.ressources.ecran_portefeuilles
import app.finbud.feature.navigation.ressources.ecran_profil
import app.finbud.feature.navigation.ressources.ecran_projets
import app.finbud.feature.navigation.ressources.ecran_regler_solde
import app.finbud.feature.navigation.ressources.ecran_rejoindre_foyer
import app.finbud.feature.navigation.ressources.ecran_revenus
import app.finbud.feature.navigation.ressources.ecran_saisie_express
import app.finbud.feature.navigation.ressources.ecran_sauvegarde
import app.finbud.feature.navigation.ressources.ecran_securite
import app.finbud.feature.navigation.ressources.ecran_statistiques
import app.finbud.feature.navigation.ressources.ecran_viseur
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Le titre de l'écran, dans la langue de l'application. */
@Composable
fun Destination.titre(): String = stringResource(ressourceTitre(this))

@Suppress("CyclomaticComplexMethod")
internal fun ressourceTitre(destination: Destination): StringResource =
    when (destination) {
        Destination.ACCUEIL -> Res.string.ecran_accueil
        Destination.PROJETS -> Res.string.ecran_projets
        Destination.STATISTIQUES -> Res.string.ecran_statistiques
        Destination.PROFIL -> Res.string.ecran_profil
        Destination.VISEUR -> Res.string.ecran_viseur
        Destination.NOTIFICATIONS -> Res.string.ecran_notifications
        Destination.COACH -> Res.string.ecran_coach
        Destination.CHARGES -> Res.string.ecran_charges
        Destination.REVENUS -> Res.string.ecran_revenus
        Destination.FOYERS -> Res.string.ecran_foyers
        Destination.BILAN -> Res.string.ecran_bilan
        Destination.PORTEFEUILLES -> Res.string.ecran_portefeuilles
        Destination.SAUVEGARDE -> Res.string.ecran_sauvegarde
        Destination.SECURITE -> Res.string.ecran_securite
        Destination.ABONNEMENT -> Res.string.ecran_abonnement
        Destination.PARAMETRES -> Res.string.ecran_parametres
        Destination.PARAMETRES_AVANCES -> Res.string.ecran_parametres_avances
        Destination.AIDE -> Res.string.ecran_aide
        Destination.CALENDRIER -> Res.string.ecran_calendrier
        Destination.DETAIL_DEPENSE -> Res.string.ecran_detail_depense
        Destination.LISTE_DEPENSES -> Res.string.ecran_liste_depenses
        Destination.SAISIE_EXPRESS -> Res.string.ecran_saisie_express
        Destination.DETAIL_CHARGE -> Res.string.ecran_detail_charge
        Destination.CREER_FOYER -> Res.string.ecran_creer_foyer
        Destination.REJOINDRE_FOYER -> Res.string.ecran_rejoindre_foyer
        Destination.DEPENSES_COMMUNES -> Res.string.ecran_depenses_communes
        Destination.REGLER_SOLDE -> Res.string.ecran_regler_solde
        Destination.HISTORIQUE_COMMUNES -> Res.string.ecran_historique_communes
    }
