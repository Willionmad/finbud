package app.finbud.data.database

import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Schéma version 1 (DA-028), sur le PC avec un SQLite ordinaire (le chiffrement se teste sur le Pixel). */
class FinBudBaseTest {
    private val dossier = Files.createTempDirectory("finbud-base").toFile()
    private val fichier = File(dossier, "finbud.db")

    @AfterTest
    fun nettoyer() {
        dossier.deleteRecursively()
    }

    private suspend fun ouvrir(maintenantMs: Long): FinBudBase =
        MiseANiveau(fichier)
            .executer({ BundledSQLiteDriver().lireVersion(fichier) }) {
                Room
                    .databaseBuilder<FinBudBase>(name = fichier.path)
                    .avecPilote(BundledSQLiteDriver())
                    .toucher(maintenantMs)
            }.first

    @Test
    fun baseCreeePuisRouverteSansPerdreSaDateDeCreation() =
        runTest {
            ouvrir(maintenantMs = 1_000).close()
            val base = ouvrir(maintenantMs = 2_000)
            val infos = base.infos().lire()
            base.close()
            assertEquals(1_000, infos?.creeeLeMs)
            assertEquals(1, infos?.versionALaCreation)
            assertEquals(1, BundledSQLiteDriver().lireVersion(fichier))
        }

    @Test
    fun schemaVersion1GardeDansGit() {
        val schema = File("schemas/app.finbud.data.database.FinBudBase/1.json")
        assertTrue(schema.exists(), "schéma exporté absent : ${schema.absolutePath}")
        assertTrue(schema.readText().contains("infos_base"))
    }

    @Test
    fun aucuneMigrationPourLInstant() {
        assertEquals(1, VERSION_BASE)
        assertTrue(MIGRATIONS.isEmpty())
    }
}
