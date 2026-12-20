package app.finbud.buildlogic

/**
 * Règle des couches de FinBud (V2_24 C.1) : qui a le droit de dépendre de qui.
 *
 * - Noyau (`:core:…`) : règles pures. Ne dépend que d'autres modules du noyau.
 * - Données (`:data:…`) : base, clés, serveur. Dépend du noyau et d'autres modules de données.
 * - Design system (`:designsystem`) : composants visuels. Dépend seulement de `:core:money` et `:core:time`
 *   (affichage des montants et des dates).
 * - Rubriques (`:feature:…`) : écrans. Dépendent du noyau et du design system ;
 *   JAMAIS des données (un écran ne lit pas la base directement) ni d'une autre rubrique.
 * - Coque Android (`:app-android`) : assemble tout, peut dépendre de tout.
 *
 * Toute autre dépendance fait échouer la construction : une erreur d'architecture ne compile pas.
 */
object CouchesFinBud {
    private val DESIGN_SYSTEM_AUTORISES = setOf(":core:money", ":core:time")

    /** Renvoie `null` si la dépendance est permise, sinon la raison du refus (en français). */
    fun refus(
        source: String,
        cible: String,
    ): String? {
        if (source == cible) return null
        val autorise =
            when {
                source == ":app-android" -> true
                source.startsWith(":core:") -> cible.startsWith(":core:")
                source.startsWith(":data:") -> cible.startsWith(":core:") || cible.startsWith(":data:")
                source == ":designsystem" -> cible in DESIGN_SYSTEM_AUTORISES
                source.startsWith(":feature:") -> cible.startsWith(":core:") || cible == ":designsystem"
                else -> false
            }
        return if (autorise) null else "Le module $source n'a pas le droit de dépendre de $cible (V2_24 C.1)."
    }
}
