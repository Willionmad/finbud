package app.finbud.data.crypto

/** Une enveloppe illisible : format inconnu, fichier coupé ou modifié. */
class EnveloppeIllisible(
    message: String,
) : Exception(message)

/**
 * La clé de la base « emballée » par une clé du Keystore, telle qu'elle est rangée dans un fichier (DA-027).
 *
 * Format version 1 (62 octets pour une clé de 32 octets) :
 * `[1 octet : version = 1][1 octet : taille du numéro unique = 12][numéro unique (IV), 12 octets]`
 * `[clé chiffrée par AES-256-GCM, puis son sceau de 16 octets]`.
 * - Le numéro unique est tiré au hasard à chaque emballage (jamais réutilisé avec la même clé).
 * - Le sceau détecte toute modification : une enveloppe touchée d'un seul bit est refusée à l'ouverture.
 * Le numéro de version permettra de changer de format sans perdre les enveloppes existantes.
 */
class EnveloppeCle(
    iv: ByteArray,
    chiffre: ByteArray,
) {
    private val ivInterne = iv.copyOf()
    private val chiffreInterne = chiffre.copyOf()

    init {
        require(iv.size == TAILLE_IV) { "Le numéro unique doit faire $TAILLE_IV octets." }
        require(chiffre.size > TAILLE_SCEAU) { "Enveloppe trop courte." }
    }

    /** Numéro unique (copie). */
    val iv: ByteArray get() = ivInterne.copyOf()

    /** Clé chiffrée suivie du sceau (copie). */
    val chiffre: ByteArray get() = chiffreInterne.copyOf()

    fun enOctets(): ByteArray = byteArrayOf(VERSION_1, TAILLE_IV.toByte()) + ivInterne + chiffreInterne

    companion object {
        const val VERSION_1: Byte = 1
        const val TAILLE_IV = 12
        const val TAILLE_SCEAU = 16
        private const val EN_TETE = 2

        /** Relit une enveloppe ; tout écart au format version 1 est refusé (jamais deviné). */
        fun depuisOctets(octets: ByteArray): EnveloppeCle {
            refus(octets)?.let { throw EnveloppeIllisible(it) }
            return EnveloppeCle(
                octets.copyOfRange(EN_TETE, EN_TETE + TAILLE_IV),
                octets.copyOfRange(EN_TETE + TAILLE_IV, octets.size),
            )
        }

        /** Raison du refus d'une enveloppe, ou null si elle respecte le format version 1. */
        private fun refus(octets: ByteArray): String? =
            when {
                octets.size < EN_TETE -> "Enveloppe vide ou coupée."
                octets[0] != VERSION_1 -> "Format d'enveloppe inconnu (version ${octets[0]})."
                octets[1].toInt() != TAILLE_IV -> "Enveloppe abîmée (taille du numéro unique)."
                octets.size <= EN_TETE + TAILLE_IV + TAILLE_SCEAU -> "Enveloppe coupée."
                else -> null
            }
    }
}
