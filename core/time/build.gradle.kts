// Noyau : les dates et le temps (kotlinx-datetime, horloge injectée : V2_24 C.3, DA-037).
plugins {
    alias(libs.plugins.finbud.noyau)
}

kotlin {
    sourceSets.commonMain.dependencies {
        // « api » : les modules qui utilisent core:time manipulent aussi des LocalDate.
        api(libs.kotlinx.datetime)
    }
}
