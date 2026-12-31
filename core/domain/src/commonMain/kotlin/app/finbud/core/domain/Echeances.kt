package app.finbud.core.domain

import app.finbud.core.time.MoisBudgetaire
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import kotlinx.datetime.plus

/*
 * Dates qui reviennent (prélèvements, revenus) : où tombent-elles dans un mois budgétaire ?
 */

private const val MOIS_PAR_AN = 12

/** Janvier a 31 jours : point de départ des dates « le N de chaque mois ». */
private const val ANNEE_DE_DEPART = 2000

/**
 * Les dates `ancre + k × cycle mois` (k = 0, 1, 2…) qui tombent dans [mois], dans l'ordre.
 *
 * Chaque date est calculée **depuis l'ancre** : un prélèvement du 31 tombe le 28 ou le 29 en février, puis de nouveau
 * le 31 en mars (pas de glissement). Les dates avant l'ancre ne comptent pas (ce qui n'a pas encore commencé).
 */
internal fun occurrencesDans(
    ancre: LocalDate,
    cycleMois: Int,
    mois: MoisBudgetaire,
): List<LocalDate> {
    val ecart = rangCivil(mois.debut) - rangCivil(ancre)
    // On démarre un cycle avant le premier candidat possible : la boucle s'arrête vite (un mois dure au plus 31 jours).
    var k = maxOf(0, (ecart - 1).floorDiv(cycleMois))
    val dates = mutableListOf<LocalDate>()
    while (true) {
        val date = ancre.plus(k * cycleMois, DateTimeUnit.MONTH)
        if (date > mois.fin) return dates
        if (date >= mois.debut) dates += date
        k++
    }
}

/**
 * Les dates « le [jour] du mois » (1 à 31, ramené au dernier jour pour un mois plus court) qui tombent dans [mois].
 * En général une seule ; zéro ou deux quand les mois commencent le 29, le 30 ou le 31.
 */
internal fun datesDuJour(
    jour: Int,
    mois: MoisBudgetaire,
): List<LocalDate> = occurrencesDans(LocalDate(ANNEE_DE_DEPART, 1, jour), 1, mois)

/** Numéro du mois civil (année × 12 + mois). */
private fun rangCivil(date: LocalDate): Int = date.year * MOIS_PAR_AN + date.month.number
