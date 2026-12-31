package app.finbud.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.finbud.designsystem.theme.ChoixTheme
import app.finbud.designsystem.theme.FinBud
import app.finbud.designsystem.theme.FinBudTheme
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File

/**
 * Une combinaison à capturer : mode (Clair, Sombre, daltonien ou non), largeur d'écran, taille du texte
 * choisie dans les réglages d'Android (×1 à ×2).
 */
data class ConfigCapture(
    val sombre: Boolean,
    val daltonien: Boolean,
    val largeurDp: Int,
    val echelleTexte: Float,
) {
    val nom: String
        get() {
            val mode = (if (sombre) "sombre" else "clair") + (if (daltonien) "-daltonien" else "")
            val echelle = "x" + echelleTexte.toString().removeSuffix(".0").replace('.', '_')
            return "$mode-${largeurDp}dp-$echelle"
        }

    companion object {
        /** 4 modes × 2 largeurs (360 et 412 dp) × 3 tailles de texte (×1, ×1,5, ×2) = 24 captures par planche. */
        val TOUTES: List<ConfigCapture> =
            listOf(false, true).flatMap { sombre ->
                listOf(false, true).flatMap { daltonien ->
                    listOf(360, 412).flatMap { largeur ->
                        listOf(1f, 1.5f, 2f).map { ConfigCapture(sombre, daltonien, largeur, it) }
                    }
                }
            }
    }
}

private const val ETIQUETTE_PLANCHE = "planche"

/** Tolérance de comparaison : 0,1 % des pixels (petites différences de lissage entre Windows et Linux). */
private val OPTIONS =
    RoborazziOptions(
        compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.001f),
        recordOptions = RoborazziOptions.RecordOptions(resizeScale = 0.5),
    )

/** Dossier des références, gardé dans Git (fixé par la règle de construction « finbud.designsystem »). */
private val DOSSIER: File =
    File(System.getProperty("finbud.captures.dossier") ?: error("lancer les captures par Gradle"))

/**
 * Affiche [contenu] dans chacune des 24 combinaisons et la compare à sa référence
 * (`captures-de-reference/<planche>/<combinaison>.png`).
 */
fun ComposeContentTestRule.capturerPlanche(
    planche: String,
    configs: List<ConfigCapture> = ConfigCapture.TOUTES,
    contenu: @Composable () -> Unit,
) {
    var config by mutableStateOf(configs.first())
    setContent {
        val c = config
        val densite = LocalDensity.current.density
        CompositionLocalProvider(LocalDensity provides Density(densite, c.echelleTexte)) {
            FinBudTheme(choix = if (c.sombre) ChoixTheme.SOMBRE else ChoixTheme.CLAIR, daltonien = c.daltonien) {
                Box(
                    Modifier
                        .testTag(ETIQUETTE_PLANCHE)
                        .width(c.largeurDp.dp)
                        .background(FinBud.couleurs.fond)
                        .padding(16.dp),
                ) { contenu() }
            }
        }
    }
    configs.forEach { c ->
        config = c
        waitForIdle()
        onNodeWithTag(ETIQUETTE_PLANCHE).captureRoboImage(File(DOSSIER, "$planche/${c.nom}.png").path, OPTIONS)
    }
}

/**
 * Combinaisons pour un écran entier (moins nombreuses que pour une planche, pour garder un dépôt léger) :
 * clair et sombre à 412 dp, puis les cas difficiles (360 dp, daltonien, texte ×1,5 et ×2).
 */
val CONFIGS_ECRAN: List<ConfigCapture> =
    listOf(
        ConfigCapture(sombre = false, daltonien = false, largeurDp = 412, echelleTexte = 1f),
        ConfigCapture(sombre = true, daltonien = false, largeurDp = 412, echelleTexte = 1f),
        ConfigCapture(sombre = false, daltonien = true, largeurDp = 360, echelleTexte = 1.5f),
        ConfigCapture(sombre = true, daltonien = true, largeurDp = 360, echelleTexte = 2f),
    )

/** Hauteur d'écran simulée pour un écran entier (Pixel courant, en dp). */
const val HAUTEUR_ECRAN_DP = 860

/**
 * Affiche un écran entier ([contenu] remplit un téléphone de [largeur]×[HAUTEUR_ECRAN_DP] dp) dans chaque
 * combinaison et le compare à `captures-de-reference/<nom>/<combinaison>.png`. [avant] agit une fois sur l'écran
 * (ouvrir un menu…) avant les captures.
 */
fun ComposeContentTestRule.capturerEcran(
    nom: String,
    configs: List<ConfigCapture> = CONFIGS_ECRAN,
    avant: ComposeContentTestRule.() -> Unit = {},
    contenu: @Composable () -> Unit,
) {
    var config by mutableStateOf(configs.first())
    setContent {
        val c = config
        val densite = LocalDensity.current.density
        CompositionLocalProvider(LocalDensity provides Density(densite, c.echelleTexte)) {
            FinBudTheme(choix = if (c.sombre) ChoixTheme.SOMBRE else ChoixTheme.CLAIR, daltonien = c.daltonien) {
                Box(
                    Modifier
                        .testTag(ETIQUETTE_PLANCHE)
                        .size(c.largeurDp.dp, HAUTEUR_ECRAN_DP.dp)
                        .background(FinBud.couleurs.fond),
                ) { contenu() }
            }
        }
    }
    avant()
    configs.forEach { c ->
        config = c
        waitForIdle()
        onNodeWithTag(ETIQUETTE_PLANCHE).captureRoboImage(File(DOSSIER, "$nom/${c.nom}.png").path, OPTIONS)
    }
}
