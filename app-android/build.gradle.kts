// Coque Android : démarre FinBud et assemble les modules.
plugins {
    alias(libs.plugins.finbud.android.application)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.metro)
}

android {
    namespace = "app.finbud"

    defaultConfig {
        // Identifiant définitif sur Google Play : il ne pourra plus jamais changer (DA-018, acceptée).
        applicationId = "app.finbud"
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        debug {
            // Version de développement : installable à côté de la future version publiée.
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
        release {
            // R8 : réduit et brouille le code de la version publiée (V2_06 §7).
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    packaging {
        resources {
            // Messages de vérification de certificats de BouncyCastle (108 Ko) : FinBud n'utilise que son Argon2id
            // (DA-007, V2_28 §6). Inutiles dans l'APK.
            excludes += "org/bouncycastle/x509/CertPathReviewerMessages*.properties"
        }
    }

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(projects.core.model)
    implementation(projects.data.crypto)
    implementation(projects.data.database)
    implementation(projects.data.settings)
    implementation(projects.designsystem)
    implementation(projects.feature.navigation)
    implementation(projects.feature.profil)
    implementation(projects.feature.securite)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)

    testImplementation(libs.kotlin.test)
    testImplementation(libs.junit)
}
