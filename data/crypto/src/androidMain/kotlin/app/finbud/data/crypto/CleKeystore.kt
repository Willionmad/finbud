package app.finbud.data.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory

/**
 * Clés du Keystore d'Android pour le niveau Appareil (DA-002). Une clé du Keystore ne sort JAMAIS de la puce de
 * sécurité : on lui confie une donnée, elle la rend chiffrée ou déchiffrée, sans jamais se montrer.
 */
internal object CleKeystore {
    private const val KEYSTORE = "AndroidKeyStore"
    private const val TAILLE_BITS = 256

    fun obtenir(alias: String): SecretKey? = keystore().getKey(alias, null) as SecretKey?

    fun detruire(alias: String) = keystore().deleteEntry(alias)

    /**
     * Crée une clé AES-256-GCM : d'abord dans la puce **StrongBox**, sinon dans la zone sécurisée du processeur
     * (**TEE**). Une clé seulement logicielle est détruite aussitôt et refusée ([CleNonProtegee]).
     * Elle n'est utilisable que téléphone **déverrouillé**.
     */
    fun creer(alias: String): SecretKey {
        val cle =
            try {
                generer(alias, strongBox = true)
            } catch (_: StrongBoxUnavailableException) {
                generer(alias, strongBox = false)
            }
        val niveau = fiche(cle).securityLevel
        if (niveau !in NIVEAUX_MATERIELS) {
            detruire(alias)
            throw CleNonProtegee("Ce téléphone ne protège pas les clés par son matériel (niveau $niveau).")
        }
        return cle
    }

    /** Fiche d'identité de la clé (où elle est rangée, quelles règles elle impose). */
    fun fiche(cle: SecretKey): KeyInfo =
        SecretKeyFactory.getInstance(cle.algorithm, KEYSTORE).getKeySpec(cle, KeyInfo::class.java) as KeyInfo

    private val NIVEAUX_MATERIELS =
        setOf(
            KeyProperties.SECURITY_LEVEL_STRONGBOX,
            KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT,
            KeyProperties.SECURITY_LEVEL_UNKNOWN_SECURE,
        )

    private fun generer(
        alias: String,
        strongBox: Boolean,
    ): SecretKey {
        val spec =
            KeyGenParameterSpec
                .Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(TAILLE_BITS)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setIsStrongBoxBacked(strongBox)
                .setUnlockedDeviceRequired(true)
                .build()
        return KeyGenerator
            .getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
            .apply { init(spec) }
            .generateKey()
    }

    private fun keystore(): KeyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
}
