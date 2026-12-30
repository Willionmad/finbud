package app.finbud.buildlogic

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Règle « finbud.designsystem » : le module des composants visuels (V2_24 C.8).
 *
 * - Compose Multiplatform et ses ressources (police Inter, textes en français et en anglais).
 * - Jetons : `jetons/jetons-finbud.json` → code Kotlin fabriqué à chaque construction, contrastes vérifiés.
 * - Captures d'écran (Roborazzi sur Robolectric, tests « hôte » Android lancés sur le PC) :
 *   par défaut, chaque capture est COMPARÉE à sa référence gardée dans Git (`captures-de-reference/`) et toute différence
 *   fait échouer `check` ; avec `-Pfinbud.captures=enregistrer`, les références sont refaites (après accord).
 */
class DesignSystemPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(KmpBibliothequePlugin::class.java)
            pluginManager.apply("org.jetbrains.compose")
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

            val jetons =
                tasks.register<TacheGenererJetons>("genererJetons") {
                    group = "build"
                    description = "Fabrique le code des jetons de design et vérifie les contrastes (WCAG AA)."
                    source.set(layout.projectDirectory.file("jetons/jetons-finbud.json"))
                    dossierSortie.set(layout.buildDirectory.dir("generated/jetons/commonMain/kotlin"))
                    rapport.set(layout.buildDirectory.file("rapports/contrastes.txt"))
                }

            extensions.configure<KotlinMultiplatformExtension> {
                sourceSets.getByName("commonMain").kotlin.srcDir(jetons.flatMap { it.dossierSortie })
                (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryExtension> {
                    androidResources { enable = true }
                    withHostTest { isIncludeAndroidResources = true }
                }
            }

            configurerCaptures()
        }
    }

    private fun Project.configurerCaptures() {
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
}
