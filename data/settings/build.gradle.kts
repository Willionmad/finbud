// Réglages de l'application gardés sur le téléphone (étape 3, lot 3 ; DA-025).
plugins {
    alias(libs.plugins.finbud.kmp.bibliotheque)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.model)
            implementation(libs.androidx.datastore.preferences.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
