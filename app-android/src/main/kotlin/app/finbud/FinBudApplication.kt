package app.finbud

import android.app.Application
import android.os.SystemClock
import app.finbud.data.database.MinuterieVerrouillage
import dev.zacsweers.metro.createGraphFactory
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.first

/** Point de départ de FinBud : crée le graphe une seule fois, au lancement. */
class FinBudApplication : Application() {
    val graphe: GrapheApplication by lazy {
        createGraphFactory<GrapheApplication.Fabrique>().creer(DossierApplication(filesDir.absolutePath), this)
    }

    /**
     * Verrouillage après le délai choisi dans 6.3 (DA-031). Elle vit avec l'application, pas avec l'écran : elle
     * peut verrouiller FinBud en arrière-plan, même si Android a fermé l'écran entre-temps.
     */
    val minuterie: MinuterieVerrouillage by lazy {
        MinuterieVerrouillage(
            portee = MainScope(),
            delai = {
                graphe.reglages.securite
                    .first()
                    .delai.duree
            },
            verrouiller = { graphe.base.verrouiller() },
            horlogeMs = SystemClock::elapsedRealtime,
        )
    }
}
