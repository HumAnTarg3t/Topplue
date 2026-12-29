import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Finnes keystore.properties med fil, navn og passord, blir appen signert. Fila skal aldri inn i git.
val nokkel = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { fil ->
    Properties().apply { fil.inputStream().use(::load) }
}

// Android sammenligner versjoner med ett helt tall. 1.2.3 blir 10203, så de to siste delene må være under 100.
val versjon = providers.gradleProperty("versjon").get()
val versjonstall = versjon.split(".").map(String::toInt).also { require(it.size == 3 && it.drop(1).all { del -> del in 0..99 }) { "Ugyldig versjon: $versjon" } }
    .fold(0) { tall, del -> tall * 100 + del }

android {
    namespace = "no.topplue.app"
    // Compose krever API 37.1 eller nyere ved bygging. Det er targetSdk som styrer oppførselen på telefonen.
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        // Kan ikke endres etter første utgivelse.
        applicationId = "no.topplue.app"
        minSdk = 26
        targetSdk = 37
        versionCode = versjonstall
        versionName = versjon
    }

    signingConfigs {
        if (nokkel != null) create("utgivelse") {
            storeFile = file(nokkel.getProperty("fil"))
            storePassword = nokkel.getProperty("passord")
            keyAlias = nokkel.getProperty("navn")
            keyPassword = nokkel.getProperty("passord")
        }
    }

    buildTypes {
        release {
            // Uten nøkkelen blir installasjonsfila usignert.
            signingConfig = signingConfigs.findByName("utgivelse")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":oppgaver"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)

    // Lint har sine egne pakker. Se build.gradle.kts i rotmappa.
    constraints {
        libs.bundles.sikre.get().forEach { "androidLintTool"(it) }
    }
}
