package app.finbud.data.database

import androidx.room3.ConstructedBy
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor

/**
 * Version actuelle du schéma de la base. Toute modification de la base = numéro suivant, migration écrite à la
 * main dans [MIGRATIONS], testée depuis toutes les versions précédentes (DA-011).
 */
const val VERSION_BASE = 1

/**
 * Version 1 (DA-028) : une seule table technique, une seule ligne. Les vraies données (dépenses, projets…)
 * arriveront avec leurs écrans, chacune par une migration.
 */
@Entity(tableName = "infos_base")
data class InfosBase(
    @PrimaryKey val id: Int = LIGNE_UNIQUE,
    /** Date de création de la base, en millisecondes depuis 1970 (UTC). */
    val creeeLeMs: Long,
    /** Version du schéma lors de la création (1 pour toutes les bases créées par ce lot). */
    val versionALaCreation: Int,
) {
    companion object {
        const val LIGNE_UNIQUE = 1
    }
}

@Dao
interface InfosBaseDao {
    /** Écrit la ligne au premier lancement ; ne fait rien si elle existe déjà. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun creerSiAbsente(infos: InfosBase)

    @Query("SELECT * FROM infos_base WHERE id = 1")
    suspend fun lire(): InfosBase?
}

/**
 * La base de FinBud. Le « pilote » décide comment le fichier est lu et écrit : SQLCipher (chiffré) sur le
 * téléphone, SQLite ordinaire dans les tests sur le PC. Le reste du code ne change pas.
 */
@Database(entities = [InfosBase::class], version = VERSION_BASE, exportSchema = true)
@ConstructedBy(FinBudBaseConstructeur::class)
abstract class FinBudBase : RoomDatabase() {
    abstract fun infos(): InfosBaseDao
}

/** Fabrique de la base, écrite par Room à la compilation. */
@Suppress("KotlinNoActualForExpect")
expect object FinBudBaseConstructeur : RoomDatabaseConstructor<FinBudBase> {
    override fun initialize(): FinBudBase
}
