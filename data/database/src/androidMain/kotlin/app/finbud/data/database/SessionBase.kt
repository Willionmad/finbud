package app.finbud.data.database

import app.finbud.core.model.ResultatCode
import app.finbud.data.crypto.CodeFinBud
import app.finbud.data.crypto.EssaiCode
import kotlinx.coroutines.sync.Mutex

/**
 * La base ouverte et sa clé, partagées par [ServiceBaseAndroid] et [ServiceSecuriteAndroid]. La clé reste en
 * mémoire tant que la base est ouverte (elle sert à activer le code ou l'empreinte) ; le lot 6 l'effacera au
 * verrouillage.
 */
class SessionBase {
    internal val verrou = Mutex()
    internal var base: FinBudBase? = null
    internal var cle: ByteArray? = null

    /** La base ouverte (null tant qu'elle ne l'est pas). Pour les futurs dépôts de données. */
    val ouverte: FinBudBase? get() = base
}

/** Chiffres saisis → octets, passés à [action], puis effacés (avec les chiffres) quoi qu'il arrive. */
internal inline fun <T> avecCode(
    chiffres: CharArray,
    action: (ByteArray) -> T,
): T {
    val octets = CodeFinBud.enOctets(chiffres)
    try {
        return action(octets)
    } finally {
        octets.fill(0)
        chiffres.fill('0')
    }
}

/** Résultat du trousseau → résultat vu par les écrans (la clé n'en sort jamais). */
internal fun EssaiCode.versEcran(): ResultatCode =
    when (this) {
        is EssaiCode.Ouvert -> ResultatCode.Juste
        is EssaiCode.MauvaisCode -> ResultatCode.Faux(echecs, attente)
        is EssaiCode.Attendre -> ResultatCode.Attendre(restante)
        is EssaiCode.Illisible -> ResultatCode.Impossible
    }
