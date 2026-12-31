package app.finbud.core.model

import app.finbud.core.money.Montant
import app.finbud.core.time.MoisBudgetaire
import kotlinx.datetime.LocalDate

/*
 * Types métier du budget (A23, V2_13 §8 ; DA-038). Ce sont de simples valeurs immuables, sans calcul :
 * les règles de calcul vivent dans core:domain (étape 4, lots 2 à 4). Chaque type refuse dès sa création
 * une valeur impossible (montant négatif, jour 32…), pour qu'aucune règle n'ait à s'en méfier.
 * Les écrans, la base et le foyer ajouteront leurs propres champs (catégorie, pilier, photo…) aux étapes suivantes.
 */

/** Réglages du budget qui changent rarement (onboarding, Profil). */
data class ProfilBudget(
    /** Jour où commence chaque mois budgétaire (1 à 31) : jour du salaire, 1 ou 16 (quinzaine), 1 par défaut (A4). */
    val jourDebutMois: Int = 1,
    /** Jour de l'installation de FinBud : le premier mois est compté au prorata à partir de ce jour (A23). */
    val dateInstallation: LocalDate,
    /** Épargne globale choisie en 1.4 (10 % du reste à vivre avant épargne par défaut, A6), partagée entre projets. */
    val epargneGlobale: Montant,
) {
    init {
        require(jourDebutMois in 1..MoisBudgetaire.JOUR_MAX) { "Jour de début entre 1 et 31" }
        require(!epargneGlobale.estNegatif) { "Épargne globale négative" }
    }
}

/** Type d'un paiement différé. V1 : le chèque seul ; carte à débit différé et paiement en N fois en V1.1 (A23, Q8). */
enum class TypeDiffere {
    CHEQUE,
}

/** Où en est le débit d'un paiement différé (2.3 : « À débiter », « Débité le … », « Annulé »). */
enum class StatutDebit {
    A_DEBITER,
    DEBITE,

    /** « Chèque non encaissé » : sorti des totaux, gardé dans l'historique (V2_13 §5). */
    ANNULE,
}

/**
 * Le paiement différé d'une dépense (V2_13 §5 et §6).
 *
 * Le statut **enregistré** peut rester « À débiter » après la date prévue : le passage automatique à « Débité »
 * se calcule avec la date du jour (A23, Q3), dans core:domain.
 */
data class PaiementDiffere(
    val dateDebitPrevue: LocalDate,
    /** Date du vrai débit, si l'utilisateur l'a donnée (« Marquer comme débité », encaissement plus tôt). */
    val dateDebitReelle: LocalDate? = null,
    val statut: StatutDebit = StatutDebit.A_DEBITER,
    val type: TypeDiffere = TypeDiffere.CHEQUE,
)

/**
 * Une dépense (saisie express, scan, détail 2.3).
 *
 * [dateAchat] sert aux vues « journal » (dernières dépenses, 2.4, ligne « Aujourd'hui ») ; le mois où elle compte
 * se déduit de [dateDeRattachement] (V2_13 §6).
 */
data class Depense(
    val id: String,
    val montant: Montant,
    val dateAchat: LocalDate,
    /** Vide pour un paiement immédiat. */
    val paiementDiffere: PaiementDiffere? = null,
) {
    init {
        require(montant > Montant.ZERO) { "Une dépense a un montant positif" }
    }

    /**
     * Date qui range la dépense dans un mois budgétaire (V2_13 §8) : date de débit réelle, sinon prévue,
     * sinon date d'achat.
     */
    val dateDeRattachement: LocalDate
        get() = paiementDiffere?.let { it.dateDebitReelle ?: it.dateDebitPrevue } ?: dateAchat
}

/** Fréquence d'une charge fixe (A4) ; le montant est lissé sur [moisParCycle] mois. */
enum class FrequenceCharge(
    val moisParCycle: Int,
) {
    MENSUELLE(1),
    TRIMESTRIELLE(MOIS_PAR_TRIMESTRE),
    ANNUELLE(MOIS_PAR_AN),
}

private const val MOIS_PAR_TRIMESTRE = 3
private const val MOIS_PAR_AN = 12

/**
 * Une charge fixe (6.7 à 6.9) : déduite dès le premier jour du mois, sa date ne sert qu'à l'affichage et au
 * rattrapage (A23, point 45).
 */
data class Charge(
    val id: String,
    val libelle: String,
    /** Montant réel prélevé à chaque fois (pour une charge annuelle : le montant de l'année). */
    val montant: Montant,
    val frequence: FrequenceCharge,
    /** Charge mensuelle : jour du prélèvement (1 à 31), répété chaque mois ; vide = « à préciser » (A4). */
    val jourDuMois: Int? = null,
    /**
     * Charge trimestrielle ou annuelle : une date de prélèvement connue (la prochaine, au moment de la saisie) ;
     * les suivantes s'en déduisent tous les 3 ou 12 mois. Vide = « à préciser ».
     */
    val datePrelevement: LocalDate? = null,
    /** Jour où la charge a été ajoutée : sert au rattrapage (V2_13 §4). */
    val dateAjout: LocalDate,
    /** Jour de la suppression, s'il y en a eu une : la charge reste comptée si son prélèvement du mois est passé. */
    val dateSuppression: LocalDate? = null,
) {
    init {
        require(montant > Montant.ZERO) { "Une charge a un montant positif" }
        require(jourDuMois == null || jourDuMois in 1..MoisBudgetaire.JOUR_MAX) { "Jour du mois entre 1 et 31" }
        if (frequence == FrequenceCharge.MENSUELLE) {
            require(datePrelevement == null) { "Une charge mensuelle se règle par un jour du mois" }
        } else {
            require(jourDuMois == null) { "Une charge non mensuelle se règle par une date" }
        }
        require(dateSuppression == null || dateSuppression >= dateAjout) { "Supprimée avant d'avoir été ajoutée" }
    }
}

/** Revenu fixe (compté dès le premier jour du mois de sa date prévue) ou variable (compté une fois reçu) (A13, A23). */
enum class NatureRevenu {
    FIXE,
    VARIABLE,
}

/** Fréquences de 3.4 et 6.11 (A13). [moisParCycle] vide pour un revenu qui ne revient pas. */
enum class FrequenceRevenu(
    val moisParCycle: Int?,
) {
    UNE_FOIS(null),
    MENSUELLE(1),
    TRIMESTRIELLE(MOIS_PAR_TRIMESTRE),
    ANNUELLE(MOIS_PAR_AN),
}

/**
 * Un revenu (6.10, 6.11, 3.4).
 *
 * Un revenu passe **automatiquement à « Reçu » à sa date** (A13) : une seule date suffit. Pour un revenu qui revient,
 * c'est une date connue ; les suivantes s'en déduisent. Vide = « Ajouter sans date » (A13).
 */
data class Revenu(
    val id: String,
    val libelle: String,
    val montant: Montant,
    val nature: NatureRevenu,
    val frequence: FrequenceRevenu,
    val datePrevue: LocalDate? = null,
) {
    init {
        require(montant > Montant.ZERO) { "Un revenu a un montant positif" }
    }
}

/**
 * Un projet d'épargne (1.5, 4.1, 4.2). Sa mensualité se calcule dans core:domain (V2_13 §3) :
 * avec une cible et une date cible, la mensualité conseillée ; sinon, sa part de l'épargne globale.
 */
data class Projet(
    val id: String,
    val libelle: String,
    /** 1 = le plus important (A6), de 1 à 6. */
    val priorite: Int,
    /** Part de l'épargne globale, en pour cent : au moins 1 %, jamais 0 (A6). */
    val partEpargne: Int,
    val cible: Montant? = null,
    val dateCible: LocalDate? = null,
    /** Somme déjà épargnée au moment de la création du projet (les versements s'y ajoutent). */
    val epargneDeDepart: Montant = Montant.ZERO,
    val dateCreation: LocalDate,
) {
    init {
        require(priorite in 1..PROJETS_MAX) { "Priorité entre 1 et 6" }
        require(partEpargne in 1..POURCENT) { "Part de l'épargne entre 1 et 100 %" }
        require(cible == null || cible > Montant.ZERO) { "Une cible a un montant positif" }
        require(!epargneDeDepart.estNegatif) { "Épargne de départ négative" }
    }

    companion object {
        /** De 1 à 6 projets (A6). */
        const val PROJETS_MAX = 6
        private const val POURCENT = 100
    }
}

/** Un versement vers un projet (« Ajouter de l'argent », 4.2). Jamais différé (V2_13 §5). */
data class Versement(
    val id: String,
    val projetId: String,
    val montant: Montant,
    val date: LocalDate,
) {
    init {
        require(montant > Montant.ZERO) { "Un versement a un montant positif" }
    }
}

/**
 * Ce qui est **figé le premier jour** d'un mois budgétaire (V2_13 §8, précisé par la question 1 du 31/12/2026) :
 * les dates, le nombre de jours, l'épargne prévue et les jours du prorata. B0 est recalculé à chaque fois
 * (une charge ajoutée en cours de mois a un effet immédiat) ; sa valeur du premier jour sert à 1.6 et au bilan.
 */
data class MoisBudgetaireFige(
    val mois: MoisBudgetaire,
    /** Épargne prévue E : somme des mensualités des projets, figée au premier jour (A23, Q5). */
    val epargnePrevue: Montant,
    /** Jours comptés au prorata : le mois entier, sauf le mois de l'installation (A23, Q6). */
    val joursDuProrata: Int,
    /** B0 calculé le premier jour (pour 1.6 et le bilan seulement). */
    val b0DuPremierJour: Montant,
) {
    init {
        require(!epargnePrevue.estNegatif) { "Épargne prévue négative" }
        require(joursDuProrata in 1..mois.nombreDeJours) { "Jours du prorata entre 1 et la durée du mois" }
    }

    /** Vrai pour le mois de l'installation, compté au prorata. */
    val estAuProrata: Boolean get() = joursDuProrata < mois.nombreDeJours
}
