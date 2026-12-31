package app.finbud.core.time

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus

/**
 * Un mois budgétaire : du jour J0 (jour du salaire) au jour Jf, soit N jours, de 28 à 31 (V2_13 §0, A4, A23).
 *
 * Il commence chaque mois du calendrier au même jour, le [jourDebut] (1 à 31) :
 * - jour du salaire pour un revenu fixe ; 1 ou 16 selon la quinzaine sans revenu fixe ; 1 sans information (A4) ;
 * - si ce jour n'existe pas dans le mois (le 31 en novembre), le mois commence **le dernier jour** (le 30) (A23) ;
 * - il finit la veille du début du mois suivant.
 *
 * Exemple d'Alex (V2_13 §1) : salaire le 1er, le mois de novembre 2026 va du 01/11 au 30/11 (N = 30).
 *
 * On ne construit un mois que par [contenant] : il est donc toujours valide.
 */
@ConsistentCopyVisibility
data class MoisBudgetaire private constructor(
    /** Premier jour (J0), compris. */
    val debut: LocalDate,
    /** Dernier jour (Jf), compris. */
    val fin: LocalDate,
    /** Jour du mois civil où commence chaque mois budgétaire (1 à 31). */
    val jourDebut: Int,
) {
    /** Nombre réel de jours du mois budgétaire (28 à 31), jamais 30 par principe (A23, point 21). */
    val nombreDeJours: Int get() = debut.daysUntil(fin) + 1

    /** Vrai si [date] fait partie de ce mois budgétaire. */
    operator fun contains(date: LocalDate): Boolean = date in debut..fin

    /**
     * Jours restants, **jour courant inclus** (A23, point 21) : `Jf − aujourd'hui + 1`.
     * Le dernier jour du mois, il en reste 1. Exemple : le 23/11, il reste 8 jours en novembre.
     */
    fun joursRestants(aujourdhui: LocalDate): Int {
        require(aujourdhui in this) { "La date $aujourdhui n'est pas dans le mois $debut → $fin" }
        return aujourdhui.daysUntil(fin) + 1
    }

    /**
     * Nombre de jours comptés au prorata le premier mois (V2_13 §2, « premier mois au prorata ») :
     * - installation pendant ce mois : les jours restants depuis l'installation (le 23/11 → 8 jours sur 30) ;
     * - installation avant ce mois : le mois entier.
     * Un mois qui finit avant l'installation n'a pas de budget : refusé.
     */
    fun joursDuProrata(dateInstallation: LocalDate): Int {
        require(dateInstallation <= fin) { "Mois antérieur à l'installation de FinBud" }
        return if (dateInstallation < debut) nombreDeJours else joursRestants(dateInstallation)
    }

    /** Le mois budgétaire suivant (il commence le lendemain de [fin]). */
    fun suivant(): MoisBudgetaire = contenant(fin.plus(1, DateTimeUnit.DAY), jourDebut)

    /** Le mois budgétaire précédent (il finit la veille de [debut]). */
    fun precedent(): MoisBudgetaire = contenant(debut.minus(1, DateTimeUnit.DAY), jourDebut)

    /**
     * Nombre de mois budgétaires de celui-ci jusqu'à celui qui contient [date], **les deux compris** ;
     * 0 si [date] est avant ce mois.
     *
     * Sert à la mensualité d'un projet (novembre 2026 → date cible en octobre 2027 = 12 mois, V2_13 §3)
     * et à l'épargne mise de côté pour une charge non mensuelle (V2_13 §4).
     */
    fun nombreDeMoisJusqua(date: LocalDate): Int {
        if (date < debut) return 0
        return contenant(date, jourDebut).rang - rang + 1
    }

    /**
     * Numéro du mois civil où le mois budgétaire commence (année × 12 + mois). Chaque mois civil contient
     * exactement un début de mois budgétaire : deux mois budgétaires qui se suivent ont donc des rangs qui se suivent.
     */
    private val rang: Int get() = debut.year * MOIS_PAR_AN + debut.month.number

    companion object {
        /** Dernier jour possible d'un mois civil. */
        const val JOUR_MAX = 31
        private const val MOIS_PAR_AN = 12

        /**
         * Le mois budgétaire qui contient [date], pour des mois qui commencent le [jourDebut] (1 à 31).
         *
         * Exemples : `contenant(23/11/2026, 1)` → 01/11 → 30/11 ; `contenant(10/12/2026, 16)` → 16/11 → 15/12 ;
         * `contenant(15/11/2026, 31)` → 31/10 → 29/11 (novembre n'a pas de 31 : le mois suivant commence le 30/11).
         */
        fun contenant(
            date: LocalDate,
            jourDebut: Int,
        ): MoisBudgetaire {
            require(jourDebut in 1..JOUR_MAX) { "Jour de début entre 1 et 31" }
            val debutDuMoisCivil = debutDansLeMoisCivil(premierDuMois(date), jourDebut)
            val debut =
                if (date >= debutDuMoisCivil) {
                    debutDuMoisCivil
                } else {
                    debutDansLeMoisCivil(premierDuMois(date).minus(1, DateTimeUnit.MONTH), jourDebut)
                }
            val debutSuivant = debutDansLeMoisCivil(premierDuMois(debut).plus(1, DateTimeUnit.MONTH), jourDebut)
            return MoisBudgetaire(debut, debutSuivant.minus(1, DateTimeUnit.DAY), jourDebut)
        }

        /** Le 1er du mois civil de [date]. */
        private fun premierDuMois(date: LocalDate): LocalDate = LocalDate(date.year, date.month, 1)

        /** Jour de début dans le mois civil qui commence le [premier] : le [jourDebut], ou le dernier jour du mois. */
        private fun debutDansLeMoisCivil(
            premier: LocalDate,
            jourDebut: Int,
        ): LocalDate {
            val joursDuMoisCivil = premier.daysUntil(premier.plus(1, DateTimeUnit.MONTH))
            return LocalDate(premier.year, premier.month, minOf(jourDebut, joursDuMoisCivil))
        }
    }
}
