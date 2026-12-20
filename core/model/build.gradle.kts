// Noyau : les objets du métier (dépense, charge, projet…, V2_04 §3.3). Rempli à partir de l'étape 4.
plugins {
    alias(libs.plugins.finbud.noyau)
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(projects.core.money)
        api(projects.core.time)
    }
}
