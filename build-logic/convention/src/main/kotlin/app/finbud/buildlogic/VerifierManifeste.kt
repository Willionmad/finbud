package app.finbud.buildlogic

import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Contrôle du manifeste FINAL de l'application (celui qui part dans l'APK, après fusion des bibliothèques).
 *
 * Vérifie (V2_06 §8 et §10, V2_24 B.5 et G.1, DA-003, DA-012) :
 * - Android 12 minimum (API 31), cible API 37 ;
 * - seulement les permissions autorisées (liste tenue à la main, chaque ligne justifiée) ;
 * - sauvegarde automatique d'Android coupée ;
 * - aucun trafic en clair, aucune configuration réseau qui le rouvrirait.
 */
object VerifierManifeste {
    private const val ANDROID = "http://schemas.android.com/apk/res/android"

    /** Permission ajoutée d'office par AndroidX pour protéger ses propres messages internes. */
    private const val SUFFIXE_ANDROIDX = ".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"

    data class Attendu(
        val minSdk: Int,
        val targetSdk: Int,
        val permissionsAutorisees: Set<String>,
    )

    /** Renvoie la liste des problèmes trouvés (vide = tout est vert). */
    fun problemes(
        manifeste: String,
        attendu: Attendu,
    ): List<String> {
        val doc =
            DocumentBuilderFactory
                .newInstance()
                .apply {
                    isNamespaceAware = true
                    setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
                }.newDocumentBuilder()
                .parse(ByteArrayInputStream(manifeste.toByteArray(Charsets.UTF_8)))
        val racine = doc.documentElement
        val problemes = mutableListOf<String>()

        val usesSdk = racine.enfants("uses-sdk").firstOrNull()
        val min = usesSdk?.getAttributeNS(ANDROID, "minSdkVersion")
        val cible = usesSdk?.getAttributeNS(ANDROID, "targetSdkVersion")
        if (min != attendu.minSdk.toString()) problemes += "minSdk = $min au lieu de ${attendu.minSdk}"
        if (cible != attendu.targetSdk.toString()) problemes += "targetSdk = $cible au lieu de ${attendu.targetSdk}"

        val permissions =
            (racine.enfants("uses-permission") + racine.enfants("uses-permission-sdk-23"))
                .map { it.getAttributeNS(ANDROID, "name") }
        permissions
            .filterNot { it.endsWith(SUFFIXE_ANDROIDX) || it in attendu.permissionsAutorisees }
            .forEach { problemes += "permission non autorisée : $it (DA-003 : l'examiner avant de l'accepter)" }

        val application = racine.enfants("application").firstOrNull()
        if (application == null) {
            problemes += "balise <application> absente"
        } else {
            if (application.getAttributeNS(ANDROID, "allowBackup") != "false") {
                problemes += "sauvegarde automatique d'Android active (allowBackup doit valoir false)"
            }
            if (application.getAttributeNS(ANDROID, "dataExtractionRules").isEmpty()) {
                problemes += "règles d'extraction absentes (dataExtractionRules)"
            }
            if (application.getAttributeNS(ANDROID, "usesCleartextTraffic") == "true") {
                problemes += "trafic en clair autorisé (usesCleartextTraffic)"
            }
            if (application.getAttributeNS(ANDROID, "networkSecurityConfig").isNotEmpty()) {
                problemes += "configuration réseau présente (networkSecurityConfig) : risque de trafic en clair"
            }
        }
        return problemes
    }

    /** Lit le fichier des permissions autorisées : une par ligne, `#` = commentaire. */
    fun lirePermissions(texte: String): Set<String> =
        texte
            .lines()
            .map { it.substringBefore('#').trim() }
            .filter { it.isNotEmpty() }
            .toSet()

    private fun Element.enfants(nom: String): List<Element> {
        val liste = getElementsByTagName(nom)
        return (0 until liste.length).map { liste.item(it) as Element }.filter { it.parentNode == this }
    }
}
