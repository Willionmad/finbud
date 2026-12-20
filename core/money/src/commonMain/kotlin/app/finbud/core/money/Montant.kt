package app.finbud.core.money

import kotlin.jvm.JvmInline

/**
 * Une somme d'argent, stockée en **centimes entiers** (V2_24 C.3).
 *
 * Exemple : 1 544,86 € est rangé comme `Montant(154_486)`.
 * Jamais de nombre à virgule pour l'argent (règle vérifiée à chaque construction).
 * Tous les calculs refusent de déborder au lieu de donner un résultat faux.
 */
@JvmInline
value class Montant(
    val centimes: Long,
) : Comparable<Montant> {
    operator fun plus(autre: Montant): Montant = Montant(CalculVerifie.additionner(centimes, autre.centimes))

    operator fun minus(autre: Montant): Montant = Montant(CalculVerifie.soustraire(centimes, autre.centimes))

    operator fun unaryMinus(): Montant = Montant(CalculVerifie.opposer(centimes))

    /** Multiplie par un nombre entier (ex. une charge × 12 mois). */
    operator fun times(nombre: Long): Montant = Montant(CalculVerifie.multiplier(centimes, nombre))

    /**
     * Une fraction du montant, arrondie au centime le plus proche (moitié vers le haut).
     * Exemple : 10 % de 1 716,51 € = `proportion(10, 100)` = 171,65 €.
     */
    fun proportion(
        numerateur: Long,
        denominateur: Long,
    ): Montant = Montant(CalculVerifie.diviserArrondi(CalculVerifie.multiplier(centimes, numerateur), denominateur))

    val estNegatif: Boolean get() = centimes < 0

    override fun compareTo(other: Montant): Int = centimes.compareTo(other.centimes)

    override fun toString(): String = "Montant($centimes centimes)"

    companion object {
        val ZERO = Montant(0)

        /** Construit un montant à partir d'euros et de centimes : `deEuros(1544, 86)` = 1 544,86 €. */
        fun deEuros(
            euros: Long,
            centimes: Int = 0,
        ): Montant {
            require(euros >= 0 && centimes in 0..CENTIMES_MAX) { "Euros positifs et centimes entre 0 et 99" }
            val enCentimes = CalculVerifie.multiplier(euros, CENTIMES_PAR_EURO)
            return Montant(CalculVerifie.additionner(enCentimes, centimes.toLong()))
        }

        internal const val CENTIMES_PAR_EURO = 100L
        private const val CENTIMES_MAX = 99
    }
}

/** Somme d'une liste de montants (vérifiée). */
fun Iterable<Montant>.somme(): Montant = fold(Montant.ZERO) { total, m -> total + m }
