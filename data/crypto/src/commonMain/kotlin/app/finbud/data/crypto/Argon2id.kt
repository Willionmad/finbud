package app.finbud.data.crypto

/**
 * Réglages d'Argon2id (DA-007) : le code FinBud est transformé en clé par un calcul volontairement LENT et
 * GOURMAND EN MÉMOIRE (≈ 1 s et 64 Mio sur le Pixel) : chaque essai d'un pirate coûte autant qu'un vrai
 * déverrouillage.
 *
 * @property memoireKio mémoire utilisée, en Kio (65 536 Kio = 64 Mio)
 * @property iterations nombre de passages sur la mémoire (« t »)
 * @property parallelisme nombre de « voies » (« p ») ; 1 sur téléphone
 */
data class ReglagesArgon2id(
    val memoireKio: Int,
    val iterations: Int,
    val parallelisme: Int = 1,
) {
    /**
     * Raison du refus si ces réglages ne sont pas acceptables, `null` s'ils le sont. Sert aussi à la LECTURE
     * d'une enveloppe : des réglages affaiblis, ou démesurés pour faire planter le téléphone, sont refusés
     * avant tout calcul.
     */
    fun refus(): String? =
        when {
            memoireKio < MINIMUM_OWASP.memoireKio -> "mémoire $memoireKio Kio sous le minimum OWASP (19 Mio)"
            memoireKio > MEMOIRE_MAX_KIO -> "mémoire $memoireKio Kio au-dessus du plafond (256 Mio)"
            iterations < MINIMUM_OWASP.iterations -> "itérations $iterations sous le minimum OWASP (2)"
            iterations > ITERATIONS_MAX -> "itérations $iterations au-dessus du plafond ($ITERATIONS_MAX)"
            parallelisme !in 1..PARALLELISME_MAX -> "parallélisme $parallelisme hors de 1..$PARALLELISME_MAX"
            else -> null
        }

    companion object {
        /** Minimum recommandé par l'OWASP pour Argon2id (19 Mio, t=2, p=1). */
        val MINIMUM_OWASP = ReglagesArgon2id(memoireKio = 19 * 1024, iterations = 2)

        /** Réglages de FinBud (DA-007) : 64 Mio, t=3, p=1 — 924 ms mesurées sur le Pixel 10 Pro. */
        val FINBUD = ReglagesArgon2id(memoireKio = 64 * 1024, iterations = 3)

        /** Plafonds de sécurité à la lecture (anti « bombe mémoire »). */
        const val MEMOIRE_MAX_KIO = 256 * 1024
        const val ITERATIONS_MAX = 10
        const val PARALLELISME_MAX = 4

        /** Taille minimale du sel : 16 octets (128 bits, RFC 9106). */
        const val TAILLE_SEL_MIN = 16
    }
}

/** Fabrique une clé à partir d'un secret (le code) et d'un sel. Remplaçable dans les tests (V2_24 B.8). */
fun interface DerivationCode {
    /**
     * @param secret octets du code (effacés par l'appelant après usage)
     * @param sel valeur aléatoire propre à chaque enveloppe, ≥ 16 octets, non secrète
     * @return clé de 32 octets
     * @throws IllegalArgumentException si les réglages ou le sel ne sont pas acceptables
     */
    fun deriver(
        secret: ByteArray,
        sel: ByteArray,
        reglages: ReglagesArgon2id,
    ): ByteArray
}
