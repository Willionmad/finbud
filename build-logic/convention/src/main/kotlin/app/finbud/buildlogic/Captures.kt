package app.finbud.buildlogic

import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Captures d'écran (DA-023) : Roborazzi sur Robolectric, dans les tests « hôte » Android lancés sur le PC.
 * Par défaut, chaque capture est COMPARÉE à sa référence gardée dans Git (`captures-de-reference/`) et toute
 * différence fait échouer `check` ; avec `-Pfinbud.captures=enregistrer`, les références sont refaites (après accord).
 */
internal fun Project.configurerCaptures() {
    // Outils de captures communs (réglages simulés, planches), partagés par le design system et les rubriques.
    extensions.configure<KotlinMultiplatformExtension> {
        sourceSets.matching { it.name == "androidHostTest" }.configureEach {
            kotlin.srcDir(rootProject.file("designsystem/src/outilsCaptures/kotlin"))
        }
    }
    val enregistrer = providers.gradleProperty("finbud.captures").map { it == "enregistrer" }.orElse(false)
    // Pas « captures/ » : ce nom est ignoré par Git (dossier d'Android Studio, voir .gitignore).
    val references = layout.projectDirectory.dir("captures-de-reference")
    tasks.withType<Test>().configureEach {
        if (!name.contains("AndroidHostTest")) return@configureEach
        // Les références font partie des entrées : une image changée relance la comparaison.
        inputs.files(references.asFileTree).withPropertyName("capturesDeReference")
        inputs.property("enregistrerCaptures", enregistrer)
        systemProperty("roborazzi.test.record", enregistrer.get().toString())
        systemProperty("roborazzi.test.verify", (!enregistrer.get()).toString())
        systemProperty("roborazzi.test.compare", "false")
        systemProperty("finbud.captures.dossier", references.asFile.absolutePath)
        if (enregistrer.get()) outputs.upToDateWhen { false }
        maxHeapSize = "2g"
    }
}

/** Contrôle « textes traduits » (voir [TextesTraduits]) relié à `check`. */
internal fun Project.configurerTextesTraduits(
    codeKotlin: String = "src/*Main/kotlin/**/*.kt",
    ressources: List<String> = listOf("src/commonMain/composeResources/values*/strings.xml"),
) {
    val tache =
        tasks.register<TacheTextesTraduits>("verifierTextesTraduits") {
            group = "verification"
            description = "Refuse les textes en dur et les textes sans traduction anglaise (V2_24 C.7)."
            sources.from(fileTree(projectDir) { include(codeKotlin) })
            this.ressources.from(fileTree(projectDir) { ressources.forEach { include(it) } })
            rapport.set(layout.buildDirectory.file("rapports/textes-traduits.txt"))
        }
    tasks.named("check") { dependsOn(tache) }
}
