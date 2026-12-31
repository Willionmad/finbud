package app.finbud.data.crypto

import java.io.File

/**
 * Le trousseau complet de FinBud : les trois enveloppes possibles de la MÊME clé de base, et l'ordre sûr des
 * changements (DA-008) — à aucun moment la clé de la base n'est sans enveloppe.
 * - **Appareil** ([appareil]) : sans geste, téléphone déverrouillé. Supprimée quand le code est activé.
 * - **Code** ([coffre]) : double enveloppe Argon2id + Keystore, essais limités.
 * - **Empreinte** ([empreinte]) : seulement en plus du code.
 */
class Trousseau(
    dossier: File,
    prefixe: String = "finbud",
    horloge: HorlogeTelephone,
    derivation: DerivationCode = Argon2idBouncyCastle,
    reglages: ReglagesArgon2id = ReglagesArgon2id.FINBUD,
) {
    val appareil = TrousseauKeystore(dossier, prefixe)
    val coffre = CoffreCode(dossier, prefixe, horloge, derivation, reglages)
    val empreinte = Empreinte(dossier, prefixe)

    /** Vrai si une clé de base existe déjà, à un niveau ou à l'autre. */
    fun cleExiste(): Boolean = appareil.cleExiste() || coffre.actif()

    fun codeActive(): Boolean = coffre.actif()

    /** Longueur du code activé (4 ou 6), pour l'écran de déverrouillage ; `null` si inconnue. */
    fun longueurCode(): Int? = coffre.longueur()

    fun creerCleDeBase(): ByteArray = appareil.creerCleDeBase()

    /** Ouverture sans geste (niveau Appareil). Impossible quand le code est activé. */
    fun ouvrirSansGeste(): ByteArray {
        if (codeActive()) throw CleIllisible("Code FinBud activé : ouverture sans code impossible.")
        return appareil.ouvrirCleDeBase()
    }

    /**
     * Ouverture avec le code. Si une enveloppe Appareil traîne encore (téléphone éteint pendant une activation),
     * elle est supprimée : le code activé fait foi.
     */
    fun ouvrirAvecCode(code: ByteArray): EssaiCode =
        coffre.essayer(code).also { if (it is EssaiCode.Ouvert && appareil.cleExiste()) appareil.effacer() }

    /** Active le code : l'enveloppe du code est écrite, PUIS le niveau Appareil disparaît. L'empreinte reste. */
    fun activerCode(
        code: ByteArray,
        cleBase: ByteArray,
    ) {
        check(!codeActive()) { "Code déjà activé : utiliser changerCode." }
        coffre.sceller(code, cleBase)
        appareil.effacer()
    }

    /** Change le code : l'ancien est exigé (et compte comme un essai) ; clé du Keystore et sel neufs. */
    fun changerCode(
        ancien: ByteArray,
        nouveau: ByteArray,
    ): EssaiCode {
        CodeFinBud.refus(nouveau)?.let { throw IllegalArgumentException(it) }
        return ouvrirAvecCode(ancien).also { if (it is EssaiCode.Ouvert) coffre.sceller(nouveau, it.cleBase) }
    }

    /**
     * Désactive le code (exige le code actuel) : le niveau Appareil est recréé AVANT la suppression de l'enveloppe
     * du code. L'empreinte, qui n'existe qu'avec le code, est désactivée aussi.
     */
    fun desactiverCode(code: ByteArray): EssaiCode =
        ouvrirAvecCode(code).also {
            if (it is EssaiCode.Ouvert) {
                appareil.ranger(it.cleBase)
                empreinte.desactiver()
                coffre.supprimer()
            }
        }

    /** Crypto-effacement de tout : clés du Keystore détruites, puis enveloppes supprimées. */
    fun effacer() {
        empreinte.desactiver()
        coffre.supprimer()
        appareil.effacer()
    }
}
