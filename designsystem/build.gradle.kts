// Composants visuels communs : jetons, police Inter, boutons… (étape 3, lot 2 ; V2_03, V2_24 C.8).
plugins {
    alias(libs.plugins.finbud.designsystem)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.money)
            api(libs.compose.runtime)
            api(libs.compose.foundation)
            api(libs.compose.ui)
            api(libs.compose.material3)
            implementation(libs.compose.components.resources)
        }
        // Tests « hôte » Android : rendu Android calculé sur le PC (Robolectric), captures Roborazzi.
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

// Textes et police du design system : classe « Res » réservée au module.
compose.resources {
    packageOfResClass = "app.finbud.designsystem.ressources"
    publicResClass = false
    generateResClass = always
}
