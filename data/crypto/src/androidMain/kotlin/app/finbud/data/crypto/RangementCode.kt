package app.finbud.data.crypto

import java.io.File

/**
 * Le fichier de l'enveloppe du code et les noms de ses clés du Keystore (DA-033) : deux générations qui alternent,
 * plus l'ancien nom du lot 5 (`<préfixe>.coffre`).
 */
internal class RangementCode(
    dossier: File,
    private val prefixe: String,
) {
    private val fichier = File(dossier, "$prefixe-enveloppe-code.bin")

    fun existe(): Boolean = fichier.exists()

    fun lire(): FichierCode {
        if (!fichier.exists()) throw CleIllisible("Enveloppe du code absente.")
        return try {
            FichierCode.depuisOctets(fichier.readBytes())
        } catch (e: EnveloppeIllisible) {
            throw CleIllisible("Enveloppe du code abîmée.", e)
        }
    }

    @Suppress("SwallowedException") // illisible = comme absent : le prochain scellement repart de la génération 1
    fun lireOuNull(): FichierCode? =
        try {
            lire()
        } catch (_: CleIllisible) {
            null
        }

    /** Écrit le fichier d'un coup : l'ancien reste entier jusqu'au remplacement. */
    fun ecrire(contenu: FichierCode) = ecrireAtomique(fichier, contenu.enOctets())

    /**
     * Pourquoi le code ne peut pas être vérifié (non activé, enveloppe abîmée, clé du Keystore détruite), `null`
     * s'il peut l'être.
     */
    fun probleme(): String? =
        if (!existe()) {
            "code FinBud non activé"
        } else {
            try {
                if (CleKeystore.existe(alias(lire().generation))) null else "clé du Keystore détruite"
            } catch (e: CleIllisible) {
                e.message.orEmpty()
            }
        }

    /** Nom de la clé du Keystore d'une génération (`<préfixe>.coffre` pour le format du lot 5). */
    fun alias(generation: Int): String =
        if (generation == FichierCode.GENERATION_ANCIENNE) "$prefixe.coffre" else "$prefixe.coffre.$generation"

    /** Nom de la clé du Keystore qui ouvre l'enveloppe actuelle (pour les tests). */
    fun aliasActuel(): String? = lireOuNull()?.let { alias(it.generation) }

    /** Supprime le fichier et toutes les clés du Keystore possibles. */
    fun supprimer() {
        supprimerSurDisque(fichier)
        (FichierCode.GENERATIONS + FichierCode.GENERATION_ANCIENNE).forEach { CleKeystore.detruire(alias(it)) }
    }
}
