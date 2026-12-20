package app.finbud

import android.app.Application
import dev.zacsweers.metro.createGraph

/** Point de départ de FinBud : crée le graphe une seule fois, au lancement. */
class FinBudApplication : Application() {
    val graphe: GrapheApplication by lazy { createGraph<GrapheApplication>() }
}
