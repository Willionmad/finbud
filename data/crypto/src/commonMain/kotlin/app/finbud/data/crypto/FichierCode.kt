package app.finbud.data.crypto

/**
 * Le fichier de l'enveloppe du code (DA-033), tel qu'il est rangé sur le téléphone.
 *
 * Format version 2 : `[1 octet : version = 2][1 octet : génération, 1 ou 2][1 octet : longueur du code, 4 ou 6]`
 * suivi de l'enveloppe du Keystore ([EnveloppeCle]).
 * - La **génération** dit quelle clé du Keystore ouvre l'enveloppe (`<préfixe>.coffre.1` ou `.coffre.2`). En
 *   changeant de code, la nouvelle clé prend l'autre génération : l'ancienne n'est détruite qu'APRÈS l'écriture du
 *   nouveau fichier, si bien qu'à aucun moment le fichier ne désigne une clé disparue.
 * - La **longueur** (en clair) permet à l'écran de déverrouillage d'afficher le bon nombre de points. Elle ne
 *   révèle rien que l'écran ne montre déjà.
 *
 * Version 1 (lot 5) : l'enveloppe seule, ouverte par la clé `<préfixe>.coffre` ([GENERATION_ANCIENNE]) ; longueur
 * inconnue.
 */
class FichierCode(
    val generation: Int,
    val longueur: Int?,
    val enveloppe: EnveloppeCle,
) {
    init {
        require(generation in GENERATIONS || (generation == GENERATION_ANCIENNE && longueur == null)) {
            "Génération inconnue : $generation."
        }
        require(longueur == null || longueur in CodeFinBud.LONGUEURS) { "Longueur de code impossible : $longueur." }
    }

    fun enOctets(): ByteArray {
        val l = checkNotNull(longueur) { "Le format version 2 exige la longueur du code." }
        check(generation in GENERATIONS) { "Le format version 2 exige une génération 1 ou 2." }
        return byteArrayOf(VERSION_2, generation.toByte(), l.toByte()) + enveloppe.enOctets()
    }

    companion object {
        const val VERSION_2: Byte = 2
        const val GENERATION_ANCIENNE = 0
        val GENERATIONS = setOf(1, 2)
        private const val EN_TETE = 3

        /** L'autre génération (une ancienne enveloppe passe à la génération 1). */
        fun suivante(generation: Int?): Int = if (generation == 1) 2 else 1

        /** Relit un fichier (versions 1 et 2) ; tout écart est refusé ([EnveloppeIllisible]), jamais deviné. */
        private fun version2(octets: ByteArray): FichierCode {
            if (octets.size <= EN_TETE) throw EnveloppeIllisible("Fichier du code coupé.")
            val generation = octets[1].toInt()
            val longueur = octets[2].toInt()
            if (generation !in GENERATIONS || longueur !in CodeFinBud.LONGUEURS) {
                throw EnveloppeIllisible("Fichier du code abîmé (génération ou longueur).")
            }
            return FichierCode(
                generation,
                longueur,
                EnveloppeCle.depuisOctets(octets.copyOfRange(EN_TETE, octets.size)),
            )
        }

        fun depuisOctets(octets: ByteArray): FichierCode {
            if (octets.isEmpty()) throw EnveloppeIllisible("Fichier du code vide.")
            return when (octets[0]) {
                EnveloppeCle.VERSION_1 -> {
                    FichierCode(GENERATION_ANCIENNE, null, EnveloppeCle.depuisOctets(octets))
                }

                VERSION_2 -> {
                    version2(octets)
                }

                else -> {
                    throw EnveloppeIllisible("Format du fichier du code inconnu (version ${octets[0]}).")
                }
            }
        }
    }
}
