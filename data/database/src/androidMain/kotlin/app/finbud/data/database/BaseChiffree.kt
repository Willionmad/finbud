package app.finbud.data.database

import android.content.Context
import androidx.room3.Room
import androidx.room3.migration.Migration
import net.zetetic.database.sqlcipher.driver.SQLCipherDriver
import java.io.File

/**
 * Pilote SQLCipher (V2_24 B.1) : chaque page du fichier est chiffrée avec la clé de la base.
 *
 * La clé est passée en « clé brute » (format `x'…'`) : elle est déjà tirée au hasard sur 256 bits, SQLCipher n'a
 * donc pas besoin de la renforcer, ce qui évite environ 0,5 s à chaque ouverture.
 */
object BaseChiffree {
    const val NOM_FICHIER = "finbud.db"

    private val bibliothequeChargee by lazy { System.loadLibrary("sqlcipher") }

    fun pilote(cle: ByteArray): SQLCipherDriver {
        require(cle.size == TAILLE_CLE) { "La clé de la base doit faire $TAILLE_CLE octets." }
        bibliothequeChargee
        return SQLCipherDriver(cleBrute(cle), null, null)
    }

    /** Ouvre (ou crée) la base chiffrée [fichier], avec mise à niveau protégée. */
    suspend fun ouvrir(
        context: Context,
        fichier: File,
        cle: ByteArray,
        maintenantMs: Long,
        migrations: List<Migration> = MIGRATIONS,
        miseANiveau: MiseANiveau = MiseANiveau(fichier),
    ): Pair<FinBudBase, MiseANiveau.Rapport?> {
        val pilote = pilote(cle)
        fichier.parentFile?.mkdirs()
        return miseANiveau.executer(
            lireVersion = { pilote.lireVersion(fichier) },
            ouvrir = {
                Room
                    .databaseBuilder<FinBudBase>(context, fichier.absolutePath)
                    .avecPilote(pilote, migrations)
                    .toucher(maintenantMs)
            },
        )
    }

    /** 32 octets → texte `x'3fa9…'` (64 chiffres hexadécimaux), compris par SQLCipher comme clé brute. */
    private fun cleBrute(cle: ByteArray): ByteArray {
        val hex = cle.joinToString("") { (it.toInt() and OCTET).toString(BASE_16).padStart(2, '0') }
        return "x'$hex'".toByteArray(Charsets.US_ASCII)
    }

    private const val TAILLE_CLE = 32
    private const val OCTET = 0xFF
    private const val BASE_16 = 16
}
