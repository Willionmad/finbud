// Données : la base chiffrée Room 3 + SQLCipher (étape 3, lot 4 ; V2_24 B.1 et B.3).
plugins {
    alias(libs.plugins.finbud.kmp.bibliotheque)
    alias(libs.plugins.ksp) // générateur de code : Room écrit lui-même le code des requêtes
    alias(libs.plugins.room3)
}

room3 {
    // Schéma de chaque version, gardé dans Git et jamais modifié après coup (DA-011).
    schemaDirectory("$projectDir/schemas")
}

kotlin {
    androidLibrary {
        // Tests SUR LE TÉLÉPHONE (SQLCipher et Keystore), dans une application de test à part.
        withDeviceTest {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }
    sourceSets {
        commonMain.dependencies {
            api(projects.core.model)
            api(libs.room3.runtime)
        }
        // Code commun au téléphone et au PC (fichiers, copie avant mise à niveau).
        val jvmEtAndroidMain by creating {
            dependsOn(commonMain.get())
        }
        jvmMain.get().dependsOn(jvmEtAndroidMain)
        androidMain.get().dependsOn(jvmEtAndroidMain)
        androidMain.dependencies {
            implementation(projects.data.crypto)
            implementation(libs.sqlcipher.android)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
        // Sur le PC, les tests utilisent un SQLite ordinaire (non chiffré) : le chiffrement se teste sur le Pixel.
        jvmTest.dependencies {
            implementation(libs.androidx.sqlite.bundled)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.androidx.test.runner)
            implementation(libs.androidx.test.junit)
        }
    }
}

dependencies {
    add("kspAndroid", libs.room3.compiler)
    add("kspJvm", libs.room3.compiler)
}

tasks.withType<Test>().configureEach {
    // Le pilote SQLite du PC charge une bibliothèque native.
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}
