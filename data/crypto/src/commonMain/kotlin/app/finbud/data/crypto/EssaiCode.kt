package app.finbud.data.crypto

import kotlin.time.Duration

/** Résultat d'un essai de code, vu par le trousseau (la clé de la base n'en sort que si le code est juste). */
sealed interface EssaiCode {
    class Ouvert(
        val cleBase: ByteArray,
    ) : EssaiCode

    data class MauvaisCode(
        val echecs: Int,
        val attente: Duration,
    ) : EssaiCode

    data class Attendre(
        val restante: Duration,
    ) : EssaiCode

    data class Illisible(
        val raison: String,
    ) : EssaiCode
}
