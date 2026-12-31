package app.finbud.data.settings

import androidx.datastore.preferences.core.mutablePreferencesOf
import app.finbud.core.model.ReglagesAffichage
import app.finbud.core.model.Theme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class DepotReglagesTest {
    private fun nouveauChemin(): String = Files.createTempDirectory("finbud").resolve(FICHIER_REGLAGES).toString()

    @Test
    fun defautsQuandRienNestEnregistre() =
        runTest {
            assertEquals(ReglagesAffichage(), creerDepotReglages(nouveauChemin()).affichage.first())
        }

    @Test
    fun choixEnregistresEtRelus() =
        runTest {
            val depot = creerDepotReglages(nouveauChemin())
            depot.choisirTheme(Theme.SOMBRE)
            depot.choisirDaltonien(true)
            assertEquals(ReglagesAffichage(Theme.SOMBRE, daltonien = true), depot.affichage.first())
        }

    @Test
    fun valeurInconnueDonneLeDefaut() {
        val valeurs = mutablePreferencesOf(DepotReglagesDataStore.CLE_THEME to "VIOLET")
        assertEquals(Theme.AUTOMATIQUE, DepotReglagesDataStore.lire(valeurs).theme)
    }

    @Test
    fun fichierAbimeDonneLesDefauts() =
        runTest {
            val chemin = nouveauChemin()
            java.io.File(chemin).writeBytes(byteArrayOf(1, 2, 3, 4, 5))
            assertEquals(ReglagesAffichage(), creerDepotReglages(chemin).affichage.first())
        }
}
