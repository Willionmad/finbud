package app.finbud.data.crypto

import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters

/**
 * Argon2id calculé par BouncyCastle 1.87 (Java pur : même code sur le PC et sur Android, DA-007). Seul le
 * générateur Argon2 est utilisé ; R8 retire le reste de la bibliothèque dans la version publiée.
 */
object Argon2idBouncyCastle : DerivationCode {
    private const val TAILLE_CLE = 32

    override fun deriver(
        secret: ByteArray,
        sel: ByteArray,
        reglages: ReglagesArgon2id,
    ): ByteArray {
        reglages.refus()?.let { throw IllegalArgumentException("Réglages Argon2id refusés : $it") }
        require(sel.size >= ReglagesArgon2id.TAILLE_SEL_MIN) { "Sel trop court : ${sel.size} octets (16 minimum)." }
        return calculer(secret, sel, reglages.memoireKio, reglages.iterations, reglages.parallelisme, TAILLE_CLE)
    }

    /**
     * Calcul brut, SANS les garde-fous de [deriver]. Réservé aux tests qui rejouent les exemples officiels
     * (RFC 9106), dont les réglages sont volontairement minuscules.
     */
    @Suppress("LongParameterList") // les paramètres exacts de l'algorithme, tels que dans la RFC 9106
    internal fun calculer(
        secret: ByteArray,
        sel: ByteArray,
        memoireKio: Int,
        iterations: Int,
        parallelisme: Int,
        tailleCle: Int,
        cleSecrete: ByteArray? = null,
        donneeAssociee: ByteArray? = null,
    ): ByteArray {
        val parametres =
            Argon2Parameters
                .Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withSalt(sel)
                .withMemoryAsKB(memoireKio)
                .withIterations(iterations)
                .withParallelism(parallelisme)
                .apply {
                    cleSecrete?.let { withSecret(it) }
                    donneeAssociee?.let { withAdditional(it) }
                }.build()
        val cle = ByteArray(tailleCle)
        Argon2BytesGenerator().apply { init(parametres) }.generateBytes(secret, cle)
        return cle
    }
}
