package app.finbud.data.crypto

import android.security.keystore.KeyInfo
import java.io.File
import java.security.GeneralSecurityException
import java.security.SecureRandom

/**
 * Niveau Appareil sur Android (V2_24 B.2, DA-002, DA-027) : la clé de la base, tirée au hasard, est emballée par
 * une clé du Keystore ([CleKeystore]) et rangée dans [dossier] (format [EnveloppeCle]).
 *
 * @param prefixe distingue les clés de l'application de celles des tests.
 */
class TrousseauKeystore(
    dossier: File,
    prefixe: String = "finbud",
) : TrousseauAppareil {
    private val alias = "$prefixe.appareil"
    private val fichier = File(dossier, "$prefixe-enveloppe-appareil.bin")

    override fun cleExiste(): Boolean = fichier.exists()

    override fun creerCleDeBase(): ByteArray {
        check(!cleExiste()) { "Une clé de base existe déjà : elle ne doit jamais être remplacée sans le vouloir." }
        val cleBase = ByteArray(TAILLE_CLE_BASE).also { SecureRandom().nextBytes(it) }
        ranger(cleBase)
        return cleBase
    }

    /**
     * Range [cleBase] au niveau Appareil, avec une clé du Keystore neuve (une ancienne, orpheline, n'est jamais
     * réutilisée). Sert à la création et au retour au niveau Appareil quand le code est désactivé (lot 5).
     */
    fun ranger(cleBase: ByteArray) {
        CleKeystore.detruire(alias)
        val outil = CleKeystore.outilPourEnvelopper(CleKeystore.creer(alias))
        ecrireAtomique(fichier, CleKeystore.envelopper(outil, cleBase).enOctets())
    }

    override fun ouvrirCleDeBase(): ByteArray {
        val enveloppe = lireEnveloppe(fichier)
        val cle = CleKeystore.obtenir(alias) ?: throw CleIllisible("Clé du Keystore introuvable.")
        return try {
            CleKeystore.outilPourOuvrir(cle, enveloppe).doFinal(enveloppe.chiffre)
        } catch (e: GeneralSecurityException) {
            // Sceau faux (enveloppe modifiée), clé invalidée, ou téléphone verrouillé.
            throw CleIllisible("Impossible d'ouvrir l'enveloppe de la clé (${e.javaClass.simpleName}).", e)
        }
    }

    override fun effacer() {
        CleKeystore.detruire(alias)
        supprimerSurDisque(fichier)
    }

    /** Fiche de la clé du Keystore (où elle est rangée, règles imposées), pour les tests sur le téléphone. */
    fun ficheCle(): KeyInfo? = CleKeystore.obtenir(alias)?.let { CleKeystore.fiche(it) }
}
