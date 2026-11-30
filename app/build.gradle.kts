plugins {
    id("com.android.application")
}

android {
    namespace = "com.nijatva.ai"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.nijatva.ai"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Signing is deliberately not committed. Add your own keystore here, or build
            // with `./gradlew assembleDebug` until the suite keystore is wired in.
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = false
    }
}

dependencies {
    // The suite's Appearance and Developer screens. Framework Java, no transitive
    // dependencies, so this app still pulls in no AndroidX and no Kotlin.
    implementation("com.nijatva:signature:1.0.0")

    // The rules are deterministic, so they are pinned down by unit tests on the JVM.
    testImplementation("junit:junit:4.13.2")
}
