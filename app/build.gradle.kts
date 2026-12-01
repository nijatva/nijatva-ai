import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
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
        versionCode = 31
        versionName = "0.23.0"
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

    // The rules are deterministic, so they are pinned down by unit tests on the JVM.
    testImplementation("junit:junit:4.13.2")
}
