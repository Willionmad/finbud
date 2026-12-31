// Sécurité (6.3) et déverrouillage (6.3b) : étape 3, lot 6.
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
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.robolectric)
            implementation(libs.roborazzi)
            implementation(libs.roborazzi.compose)
            implementation(libs.androidx.compose.ui.test.junit4)
            implementation(libs.androidx.compose.ui.test.manifest)
        }
    }
}

compose.resources {
    packageOfResClass = "app.finbud.feature.securite.ressources"
    publicResClass = false
    generateResClass = always
}
