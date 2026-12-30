package app.finbud.buildlogic.jetons

import groovy.json.JsonSlurper
import kotlin.math.pow

/**
 * Jetons de design de FinBud (V2_03 v4 §4, V2_24 C.8) : lus dans un fichier source unique
 * (`designsystem/jetons/jetons-finbud.json`), vérifiés, puis transformés en code Kotlin.
 *
 * Une couleur existe dans 4 modes : Clair, Sombre, et leur version « daltonien » (palette d'Okabe et Ito,
 * V2_03 §4.3). Seules les couleurs qui portent un sens changent en mode daltonien.
 */
enum class Mode(
    val nom: String,
    val sombre: Boolean,
    val daltonien: Boolean,
) {
    CLAIR("Clair", sombre = false, daltonien = false),
    SOMBRE("Sombre", sombre = true, daltonien = false),
    CLAIR_DALTONIEN("ClairDaltonien", sombre = false, daltonien = true),
    SOMBRE_DALTONIEN("SombreDaltonien", sombre = true, daltonien = true),
}

/** Une couleur sRGB, avec sa transparence (255 = opaque). */
data class Couleur(
    val rouge: Int,
    val vert: Int,
    val bleu: Int,
    val alpha: Int = OPAQUE,
) {
    val opaque: Boolean get() = alpha == OPAQUE

    /** Luminance relative selon WCAG 2.2 (0 = noir, 1 = blanc). */
    fun luminance(): Double {
        fun canal(valeur: Int): Double {
            val c = valeur / MAX_CANAL
            return if (c <= SEUIL_SRGB) c / DIVISEUR_SRGB else ((c + DECALAGE_SRGB) / (1 + DECALAGE_SRGB)).pow(GAMMA)
        }
        return POIDS_ROUGE * canal(rouge) + POIDS_VERT * canal(vert) + POIDS_BLEU * canal(bleu)
    }

    /** Écriture Kotlin : `Color(0xAARRGGBB)`. */
    fun enKotlin(): String = "Color(0x%02X%02X%02X%02X)".format(alpha, rouge, vert, bleu)

    override fun toString(): String =
        if (opaque) "#%02X%02X%02X".format(rouge, vert, bleu) else "#%02X%02X%02X%02X".format(rouge, vert, bleu, alpha)

    companion object {
        private const val OPAQUE = 255
        private const val MAX_CANAL = 255.0
        private const val SEUIL_SRGB = 0.04045
        private const val DIVISEUR_SRGB = 12.92
        private const val DECALAGE_SRGB = 0.055
        private const val GAMMA = 2.4
        private const val POIDS_ROUGE = 0.2126
        private const val POIDS_VERT = 0.7152
        private const val POIDS_BLEU = 0.0722
        private val FORME = Regex("^#([0-9A-Fa-f]{6})([0-9A-Fa-f]{2})?$")

        /** Lit `#RRGGBB` ou `#RRGGBBAA` (même ordre que dans la maquette). */
        fun lire(texte: String): Couleur {
            val trouve = FORME.matchEntire(texte.trim()) ?: throw ErreurJetons("couleur illisible « $texte » (attendu #RRGGBB ou #RRGGBBAA)")
            val rgb = trouve.groupValues[1].toInt(SEIZE)
            val alpha = trouve.groupValues[2].takeIf { it.isNotEmpty() }?.toInt(SEIZE) ?: OPAQUE
            return Couleur(rgb shr DEUX_OCTETS and OCTET, rgb shr UN_OCTET and OCTET, rgb and OCTET, alpha)
        }

        /** Rapport de contraste WCAG entre deux couleurs opaques (de 1 à 21). */
        fun contraste(
            a: Couleur,
            b: Couleur,
        ): Double {
            val (claire, foncee) = listOf(a.luminance(), b.luminance()).sortedDescending()
            return (claire + ECART_CONTRASTE) / (foncee + ECART_CONTRASTE)
        }

        private const val SEIZE = 16
        private const val UN_OCTET = 8
        private const val DEUX_OCTETS = 16
        private const val OCTET = 0xFF
        private const val ECART_CONTRASTE = 0.05
    }
}

/** Erreur dans le fichier des jetons : le message dit quoi corriger, en français. */
class ErreurJetons(
    message: String,
) : IllegalArgumentException(message)

/** Une couleur nommée, avec sa valeur dans chaque mode. */
data class JetonCouleur(
    val nom: String,
    val role: String,
    val clair: Couleur,
    val sombre: Couleur,
    val daltonienClair: Couleur? = null,
    val daltonienSombre: Couleur? = null,
) {
    fun dans(mode: Mode): Couleur =
        when (mode) {
            Mode.CLAIR -> clair
            Mode.SOMBRE -> sombre
            Mode.CLAIR_DALTONIEN -> daltonienClair ?: clair
            Mode.SOMBRE_DALTONIEN -> daltonienSombre ?: sombre
        }
}

/** Un couple « devant / derrière » dont le contraste doit atteindre un minimum (WCAG AA). */
data class ExigenceContraste(
    val devant: String,
    val derriere: String,
    val minimum: Double,
    val usage: String,
)

/** Une taille de texte : taille et interligne en sp, graisse de 100 à 900. */
data class StyleTexte(
    val nom: String,
    val role: String,
    val taille: Int,
    val graisse: Int,
    val interligne: Int,
)

/** Une mesure nommée en dp (rayons, espacements, tailles). */
data class Mesure(
    val nom: String,
    val role: String,
    val valeur: Int,
)

/** Tout le contenu du fichier des jetons. */
data class Jetons(
    val couleurs: List<JetonCouleur>,
    val contrastes: List<ExigenceContraste>,
    val textes: List<StyleTexte>,
    val rayons: List<Mesure>,
    val tailles: List<Mesure>,
) {
    fun couleur(nom: String): JetonCouleur =
        couleurs.firstOrNull { it.nom == nom } ?: throw ErreurJetons("couleur inconnue « $nom »")

    companion object {
        private val NOM_VALIDE = Regex("^[a-z][A-Za-z0-9]*$")
        private const val GRAISSE_MIN = 100
        private const val GRAISSE_MAX = 900

        /** Lit et valide le fichier JSON ; refuse toute incohérence avec un message clair. */
        @Suppress("UNCHECKED_CAST")
        fun lire(json: String): Jetons {
            val racine = JsonSlurper().parseText(json) as? Map<String, Any?> ?: throw ErreurJetons("le fichier doit être un objet JSON")
            val couleursBrutes = racine.objet("couleurs")
            val daltonien = racine.objet("daltonien")
            val couleurs =
                couleursBrutes.map { (nom, brut) ->
                    verifierNom(nom)
                    val c = brut as? Map<String, Any?> ?: throw ErreurJetons("couleur « $nom » : objet attendu")
                    val d = daltonien[nom] as? Map<String, Any?>
                    JetonCouleur(
                        nom = nom,
                        role = c.texte("role", nom),
                        clair = Couleur.lire(c.texte("clair", nom)),
                        sombre = Couleur.lire(c.texte("sombre", nom)),
                        daltonienClair = d?.let { Couleur.lire(it.texte("clair", "daltonien.$nom")) },
                        daltonienSombre = d?.let { Couleur.lire(it.texte("sombre", "daltonien.$nom")) },
                    )
                }
            val connues = couleurs.map { it.nom }.toSet()
            daltonien.keys.firstOrNull { it !in connues }?.let { throw ErreurJetons("daltonien : couleur inconnue « $it »") }

            val contrastes =
                racine.liste("contrastes").map { brut ->
                    val e = brut as? Map<String, Any?> ?: throw ErreurJetons("contrastes : objet attendu")
                    val exigence =
                        ExigenceContraste(
                            devant = e.texte("devant", "contrastes"),
                            derriere = e.texte("derriere", "contrastes"),
                            minimum = (e["minimum"] as? Number)?.toDouble() ?: throw ErreurJetons("contrastes : « minimum » manquant"),
                            usage = e.texte("usage", "contrastes"),
                        )
                    listOf(exigence.devant, exigence.derriere).firstOrNull { it !in connues }?.let {
                        throw ErreurJetons("contrastes (${exigence.usage}) : couleur inconnue « $it »")
                    }
                    exigence
                }

            val textes =
                racine.objet("textes").map { (nom, brut) ->
                    verifierNom(nom)
                    val t = brut as? Map<String, Any?> ?: throw ErreurJetons("texte « $nom » : objet attendu")
                    StyleTexte(nom, t.texte("role", nom), t.entier("taille", nom), t.entier("graisse", nom), t.entier("interligne", nom))
                        .also {
                            if (it.graisse !in GRAISSE_MIN..GRAISSE_MAX) throw ErreurJetons("texte « $nom » : graisse hors de 100 à 900")
                            if (it.interligne < it.taille) throw ErreurJetons("texte « $nom » : interligne plus petit que la taille")
                        }
                }
            return Jetons(couleurs, contrastes, textes, racine.mesures("rayons"), racine.mesures("tailles"))
        }

        private fun verifierNom(nom: String) {
            if (!NOM_VALIDE.matches(nom)) throw ErreurJetons("nom « $nom » invalide (lettres et chiffres, commence par une minuscule)")
        }

        @Suppress("UNCHECKED_CAST")
        private fun Map<String, Any?>.objet(cle: String): Map<String, Any?> =
            this[cle] as? Map<String, Any?> ?: throw ErreurJetons("section « $cle » manquante")

        private fun Map<String, Any?>.liste(cle: String): List<Any?> =
            this[cle] as? List<Any?> ?: throw ErreurJetons("section « $cle » manquante")

        private fun Map<String, Any?>.texte(
            cle: String,
            ou: String,
        ): String = this[cle] as? String ?: throw ErreurJetons("$ou : « $cle » manquant")

        private fun Map<String, Any?>.entier(
            cle: String,
            ou: String,
        ): Int = (this[cle] as? Number)?.toInt() ?: throw ErreurJetons("$ou : « $cle » manquant")

        @Suppress("UNCHECKED_CAST")
        private fun Map<String, Any?>.mesures(cle: String): List<Mesure> =
            objet(cle).map { (nom, brut) ->
                verifierNom(nom)
                val m = brut as? Map<String, Any?> ?: throw ErreurJetons("$cle « $nom » : objet attendu")
                Mesure(nom, m.texte("role", nom), m.entier("dp", nom))
            }
    }
}
