package app.finbud.buildlogic

import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** La règle des couches (V2_24 C.1) : chaque cas permis ou interdit. */
class CouchesFinBudTest {
    private fun permis(
        source: String,
        cible: String,
    ) = assertNull(CouchesFinBud.refus(source, cible), "$source → $cible devrait être permis")

    private fun interdit(
        source: String,
        cible: String,
    ) = assertNotNull(CouchesFinBud.refus(source, cible), "$source → $cible devrait être interdit")

    @Test fun leNoyauNeDependQueDuNoyau() {
        permis(":core:domain", ":core:money")
        permis(":core:model", ":core:time")
        interdit(":core:domain", ":data:database")
        interdit(":core:money", ":designsystem")
        interdit(":core:domain", ":feature:accueil")
        interdit(":core:money", ":app-android")
    }

    @Test fun lesDonneesDependentDuNoyauEtDesDonnees() {
        permis(":data:database", ":core:model")
        permis(":data:database", ":data:crypto")
        interdit(":data:database", ":designsystem")
        interdit(":data:sync", ":feature:foyer")
        interdit(":data:crypto", ":app-android")
    }

    @Test fun leDesignSystemNeVoitQueLesMontantsEtLesDates() {
        permis(":designsystem", ":core:money")
        permis(":designsystem", ":core:time")
        interdit(":designsystem", ":core:domain")
        interdit(":designsystem", ":data:database")
        interdit(":designsystem", ":feature:accueil")
    }

    @Test fun unEcranNeLitJamaisLaBaseDirectement() {
        permis(":feature:accueil", ":core:domain")
        permis(":feature:accueil", ":designsystem")
        interdit(":feature:accueil", ":data:database")
        interdit(":feature:accueil", ":feature:projets")
        interdit(":feature:accueil", ":app-android")
    }

    @Test fun laCoqueAndroidAssembleTout() {
        permis(":app-android", ":data:database")
        permis(":app-android", ":feature:accueil")
    }

    @Test fun unModuleInconnuNePeutRienFaire() {
        interdit(":outil", ":core:money")
    }

    @Test fun unModuleSeVoitLuiMeme() {
        permis(":core:money", ":core:money")
        permis(":designsystem", ":designsystem")
    }
}
