package app.finbud.buildlogic

import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.jlleitschuh.gradle.ktlint.KtlintExtension

/** Le catalogue de versions (gradle/libs.versions.toml). */
internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun VersionCatalog.version(nom: String): String = findVersion(nom).get().requiredVersion

internal fun VersionCatalog.entier(nom: String): Int = version(nom).toInt()

/** Espace de noms Android tiré du chemin du module : `:core:money` → `app.finbud.core.money`. */
internal fun Project.espaceDeNoms(): String = "app.finbud" + path.replace(':', '.').replace('-', '.')

/**
 * Garde-fous de style et de qualité (V2_24 C.9) : ktlint (mise en forme) et detekt (analyse du code).
 * Ils font partie de `check` : un défaut = construction rouge.
 */
internal fun Project.configurerQualite() {
    pluginManager.apply("org.jlleitschuh.gradle.ktlint")
    extensions.configure<KtlintExtension> {
        version.set(libs.version("ktlint"))
        android.set(false)
        ignoreFailures.set(false)
        filter {
            exclude { it.file.path.contains("${java.io.File.separator}build${java.io.File.separator}") }
        }
    }

    pluginManager.apply("dev.detekt")
    extensions.configure<DetektExtension> {
        buildUponDefaultConfig.set(true)
        config.setFrom(rootProject.file("config/detekt/detekt.yml"))
        source.setFrom(fileTree("src") { include("**/*.kt") })
    }
}

/** Applique la règle des couches à chaque dépendance entre modules (voir [CouchesFinBud]). */
internal fun Project.appliquerCouches() {
    val source = path
    configurations.configureEach {
        dependencies.withType(ProjectDependency::class.java).configureEach {
            CouchesFinBud.refus(source, path)?.let { throw GradleException(it) }
        }
    }
}
