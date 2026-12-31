package app.finbud.data.crypto

/** Taille de la clé de la base : 256 bits (V2_24 B.2), tirée au hasard, jamais affichée ni dérivée du code. */
const val TAILLE_CLE_BASE = 32

/** La clé de la base ne peut pas être ouverte : enveloppe abîmée, clé du Keystore disparue… */
class CleIllisible(
    message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/** Le téléphone ne sait pas protéger la clé par son matériel (clé seulement logicielle) : refusé (DA-002). */
class CleNonProtegee(
    message: String,
) : Exception(message)

/**
 * Le trousseau du niveau Appareil (V2_24 B.2) : il garde la clé de la base, emballée par une clé du Keystore
 * utilisable seulement téléphone déverrouillé. La clé de la base n'est jamais écrite en clair sur le disque.
 */
interface TrousseauAppareil {
    /** Vrai si une clé de base a déjà été rangée (l'enveloppe existe). */
    fun cleExiste(): Boolean

    /** Tire une nouvelle clé de base et la range. Refusé s'il en existe déjà une (elle ne serait plus lisible). */
    fun creerCleDeBase(): ByteArray

    /** Ouvre l'enveloppe et rend la clé de la base. */
    fun ouvrirCleDeBase(): ByteArray

    /**
     * Crypto-effacement : la clé du Keystore est détruite, puis l'enveloppe. Tout ce que la clé de base
     * chiffrait devient définitivement illisible.
     */
    fun effacer()
}
