package app.finbud

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import app.finbud.core.model.DepotReglages
import app.finbud.core.model.EtatBase
import app.finbud.core.model.ServiceBase
import app.finbud.core.model.ServiceLangue
import app.finbud.core.model.Theme
import app.finbud.designsystem.theme.ChoixTheme
import app.finbud.designsystem.theme.FinBudTheme
import app.finbud.designsystem.theme.resoudre
import app.finbud.feature.navigation.CoquilleFinBud
import app.finbud.feature.navigation.Destination
import app.finbud.feature.navigation.EcranBaseImpossible
import app.finbud.feature.navigation.EcranOuverture
import app.finbud.feature.navigation.EcranParDefaut
import app.finbud.feature.navigation.Navigateur
import app.finbud.feature.profil.EcranParametres
import app.finbud.feature.profil.EcranProfil
import app.finbud.feature.profil.LigneProfil
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * L'unique écran Android de FinBud : il applique les réglages d'affichage (thème, mode daltonien) et pose la coque
 * de navigation. AppCompat (et non ComponentActivity) : nécessaire au choix de la langue sur Android 12 (DA-026).
 */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val graphe = (application as FinBudApplication).graphe
        // Lecture du petit fichier de réglages avant le premier affichage (quelques millisecondes) :
        // évite un éclair dans le mauvais thème au lancement.
        val depart = runBlocking { graphe.reglages.affichage.first() }
        setContent {
            val reglages by graphe.reglages.affichage.collectAsState(depart)
            val choix = choixTheme(reglages.theme)
            val sombre = resoudre(choix, isSystemInDarkTheme())
            // Icônes de la barre d'état (heure, batterie) accordées au thème AFFICHÉ, pas seulement au téléphone.
            DisposableEffect(sombre) {
                enableEdgeToEdge(statusBarStyle = styleBarres(sombre), navigationBarStyle = styleBarres(sombre))
                onDispose { }
            }
            FinBudTheme(choix = choix, daltonien = reglages.daltonien) {
                AvecBase(graphe.base) {
                    CoquilleFinBud { destination, navigateur ->
                        Ecran(destination, navigateur, graphe.infos, graphe.reglages, graphe.langue)
                    }
                }
            }
        }
    }
}

/**
 * Ouvre la base au lancement, hors du fil de l'écran, puis affiche [contenu]. Si elle ne s'ouvre pas : écran
 * d'explication avec « Réessayer » (rien n'est effacé).
 */
@Composable
private fun AvecBase(
    service: ServiceBase,
    contenu: @Composable () -> Unit,
) {
    var essai by remember { mutableIntStateOf(0) }
    var etat by remember { mutableStateOf<EtatBase>(EtatBase.EnCours) }
    LaunchedEffect(essai) { etat = service.ouvrir() }
    when (val actuel = etat) {
        EtatBase.EnCours -> {
            EcranOuverture()
        }

        EtatBase.Prete -> {
            contenu()
        }

        // Code FinBud activé : l'écran de déverrouillage 6.3b arrive au lot 6. Au lot 5, le code ne peut pas encore
        // être activé depuis l'interface : cet état n'apparaît pas.
        is EtatBase.Verrouillee -> {
            EcranOuverture()
        }

        is EtatBase.Impossible -> {
            EcranBaseImpossible(actuel.probleme, onReessayer = {
                etat = EtatBase.EnCours
                essai++
            })
        }
    }
}

/** Les écrans qui ont déjà un contenu au lot 3 (Profil, Paramètres) ; les autres sont vides et titrés. */
@Composable
private fun Ecran(
    destination: Destination,
    navigateur: Navigateur,
    infos: InfosApplication,
    depot: DepotReglages,
    service: ServiceLangue,
) {
    when (destination) {
        Destination.PROFIL -> {
            EcranProfil(
                infos.version,
                onRetour = navigateur::retour,
                onLigne = { navigateur.ouvrir(destinationDe(it)) },
            )
        }

        Destination.PARAMETRES -> {
            val portee = rememberCoroutineScope()
            val reglages by depot.affichage.collectAsState(null)
            var langue by remember { mutableStateOf(service.actuelle()) }
            reglages?.let { actuels ->
                EcranParametres(
                    reglages = actuels,
                    langue = langue,
                    onTheme = { portee.launch { depot.choisirTheme(it) } },
                    onDaltonien = { portee.launch { depot.choisirDaltonien(it) } },
                    onLangue = {
                        langue = it
                        // Android recrée l'écran dans la nouvelle langue ; la pile (on reste sur 6.13) est gardée.
                        service.choisir(it)
                    },
                    onRetour = navigateur::retour,
                )
            }
        }

        else -> {
            EcranParDefaut(destination, navigateur)
        }
    }
}

/** Ligne du Profil → écran à ouvrir. */
internal fun destinationDe(ligne: LigneProfil): Destination =
    when (ligne) {
        LigneProfil.SECURITE -> Destination.SECURITE
        LigneProfil.ABONNEMENT -> Destination.ABONNEMENT
        LigneProfil.PARAMETRES -> Destination.PARAMETRES
        LigneProfil.PARAMETRES_AVANCES -> Destination.PARAMETRES_AVANCES
        LigneProfil.SAUVEGARDE -> Destination.SAUVEGARDE
        LigneProfil.AIDE -> Destination.AIDE
    }

/** Réglage enregistré → thème du design system. */
internal fun choixTheme(theme: Theme): ChoixTheme =
    when (theme) {
        Theme.CLAIR -> ChoixTheme.CLAIR
        Theme.SOMBRE -> ChoixTheme.SOMBRE
        Theme.AUTOMATIQUE -> ChoixTheme.AUTOMATIQUE
    }

/** Barres transparentes ; icônes sombres sur thème clair, claires sur thème sombre. */
internal fun styleBarres(sombre: Boolean): SystemBarStyle =
    if (sombre) {
        SystemBarStyle.dark(Color.TRANSPARENT)
    } else {
        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
    }
