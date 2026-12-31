package app.finbud.feature.navigation

/**
 * Les écrans que la navigation connaît au lot 3, avec leur numéro dans V2_02 (« 2.1 », « 6.13 »…).
 *
 * Seuls les écrans atteignables depuis la coque (onglets, Scan, menu ☰, lignes du Profil, cloche) sont ouverts
 * dans l'application ; les autres servent déjà aux règles du bouton retour (fils d'Ariane) et à leurs tests.
 */
enum class Destination(
    val numero: String,
) {
    // Les 4 onglets (le Scan, au centre, ouvre le viseur).
    ACCUEIL("2.1"),
    PROJETS("4.1"),
    STATISTIQUES("5.1"),
    PROFIL("6.1"),

    // Scan et cloche.
    VISEUR("3.1"),
    NOTIFICATIONS("6.6"),

    // Menu ☰ de l'accueil.
    COACH("7.1"),
    CHARGES("6.7"),
    REVENUS("6.10"),
    FOYERS("6.2"),
    BILAN("7.1c"),
    PORTEFEUILLES("6.5"),
    SAUVEGARDE("6.4"),

    // Lignes du Profil.
    SECURITE("6.3"),
    ABONNEMENT("6.12"),
    PARAMETRES("6.13"),
    PARAMETRES_AVANCES("6.14"),
    AIDE("6.15"),

    // Écrans des lots suivants, déjà connus des règles du bouton retour.
    CALENDRIER("2.2"),
    DETAIL_DEPENSE("2.3"),
    LISTE_DEPENSES("2.4"),
    SAISIE_EXPRESS("3.3"),
    DETAIL_CHARGE("6.8"),
    CREER_FOYER("6.2b"),
    REJOINDRE_FOYER("6.2c"),
    DEPENSES_COMMUNES("8.1"),
    REGLER_SOLDE("8.2"),
    HISTORIQUE_COMMUNES("8.3"),
    ;

    /** Vrai pour les 4 onglets de la barre du bas. */
    val estOnglet: Boolean
        get() = this in ONGLETS

    companion object {
        /** Ordre de la barre : 2 onglets, le Scan, 2 onglets. */
        val ONGLETS: List<Destination> = listOf(ACCUEIL, PROJETS, STATISTIQUES, PROFIL)
    }
}
