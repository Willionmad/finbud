package app.finbud.data.crypto

import android.content.ContentResolver
import android.os.SystemClock
import android.provider.Settings

/**
 * Les horloges d'Android (DA-032) : heure affichée, temps depuis l'allumage (`elapsedRealtime`, sommeil compris,
 * jamais réglable) et numéro d'allumage (`Settings.Global.BOOT_COUNT`, lisible sans permission).
 */
class HorlogeAndroid(
    private val resolveur: ContentResolver,
) : HorlogeTelephone {
    override fun maintenant(): InstantTelephone =
        InstantTelephone(
            murMs = System.currentTimeMillis(),
            demarrage = numeroAllumage(),
            monotoneMs = SystemClock.elapsedRealtime(),
        )

    // Réglage absent ou illisible sur un téléphone modifié : on compare alors les deux horloges avec prudence.
    @Suppress("SwallowedException")
    private fun numeroAllumage(): Int =
        try {
            Settings.Global.getInt(resolveur, Settings.Global.BOOT_COUNT)
        } catch (_: Settings.SettingNotFoundException) {
            InstantTelephone.DEMARRAGE_INCONNU
        }
}
