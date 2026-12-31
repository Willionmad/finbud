// Types partagés par toutes les couches (aucune logique Android) : réglages, et plus tard dépenses, projets…
plugins {
    alias(libs.plugins.finbud.noyau)
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(projects.core.money)
        api(projects.core.time)
        // Flux de valeurs qui changent dans le temps (réglages, et plus tard données de la base).
        api(libs.kotlinx.coroutines.core)
    }
}
