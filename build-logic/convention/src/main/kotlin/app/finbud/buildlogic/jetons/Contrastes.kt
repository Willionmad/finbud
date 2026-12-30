package app.finbud.buildlogic.jetons

import java.util.Locale

/**
 * Contrôle des contrastes (V2_03 §2 point 4 ; US-TRV-04) : chaque couple déclaré dans le fichier des jetons
 * est mesuré dans les 4 modes. Texte : 4,5:1 minimum ; éléments graphiques : 3:1.
 */
object Contrastes {
    /** Une mesure : le couple, le mode, le rapport obtenu. */
    data class Mesure(
        val exigence: ExigenceContraste,
        val mode: Mode,
        val devant: Couleur,
        val derriere: Couleur,
        val rapport: Double,
    ) {
        val conforme: Boolean get() = rapport >= exigence.minimum

        fun enTexte(): String =
            "%-7s %-16s %-18s sur %-18s %s %s:1 (minimum %s:1) — %s".format(
                Locale.ROOT,
                if (conforme) "OK" else "ÉCHEC",
                mode.nom,
                "${exigence.devant} $devant",
                "${exigence.derriere} $derriere",
                if (conforme) "≥" else "<",
                deuxDecimales(rapport),
                deuxDecimales(exigence.minimum),
                exigence.usage,
            )
    }

    fun mesurer(jetons: Jetons): List<Mesure> =
        jetons.contrastes.flatMap { exigence ->
            Mode.entries.map { mode ->
                val devant = jetons.couleur(exigence.devant).dans(mode)
                val derriere = jetons.couleur(exigence.derriere).dans(mode)
                if (!devant.opaque || !derriere.opaque) {
                    throw ErreurJetons("contraste « ${exigence.usage} » : une couleur transparente ne se mesure pas")
                }
                Mesure(exigence, mode, devant, derriere, Couleur.contraste(devant, derriere))
            }
        }

    /** Rapport lisible : une ligne par couple et par mode, les échecs d'abord. */
    fun rapport(mesures: List<Mesure>): String {
        val echecs = mesures.count { !it.conforme }
        val entete =
            if (echecs == 0) {
                "VERT : ${mesures.size} contrastes mesurés dans les 4 modes, tous conformes (WCAG AA)."
            } else {
                "ROUGE : $echecs contraste(s) insuffisant(s) sur ${mesures.size}."
            }
        return (listOf(entete, "") + mesures.sortedBy { it.conforme }.map { it.enTexte() }).joinToString("\n", postfix = "\n")
    }

    /** Tronqué (jamais arrondi vers le haut) : 4,497 s'affiche 4,49, pas 4,50 qui ferait croire à un succès. */
    private fun deuxDecimales(valeur: Double): String =
        String.format(Locale.FRANCE, "%.2f", kotlin.math.floor(valeur * CENT) / CENT)

    private const val CENT = 100.0
}
