package app.finbud.buildlogic

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Règle « finbud.kmp.bibliotheque » : un module Kotlin Multiplatform de FinBud.
 *
 * - Cible Android (le téléphone) et cible « PC » (jvm) qui sert à lancer les tests vite, sans téléphone ;
 *   iOS s'ajoutera ici plus tard, sans toucher aux modules.
 * - Android 12 minimum (API 31), plateforme 37.2.
 * - ktlint, detekt et la règle des couches appliqués d'office.
 */
class KmpBibliothequePlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.multiplatform")
            pluginManager.apply("com.android.kotlin.multiplatform.library")

            extensions.configure<KotlinMultiplatformExtension> {
                jvm {
                    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
                }
                (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryExtension> {
                    namespace = espaceDeNoms()
                    compileSdk {
                        version =
                            release(libs.entier("android-compileSdk")) {
                                minorApiLevel = libs.entier("android-compileSdkMinor")
                            }
                    }
                    minSdk = libs.entier("android-minSdk")
                }
                targets.withType(KotlinMultiplatformAndroidLibraryTarget::class.java).configureEach {
                    compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
                }
                sourceSets.getByName("commonTest").dependencies {
                    implementation(libs.findLibrary("kotlin-test").get())
                }
            }

            configurerQualite()
            appliquerCouches()
        }
    }
}
