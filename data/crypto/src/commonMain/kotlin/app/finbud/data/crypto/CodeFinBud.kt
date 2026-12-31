package app.finbud.data.crypto

/**
 * Forme du code FinBud (V2_24 B.2) : 6 chiffres présélectionnés, 4 possibles.
 *
 * Le code circule en **octets** (chiffres ASCII), jamais en texte `String` : un tableau peut être effacé après
 * usage, un `String` reste en mémoire jusqu'à ce qu'Android le recycle (DA-008).
 */
object CodeFinBud {
    val LONGUEURS = setOf(4, 6)
    const val LONGUEUR_PAR_DEFAUT = 6

    /** Raison du refus si le code n'a pas la bonne forme, `null` sinon. */
    fun refus(code: ByteArray): String? =
        when {
            code.any { it !in '0'.code.toByte()..'9'.code.toByte() } -> "le code ne contient que des chiffres"
            code.size !in LONGUEURS -> "le code a 4 ou 6 chiffres"
            else -> null
        }

    /** Chiffres saisis → octets du code. L'appelant efface [chiffres] et le résultat après usage. */
    fun enOctets(chiffres: CharArray): ByteArray = ByteArray(chiffres.size) { chiffres[it].code.toByte() }
}
