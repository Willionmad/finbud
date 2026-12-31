package app.finbud.buildlogic

/**
 * Règle maison « tout texte de l'interface est traduit » (V2_24 C.7, A47) :
 *
 * 1. **Aucun texte en dur** : dans le code des écrans, un texte affiché ou lu par TalkBack vient des ressources
 *    (`stringResource(Res.string.…)`), jamais d'une chaîne écrite entre guillemets.
 * 2. **Parité français / anglais** : chaque texte (et chaque pluriel) existe dans les deux langues, avec les mêmes
 *    paramètres (`%1$s`, `%1$d`…).
 *
 * Le contrôle lit le texte des fichiers : il repère les cas courants (`Text("…")`, `libelle = "…"`…), pas une chaîne
 * construite autrement ; la revue et les captures en anglais complètent.
 */
object TextesTraduits {
    /** Un problème trouvé : fichier (ou langue), ligne (0 si sans objet) et explication. */
    data class Probleme(
        val ou: String,
        val ligne: Int,
        val explication: String,
    )

    /** Un texte des ressources : son nom, ses paramètres, et ses quantités s'il s'agit d'un pluriel. */
    data class Texte(
        val nom: String,
        val parametres: Set<String>,
        val quantites: Set<String> = emptySet(),
    )

    // Appel d'un composant (nom en majuscule : Text, EnTete, LigneNavigation…) dont le 1er argument est un texte,
    // même écrit à la ligne suivante ; et paramètres nommés qui portent un texte.
    private val APPEL_AFFICHAGE = Regex("""(?<![@\w])([A-Z]\w*)\(\s*"([^"]*)"""")
    private val PAS_UN_COMPOSANT = Regex("""Regex|File|\w*(Exception|Error)""")
    private val PARAMETRE_TEXTE =
        Regex(
            """\b(text|texte|libelle|titre|title|label|contentDescription|description|detail|indication|""" +
                """explication|action|sousTitre|message)\s*=\s*"([^"]*)"""",
        )
    // Au moins un mot (2 lettres de suite) : « •••• € » ou un numéro d'écran « 6.2b » ne sont pas des textes.
    private val LETTRE = Regex("""\p{L}{2}""")
    private val PARAMETRE_FORMAT = Regex("""%(\d+\$)?[sd]""")
    private val CHAINE = Regex("""<string\s+name="([^"]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
    private val PLURIEL = Regex("""<plurals\s+name="([^"]+)"[^>]*>(.*?)</plurals>""", RegexOption.DOT_MATCHES_ALL)
    private val QUANTITE = Regex("""<item\s+quantity="([^"]+)"\s*>(.*?)</item>""", RegexOption.DOT_MATCHES_ALL)
    private val NON_TRADUISIBLE = Regex("""translatable\s*=\s*"false"""")

    /** Textes en dur dans un fichier de code (commentaires ignorés). */
    fun textesEnDur(
        fichier: String,
        source: String,
    ): List<Probleme> {
        val code = effacerCommentaires(source)
        return (APPEL_AFFICHAGE.findAll(code).filterNot { PAS_UN_COMPOSANT.matches(it.groupValues[1]) } + PARAMETRE_TEXTE.findAll(code))
            .filter { LETTRE.containsMatchIn(it.groupValues[2]) }
            .map { trouve ->
                // Ligne du texte lui-même (il peut être sous l'appel).
                val ligne = code.substring(0, trouve.range.last).count { it == '\n' } + 1
                Probleme(fichier, ligne, "texte en dur « ${trouve.groupValues[2]} » : le mettre dans les ressources")
            }.sortedBy { it.ligne }
            .toList()
    }

    /** Lit les textes d'un fichier `strings.xml` (ceux marqués `translatable="false"` sont ignorés). */
    fun lire(xml: String): List<Texte> {
        val chaines =
            CHAINE.findAll(xml)
                .filterNot { NON_TRADUISIBLE.containsMatchIn(it.value.substringBefore(">")) }
                .map { Texte(it.groupValues[1], parametres(it.groupValues[2])) }
        val pluriels =
            PLURIEL.findAll(xml).map { p ->
                val items = QUANTITE.findAll(p.groupValues[2]).toList()
                Texte(
                    nom = p.groupValues[1],
                    parametres = items.flatMap { parametres(it.groupValues[2]) }.toSet(),
                    quantites = items.map { it.groupValues[1] }.toSet(),
                )
            }
        return (chaines + pluriels).toList()
    }

    /**
     * Compare le français (référence) et l'anglais : textes manquants d'un côté ou de l'autre, paramètres différents.
     * Pour un pluriel, l'anglais doit avoir au moins « one » et « other ».
     */
    fun comparer(
        ou: String,
        francais: List<Texte>,
        anglais: List<Texte>,
    ): List<Probleme> {
        val fr = francais.associateBy { it.nom }
        val en = anglais.associateBy { it.nom }
        val manquants = (fr.keys - en.keys).sorted().map { Probleme(ou, 0, "« $it » existe en français mais pas en anglais") }
        val enTrop = (en.keys - fr.keys).sorted().map { Probleme(ou, 0, "« $it » existe en anglais mais pas en français") }
        val differents =
            fr.keys.intersect(en.keys).sorted().flatMap { nom ->
                val a = fr.getValue(nom)
                val b = en.getValue(nom)
                buildList {
                    if (a.parametres != b.parametres) {
                        add(Probleme(ou, 0, "« $nom » : paramètres ${a.parametres.sorted()} en français, ${b.parametres.sorted()} en anglais"))
                    }
                    if (b.quantites.isNotEmpty() && !b.quantites.containsAll(QUANTITES_ANGLAIS)) {
                        add(Probleme(ou, 0, "« $nom » : le pluriel anglais doit avoir « one » et « other »"))
                    }
                }
            }
        return manquants + enTrop + differents
    }

    private val QUANTITES_ANGLAIS = setOf("one", "other")

    private fun parametres(texte: String): Set<String> = PARAMETRE_FORMAT.findAll(texte).map { it.value }.toSet()

    /** Efface les commentaires `//` et `/* */` en gardant les retours à la ligne. */
    internal fun effacerCommentaires(source: String): String {
        val blocs = Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL).replace(source) { m -> m.value.replace(Regex("[^\n]"), " ") }
        return blocs.lines().joinToString("\n") { ligne ->
            val debut = ligne.indexOf("//").takeIf { it >= 0 && !ligne.substring(0, it).contains("\"") }
            if (debut != null) ligne.substring(0, debut) else ligne
        }
    }
}
