package app.finbud.data.crypto

import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.DelicateCryptographyApi
import dev.whyoleg.cryptography.algorithms.AES
import dev.whyoleg.cryptography.random.CryptographyRandom

/**
 * Enveloppe « intérieure » du niveau Coffre (DA-008, format version 1, DA-029) : la clé de la base chiffrée
 * (AES-256-GCM) par une clé tirée du code avec Argon2id.
 *
 * Format : `[version 1][mémoire Kio, 4 octets][itérations 1][parallélisme 1][sel 16][numéro unique 12]`
 * `[clé chiffrée 32 + sceau 16]` = 83 octets. L'en-tête (version, réglages, sel) est lisible mais **scellé** avec
 * la clé (donnée associée de GCM) : le modifier rend l'enveloppe inutilisable.
 *
 * Elle n'est JAMAIS écrite telle quelle sur le disque : le téléphone l'emballe encore dans une clé du Keystore.
 * Sans le téléphone, impossible d'essayer les codes.
 */
object EnveloppeCode {
    const val VERSION: Byte = 1
    private const val TAILLE_SEL = 16
    private const val TAILLE_IV = 12
    private const val TAILLE_CLE = 32
    private const val TAILLE_SCEAU = 16
    private const val TAILLE_ENTETE = 1 + 4 + 1 + 1 + TAILLE_SEL
    const val TAILLE = TAILLE_ENTETE + TAILLE_IV + TAILLE_CLE + TAILLE_SCEAU

    /** Résultat de l'ouverture avec un code. */
    sealed interface Ouverture {
        class Ouverte(
            val cleBase: ByteArray,
        ) : Ouverture

        data object MauvaisCode : Ouverture

        class Illisible(
            val raison: String,
        ) : Ouverture
    }

    fun sceller(
        code: ByteArray,
        cleBase: ByteArray,
        reglages: ReglagesArgon2id,
        derivation: DerivationCode,
    ): ByteArray {
        require(cleBase.size == TAILLE_CLE) { "Clé de base de 32 octets attendue." }
        reglages.refus()?.let { throw IllegalArgumentException("Réglages Argon2id refusés : $it") }
        val sel = CryptographyRandom.nextBytes(TAILLE_SEL)
        val iv = CryptographyRandom.nextBytes(TAILLE_IV)
        val entete = entete(reglages, sel)
        val cleCode = derivation.deriver(code, sel, reglages)
        try {
            return entete + iv + chiffrer(cleCode, iv, cleBase, entete)
        } finally {
            cleCode.fill(0) // la clé tirée du code ne reste pas en mémoire
        }
    }

    @Suppress("TooGenericExceptionCaught") // toute panne du déchiffrement autre qu'un sceau faux → Illisible
    fun ouvrir(
        code: ByteArray,
        octets: ByteArray,
        derivation: DerivationCode,
    ): Ouverture {
        val reglages = lireReglages(octets)
        val refus = refusDeForme(octets) ?: reglages.refus()?.let { "réglages refusés : $it" }
        // Garde-fou DA-007 : forme inconnue, réglages affaiblis ou démesurés → refus AVANT tout calcul.
        if (refus != null) return Ouverture.Illisible(refus)
        val entete = octets.copyOfRange(0, TAILLE_ENTETE)
        val sel = octets.copyOfRange(TAILLE_ENTETE - TAILLE_SEL, TAILLE_ENTETE)
        val iv = octets.copyOfRange(TAILLE_ENTETE, TAILLE_ENTETE + TAILLE_IV)
        val chiffre = octets.copyOfRange(TAILLE_ENTETE + TAILLE_IV, octets.size)
        val cleCode = derivation.deriver(code, sel, reglages)
        return try {
            Ouverture.Ouverte(dechiffrer(cleCode, iv, chiffre, entete))
        } catch (e: Exception) {
            // Seul un sceau faux veut dire « mauvais code » (ou en-tête modifié). Toute autre panne (fournisseur de
            // chiffrement absent, clé mal formée…) n'est PAS un code faux : l'utilisateur ne doit pas croire l'avoir
            // oublié (revue de sécurité S5, clôture de l'étape 3).
            if (estSceauFaux(e)) {
                Ouverture.MauvaisCode
            } else {
                Ouverture.Illisible("déchiffrement impossible (${e::class.simpleName})")
            }
        } finally {
            cleCode.fill(0)
        }
    }

    private fun refusDeForme(octets: ByteArray): String? =
        when {
            octets.size != TAILLE -> "taille inattendue (${octets.size} octets)"
            octets[0] != VERSION -> "version inconnue (${octets[0]})"
            else -> null
        }

    private fun lireReglages(octets: ByteArray): ReglagesArgon2id =
        if (octets.size < TAILLE_ENTETE) {
            ReglagesArgon2id(0, 0, 0)
        } else {
            ReglagesArgon2id(
                memoireKio = lireEntier(octets, 1),
                iterations = octets[5].toInt() and OCTET,
                parallelisme = octets[6].toInt() and OCTET,
            )
        }

    private fun entete(
        reglages: ReglagesArgon2id,
        sel: ByteArray,
    ): ByteArray {
        // Mémoire sur 4 octets, poids fort d'abord.
        val memoire =
            ByteArray(TAILLE_ENTIER) { (reglages.memoireKio ushr (BITS_OCTET * (TAILLE_ENTIER - 1 - it))).toByte() }
        return byteArrayOf(VERSION) + memoire +
            byteArrayOf(reglages.iterations.toByte(), reglages.parallelisme.toByte()) +
            sel
    }

    private fun lireEntier(
        o: ByteArray,
        i: Int,
    ): Int = (0 until TAILLE_ENTIER).fold(0) { valeur, k -> (valeur shl BITS_OCTET) or (o[i + k].toInt() and OCTET) }

    // Numéro unique fourni par nous (tiré au hasard à chaque scellement) : la bibliothèque le signale comme
    // « délicat », car réutiliser un numéro avec la même clé casserait GCM. Ici, chaque clé tirée du code a
    // son propre sel : clé et numéro sont neufs à chaque fois.
    @OptIn(DelicateCryptographyApi::class)
    private fun chiffrer(
        cle: ByteArray,
        iv: ByteArray,
        clair: ByteArray,
        associee: ByteArray,
    ): ByteArray = cleGcm(cle).cipher().encryptWithIvBlocking(iv, clair, associee)

    /** Déchiffre ; sceau faux (mauvais code, ou en-tête modifié) → erreur reconnue par [estSceauFaux]. */
    @OptIn(DelicateCryptographyApi::class)
    private fun dechiffrer(
        cle: ByteArray,
        iv: ByteArray,
        chiffre: ByteArray,
        associee: ByteArray,
    ): ByteArray = cleGcm(cle).cipher().decryptWithIvBlocking(iv, chiffre, associee)

    private fun cleGcm(cle: ByteArray): AES.GCM.Key =
        CryptographyProvider.Default
            .get(AES.GCM)
            .keyDecoder()
            .decodeFromByteArrayBlocking(AES.Key.Format.RAW, cle)

    private const val OCTET = 0xFF
    private const val BITS_OCTET = 8
    private const val TAILLE_ENTIER = 4
}

/** Vrai si [erreur] dit que le sceau GCM est faux (et rien d'autre). Propre à chaque plateforme. */
internal expect fun estSceauFaux(erreur: Throwable): Boolean
