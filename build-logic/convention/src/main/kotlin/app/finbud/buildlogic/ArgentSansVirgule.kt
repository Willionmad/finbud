package app.finbud.buildlogic

/**
 * Règle maison « l'argent n'utilise jamais de nombre à virgule » (V2_24 C.3).
 *
 * Dans les modules du noyau, tout nombre à virgule (`Double`, `Float`, `1.5`, `2f`, `1e3`, `toDouble()`…)
 * est refusé : un montant se calcule en centimes entiers, et toute division passe par un arrondi explicite.
 * Les commentaires et les textes entre guillemets sont ignorés.
 */
object ArgentSansVirgule {
    /** Une infraction : numéro de ligne (à partir de 1) et morceau de code fautif. */
    data class Infraction(
        val ligne: Int,
        val extrait: String,
    )

    private val INTERDITS =
        listOf(
            Regex("""\b(Double|Float|toDouble|toFloat|DoubleArray|FloatArray)\b"""),
            // Nombres à virgule : 1.5, .5 exclu (invalide en Kotlin), 1.5e3, 1e3, 2f, 2.0F
            Regex("""(?<![\w.])\d[\d_]*\.\d[\d_]*([eE][+-]?\d+)?[fF]?\b"""),
            Regex("""(?<![\w.])\d[\d_]*[eE][+-]?\d+[fF]?\b"""),
            Regex("""(?<![\w.])\d[\d_]*[fF]\b"""),
        )

    fun analyser(source: String): List<Infraction> {
        val code = effacerCommentairesEtTextes(source)
        return code.lines().flatMapIndexed { index, ligne ->
            INTERDITS.flatMap { regle -> regle.findAll(ligne).map { Infraction(index + 1, it.value) } }
        }
    }

    /**
     * Remplace commentaires et textes par des espaces, en gardant les retours à la ligne
     * (les numéros de ligne restent justes).
     */
    @Suppress("CyclomaticComplexMethod", "LoopWithTooManyJumpStatements")
    internal fun effacerCommentairesEtTextes(source: String): String {
        val sortie = StringBuilder(source.length)
        var i = 0
        fun blanc(c: Char) = if (c == '\n') '\n' else ' '
        while (i < source.length) {
            val c = source[i]
            val suivant = source.getOrNull(i + 1)
            when {
                c == '/' && suivant == '/' -> {
                    while (i < source.length && source[i] != '\n') {
                        sortie.append(' ')
                        i++
                    }
                }
                c == '/' && suivant == '*' -> {
                    val fin = source.indexOf("*/", i + 2).let { if (it < 0) source.length else it + 2 }
                    while (i < fin) sortie.append(blanc(source[i++]))
                }
                source.startsWith("\"\"\"", i) -> {
                    val fin = source.indexOf("\"\"\"", i + 3).let { if (it < 0) source.length else it + 3 }
                    while (i < fin) sortie.append(blanc(source[i++]))
                }
                c == '"' || c == '\'' -> {
                    sortie.append(' ')
                    i++
                    while (i < source.length && source[i] != c && source[i] != '\n') {
                        if (source[i] == '\\' && i + 1 < source.length) {
                            sortie.append(' ')
                            i++
                        }
                        sortie.append(' ')
                        i++
                    }
                    if (i < source.length && source[i] == c) {
                        sortie.append(' ')
                        i++
                    }
                }
                else -> {
                    sortie.append(c)
                    i++
                }
            }
        }
        return sortie.toString()
    }
}
