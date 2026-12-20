package app.finbud.core.money

/**
 * Répartit un montant entre plusieurs personnes selon des poids (V2_24 C.3, règle A4).
 *
 * Exemples de poids : 50/50 → `[1, 1]` ; 60/40 → `[60, 40]` ; prorata des revenus → les revenus ;
 * 100 % pour le proche → `[0, 1]`.
 *
 * Règle du **centime restant au payeur** : chaque autre personne doit sa part exacte, centimes en trop
 * retirés (jamais un centime de plus que sa part) ; le payeur prend ce qui reste. La somme des parts
 * est toujours exactement égale au total.
 *
 * Exemple : 10,00 € en trois parts égales, payées par la personne 0 → 3,34 € · 3,33 € · 3,33 €.
 *
 * @param indexPayeur la personne qui a payé (index dans [poids]).
 * @return une part par personne, dans l'ordre de [poids].
 */
fun repartir(
    total: Montant,
    poids: List<Long>,
    indexPayeur: Int,
): List<Montant> {
    require(poids.isNotEmpty()) { "Au moins une personne" }
    require(indexPayeur in poids.indices) { "Payeur inconnu" }
    require(poids.all { it >= 0 }) { "Poids négatif" }
    val sommePoids = poids.fold(0L) { s, p -> CalculVerifie.additionner(s, p) }
    require(sommePoids > 0) { "Au moins un poids non nul" }

    val parts =
        poids.mapIndexed { index, p ->
            if (index == indexPayeur) {
                Montant.ZERO
            } else {
                Montant(CalculVerifie.diviserTronque(CalculVerifie.multiplier(total.centimes, p), sommePoids))
            }
        }
    val partPayeur = total - parts.somme()
    return parts.mapIndexed { index, part -> if (index == indexPayeur) partPayeur else part }
}
