// Coque de navigation (étape 3, lot 3) : onglets, Scan, menu ☰, règles du bouton retour, écrans vides titrés.
plugins {
    alias(libs.plugins.finbud.rubrique)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.model)
            implementation(projects.designsystem)
            api(libs.navigation3.ui)
            implementation(libs.navigationevent.compose)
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
    packageOfResClass = "app.finbud.feature.navigation.ressources"
    publicResClass = false
    generateResClass = always
}
