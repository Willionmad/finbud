package app.finbud.core.time

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/**
 * Donne la date du jour (V2_24 C.3 : « horloge injectée »).
 *
 * Les règles de calcul ne lisent jamais l'heure elles-mêmes : elles reçoivent la date du jour en paramètre.
 * Seules les couches du dessus (écrans, rappels) demandent la date à une horloge ; les tests en donnent une fixe,
 * par exemple `Horloge { LocalDate(2026, 11, 23) }`.
 */
fun interface Horloge {
    fun aujourdhui(): LocalDate
}

/**
 * L'horloge du téléphone, dans son **fuseau actuel** (V2_24 C.3).
 *
 * Le fuseau est relu à chaque appel : si l'utilisateur voyage, « aujourd'hui » suit l'heure du lieu où il est.
 */
class HorlogeDuTelephone(
    private val horloge: Clock = Clock.System,
    private val fuseau: () -> TimeZone = { TimeZone.currentSystemDefault() },
) : Horloge {
    override fun aujourdhui(): LocalDate = horloge.todayIn(fuseau())
}
