package app.finbud.designsystem.composants

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.finbud.designsystem.jetons.TaillesFinBud

/**
 * Icônes de FinBud (V2_03 §4.4) : trait de 1,8, bouts arrondis, dessinées sur une grille de 24 ;
 * jamais d'émoji. Dessins propres à FinBud (aucune bibliothèque d'icônes).
 */
object IconesFinBud {
    val retour = icone("retour", "M15 5l-7 7 7 7")
    val menu = icone("menu", "M4 7h16M4 12h16M4 17h16")
    val fermer = icone("fermer", "M6 6l12 12M18 6L6 18")
    val chevronBas = icone("chevronBas", "M6 9l6 6 6-6")
    val chevronDroite = icone("chevronDroite", "M9 5l7 7-7 7")
    val plus = icone("plus", "M12 5v14M5 12h14")
    val coche = icone("coche", "M5 12.5l4.5 4.5L19 7")
    val cloche = icone("cloche", "M5 17h14l-1.6-2.2V10.5a5.4 5.4 0 0 0-10.8 0v4.3z", "M10 20.5a2.2 2.2 0 0 0 4 0")
    val oeil =
        icone(
            "oeil",
            "M2.5 12C5 7.5 8.3 5.5 12 5.5s7 2 9.5 6.5c-2.5 4.5-5.8 6.5-9.5 6.5S5 16.5 2.5 12z",
            "M15 12a3 3 0 1 1-6 0a3 3 0 1 1 6 0z",
        )
    val oeilBarre =
        icone(
            "oeilBarre",
            "M2.5 12C5 7.5 8.3 5.5 12 5.5s7 2 9.5 6.5c-2.5 4.5-5.8 6.5-9.5 6.5S5 16.5 2.5 12z",
            "M15 12a3 3 0 1 1-6 0a3 3 0 1 1 6 0z",
            "M4 4l16 16",
        )
    val scan =
        icone(
            "scan",
            "M4 8V6a2 2 0 0 1 2-2h2",
            "M16 4h2a2 2 0 0 1 2 2v2",
            "M20 16v2a2 2 0 0 1-2 2h-2",
            "M8 20H6a2 2 0 0 1-2-2v-2",
            "M8 12h8",
        )
    val accueil = icone("accueil", "M4 10.5L12 4l8 6.5V19a1 1 0 0 1-1 1h-4.5v-5.5h-5V20H5a1 1 0 0 1-1-1z")
    val projets =
        icone(
            "projets",
            "M20.5 12a8.5 8.5 0 1 1-17 0a8.5 8.5 0 1 1 17 0z",
            "M16.5 12a4.5 4.5 0 1 1-9 0a4.5 4.5 0 1 1 9 0z",
            "M12 11.2v1.6",
        )
    val stats = icone("stats", "M4 4v16h16", "M8.5 16v-4", "M13 16V9", "M17.5 16v-6")
    val profil = icone("profil", "M15.75 8.25a3.75 3.75 0 1 1-7.5 0a3.75 3.75 0 1 1 7.5 0z", "M5 20a7 7 0 0 1 14 0")
    val personnes =
        icone(
            "personnes",
            "M12 8a3 3 0 1 1-6 0a3 3 0 1 1 6 0z",
            "M3.5 19a5.5 5.5 0 0 1 11 0",
            "M15.5 5.3a2.7 2.7 0 0 1 0 5.4",
            "M17.5 14a5 5 0 0 1 3 5",
        )
    val cadenas = icone("cadenas", "M6.5 11h11v8.5h-11z", "M9 11V8a3 3 0 0 1 6 0v3")
    val empreinte =
        icone(
            "empreinte",
            "M5 13.5V12a7 7 0 0 1 11.2-5.6",
            "M18.6 9.5A7 7 0 0 1 19 12v1.5",
            "M8.5 18.5A9 9 0 0 1 8 15.5V12a4 4 0 0 1 8 0v3",
            "M12 12v3.5a8 8 0 0 0 1.6 4.5",
            "M16 18.4a12 12 0 0 0 .4-1.9",
        )
    val effacer =
        icone(
            "effacer",
            "M9 6h10a1.5 1.5 0 0 1 1.5 1.5v9A1.5 1.5 0 0 1 19 18H9l-5.5-6z",
            "M11.5 9.5l5 5",
            "M16.5 9.5l-5 5",
        )
    val triangleAlerte = icone("triangleAlerte", "M12 4L21 19.5H3z", "M12 10v4", "M12 16.9v.1")
    val cercleMoins = icone("cercleMoins", "M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0z", "M8 12h8")
    val cercleCoche = icone("cercleCoche", "M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0z", "M8 12.2l2.8 2.8L16 9.5")
    val chat =
        icone(
            "chat",
            "M5 9.5V4.5l3.5 2.5h7L19 4.5v5c0 4.7-3.1 8.5-7 8.5s-7-3.8-7-8.5z",
            "M9.5 11v.1",
            "M14.5 11v.1",
        )

    private fun icone(
        nom: String,
        vararg chemins: String,
    ): ImageVector =
        ImageVector
            .Builder(
                name = nom,
                defaultWidth = TAILLE_GRILLE.dp,
                defaultHeight = TAILLE_GRILLE.dp,
                viewportWidth = TAILLE_GRILLE,
                viewportHeight = TAILLE_GRILLE,
            ).apply {
                chemins.forEach {
                    addPath(
                        pathData = addPathNodes(it),
                        stroke = SolidColor(Color.Black),
                        strokeLineWidth = TRAIT,
                        strokeLineCap = StrokeCap.Round,
                        strokeLineJoin = StrokeJoin.Round,
                    )
                }
            }.build()

    private const val TAILLE_GRILLE = 24f
    private const val TRAIT = 1.8f
}

/** Une icône décorative (sans description) ou porteuse de sens (avec description lue par TalkBack). */
@Composable
fun IconeFinBud(
    icone: ImageVector,
    description: String?,
    couleur: Color,
    modifier: Modifier = Modifier,
    taille: Dp = TaillesFinBud.icone,
) {
    Icon(imageVector = icone, contentDescription = description, tint = couleur, modifier = modifier.size(taille))
}
