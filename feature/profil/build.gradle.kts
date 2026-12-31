// Profil (6.1) et Paramètres (6.13) : étape 3, lot 3 (section Affichage seulement).
plugins {
    alias(libs.plugins.finbud.rubrique)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.designsystem)
            implementation(projects.core.model)
            implementation(libs.compose.components.resources)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.junit)
            implementation(libs.robolectric)
            implementation(libs.roborazzi)
            implementation(libs.roborazzi.compose)
            implementation(libs.androidx.compose.ui.test.junit4)
            implementation(libs.androidx.compose.ui.test.manifest)
        }
    }
}

compose.resources {
    packageOfResClass = "app.finbud.feature.profil.ressources"
    publicResClass = false
    generateResClass = always
}
