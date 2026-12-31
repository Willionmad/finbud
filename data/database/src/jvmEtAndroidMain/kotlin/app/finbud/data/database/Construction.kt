package app.finbud.data.database

import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

/**
 * Termine la préparation de la base avec le pilote choisi : migrations écrites à la main seulement
 * (jamais de migration destructive), requêtes hors du fil de l'écran.
 */
fun RoomDatabase.Builder<FinBudBase>.avecPilote(
    pilote: SQLiteDriver,
    migrations: List<Migration> = MIGRATIONS,
): FinBudBase =
    setDriver(pilote)
        .addMigrations(*migrations.toTypedArray())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()

/**
 * Room n'ouvre vraiment la base qu'à la première requête : on la pose tout de suite (migrations comprises),
 * et on écrit la ligne d'informations au premier lancement. En cas d'échec, la base est fermée.
 */
@Suppress("TooGenericExceptionCaught") // quelle que soit l'erreur, la base est fermée puis l'erreur repart
suspend fun FinBudBase.toucher(maintenantMs: Long): FinBudBase {
    try {
        infos().creerSiAbsente(InfosBase(creeeLeMs = maintenantMs, versionALaCreation = VERSION_BASE))
        checkNotNull(infos().lire()) { "Ligne d'informations absente." }
    } catch (e: Exception) {
        close()
        throw e
    }
    return this
}
