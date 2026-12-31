// Données : les clés. Lot 4 de l'étape 3 : clé de la base et niveau Appareil (Keystore) ; lot 5 : niveau Coffre
// (code FinBud, Argon2id) et empreinte.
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
        commonMain.dependencies {
            api(projects.core.model)
            implementation(libs.cryptography.core)
        }
        // Code commun au téléphone et au PC : Argon2id de BouncyCastle (Java pur), fournisseur JCA.
        val jvmEtAndroidMain by creating {
            dependsOn(commonMain.get())
            dependencies {
                implementation(libs.bouncycastle.bcprov)
                implementation(libs.cryptography.provider.jdk)
            }
        }
        jvmMain.get().dependsOn(jvmEtAndroidMain)
        androidMain.get().dependsOn(jvmEtAndroidMain)
        getByName("androidDeviceTest").dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.androidx.test.runner)
            implementation(libs.androidx.test.junit)
        }
    }
}
