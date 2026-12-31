package app.finbud.data.crypto

import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.crypto.Cipher
import kotlin.coroutines.resume

/** Affiche la fenêtre d'empreinte et rend l'outil autorisé, ou `null` (annulée, trop d'essais…). */
interface DemandeEmpreinte {
    /** Vrai si le téléphone a un capteur et au moins une empreinte « forte » enregistrée. */
    fun disponible(): Boolean

    suspend fun demander(outil: Cipher): Cipher?
}

/** Textes de la fenêtre, fournis par l'application (ressources traduites, aucun texte en dur ici). */
data class TextesEmpreinte(
    val titre: String,
    val sousTitre: String,
    val annuler: String,
)

/**
 * Fenêtre d'empreinte intégrée à Android, sans `androidx.biometric` (DA-001) : empreinte « forte » seulement,
 * outil de chiffrement confié à la fenêtre (CryptoObject). Le code PIN du téléphone n'est pas accepté à la place :
 * en cas d'échec ou d'annulation, FinBud demande son propre code.
 */
class FenetreEmpreinte(
    private val context: Context,
    private val textes: () -> TextesEmpreinte,
) : DemandeEmpreinte {
    override fun disponible(): Boolean =
        context.getSystemService(BiometricManager::class.java).canAuthenticate(BIOMETRIC_STRONG) ==
            BiometricManager.BIOMETRIC_SUCCESS

    override suspend fun demander(outil: Cipher): Cipher? =
        suspendCancellableCoroutine { suite ->
            val annulation = CancellationSignal()
            suite.invokeOnCancellation { annulation.cancel() }
            val t = textes()
            val fenetre =
                BiometricPrompt
                    .Builder(context)
                    .setTitle(t.titre)
                    .setSubtitle(t.sousTitre)
                    .setAllowedAuthenticators(BIOMETRIC_STRONG)
                    .setNegativeButton(
                        t.annuler,
                        context.mainExecutor,
                    ) { _, _ -> if (suite.isActive) suite.resume(null) }
                    .build()
            fenetre.authenticate(
                BiometricPrompt.CryptoObject(outil),
                annulation,
                context.mainExecutor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(resultat: BiometricPrompt.AuthenticationResult) {
                        if (suite.isActive) suite.resume(resultat.cryptoObject?.cipher)
                    }

                    override fun onAuthenticationError(
                        code: Int,
                        message: CharSequence,
                    ) {
                        if (suite.isActive) suite.resume(null)
                    }
                    // Mauvais doigt : la fenêtre reste ouverte et redemande.
                },
            )
        }
}
