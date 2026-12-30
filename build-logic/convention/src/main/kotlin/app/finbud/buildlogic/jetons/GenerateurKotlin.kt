package app.finbud.buildlogic.jetons

/**
 * Transforme les jetons en code Kotlin pour Compose (V2_24 C.8 : « fichier source unique → code généré »).
 * Le code produit n'est jamais modifié à la main : il est refait à chaque construction.
 */
object GenerateurKotlin {
    const val PAQUET = "app.finbud.designsystem.jetons"
    const val FICHIER = "JetonsFinBud.kt"

    fun generer(jetons: Jetons): String =
        buildString {
            appendLine("// FICHIER FABRIQUÉ par la tâche « genererJetons » à partir de designsystem/jetons/jetons-finbud.json.")
            appendLine("// Ne pas le modifier à la main : changer le fichier JSON (V2_24 C.8, DA-021).")
            appendLine("package $PAQUET")
            appendLine()
            appendLine("import androidx.compose.runtime.Immutable")
            appendLine("import androidx.compose.ui.graphics.Color")
            appendLine("import androidx.compose.ui.text.font.FontWeight")
            appendLine("import androidx.compose.ui.unit.Dp")
            appendLine("import androidx.compose.ui.unit.TextUnit")
            appendLine("import androidx.compose.ui.unit.dp")
            appendLine("import androidx.compose.ui.unit.sp")
            appendLine()
            couleurs(jetons)
            textes(jetons)
            mesures("RayonsFinBud", "Rayons des coins (V2_03 §4.4).", jetons.rayons)
            mesures("TaillesFinBud", "Tailles fixes : cibles tactiles, boutons, cadres (V2_03 §2, §7).", jetons.tailles)
        }

    private fun StringBuilder.couleurs(jetons: Jetons) {
        appendLine("/** Les couleurs d'un mode de FinBud (Clair, Sombre, et leur version daltonien). */")
        appendLine("@Immutable")
        appendLine("data class CouleursFinBud(")
        jetons.couleurs.forEach {
            appendLine("    /** ${commentaire(it.role)} */")
            appendLine("    val ${it.nom}: Color,")
        }
        appendLine(")")
        appendLine()
        appendLine("/** Les 4 palettes (V2_03 §4.1 et §4.3). */")
        appendLine("object PalettesFinBud {")
        Mode.entries.forEach { mode ->
            val nom = mode.nom.replaceFirstChar { it.lowercase() }
            appendLine("    val $nom: CouleursFinBud =")
            appendLine("        CouleursFinBud(")
            jetons.couleurs.forEach { appendLine("            ${it.nom} = ${it.dans(mode).enKotlin()},") }
            appendLine("        )")
            appendLine()
        }
        appendLine("}")
        appendLine()
    }

    private fun StringBuilder.textes(jetons: Jetons) {
        appendLine("/** Taille, graisse et interligne d'un texte ; la police Inter est ajoutée par le thème. */")
        appendLine("@Immutable")
        appendLine("data class StyleTexteJeton(")
        appendLine("    val taille: TextUnit,")
        appendLine("    val graisse: FontWeight,")
        appendLine("    val interligne: TextUnit,")
        appendLine(")")
        appendLine()
        appendLine("/** Échelle des textes (V2_03 §4.4). */")
        appendLine("object TextesFinBud {")
        jetons.textes.forEach {
            appendLine("    /** ${commentaire(it.role)} */")
            appendLine("    val ${it.nom}: StyleTexteJeton = StyleTexteJeton(${it.taille}.sp, FontWeight(${it.graisse}), ${it.interligne}.sp)")
        }
        appendLine("}")
        appendLine()
    }

    private fun StringBuilder.mesures(
        objet: String,
        description: String,
        mesures: List<Mesure>,
    ) {
        appendLine("/** $description */")
        appendLine("object $objet {")
        mesures.forEach {
            appendLine("    /** ${commentaire(it.role)} */")
            appendLine("    val ${it.nom}: Dp = ${it.valeur}.dp")
        }
        appendLine("}")
        appendLine()
    }

    /** Un rôle ne doit pas pouvoir fermer le commentaire Kotlin. */
    private fun commentaire(texte: String): String = texte.replace("*/", "* /").replace("\n", " ")
}
