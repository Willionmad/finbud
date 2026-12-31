package app.finbud.data.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import kotlin.time.measureTime

/** La base vient d'une version plus récente de FinBud : on n'y touche pas. */
class BaseTropRecente(
    val version: Int,
) : Exception("Base de version $version, plus récente que FinBud ($VERSION_BASE).")

/** Pas assez de place pour la copie de sécurité : la mise à niveau n'est pas commencée. */
class PlaceInsuffisante(
    val besoinOctets: Long,
    val libreOctets: Long,
) : Exception("Place insuffisante : $besoinOctets octets nécessaires, $libreOctets libres.")

/** La mise à niveau a échoué ; la base a été remise exactement comme avant. */
class MiseANiveauImpossible(
    de: Int,
    vers: Int,
    cause: Throwable,
) : Exception("Mise à niveau $de → $vers impossible ; base remise comme avant.", cause)

/**
 * Ouverture d'une base AVEC mise à niveau protégée (V2_24 B.3, DA-011).
 *
 * 1. Une copie de sécurité restée d'une mise à niveau interrompue (téléphone éteint…) est remise en place d'abord.
 * 2. La version de la base est lue AVANT Room. Plus récente que l'application → refus, sans rien toucher.
 * 3. Plus ancienne → la place libre est vérifiée, puis le fichier est copié tel quel (il est déjà chiffré :
 *    la copie l'est aussi), puis Room applique les migrations.
 * 4. Succès → la copie est supprimée. Échec → la base est remise depuis la copie, rien n'est perdu.
 *
 * Le code ne dépend pas de Room : [ouvrir] construit la base et la touche (première requête), ce qui permet de
 * tester chaque cas sur le PC.
 */
class MiseANiveau(
    private val fichier: File,
    private val versionCible: Int = VERSION_BASE,
    private val espaceLibre: (File) -> Long = { it.usableSpace },
    private val supprimer: (File) -> Boolean = { it.delete() || !it.exists() },
) {
    /** Ce qui s'est passé (null : base neuve ou déjà à jour). */
    data class Rapport(
        val de: Int,
        val vers: Int,
        val millisecondes: Long,
    )

    val copie: File get() = File(fichier.parentFile, fichier.name + SUFFIXE_COPIE)

    /**
     * @param lireVersion lit la version enregistrée dans le fichier (`PRAGMA user_version`), avec la clé.
     * @param ouvrir construit la base, la touche, et la ferme lui-même s'il échoue.
     * @param fermer ferme la base ouverte, si la copie de sécurité ne peut pas être supprimée ensuite.
     */
    @Suppress("TooGenericExceptionCaught") // toute panne de migration, quelle qu'elle soit, remet la copie
    suspend fun <T> executer(
        lireVersion: () -> Int,
        fermer: (T) -> Unit = {},
        ouvrir: suspend () -> T,
    ): Pair<T, Rapport?> {
        reprendreSiInterrompue()
        val version = if (fichier.exists()) lireVersion() else 0
        if (version > versionCible) throw BaseTropRecente(version)
        if (version == versionCible || version == 0) return ouvrir() to null

        verifierPlace()
        faireLaCopie()
        var base: T
        val duree =
            try {
                measureTime { base = ouvrir() }
            } catch (e: Exception) {
                remettreLaCopie()
                throw MiseANiveauImpossible(version, versionCible, e)
            }
        // Revue de sécurité S11 : une copie restée là serait remise au prochain lancement, à la place de la base à
        // jour. Si elle ne part pas, la base est fermée et la mise à niveau échoue clairement : au prochain essai,
        // la copie est remise et la mise à niveau refaite (rien n'a été saisi entre-temps).
        supprimerLaCopieOuFermer(base, fermer, version)
        return base to Rapport(version, versionCible, duree.inWholeMilliseconds)
    }

    private fun <T> supprimerLaCopieOuFermer(
        base: T,
        fermer: (T) -> Unit,
        version: Int,
    ) {
        if (!supprimer(copie)) {
            fermer(base)
            throw MiseANiveauImpossible(version, versionCible, IOException("Copie de sécurité impossible à supprimer."))
        }
        forcerDossier(fichier)
    }

    /** Copie présente : la dernière mise à niveau ne s'est pas terminée → on repart d'elle. */
    fun reprendreSiInterrompue(): Boolean {
        File(fichier.parentFile, copie.name + ".tmp").delete() // copie à moitié faite : inutile
        // Une copie vide n'a jamais été une base : on ne la remet pas à la place de la vraie (revue de sécurité S3).
        val reprise = copie.exists() && copie.length() > 0L
        if (reprise) {
            remettreLaCopie()
        } else if (copie.exists()) {
            supprimer(copie)
        }
        return reprise
    }

    /** Besoin : la copie (taille actuelle) plus la même taille pour la base mise à niveau, plus une marge. */
    private fun verifierPlace() {
        val taille = compagnons().sumOf { it.length() }
        val besoin = 2 * taille + MARGE_OCTETS
        val libre = espaceLibre(fichier.parentFile ?: fichier)
        if (libre < besoin) throw PlaceInsuffisante(besoin, libre)
    }

    /** Le fichier de base et ses compagnons de SQLite (-wal, -shm, -journal). */
    private fun compagnons(): List<File> =
        fichier.parentFile
            ?.listFiles { f -> f.name == fichier.name || f.name.startsWith(fichier.name + "-") }
            ?.toList()
            .orEmpty()

    private fun faireLaCopie() {
        // La lecture de la version a fermé la dernière connexion : le journal (-wal) est vidé dans le fichier.
        check(compagnons().none { it.name.endsWith("-wal") && it.length() > 0 }) { "Journal non vidé : copie refusée." }
        val provisoire = File(fichier.parentFile, copie.name + ".tmp")
        // Copie forcée sur le disque AVANT le renommage, puis le renommage lui-même (revue de sécurité S3) : après
        // une coupure brutale, la copie est complète ou n'existe pas.
        FileInputStream(fichier).use { entree ->
            FileOutputStream(provisoire).use { sortie ->
                entree.copyTo(sortie)
                sortie.fd.sync()
            }
        }
        Files.move(provisoire.toPath(), copie.toPath(), StandardCopyOption.ATOMIC_MOVE)
        forcerDossier(fichier)
    }

    private fun remettreLaCopie() {
        compagnons().forEach { it.delete() }
        Files.move(copie.toPath(), fichier.toPath(), StandardCopyOption.ATOMIC_MOVE)
        forcerDossier(fichier)
    }

    /** Force sur le disque la liste des fichiers du dossier de [f] (renommage, suppression). */
    @Suppress("SwallowedException") // dossier impossible à forcer (PC sous Windows) : le contenu l'est déjà
    private fun forcerDossier(f: File) {
        val dossier = f.absoluteFile.parentFile ?: return
        try {
            FileChannel.open(dossier.toPath(), StandardOpenOption.READ).use { it.force(true) }
        } catch (_: IOException) {
            Unit
        }
    }

    companion object {
        const val SUFFIXE_COPIE = ".copie-avant-mise-a-niveau"

        /** Marge de 8 Mio pour le journal de SQLite pendant la migration. */
        const val MARGE_OCTETS = 8L * 1024 * 1024
    }
}

/** Version enregistrée dans le fichier, lue avant Room (0 : fichier vide ou jamais rempli). */
fun SQLiteConnection.versionDeLaBase(): Int =
    prepare("PRAGMA user_version").use {
        it.step()
        it.getLong(0).toInt()
    }

/** Ouvre une connexion juste le temps de lire la version, puis la ferme. */
fun SQLiteDriver.lireVersion(fichier: File): Int {
    val connexion = open(fichier.path)
    try {
        return connexion.versionDeLaBase()
    } finally {
        connexion.close()
    }
}
