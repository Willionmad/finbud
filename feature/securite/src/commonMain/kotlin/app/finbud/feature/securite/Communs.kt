package app.finbud.feature.securite

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.finbud.designsystem.theme.FinBud
import app.finbud.feature.securite.ressources.Res
import app.finbud.feature.securite.ressources.duree_heures
import app.finbud.feature.securite.ressources.duree_minutes
import app.finbud.feature.securite.ressources.duree_secondes
import app.finbud.feature.securite.ressources.message_discordants
import app.finbud.feature.securite.ressources.message_empreinte_invalidee
import app.finbud.feature.securite.ressources.message_impossible
import app.finbud.feature.securite.ressources.message_incorrect
import app.finbud.feature.securite.ressources.message_incorrect_restants
import app.finbud.feature.securite.ressources.points_description
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private val TAILLE_POINT = 16.dp
private const val SECONDES_PAR_MINUTE = 60
private const val SECONDES_PAR_HEURE = 3_600
private const val MS_PAR_SECONDE = 1_000

/**
 * Les points du code (maquettes F10 et L1) : un rond plein par chiffre saisi. Lus par TalkBack comme
 * « 2 chiffres saisis sur 6 », jamais les chiffres eux-mêmes.
 */
@Composable
internal fun PointsCode(
    saisis: Int,
    longueur: Int,
    modifier: Modifier = Modifier,
) {
    val c = FinBud.couleurs
    val description = stringResource(Res.string.points_description, saisis, longueur)
    Row(
        modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
    ) {
        repeat(longueur) { i ->
            Box(
                Modifier
                    .size(TAILLE_POINT)
                    .background(if (i < saisis) c.marque else c.surface, CircleShape)
                    .border(1.5.dp, if (i < saisis) c.marque else c.contour, CircleShape),
            )
        }
    }
}

/** Le texte d'un [MessageCode]. */
@Composable
internal fun texteMessage(message: MessageCode): String =
    when (message) {
        MessageCode.Incorrect -> {
            stringResource(Res.string.message_incorrect)
        }

        is MessageCode.IncorrectRestants -> {
            pluralStringResource(
                Res.plurals.message_incorrect_restants,
                message.essais,
                message.essais,
            )
        }

        MessageCode.Discordants -> {
            stringResource(Res.string.message_discordants)
        }

        MessageCode.Impossible -> {
            stringResource(Res.string.message_impossible)
        }

        MessageCode.EmpreinteInvalidee -> {
            stringResource(Res.string.message_empreinte_invalidee)
        }
    }

/** Un palier d'attente en mots courts : « 30 s », « 2 min », « 1 h ». */
@Composable
internal fun texteDuree(duree: Duration): String {
    val secondes = duree.inWholeSeconds.toInt()
    return when {
        secondes >= SECONDES_PAR_HEURE -> stringResource(Res.string.duree_heures, secondes / SECONDES_PAR_HEURE)
        secondes >= SECONDES_PAR_MINUTE -> stringResource(Res.string.duree_minutes, secondes / SECONDES_PAR_MINUTE)
        else -> stringResource(Res.string.duree_secondes, secondes)
    }
}

/** Compte à rebours « 0:27 », « 14:05 », « 1:00:00 » (secondes arrondies au-dessus : jamais « 0:00 » trop tôt). */
fun chrono(restante: Duration): String {
    val total = ((restante.inWholeMilliseconds + MS_PAR_SECONDE - 1) / MS_PAR_SECONDE).coerceAtLeast(0)
    val h = total / SECONDES_PAR_HEURE
    val m = (total % SECONDES_PAR_HEURE) / SECONDES_PAR_MINUTE
    val s = total % SECONDES_PAR_MINUTE
    val mmss = "${if (h > 0) m.toString().padStart(2, '0') else m}:${s.toString().padStart(2, '0')}"
    return if (h > 0) "$h:$mmss" else mmss
}

/** Pendant une attente, relit l'état chaque seconde (compte à rebours). */
@Composable
internal fun MinuterieAttente(
    enAttente: Boolean,
    rafraichir: suspend () -> Unit,
    uneSeconde: suspend () -> Unit = UNE_SECONDE,
) {
    LaunchedEffect(enAttente) {
        while (enAttente) {
            uneSeconde()
            rafraichir()
        }
    }
}

/** Pause d'une seconde du compte à rebours (remplacée dans les tests, où le temps est simulé). */
val UNE_SECONDE: suspend () -> Unit = { delay(1.seconds) }

/** Les messages qui changent sont annoncés par TalkBack sans que la personne ait à les chercher. */
internal fun Modifier.annonceTalkBack(): Modifier = semantics { liveRegion = LiveRegionMode.Polite }
