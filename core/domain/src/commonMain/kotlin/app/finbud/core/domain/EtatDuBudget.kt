package app.finbud.core.domain

import app.finbud.core.model.Charge
import app.finbud.core.model.Depense
import app.finbud.core.model.MoisBudgetaireFige
import app.finbud.core.model.ProfilBudget
import app.finbud.core.model.Projet
import app.finbud.core.model.Revenu
import app.finbud.core.model.Versement
import app.finbud.core.money.Montant
import app.finbud.core.time.MoisBudgetaire
import kotlinx.datetime.LocalDate

/*
 * Le moteur du budget (A23 ; V2_13 §0 à §2 ; questions 1 à 3 du 31/12) :
 *
 *   B0             = RF − C − E    (le mois de l'installation : (B0 + rattrapages) × j ÷ N − rattrapages, DA-042)
 *   Reste à vivre  = B0 + RV − D − Q − max(0 ; V − E)
 *   Budget du jour = max(0 ; reste + Dj) ÷ jours restants (jour courant inclus)
 *   Santé          = reste ÷ (B0 + RV), en pourcentage entier
 *
 * Exemple d'Alex le 23/11/2026 : 690,68 € de reste, 89,58 € par jour, 45 % « Sereine ».
 */

private const val POURCENT = 100L

/** Au-dessus de 40 % : Sereine (A7, A25). */
private const val SEUIL_SEREINE = 40

/** À partir de 15 % : Vigilante ; en dessous : Alerte. */
private const val SEUIL_VIGILANTE = 15

/** Les trois zones de santé de l'accueil et du Coach (A25). */
enum class ZoneSante {
    ALERTE,
    VIGILANTE,
    SEREINE,
}

/** Pourcentage de budget restant (0 à 100) et sa zone. */
data class Sante(
    val pourcentage: Int,
    val zone: ZoneSante,
)

/** Tout ce que l'accueil (2.1, 2.1b) affiche sur le budget, calculé pour un jour donné. */
data class EtatDuBudget(
    val mois: MoisBudgetaire,
    /** B0 du mois entier, recalculé (question 1). */
    val budgetLibre: Montant,
    /** B0 compté ce mois-ci : au prorata le mois de l'installation, sinon égal à [budgetLibre]. */
    val budgetLibreCompte: Montant,
    val epargnePrevue: Montant,
    val revenus: RevenusDuMois,
    val depenses: DepensesDuMois,
    /** Versements au-delà de l'épargne prévue, déduits du reste. */
    val depassementEpargne: Montant,
    /** Part de ce dépassement créée aujourd'hui : traitée comme un achat du jour pour le budget du jour (DA-042). */
    val depassementDuJour: Montant,
    /** R : ce qu'on peut encore dépenser librement ce mois-ci (négatif si le budget est dépassé). */
    val resteAVivre: Montant,
    val joursRestants: Int,
    /** Budget du jour : fixe pendant toute la journée (calculé sans les achats du jour). */
    val budgetDuJour: Montant,
    /** « Budget du mois dépassé de X € » : 0 tant que le reste est positif. */
    val budgetDepasseDe: Montant,
    /** `null` sans revenu (B0 + RV ≤ 0) : pas de pourcentage (question 3). */
    val sante: Sante?,
    /** « Déjà engagé pour [mois] » (paiements différés des mois à venir). */
    val dejaEngage: List<Engagement>,
    /** Vrai le mois de l'installation, compté au prorata (« 1er mois · 8 jours », 2.1b). */
    val estAuProrata: Boolean,
)

/** Toutes les données saisies dont le moteur a besoin (la couche des données les lit dans la base). */
data class DonneesDuBudget(
    val profil: ProfilBudget,
    val charges: List<Charge> = emptyList(),
    val revenus: List<Revenu> = emptyList(),
    val projets: List<Projet> = emptyList(),
    val versements: List<Versement> = emptyList(),
    val depenses: List<Depense> = emptyList(),
) {
    init {
        // Un identifiant en double compterait deux fois un projet, une charge… (revue de clôture, DA-042).
        require(charges.sansDoublon { it.id }) { "Charge en double" }
        require(revenus.sansDoublon { it.id }) { "Revenu en double" }
        require(projets.sansDoublon { it.id }) { "Projet en double" }
        require(versements.sansDoublon { it.id }) { "Versement en double" }
        require(depenses.sansDoublon { it.id }) { "Dépense en double" }
    }
}

private fun <T> List<T>.sansDoublon(cle: (T) -> String): Boolean = distinctBy(cle).size == size

/**
 * Ce qui se fige le premier jour du mois qui contient [jour] (V2_13 §8 ; question 1) : dates, épargne prévue,
 * jours du prorata et B0 de ce jour-là. La couche des données le calcule une fois et le garde ; les projets créés
 * ou modifiés ensuite ne changent E que le mois suivant (V2_13 §3). Un jour d'avant l'installation (fuseau qui
 * change, date reculée à la main) compte comme le jour de l'installation (DA-042).
 */
fun figerLeMois(
    donnees: DonneesDuBudget,
    jour: LocalDate,
): MoisBudgetaireFige {
    val profil = donnees.profil
    val mois = MoisBudgetaire.contenant(maxOf(jour, profil.dateInstallation), profil.jourDebutMois)
    val epargne = epargnePrevue(profil, donnees.projets, donnees.versements, mois)
    return MoisBudgetaireFige(
        mois = mois,
        epargnePrevue = epargne,
        joursDuProrata = mois.joursDuProrata(profil.dateInstallation),
        b0DuPremierJour = budgetLibre(donnees.revenus, donnees.charges, epargne, mois),
    )
}

/**
 * Budget conseillé par jour de l'onboarding (1.6) : B0 ÷ N, le nombre réel de jours du mois (A23, point 21).
 * Novembre : 1 544,86 ÷ 30 = 51,50 € ; décembre : 1 544,86 ÷ 31 = 49,83 €. Jamais négatif, comme l'accueil.
 */
fun budgetConseilleParJour(
    budgetLibre: Montant,
    mois: MoisBudgetaire,
): Montant = maxOf(Montant.ZERO, budgetLibre).proportion(1, mois.nombreDeJours.toLong())

/**
 * L'état du budget le jour [aujourdhui], qui doit être dans le mois figé [fige], pour [moi]. Un jour d'avant
 * l'installation compte comme le jour de l'installation.
 */
fun etatDuBudget(
    fige: MoisBudgetaireFige,
    donnees: DonneesDuBudget,
    aujourdhui: LocalDate,
    moi: String,
): EtatDuBudget {
    val installation = donnees.profil.dateInstallation
    val jour = maxOf(aujourdhui, installation)
    val mois = fige.mois
    val joursRestants = mois.joursRestants(jour)
    val b0 = budgetLibre(donnees.revenus, donnees.charges, fige.epargnePrevue, mois)
    // Le premier mois, seul B0 hors rattrapages est au prorata : un rattrapage sort du compte en entier (DA-042).
    val rattrapages = totalRattrapages(donnees.charges, mois)
    val b0Compte =
        (b0 + rattrapages).proportion(fige.joursDuProrata.toLong(), mois.nombreDeJours.toLong()) - rattrapages
    val vus = revenusDuMois(donnees.revenus, mois, jour, installation)
    val faites = depensesDuMois(donnees.depenses, mois, jour, installation, moi)
    // Le mois de l'installation aussi, on compare à E entier : suivre son plan ne coûte rien (question 2).
    val verses = versementsDuMois(donnees.versements, mois, depuis = installation)
    val depassement = depassementEpargne(verses, fige.epargnePrevue)
    // Un versement en plus fait aujourd'hui ne doit pas faire bouger le budget du jour (point 21).
    val versesAujourdhui = versementsDuMois(donnees.versements.filter { it.date == jour }, mois, depuis = installation)
    val depassementDuJour = depassement - depassementEpargne(verses - versesAujourdhui, fige.epargnePrevue)
    val reste = b0Compte + vus.variablesRecus - faites.personnelles - faites.partPartagee - depassement
    return EtatDuBudget(
        mois = mois,
        budgetLibre = b0,
        budgetLibreCompte = b0Compte,
        epargnePrevue = fige.epargnePrevue,
        revenus = vus,
        depenses = faites,
        depassementEpargne = depassement,
        depassementDuJour = depassementDuJour,
        resteAVivre = reste,
        joursRestants = joursRestants,
        budgetDuJour = budgetDuJour(reste, faites.duJour + depassementDuJour, joursRestants),
        budgetDepasseDe = if (reste.estNegatif) -reste else Montant.ZERO,
        sante = sante(reste, b0Compte + vus.variablesRecus),
        dejaEngage = dejaEngage(donnees.depenses, mois, moi),
        estAuProrata = fige.estAuProrata,
    )
}

/**
 * Budget du jour = max(0 ; reste + dépenses du jour) ÷ jours restants, arrondi au centime le plus proche.
 * Sans les dépenses du jour : il ne bouge pas pendant la journée. Exemple : (690,68 + 25,95) ÷ 8 = 89,58 €.
 */
fun budgetDuJour(
    resteAVivre: Montant,
    depensesDuJour: Montant,
    joursRestants: Int,
): Montant {
    require(joursRestants >= 1) { "Au moins un jour restant (le jour courant)" }
    return maxOf(Montant.ZERO, resteAVivre + depensesDuJour).proportion(1, joursRestants.toLong())
}

/**
 * Santé (question 3) : reste ÷ (B0 + RV) en pourcentage entier, arrondi au plus proche (moitié vers le haut) ;
 * reste négatif → 0 % ; la zone se lit sur le pourcentage affiché : Sereine au-dessus de 40, Vigilante de 15 à 40,
 * Alerte en dessous de 15. Sans revenu (base ≤ 0) : `null`. Exemple : 690,68 ÷ 1 544,86 = 44,7 % → 45 % Sereine.
 */
fun sante(
    resteAVivre: Montant,
    base: Montant,
): Sante? {
    if (base <= Montant.ZERO) return null
    // proportion() calcule en centimes : (reste × 100 ÷ base) « en centimes » est ici un pourcentage entier.
    val pourcentage =
        resteAVivre
            .proportion(POURCENT, base.centimes)
            .centimes
            .coerceIn(0, POURCENT)
            .toInt()
    val zone =
        when {
            pourcentage > SEUIL_SEREINE -> ZoneSante.SEREINE
            pourcentage >= SEUIL_VIGILANTE -> ZoneSante.VIGILANTE
            else -> ZoneSante.ALERTE
        }
    return Sante(pourcentage, zone)
}
