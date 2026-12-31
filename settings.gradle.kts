// FinBud : projet principal (étape 3 du plan de V2_24, « Fondations »).
rootProject.name = "finbud"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    // Règles de construction communes à tous les modules (voir build-logic/).
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

// Couche « noyau » : règles pures, sans Android ni réseau (V2_24 C.1, C.3).
include(":core:money")
include(":core:time")
include(":core:model")
include(":core:domain")

// Couche « données » : base chiffrée, clés, synchronisation, lecture des tickets, réglages.
include(":data:database")
include(":data:crypto")
include(":data:sync")
include(":data:ocr")
include(":data:settings")

// Composants visuels communs (jetons, police, boutons…).
include(":designsystem")
include(":feature:navigation")
include(":feature:profil")
include(":feature:securite")

// Coque Android : démarrage de l'application.
include(":app-android")
