pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Robolectric's jars (the native runtime is 165 MB) come only from Google's mirror of Maven Central:
        // Central answers them with HTTP 429 from CI runners (gradle.properties, ADR-031).
        exclusiveContent {
            forRepository {
                maven(providers.gradleProperty("ultimatealarm.mavenCentralMirror").get()) { name = "MavenCentralMirror" }
            }
            filter { includeGroup("org.robolectric") }
        }
        mavenCentral()
    }
}

rootProject.name = "UltimateAlarm"

include(":domain")
include(":app")
