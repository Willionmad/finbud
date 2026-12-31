package app.finbud.data.database

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Verrouillage après un délai (DA-031). Le délai est compté dès que FinBud passe en arrière-plan :
 * - **en arrière-plan**, une minuterie verrouille FinBud au bout du délai (« Immédiatement » : tout de suite), pour
 *   que la clé ne reste pas en mémoire si l'utilisateur ne revient pas ;
 * - **au retour**, le temps passé dehors est mesuré avec l'horloge qui ne recule jamais ([horlogeMs]) : la
 *   minuterie peut prendre du retard quand le téléphone dort, cette mesure non. Délai dépassé → verrouillage avant
 *   le premier affichage.
 *
 * @param delai le délai choisi dans 6.3, lu au moment du départ
 * @param verrouiller sans effet si le code n'est pas activé ou si FinBud est déjà verrouillé
 * @param horlogeMs temps depuis l'allumage du téléphone, en millisecondes
 */
class MinuterieVerrouillage(
    private val portee: CoroutineScope,
    private val delai: suspend () -> Duration,
    private val verrouiller: suspend () -> Unit,
    private val horlogeMs: () -> Long,
) {
    private var tache: Job? = null
    private var departMs: Long? = null

    /** FinBud n'est plus visible (écran éteint, autre application, bouton d'accueil). */
    fun enArrierePlan() {
        tache?.cancel()
        departMs = horlogeMs()
        tache =
            portee.launch {
                val d = delai()
                if (d > Duration.ZERO) delay(d)
                verrouiller()
            }
    }

    /** FinBud revient à l'écran : minuterie arrêtée, et verrouillage si le délai est dépassé. */
    suspend fun auPremierPlan() {
        tache?.cancel()
        tache = null
        val depart = departMs ?: return
        departMs = null
        val dehors = (horlogeMs() - depart).coerceAtLeast(0).milliseconds
        if (dehors >= delai()) verrouiller()
    }
}
