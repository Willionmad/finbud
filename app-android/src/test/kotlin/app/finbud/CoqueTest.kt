package app.finbud

import app.finbud.core.model.Langue
import app.finbud.core.model.Theme
import app.finbud.designsystem.theme.ChoixTheme
import app.finbud.feature.navigation.Destination
import app.finbud.feature.profil.LigneProfil
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CoqueTest {
    @Test
    fun langueLueDepuisAndroid() {
        assertEquals(Langue.TELEPHONE, langueDepuisEtiquette(""))
        assertEquals(Langue.FRANCAIS, langueDepuisEtiquette("fr"))
        assertEquals(Langue.FRANCAIS, langueDepuisEtiquette("fr-CA,en"))
        assertEquals(Langue.ANGLAIS, langueDepuisEtiquette("en-GB"))
        assertEquals(Langue.TELEPHONE, langueDepuisEtiquette("de-DE"))
    }

    @Test
    fun langueDonneeAAndroid() {
        assertNull(etiquettePour(Langue.TELEPHONE))
        assertEquals("fr", etiquettePour(Langue.FRANCAIS))
        assertEquals("en", etiquettePour(Langue.ANGLAIS))
        Langue.entries.filter { it != Langue.TELEPHONE }.forEach {
            assertEquals(it, langueDepuisEtiquette(etiquettePour(it)!!))
        }
    }

    @Test
    fun themeEnregistreVersThemeAffiche() {
        assertEquals(
            listOf(ChoixTheme.CLAIR, ChoixTheme.SOMBRE, ChoixTheme.AUTOMATIQUE),
            Theme.entries.map(::choixTheme),
        )
    }

    @Test
    fun chaqueLigneDuProfilOuvreSonEcran() {
        assertEquals(
            listOf(
                Destination.SECURITE,
                Destination.ABONNEMENT,
                Destination.PARAMETRES,
                Destination.PARAMETRES_AVANCES,
                Destination.SAUVEGARDE,
                Destination.AIDE,
            ),
            LigneProfil.entries.map(::destinationDe),
        )
    }
}
