package app.finbud.data.crypto

import java.io.File
import java.security.GeneralSecurityException
import kotlin.time.Duration

/**
 * Niveau Coffre (DA-008) : la clé de la base en **double enveloppe**. Dedans, scellée par une clé tirée du code
 * (Argon2id, [EnveloppeCode]) ; dehors, emballée par une clé du Keystore propre au code. Seule l'enveloppe
 * extérieure est écrite ([FichierCode], DA-033) : sans ce téléphone, impossible d'essayer les codes.
 *
 * @param horloge les horloges du téléphone (DA-032), remplaçables dans les tests de la limite d'essais
 */
class CoffreCode(
    dossier: File,
    prefixe: String = "finbud",
    private val horloge: HorlogeTelephone,
    private val derivation: DerivationCode = Argon2idBouncyCastle,
    private val reglages: ReglagesArgon2id = ReglagesArgon2id.FINBUD,
) {
    internal val rangement = RangementCode(dossier, prefixe)
    private val fichierEssais = File(dossier, "$prefixe-essais-code.txt")

    fun actif(): Boolean = rangement.existe()

    /**
     * Scelle [cleBase] avec [code] (forme vérifiée) ; clé du Keystore et sel neufs ; compteur remis à zéro.
     * Les opérations marquées « Synchronized » passent l'une après l'autre (revue de sécurité S10) : deux essais
     * en même temps ne peuvent pas perdre un échec du compteur.
     * Ordre sûr (DA-033) : nouvelle clé dans l'AUTRE génération, nouveau fichier écrit d'un coup, PUIS seulement
     * l'ancienne clé détruite. Coupé à n'importe quel moment, le fichier désigne toujours une clé présente.
     */
    @Synchronized
    fun sceller(
        code: ByteArray,
        cleBase: ByteArray,
    ) {
        CodeFinBud.refus(code)?.let { throw IllegalArgumentException(it) }
        val ancienne = rangement.lireOuNull()?.generation
        val generation = FichierCode.suivante(ancienne)
        val interieure = EnveloppeCode.sceller(code, cleBase, reglages, derivation)
        CleKeystore.detruire(rangement.alias(generation)) // reste éventuel d'un changement interrompu
        val outil = CleKeystore.outilPourEnvelopper(CleKeystore.creer(rangement.alias(generation)))
        val enveloppe = CleKeystore.envelopper(outil, interieure)
        rangement.ecrire(FichierCode(generation, code.size, enveloppe))
        fichierEssais.ecrireEssais(EtatEssais())
        if (ancienne != null) CleKeystore.detruire(rangement.alias(ancienne))
    }

    /**
     * Essaie un code. Ordre des opérations (important, DA-008) :
     * 1. attente imposée en cours → refus immédiat, SANS vérifier le code (même s'il est juste) ;
     * 2. le compteur est augmenté et enregistré AVANT le calcul : couper l'application pendant l'essai ne permet
     *    pas d'essayer gratuitement ;
     * 3. enveloppe du Keystore ouverte, puis Argon2id (≈ 1 s) ; code juste → compteur remis à zéro.
     */
    @Synchronized
    fun essayer(code: ByteArray): EssaiCode = refusAvantEssai() ?: compterPuisVerifier(code)

    private fun compterPuisVerifier(code: ByteArray): EssaiCode {
        val avant = lireEssais()
        val tentative = EtatEssais(avant.echecs + 1, horloge.maintenant())
        fichierEssais.ecrireEssais(tentative) // AVANT le calcul
        val faux = EssaiCode.MauvaisCode(tentative.echecs, LimiteEssais.attenteApres(tentative.echecs))
        // Code de forme impossible (5 chiffres…) : un code faux, compté comme les autres.
        if (CodeFinBud.refus(code) != null) return faux
        // Panne technique (enveloppe abîmée, chiffrement en panne) : le code n'a pas été jugé, rien n'a été appris
        // sur lui ; l'essai n'est donc pas compté (revue de sécurité S5).
        return verifier(code, faux).also { if (it is EssaiCode.Illisible) fichierEssais.ecrireEssais(avant) }
    }

    /** Code non activé, clé du Keystore détruite, ou attente en cours : refus sans vérifier le code. */
    private fun refusAvantEssai(): EssaiCode? =
        rangement.probleme()?.let { EssaiCode.Illisible(it) }
            ?: LimiteEssais
                .attenteRestante(lireEssais(), horloge.maintenant())
                .takeIf { it > Duration.ZERO }
                ?.let { EssaiCode.Attendre(it) }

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
                fichierEssais.ecrireEssais(EtatEssais())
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

    /** Nombre de codes faux d'affilée et attente restante (écran 6.3b). */
    @Synchronized
    fun etatDesEssais(): Pair<Int, Duration> {
        val etat = lireEssais()
        return etat.echecs to LimiteEssais.attenteRestante(etat, horloge.maintenant())
    }

    /** Longueur du code activé (4 ou 6), `null` si aucun code ou si elle n'est pas connue (fichier du lot 5). */
    @Synchronized
    fun longueur(): Int? = if (actif()) rangement.lireOuNull()?.longueur else null

    /**
     * Supprime l'enveloppe et toutes les clés du Keystore du code, PUIS le compteur (revue de sécurité S12) : coupé
     * entre les deux, le code n'est plus activé et le compteur restant ne sert plus. Dans l'autre ordre, le code
     * serait resté actif sans compteur, donc avec l'attente maximale.
     */
    @Synchronized
    fun supprimer() {
        rangement.supprimer()
        supprimerSurDisque(fichierEssais)
    }

    private fun ouvrirExterieure(): ByteArray {
        val lu = rangement.lire()
        val cle =
            CleKeystore.obtenir(rangement.alias(lu.generation))
                ?: throw CleIllisible("Clé du Keystore du code introuvable.")
        return try {
            CleKeystore.outilPourOuvrir(cle, lu.enveloppe).doFinal(lu.enveloppe.chiffre)
        } catch (e: GeneralSecurityException) {
            throw CleIllisible("Enveloppe du code impossible à ouvrir (${e.javaClass.simpleName}).", e)
        }
    }

    /**
     * Compteur rangé dans le dossier privé sans sauvegarde. Abîmé, ou disparu alors que le code est activé →
     * attente maximale (1 h). Après un redémarrage, il est ramené sur l'allumage en cours (DA-032). La correction
     * est enregistrée tout de suite, sinon l'attente repartirait à chaque lecture.
     */
    private fun lireEssais(): EtatEssais {
        if (!actif()) return EtatEssais()
        val maintenant = horloge.maintenant()
        val texte = if (fichierEssais.exists()) fichierEssais.readText() else null
        val lu = texte?.let { EtatEssais.depuisTexte(it, maintenant) } ?: EtatEssais.penaliteMax(maintenant)
        val corrige = LimiteEssais.rebaser(lu, maintenant)
        if (texte?.trim() != corrige.enTexte()) fichierEssais.ecrireEssais(corrige)
        return corrige
    }
}

private fun File.ecrireEssais(etat: EtatEssais) = ecrireAtomique(this, etat.enTexte().encodeToByteArray())
