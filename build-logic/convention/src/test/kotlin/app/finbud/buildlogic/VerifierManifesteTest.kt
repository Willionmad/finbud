package app.finbud.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Le contrôle du manifeste final (V2_06 §8, DA-003). */
class VerifierManifesteTest {
    private val attendu = VerifierManifeste.Attendu(31, 37, setOf("android.permission.USE_BIOMETRIC"))

    private fun manifeste(
        permissions: List<String> = emptyList(),
        application: String = """android:allowBackup="false" android:dataExtractionRules="@xml/regles"""",
        sdk: String = """android:minSdkVersion="31" android:targetSdkVersion="37"""",
    ) = """
        <?xml version="1.0" encoding="utf-8"?>
        <manifest xmlns:android="http://schemas.android.com/apk/res/android" package="app.finbud">
            <uses-sdk $sdk />
            ${permissions.joinToString("\n") { """<uses-permission android:name="$it" />""" }}
            <application $application />
        </manifest>
    """.trim()

    @Test fun manifesteConforme() {
        val m =
            manifeste(
                listOf("android.permission.USE_BIOMETRIC", "app.finbud.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"),
            )
        assertEquals(emptyList(), VerifierManifeste.problemes(m, attendu))
    }

    @Test fun permissionAjouteeEnDouceRefusee() {
        val problemes = VerifierManifeste.problemes(manifeste(listOf("android.permission.WAKE_LOCK")), attendu)
        assertEquals(1, problemes.size)
        assertTrue("WAKE_LOCK" in problemes.single())
    }

    @Test fun sauvegardeAndroidActiveRefusee() {
        val m = manifeste(application = """android:allowBackup="true" android:dataExtractionRules="@xml/r"""")
        assertTrue(VerifierManifeste.problemes(m, attendu).single().contains("allowBackup"))
    }

    @Test fun sauvegardeNonPreciseeRefusee() {
        val m = manifeste(application = """android:dataExtractionRules="@xml/r"""")
        assertTrue(VerifierManifeste.problemes(m, attendu).single().contains("allowBackup"))
    }

    @Test fun reglesDExtractionManquantesRefusees() {
        val m = manifeste(application = """android:allowBackup="false"""")
        assertTrue(VerifierManifeste.problemes(m, attendu).single().contains("dataExtractionRules"))
    }

    @Test fun traficEnClairRefuse() {
        val m =
            manifeste(
                application =
                    """android:allowBackup="false" android:dataExtractionRules="@xml/r" """ +
                        """android:usesCleartextTraffic="true" android:networkSecurityConfig="@xml/reseau"""",
            )
        assertEquals(2, VerifierManifeste.problemes(m, attendu).size)
    }

    @Test fun mauvaisesVersionsAndroidRefusees() {
        val m = manifeste(sdk = """android:minSdkVersion="26" android:targetSdkVersion="35"""")
        assertEquals(2, VerifierManifeste.problemes(m, attendu).size)
    }

    @Test fun applicationAbsenteRefusee() {
        val m =
            """<manifest xmlns:android="http://schemas.android.com/apk/res/android">""" +
                """<uses-sdk android:minSdkVersion="31" android:targetSdkVersion="37"/></manifest>"""
        assertEquals(listOf("balise <application> absente"), VerifierManifeste.problemes(m, attendu))
    }

    @Test fun lectureDeLaListeDesPermissions() {
        val texte =
            """
            # Liste des permissions autorisées
            android.permission.USE_BIOMETRIC   # DA-001

            android.permission.CAMERA
            """.trimIndent()
        assertEquals(
            setOf("android.permission.USE_BIOMETRIC", "android.permission.CAMERA"),
            VerifierManifeste.lirePermissions(texte),
        )
    }
}
