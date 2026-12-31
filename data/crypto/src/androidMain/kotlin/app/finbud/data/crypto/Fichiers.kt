package app.finbud.data.crypto

import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Écrit à côté puis remplace d'un coup : jamais de fichier à moitié écrit (enveloppes, compteur d'essais).
 *
 * Le contenu est **forcé sur le disque** avant le renommage, et le renommage lui-même ensuite (revue de sécurité
 * S3, clôture de l'étape 3). Sans cela, après une coupure brutale (batterie à zéro), le téléphone pourrait garder
 * le nouveau nom avec un contenu vide, alors que l'ancienne clé du Keystore est déjà détruite : données perdues.
 */
internal fun ecrireAtomique(
    fichier: File,
    octets: ByteArray,
) {
    val dossier = fichier.absoluteFile.parentFile
    dossier.mkdirs()
    val provisoire = File(dossier, fichier.name + ".tmp")
    FileOutputStream(provisoire).use {
        it.write(octets)
        it.fd.sync()
    }
    Files.move(
        provisoire.toPath(),
        fichier.toPath(),
        StandardCopyOption.ATOMIC_MOVE,
        StandardCopyOption.REPLACE_EXISTING,
    )
    forcerDossier(dossier)
}

/** Force sur le disque la liste des fichiers du [dossier] (un renommage, une suppression). */
internal fun forcerDossier(dossier: File) {
    val fd = Os.open(dossier.path, OsConstants.O_RDONLY, 0)
    try {
        Os.fsync(fd)
    } catch (e: ErrnoException) {
        // Certains systèmes de fichiers refusent de forcer un dossier : le contenu, lui, est déjà sur le disque.
        if (e.errno != OsConstants.EINVAL) throw e
    } finally {
        Os.close(fd)
    }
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

/** Supprime [fichier] et force la suppression sur le disque : il ne peut pas « revenir » après une coupure. */
internal fun supprimerSurDisque(fichier: File) {
    if (fichier.delete()) forcerDossier(fichier.absoluteFile.parentFile)
}
