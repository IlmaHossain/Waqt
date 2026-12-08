// Gradle settings: where plugins and libraries are downloaded from, the build-logic/
// included build (shared convention plugins), and the list of every module in the app.
// Add a new module here with include(":group:name").

pluginManagement {
    includeBuild("build-logic")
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
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Waqt"

include(":app")

include(":core:domain")
include(":core:common")
include(":core:data")
include(":core:database")
include(":core:datastore")
include(":core:location")
include(":core:alarm")
include(":core:designsystem")
include(":core:ui")

include(":feature:onboarding")
include(":feature:home")
include(":feature:qibla")
include(":feature:calendar")
include(":feature:settings")
include(":feature:reminder")
