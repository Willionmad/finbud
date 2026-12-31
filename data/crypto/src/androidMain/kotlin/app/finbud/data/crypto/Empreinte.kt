package app.finbud.data.crypto

import android.security.keystore.KeyInfo
import android.security.keystore.KeyPermanentlyInvalidatedException
import java.io.File
import java.security.GeneralSecurityException
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher

/**
 * Empreinte (V2_24 B.2, DA-001) : une troisième enveloppe de la clé de la base, emballée par une clé du Keystore
 * qui ne sert qu'**après une empreinte reconnue**, à chaque fois. L'outil de chiffrement est confié à la fenêtre
 * d'Android ([DemandeEmpreinte]) : c'est la puce elle-même qui l'autorise, un simple « oui » ne suffit pas.
 * Une nouvelle empreinte ajoutée au téléphone détruit la clé : FinBud redemande alors le code.
 */
class Empreinte(
    dossier: File,
    prefixe: String = "finbud",
) {
    private val alias = "$prefixe.empreinte"
    private val fichier = File(dossier, "$prefixe-enveloppe-empreinte.bin")

    /** Ce que la fenêtre d'empreinte doit autoriser. */
    sealed interface Preparation {
        class Prete(
            val outil: Cipher,
        ) : Preparation

        /** Une nouvelle empreinte a été ajoutée au téléphone : l'empreinte FinBud vient d'être désactivée. */
        data object Invalidee : Preparation

        data object NonActivee : Preparation
    }

    fun activee(): Boolean = fichier.exists() && CleKeystore.existe(alias)

    /**
     * Étape 1 de l'activation : repart de zéro (ancienne enveloppe ET ancienne clé supprimées ensemble ; si
     * l'utilisateur annule, l'empreinte est simplement « non activée »), puis outil à faire autoriser.
     */
    fun preparerActivation(): Cipher {
        desactiver()
        return CleKeystore.outilPourEnvelopper(CleKeystore.creer(alias, SorteCle.EMPREINTE))
    }

    /** Étape 2 : l'outil vient d'être autorisé par l'empreinte → la clé de la base est emballée. */
    fun terminerActivation(
        outilAutorise: Cipher,
        cleBase: ByteArray,
    ) = ecrireAtomique(fichier, CleKeystore.envelopper(outilAutorise, cleBase).enOctets())

    /**
     * Étape 1 de l'ouverture : outil à faire autoriser par l'empreinte. Jamais d'exception (revue de sécurité S4) :
     * l'écran 6.3b demande l'empreinte de lui-même, un plantage ici empêcherait aussi de taper le code.
     */
    @Suppress("SwallowedException") // l'empreinte inutilisable laisse simplement la place au code
    fun preparerOuverture(): Preparation {
        val cle = CleKeystore.obtenir(alias)
        if (!fichier.exists() || cle == null) return Preparation.NonActivee
        return try {
            Preparation.Prete(CleKeystore.outilPourOuvrir(cle, lireEnveloppe(fichier)))
        } catch (_: KeyPermanentlyInvalidatedException) {
            desactiver() // règle V2_24 B.2 : nouvelle empreinte → on oublie l'empreinte, il faudra le code
            Preparation.Invalidee
        } catch (_: CleIllisible) {
            desactiver() // enveloppe abîmée : l'empreinte ne pourra plus jamais servir, il faudra le code
            Preparation.NonActivee
        } catch (_: GeneralSecurityException) {
            Preparation.NonActivee // panne passagère du Keystore : pas d'empreinte cette fois, le code reste possible
        }
    }

    /**
     * Étape 2 : l'outil vient d'être autorisé par l'empreinte → la clé de la base sort de son enveloppe.
     * `null` si c'est impossible (revue de sécurité S4) ; une enveloppe abîmée désactive l'empreinte.
     */
    @Suppress("SwallowedException") // l'empreinte inutilisable laisse simplement la place au code
    fun terminerOuverture(outilAutorise: Cipher): ByteArray? =
        try {
            outilAutorise.doFinal(lireEnveloppe(fichier).chiffre)
        } catch (_: CleIllisible) {
            desactiver()
            null
        } catch (_: AEADBadTagException) {
            desactiver()
            null
        } catch (_: GeneralSecurityException) {
            null
        }

    fun desactiver() {
        supprimerSurDisque(fichier)
        CleKeystore.detruire(alias)
    }

    /** Fiche de la clé (règles imposées), pour les tests sur le téléphone. */
    fun ficheCle(): KeyInfo? = CleKeystore.obtenir(alias)?.let { CleKeystore.fiche(it) }
}
