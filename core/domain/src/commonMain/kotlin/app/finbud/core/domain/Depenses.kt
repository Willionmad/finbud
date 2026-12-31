package app.finbud.core.domain

import app.finbud.core.model.Depense
import app.finbud.core.money.Montant
import app.finbud.core.money.repartir
import app.finbud.core.money.somme
import app.finbud.core.time.MoisBudgetaire
import kotlinx.datetime.LocalDate

/*
 * Dépenses du mois (A23 ; V2_13 §0, §5, §6 ; question 2 du 31/12) :
 * - D : dépenses personnelles comptées dans le mois (date d'achat, ou date de débit pour un paiement différé) ;
 * - Q : ma part des dépenses partagées comptées dans le mois (la part de chacun compte au débit) ;
 * - Dj : ce qui a été acheté aujourd'hui et compte dans ce mois (ma part pour une dépense partagée) ;
 * - un chèque annulé ne compte nulle part ;
 * - une dépense rangée avant l'installation ne compte pas : le prorata du premier mois la couvre déjà.
 */

/** Ce que les dépenses retirent du mois, vu le jour [aujourdhui]. */
data class DepensesDuMois(
    /** D : dépenses personnelles. */
    val personnelles: Montant,
    /** Q : ma part des dépenses partagées. */
    val partPartagee: Montant,
    /** Dj : achats du jour comptés dans ce mois (ligne « Aujourd'hui x / y »). */
    val duJour: Montant,
) {
    /** D + Q : total « Compté en [mois] » de la liste 2.4. */
    val total: Montant get() = personnelles + partPartagee
}

/** Ce qui est déjà engagé pour un mois à venir (« Déjà engagé pour décembre : 300 € », 2.1). */
data class Engagement(
    val mois: MoisBudgetaire,
    val montant: Montant,
)

/**
 * Ce que la dépense me coûte, à moi ([moi]) : tout pour une dépense personnelle ; ma part pour une dépense partagée
 * (calculée par `repartir`, centime restant au payeur, DA-017) ; 0 si je ne fais pas partie du partage.
 */
fun maPart(
    depense: Depense,
    moi: String,
): Montant {
    val partage = depense.partage ?: return depense.montant
    val index = partage.membres.indexOf(moi)
    return if (index < 0) {
        Montant.ZERO
    } else {
        repartir(depense.montant, partage.poids, partage.membres.indexOf(partage.payeur))[index]
    }
}

/** Vrai si la dépense compte dans [mois] : pas annulée, rangée dans ce mois, pas avant l'installation. */
fun compteDansLeMois(
    depense: Depense,
    mois: MoisBudgetaire,
    dateInstallation: LocalDate,
): Boolean =
    !depense.estAnnulee &&
        depense.dateDeRattachement in mois &&
        depense.dateDeRattachement >= dateInstallation

/** D, Q et Dj de [mois] pour [moi], le jour [aujourdhui]. */
fun depensesDuMois(
    depenses: List<Depense>,
    mois: MoisBudgetaire,
    aujourdhui: LocalDate,
    dateInstallation: LocalDate,
    moi: String,
): DepensesDuMois {
    val comptees = depenses.filter { compteDansLeMois(it, mois, dateInstallation) }
    val (partagees, personnelles) = comptees.partition { it.partage != null }
    return DepensesDuMois(
        personnelles = personnelles.map { it.montant }.somme(),
        partPartagee = partagees.map { maPart(it, moi) }.somme(),
        duJour = comptees.filter { it.dateAchat == aujourdhui }.map { maPart(it, moi) }.somme(),
    )
}

/**
 * Les mois **après** [mois] où des paiements différés sont déjà engagés, dans l'ordre, avec ma part
 * (V2_13 §5 : le mois courant n'est pas touché ; ligne « Déjà engagé pour [mois] » seulement s'il y en a).
 */
fun dejaEngage(
    depenses: List<Depense>,
    mois: MoisBudgetaire,
    moi: String,
): List<Engagement> =
    depenses
        .filter { !it.estAnnulee && it.dateDeRattachement > mois.fin }
        .groupBy { MoisBudgetaire.contenant(it.dateDeRattachement, mois.jourDebut) }
        .map { (moisFutur, liste) -> Engagement(moisFutur, liste.map { maPart(it, moi) }.somme()) }
        .filter { it.montant > Montant.ZERO }
        .sortedBy { it.mois.debut }
