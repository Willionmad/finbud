package app.finbud.buildlogic

import app.finbud.buildlogic.jetons.Contrastes
import app.finbud.buildlogic.jetons.ErreurJetons
import app.finbud.buildlogic.jetons.GenerateurKotlin
import app.finbud.buildlogic.jetons.Jetons
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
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

/**
 * Tâche : lit les jetons de design, mesure les contrastes dans les 4 modes et fabrique le code Kotlin
 * (voir [Jetons], [Contrastes], [GenerateurKotlin]). Un contraste insuffisant arrête la construction.
 */
@CacheableTask
abstract class TacheGenererJetons : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val source: RegularFileProperty

    @get:OutputDirectory
    abstract val dossierSortie: DirectoryProperty

    @get:OutputFile
    abstract val rapport: RegularFileProperty

    @TaskAction
    fun generer() {
        val jetons =
            try {
                Jetons.lire(source.get().asFile.readText())
            } catch (e: ErreurJetons) {
                throw GradleException("Fichier des jetons incorrect : ${e.message}", e)
            }
        val mesures = Contrastes.mesurer(jetons)
        val fichierRapport = rapport.get().asFile
        fichierRapport.parentFile.mkdirs()
        fichierRapport.writeText(Contrastes.rapport(mesures))
        val echecs = mesures.filterNot { it.conforme }
        if (echecs.isNotEmpty()) {
            throw GradleException(
                "Contraste insuffisant (WCAG AA, V2_03 §2) :\n" + echecs.joinToString("\n") { "  - ${it.enTexte()}" },
            )
        }
        val dossier = dossierSortie.get().asFile.resolve(GenerateurKotlin.PAQUET.replace('.', '/'))
        dossierSortie.get().asFile.deleteRecursively()
        dossier.mkdirs()
        dossier.resolve(GenerateurKotlin.FICHIER).writeText(GenerateurKotlin.generer(jetons))
        logger.lifecycle("Jetons : ${jetons.couleurs.size} couleurs, ${mesures.size} contrastes conformes dans les 4 modes.")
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

/**
 * Tâche : aucun texte en dur dans les écrans, et chaque texte présent en français ET en anglais
 * (voir [TextesTraduits]). Un manque arrête la construction.
 */
@CacheableTask
abstract class TacheTextesTraduits : DefaultTask() {
    /** Code Kotlin des écrans (hors tests). */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    /** Fichiers `strings.xml` des dossiers `values` (français) et `values-en` (anglais). */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val ressources: ConfigurableFileCollection

    @get:OutputFile
    abstract val rapport: RegularFileProperty

    @TaskAction
    fun verifier() {
        val enDur =
            sources.files.sortedBy { it.path }.flatMap { TextesTraduits.textesEnDur(it.path, it.readText()) }
        val francais = ressources.files.filter { it.parentFile.name == "values" }.sortedBy { it.path }
        val parite =
            francais.flatMap { fr ->
                val en = fr.parentFile.resolveSibling("values-en").resolve(fr.name)
                if (!en.exists()) {
                    listOf(TextesTraduits.Probleme(fr.path, 0, "aucune traduction anglaise (${en.path} manquant)"))
                } else {
                    TextesTraduits.comparer(fr.path, TextesTraduits.lire(fr.readText()), TextesTraduits.lire(en.readText()))
                }
            }
        val problemes = (enDur + parite).map { if (it.ligne > 0) "${it.ou}:${it.ligne} ${it.explication}" else "${it.ou} : ${it.explication}" }
        val fichierRapport = rapport.get().asFile
        fichierRapport.parentFile.mkdirs()
        fichierRapport.writeText(problemes.joinToString("\n", postfix = "\n"))
        if (problemes.isNotEmpty()) {
            throw GradleException("Textes non traduits (V2_24 C.7) :\n" + problemes.joinToString("\n"))
        }
    }
}
