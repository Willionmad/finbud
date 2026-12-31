package app.finbud.data.settings

import androidx.datastore.preferences.core.mutablePreferencesOf
import app.finbud.core.model.DelaiVerrouillage
import app.finbud.core.model.ReglagesAffichage
import app.finbud.core.model.ReglagesSecurite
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
    fun reglagesDeSecuriteEnregistresEtRelus() =
        runTest {
            val depot = creerDepotReglages(nouveauChemin())
            assertEquals(ReglagesSecurite(), depot.securite.first())
            depot.choisirDelai(DelaiVerrouillage.QUINZE_MINUTES)
            depot.choisirMasquerMontants(false)
            val attendu = ReglagesSecurite(DelaiVerrouillage.QUINZE_MINUTES, masquerMontants = false)
            assertEquals(attendu, depot.securite.first())
            assertEquals(ReglagesAffichage(), depot.affichage.first(), "l'affichage ne change pas")
            val inconnu = mutablePreferencesOf(DepotReglagesDataStore.CLE_DELAI to "JAMAIS")
            assertEquals(DelaiVerrouillage.UNE_MINUTE, DepotReglagesDataStore.lireSecurite(inconnu).delai)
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
