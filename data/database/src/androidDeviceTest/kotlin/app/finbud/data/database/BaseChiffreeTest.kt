package app.finbud.data.database

import android.content.Context
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.finbud.core.model.EtatBase
import app.finbud.core.model.ProblemeBase
import app.finbud.data.crypto.DemandeEmpreinte
import app.finbud.data.crypto.HorlogeAndroid
import app.finbud.data.crypto.ReglagesArgon2id
import app.finbud.data.crypto.Trousseau
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.SecureRandom
import javax.crypto.Cipher
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.measureTime

/**
 * Tests SUR LE PIXEL : vrai SQLCipher et vrai Keystore, dans l'application de test (les données de FinBud ne
 * sont pas touchées). Clés et fichiers de test ont leur propre nom.
 */
@RunWith(AndroidJUnit4::class)
class BaseChiffreeTest {
    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val dossier = File(context.noBackupFilesDir, "tests-base")
    private val fichier = File(dossier, "test.db")

    // Réglages minimum OWASP pour aller vite ; les réglages de FinBud sont mesurés à part (CoffreTest).
    private val trousseau =
        Trousseau(
            dossier,
            prefixe = "test-base",
            horloge = HorlogeAndroid(context.contentResolver),
            reglages = ReglagesArgon2id.MINIMUM_OWASP,
        )
    private val session = SessionBase()

    /** Fausse fenêtre d'empreinte : toujours annulée (le vrai doigt se teste à la main, lot 6). */
    private val sansEmpreinte =
        object : DemandeEmpreinte {
            override fun disponible() = false

            override suspend fun demander(outil: Cipher): Cipher? = null
        }

    private fun nouvelleCle() = ByteArray(32).also { SecureRandom().nextBytes(it) }

    private fun service(s: SessionBase = SessionBase()) =
        ServiceBaseAndroid(context, trousseau, sansEmpreinte, s, fichier, horloge = { 1_000 })

    @Before
    fun preparer() {
        trousseau.effacer()
        dossier.deleteRecursively()
        dossier.mkdirs()
    }

    @After
    fun nettoyer() {
        trousseau.effacer()
        dossier.deleteRecursively()
    }

    @Test
    fun leFichierNEstPasUnSqliteOrdinaire() =
        runTest {
            BaseChiffree.ouvrir(context, fichier, nouvelleCle(), 1_000).first.close()
            val debut = fichier.readBytes().copyOf(16).decodeToString()
            assertFalse(debut.startsWith("SQLite format 3"), "le fichier est lisible en clair")
        }

    @Test
    fun mauvaiseCleRefusee() =
        runTest {
            BaseChiffree.ouvrir(context, fichier, nouvelleCle(), 1_000).first.close()
            assertFailsWith<Exception> { BaseChiffree.pilote(nouvelleCle()).lireVersion(fichier) }
        }

    @Test
    fun bonneCleRouvreLaBase() =
        runTest {
            val cle = nouvelleCle()
            BaseChiffree.ouvrir(context, fichier, cle, 1_000).first.close()
            var base: FinBudBase
            val duree = measureTime { base = BaseChiffree.ouvrir(context, fichier, cle, 2_000).first }
            assertEquals(1_000, base.infos().lire()?.creeeLeMs)
            base.close()
            println("FinBud : réouverture de la base chiffrée en ${duree.inWholeMilliseconds} ms")
        }

    @Test
    fun serviceCreeLaCleEtLaBaseAuPremierLancementPuisLesRouvre() =
        runTest {
            assertEquals(EtatBase.Prete, service().ouvrir())
            assertTrue(trousseau.cleExiste())
            assertTrue(fichier.exists())
            val second = service(session)
            assertEquals(EtatBase.Prete, second.ouvrir())
            assertEquals(EtatBase.Prete, second.ouvrir()) // déjà ouverte : sans effet
            session.ouverte?.close()
        }

    @Test
    fun cleDisparueRienNEstEfface() =
        runTest {
            service(session).ouvrir()
            session.ouverte?.close()
            val avant = fichier.readBytes()
            trousseau.effacer() // crypto-effacement : la clé n'existe plus
            assertEquals(EtatBase.Impossible(ProblemeBase.CLE_ILLISIBLE), service().ouvrir())
            assertContentEquals(avant, fichier.readBytes())
            assertFalse(trousseau.cleExiste(), "une nouvelle clé a été créée par-dessus la base")
        }

    @Test
    fun baseDUneVersionFutureRefusee() =
        runTest {
            service(session).ouvrir()
            session.ouverte?.close()
            val pilote = BaseChiffree.pilote(trousseau.ouvrirSansGeste())
            pilote.open(fichier.path).apply {
                execSQL("PRAGMA user_version = 99")
                close()
            }
            assertEquals(EtatBase.Impossible(ProblemeBase.BASE_TROP_RECENTE), service().ouvrir())
        }

    @Test
    fun migrationEnPanneSurBaseChiffreeRemiseCommeAvant() =
        runTest {
            val cle = nouvelleCle()
            BaseChiffree.ouvrir(context, fichier, cle, 1_000).first.close()
            val miseANiveau = MiseANiveau(fichier, versionCible = 2)
            assertFailsWith<MiseANiveauImpossible> {
                miseANiveau.executer({ BaseChiffree.pilote(cle).lireVersion(fichier) }) {
                    BaseChiffree.pilote(cle).open(fichier.path).apply {
                        execSQL("DROP TABLE infos_base")
                        close()
                    }
                    error("migration en panne")
                }
            }
            // Octets différents (SQLCipher rechiffre chaque page écrite avec un nouveau numéro aléatoire) : on vérifie
            // donc le CONTENU. La table détruite par la migration en panne est revenue, avec sa date de création.
            assertFalse(miseANiveau.copie.exists())
            assertEquals(1, BaseChiffree.pilote(cle).lireVersion(fichier))
            val base = BaseChiffree.ouvrir(context, fichier, cle, 2_000).first
            assertEquals(1_000, base.infos().lire()?.creeeLeMs)
            base.close()
        }
}
