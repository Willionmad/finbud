package app.finbud

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.finbud.core.money.Montant
import app.finbud.core.money.enTexteFrancais

/**
 * Écran PROVISOIRE du lot 1 : prouve que la chaîne complète fonctionne (modules, injection, textes en
 * français et en anglais, montant en centimes). Il sera remplacé par la vraie navigation au lot 3.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val infos = (application as FinBudApplication).graphe.infos
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    EcranProvisoire(infos)
                }
            }
        }
    }
}

@Composable
private fun EcranProvisoire(infos: InfosApplication) {
    Column(
        modifier = Modifier.safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.accueil_provisoire_titre), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(R.string.accueil_provisoire_detail))
        Text(stringResource(R.string.accueil_provisoire_exemple, Montant(EXEMPLE_CENTIMES).enTexteFrancais()))
        Text(stringResource(R.string.accueil_provisoire_version, infos.version))
    }
}

/** 1 544,86 € : l'exemple de reste à vivre du journal (A6). */
private const val EXEMPLE_CENTIMES = 154_486L
