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

/**
 * Plus grand montant accepté à la saisie : 1 milliard d'euros. Garde tous les calculs loin des limites
 * (revue de clôture de l'étape 4, DA-042).
 */
val MONTANT_SAISI_MAX = Montant(CENTIMES_MAX)

private const val CENTIMES_MAX = 100_000_000_000L

/** Vrai pour un montant saisi acceptable : positif et au plus [MONTANT_SAISI_MAX]. */
fun Montant.estUneSaisieValide(): Boolean = this > Montant.ZERO && this <= MONTANT_SAISI_MAX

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
        require(
            !epargneGlobale.estNegatif && epargneGlobale <= MONTANT_SAISI_MAX,
        ) { "Épargne globale entre 0 et 1 milliard" }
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
 * Le partage d'une dépense dans un foyer (A4 : 50/50, prorata, 60/40, 100 % proche ; DA-040).
 *
 * Exemples de poids : 50/50 → `[1, 1]` ; 60/40 → `[60, 40]` ; prorata des revenus → les revenus ; 100 % pour le proche
 * → `[0, 1]`. Les parts se calculent avec `repartir` (centime restant au payeur, DA-017).
 */
data class Partage(
    val foyerId: String,
    /** Identifiants des membres concernés, dans l'ordre des [poids]. */
    val membres: List<String>,
    val poids: List<Long>,
    /** Le membre qui a payé. */
    val payeur: String,
) {
    init {
        require(foyerId.isNotBlank()) { "Foyer inconnu" }
        require(membres.isNotEmpty() && membres.size == poids.size) { "Un poids par membre" }
        require(membres.toSet().size == membres.size) { "Membre en double" }
        require(payeur in membres) { "Le payeur fait partie du partage" }
        require(poids.all { it >= 0 } && poids.any { it > 0 }) { "Poids positifs, au moins un non nul" }
    }
}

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
    /** Vide pour une dépense personnelle. */
    val partage: Partage? = null,
) {
    init {
        require(montant.estUneSaisieValide()) { "Une dépense a un montant positif, au plus 1 milliard" }
    }

    /**
     * Date qui range la dépense dans un mois budgétaire (V2_13 §8) : date de débit réelle, sinon prévue,
     * sinon date d'achat.
     */
    val dateDeRattachement: LocalDate
        get() {
            val paiement = paiementDiffere ?: return dateAchat
            return paiement.dateDebitReelle ?: paiement.dateDebitPrevue
        }

    /** Vrai pour un chèque « non encaissé » : sorti de tous les totaux, gardé dans l'historique. */
    val estAnnulee: Boolean get() = paiementDiffere?.statut == StatutDebit.ANNULE
}

/**
 * Un remboursement entre deux membres d'un foyer (8.2, « Enregistrer un remboursement »). Il change les soldes du
 * foyer, **jamais le reste à vivre** (question 8 du 31/12 : seule la part de chacun compte dans son budget).
 */
data class Remboursement(
    val id: String,
    val foyerId: String,
    /** Le membre qui rembourse. */
    val de: String,
    /** Le membre remboursé. */
    val a: String,
    val montant: Montant,
    val date: LocalDate,
) {
    init {
        require(montant.estUneSaisieValide()) { "Un remboursement a un montant positif, au plus 1 milliard" }
        require(de != a) { "On ne se rembourse pas soi-même" }
    }
}

/** Rappel avant le débit d'un chèque (6.13 ; A23, Q2) : 1, 3, 7 ou 15 jours, **7 par défaut**. */
enum class RappelCheques(
    val jours: Int,
) {
    UN_JOUR(1),
    TROIS_JOURS(TROIS),
    SEPT_JOURS(SEPT),
    QUINZE_JOURS(QUINZE),
    ;

    companion object {
        val PAR_DEFAUT = SEPT_JOURS
    }
}

private const val TROIS = 3
private const val SEPT = 7
private const val QUINZE = 15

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
        require(montant.estUneSaisieValide()) { "Une charge a un montant positif, au plus 1 milliard" }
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
 *
 * Revenu fixe mensuel : sa date ne donne que **le jour** ; il compte dès le mois de [dateAjout], même saisi avec sa
 * « prochaine date » (DA-042). Supprimé : il reste compté pour ce qui était déjà reçu à [dateSuppression].
 */
data class Revenu(
    val id: String,
    val libelle: String,
    val montant: Montant,
    val nature: NatureRevenu,
    val frequence: FrequenceRevenu,
    val datePrevue: LocalDate? = null,
    /** Jour où le revenu a été ajouté (onboarding ou 6.10). */
    val dateAjout: LocalDate,
    /** Jour de la suppression, gardé pour le mois en cours (vide = toujours actif). */
    val dateSuppression: LocalDate? = null,
) {
    init {
        require(montant.estUneSaisieValide()) { "Un revenu a un montant positif, au plus 1 milliard" }
        require(dateSuppression == null || dateSuppression >= dateAjout) { "Supprimé avant d'avoir été ajouté" }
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
        require(cible == null || cible.estUneSaisieValide()) { "Une cible a un montant positif, au plus 1 milliard" }
        require(!epargneDeDepart.estNegatif && epargneDeDepart <= MONTANT_SAISI_MAX) {
            "Épargne de départ entre 0 et 1 milliard"
        }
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
        require(montant.estUneSaisieValide()) { "Un versement a un montant positif, au plus 1 milliard" }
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
