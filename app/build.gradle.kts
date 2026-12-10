import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Signing secrets never live in the repository. Locally they sit in keystore.properties, which is
// gitignored; in CI the workflow writes the same file from repository secrets before building.
val keystoreProperties = Properties()
val keystoreFile = rootProject.file("keystore.properties")
if (keystoreFile.exists()) {
    FileInputStream(keystoreFile).use { keystoreProperties.load(it) }
}
val hasReleaseKey = keystoreProperties.containsKey("storeFile")

android {
    namespace = "com.nijatva.ai"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.nijatva.ai"
        minSdk = 26
        targetSdk = 35
        // Keep these in step with the label the app shows in Settings. The store index refuses a
        // version code that goes backwards, so this number only ever increases.
        // The imported shell reads these. They stay empty on purpose: the key is entered by the
        // user and kept in SecurePrefs, never compiled into the APK.
        buildConfigField("String", "INDUS_API_BASE_URL", "\"\"")
        buildConfigField("String", "INDUS_API_KEY", "\"\"")
        versionCode = 36
        versionName = "0.28.0"
    }

    signingConfigs {
        if (hasReleaseKey) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // Minification stays off until a release has been run on a device: a shrunken build that
            // nobody has tested is a worse trade than a slightly larger APK.
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (hasReleaseKey) signingConfigs.getByName("release") else null
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        // The new screens are Compose; the existing Java screens stay as they are until each one is
        // ported, so both toolkits live in this module for now.
        compose = true
        buildConfig = true
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    lint {
        abortOnError = false
    }
}

dependencies {
    // The suite's Appearance and Developer screens. Framework Java, no transitive
    // dependencies, so this app still pulls in no AndroidX and no Kotlin.
    implementation("com.nijatva:signature:1.0.0")

    // On-device OCR. Chosen over ML Kit because ML Kit pulls play-services-base and
    // play-services-basement, and the suite's store index refuses any APK carrying
    // com/google/android/gms. Tesseract ships its own native code and no Play Services.
    implementation("cz.adaptech.tesseract4android:tesseract4android:4.9.0")

    // The new frontend. Compose is the only reason this app now depends on AndroidX at all.
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.compose.material:material-icons-core")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // The rules are deterministic, so they are pinned down by unit tests on the JVM.
    testImplementation("junit:junit:4.13.2")
}
