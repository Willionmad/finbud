package app.finbud.core.domain

import app.finbud.core.model.Depense
import app.finbud.core.model.Remboursement
import app.finbud.core.money.Montant
import app.finbud.core.money.repartir
import kotlinx.datetime.LocalDate

/**
 * Soldes d'un foyer à la date [aLaDate], calculés sur le téléphone (la synchronisation viendra à l'étape 10).
 *
 * - La dette naît **à la date d'achat**, même pour un chèque débité plus tard (V2_13 §5) ;
 * - un chèque annulé (« non encaissé ») ne crée aucune dette ;
 * - chaque membre : ce qu'il a payé − sa part + ce qu'il a remboursé − ce qu'on lui a remboursé ;
 * - solde positif = les autres lui doivent de l'argent ; la somme des soldes vaut toujours zéro.
 *
 * Les remboursements ne touchent jamais le reste à vivre, seulement ces soldes (question 8 du 31/12).
 */
fun soldesDuFoyer(
    foyerId: String,
    depenses: List<Depense>,
    remboursements: List<Remboursement>,
    aLaDate: LocalDate,
): Map<String, Montant> {
    val soldes = mutableMapOf<String, Montant>()

    fun ajouter(
        membre: String,
        montant: Montant,
    ) {
        soldes[membre] = (soldes[membre] ?: Montant.ZERO) + montant
    }

    depenses
        // Chèque non encaissé : aucune dette ; achat après la date demandée : pas encore de dette.
        .filter { !it.estAnnulee && it.dateAchat <= aLaDate }
        .mapNotNull { depense -> depense.partage?.takeIf { it.foyerId == foyerId }?.let { depense to it } }
        .forEach { (depense, partage) ->
            val parts = repartir(depense.montant, partage.poids, partage.membres.indexOf(partage.payeur))
            partage.membres.forEachIndexed { i, membre -> ajouter(membre, -parts[i]) }
            ajouter(partage.payeur, depense.montant)
        }
    remboursements
        .filter { it.foyerId == foyerId && it.date <= aLaDate }
        .forEach {
            ajouter(it.de, it.montant)
            ajouter(it.a, -it.montant)
        }
    return soldes
}
