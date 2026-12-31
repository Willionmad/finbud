package app.finbud

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import app.finbud.core.model.Langue
import app.finbud.core.model.ServiceLangue

/**
 * Langue de l'application gardée par Android (DA-026) :
 * - Android 13 et plus : réglage « Langue de l'application » du système, le même que dans les paramètres d'Android ;
 * - Android 12 : AppCompat l'enregistre lui-même (autoStoreLocales) et l'applique à chaque ouverture.
 * Changer de langue recrée l'écran ; la page ouverte est conservée.
 */
class ServiceLangueAndroid : ServiceLangue {
    override fun actuelle(): Langue = langueDepuisEtiquette(AppCompatDelegate.getApplicationLocales().toLanguageTags())

    override fun choisir(langue: Langue) {
        val locales =
            etiquettePour(langue)?.let { LocaleListCompat.forLanguageTags(it) } ?: LocaleListCompat.getEmptyLocaleList()
        AppCompatDelegate.setApplicationLocales(locales)
    }
}

/** « fr », « fr-FR » → français ; « en », « en-GB » → anglais ; vide ou autre → langue du téléphone. */
internal fun langueDepuisEtiquette(etiquettes: String): Langue =
    when (etiquettes.substringBefore(',').substringBefore('-').lowercase()) {
        "fr" -> Langue.FRANCAIS
        "en" -> Langue.ANGLAIS
        else -> Langue.TELEPHONE
    }

/** Étiquette de langue à donner à Android, ou `null` pour suivre le téléphone. */
internal fun etiquettePour(langue: Langue): String? =
    when (langue) {
        Langue.TELEPHONE -> null
        Langue.FRANCAIS -> "fr"
        Langue.ANGLAIS -> "en"
    }
