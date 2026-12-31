package app.finbud.core.domain

import app.finbud.core.model.Charge
import app.finbud.core.model.FrequenceCharge
import app.finbud.core.model.FrequenceRevenu
import app.finbud.core.model.NatureRevenu
import app.finbud.core.model.ProfilBudget
import app.finbud.core.model.Projet
import app.finbud.core.model.Revenu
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
 * L'exemple de référence de V2_13 §1 : Alex, le 23/11/2026, installé ce jour-là, salaire le 1er.
 * Toutes les charges et tous les projets ont été saisis à l'installation.
 */
object ExempleAlex {
    val aujourdhui = date(2026, 11, 23)
    val installation = aujourdhui
    val novembre = MoisBudgetaire.contenant(aujourdhui, 1)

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
        Revenu("Salaire", "Salaire", centimes(260_000), NatureRevenu.FIXE, FrequenceRevenu.MENSUELLE, date(2026, 11, 1))
    val prime =
        Revenu("Prime", "Prime", centimes(15_000), NatureRevenu.VARIABLE, FrequenceRevenu.UNE_FOIS, date(2026, 11, 28))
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
}
