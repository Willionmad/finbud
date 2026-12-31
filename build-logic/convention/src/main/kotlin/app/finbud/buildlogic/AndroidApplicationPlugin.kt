package app.finbud.buildlogic

import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.register

/**
 * Règle « finbud.android.application » : la coque Android qui démarre FinBud.
 *
 * - Android 12 minimum (API 31), cible API 37.
 * - Contrôle automatique du manifeste final de chaque variante (permissions, sauvegarde, trafic en clair),
 *   relié à `check` : une permission ajoutée en douce par une bibliothèque fait passer au rouge (DA-003).
 */
class AndroidApplicationPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("com.android.application")

            val minSdk = libs.entier("android-minSdk")
            val targetSdk = libs.entier("android-targetSdk")

            extensions.configure<ApplicationExtension> {
                compileSdk {
                    version =
                        release(libs.entier("android-compileSdk")) {
                            minorApiLevel = libs.entier("android-compileSdkMinor")
                        }
                }
                defaultConfig {
                    this.minSdk = minSdk
                    this.targetSdk = targetSdk
                }
                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }
            }

            val permissions = layout.projectDirectory.file("permissions-autorisees.txt")
            extensions.configure<ApplicationAndroidComponentsExtension> {
                onVariants { variante ->
                    val nom = variante.name.replaceFirstChar { it.uppercase() }
                    val tache =
                        tasks.register<TacheVerifierManifeste>("verifierManifeste$nom") {
                            group = "verification"
                            description = "Contrôle le manifeste final de la variante ${variante.name}."
                            manifeste.set(variante.artifacts.get(SingleArtifact.MERGED_MANIFEST))
                            permissionsAutorisees.set(permissions)
                            this.minSdk.set(minSdk)
                            this.targetSdk.set(targetSdk)
                            rapport.set(layout.buildDirectory.file("rapports/manifeste-${variante.name}.txt"))
                        }
                    tasks.named("check") { dependsOn(tache) }
                }
            }

            configurerQualite()
            appliquerCouches()
            configurerTextesTraduits(
                codeKotlin = "src/main/kotlin/**/*.kt",
                ressources = listOf("src/main/res/values*/strings.xml"),
            )
        }
    }
}
