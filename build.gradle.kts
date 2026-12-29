// Byggeverktøyene drar inn eldre pakker med kjente sikkerhetshull. Ingen av dem er med i appen.
// Linjene kan fjernes når Android Gradle Plugin selv bruker disse versjonene eller nyere.
buildscript {
    dependencies {
        constraints {
            libs.bundles.sikre.get().forEach { classpath(it) }
        }
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
