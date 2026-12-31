package app.finbud.buildlogic

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Règle « finbud.rubrique » : un module d'écrans (`:feature:…`, V2_24 C.2).
 *
 * - Compose Multiplatform et ses ressources (textes en français et en anglais).
 * - Dépend du noyau et du design system seulement (règle des couches).
 * - Captures d'écran comparées aux références (DA-023) et contrôle « textes traduits ».
 */
class RubriquePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply(KmpBibliothequePlugin::class.java)
            pluginManager.apply("org.jetbrains.compose")
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

            extensions.configure<KotlinMultiplatformExtension> {
                (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryExtension> {
                    androidResources { enable = true }
                    withHostTest { isIncludeAndroidResources = true }
                }
            }

            configurerCaptures()
            configurerTextesTraduits()
        }
    }
}
