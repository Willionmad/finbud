package app.finbud.data.crypto

import java.io.File
import java.security.GeneralSecurityException
import kotlin.time.Duration

/**
 * Niveau Coffre (DA-008) : la clé de la base en **double enveloppe**. Dedans, scellée par une clé tirée du code
 * (Argon2id, [EnveloppeCode]) ; dehors, emballée par une clé du Keystore propre au code (`<préfixe>.coffre`).
 * Seule l'enveloppe extérieure est écrite : sans ce téléphone, impossible d'essayer les codes.
 *
 * @param horloge heure du téléphone en millisecondes (remplaçable dans les tests de la limite d'essais)
 */
class CoffreCode(
    dossier: File,
    prefixe: String = "finbud",
    private val horloge: () -> Long = System::currentTimeMillis,
    private val derivation: DerivationCode = Argon2idBouncyCastle,
    private val reglages: ReglagesArgon2id = ReglagesArgon2id.FINBUD,
) {
    private val alias = "$prefixe.coffre"
    private val fichier = File(dossier, "$prefixe-enveloppe-code.bin")
    private val fichierEssais = File(dossier, "$prefixe-essais-code.txt")

    fun actif(): Boolean = fichier.exists()

    /** Scelle [cleBase] avec [code] (forme vérifiée), clé du Keystore et sel neufs ; compteur remis à zéro. */
    fun sceller(
        code: ByteArray,
        cleBase: ByteArray,
    ) {
        CodeFinBud.refus(code)?.let { throw IllegalArgumentException(it) }
        val interieure = EnveloppeCode.sceller(code, cleBase, reglages, derivation)
        CleKeystore.detruire(alias)
        val outil = CleKeystore.outilPourEnvelopper(CleKeystore.creer(alias))
        ecrireAtomique(fichier, CleKeystore.envelopper(outil, interieure).enOctets())
        ecrireEssais(EtatEssais())
    }

    /**
     * Essaie un code. Ordre des opérations (important, DA-008) :
     * 1. attente imposée en cours → refus immédiat, SANS vérifier le code (même s'il est juste) ;
     * 2. le compteur est augmenté et enregistré AVANT le calcul : couper l'application pendant l'essai ne permet
     *    pas d'essayer gratuitement ;
     * 3. enveloppe du Keystore ouverte, puis Argon2id (≈ 1 s) ; code juste → compteur remis à zéro.
     */
    fun essayer(code: ByteArray): EssaiCode {
        val refus = refusAvantEssai()
        if (refus != null) return refus
        val tentative = EtatEssais(echecs = lireEssais().echecs + 1, dernierEchecMs = horloge())
        ecrireEssais(tentative) // AVANT le calcul
        val faux = EssaiCode.MauvaisCode(tentative.echecs, LimiteEssais.attenteApres(tentative.echecs))
        // Code de forme impossible (5 chiffres…) : un code faux, compté comme les autres.
        return if (CodeFinBud.refus(code) != null) faux else verifier(code, faux)
    }

    /** Code non activé, clé du Keystore détruite, ou attente en cours : refus sans vérifier le code. */
    private fun refusAvantEssai(): EssaiCode? =
        when {
            !actif() -> {
                EssaiCode.Illisible("code FinBud non activé")
            }

            !CleKeystore.existe(alias) -> {
                EssaiCode.Illisible("clé du Keystore détruite")
            }

            else -> {
                LimiteEssais
                    .attenteRestante(lireEssais(), horloge())
                    .takeIf { it > Duration.ZERO }
                    ?.let { EssaiCode.Attendre(it) }
            }
        }

    /** Enveloppe du Keystore ouverte, puis Argon2id (≈ 1 s) ; code juste → compteur remis à zéro. */
    private fun verifier(
        code: ByteArray,
        faux: EssaiCode.MauvaisCode,
    ): EssaiCode {
        val interieure =
            try {
                ouvrirExterieure()
            } catch (e: CleIllisible) {
                return EssaiCode.Illisible(e.message.orEmpty())
            }
        return when (val ouverture = EnveloppeCode.ouvrir(code, interieure, derivation)) {
            is EnveloppeCode.Ouverture.Ouverte -> {
                ecrireEssais(EtatEssais())
                EssaiCode.Ouvert(ouverture.cleBase)
            }

            EnveloppeCode.Ouverture.MauvaisCode -> {
                faux
            }

            is EnveloppeCode.Ouverture.Illisible -> {
                EssaiCode.Illisible(ouverture.raison)
            }
        }
    }

    /** Nombre de codes faux d'affilée et attente restante (pour l'écran 6.3b, lot 6). */
    fun etatDesEssais(): Pair<Int, Duration> {
        val etat = lireEssais()
        return etat.echecs to LimiteEssais.attenteRestante(etat, horloge())
    }

    /** Supprime l'enveloppe, le compteur et la clé du Keystore du code. */
    fun supprimer() {
        fichier.delete()
        fichierEssais.delete()
        CleKeystore.detruire(alias)
    }

    private fun ouvrirExterieure(): ByteArray {
        val enveloppe = lireEnveloppe(fichier)
        val cle = CleKeystore.obtenir(alias) ?: throw CleIllisible("Clé du Keystore du code introuvable.")
        return try {
            CleKeystore.outilPourOuvrir(cle, enveloppe).doFinal(enveloppe.chiffre)
        } catch (e: GeneralSecurityException) {
            throw CleIllisible("Enveloppe du code impossible à ouvrir (${e.javaClass.simpleName}).", e)
        }
    }

    /**
     * Compteur rangé dans le dossier privé sans sauvegarde. Abîmé, ou disparu alors que le code est activé →
     * attente maximale (1 h). Heure reculée → l'attente repart de maintenant. La correction est enregistrée tout
     * de suite, sinon l'attente repartirait à chaque lecture.
     */
    private fun lireEssais(): EtatEssais {
        if (!actif()) return EtatEssais()
        val maintenant = horloge()
        val texte = if (fichierEssais.exists()) fichierEssais.readText() else null
        val lu = texte?.let { EtatEssais.depuisTexte(it, maintenant) } ?: EtatEssais.penaliteMax(maintenant)
        val corrige = LimiteEssais.normaliser(lu, maintenant)
        if (texte?.trim() != corrige.enTexte()) ecrireEssais(corrige)
        return corrige
    }

    private fun ecrireEssais(etat: EtatEssais) = ecrireAtomique(fichierEssais, etat.enTexte().encodeToByteArray())
}
