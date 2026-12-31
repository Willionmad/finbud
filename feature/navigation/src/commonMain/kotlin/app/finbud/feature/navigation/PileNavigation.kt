package app.finbud.feature.navigation

/** Un écran ouvert dans la pile, avec un numéro unique (deux ouvertures du même écran restent distinctes). */
data class Entree(
    val destination: Destination,
    val id: Long,
)

/**
 * La pile des écrans ouverts : le premier est toujours un onglet, le dernier est l'écran affiché.
 * Immuable : chaque action rend une nouvelle pile (facile à tester et à garder lors d'une rotation).
 */
data class PileNavigation(
    val entrees: List<Entree>,
    val prochainId: Long,
) {
    init {
        require(entrees.isNotEmpty() && entrees[0].destination.estOnglet) { "La pile commence par un onglet." }
    }

    val courante: Entree get() = entrees.last()

    /** L'onglet allumé dans la barre du bas : celui d'où l'on est parti. */
    val onglet: Destination get() = entrees[0].destination

    /** Ouvre un écran par-dessus ; un onglet repart, lui, de zéro (US-NAV-06). */
    fun ouvrir(destination: Destination): PileNavigation =
        if (destination.estOnglet) {
            choisirOnglet(destination)
        } else {
            PileNavigation(entrees + Entree(destination, prochainId), prochainId + 1)
        }

    /** Les onglets repartent de zéro, même celui qui est déjà allumé. */
    fun choisirOnglet(onglet: Destination): PileNavigation {
        require(onglet.estOnglet) { "$onglet n'est pas un onglet." }
        return PileNavigation(listOf(Entree(onglet, prochainId)), prochainId + 1)
    }

    /** La pile après un appui sur retour, ou `null` s'il faut quitter FinBud. */
    fun retour(): PileNavigation? =
        when (val r = ReglesRetour.retour(entrees.map { it.destination })) {
            Retour.Quitter -> null

            // Numéro réservé à l'avance : l'aperçu du geste retour et le résultat montrent le même écran.
            Retour.VersAccueil -> PileNavigation(listOf(Entree(Destination.ACCUEIL, prochainId)), prochainId + 1)

            is Retour.Garder -> copy(entrees = entrees.take(r.nombre))
        }

    /**
     * Ce qu'on donne à l'afficheur : l'écran où ramène le retour, puis l'écran courant. Ainsi, pendant le geste
     * retour d'Android (« retour prédictif »), l'aperçu montre le vrai écran d'arrivée.
     */
    fun pourAffichage(): List<Entree> = retour()?.entrees.orEmpty().plus(courante)

    /** Texte compact pour garder la pile quand Android recrée l'écran (rotation, changement de langue). */
    fun enTexte(): String = "$prochainId;" + entrees.joinToString(",") { "${it.destination.name}:${it.id}" }

    companion object {
        /** Au lancement : l'accueil. */
        fun depart(): PileNavigation = PileNavigation(listOf(Entree(Destination.ACCUEIL, 0)), 1)

        /** Relit [enTexte] ; un texte illisible redonne l'accueil. */
        fun depuisTexte(texte: String): PileNavigation =
            runCatching {
                val (prochain, liste) = texte.split(';', limit = 2)
                val entrees =
                    liste.split(',').map { morceau ->
                        val (nom, id) = morceau.split(':')
                        Entree(Destination.valueOf(nom), id.toLong())
                    }
                PileNavigation(entrees, prochain.toLong())
            }.getOrElse { depart() }
    }
}
