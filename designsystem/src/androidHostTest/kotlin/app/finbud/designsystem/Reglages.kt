package app.finbud.designsystem

/** Version d'Android simulée par Robolectric pour les captures (la plus récente qu'il sait simuler). */
const val SDK_CAPTURES = 36

/**
 * Écran simulé : téléphone en français ; assez haut pour qu'aucune planche ne soit coupée ; densité « xhdpi »
 * (2 pixels par dp), ramenée à 1 pixel par dp à l'enregistrement pour garder des images légères.
 */
const val QUALIFICATIFS_CAPTURES = "fr-rFR-w420dp-h3000dp-xhdpi"

/** Le même écran, téléphone en anglais (toute l'application bascule, A47). */
const val QUALIFICATIFS_ANGLAIS = "en-rGB-w420dp-h3000dp-xhdpi"
