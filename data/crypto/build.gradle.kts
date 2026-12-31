// Données : les clés. Lot 4 de l'étape 3 : clé de la base et niveau Appareil (Keystore) ; lot 5 : niveau Coffre.
plugins {
    alias(libs.plugins.finbud.kmp.bibliotheque)
}

kotlin {
    androidLibrary {
        // Tests lancés SUR LE TÉLÉPHONE (le Keystore n'existe que sur un vrai Android). Ils s'installent dans
        // une application de test à part : celle de FinBud et ses données ne sont pas touchées.
        withDeviceTest {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }
    sourceSets {
        getByName("androidDeviceTest").dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.androidx.test.runner)
            implementation(libs.androidx.test.junit)
        }
    }
}
