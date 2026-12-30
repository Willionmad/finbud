package app.finbud.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import app.finbud.designsystem.jetons.CouleursFinBud
import app.finbud.designsystem.jetons.PalettesFinBud

/**
 * Choix du thème (US-PAR-09, V2_03 §5) : libellés d'interface « Clair · Sombre · Automatique » (A39).
 * Automatique, le défaut, suit le réglage d'Android.
 */
enum class ChoixTheme { CLAIR, SOMBRE, AUTOMATIQUE }

/** Le mode réellement affiché, une fois le choix « Automatique » résolu. */
data class ModeAffichage(
    val sombre: Boolean,
    val daltonien: Boolean,
)

/** Les 4 palettes : Clair, Sombre, et leur version daltonien (US-PAR-10, palette d'Okabe et Ito). */
fun palette(mode: ModeAffichage): CouleursFinBud =
    when {
        mode.sombre && mode.daltonien -> PalettesFinBud.sombreDaltonien
        mode.sombre -> PalettesFinBud.sombre
        mode.daltonien -> PalettesFinBud.clairDaltonien
        else -> PalettesFinBud.clair
    }

/** Résout « Automatique » avec le réglage du téléphone. */
fun resoudre(
    choix: ChoixTheme,
    systemeSombre: Boolean,
): Boolean =
    when (choix) {
        ChoixTheme.CLAIR -> false
        ChoixTheme.SOMBRE -> true
        ChoixTheme.AUTOMATIQUE -> systemeSombre
    }

private val LocalCouleurs = staticCompositionLocalOf { PalettesFinBud.clair }
private val LocalTypo = staticCompositionLocalOf<TypoFinBud?> { null }
private val LocalMode = staticCompositionLocalOf { ModeAffichage(sombre = false, daltonien = false) }

/**
 * Thème de FinBud : à poser une fois, autour de toute l'application.
 * Les composants lisent ensuite [FinBud.couleurs], [FinBud.typo] et [FinBud.mode].
 */
@Composable
fun FinBudTheme(
    choix: ChoixTheme = ChoixTheme.AUTOMATIQUE,
    daltonien: Boolean = false,
    content: @Composable () -> Unit,
) {
    val mode = ModeAffichage(sombre = resoudre(choix, isSystemInDarkTheme()), daltonien = daltonien)
    val couleurs = palette(mode)
    val typo = typoFinBud()
    CompositionLocalProvider(
        LocalCouleurs provides couleurs,
        LocalTypo provides typo,
        LocalMode provides mode,
    ) {
        // Material 3 sert seulement de socle (feuilles modales, champs) : il reçoit nos couleurs et notre police.
        MaterialTheme(colorScheme = schemaMaterial(couleurs, mode.sombre), typography = typo.material) {
            content()
        }
    }
}

/** Accès aux jetons du thème courant. */
object FinBud {
    val couleurs: CouleursFinBud
        @Composable @ReadOnlyComposable
        get() = LocalCouleurs.current

    val typo: TypoFinBud
        @Composable @ReadOnlyComposable
        get() = LocalTypo.current ?: error("FinBudTheme absent : entourer l'écran de FinBudTheme { … }")

    val mode: ModeAffichage
        @Composable @ReadOnlyComposable
        get() = LocalMode.current
}

private fun schemaMaterial(
    c: CouleursFinBud,
    sombre: Boolean,
): ColorScheme {
    val base = if (sombre) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = c.marque,
        onPrimary = c.surMarque,
        primaryContainer = c.marqueDouce,
        onPrimaryContainer = c.actif,
        background = c.fond,
        onBackground = c.texte,
        surface = c.surface,
        onSurface = c.texte,
        surfaceVariant = c.surface2,
        onSurfaceVariant = c.texte2,
        surfaceContainerLow = c.surface,
        surfaceContainer = c.surface,
        surfaceContainerHigh = c.surface,
        outline = c.contour,
        outlineVariant = c.bordure,
        error = c.erreur,
        onError = c.erreurFond,
        scrim = c.voile,
    )
}
