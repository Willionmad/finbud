package app.finbud.core.domain

import app.finbud.core.model.Charge
import app.finbud.core.model.FrequenceCharge
import app.finbud.core.money.Montant
import app.finbud.core.money.somme
import app.finbud.core.time.MoisBudgetaire
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/*
 * Charges fixes (A23, point 45 ; V2_13 §4) :
 * - toutes déduites dès le premier jour du mois, prélevées ou non, même « à préciser » ; la date ne sert qu'à
 *   l'affichage et au rattrapage ;
 * - trimestrielles et annuelles lissées (÷ 3, ÷ 12) ; le mois du prélèvement, un rattrapage complète ce qui n'a pas
 *   pu être mis de côté (montant réel − mensualité × mois mis de côté) ; il règle aussi les centimes perdus par
 *   l'arrondi du lissage et peut donc être négatif de quelques centimes (question 5 du 31/12) ;
 * - ajoutée ou modifiée en cours de mois : effet immédiat ;
 * - supprimée en cours de mois : elle reste comptée si son prélèvement du mois a déjà eu lieu, sinon elle sort du
 *   mois ; une charge sans date sort ; une charge lissée sort sauf si elle a été prélevée ce mois-ci (question 8).
 */

/**
 * Ce qu'une charge coûte dans un mois budgétaire.
 *
 * @property prelevements dates de prélèvement de la charge dans ce mois (affichage : « Prochains prélèvements »).
 */
data class ChargeDuMois(
    val charge: Charge,
    val equivalentMensuel: Montant,
    val rattrapage: Montant,
    val prelevements: List<LocalDate>,
) {
    /** Montant déduit du mois : équivalent mensuel + rattrapage éventuel. */
    val total: Montant get() = equivalentMensuel + rattrapage
}

/**
 * Équivalent mensuel d'une charge : le montant pour une charge mensuelle, ÷ 3 ou ÷ 12 sinon, arrondi au centime le
 * plus proche. Exemples : 261,06 € par trimestre → 87,02 € ; 180 € par an → 15,00 €.
 */
fun equivalentMensuel(charge: Charge): Montant = charge.montant.proportion(1, charge.frequence.moisParCycle.toLong())

/** La charge dans [mois], ou `null` si elle ne compte pas dans ce mois (ajoutée après, supprimée avant). */
fun chargeDuMois(
    charge: Charge,
    mois: MoisBudgetaire,
): ChargeDuMois? {
    val suppression = charge.dateSuppression
    val prelevements = datesDePrelevement(charge, mois).filter { it >= charge.dateAjout }
    val absente = charge.dateAjout > mois.fin || (suppression != null && suppression < mois.debut)
    // Supprimée pendant le mois : gardée seulement si un prélèvement a déjà eu lieu (question 8).
    val retireeDuMois = suppression != null && suppression <= mois.fin && prelevements.none { it <= suppression }
    if (absente || retireeDuMois) return null

    val premierPrelevement = prelevements.firstOrNull()
    val rattrapage =
        if (charge.frequence == FrequenceCharge.MENSUELLE || premierPrelevement == null) {
            Montant.ZERO
        } else {
            rattrapage(charge, mois.jourDebut, premierPrelevement)
        }
    return ChargeDuMois(charge, equivalentMensuel(charge), rattrapage, prelevements)
}

/** Les charges qui comptent dans [mois] (dans l'ordre reçu). */
fun chargesDuMois(
    charges: List<Charge>,
    mois: MoisBudgetaire,
): List<ChargeDuMois> = charges.mapNotNull { chargeDuMois(it, mois) }

/** C : total des charges déduites dès le premier jour de [mois] (équivalents mensuels + rattrapages). */
fun totalCharges(
    charges: List<Charge>,
    mois: MoisBudgetaire,
): Montant = chargesDuMois(charges, mois).map { it.total }.somme()

/** Total des rattrapages de [mois] : compté en entier, hors du prorata du premier mois (DA-042). */
fun totalRattrapages(
    charges: List<Charge>,
    mois: MoisBudgetaire,
): Montant = chargesDuMois(charges, mois).map { it.rattrapage }.somme()

/**
 * Rattrapage annoncé dès la saisie dans 6.9 (V2_13 §4) : celui du premier prélèvement à partir de l'ajout.
 * Zéro pour une charge mensuelle ou sans date.
 *
 * Exemple : assurance auto de 261,06 € par trimestre ajoutée le 01/11 et prélevée le 25/11 → 174,04 €.
 */
fun rattrapageAnnonce(
    charge: Charge,
    jourDebut: Int,
): Montant {
    val ancre = charge.datePrelevement ?: return Montant.ZERO
    // Premier prélèvement à partir de l'ajout : l'ancre elle-même en général (c'est « le prochain prélèvement »).
    var k = 0
    var prelevement = ancre
    while (prelevement < charge.dateAjout) {
        k++
        prelevement = ancre.plus(k * charge.frequence.moisParCycle, DateTimeUnit.MONTH)
    }
    return rattrapage(charge, jourDebut, prelevement)
}

/** Dates de prélèvement de la charge dans [mois] (vide si « à préciser »). */
private fun datesDePrelevement(
    charge: Charge,
    mois: MoisBudgetaire,
): List<LocalDate> {
    val jour = charge.jourDuMois
    val ancre = charge.datePrelevement
    return when {
        jour != null -> datesDuJour(jour, mois)
        ancre != null -> occurrencesDans(ancre, charge.frequence.moisParCycle, mois)
        else -> emptyList()
    }
}

/**
 * Rattrapage d'une charge non mensuelle prélevée le [prelevement] :
 * montant réel − équivalent mensuel × mois mis de côté.
 *
 * Les mois mis de côté vont du plus tardif de ces deux mois : celui de l'ajout, ou celui qui suit le prélèvement
 * précédent, jusqu'au mois du prélèvement compris ; jamais plus de 3 ou 12 (question 5).
 * Exemples (V2_13 §4) : ajoutée en novembre, prélevée le 25/11 → 1 mois, 261,06 − 87,02 = 174,04 € ;
 * annuelle de 180 € ajoutée en novembre, prélevée le 15/03 → 5 mois, 180 − 75 = 105,00 €.
 */
private fun rattrapage(
    charge: Charge,
    jourDebut: Int,
    prelevement: LocalDate,
): Montant {
    val cycle = charge.frequence.moisParCycle
    val apresLePrecedent =
        MoisBudgetaire.contenant(prelevement.minus(cycle, DateTimeUnit.MONTH), jourDebut).suivant()
    val moisDeLAjout = MoisBudgetaire.contenant(charge.dateAjout, jourDebut)
    val debutDeLEpargne = if (moisDeLAjout.debut > apresLePrecedent.debut) moisDeLAjout else apresLePrecedent
    val moisMisDeCote = minOf(cycle, debutDeLEpargne.nombreDeMoisJusqua(prelevement))
    return charge.montant - equivalentMensuel(charge) * moisMisDeCote.toLong()
}
