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
    }
}

rootProject.name = "SinceUs"
include(":app")
include(":shared")
// Bildschirme für iPhone (und später Mac und Linux), die Android-App nutzt sie noch nicht
include(":ui")
