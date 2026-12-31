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

    /**
     * Pilote SQLCipher pour [cle]. La forme hexadécimale donnée à SQLCipher est remise à [garderCleBrute], pour être
     * effacée au verrouillage (DA-031).
     */
    fun pilote(
        cle: ByteArray,
        garderCleBrute: (ByteArray) -> Unit = {},
    ): SQLCipherDriver {
        require(cle.size == TAILLE_CLE) { "La clé de la base doit faire $TAILLE_CLE octets." }
        bibliothequeChargee
        return SQLCipherDriver(cleBrute(cle).also(garderCleBrute), null, null)
    }

    /** Ouvre (ou crée) la base chiffrée [fichier], avec mise à niveau protégée. */
    suspend fun ouvrir(
        context: Context,
        fichier: File,
        cle: ByteArray,
        maintenantMs: Long,
        migrations: List<Migration> = MIGRATIONS,
        miseANiveau: MiseANiveau = MiseANiveau(fichier),
        garderCleBrute: (ByteArray) -> Unit = {},
    ): Pair<FinBudBase, MiseANiveau.Rapport?> {
        val pilote = pilote(cle, garderCleBrute)
        fichier.parentFile?.mkdirs()
        return miseANiveau.executer(
            lireVersion = { pilote.lireVersion(fichier) },
            ouvrir = {
                Room
                    .databaseBuilder<FinBudBase>(context, fichier.absolutePath)
                    .avecPilote(pilote, migrations)
                    .toucher(maintenantMs)
            },
            fermer = { it.close() },
        )
    }

    /**
     * 32 octets → texte `x'3fa9…'` (64 chiffres hexadécimaux), compris par SQLCipher comme clé brute. Écrit
     * directement en octets, sans passer par un `String` qu'on ne pourrait pas effacer.
     */
    internal fun cleBrute(cle: ByteArray): ByteArray {
        val brute = ByteArray(PREFIXE.length + cle.size * 2 + 1)
        var i = 0
        PREFIXE.forEach { brute[i++] = it.code.toByte() }
        cle.forEach { octet ->
            val v = octet.toInt() and OCTET
            brute[i++] = HEX[v shr DEMI_OCTET].code.toByte()
            brute[i++] = HEX[v and MASQUE_BAS].code.toByte()
        }
        brute[i] = '\''.code.toByte()
        return brute
    }

    private const val TAILLE_CLE = 32
    private const val OCTET = 0xFF
    private const val HEX = "0123456789abcdef"
    private const val PREFIXE = "x'"
    private const val DEMI_OCTET = 4
    private const val MASQUE_BAS = 0x0F
}
