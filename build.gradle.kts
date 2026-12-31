// Déclare les outils utilisés par les modules, sans les appliquer ici.
plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.metro) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room3) apply false
    alias(libs.plugins.kover) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
}

// « ./gradlew check » vérifie aussi les règles de construction elles-mêmes (build-logic) :
// une seule commande, identique sur le PC et dans GitHub Actions.
tasks.register("check") {
    group = "verification"
    description = "Toutes les vérifications, y compris celles des règles de construction."
    dependsOn(gradle.includedBuild("build-logic").task(":convention:check"))
}
