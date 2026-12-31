package app.finbud.data.database

import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.test.runTest
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Mise à niveau protégée (DA-011), sur le PC avec un SQLite ordinaire. */
class MiseANiveauTest {
    private val dossier = Files.createTempDirectory("finbud-mise-a-niveau").toFile()
    private val fichier = File(dossier, "base.db")
    private val pilote = BundledSQLiteDriver()

    @AfterTest
    fun nettoyer() {
        dossier.deleteRecursively()
    }

    /** Fabrique un fichier SQLite à la [version] donnée, avec une ligne témoin. */
    private fun baseALaVersion(version: Int) {
        pilote.open(fichier.path).apply {
            execSQL("CREATE TABLE temoin (valeur TEXT)")
            execSQL("INSERT INTO temoin VALUES ('donnée précieuse')")
            execSQL("PRAGMA user_version = $version")
            close()
        }
    }

    private fun executerSql(sql: String) =
        pilote.open(fichier.path).apply {
            execSQL(sql)
            close()
        }

    @Test
    fun baseAbsenteOuvertureDirecte() =
        runTest {
            val (resultat, rapport) = MiseANiveau(fichier).executer({ error("pas de lecture") }) { "ouverte" }
            assertEquals("ouverte", resultat)
            assertNull(rapport)
        }

    @Test
    fun baseAJourSansCopie() =
        runTest {
            baseALaVersion(1)
            val (_, rapport) = MiseANiveau(fichier, versionCible = 1).executer({ pilote.lireVersion(fichier) }) { }
            assertNull(rapport)
        }

    @Test
    fun baseDUneVersionFutureRefuseeSansYToucher() =
        runTest {
            baseALaVersion(5)
            val avant = fichier.readBytes()
            val erreur =
                assertFailsWith<BaseTropRecente> {
                    MiseANiveau(
                        fichier,
                        versionCible = 1,
                    ).executer({ pilote.lireVersion(fichier) }) { error("ouverte !") }
                }
            assertEquals(5, erreur.version)
            assertContentEquals(avant, fichier.readBytes())
        }

    @Test
    fun miseANiveauReussieCopieSupprimee() =
        runTest {
            baseALaVersion(1)
            val miseANiveau = MiseANiveau(fichier, versionCible = 2)
            val (_, rapport) =
                miseANiveau.executer({ pilote.lireVersion(fichier) }) {
                    assertTrue(miseANiveau.copie.exists(), "la copie doit exister pendant la migration")
                    executerSql("PRAGMA user_version = 2")
                }
            assertEquals(1, rapport?.de)
            assertEquals(2, rapport?.vers)
            assertFalse(miseANiveau.copie.exists())
            assertEquals(2, pilote.lireVersion(fichier))
        }

    @Test
    fun migrationEnPanneBaseRemiseCommeAvant() =
        runTest {
            baseALaVersion(1)
            val avant = fichier.readBytes()
            val miseANiveau = MiseANiveau(fichier, versionCible = 2)
            assertFailsWith<MiseANiveauImpossible> {
                miseANiveau.executer({ pilote.lireVersion(fichier) }) {
                    executerSql("DROP TABLE temoin") // la migration abîme la base…
                    error("migration en panne") // … puis échoue
                }
            }
            assertContentEquals(avant, fichier.readBytes())
            assertFalse(miseANiveau.copie.exists())
        }

    @Test
    fun placeInsuffisanteRienNEstCommence() =
        runTest {
            baseALaVersion(1)
            val avant = fichier.readBytes()
            val miseANiveau = MiseANiveau(fichier, versionCible = 2, espaceLibre = { 1024 })
            val erreur =
                assertFailsWith<PlaceInsuffisante> {
                    miseANiveau.executer({ pilote.lireVersion(fichier) }) { error("commencée !") }
                }
            assertEquals(1024, erreur.libreOctets)
            assertTrue(erreur.besoinOctets > MiseANiveau.MARGE_OCTETS)
            assertFalse(miseANiveau.copie.exists())
            assertContentEquals(avant, fichier.readBytes())
        }

    @Test
    fun miseANiveauInterrompueOnRepartDeLaCopie() =
        runTest {
            baseALaVersion(1)
            val avant = fichier.readBytes()
            val miseANiveau = MiseANiveau(fichier, versionCible = 1)
            fichier.copyTo(miseANiveau.copie)
            File(dossier, miseANiveau.copie.name + ".tmp").writeText("copie à moitié faite")
            executerSql("DROP TABLE temoin") // le téléphone s'est éteint en pleine migration
            miseANiveau.executer({ pilote.lireVersion(fichier) }) { }
            assertContentEquals(avant, fichier.readBytes())
            assertFalse(miseANiveau.copie.exists())
            assertFalse(File(dossier, miseANiveau.copie.name + ".tmp").exists())
        }

    @Test
    fun copieImpossibleASupprimerEchecClairPuisReprise() =
        runTest {
            // Revue de sécurité S11 : la migration réussit mais la copie ne part pas. Échec clair, base fermée…
            baseALaVersion(1)
            var fermee = false
            val bloquee = MiseANiveau(fichier, versionCible = 2, supprimer = { false })
            assertFailsWith<MiseANiveauImpossible> {
                bloquee.executer({ pilote.lireVersion(fichier) }, fermer = { fermee = true }) {
                    executerSql("PRAGMA user_version = 2")
                }
            }
            assertTrue(fermee, "la base ouverte doit être fermée")
            assertTrue(bloquee.copie.exists())
            // … puis, au lancement suivant, la copie est remise et la mise à niveau refaite : rien n'est perdu.
            val miseANiveau = MiseANiveau(fichier, versionCible = 2)
            val (_, rapport) =
                miseANiveau.executer(
                    { pilote.lireVersion(fichier) },
                ) { executerSql("PRAGMA user_version = 2") }
            assertEquals(1, rapport?.de)
            assertFalse(miseANiveau.copie.exists())
            assertEquals(2, pilote.lireVersion(fichier))
        }

    @Test
    fun copieVideJamaisRemiseALaPlaceDeLaBase() =
        runTest {
            // Revue de sécurité S3 : après une coupure brutale, une copie vide ne doit pas remplacer la vraie base.
            baseALaVersion(1)
            val avant = fichier.readBytes()
            val miseANiveau = MiseANiveau(fichier, versionCible = 1)
            miseANiveau.copie.writeBytes(ByteArray(0))
            assertFalse(miseANiveau.reprendreSiInterrompue())
            assertContentEquals(avant, fichier.readBytes())
            assertFalse(miseANiveau.copie.exists())
        }
}
