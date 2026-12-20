package app.finbud.buildlogic

import kotlinx.kover.gradle.plugin.dsl.CoverageUnit
import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.register

/**
 * Règle « finbud.noyau » : s'ajoute à « finbud.kmp.bibliotheque » pour les modules du noyau métier.
 *
 * - Couverture des tests ≥ 95 % des branches et des lignes, BLOQUANTE (V2_24 C.3).
 * - Aucun nombre à virgule dans le code (l'argent se compte en centimes entiers).
 */
class NoyauPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("finbud.kmp.bibliotheque")
            pluginManager.apply("org.jetbrains.kotlinx.kover")

            extensions.configure<KoverProjectExtension> {
                reports {
                    verify {
                        rule("Couverture du noyau ≥ 95 %") {
                            minBound(SEUIL_COUVERTURE, CoverageUnit.BRANCH)
                            minBound(SEUIL_COUVERTURE, CoverageUnit.LINE)
                        }
                    }
                }
            }

            val argent =
                tasks.register<TacheArgentSansVirgule>("verifierArgentSansVirgule") {
                    group = "verification"
                    description = "Refuse tout nombre à virgule dans le code du noyau (V2_24 C.3)."
                    sources.from(
                        fileTree("src") {
                            include("*Main/kotlin/**/*.kt")
                        },
                    )
                    rapport.set(layout.buildDirectory.file("rapports/argent-sans-virgule.txt"))
                }

            tasks.named("check") {
                dependsOn(argent)
                dependsOn("koverVerify")
            }
        }
    }

    private companion object {
        const val SEUIL_COUVERTURE = 95
    }
}
