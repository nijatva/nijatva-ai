pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // The signature kit (com.nijatva:signature) is not on a public repository yet.
        // Publish it once from a nijatva-core checkout:
        //   ./gradlew :signature:publishToMavenLocal
        mavenLocal()
    }
}

rootProject.name = "nijatva-ai"
include(":app")
