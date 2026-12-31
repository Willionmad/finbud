package app.finbud.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import app.finbud.core.model.DelaiVerrouillage
import app.finbud.core.model.DepotReglages
import app.finbud.core.model.ReglagesAffichage
import app.finbud.core.model.ReglagesSecurite
import app.finbud.core.model.Theme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import okio.IOException
import okio.Path.Companion.toPath

/** Nom du fichier de réglages, dans le dossier privé de l'application. */
const val FICHIER_REGLAGES = "reglages-affichage.preferences_pb"

/**
 * Réglages d'affichage et de sécurité gardés dans un petit fichier de réglages d'Android (DataStore, DA-025,
 * DA-031). Non chiffré : thème, mode daltonien, délai de verrouillage et montants masqués ne sont pas des données
 * personnelles, et le délai doit se lire sans la base. Un fichier illisible redonne les réglages par défaut au
 * lieu de bloquer l'application.
 */
class DepotReglagesDataStore(
    private val magasin: DataStore<Preferences>,
) : DepotReglages {
    private val valeurs: Flow<Preferences> =
        magasin.data.catch { erreur -> if (erreur is IOException) emit(emptyPreferences()) else throw erreur }

    override val affichage: Flow<ReglagesAffichage> = valeurs.map { lire(it) }

    override val securite: Flow<ReglagesSecurite> = valeurs.map { lireSecurite(it) }

    override suspend fun choisirTheme(theme: Theme) {
        magasin.edit { it[CLE_THEME] = theme.name }
    }

    override suspend fun choisirDaltonien(actif: Boolean) {
        magasin.edit { it[CLE_DALTONIEN] = actif }
    }

    override suspend fun choisirDelai(delai: DelaiVerrouillage) {
        magasin.edit { it[CLE_DELAI] = delai.name }
    }

    override suspend fun choisirMasquerMontants(actif: Boolean) {
        magasin.edit { it[CLE_MASQUER] = actif }
    }

    internal companion object {
        val CLE_THEME = stringPreferencesKey("theme")
        val CLE_DALTONIEN = booleanPreferencesKey("daltonien")
        val CLE_DELAI = stringPreferencesKey("delai_verrouillage")
        val CLE_MASQUER = booleanPreferencesKey("masquer_montants")

        /** Valeur inconnue (version future, fichier abîmé) = réglage par défaut. */
        fun lire(valeurs: Preferences): ReglagesAffichage {
            val defaut = ReglagesAffichage()
            return ReglagesAffichage(
                theme = Theme.entries.firstOrNull { it.name == valeurs[CLE_THEME] } ?: defaut.theme,
                daltonien = valeurs[CLE_DALTONIEN] ?: defaut.daltonien,
            )
        }

        fun lireSecurite(valeurs: Preferences): ReglagesSecurite {
            val defaut = ReglagesSecurite()
            return ReglagesSecurite(
                delai = DelaiVerrouillage.entries.firstOrNull { it.name == valeurs[CLE_DELAI] } ?: defaut.delai,
                masquerMontants = valeurs[CLE_MASQUER] ?: defaut.masquerMontants,
            )
        }
    }
}

/** Crée le dépôt sur un fichier (chemin absolu fourni par l'application). Une seule fois par fichier. */
fun creerDepotReglages(chemin: String): DepotReglages =
    DepotReglagesDataStore(PreferenceDataStoreFactory.createWithPath(produceFile = { chemin.toPath() }))
