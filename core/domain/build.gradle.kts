// Noyau : les règles de calcul A23 (V2_13), pures et testées au centime. Rempli à l'étape 4.
plugins {
    alias(libs.plugins.finbud.noyau)
}

kotlin {
    sourceSets.commonMain.dependencies {
        api(projects.core.model)
    }
}
