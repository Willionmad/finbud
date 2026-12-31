package app.finbud.data.crypto

import javax.crypto.AEADBadTagException

/** Fournisseur JCA (téléphone et PC) : un sceau GCM faux donne `AEADBadTagException`, parfois enveloppée. */
internal actual fun estSceauFaux(erreur: Throwable): Boolean =
    generateSequence(erreur) { it.cause }.take(PROFONDEUR_MAX).any { it is AEADBadTagException }

private const val PROFONDEUR_MAX = 8
