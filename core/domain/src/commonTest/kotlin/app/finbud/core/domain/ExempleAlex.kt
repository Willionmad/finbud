package app.finbud.core.domain

import app.finbud.core.model.Charge
import app.finbud.core.model.Depense
import app.finbud.core.model.FrequenceCharge
import app.finbud.core.model.FrequenceRevenu
import app.finbud.core.model.NatureRevenu
import app.finbud.core.model.PaiementDiffere
import app.finbud.core.model.Partage
import app.finbud.core.model.ProfilBudget
import app.finbud.core.model.Projet
import app.finbud.core.model.Revenu
import app.finbud.core.model.Versement
import app.finbud.core.money.Montant
import app.finbud.core.time.MoisBudgetaire
import kotlinx.datetime.LocalDate

/** Raccourcis des tests : `date(2026, 11, 23)`, `centimes(154_486)` = 1 544,86 €. */
fun date(
    annee: Int,
    mois: Int,
    jour: Int,
) = LocalDate(annee, mois, jour)

fun centimes(valeur: Long) = Montant(valeur)

/**
 * L'exemple de référence de V2_13 §1 : Alex, le 23/11/2026, salaire le 1er.
 *
 * Installé le **1er novembre** : ses dépenses du 1er au 22 comptent et novembre n'est pas au prorata (V2_13 §1 ;
 * le premier mois au prorata, installation le 23/11, est un autre scénario : 2.1b, V2_13 §2). Toutes les charges et
 * tous les projets ont été saisis ce jour-là : les rattrapages de V2_13 §4 (5 mois pour l'assurance habitation,
 * 3 pour l'assurance auto) supposent des charges ajoutées en novembre.
 */
object ExempleAlex {
    val aujourdhui = date(2026, 11, 23)
    val installation = date(2026, 11, 1)
    val novembre = MoisBudgetaire.contenant(aujourdhui, 1)

    /** Identifiants des deux membres du foyer d'Alex. */
    const val ALEX = "alex"
    const val SAM = "sam"

    val profil = ProfilBudget(jourDebutMois = 1, dateInstallation = installation, epargneGlobale = centimes(17_165))

    private fun mensuelle(
        id: String,
        montant: Long,
        jour: Int,
    ) = Charge(id, id, centimes(montant), FrequenceCharge.MENSUELLE, jourDuMois = jour, dateAjout = installation)

    val loyer = mensuelle("Loyer", 65_000, 5)
    val assuranceHabitation =
        Charge(
            "Assurance habitation",
            "Assurance habitation",
            centimes(18_000),
            FrequenceCharge.ANNUELLE,
            datePrelevement = date(2027, 3, 15),
            dateAjout = installation,
        )
    val assuranceAuto =
        Charge(
            "Assurance auto",
            "Assurance auto",
            centimes(26_106),
            FrequenceCharge.TRIMESTRIELLE,
            datePrelevement = date(2027, 1, 25),
            dateAjout = installation,
        )

    /** 883,49 € en équivalent mensuel. */
    val charges =
        listOf(
            loyer,
            mensuelle("Électricité", 7_200, 10),
            mensuelle("Internet", 2_999, 12),
            mensuelle("Téléphone", 1_599, 15),
            mensuelle("Netflix", 1_349, 20),
            assuranceHabitation,
            assuranceAuto,
        )

    val salaire =
        Revenu(
            "Salaire",
            "Salaire",
            centimes(260_000),
            NatureRevenu.FIXE,
            FrequenceRevenu.MENSUELLE,
            date(2026, 11, 1),
            installation,
        )
    val prime =
        Revenu(
            "Prime",
            "Prime",
            centimes(15_000),
            NatureRevenu.VARIABLE,
            FrequenceRevenu.UNE_FOIS,
            date(2026, 11, 28),
            installation,
        )
    val revenus = listOf(salaire, prime)

    private fun projet(
        id: String,
        priorite: Int,
        part: Int,
    ) = Projet(id, id, priorite = priorite, partEpargne = part, dateCreation = installation)

    /** 171,65 € d'épargne globale : 85,82 · 51,50 · 34,33 € (50 / 30 / 20 %, Voyage Japon en priorité 1). */
    val projets =
        listOf(
            projet("Voyage Japon", 1, 50),
            projet("Fonds d'urgence", 2, 30),
            projet("Achat immobilier", 3, 20),
        )

    /** Dépenses du 1er au 22/11 : 548,23 € (regroupées en trois achats). */
    val depensesAvantLe23 =
        listOf(
            Depense("Courses 1", centimes(21_000), date(2026, 11, 3)),
            Depense("Courses 2", centimes(18_823), date(2026, 11, 12)),
            Depense("Sorties", centimes(15_000), date(2026, 11, 22)),
        )

    /** Dépenses du 23/11 : 25,95 €. */
    val depenseDuJour = Depense("Pharmacie", centimes(2_595), aujourdhui)

    /** Chèque plombier : 120 €, acheté le 20/11, débit prévu le 27/11 → compte en novembre. */
    val chequePlombier =
        Depense("Chèque plombier", centimes(12_000), date(2026, 11, 20), PaiementDiffere(date(2026, 11, 27)))

    /** Chèque club de sport : 300 €, acheté le 21/11, débit prévu le 05/12 → compte en décembre. */
    val chequeClub =
        Depense("Chèque club", centimes(30_000), date(2026, 11, 21), PaiementDiffere(date(2026, 12, 5)))

    /** Courses communes de 120 € à 50/50, payées par Alex : sa part est de 60 €. */
    val coursesCommunes =
        Depense(
            "Courses communes",
            centimes(12_000),
            date(2026, 11, 15),
            partage = Partage("foyer", listOf(ALEX, SAM), listOf(1, 1), payeur = ALEX),
        )

    val depenses = depensesAvantLe23 + depenseDuJour + chequePlombier + chequeClub + coursesCommunes

    /** Versements : les 171,65 € du plan, puis 100 € ajoutés le 18/11 (« Ajouter de l'argent »). */
    val versements =
        listOf(
            Versement("v1", "Voyage Japon", centimes(8_582), date(2026, 11, 2)),
            Versement("v2", "Fonds d'urgence", centimes(5_150), date(2026, 11, 2)),
            Versement("v3", "Achat immobilier", centimes(3_433), date(2026, 11, 2)),
            Versement("v4", "Voyage Japon", centimes(10_000), date(2026, 11, 18)),
        )
}
