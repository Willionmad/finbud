package app.finbud.data.crypto

/**
 * Un instant vu par le téléphone, avec deux horloges (DA-032) :
 * - [murMs] : l'heure affichée (millisecondes depuis 1970), que l'utilisateur peut avancer ou reculer ;
 * - [monotoneMs] : le temps écoulé depuis l'allumage du téléphone, qui ne recule jamais et ne se règle pas ;
 * - [demarrage] : le numéro de l'allumage (il augmente à chaque redémarrage), ou [DEMARRAGE_INCONNU].
 *
 * Tant que le numéro d'allumage ne change pas, deux temps monotones se comparent sans tricherie possible.
 */
data class InstantTelephone(
    val murMs: Long,
    val demarrage: Int,
    val monotoneMs: Long,
) {
    companion object {
        /** Numéro d'allumage illisible : les deux horloges sont alors comparées avec prudence. */
        const val DEMARRAGE_INCONNU = -1
    }
}

/** Donne l'instant présent (remplaçable dans les tests de la limite d'essais). */
fun interface HorlogeTelephone {
    fun maintenant(): InstantTelephone
}
