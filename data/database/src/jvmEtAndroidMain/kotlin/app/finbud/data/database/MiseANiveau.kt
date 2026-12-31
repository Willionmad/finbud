package app.finbud.data.database

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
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
     */
    @Suppress("TooGenericExceptionCaught") // toute panne de migration, quelle qu'elle soit, remet la copie
    suspend fun <T> executer(
        lireVersion: () -> Int,
        ouvrir: suspend () -> T,
    ): Pair<T, Rapport?> {
        reprendreSiInterrompue()
        val version = if (fichier.exists()) lireVersion() else 0
        if (version > versionCible) throw BaseTropRecente(version)
        if (version == versionCible || version == 0) return ouvrir() to null

        verifierPlace()
        faireLaCopie()
        try {
            var base: T
            val duree = measureTime { base = ouvrir() }
            copie.delete()
            return base to Rapport(version, versionCible, duree.inWholeMilliseconds)
        } catch (e: Exception) {
            remettreLaCopie()
            throw MiseANiveauImpossible(version, versionCible, e)
        }
    }

    /** Copie présente : la dernière mise à niveau ne s'est pas terminée → on repart d'elle. */
    fun reprendreSiInterrompue(): Boolean {
        File(fichier.parentFile, copie.name + ".tmp").delete() // copie à moitié faite : inutile
        if (!copie.exists()) return false
        remettreLaCopie()
        return true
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
        fichier.copyTo(provisoire, overwrite = true)
        // Renommage d'un coup : la copie est complète ou n'existe pas.
        Files.move(provisoire.toPath(), copie.toPath(), StandardCopyOption.ATOMIC_MOVE)
    }

    private fun remettreLaCopie() {
        compagnons().forEach { it.delete() }
        Files.move(copie.toPath(), fichier.toPath(), StandardCopyOption.ATOMIC_MOVE)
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
