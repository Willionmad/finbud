package app.finbud.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.SkipWhenEmpty
import org.gradle.api.tasks.TaskAction

/** Tâche : refuse tout nombre à virgule dans le code du noyau (voir [ArgentSansVirgule]). */
@CacheableTask
abstract class TacheArgentSansVirgule : DefaultTask() {
    @get:InputFiles
    @get:SkipWhenEmpty
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    @get:OutputFile
    abstract val rapport: RegularFileProperty

    @TaskAction
    fun verifier() {
        val infractions =
            sources.files.sortedBy { it.path }.flatMap { fichier ->
                ArgentSansVirgule.analyser(fichier.readText()).map { "${fichier.path}:${it.ligne} « ${it.extrait} »" }
            }
        val fichierRapport = rapport.get().asFile
        fichierRapport.parentFile.mkdirs()
        fichierRapport.writeText(infractions.joinToString("\n", postfix = "\n"))
        if (infractions.isNotEmpty()) {
            throw GradleException(
                "Nombre à virgule interdit dans le noyau (l'argent se compte en centimes entiers, V2_24 C.3) :\n" +
                    infractions.joinToString("\n"),
            )
        }
    }
}

/** Tâche : contrôle le manifeste final de l'application (voir [VerifierManifeste]). */
@CacheableTask
abstract class TacheVerifierManifeste : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifeste: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val permissionsAutorisees: RegularFileProperty

    @get:Input
    abstract val minSdk: Property<Int>

    @get:Input
    abstract val targetSdk: Property<Int>

    @get:OutputFile
    abstract val rapport: RegularFileProperty

    @TaskAction
    fun verifier() {
        val attendu =
            VerifierManifeste.Attendu(
                minSdk = minSdk.get(),
                targetSdk = targetSdk.get(),
                permissionsAutorisees =
                    VerifierManifeste.lirePermissions(permissionsAutorisees.get().asFile.readText()),
            )
        val problemes = VerifierManifeste.problemes(manifeste.get().asFile.readText(), attendu)
        val fichierRapport = rapport.get().asFile
        fichierRapport.parentFile.mkdirs()
        fichierRapport.writeText(if (problemes.isEmpty()) "VERT\n" else problemes.joinToString("\n", postfix = "\n"))
        if (problemes.isNotEmpty()) {
            throw GradleException("Manifeste non conforme :\n" + problemes.joinToString("\n") { "  - $it" })
        }
        logger.lifecycle("Manifeste conforme : permissions, sauvegarde coupée, aucun trafic en clair.")
    }
}
