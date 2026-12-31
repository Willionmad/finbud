package app.finbud.core.domain

import app.finbud.core.model.FrequenceRevenu
import app.finbud.core.model.NatureRevenu
import app.finbud.core.model.Revenu
import app.finbud.core.money.Montant
import app.finbud.core.money.somme
import app.finbud.core.time.MoisBudgetaire
import kotlinx.datetime.LocalDate

/*
 * Revenus (A13, A23 point 45 ; V2_13 §4 ; question 4 du 31/12) :
 * - fixes : comptés dès le premier jour, dans le mois de leur date prévue, même s'ils arrivent plus tard ;
 *   un fixe mensuel compte une fois par mois (sans date aussi) ; trimestriel, annuel ou « une fois » : en entier dans
 *   le mois de sa date, sans lissage ; non mensuel sans date : pas compté ;
 * - variables : comptés une fois reçus (automatiquement à leur date, A13) ; ceux du mois pas encore reçus
 *   s'affichent « + x € à venir » sans être comptés ;
 * - mois de l'installation (au prorata) : un revenu variable daté d'avant l'installation ne compte pas, comme une
 *   dépense d'avant l'installation (question 2).
 */

/** Les revenus d'un mois budgétaire, vus le jour [aujourdhui]. */
data class RevenusDuMois(
    /** RF : revenus fixes du mois, comptés dès le premier jour. */
    val fixes: Montant,
    /** RV : revenus variables déjà reçus dans le mois. */
    val variablesRecus: Montant,
    /** Revenus variables attendus plus tard dans le mois (« + x € à venir », non comptés). */
    val variablesAVenir: Montant,
)

/** RF : revenus fixes comptés dans [mois] (ne dépend pas de la date du jour). */
fun revenusFixes(
    revenus: List<Revenu>,
    mois: MoisBudgetaire,
): Montant =
    revenus
        .filter { it.nature == NatureRevenu.FIXE }
        .map { it.montant * nombreDeFoisFixe(it, mois).toLong() }
        .somme()

/** Revenus fixes, variables reçus et variables à venir de [mois], vus le jour [aujourdhui]. */
fun revenusDuMois(
    revenus: List<Revenu>,
    mois: MoisBudgetaire,
    aujourdhui: LocalDate,
    dateInstallation: LocalDate,
): RevenusDuMois {
    val versementsVariables =
        revenus
            .filter { it.nature == NatureRevenu.VARIABLE }
            .flatMap { revenu -> datesDuRevenu(revenu, mois).map { date -> date to revenu.montant } }
            .filter { (date, _) -> date >= dateInstallation }
    val (recus, aVenir) = versementsVariables.partition { (date, _) -> date <= aujourdhui }
    return RevenusDuMois(
        fixes = revenusFixes(revenus, mois),
        variablesRecus = recus.map { it.second }.somme(),
        variablesAVenir = aVenir.map { it.second }.somme(),
    )
}

/** Combien de fois un revenu fixe compte dans [mois]. */
private fun nombreDeFoisFixe(
    revenu: Revenu,
    mois: MoisBudgetaire,
): Int {
    val date = revenu.datePrevue
    return when {
        // Mensuel : une fois par mois, dès le mois de sa première date (ou toujours, s'il est sans date).
        revenu.frequence == FrequenceRevenu.MENSUELLE -> if (date == null || date <= mois.fin) 1 else 0

        else -> datesDuRevenu(revenu, mois).size
    }
}

/** Dates du revenu qui tombent dans [mois] (vide s'il est sans date). */
private fun datesDuRevenu(
    revenu: Revenu,
    mois: MoisBudgetaire,
): List<LocalDate> {
    val date = revenu.datePrevue
    val cycle = revenu.frequence.moisParCycle
    return when {
        date == null -> emptyList()

        // « Une fois » : seulement le mois de sa date.
        cycle == null -> listOfNotNull(date.takeIf { it in mois })

        else -> occurrencesDans(date, cycle, mois)
    }
}
