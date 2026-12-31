package app.finbud.core.domain

import app.finbud.core.model.Depense
import app.finbud.core.model.PaiementDiffere
import app.finbud.core.model.RappelCheques
import app.finbud.core.model.StatutDebit
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/*
 * Paiements différés, variante « B mensuelle » (A23, point 50 ; V2_13 §5) :
 * - un chèque compte dans le mois de sa date de débit (réelle, sinon prévue), dès sa saisie ;
 * - le jour prévu, il passe **automatiquement** à « Débité » (Q3) ; « Pas encore ? Reporter » donne une nouvelle date ;
 * - « Marquer comme débité » avec la vraie date (encaissé plus tôt) ; « Chèque non encaissé » l'annule ;
 * - la date de débit est après l'achat, au plus 12 mois plus tard (un chèque est valable 1 an et 8 jours).
 */

private const val MOIS_DE_VALIDITE = 12

/** Pourquoi une date de débit est refusée (3.3, 2.3). */
enum class ErreurDateDebit {
    /** Le débit doit venir après l'achat. */
    AVANT_L_ACHAT,

    /** Au plus 12 mois après l'achat. */
    TROP_LOIN,

    /** Un débit réel ne peut pas être dans le futur. */
    DANS_LE_FUTUR,

    /** « Reporter » : la nouvelle date est au plus tôt demain (DA-042). */
    DEJA_PASSEE,
}

/**
 * Statut à afficher le jour [aujourdhui] : « À débiter » devient « Débité » à la date prévue (A23, Q3) ;
 * « Débité » et « Annulé » restent tels quels.
 */
fun statutEffectif(
    paiement: PaiementDiffere,
    aujourdhui: LocalDate,
): StatutDebit =
    if (paiement.statut == StatutDebit.A_DEBITER && paiement.dateDebitPrevue <= aujourdhui) {
        StatutDebit.DEBITE
    } else {
        paiement.statut
    }

/**
 * Contrôle d'une date de débit **prévue** (saisie 3.3, « Reporter ») : strictement après l'achat, au plus 12 mois
 * plus tard. `null` si elle est bonne.
 */
fun verifierDateDebitPrevue(
    dateAchat: LocalDate,
    dateDebit: LocalDate,
): ErreurDateDebit? =
    when {
        dateDebit <= dateAchat -> ErreurDateDebit.AVANT_L_ACHAT
        dateDebit > dateAchat.plus(MOIS_DE_VALIDITE, DateTimeUnit.MONTH) -> ErreurDateDebit.TROP_LOIN
        else -> null
    }

/**
 * Contrôle de la nouvelle date de « Reporter » (2.3, notification) : au plus tôt demain, sinon le chèque repasserait
 * aussitôt en « Débité » ; puis les mêmes limites que la date prévue. `null` si elle est bonne.
 */
fun verifierDateReport(
    dateAchat: LocalDate,
    nouvelleDate: LocalDate,
    aujourdhui: LocalDate,
): ErreurDateDebit? =
    if (nouvelleDate <= aujourdhui) ErreurDateDebit.DEJA_PASSEE else verifierDateDebitPrevue(dateAchat, nouvelleDate)

/**
 * Contrôle d'une date de débit **réelle** (« Marquer comme débité ») : pas avant l'achat (un chèque peut être encaissé
 * le jour même), pas dans le futur. `null` si elle est bonne.
 */
fun verifierDateDebitReelle(
    dateAchat: LocalDate,
    dateDebit: LocalDate,
    aujourdhui: LocalDate,
): ErreurDateDebit? =
    when {
        dateDebit < dateAchat -> ErreurDateDebit.AVANT_L_ACHAT
        dateDebit > aujourdhui -> ErreurDateDebit.DANS_LE_FUTUR
        else -> null
    }

/**
 * « Pas encore ? Reporter » ou « Modifier la date » : nouvelle date prévue, de nouveau « À débiter ».
 * Si la date change de mois, le montant change de mois (V2_13 §5). La date doit avoir été vérifiée.
 */
fun Depense.reporter(nouvelleDate: LocalDate): Depense = avecPaiement { PaiementDiffere(nouvelleDate, type = it.type) }

/** « Marquer comme débité » avec la vraie date : le montant passe dans le mois de ce débit. */
fun Depense.marquerDebite(dateReelle: LocalDate): Depense =
    avecPaiement { it.copy(dateDebitReelle = dateReelle, statut = StatutDebit.DEBITE) }

/** « Chèque non encaissé » : annulé, sorti des totaux, gardé dans l'historique. */
fun Depense.annulerCheque(): Depense = avecPaiement { it.copy(statut = StatutDebit.ANNULE) }

/**
 * Date du rappel avant le débit prévu (6.13 : 7 jours avant par défaut), vue le jour [aujourdhui] ; `null` s'il n'y a
 * plus rien à rappeler : chèque débité (même automatiquement), annulé, ou date du rappel déjà passée (DA-042).
 */
fun dateDuRappel(
    paiement: PaiementDiffere,
    aujourdhui: LocalDate,
    rappel: RappelCheques = RappelCheques.PAR_DEFAUT,
): LocalDate? =
    paiement.dateDebitPrevue
        .minus(rappel.jours, DateTimeUnit.DAY)
        .takeIf { statutEffectif(paiement, aujourdhui) == StatutDebit.A_DEBITER && it >= aujourdhui }

private fun Depense.avecPaiement(changement: (PaiementDiffere) -> PaiementDiffere): Depense {
    val paiement = requireNotNull(paiementDiffere) { "Cette dépense n'est pas un paiement différé" }
    return copy(paiementDiffere = changement(paiement))
}
