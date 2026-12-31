package app.finbud.data.crypto

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Écrit à côté puis remplace d'un coup : jamais de fichier à moitié écrit (enveloppes, compteur d'essais). */
internal fun ecrireAtomique(
    fichier: File,
    octets: ByteArray,
) {
    fichier.parentFile?.mkdirs()
    val provisoire = File(fichier.parentFile, fichier.name + ".tmp")
    provisoire.writeBytes(octets)
    Files.move(
        provisoire.toPath(),
        fichier.toPath(),
        StandardCopyOption.ATOMIC_MOVE,
        StandardCopyOption.REPLACE_EXISTING,
    )
}

/** Relit une enveloppe du Keystore ; abîmée ou absente → [CleIllisible]. */
internal fun lireEnveloppe(fichier: File): EnveloppeCle {
    if (!fichier.exists()) throw CleIllisible("Enveloppe absente : ${fichier.name}.")
    return try {
        EnveloppeCle.depuisOctets(fichier.readBytes())
    } catch (e: EnveloppeIllisible) {
        throw CleIllisible("Enveloppe abîmée : ${fichier.name}.", e)
    }
}
