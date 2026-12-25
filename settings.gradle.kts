// Google's Maven Central mirror comes first: repo.maven.apache.org is unreliable on some networks.
pluginManagement {
    repositories {
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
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
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
    }
}

rootProject.name = "neo-brutalism-icon-pack"

include(":core")
if (providers.gradleProperty("coreOnly").isPresent) {
    // Plain JVM build: skip the root script too, since it resolves the Android Gradle plugin.
    rootProject.buildFileName = "core-only.gradle.kts"
} else {
    include(":app")
}
