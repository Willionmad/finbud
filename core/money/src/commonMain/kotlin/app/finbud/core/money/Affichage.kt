package app.finbud.core.money

/** Espace fine insécable : sépare les milliers en français (1 544,86 €). */
const val ESPACE_MILLIERS = '\u202F'

/** Espace insécable : colle le symbole € au nombre (jamais coupé en fin de ligne). */
const val ESPACE_EURO = '\u00A0'

private const val TAILLE_GROUPE = 3
private const val CHIFFRES_CENTIMES = 2

/**
 * Montant en texte français, **toujours 2 chiffres après la virgule** (V2_24 C.3).
 *
 * Exemple : 154 486 centimes → « 1 544,86 € ». L'anglais arrivera avec les langues (lot 3).
 */
fun Montant.enTexteFrancais(): String {
    val negatif = centimes < 0
    // Long.MIN_VALUE n'a pas d'opposé : refusé proprement par CalculVerifie.
    val absolu = if (negatif) CalculVerifie.opposer(centimes) else centimes
    val euros = absolu / Montant.CENTIMES_PAR_EURO
    val resteCentimes = absolu % Montant.CENTIMES_PAR_EURO
    val signe = if (negatif) "-" else ""
    val texteCentimes = resteCentimes.toString().padStart(CHIFFRES_CENTIMES, '0')
    return "$signe${grouperMilliers(euros)},$texteCentimes$ESPACE_EURO€"
}

/** Groupes de 3 chiffres en partant de la droite : 1544 → « 1 544 ». */
private fun grouperMilliers(nombre: Long): String =
    nombre
        .toString()
        .reversed()
        .chunked(TAILLE_GROUPE)
        .joinToString(ESPACE_MILLIERS.toString())
        .reversed()
