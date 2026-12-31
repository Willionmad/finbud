package app.finbud.core.domain

import app.finbud.core.model.ProfilBudget
import app.finbud.core.model.Projet
import app.finbud.core.model.Versement
import app.finbud.core.money.Montant
import app.finbud.core.money.somme
import app.finbud.core.time.MoisBudgetaire
import kotlinx.datetime.LocalDate

/*
 * Épargne prévue et versements (A23, points 8 et 43 ; V2_13 §3 ; questions 2, 6 et 7 du 31/12) :
 * - E = somme des mensualités des projets, figée le premier jour du mois et déduite dès ce jour-là ;
 * - mensualité d'un projet avec une cible ET une date cible : (cible − déjà épargné au début du mois) ÷ mois restants
 *   jusqu'au mois de la date cible compris, arrondie au plus proche ; sinon, sa part de l'épargne globale ;
 * - un projet compte à partir du mois qui suit sa création ; ceux de l'onboarding comptent dès le premier mois ;
 * - versements jusqu'à E : aucun effet ; au-delà, le dépassement est déduit du reste à vivre.
 */

private const val POURCENT = 100L

/** Comment la mensualité d'un projet a été obtenue (pour l'écran 4.2). */
enum class EtatMensualite {
    /** Cible et date cible : mensualité conseillée de 4.2. */
    CONSEILLEE,

    /** Sans cible ou sans date cible : part de l'épargne globale choisie en 1.4 et 1.5. */
    PART_EPARGNE_GLOBALE,

    /** Cible déjà atteinte : plus rien à mettre de côté. */
    CIBLE_ATTEINTE,

    /** Date cible dépassée sans cible atteinte : 0 €, l'écran propose de changer la date (question 7). */
    ECHEANCE_DEPASSEE,
}

/** La mensualité d'un projet pour un mois. */
data class Mensualite(
    val projetId: String,
    val montant: Montant,
    val etat: EtatMensualite,
)

/**
 * Partage l'épargne globale entre les projets selon leur part (en %) : chaque part est arrondie au plus proche, puis
 * l'écart est porté par le projet de priorité 1 (question 6) ; si cela le rendait négatif, par la plus grosse part.
 * La somme des parts vaut exactement `épargne × total des parts ÷ 100` (l'épargne entière quand les parts font 100 %).
 *
 * Exemple : 171,65 € en 50 / 30 / 20 % → 85,82 € (priorité 1) · 51,50 € · 34,33 €.
 * Le résultat ne dépend pas de l'ordre de la liste.
 */
fun repartirEpargneGlobale(
    epargneGlobale: Montant,
    projets: List<Projet>,
): Map<String, Montant> {
    require(projets.distinctBy { it.id }.size == projets.size) { "Projet en double" }
    if (projets.isEmpty()) return emptyMap()
    val tries = projets.sortedWith(compareBy({ it.priorite }, { it.id }))
    val totalDesParts = tries.sumOf { it.partEpargne.toLong() }
    val cible = epargneGlobale.proportion(totalDesParts, POURCENT)
    val parts = tries.associate { it.id to epargneGlobale.proportion(it.partEpargne.toLong(), POURCENT) }.toMutableMap()
    val ecart = cible - parts.values.somme()
    val premier = tries.first().id
    val porteur =
        if (parts.getValue(premier) + ecart >= Montant.ZERO) premier else parts.maxBy { it.value }.key
    parts[porteur] = parts.getValue(porteur) + ecart
    return parts
}

/** Ce qui a été épargné sur un projet avant le premier jour de [mois] : épargne de départ + versements antérieurs. */
fun epargneAuDebutDuMois(
    projet: Projet,
    versements: List<Versement>,
    mois: MoisBudgetaire,
): Montant =
    projet.epargneDeDepart +
        versements.filter { it.projetId == projet.id && it.date < mois.debut }.map { it.montant }.somme()

/** Vrai si le projet compte dans l'épargne prévue de [mois] (créé avant ce mois, ou pendant l'onboarding). */
fun compteDansLEpargnePrevue(
    projet: Projet,
    profil: ProfilBudget,
    mois: MoisBudgetaire,
): Boolean = projet.dateCreation < mois.debut || projet.dateCreation <= profil.dateInstallation

/** Mensualités des projets qui comptent dans [mois], par ordre de priorité. */
fun mensualites(
    profil: ProfilBudget,
    projets: List<Projet>,
    versements: List<Versement>,
    mois: MoisBudgetaire,
): List<Mensualite> {
    val parts = repartirEpargneGlobale(profil.epargneGlobale, projets)
    return projets
        .filter { compteDansLEpargnePrevue(it, profil, mois) }
        .sortedWith(compareBy({ it.priorite }, { it.id }))
        .map { mensualite(it, parts.getValue(it.id), epargneAuDebutDuMois(it, versements, mois), mois) }
}

/** E : épargne prévue de [mois], à figer le premier jour (A23, Q5). */
fun epargnePrevue(
    profil: ProfilBudget,
    projets: List<Projet>,
    versements: List<Versement>,
    mois: MoisBudgetaire,
): Montant = mensualites(profil, projets, versements, mois).map { it.montant }.somme()

/**
 * V : versements faits vers les projets pendant [mois] (projets créés en cours de mois compris), à partir de [depuis] :
 * le mois de l'installation, un versement daté d'avant l'installation ne compte pas, comme une dépense (DA-042).
 */
fun versementsDuMois(
    versements: List<Versement>,
    mois: MoisBudgetaire,
    depuis: LocalDate = mois.debut,
): Montant = versements.filter { it.date in mois && it.date >= depuis }.map { it.montant }.somme()

/**
 * max(0 ; V − E) : la part des versements qui dépasse l'épargne prévue, déduite du reste à vivre.
 * Exemple : 271,65 € versés pour 171,65 € prévus → 100,00 € déduits. Le mois de l'installation, on compare à E entier.
 */
fun depassementEpargne(
    versementsDuMois: Montant,
    epargnePrevue: Montant,
): Montant = maxOf(Montant.ZERO, versementsDuMois - epargnePrevue)

private fun mensualite(
    projet: Projet,
    partEpargneGlobale: Montant,
    dejaEpargne: Montant,
    mois: MoisBudgetaire,
): Mensualite {
    val cible = projet.cible
    val dateCible = projet.dateCible
    if (cible == null || dateCible == null) {
        return Mensualite(projet.id, partEpargneGlobale, EtatMensualite.PART_EPARGNE_GLOBALE)
    }
    val reste = cible - dejaEpargne
    val moisRestants = mois.nombreDeMoisJusqua(dateCible)
    return when {
        reste <= Montant.ZERO -> Mensualite(projet.id, Montant.ZERO, EtatMensualite.CIBLE_ATTEINTE)
        moisRestants == 0 -> Mensualite(projet.id, Montant.ZERO, EtatMensualite.ECHEANCE_DEPASSEE)
        else -> Mensualite(projet.id, reste.proportion(1, moisRestants.toLong()), EtatMensualite.CONSEILLEE)
    }
}
