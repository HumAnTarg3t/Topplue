import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Passordene til signeringsnøkkelen ligger bare på maskinen til den som gir ut appen.
val nokkel = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { fil ->
    Properties().apply { fil.inputStream().use(::load) }
}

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
        targetSdk = 36
        versionCode = 1
        versionName = "0.1"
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
}
