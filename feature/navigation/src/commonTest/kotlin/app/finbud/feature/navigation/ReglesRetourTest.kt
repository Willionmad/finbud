package app.finbud.feature.navigation

import app.finbud.feature.navigation.Destination.ACCUEIL
import app.finbud.feature.navigation.Destination.CALENDRIER
import app.finbud.feature.navigation.Destination.CHARGES
import app.finbud.feature.navigation.Destination.CREER_FOYER
import app.finbud.feature.navigation.Destination.DEPENSES_COMMUNES
import app.finbud.feature.navigation.Destination.DETAIL_CHARGE
import app.finbud.feature.navigation.Destination.DETAIL_DEPENSE
import app.finbud.feature.navigation.Destination.FOYERS
import app.finbud.feature.navigation.Destination.HISTORIQUE_COMMUNES
import app.finbud.feature.navigation.Destination.LISTE_DEPENSES
import app.finbud.feature.navigation.Destination.NOTIFICATIONS
import app.finbud.feature.navigation.Destination.PARAMETRES
import app.finbud.feature.navigation.Destination.PROFIL
import app.finbud.feature.navigation.Destination.PROJETS
import app.finbud.feature.navigation.Destination.REGLER_SOLDE
import app.finbud.feature.navigation.Destination.REJOINDRE_FOYER
import app.finbud.feature.navigation.Destination.SAISIE_EXPRESS
import app.finbud.feature.navigation.Destination.STATISTIQUES
import app.finbud.feature.navigation.Destination.VISEUR
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** Scénarios du journal (A7, A8, A9) et de US-NAV-06 : chaque appui sur ← et l'écran où l'on arrive. */
class ReglesRetourTest {
    /** Ouvre les écrans dans l'ordre (le premier est un onglet), puis appuie sur ← jusqu'à quitter. */
    private fun parcours(vararg ecrans: Destination): List<List<Destination>> {
        var pile = PileNavigation.depart().choisirOnglet(ecrans.first())
        ecrans.drop(1).forEach { pile = pile.ouvrir(it) }
        val etapes = mutableListOf<List<Destination>>()
        var suivante: PileNavigation? = pile.retour()
        while (suivante != null) {
            etapes += suivante.entrees.map { it.destination }
            suivante = suivante.retour()
        }
        return etapes
    }

    @Test
    fun aLaRacineDeLAccueilOnQuitte() {
        assertEquals(Retour.Quitter, ReglesRetour.retour(listOf(ACCUEIL)))
        assertNull(PileNavigation.depart().retour())
    }

    @Test
    fun racineDUnAutreOngletRameneALAccueil() {
        listOf(PROJETS, STATISTIQUES, PROFIL).forEach { onglet ->
            assertEquals(listOf(listOf(ACCUEIL)), parcours(onglet))
        }
    }

    @Test
    fun depuisLAccueilToutRevientALAccueil() {
        // A7 : accueil → 6.7 → 6.8, ← ramène directement à l'accueil.
        assertEquals(listOf(listOf(ACCUEIL)), parcours(ACCUEIL, CHARGES, DETAIL_CHARGE))
    }

    @Test
    fun horsDeLAccueilOnRevientALEcranPrecedent() {
        assertEquals(
            listOf(listOf(PROFIL, PARAMETRES), listOf(PROFIL), listOf(ACCUEIL)),
            parcours(PROFIL, PARAMETRES, Destination.PARAMETRES_AVANCES),
        )
    }

    @Test
    fun calendrierPuisDetailRevientAuCalendrier() {
        assertEquals(
            listOf(listOf(ACCUEIL, CALENDRIER), listOf(ACCUEIL)),
            parcours(ACCUEIL, CALENDRIER, DETAIL_DEPENSE),
        )
    }

    @Test
    fun saisieExpressOuverteDepuisLaListeRevientALaListe() {
        assertEquals(
            listOf(listOf(ACCUEIL, LISTE_DEPENSES), listOf(ACCUEIL)),
            parcours(ACCUEIL, LISTE_DEPENSES, SAISIE_EXPRESS),
        )
    }

    @Test
    fun depensesCommunesSontUnFilDAriane() {
        assertEquals(
            listOf(
                listOf(ACCUEIL, FOYERS, DEPENSES_COMMUNES),
                listOf(ACCUEIL, FOYERS),
                listOf(ACCUEIL),
            ),
            parcours(ACCUEIL, FOYERS, DEPENSES_COMMUNES, REGLER_SOLDE),
        )
        assertEquals(
            listOf(ACCUEIL, FOYERS, DEPENSES_COMMUNES),
            parcours(ACCUEIL, FOYERS, DEPENSES_COMMUNES, HISTORIQUE_COMMUNES).first(),
        )
        assertEquals(
            listOf(ACCUEIL, FOYERS, DEPENSES_COMMUNES),
            parcours(ACCUEIL, FOYERS, DEPENSES_COMMUNES, DETAIL_DEPENSE).first(),
        )
        assertEquals(listOf(ACCUEIL, FOYERS), parcours(ACCUEIL, FOYERS, CREER_FOYER).first())
        assertEquals(listOf(ACCUEIL, FOYERS), parcours(ACCUEIL, FOYERS, REJOINDRE_FOYER).first())
    }

    @Test
    fun toutCeQuiEstOuvertDepuisLesNotificationsYRevient() {
        assertEquals(
            listOf(listOf(ACCUEIL, NOTIFICATIONS), listOf(ACCUEIL)),
            parcours(ACCUEIL, NOTIFICATIONS, PARAMETRES),
        )
    }

    @Test
    fun leScanSOuvreParDessusEtYRevient() {
        assertEquals(listOf(listOf(PROJETS), listOf(ACCUEIL)), parcours(PROJETS, VISEUR))
        assertEquals(listOf(listOf(ACCUEIL)), parcours(ACCUEIL, VISEUR))
    }

    @Test
    fun lesOngletsRepartentDeZero() {
        val pile =
            PileNavigation
                .depart()
                .ouvrir(CHARGES)
                .ouvrir(DETAIL_CHARGE)
                .ouvrir(PROFIL)
        assertEquals(listOf(PROFIL), pile.entrees.map { it.destination })
        val encore = pile.ouvrir(PARAMETRES).choisirOnglet(PROFIL)
        assertEquals(listOf(PROFIL), encore.entrees.map { it.destination })
        assertEquals(PROFIL, encore.onglet)
    }

    @Test
    fun lAffichageMontreLEcranDArriveeSousLEcranCourant() {
        val pile = PileNavigation.depart().ouvrir(CHARGES).ouvrir(DETAIL_CHARGE)
        assertEquals(listOf(ACCUEIL, DETAIL_CHARGE), pile.pourAffichage().map { it.destination })
        assertEquals(pile.retour()!!.entrees.first(), pile.pourAffichage().first())
        val profil = PileNavigation.depart().choisirOnglet(PROFIL)
        // Le futur accueil a déjà son numéro : l'aperçu du geste et l'arrivée sont le même écran.
        assertEquals(profil.retour()!!.entrees, profil.pourAffichage().dropLast(1))
        assertEquals(listOf(ACCUEIL), PileNavigation.depart().pourAffichage().map { it.destination })
    }

    @Test
    fun chaqueOuvertureAUnNumeroUnique() {
        val pile = PileNavigation.depart().ouvrir(CHARGES).ouvrir(CHARGES)
        assertEquals(
            3,
            pile.entrees
                .map { it.id }
                .toSet()
                .size,
        )
    }

    @Test
    fun laPileSeGardeEnTexte() {
        val pile = PileNavigation.depart().ouvrir(FOYERS).ouvrir(DEPENSES_COMMUNES)
        assertEquals(pile, PileNavigation.depuisTexte(pile.enTexte()))
        assertEquals(PileNavigation.depart(), PileNavigation.depuisTexte("n'importe quoi"))
        assertEquals(PileNavigation.depart(), PileNavigation.depuisTexte("3;INCONNU:1"))
    }

    @Test
    fun unePileCommenceToujoursParUnOnglet() {
        assertFailsWith<IllegalArgumentException> { PileNavigation(listOf(Entree(CHARGES, 0)), 1) }
        assertFailsWith<IllegalArgumentException> { PileNavigation(emptyList(), 0) }
        assertFailsWith<IllegalArgumentException> { PileNavigation.depart().choisirOnglet(CHARGES) }
        assertFailsWith<IllegalArgumentException> { ReglesRetour.retour(emptyList()) }
    }
}
