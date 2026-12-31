package app.finbud.data.database

import androidx.room3.migration.Migration

/**
 * Toutes les migrations, de la plus ancienne à la plus récente (DA-011) :
 * écrites à la main, jamais destructives (jamais `fallbackToDestructiveMigration`). Une migration manquante ou
 * en échec arrête l'ouverture ; la base est alors remise exactement comme avant ([MiseANiveau]).
 *
 * Version 1 : aucune migration encore.
 */
val MIGRATIONS: List<Migration> = emptyList()
