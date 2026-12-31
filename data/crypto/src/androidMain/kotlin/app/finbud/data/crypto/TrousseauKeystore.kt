package app.finbud.data.crypto

import android.security.keystore.KeyInfo
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec

/**
 * Trousseau du niveau Appareil sur Android (V2_24 B.2, DA-002, DA-027) : la clé de la base, tirée au hasard, est
 * emballée par une clé du Keystore ([CleKeystore]) et rangée dans [dossier] (format [EnveloppeCle]).
 *
 * @param prefixe distingue les clés de l'application de celles des tests.
 */
class TrousseauKeystore(
    private val dossier: File,
    prefixe: String = "finbud",
) : TrousseauAppareil {
    private val alias = "$prefixe.appareil"
    private val fichier = File(dossier, "$prefixe-enveloppe-appareil.bin")

    override fun cleExiste(): Boolean = fichier.exists()

    override fun creerCleDeBase(): ByteArray {
        check(!cleExiste()) { "Une clé de base existe déjà : elle ne doit jamais être remplacée sans le vouloir." }
        val cleBase = ByteArray(TAILLE_CLE_BASE).also { SecureRandom().nextBytes(it) }
        // Clé du Keystore neuve : une ancienne, orpheline, n'est jamais réutilisée.
        CleKeystore.detruire(alias)
        val outil = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, CleKeystore.creer(alias)) }
        ecrire(EnveloppeCle(outil.iv, outil.doFinal(cleBase)))
        return cleBase
    }

    override fun ouvrirCleDeBase(): ByteArray {
        val enveloppe = lireEnveloppe()
        val cle = CleKeystore.obtenir(alias) ?: throw CleIllisible("Clé du Keystore introuvable.")
        return try {
            Cipher
                .getInstance(TRANSFORMATION)
                .apply { init(Cipher.DECRYPT_MODE, cle, GCMParameterSpec(TAILLE_SCEAU_BITS, enveloppe.iv)) }
                .doFinal(enveloppe.chiffre)
        } catch (e: GeneralSecurityException) {
            // Sceau faux (enveloppe modifiée), clé invalidée, ou téléphone verrouillé.
            throw CleIllisible("Impossible d'ouvrir l'enveloppe de la clé (${e.javaClass.simpleName}).", e)
        }
    }

    override fun effacer() {
        CleKeystore.detruire(alias)
        fichier.delete()
    }

    /** Fiche de la clé du Keystore (où elle est rangée, règles imposées), pour les tests sur le téléphone. */
    fun ficheCle(): KeyInfo? = CleKeystore.obtenir(alias)?.let { CleKeystore.fiche(it) }

    private fun lireEnveloppe(): EnveloppeCle {
        if (!cleExiste()) throw CleIllisible("Aucune clé de base rangée.")
        return try {
            EnveloppeCle.depuisOctets(fichier.readBytes())
        } catch (e: EnveloppeIllisible) {
            throw CleIllisible("Enveloppe de la clé abîmée.", e)
        }
    }

    /** Écrit à côté puis remplace d'un coup : jamais d'enveloppe à moitié écrite. */
    private fun ecrire(enveloppe: EnveloppeCle) {
        dossier.mkdirs()
        val provisoire = File(dossier, fichier.name + ".tmp")
        provisoire.writeBytes(enveloppe.enOctets())
        Files.move(
            provisoire.toPath(),
            fichier.toPath(),
            StandardCopyOption.ATOMIC_MOVE,
            StandardCopyOption.REPLACE_EXISTING,
        )
    }

    private companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val TAILLE_SCEAU_BITS = 128
    }
}
