plugins {
    `kotlin-dsl`
}

group = "app.finbud.buildlogic"

dependencies {
    // « compileOnly » : les versions réelles sont fixées par le projet principal (catalogue).
    compileOnly(libs.gradle.android)
    compileOnly(libs.gradle.kotlin)
    compileOnly(libs.gradle.compose)
    compileOnly(libs.gradle.compose.compiler)
    compileOnly(libs.gradle.kover)
    compileOnly(libs.gradle.ktlint)
    compileOnly(libs.gradle.detekt)
    compileOnly(libs.gradle.metro)

    // Tests des règles maison (couches, argent sans virgule, manifeste, jetons).
    testImplementation(libs.kotlin.test)
    testImplementation(libs.junit)
}

tasks.test {
    useJUnit()
    // Un test relit le vrai fichier des jetons : il doit être relancé quand ce fichier change.
    inputs.file("../../designsystem/jetons/jetons-finbud.json").withPropertyName("jetons")
}

gradlePlugin {
    plugins {
        register("kmpBibliotheque") {
            id = "finbud.kmp.bibliotheque"
            implementationClass = "app.finbud.buildlogic.KmpBibliothequePlugin"
        }
        register("noyau") {
            id = "finbud.noyau"
            implementationClass = "app.finbud.buildlogic.NoyauPlugin"
        }
        register("designSystem") {
            id = "finbud.designsystem"
            implementationClass = "app.finbud.buildlogic.DesignSystemPlugin"
        }
        register("rubrique") {
            id = "finbud.rubrique"
            implementationClass = "app.finbud.buildlogic.RubriquePlugin"
        }
        register("androidApplication") {
            id = "finbud.android.application"
            implementationClass = "app.finbud.buildlogic.AndroidApplicationPlugin"
        }
    }
}
