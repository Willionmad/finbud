package app.finbud

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.finbud.core.money.Montant
import app.finbud.core.money.enTexteFrancais
import app.finbud.designsystem.composants.BandeauResteAVivre
import app.finbud.designsystem.composants.ZoneSante
import app.finbud.designsystem.theme.ChoixTheme
import app.finbud.designsystem.theme.FinBud
import app.finbud.designsystem.theme.FinBudTheme
import app.finbud.designsystem.theme.resoudre

/**
 * Écran PROVISOIRE (lots 1 et 2) : prouve que la chaîne complète fonctionne (modules, injection, textes en
 * français et en anglais, montant en centimes, thème FinBud, police Inter). Remplacé par la vraie navigation au lot 3.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val infos = (application as FinBudApplication).graphe.infos
        setContent {
            // Lot 2 : l'application suit le réglage d'Android ; le choix enregistré (US-PAR-09) arrive au lot 3.
            val choix = ChoixTheme.AUTOMATIQUE
            val sombre = resoudre(choix, isSystemInDarkTheme())
            // Icônes de la barre d'état (heure, batterie) accordées au thème AFFICHÉ, pas seulement au téléphone :
            // corrige l'heure blanche sur fond clair vue au lot 1.
            DisposableEffect(sombre) {
                enableEdgeToEdge(statusBarStyle = styleBarres(sombre), navigationBarStyle = styleBarres(sombre))
                onDispose { }
            }
            FinBudTheme(choix = choix) {
                EcranProvisoire(infos)
            }
        }
    }
}

/** Barres transparentes ; icônes sombres sur thème clair, claires sur thème sombre. */
internal fun styleBarres(sombre: Boolean): SystemBarStyle =
    if (sombre) {
        SystemBarStyle.dark(Color.TRANSPARENT)
    } else {
        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
    }

@Composable
private fun EcranProvisoire(infos: InfosApplication) {
    val c = FinBud.couleurs
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(c.fond)
                .verticalScroll(rememberScrollState())
                .safeDrawingPadding()
                .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.accueil_provisoire_titre), style = FinBud.typo.titreCompte, color = c.texte)
        Text(stringResource(R.string.accueil_provisoire_detail), style = FinBud.typo.corps, color = c.texte2)
        BandeauResteAVivre(
            Montant(EXEMPLE_CENTIMES),
            ZoneSante.SEREINE,
            EXEMPLE_POURCENTAGE,
            masque = false,
        )
        Text(
            stringResource(R.string.accueil_provisoire_exemple, Montant(EXEMPLE_CENTIMES).enTexteFrancais()),
            style = FinBud.typo.corps,
            color = c.texte,
        )
        Text(
            stringResource(R.string.accueil_provisoire_version, infos.version),
            style = FinBud.typo.meta,
            color = c.texte2,
        )
    }
}

/** 1 544,86 € : l'exemple de reste à vivre du journal (A6). */
private const val EXEMPLE_CENTIMES = 154_486L

/** 45 % du budget restant : zone Sereine (maquette D1). */
private const val EXEMPLE_POURCENTAGE = 45
