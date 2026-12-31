package app.finbud.data.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import android.security.keystore.StrongBoxUnavailableException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec

/** Les sortes de clés du Keystore de FinBud. */
internal enum class SorteCle {
    /** Niveau Appareil et clé du code : sans geste, mais téléphone déverrouillé (DA-002, DA-008). */
    SANS_GESTE,

    /**
     * Empreinte (DA-001) : utilisable seulement juste après une empreinte « forte » reconnue, à CHAQUE usage ;
     * détruite si une nouvelle empreinte est enregistrée dans le téléphone.
     */
    EMPREINTE,
}

/**
 * Clés du Keystore d'Android (DA-002). Une clé du Keystore ne sort JAMAIS de la puce de sécurité : on lui confie
 * une donnée, elle la rend chiffrée ou déchiffrée, sans jamais se montrer.
 */
internal object CleKeystore {
    private const val KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val TAILLE_SCEAU_BITS = 128
    private const val TAILLE_BITS = 256

    fun obtenir(alias: String): SecretKey? = keystore().getKey(alias, null) as SecretKey?

    fun existe(alias: String): Boolean = keystore().containsAlias(alias)

    fun detruire(alias: String) = keystore().deleteEntry(alias)

    /**
     * Crée une clé AES-256-GCM : d'abord dans la puce **StrongBox**, sinon dans la zone sécurisée du processeur
     * (**TEE**). Une clé seulement logicielle est détruite aussitôt et refusée ([CleNonProtegee]).
     * Toujours utilisable seulement téléphone **déverrouillé**.
     */
    fun creer(
        alias: String,
        sorte: SorteCle = SorteCle.SANS_GESTE,
    ): SecretKey {
        val cle =
            try {
                generer(alias, sorte, strongBox = true)
            } catch (_: StrongBoxUnavailableException) {
                generer(alias, sorte, strongBox = false)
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

    /** Outil prêt à emballer (un nouveau numéro unique est tiré à chaque fois). */
    fun outilPourEnvelopper(cle: SecretKey): Cipher =
        Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, cle) }

    /** Outil prêt à ouvrir [enveloppe]. */
    fun outilPourOuvrir(
        cle: SecretKey,
        enveloppe: EnveloppeCle,
    ): Cipher =
        Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, cle, GCMParameterSpec(TAILLE_SCEAU_BITS, enveloppe.iv))
        }

    /** Emballe [secret] avec un outil prêt (déjà autorisé par l'empreinte si besoin). */
    fun envelopper(
        outil: Cipher,
        secret: ByteArray,
    ): EnveloppeCle = EnveloppeCle(outil.iv, outil.doFinal(secret))

    private val NIVEAUX_MATERIELS =
        setOf(
            KeyProperties.SECURITY_LEVEL_STRONGBOX,
            KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT,
            KeyProperties.SECURITY_LEVEL_UNKNOWN_SECURE,
        )

    private fun generer(
        alias: String,
        sorte: SorteCle,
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
                .apply {
                    if (sorte == SorteCle.EMPREINTE) {
                        setUserAuthenticationRequired(true)
                        // 0 seconde : une empreinte POUR CHAQUE usage (oblige à passer par la fenêtre d'Android).
                        setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
                        // Nouvelle empreinte enregistrée dans le téléphone → clé détruite (V2_24 B.2).
                        setInvalidatedByBiometricEnrollment(true)
                    }
                }.build()
        return KeyGenerator
            .getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
            .apply { init(spec) }
            .generateKey()
    }

    private fun keystore(): KeyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
}
